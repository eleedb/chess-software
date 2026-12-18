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

**Histórico.** *My games*, una partida terminada abierta desde ahí y sus jugadas en PGN (*View PGN*).

![Mis partidas](docs/img/mis-partidas.png)

![Partida terminada](docs/img/partida-terminada.png)

![PGN de la partida](docs/img/pgn.png)

**Espectador.** La misma partida vista por un tercer usuario, que no puede mover.

![Espectador](docs/img/espectador.png)

## Idea propia

### 1. Modo espectador con el mismo código de sala

- **Qué es:** cualquier usuario con cuenta puede ver una partida en directo con el código de la sala, sin ocupar un color.
- **Dónde se ve:** botón *Watch* del lobby. En el frontend, `Lobby.watch`. En GameService, `LiveGame.join` sienta como
  jugador a quien aparece en el Match y deja a los demás como espectadores (`Seats.watch`).
- **Por qué encaja:** el ajedrez también se mira, y así una partida se comparte con el mismo código que ya existe.
  Reutiliza la conexión WebSocket y los mensajes `state` de los jugadores, y las reglas del ajedrez no saben que hay espectadores.

### 2. Reloj y abandono por desconexión

- **Qué es:** cada jugador tiene 5 minutos. El reloj no empieza hasta que los dos están conectados,
  y quien se desconecta con la partida empezada la pierde (al cerrar la página hay 10 segundos para volver).
- **Dónde se ve:** relojes junto al tablero y avisos de *Out of time* y *A player disconnected*. En GameService,
  `ChessClock`, `LiveGame.tick`, `LiveGame.leave` y `EndReason` (`TIMEOUT`, `ABANDONED`, `RESIGNED`).
- **Por qué encaja:** en una partida en línea el rival puede dejar de jugar o irse. Con esto toda partida empezada termina y
  ninguno se queda esperando. Está en `domain/live`, separado de las reglas del ajedrez, que siguen en `domain/rules` y `domain/model`.

### 3. Exportar partidas en PGN

- **Qué es:** cualquier partida del histórico se puede exportar en PGN, el formato estándar del ajedrez, con los jugadores,
  la fecha y el resultado.
- **Dónde se ve:** botón *View PGN* en *My games* (ruta `/pgn` del frontend) y `GET /api/games/{id}?format=pgn` en GameService.
  En el código, el puerto `GameSerializer`, implementado por `PgnGameSerializer`, que usa `SanNotation` para escribir cada jugada.
- **Por qué encaja:** la partida guardada se puede abrir en cualquier programa de ajedrez, como Lichess o ChessBase. Además
  muestra la arquitectura: PGN y FEN son adaptadores de salida detrás de puertos (`GameSerializer`, `PositionSerializer`),
  sin tocar el dominio.

## Arquitectura

Cinco servicios y un frontend web, todos en Java (Javalin) y con arquitectura hexagonal, detrás de un balanceador nginx.
El navegador solo habla con nginx (`http://localhost`). Las páginas las genera el frontend, que a su vez llama a los servicios a través de nginx.

```
  navegador ──HTML y SSE──► nginx :80 ──► Frontend :7075
                                              │
               ┌──────── HTTP/JSON y WebSocket ┘
               ▼
  ┌──── nginx :80 ────┐             SERVICIOS                   PERSISTENCIA (JSON, un volumen por servicio)
  │ /api/games        │── HTTP/JSON ► Game :7070 ───────────────► games/{3 primeros}/{6 primeros}/{9 primeros}/{id}.json
  │ /ws/{gameId}      │── WebSocket ► Game :7070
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
| **GameService** (`Game Service/`) | 7070 | Reglas del ajedrez y almacenamiento de partidas. API REST y WebSocket para jugar en vivo (con reloj y espectadores). | `games/{3 primeros}/{6 primeros}/{9 primeros}/{id}.json` (un JSON por partida: jugadas y, si terminó por rendición/abandono/tiempo, el motivo) |
| **RegisterService** | 7071 | Alta y baja de cuentas. Una cuenta permite ver partidas como espectador. | `data/users.json` |
| **AuthenticationService** | 7072 | Contraseñas (PBKDF2), login/logout, verificación de sesiones y recuperación de contraseña. | `data/credentials.json` (las sesiones van en memoria) |
| **PlayerService** | 7073 | Usuarios que han jugado al menos una partida. Nunca se borran, aunque el usuario se dé de baja. | `data/players.json` |
| **MatchService** | 7074 | Relación entre dos jugadores y su partida (Match) y salas de espera con código. | `data/matches.json`, `data/rooms.json` |

### Arquitectura hexagonal de los servicios

Todos los servicios siguen la misma estructura. Las dependencias van siempre de `infrastructure` hacia `architecture`:
el dominio y los casos de uso no conocen Javalin, Gson ni los ficheros.

- `architecture/model` — entidades del dominio y sus reglas.
- `architecture/domain` — excepciones del dominio. En GameService contiene todo el dominio: `model` (tablero, piezas y partida), `rules` (reglas del ajedrez) y `live` (la partida en vivo).
- `architecture/ports` — interfaces hacia fuera (repositorios, otros servicios).
- `architecture/operations` — un caso de uso por clase (`Operation`).
- `infrastructure/adapters` — implementaciones de los puertos (ficheros JSON, HTTP, PBKDF2...).
- `infrastructure/Main` — monta las piezas y registra las rutas.

GameService tiene además `architecture/application/LiveGameService` (casos de uso de la partida en vivo)
e `infrastructure/websocket` (el protocolo WebSocket).

A continuación, las clases de cada servicio por capa.

**RegisterService** (`software.ulpgc.register`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio | `architecture/model`, `architecture/domain/exception` | `User`, `CredentialsRejectedException`, `ServiceUnavailableException` |
| Casos de uso | `architecture/operations` | `RegisterUserOperation`, `RetrieveUserOperation`, `UnregisterUserOperation` |
| Puerto de entrada | `architecture` | `Operation` (con `Input` y `Output`), `Response` |
| Puertos de salida | `architecture/ports` | `UserRepository`, `CredentialsGateway`, `SessionVerifier` |
| Adaptadores de entrada | `infrastructure/adapters/http` | `OperationHandler`, `JavalinContextInput` |
| Adaptadores de salida | `infrastructure/adapters/persistence`, `.../gateways` | `UserRepository` → `JsonFileUserRepository`, `CredentialsGateway` → `HttpCredentialsGateway`, `SessionVerifier` → `HttpSessionVerifier` (apoyados en `JsonFileStore`, `HttpJsonClient` y `GsonFactory`) |

**AuthenticationService** (`software.ulpgc.authentication`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio | `architecture/model` | `Credential`, `Token`, `PasswordPolicy` |
| Casos de uso | `architecture/operations` | `RegisterCredentialsOperation`, `RemoveCredentialsOperation`, `LoginOperation`, `LogoutOperation`, `VerifySessionOperation`, `RequestPasswordResetOperation`, `ResetPasswordOperation` |
| Puerto de entrada | `architecture` | `Operation` (con `Input` y `Output`), `Response` |
| Puertos de salida | `architecture/ports` | `CredentialRepository`, `TokenRepository`, `PasswordHasher`, `PasswordResetNotifier` |
| Adaptadores de entrada | `infrastructure/adapters/http` | `OperationHandler`, `JavalinContextInput` |
| Adaptadores de salida | `infrastructure/adapters/persistence`, `.../security`, `.../notification` | `CredentialRepository` → `JsonFileCredentialRepository`, `TokenRepository` → `InMemoryTokenRepository`, `PasswordHasher` → `Pbkdf2PasswordHasher`, `PasswordResetNotifier` → `ConsolePasswordResetNotifier` (apoyados en `JsonFileStore`) |

**PlayerService** (`software.ulpgc.player`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio | `architecture/model`, `architecture/domain/exception` | `Player`, `ServiceUnavailableException` |
| Casos de uso | `architecture/operations` | `RegisterPlayerOperation`, `RetrievePlayerOperation`, `ListPlayersOperation` |
| Puerto de entrada | `architecture` | `Operation` (con `Input` y `Output`), `Response` |
| Puertos de salida | `architecture/ports` | `PlayerRepository`, `UserDirectory` |
| Adaptadores de entrada | `infrastructure/adapters/http` | `OperationHandler`, `JavalinContextInput` |
| Adaptadores de salida | `infrastructure/adapters/persistence`, `.../gateways` | `PlayerRepository` → `JsonFilePlayerRepository`, `UserDirectory` → `HttpUserDirectory` (apoyados en `JsonFileStore`, `HttpJsonClient` y `GsonFactory`) |

**MatchService** (`software.ulpgc.match`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio | `architecture/model`, `architecture/domain/exception` | `Room`, `RoomStatus`, `Match`, `ServiceUnavailableException` |
| Casos de uso | `architecture/operations` | `OpenRoomOperation`, `JoinRoomOperation`, `FinishRoomOperation`, `RetrieveRoomOperation`, `RetrieveMatchOperation`, `ListPlayerMatchesOperation`, `FindMatchByGameOperation` |
| Puerto de entrada | `architecture` | `Operation` (con `Input` y `Output`), `Response` |
| Puertos de salida | `architecture/ports` | `RoomRepository`, `MatchRepository`, `GameGateway`, `PlayerGateway`, `SessionVerifier` |
| Adaptadores de entrada | `infrastructure/adapters/http` | `OperationHandler`, `JavalinContextInput` |
| Adaptadores de salida | `infrastructure/adapters/persistence`, `.../gateways` | `RoomRepository` → `JsonFileRoomRepository`, `MatchRepository` → `JsonFileMatchRepository`, `GameGateway` → `HttpGameGateway`, `PlayerGateway` → `HttpPlayerGateway`, `SessionVerifier` → `HttpSessionVerifier` |

**GameService** (`software.ulpgc.chess`)

| Capa | Paquete | Clases |
|---|---|---|
| Dominio: modelo | `architecture/domain/model` | `Board`, `Piece`, `Square`, `File`, `Rank`, `Move`, `State`, `Position`, `Game`, `GameStatus`... |
| Dominio: mover | `architecture/domain` | `MoveAction`: valida la jugada y, si es legal, la añade a la partida |
| Dominio: reglas | `architecture/domain/rules` | `MoveValidator`, `GameReferee` (estado de la partida), `Rule` y sus cinco reglas: `DifferentSquareRule`, `OwnershipRule`, `TargetSquareRule`, `PieceMovementRule`, `SelfCheckRule`. En `rules/piecemoves`, una regla por tipo de pieza más `CastlingRule` y `EnPassantRule` |
| Dominio: partida en vivo | `architecture/domain/live` | `LiveGame`, `ChessClock`, `Seats`, `StoredGame`... |
| Casos de uso | `architecture/application`, `architecture/operations` | `LiveGameService`, `CreateGameOperation`, `RetrieveGameOperation`, `CheckMoveOperation`, `AddMoveOperation` |
| Puertos de salida | `architecture/ports` | `GameRepository`, `LiveGameNotifier`, `MatchDirectory`, `SessionVerifier`, `BoardSerializer`, `StateSerializer`, `PositionSerializer`, `PositionDeserializer`, `GameSerializer`... |
| Adaptadores de entrada | `infrastructure/websocket`, `infrastructure/adapters/http` | `WebChessServer`, `OperationHandler`, `JavalinContextInput` |
| Adaptadores de salida | `infrastructure/adapters`, `infrastructure/websocket` | `GameRepository` → `FileGameRepository`, `LiveGameNotifier` → `LiveGameBroadcaster`, `MatchDirectory` → `HttpMatchDirectory`, `SessionVerifier` → `HttpSessionVerifier`, notación FEN en `infrastructure/adapters/FEN`, PGN en `infrastructure/adapters/PGN` |

**Diagrama de clases de puertos y adaptadores (GameService).** Los puertos son interfaces de `architecture`; los adaptadores de
`infrastructure` los implementan. Las flechas van siempre de `infrastructure` hacia `architecture`, nunca al revés.

```mermaid
classDiagram
    direction TB
    namespace architecture {
        class Operation {
            <<interface>>
            +execute(Input) Output
        }
        class AddMoveOperation
        class RetrieveGameOperation
        class LiveGameService
        class GameRepository {
            <<interface>>
            +load(String) Optional~StoredGame~
            +save(StoredGame)
        }
        class LiveGameNotifier {
            <<interface>>
            +joined(String, Optional~Color~)
            +stateChanged(LiveGame)
        }
        class MatchDirectory {
            <<interface>>
            +playersOf(String) Optional~Players~
        }
        class SessionVerifier {
            <<interface>>
            +userIdOf(String) Optional~String~
        }
        class GameSerializer {
            <<interface>>
            +serialize(StoredGame, String, String, LocalDate) String
        }
        class PositionSerializer {
            <<interface>>
            +serialize(Position) String
        }
    }
    namespace infrastructure {
        class OperationHandler
        class WebChessServer
        class FileGameRepository
        class LiveGameBroadcaster
        class HttpMatchDirectory
        class HttpSessionVerifier
        class PgnGameSerializer
        class SanNotation
        class FenPositionSerializer
    }
    Operation <|.. AddMoveOperation
    Operation <|.. RetrieveGameOperation
    OperationHandler --> Operation : HTTP
    WebChessServer --> AddMoveOperation : MOVE
    WebChessServer --> LiveGameService : AUTH, LEGAL, RESIGN
    AddMoveOperation --> LiveGameService
    LiveGameService --> GameRepository
    LiveGameService --> LiveGameNotifier
    LiveGameService --> MatchDirectory
    LiveGameService --> SessionVerifier
    RetrieveGameOperation --> GameRepository
    RetrieveGameOperation --> GameSerializer
    GameRepository <|.. FileGameRepository
    LiveGameNotifier <|.. LiveGameBroadcaster
    MatchDirectory <|.. HttpMatchDirectory
    SessionVerifier <|.. HttpSessionVerifier
    GameSerializer <|.. PgnGameSerializer
    PositionSerializer <|.. FenPositionSerializer
    PgnGameSerializer ..> SanNotation
    PgnGameSerializer --> PositionSerializer
```

## Frontend

El frontend (`Frontend/`) es una aplicación independiente en Java: un pequeño servidor web (Javalin, puerto 7075) que genera las páginas HTML.
Sigue una arquitectura hexagonal ligera:

```
  web (páginas) ──► application (casos de uso) ──► ports: Accounts, Rooms, LiveGames
                                                            ▲              ▲
                                                     http/HttpBackend  mock/MockBackend
```

| Capa | Paquete (`software.ulpgc.frontend`) | Clases |
|---|---|---|
| Modelo | `architecture/model` | `User`, `Room`, `Match`, `PlayedGame`, `GameState`, `Position`, `PieceType`, `Side` |
| Casos de uso | `architecture/application` | `Lobby` (crear sala, unirse, mirar, histórico), `LiveGame` (elegir casilla, mover, coronar, rendirse; se apoya en `Selection` y `ReceivedState`), `PlayerNames` |
| Puertos de servicio | `architecture/ports` | `Accounts`, `Rooms`, `LiveGames` (con `GameConnection` y `GameListener`) |
| Adaptador de entrada: UI | `infrastructure/web` | `WebServer` (arranque y errores), `AccountRoutes`, `LobbyRoutes` y `GameRoutes` (rutas), `Sessions` (la sesión de cada petición), `UserSession` (lo que se recuerda de cada navegador), `AccountPages`, `LobbyPage`, `GamePage`, `BoardHtml`, `GameScreen` |
| Adaptador de comunicación | `infrastructure/http` | `HttpBackend` (reúne `HttpAccounts`, `HttpRooms` y la partida en vivo), `RestClient`, `WebSocketGameConnection`. Es el único paquete que llama a los servicios. |
| Adaptador de prueba | `infrastructure/mock` | `MockBackend`, `MockGame`: todo en memoria, con un rival automático. No aplica las reglas del ajedrez. |
| Arranque | `infrastructure` | `Main`: elige el adaptador. Es el único sitio que lo conoce. |

**Cómo se actualiza el tablero**

1. Cada casilla es un botón de un formulario: al pulsarla, el navegador envía `square=e2` a `GameRoutes`, que llama a `LiveGame.select`.
2. GameService valida la jugada y avisa por WebSocket al frontend de cada jugador.
3. `GameScreen` envía al navegador solo los trozos de página que cambian (tablero, reloj, aviso...) por **SSE**
   (*Server-Sent Events*: una conexión por la que el servidor escribe al navegador cuando quiere).
4. `live.js`, el único JavaScript del proyecto, pone cada trozo en el sitio del antiguo.

El aspecto, los temas y las animaciones están en `styles.css`. Los sonidos son dos ficheros `.wav` que `GamePage` añade a la página tras cada jugada.

**Cambiar de adaptador.** Con el argumento `--mock` se usa `MockBackend` y la web funciona sin ningún servicio arrancado,
con cualquier usuario y contraseña. Desde la raíz:

```
mvn -pl Frontend compile exec:java "-Dexec.args=--mock"
```

Abre **http://localhost:7075**.

## Modelo de datos

| Entidad | Servicio | Campos principales | Dónde se guarda |
|---|---|---|---|
| **User** (usuario) | Register | `id`, `username`, `email`, `registeredAt` | `users.json` |
| **Credential** | Authentication | `userId`, `username`, `email`, `passwordHash` | `credentials.json` |
| **Token** | Authentication | `value`, `userId`, `expiresAt` (sesiones y recuperación de contraseña) | en memoria |
| **Player** (jugador) | Player | `id` (el mismo que el del usuario), `registeredAt` | `players.json` |
| **Room** (sala) | Match | `code`, `hostPlayerId`, `guestPlayerId`, `status` (`WAITING`, `PLAYING`, `FINISHED`), `matchId`, `createdAt` | `rooms.json` |
| **Match** | Match | `id`, `whitePlayerId`, `blackPlayerId`, `gameId`, `createdAt` | `matches.json` |
| **StoredGame** (partida) | Game | `id`, `moves`, `endReason` (`RESIGNED`, `ABANDONED`, `TIMEOUT`), `winner` | `games/{3 primeros}/{6 primeros}/{9 primeros}/{id}.json` |
| **Move** (movimiento) | Game | `from`, `to`, `promotion` (opcional) | en `moves`, en notación UCI: `"e2e4"`, `"e7e8q"` |

Las partidas se reparten en subcarpetas según los primeros caracteres de su id, para no tener miles de ficheros en una sola
carpeta. Por ejemplo, `games/e08/e0865d/e0865d4a-/e0865d4a-2871-4df3-ae27-24f4c7081ebd.json`.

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
| La pieza tiene que moverse a otra casilla | `DifferentSquareRule` |
| Solo se mueven piezas propias | `OwnershipRule` |
| No se capturan piezas propias | `TargetSquareRule` |
| Movimiento de cada pieza, sin saltar sobre otras (salvo el caballo) | `PieceMovementRule`, que delega en `PawnMovementRule`, `KnightMovementRule`, `BishopMovementRule`, `RookMovementRule`, `QueenMovementRule` y `KingMovementRule` (`rules/piecemoves`) |
| Captura al paso | `EnPassantRule` |
| Enroque corto y largo: rey y torre sin mover, camino libre y sin pasar por casillas atacadas | `rules/piecemoves/CastlingRule` |
| No dejar al propio rey en jaque | `SelfCheckRule` |
| Promoción a dama, torre, alfil o caballo | `Board.move` |
| Jaque, jaque mate y rey ahogado | `PieceMovementRule.isInCheck`, `GameReferee` |
| Tablas por triple repetición, por 50 movimientos y por material insuficiente | `GameReferee`, `Board.hasInsufficientMaterial` |

La triple repetición y los 50 movimientos terminan la partida automáticamente, sin que un jugador tenga que reclamarlos.

**Diagrama de clases de las reglas.** `MoveValidator` exige que se cumplan **todas** sus reglas; `PieceMovementRule` acepta la
jugada si **alguna** de las reglas de pieza la permite. Para añadir una regla basta con crear su clase y ponerla en la lista
correspondiente.

```mermaid
classDiagram
    direction TB
    class Rule {
        <<interface>>
        +isLegal(Move) boolean
    }
    class MoveAction {
        +execute(Move) Game
    }
    class GameReferee {
        +status() GameStatus
        +isInCheck() boolean
        +legalTargets(Square) List~Square~
    }
    class MoveValidator {
        +isLegal(Move) boolean
        +isInCheck() boolean
        +legalTargets(Square) List~Square~
        +hasLegalMoves() boolean
    }
    class PieceMovementRule {
        +isLegal(Move) boolean
        +isAttacked(Board, Square, Color)$ boolean
        +isInCheck(Board, Color)$ boolean
    }
    MoveAction ..> GameReferee : ¿ha terminado la partida?
    MoveAction ..> MoveValidator : ¿es legal la jugada?
    GameReferee --> MoveValidator
    MoveValidator o-- "5" Rule : todas
    Rule <|.. DifferentSquareRule
    Rule <|.. OwnershipRule
    Rule <|.. TargetSquareRule
    Rule <|.. PieceMovementRule
    Rule <|.. SelfCheckRule
    PieceMovementRule o-- "8" Rule : alguna
    Rule <|.. PawnMovementRule
    Rule <|.. KnightMovementRule
    Rule <|.. BishopMovementRule
    Rule <|.. RookMovementRule
    Rule <|.. QueenMovementRule
    Rule <|.. KingMovementRule
    Rule <|.. CastlingRule
    Rule <|.. EnPassantRule
```

**No implementadas**

- Tablas de mutuo acuerdo.
- Tablas si se agota el tiempo y el rival no tiene piezas para dar mate: aquí gana siempre el rival.
- Otras posiciones muertas, como un bloqueo total de peones. Solo se detecta el material insuficiente.

## Cómo funciona una partida

1. **Cuenta**: en la web, *Create account*. RegisterService guarda el perfil y pide a AuthenticationService que guarde la contraseña; si eso falla, deshace el alta. Después se hace login automáticamente. El token de sesión lo guarda el frontend, no el navegador, que solo recibe una cookie.
2. **Sala**: el anfitrión pulsa *Create room* (`POST /api/matches/rooms`) y comparte el código de 4 letras. Juega con blancas.
3. **Unirse**: el rival escribe el código y pulsa *Play* (`POST /api/matches/rooms/{code}/join`). MatchService:
   - registra a ambos como jugadores en PlayerService;
   - crea la partida en GameService;
   - guarda el Match y pone la sala en `PLAYING`.

   El anfitrión, que estaba esperando, lo detecta y los dos abren el tablero.
4. **Play**: el frontend abre, para cada usuario, `ws://localhost/ws/{gameId}` y envía como primer mensaje `AUTH <token>` (el token no va en la URL para que no quede en los logs). GameService comprueba el token con AuthenticationService y pregunta a MatchService quién juega esa partida:
   - los dos jugadores ocupan su color;
   - cualquier otro usuario con sesión entra como **espectador** (botón *Watch* con el código de la sala).

   Cada jugada se valida, se guarda en disco y se envía a todos los conectados. El frontend reenvía cada cambio al navegador por SSE
   (`/game/events`): fragmentos de HTML que `live.js` pone en su sitio, sin recargar la página. El reloj (5 min por jugador) solo corre
   con los dos conectados.
5. **Fin**: jaque mate, tablas, rendición, tiempo agotado o desconexión (abandono). El resultado queda guardado en la partida y el frontend cierra la sala (`/finish`). Desde *My games* se puede volver a abrir cualquier partida para verla, y *View PGN* enseña sus movimientos en texto, con jugadores, fecha y resultado.
6. **Contraseña olvidada**: *Forgot your password?* genera un código de un solo uso (30 min). En desarrollo no se envían emails: el código aparece en la **consola de AuthenticationService**. Se escribe en la web junto con la contraseña nueva.
7. **Baja**: *Delete my account* borra la cuenta y las credenciales. El registro como jugador y sus partidas se conservan.

**Diagrama de secuencia de una jugada.** Ana mueve `e2 e4`; el resultado llega a todos los que están en la partida.

```mermaid
sequenceDiagram
    autonumber
    actor Ana as Navegador (Ana)
    participant FE as Frontend<br/>(GameRoutes, LiveGame)
    participant WS as GameService<br/>WebChessServer
    participant Op as AddMoveOperation
    participant Svc as LiveGameService
    participant LG as LiveGame<br/>(MoveAction, MoveValidator)
    participant Repo as FileGameRepository
    participant BC as LiveGameBroadcaster

    Ana->>FE: POST /game/select square=e2
    FE->>WS: WebSocket: LEGAL e2
    WS-->>FE: {"type":"legal","from":"e2","to":["e3","e4"]}
    FE-->>Ana: SSE: casillas resaltadas
    Ana->>FE: POST /game/select square=e4
    FE->>WS: WebSocket: MOVE e2 e4
    WS->>Op: execute(id, participant, from, to)
    Op->>Svc: check(gameId, participant, move)
    Svc->>LG: check(color, move)
    Note over LG: ¿empezada?, ¿no terminada?, ¿su turno?<br/>MoveAction.execute(move) sin guardar
    alt jugada legal
        Op->>Svc: play(gameId, participant, move)
        Svc->>LG: play(color, move)
        Svc->>Repo: save(snapshot)
        Svc->>BC: stateChanged(live)
        BC-->>FE: WebSocket: {"type":"state", ...} a jugadores y espectadores
        FE-->>Ana: SSE: tablero, reloj e historial
    else jugada ilegal
        LG-->>Op: InvalidMoveException
        Op-->>WS: 400 {"error": "..."}
        WS-->>FE: WebSocket: {"type":"error", ...} solo al autor
        FE-->>Ana: SSE: aviso de error
    end
```

## Requisitos y versión de JDK

- **JDK 24 o superior.** Los `pom.xml` compilan para Java 24, que es la versión mínima. Los `Dockerfile` usan la 25, que ejecuta
  sin problemas código compilado para la 24.
- **Maven 3.9.** Sirve el que trae IntelliJ; con Docker no hace falta instalarlo.
- **Opción A:** Docker Desktop. No necesita nada más, ni siquiera el JDK.
- **Opción B:** nginx, además del JDK y Maven.
- Un navegador actual.

| Dependencia | Versión | Uso |
|---|---|---|
| Javalin | 7.2.4 | Servidor HTTP, WebSocket y SSE |
| Gson | 2.13.1 | JSON |
| slf4j-simple | 2.0.16 | Logs |
| JUnit 5 | 5.11.4 | Tests |
| AssertJ | 3.27.7 | Comprobaciones de los tests |

El cliente HTTP y WebSocket del frontend viene con el JDK.

## Cómo ejecutarlo

### Opción A — Docker (recomendada)

Necesitas Docker Desktop arrancado. Desde la raíz del proyecto:

```
docker compose up --build
```

Abre **http://localhost**. La primera vez tarda unos minutos, porque descarga las imágenes y las dependencias de Maven.

- Ver el código de recuperación de contraseña: `docker compose logs auth`
- Parar: `Ctrl+C` o `docker compose down`
- Borrar también los datos: `docker compose down -v`

Si el puerto 80 está ocupado, cambia `"80:80"` por `"8080:80"` en `docker-compose.yml` y entra por `http://localhost:8080`.

### Opción B — IntelliJ + nginx

1. Abre el `pom.xml` de la raíz como proyecto. IntelliJ carga los seis módulos.
2. Ejecuta estas seis clases `Main` (botón ▶ junto a `main`). El orden no importa:
   - `software.ulpgc.chess.infrastructure.Main` (GameService)
   - `software.ulpgc.register.infrastructure.Main`
   - `software.ulpgc.authentication.infrastructure.Main`
   - `software.ulpgc.player.infrastructure.Main`
   - `software.ulpgc.match.infrastructure.Main`
   - `software.ulpgc.frontend.infrastructure.Main`
3. Instala nginx ([nginx.org/en/download.html](https://nginx.org/en/download.html), versión para Windows). Desde su carpeta, arráncalo con la configuración del proyecto:
   ```
   nginx -c "C:\ruta\al\proyecto\nginx\nginx.conf"
   ```
   Para pararlo: `nginx -s stop`.
4. Abre **http://localhost**.

Sustituye `C:\ruta\al\proyecto` por la ruta donde hayas clonado el repositorio; `nginx -c` exige una ruta absoluta.

Cada servicio guarda sus datos en `data/` (o `games/` en GameService), dentro del directorio de trabajo con el que lo arranques.

Para jugar contra ti mismo, abre una ventana normal y otra de incógnito con dos cuentas distintas.

### Variables de entorno (opcionales)

| Variable | Servicio | Por defecto |
|---|---|---|
| `PORT` | todos | 7070 … 7075 |
| `DATA_DIR` | Register, Auth, Player, Match | `data` |
| `GAMES_DIR` | Game | `games` |
| `AUTH_URL` | Register, Game, Match | `http://127.0.0.1:7072` |
| `REGISTER_URL` | Player | `http://127.0.0.1:7071` |
| `PLAYER_URL` / `GAME_URL` | Match | `http://127.0.0.1:7073` / `:7070` |
| `MATCH_URL` | Game | `http://127.0.0.1:7074` |
| `BACKEND_URL` | Frontend | `http://localhost` |

### Tests

`mvn test` desde la raíz (o *Run tests* sobre `src/test/java` en IntelliJ). Incluye los del frontend.

**Partida por consola (prueba manual del dominio).** `Game Service/src/test/java/tests/ConsoleGameMain.java` es un cliente
para jugar una partida de dos jugadores en la consola, sin servicios, red ni navegador. Usa directamente `MoveAction` y
`GameReferee`, así que sirve para probar a mano las reglas del ajedrez. Para ejecutarlo, abre la clase en IntelliJ y pulsa
el botón ▶ junto a `main`. Cada jugada se escribe como dos casillas (`e2 e4`), con la pieza de promoción opcional al final
(`b7 a8 N`; si no se indica, dama), y `exit` termina la partida. No es un test automático: `mvn test` no lo ejecuta.

## Contrato de comunicación (API)

**Frontend (páginas, puerto 7075)**

Es lo único con lo que habla el navegador. Todas las rutas usan formularios HTML y una cookie de sesión. El token de los
servicios lo guarda el frontend en la sesión del servidor y nunca llega al navegador.

- **Cuenta:** `GET`/`POST /login`, `/register`, `/forgot` y `/reset`. `POST /logout` y `POST /delete-account`.
- **Lobby:** `GET /`, `POST /rooms` (crear sala), `GET /room` (esperar al rival), `POST /room/cancel`, `POST /join`, `POST /watch`,
  `POST /open` (abrir una partida del histórico) y `GET /pgn`.
- **Partida:** `GET /game`, SSE `GET /game/events` (fragmentos de HTML con lo que cambia), `POST /game/select` (`square`),
  `POST /game/promote` (`piece`), `POST /game/resign`, `POST /game/exit` y `POST /theme`.

**Servicios**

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
- `POST /api/auth/password/reset` `{token, password}`. El `token` es el código de recuperación que aparece en la consola de
  AuthenticationService (`docker compose logs auth`), el mismo que se escribe en la página `/reset`.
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
- `GET /api/games/{id}?format=pgn&white=ana&black=bea&date=2026-12-15` — la misma partida en PGN (`{"pgn":"..."}`). Los nombres y la fecha son opcionales.
- `GET /api/games/{id}/moves/check?from=e2&to=e4[&promotion=q]` — dice si la jugada es legal (`{"legal":true}`), sin guardarla.
- WebSocket `/ws/{gameId}` (el primer mensaje debe ser `AUTH <token>`):
  - El cliente envía `AUTH <token>`, `MOVE e2 e4 [Q]`, `LEGAL e2` y `RESIGN`. `MOVE` pasa por `AddMoveOperation`, que comprueba la jugada antes de hacerla.
  - El servidor envía `joined` (`role`: `WHITE`, `BLACK` o `SPECTATOR`), `state`, `legal` y `error` (`{"type":"error","message":"..."}`).
  - `state` llega a todos los participantes cada vez que cambia la partida. Es lo que el frontend usa para pintarla.
    Ejemplo tras `6. Nxe5 Bxd1` (las negras acaban de capturar la dama):
    ```json
    {
      "type": "state",
      "gameId": "3f2b9c1e-…",
      "whitePlayerId": "a1b2…",
      "blackPlayerId": "c3d4…",
      "fen": "r2qkbnr/ppp2ppp/2np4/4N3/2B1P3/2N4P/PPPP1PP1/R1BbK2R",
      "turn": "WHITE",
      "started": true,
      "over": false,
      "status": "ONGOING",
      "winner": null,
      "inCheck": false,
      "whiteTime": 287,
      "blackTime": 291,
      "history": ["e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "d7d6", "b1c3", "c8g4", "h2h3", "g4h5", "f3e5", "h5d1"],
      "capturedByWhite": ["PAWN"],
      "capturedByBlack": ["QUEEN"],
      "lastCapture": {"square": "d1", "piece": "QUEEN", "color": "WHITE"},
      "lastMove": {"from": "h5", "to": "d1"}
    }
    ```
    - `fen` es solo la colocación de las piezas, el primer campo del FEN.
    - `status` vale `ONGOING`, `CHECKMATE`, `STALEMATE`, `INSUFFICIENT_MATERIAL`, `FIFTY_MOVE_RULE` o `THREEFOLD_REPETITION`.
      Si la partida terminó fuera del tablero, vale `RESIGNED`, `ABANDONED` o `TIMEOUT`.
    - `winner` es `WHITE`, `BLACK` o `null`. `whiteTime` y `blackTime` son los segundos que le quedan a cada uno.
    - `history` son las jugadas en UCI. `lastCapture` es `null` si la última jugada no capturó nada, y `lastMove` no
      aparece hasta la primera jugada.
  - `legal` responde a `LEGAL <casilla>` solo a quien lo pidió, con las casillas a las que puede ir esa pieza. Ejemplo con el
    alfil de c4 tras `4. Nc3 Bg4`, la posición de la captura [Tablero](#capturas):
    ```json
    {"type": "legal", "from": "c4", "to": ["f1", "e2", "b3", "d3", "b5", "d5", "a6", "e6", "f7"]}
    ```

## Verificación

Comprobaciones hechas el 17/12/2026 sobre una copia limpia del repositorio (`git clone` + `docker compose up --build`), en Windows 11
con Docker y Chrome. Los pasos en la web se ejecutaron con un script que controla el navegador, con tres sesiones de incógnito
independientes: **ana** (anfitriona), **bea** (rival) y **eva** (espectadora). Los errores que la web no deja provocar (mover una pieza
a una casilla ilegal, token falso...) se probaron enviando los mensajes directamente.

### Tests automáticos

| Qué | Resultado |
|---|---|
| `mvn test`, GameService | 78 tests, 0 fallos |
| `mvn test`, RegisterService | 7 tests, 0 fallos |
| `mvn test`, AuthenticationService | 8 tests, 0 fallos |
| `mvn test`, PlayerService | 3 tests, 0 fallos |
| `mvn test`, MatchService | 4 tests, 0 fallos |
| `mvn test`, Frontend | 26 tests, 0 fallos |

**Dobles de prueba.** Los puertos permiten probar los casos de uso sin red ni ficheros:
- Backend: `LiveGameServiceTest` sustituye `GameRepository`, `LiveGameNotifier`, `MatchDirectory` y `SessionVerifier` por versiones en memoria.
- Backend: `RegisterUserOperationTest` usa un `CredentialsGateway` que falla a propósito y comprueba que el alta se deshace.
  `LoginOperationTest` y `RegisterPlayerOperationTest` también usan repositorios en memoria.
- Frontend: `LiveGameTest`, `LobbyTest` y `WebServerTest` prueban los casos de uso y las páginas con `MockBackend`, el mismo adaptador que se usa con `--mock`.

### Funcionamiento normal

| Prueba | Resultado |
|---|---|
| Arrancar desde la copia limpia | Los siete contenedores arrancan y la web responde en `http://localhost` |
| Ana crea una sala y Bea se une con el código | Los dos tableros se abren, Ana con blancas y Bea con negras |
| Partida completa de 15 jugadas | Ana: *You win! · Checkmate*. Bea: *You lose · Checkmate*. La sala pasa a `FINISHED` |
| Eva entra con *Watch* | Ve cada jugada en directo como *Spectator* y, al final, *Winner: White · Checkmate* |
| Histórico en *My games* | Aparece la partida y se puede volver a abrir con su resultado |
| *View PGN* en *My games* | Muestra la partida en PGN con los jugadores, la fecha y el resultado (`1-0`) |
| Persistencia: `docker compose restart game match` | `GET /api/games/{id}` devuelve lo mismo que antes y la partida se abre desde el histórico |
| Recuperar la contraseña | El código sale en `docker compose logs auth` y se puede entrar con la contraseña nueva |
| Darse de baja | La cuenta se borra y se vuelve a la página de acceso |
| Recargar la página a mitad de partida | La partida sigue donde estaba |
| Captura | Animación en los tres navegadores y sonido |

### Casos de error

| Caso | Petición | Respuesta |
|---|---|---|
| Sin sesión | `POST /api/matches/rooms` sin token | `401` `{"error":"You need to log in"}` |
| Sala inexistente | `GET /api/matches/rooms/ZZZZ` | `404` `{"error":"Room not found"}` |
| Unirse a tu propia sala | `POST /api/matches/rooms/{code}/join` | `400` `{"error":"You cannot join your own room"}` |
| Sala llena | `POST /api/matches/rooms/{code}/join` | `409` `{"error":"The room is already full or has finished"}` |
| Comprobar una jugada ilegal | `GET /api/games/{id}/moves/check?from=e2&to=e5` | `200` `{"legal":false}` |
| Partida inexistente | `GET /api/games/{id}` con un id que no existe | `404` `{"error":"Game not found"}` |
| Movimiento ilegal | WebSocket: `MOVE e2 e5` | `{"type":"error","message":"Illegal move."}` |
| Mover sin tener el turno | WebSocket: `MOVE e7 e5` (negras) | `{"type":"error","message":"It is not your turn."}` |
| Token falso | WebSocket: `AUTH fake` | `{"type":"error","message":"Invalid or expired session. Please log in again."}` |
| Cerrar la pestaña a mitad de partida | — | A los 10 segundos, el rival ve *You win! · A player disconnected* y se guarda `"endReason":"ABANDONED"` |

### Ejemplos con curl

```
$ curl http://localhost/api/matches/rooms/2TKZ
{"code":"2TKZ","hostPlayerId":"4e04c2e8-5c37-48b7-b2c6-70694bc4d2b4","guestPlayerId":"311a00bf-a010-482f-aea0-2930ad5164bf","status":"FINISHED","matchId":"19272d07-fed4-46ae-8cd3-a99a4265d3d4","createdAt":"2026-12-17T20:14:28.596776309Z"}

$ curl http://localhost/api/games/ac61d4bd-2803-42a4-8f1a-eb8e2b656e5f
{"id":"ac61d4bd-2803-42a4-8f1a-eb8e2b656e5f","moves":["e2e4","e7e5","g1f3","b8c6","f1c4","d7d6","b1c3","c8g4","h2h3","g4h5","f3e5","h5d1","c4f7","e8e7","c3d5"]}

$ curl "http://localhost/api/games/ac61d4bd-2803-42a4-8f1a-eb8e2b656e5f?format=pgn&white=ana8293&black=bea8293&date=2026-12-17"
{"pgn":"[Event \"?\"]\n[Site \"?\"]\n[Date \"2026.12.17\"]\n[Round \"?\"]\n[White \"ana8293\"]\n[Black \"bea8293\"]\n[Result \"1-0\"]\n\n1. e4 e5 2. Nf3 Nc6 3. Bc4 d6 4. Nc3 Bg4 5. h3 Bh5 6. Nxe5 Bxd1 7. Bxf7+ Ke7 8.\nNd5# 1-0\n"}

$ curl "http://localhost/api/games/c28c92b9-a45e-4b7d-b1d7-493b1c2861ef/moves/check?from=e2&to=e4"
{"legal":true}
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
- Cerrar la página durante una partida cuenta como abandono si no se vuelve a abrir en 10 segundos.
- El frontend guarda en memoria quién ha entrado y sus partidas abiertas. Si se reinicia, hay que volver a entrar y las partidas en curso se pierden por abandono.
- `POST /api/games` no exige sesión: cualquiera puede crear partidas vacías. Está pensada para uso entre servicios y no debería publicarse sin autenticación en producción.
  `GET /api/games/{id}/moves/check` tampoco exige sesión: cualquiera que conozca el id de una partida puede preguntar si una jugada es legal en ella.
- La interfaz web está en inglés y este README en español. Es una decisión, no un descuido: los textos de la web, los mensajes de error
  de la API y los comentarios del código están en inglés.
