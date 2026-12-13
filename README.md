# ULPGC Chess — ajedrez multijugador con microservicios

## Objetivo

ULPGC Chess es una aplicación web para jugar al ajedrez entre dos personas en tiempo real.
Permite crear una sala y compartir su código, unirse a ella, jugar en vivo con reloj, mirar la partida como espectador
y consultar el histórico de partidas. El servidor comprueba todas las reglas.

**Contenido:** [Capturas](#capturas) · [Idea propia](#idea-propia) · [Arquitectura](#arquitectura) · [Frontend](#frontend) ·
[Modelo de datos](#modelo-de-datos) · [Reglas de ajedrez](#reglas-de-ajedrez-implementadas) ·
[Cómo funciona](#cómo-funciona-una-partida) · [Requisitos](#requisitos-y-versión-de-jdk) · [Cómo ejecutarlo](#cómo-ejecutarlo) ·
[Contrato de comunicación](#contrato-de-comunicación-api) · [Verificación](#verificación) · [Limitaciones](#limitaciones-conocidas)

## Capturas

**Partida en curso.** Ana ha seleccionado el alfil de c4 y se resaltan sus jugadas legales.

![Tablero](docs/img/tablero.png)

**Sala.** El anfitrión la crea y recibe el código; el rival lo escribe para unirse.

| Sala creada | Unirse con el código |
|---|---|
| ![Sala creada](docs/img/sala-creada.png) | ![Unirse a una sala](docs/img/sala-unirse.png) |

**Histórico.** *Mis partidas* y una partida terminada abierta desde ahí.

![Mis partidas](docs/img/mis-partidas.png)

![Partida terminada](docs/img/partida-terminada.png)

**Espectador.** La misma partida vista por un tercer usuario, que no puede mover.

![Espectador](docs/img/espectador.png)

## Idea propia

### 1. Modo espectador con el mismo código de sala

- **Qué es:** cualquier usuario con cuenta puede ver una partida en directo con el código de la sala, sin ocupar un color.
- **Dónde se ve:** botón *Mirar* del lobby. En el frontend, `RoomService.watch`. En GameService, `LiveGame.join` sienta como
  jugador a quien aparece en el Match y deja a los demás como espectadores (`Seats.watch`).
- **Por qué encaja:** el ajedrez también se mira, y así una partida se comparte con el mismo código que ya existe.
  Reutiliza la conexión WebSocket y los mensajes `state` de los jugadores, y las reglas del ajedrez no saben que hay espectadores.

### 2. Reloj y abandono por desconexión

- **Qué es:** cada jugador tiene 5 minutos. El reloj no empieza hasta que los dos están conectados,
  y quien se desconecta con la partida empezada la pierde.
- **Dónde se ve:** relojes junto al tablero y avisos de *Tiempo agotado* y *Un jugador se desconectó*. En GameService,
  `ChessClock`, `LiveGame.tick`, `LiveGame.leave` y `EndReason` (`TIMEOUT`, `ABANDONED`, `RESIGNED`).
- **Por qué encaja:** en una partida en línea el rival puede dejar de jugar o irse. Con esto toda partida empezada termina y
  ninguno se queda esperando. Está en `domain/live`, separado de las reglas del ajedrez, que siguen en `domain/rules` y `domain/game`.

## Arquitectura

Cinco servicios Java (Javalin) y un frontend en JavaScript, todos con arquitectura hexagonal, detrás de un balanceador nginx.
El navegador solo habla con nginx (`http://localhost`), que reparte cada ruta a su servicio.

```
  CLIENTE                ENTRADA                             SERVICIOS                   PERSISTENCIA (JSON, un volumen por servicio)
                         ┌──── nginx :80 ────┐
                         │ /                 │── HTTP ─────► Frontend :7075              — (solo sirve la página)
  navegador ─HTTP/JSON─► │ /api/games        │── HTTP/JSON ► Game :7070 ───────────────► games/{id}.json
            ─WebSocket─► │ /ws/{gameId}      │── WebSocket ► Game :7070
                         │ /api/users        │── HTTP/JSON ► Register :7071 ───────────► users.json
                         │ /api/auth         │── HTTP/JSON ► Authentication :7072 ─────► credentials.json
                         │ /api/players (GET)│── HTTP/JSON ► Player :7073 ─────────────► players.json
                         │ /api/matches      │── HTTP/JSON ► Match :7074 ──────────────► rooms.json, matches.json
                         └───────────────────┘
```

No hay un servidor de base de datos: cada servicio guarda sus datos en sus propios ficheros y ningún otro los lee.
Los servicios se llaman entre ellos directamente, sin pasar por nginx, siempre con HTTP/JSON:

```
  Register    ──(crear/borrar credenciales, verificar sesión)──► Authentication
  Match       ──(registrar jugadores)──────────────────────────► Player
  Player      ──(¿existe el usuario?)──────────────────────────► Register
  Match       ──(crear partida)────────────────────────────────► Game
  Game        ──(¿quién juega esta partida?)───────────────────► Match
  Game, Match ──(¿de quién es este token?)─────────────────────► Authentication
```

El detalle de las rutas y los mensajes está en [Contrato de comunicación](#contrato-de-comunicación-api).

### Servicios

| Servicio | Puerto | Responsabilidad | Datos |
|---|---|---|---|
| **GameService** (`Game Service/`) | 7070 | Reglas del ajedrez y almacenamiento de partidas. API REST y WebSocket para jugar en vivo (con reloj y espectadores). | `games/` (un JSON por partida: jugadas y, si terminó por rendición/abandono/tiempo, el motivo) |
| **RegisterService** | 7071 | Alta y baja de cuentas. Una cuenta permite ver partidas como espectador. | `data/users.json` |
| **AuthenticationService** | 7072 | Contraseñas (PBKDF2), login/logout, verificación de sesiones y recuperación de contraseña. | `data/credentials.json` (las sesiones van en memoria) |
| **PlayerService** | 7073 | Usuarios que han jugado al menos una partida. Nunca se borran, aunque el usuario se dé de baja. | `data/players.json` |
| **MatchService** | 7074 | Relación entre dos jugadores y su partida (Match) y salas de espera con código. | `data/matches.json`, `data/rooms.json` |

### Arquitectura hexagonal de los servicios

Todos los servicios siguen la misma estructura. Las dependencias van siempre de `infrastructure` hacia `architecture`:
el dominio y los casos de uso no conocen Javalin, Gson ni los ficheros.

- `architecture/model` — entidades del dominio y sus reglas.
- `architecture/domain` — excepciones del dominio. En GameService contiene todo el dominio: `model` (tablero y piezas), `rules` (reglas del ajedrez), `game` (la partida) y `live` (la partida en vivo).
- `architecture/ports` — interfaces hacia fuera (repositorios, otros servicios).
- `architecture/operations` — un caso de uso por clase (`Operation`).
- `infrastructure/adapters` — implementaciones de los puertos (ficheros JSON, HTTP, PBKDF2...).
- `infrastructure/Main` — monta las piezas y registra las rutas.

GameService tiene además `architecture/application/LiveGameService` (casos de uso de la partida en vivo)
e `infrastructure/websocket` (el protocolo WebSocket).

**Ejemplo 1: MatchService** (`software.ulpgc.match`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio | `architecture/model`, `architecture/domain/exception` | `Room`, `RoomStatus`, `Match`, `ServiceUnavailableException` |
| Casos de uso | `architecture/operations` | `OpenRoomOperation`, `JoinRoomOperation`, `FinishRoomOperation`, `RetrieveRoomOperation`, `RetrieveMatchOperation`, `ListPlayerMatchesOperation`, `FindMatchByGameOperation` |
| Puerto de entrada | `architecture` | `Operation` (con `Input` y `Output`) |
| Puertos de salida | `architecture/ports` | `RoomRepository`, `MatchRepository`, `GameGateway`, `PlayerGateway`, `SessionVerifier` |
| Adaptadores de entrada | `infrastructure/adapters/http` | `OperationHandler`, `JavalinContextInput` |
| Adaptadores de salida | `infrastructure/adapters/persistence`, `.../gateways` | `JsonFileRoomRepository`, `JsonFileMatchRepository`, `HttpGameGateway`, `HttpPlayerGateway`, `HttpSessionVerifier` |

**Ejemplo 2: GameService** (`software.ulpgc.chess`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio: tablero | `architecture/domain/model` | `Board`, `Piece`, `Square`, `Move`, `State`... |
| Dominio: reglas | `architecture/domain/rules` | `MoveValidator`, `Rule` y sus cinco reglas: `OwnershipRule`, `TargetSquareRule`, `CastlingRule`, `PieceMovementRule`, `SelfCheckRule` |
| Dominio: partida | `architecture/domain/game`, `architecture/domain/live` | `Game`, `GameStatus`, `LiveGame`, `ChessClock`, `Seats`, `StoredGame`... |
| Casos de uso | `architecture/application`, `architecture/operations` | `LiveGameService`, `CreateGameOperation`, `RetrieveGameOperation` |
| Puertos de salida | `architecture/ports` | `GameRepository`, `LiveGameNotifier`, `MatchDirectory`, `SessionVerifier` |
| Adaptadores de entrada | `infrastructure/websocket`, `infrastructure/adapters/http` | `WebChessServer`, `OperationHandler` |
| Adaptadores de salida | `infrastructure/adapters`, `infrastructure/websocket` | `GameRepository` → `FileGameRepository`, `LiveGameNotifier` → `LiveGameBroadcaster`, `MatchDirectory` → `HttpMatchDirectory`, `SessionVerifier` → `HttpSessionVerifier` |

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

## Modelo de datos

| Entidad | Servicio | Campos principales | Dónde se guarda |
|---|---|---|---|
| **User** (usuario) | Register | `id`, `username`, `email`, `registeredAt` | `users.json` |
| **Credential** | Authentication | `userId`, `username`, `email`, `passwordHash` | `credentials.json` |
| **Token** | Authentication | `value`, `userId`, `expiresAt` (sesiones y recuperación de contraseña) | en memoria |
| **Player** (jugador) | Player | `id` (el mismo que el del usuario), `registeredAt` | `players.json` |
| **Room** (sala) | Match | `code`, `hostPlayerId`, `guestPlayerId`, `status` (`WAITING`, `PLAYING`, `FINISHED`), `matchId`, `createdAt` | `rooms.json` |
| **Match** | Match | `id`, `whitePlayerId`, `blackPlayerId`, `gameId`, `createdAt` | `matches.json` |
| **StoredGame** (partida) | Game | `id`, `moves`, `endReason` (`RESIGNED`, `ABANDONED`, `TIMEOUT`), `winner` | `games/{id}.json` |
| **Move** (movimiento) | Game | `from`, `to`, `promotion` (opcional) | en `moves`, en notación UCI: `"e2e4"`, `"e7e8q"` |

```
  User 1 ── 1 Credential          Room 0..1 ── 0..1 Match 1 ── 1 StoredGame 1 ── * Move
   │                                                  │
   └── 0..1 Player 1 ── * ────────────────────────────┘   (blancas y negras)
```

- Los servicios se relacionan solo por identificadores; ninguno lee los ficheros de otro.
- `endReason` y `winner` solo se guardan si la partida terminó por rendición, abandono o tiempo. El jaque mate y las tablas
  no se guardan: se obtienen al volver a jugar `moves`.

## Reglas de ajedrez implementadas

**El backend es la autoridad.** Cada `MOVE` se valida en GameService, aunque llegue de un cliente modificado. El frontend no
conoce las reglas: solo envía `LEGAL e2` para saber qué casillas resaltar y `MOVE e2 e4` para jugar, y pinta el estado que recibe.

**Validadas en el backend**

| Regla | Dónde |
|---|---|
| Solo se mueven piezas propias | `OwnershipRule` |
| No se capturan piezas propias | `TargetSquareRule` |
| Movimiento de cada pieza, sin saltar sobre otras (salvo el caballo) | `PieceMovementRule` |
| Captura al paso | `PieceMovementRule`, `State` |
| Enroque corto y largo: rey y torre sin mover, camino libre y sin pasar por casillas atacadas | `CastlingRule` |
| No dejar al propio rey en jaque | `SelfCheckRule` |
| Promoción a dama, torre, alfil o caballo | `Board.move` |
| Jaque, jaque mate y rey ahogado | `Board.isInCheck`, `Game` |
| Tablas por triple repetición, por 50 movimientos y por material insuficiente | `Game`, `Board.hasInsufficientMaterial` |

La triple repetición y los 50 movimientos terminan la partida automáticamente, sin que un jugador tenga que reclamarlos.

**No implementadas**

- Tablas de mutuo acuerdo.
- Tablas si se agota el tiempo y el rival no tiene piezas para dar mate: aquí gana siempre el rival.
- Otras posiciones muertas, como un bloqueo total de peones. Solo se detecta el material insuficiente.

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

## Requisitos y versión de JDK

- **JDK 24 o superior.** Los `pom.xml` compilan para Java 24, que es la versión mínima. Los `Dockerfile` usan la 25, que ejecuta
  sin problemas código compilado para la 24.
- **Maven 3.9.** Sirve el que trae IntelliJ; con Docker no hace falta instalarlo.
- **Opción A:** Docker Desktop. No necesita nada más, ni siquiera el JDK.
- **Opción B:** nginx, además del JDK y Maven.
- Un navegador actual.

| Dependencia (backend) | Versión | Uso |
|---|---|---|
| Javalin | 7.2.4 | Servidor HTTP y WebSocket |
| Gson | 2.13.1 | JSON |
| slf4j-simple | 2.0.16 | Logs |
| JUnit 5 | 5.11.4 | Tests |
| AssertJ | 3.27.7 | Comprobaciones de los tests |

El frontend no tiene dependencias: usa los módulos nativos del navegador.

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
   nginx -c "C:\ruta\al\proyecto\nginx\nginx.conf"
   ```
   Para pararlo: `nginx -s stop`.
5. Abre **http://localhost**.

Sustituye `C:\ruta\al\proyecto` por la ruta donde hayas clonado el repositorio; `jwebserver` y `nginx -c` exigen una ruta absoluta.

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

## Contrato de comunicación (API)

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

## Verificación

Comprobaciones hechas el 13/12/2026 sobre un clon limpio de la rama `master` (`git clone` + `docker compose up --build`), en Windows 11
con Docker 29.9 y Chrome. Los pasos en la web se ejecutaron con un script que controla el navegador, con tres sesiones de incógnito
independientes: **ana** (anfitriona), **bea** (rival) y **eva** (espectadora).

### Tests automáticos

| Qué | Resultado |
|---|---|
| `mvn test`, GameService | 32 tests, 0 fallos |
| `mvn test`, RegisterService | 7 tests, 0 fallos |
| `mvn test`, AuthenticationService | 8 tests, 0 fallos |
| `mvn test`, PlayerService | 3 tests, 0 fallos |
| `mvn test`, MatchService | 4 tests, 0 fallos |
| Página de tests del frontend (`/tests/`) | 9 correctos, 0 fallidos |

**Dobles de prueba.** Los puertos permiten probar los casos de uso sin red ni ficheros:
- Backend: `LiveGameServiceTest` sustituye `GameRepository`, `LiveGameNotifier`, `MatchDirectory` y `SessionVerifier` por versiones en memoria.
- Backend: `RegisterUserOperationTest` usa un `CredentialsGateway` que falla a propósito y comprueba que el alta se deshace.
  `LoginOperationTest` y `RegisterPlayerOperationTest` también usan repositorios en memoria.
- Frontend: `Frontend/src/tests/` prueba los casos de uso con `MockBackend`, el mismo adaptador que se usa con `?mock`.

### Funcionamiento normal

| Prueba | Resultado |
|---|---|
| Arrancar desde el clon limpio | Los siete contenedores arrancan y la web responde en `http://localhost` |
| Ana crea una sala y Bea se une con el código | Los dos tableros se abren, Ana con blancas y Bea con negras |
| Partida completa de 15 jugadas | Ana: *¡Ganas! · Jaque mate*. Bea: *Pierdes · Jaque mate*. La sala pasa a `FINISHED` |
| Eva entra con *Mirar* | Ve cada jugada en directo como *Espectador* y, al final, *Ganan las Blancas · Jaque mate* |
| Histórico en *Mis partidas* | Aparece la partida y se puede volver a abrir con su resultado |
| Persistencia: `docker compose restart game match` | `GET /api/games/{id}` devuelve lo mismo que antes y la partida se abre desde el histórico |
| Recuperar la contraseña | El enlace sale en `docker compose logs auth` y se puede entrar con la contraseña nueva |
| Darse de baja | Se cierra la sesión y `GET /api/users/{id}` pasa a devolver 404 |

### Casos de error

| Caso | Petición | Respuesta |
|---|---|---|
| Sin sesión | `POST /api/matches/rooms` sin token | `401` `{"error":"Necesitas iniciar sesión"}` |
| Sala inexistente | `GET /api/matches/rooms/ZZZZ` | `404` `{"error":"Sala no encontrada"}` |
| Unirse a tu propia sala | `POST /api/matches/rooms/{code}/join` | `400` `{"error":"No puedes unirte a tu propia sala"}` |
| Sala llena | `POST /api/matches/rooms/{code}/join` | `409` `{"error":"La sala ya está llena o ha finalizado"}` |
| Movimiento ilegal | WebSocket: `MOVE e2 e5` | `{"type":"error","message":"El movimiento no es válido."}` |
| Mover sin tener el turno | WebSocket: `MOVE e7 e5` (negras) | `{"type":"error","message":"No es tu turno."}` |
| Token falso | WebSocket: `AUTH falso` | `{"type":"error","message":"Sesión no válida o caducada. Vuelve a iniciar sesión."}` |
| Cerrar la pestaña a mitad de partida | — | El rival ve *¡Ganas! · Un jugador se desconectó* y se guarda `"endReason":"ABANDONED"` |

### Ejemplos con curl

```
$ curl http://localhost/api/matches/rooms/G6BW
{"code":"G6BW","hostPlayerId":"c3663912-af6a-4cb3-b1bb-69afaf5cda9d","status":"WAITING","createdAt":"2026-12-13T17:10:48.579155358Z"}

$ curl http://localhost/api/games/e0865d4a-2871-4df3-ae27-24f4c7081ebd
{"id":"e0865d4a-2871-4df3-ae27-24f4c7081ebd","moves":["e2e4","e7e5","g1f3","b8c6","f1c4","d7d6","b1c3","c8g4","h2h3","g4h5","f3e5","h5d1","c4f7","e8e7","c3d5"]}
```

## Limitaciones conocidas

- Faltan algunas reglas de tablas: ver [Reglas de ajedrez implementadas](#reglas-de-ajedrez-implementadas).
- **Persistencia en ficheros JSON, no en una base de datos.** Para el volumen del proyecto basta: no hay que instalar nada y los datos
  se pueden leer a mano. A cambio, no hay transacciones ni consultas eficientes. Como cada repositorio es un puerto, pasar a una base de
  datos supondría escribir otro adaptador, sin tocar el dominio ni los casos de uso.
- **No escala horizontalmente.** La concurrencia se resuelve con `synchronized` dentro de un único proceso por servicio. Con dos copias
  de GameService o MatchService, cada una tendría sus propios bloqueos y sus propias partidas en memoria.
- **Los casos de uso devuelven códigos de estado HTTP** en `Response` (por ejemplo, `Response.error(404, ...)`). Es un acoplamiento leve
  con el transporte, aunque no dependen de Javalin: la traducción la hace `OperationHandler`.
- Las sesiones y el reloj viven en memoria. Si se reinicia AuthenticationService hay que volver a entrar; si se reinicia GameService, las partidas en curso se reanudan desde disco con el reloj de nuevo a 5:00.
- Recargar la página durante una partida cuenta como desconexión, y por tanto como abandono.
- `POST /api/games` no exige sesión. Está pensada para uso entre servicios y no debería publicarse sin autenticación en producción.
