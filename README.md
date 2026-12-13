# ULPGC Chess — ajedrez multijugador con microservicios

Cinco servicios Java (Javalin) y un frontend en JavaScript, todos con arquitectura hexagonal, detrás de un balanceador nginx.
El navegador solo habla con nginx (`http://localhost`), que reparte cada ruta a su servicio.

```
                         ┌──────────────── nginx :80 ────────────────┐
  navegador ───────────► │ /                       → Frontend         │
                         │ /ws/, /api/games        → Game             │
                         │ /api/users              → Register         │
                         │ /api/auth               → Authentication   │
                         │ /api/players (solo GET) → Player           │
                         │ /api/matches            → Match            │
                         └────────────────────────────────────────────┘

  Register ──(crear/borrar credenciales, verificar sesión)──► Authentication
  Match    ──(registrar jugadores)──► Player ──(¿existe el usuario?)──► Register
  Match    ──(crear partida)──► Game
  Game     ──(¿quién juega esta partida?)──► Match
  Game, Match ──(¿de quién es este token?)──► Authentication
```

## Servicios

| Servicio | Puerto | Responsabilidad | Datos |
|---|---|---|---|
| **GameService** (`Game Service/`) | 7070 | Reglas del ajedrez y almacenamiento de partidas. API REST y WebSocket para jugar en vivo (con reloj y espectadores). | `games/` (un JSON por partida: jugadas y, si terminó por rendición/abandono/tiempo, el motivo) |
| **RegisterService** | 7071 | Alta y baja de cuentas. Una cuenta permite ver partidas como espectador. | `data/users.json` |
| **AuthenticationService** | 7072 | Contraseñas (PBKDF2), login/logout, verificación de sesiones y recuperación de contraseña. | `data/credentials.json` (las sesiones van en memoria) |
| **PlayerService** | 7073 | Usuarios que han jugado al menos una partida. Nunca se borran, aunque el usuario se dé de baja. | `data/players.json` |
| **MatchService** | 7074 | Relación entre dos jugadores y su partida (Match) y salas de espera con código. | `data/matches.json`, `data/rooms.json` |

Cada servicio sigue la misma estructura hexagonal:

- `architecture/model` — entidades del dominio y sus reglas.
- `architecture/domain` — excepciones del dominio. En GameService contiene todo el dominio: `model` (tablero y piezas), `rules` (reglas del ajedrez), `game` (la partida) y `live` (la partida en vivo).
- `architecture/ports` — interfaces hacia fuera (repositorios, otros servicios).
- `architecture/operations` — un caso de uso por clase (`Operation`).
- `infrastructure/adapters` — implementaciones de los puertos (ficheros JSON, HTTP, PBKDF2...).
- `infrastructure/Main` — monta las piezas y registra las rutas.

GameService tiene además `architecture/application/LiveGameService` (casos de uso de la partida en vivo)
e `infrastructure/websocket` (el protocolo WebSocket).

## Frontend

El frontend (`Frontend/`) es una aplicación independiente en JavaScript, sin framework ni compilación: módulos nativos del navegador.
Sigue una arquitectura hexagonal ligera:

```
  ui ──────► application ──────► ports/ChessBackend
                                    ▲          ▲
                       adapters/HttpWsBackend  adapters/MockBackend
```

| Carpeta (`Frontend/src/js/`) | Módulos | Responsabilidad |
|---|---|---|
| `ui/` | `AuthView`, `LobbyView`, `GameView`, `BoardView` (y `dom`, `pieces`, `effects`) | Pintar las pantallas y recoger lo que pulsa el usuario. No conoce la red. |
| `application/` | `SessionService`, `RoomService`, `LiveGame` (y `PlayerNames`, `Position`) | Casos de uso: entrar, crear sala, unirse, mirar, ver el histórico, mover, coronar, rendirse. |
| `ports/` | `ChessBackend` | Puerto: todo lo que la aplicación necesita del servidor. |
| `adapters/` | `HttpWsBackend` | Adaptador real. Es el único módulo que usa `fetch` y `WebSocket`. |
| `adapters/` | `MockBackend` | Adaptador de prueba: todo en memoria, con un rival automático. No aplica las reglas del ajedrez. |
| `main.js` | — | Elige el adaptador y conecta las piezas. Es el único sitio que conoce los adaptadores. |

**Cambiar de adaptador.** Añadiendo `?mock` a la URL se usa `MockBackend`, y la web funciona sin ningún servicio arrancado.
Basta con el frontend (necesita el JDK; la ruta debe ser absoluta):

```
jwebserver -d "C:\ruta\al\proyecto\Frontend\src" -p 7075
```

Abre **http://localhost:7075/?mock** y entra con cualquier usuario y contraseña.

**Tests.** Con el frontend arrancado, abre **http://localhost:7075/tests/**. Prueban los casos de uso con `MockBackend`, sin red.

## Cómo funciona una partida

1. **Cuenta**: en la web, *Crear cuenta*. RegisterService guarda el perfil y pide a AuthenticationService que guarde la contraseña; si eso falla, deshace el alta. Después se hace login automáticamente y el navegador guarda el token de sesión.
2. **Sala**: el anfitrión pulsa *Crear sala* (`POST /api/matches/rooms`) y comparte el código de 4 letras. Juega con blancas.
3. **Unirse**: el rival escribe el código y pulsa *Jugar* (`POST /api/matches/rooms/{code}/join`). MatchService:
   - registra a ambos como jugadores en PlayerService;
   - crea la partida en GameService;
   - guarda el Match y pone la sala en `PLAYING`.

   El anfitrión, que estaba esperando, lo detecta y los dos abren el tablero.
4. **Jugar**: cada navegador abre `ws://localhost/ws/{gameId}` y envía como primer mensaje `AUTH <token>` (el token no va en la URL para que no quede en los logs). GameService comprueba el token con AuthenticationService y pregunta a MatchService quién juega esa partida:
   - los dos jugadores ocupan su color;
   - cualquier otro usuario con sesión entra como **espectador** (botón *Mirar* con el código de la sala).

   Cada jugada se valida, se guarda en disco y se envía a todos los conectados. El reloj (5 min por jugador) solo corre con los dos conectados.
5. **Fin**: jaque mate, tablas, rendición, tiempo agotado o desconexión (abandono). El resultado queda guardado en la partida y la web cierra la sala (`/finish`). Desde *Mis partidas* se puede volver a abrir cualquier partida para verla.
6. **Contraseña olvidada**: *¿Has olvidado tu contraseña?* genera un enlace de un solo uso (30 min). En desarrollo no se envían emails: el enlace aparece en la **consola de AuthenticationService**. Al abrirlo, la web muestra el formulario para la nueva contraseña.
7. **Baja**: *Darme de baja* borra la cuenta y las credenciales. El registro como jugador y sus partidas se conservan.

## Cómo ejecutarlo

### Opción A — Docker (recomendada)

Necesitas Docker Desktop arrancado. Desde la raíz del proyecto:

```
docker compose up --build
```

Abre **http://localhost**. La primera vez tarda unos minutos, porque descarga las imágenes y las dependencias de Maven.

- Ver el enlace de recuperación de contraseña: `docker compose logs auth`
- Parar: `Ctrl+C` o `docker compose down`
- Borrar también los datos: `docker compose down -v`

Si el puerto 80 está ocupado, cambia `"80:80"` por `"8080:80"` en `docker-compose.yml`. También tendrás que cambiar `RESET_PAGE_URL` a `http://localhost:8080/` y entrar por `http://localhost:8080`.

### Opción B — IntelliJ + nginx

1. Abre el `pom.xml` de la raíz como proyecto. IntelliJ carga los cinco módulos.
2. Ejecuta estas cinco clases `Main` (botón ▶ junto a `main`). El orden no importa:
   - `software.ulpgc.chess.infrastructure.Main` (GameService)
   - `software.ulpgc.register.infrastructure.Main`
   - `software.ulpgc.authentication.infrastructure.Main`
   - `software.ulpgc.player.infrastructure.Main`
   - `software.ulpgc.match.infrastructure.Main`
3. Arranca el frontend con el servidor web del JDK (ruta absoluta):
   ```
   jwebserver -d "C:\ruta\al\proyecto\Frontend\src" -p 7075
   ```
4. Instala nginx ([nginx.org/en/download.html](https://nginx.org/en/download.html), versión para Windows). Desde su carpeta, arráncalo con la configuración del proyecto (ruta absoluta):
   ```
   nginx -c "C:\ruta\al\proyecto\Game Service\nginx.conf"
   ```
   Para pararlo: `nginx -s stop`.
5. Abre **http://localhost**.

Cada servicio guarda sus datos en `data/` (o `games/` en GameService), dentro del directorio de trabajo con el que lo arranques.

Para jugar contra ti mismo, abre una ventana normal y otra de incógnito con dos cuentas distintas.

### Variables de entorno (opcionales)

| Variable | Servicio | Por defecto |
|---|---|---|
| `PORT` | todos | 7070 … 7074 |
| `DATA_DIR` | Register, Auth, Player, Match | `data` |
| `GAMES_DIR` | Game | `games` |
| `AUTH_URL` | Register, Game, Match | `http://127.0.0.1:7072` |
| `REGISTER_URL` | Player | `http://127.0.0.1:7071` |
| `PLAYER_URL` / `GAME_URL` | Match | `http://127.0.0.1:7073` / `:7070` |
| `MATCH_URL` | Game | `http://127.0.0.1:7074` |
| `RESET_PAGE_URL` | Auth | `http://localhost/` |

### Tests

`mvn test` desde la raíz (o *Run tests* sobre `src/test/java` en IntelliJ).
Los del frontend se abren en el navegador: ver [Frontend](#frontend).

## API

Las rutas marcadas con 🔒 necesitan la cabecera `Authorization: Bearer <token>`.

**RegisterService**
- `POST /api/users` `{username, email, password}` — crear cuenta.
- `GET /api/users/{id}` — perfil público.
- 🔒 `DELETE /api/users/{id}` — darse de baja (solo la propia cuenta).

**AuthenticationService**
- `POST /api/auth/login` `{username (o email), password}` → `{token, userId, username, expiresAt}`.
- 🔒 `POST /api/auth/logout`.
- 🔒 `GET /api/auth/session` → `{userId}`.
- `POST /api/auth/password/forgot` `{email}`.
- `POST /api/auth/password/reset` `{token, password}`.
- Internas, no publicadas en nginx: `POST /internal/credentials` y `DELETE /internal/credentials/{userId}`.

**PlayerService**
- `GET /api/players`.
- `GET /api/players/{id}`.
- `PUT /api/players/{id}` — idempotente; solo lo usa MatchService.

**MatchService**
- `GET /api/matches/{id}`.
- `GET /api/matches?playerId=`.
- `GET /api/matches/by-game/{gameId}`.
- 🔒 `POST /api/matches/rooms` — abrir sala.
- `GET /api/matches/rooms/{code}`.
- 🔒 `POST /api/matches/rooms/{code}/join`.
- 🔒 `POST /api/matches/rooms/{code}/finish`.

**GameService**
- `POST /api/games` — crear partida; solo lo usa MatchService.
- `GET /api/games/{id}` — jugadas guardadas de una partida.
- WebSocket `/ws/{gameId}` (el primer mensaje debe ser `AUTH <token>`):
  - El cliente envía `AUTH <token>`, `MOVE e2 e4 [Q]`, `LEGAL e2` y `RESIGN`.
  - El servidor envía `joined` (`role`: `WHITE`, `BLACK` o `SPECTATOR`), `state`, `legal` y `error`.

## Limitaciones conocidas

- Las sesiones y el reloj viven en memoria. Si se reinicia AuthenticationService hay que volver a entrar; si se reinicia GameService, las partidas en curso se reanudan desde disco con el reloj de nuevo a 5:00.
- Recargar la página durante una partida cuenta como desconexión, y por tanto como abandono.
- `POST /api/games` no exige sesión. Está pensada para uso entre servicios y no debería publicarse sin autenticación en producción.
