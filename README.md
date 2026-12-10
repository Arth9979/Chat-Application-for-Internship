# Chat Application

A command-line chat application with a server and clients that talk over gRPC.
Several clients can join a single chat room, send messages, see who joins and leaves,
and get the recent history when they connect. Messages are stored in PostgreSQL,
so the history survives server restarts.

Built with **Kotlin**, **Spring Boot**, **gRPC** (protobuf), **PostgreSQL** and **Spring Data JPA**,
using Gradle and Docker.

## Demo

Three clients connected to the same server: alice and Bob in IntelliJ's terminal (left),
and a third user in a separate PowerShell window (right). Everyone sees the same messages
in the same order, along with join and leave notifications. Users who connect later
receive the recent history first.

![Three clients chatting through the server](docs/images/demo-three-clients.png)

Add a new section after "Running the tests", before "Known limitations":
## Inspecting the database

Messages are stored in the `messages` table, which Hibernate creates from the `MessageEntity` class.
The id is assigned by Postgres, and `sent_at` is stored in UTC.

```powershell
docker exec -it chat-postgres psql -U chat -d chat
```

```sql
\d messages
select * from messages;
```

![The messages table in PostgreSQL](docs/images/database.png)

## Architecture

```
 ┌──────────┐   SendMessage (unary)      ┌──────────────────────────────┐        ┌────────────┐
 │ client A │ ─────────────────────────► │            server            │  JPA   │ PostgreSQL │
 │  (CLI)   │ ◄───────────────────────── │   ChatGrpcService            │ ─────► │  (Docker)  │
 └──────────┘   Subscribe (stream)       │     ├─ MessageStore ─────────┼──────► │  messages  │
 ┌──────────┐                            │     └─ MessageBroadcaster    │        └────────────┘
 │ client B │ ◄────────────────────────► │        (SharedFlow)          │
 └──────────┘                            └──────────────────────────────┘
```

- **`SendMessage`** (unary RPC): a client sends a message. The server validates it, saves it
  (the database assigns the id, the server assigns the timestamp) and broadcasts it.
- **`Subscribe`** (server-streaming RPC): a client opens one long-lived stream and receives
  the recent history first, then every new event live: messages, joins and leaves.
- **No gap, no duplicates:** a subscriber starts listening for live events *before* loading the history,
  so nothing sent in between is missed. Anything that appears in both is skipped by message id.
- **Ordering:** saving and broadcasting happen under one lock, so messages are broadcast in id order.
- Join and leave notifications are live only; they are not stored.

## Project structure

| Module | What it contains |
|---|---|
| `proto` | `chat.proto`, the gRPC service and message definitions; generates the Java/Kotlin classes and coroutine stubs |
| `server` | Spring Boot app: the gRPC service, `MessageBroadcaster`, and the `MessageStore` interface with a JPA (Postgres) and an in-memory implementation |
| `client` | Plain Kotlin command-line client (no Spring), using the generated coroutine stub |

## Prerequisites

- **JDK 21**
- **Docker Desktop** (or Docker Engine with Compose), running

Gradle itself does not need installing; the Gradle wrapper (`gradlew`) downloads it.

## Running it

All commands are run from the repository root. On macOS or Linux, use `./gradlew` instead of `.\gradlew.bat`
and the `chat-client` script instead of `chat-client.bat`.

**1. Start PostgreSQL**

```powershell
docker compose up -d
```

This starts Postgres 18 on `localhost:5432` (database, user and password: `chat`).
Data is kept in the Docker volume `chat-data`.

**2. Start the server** (in its own terminal)

```powershell
.\gradlew.bat :server:bootRun
```

Wait for `Started ChatServerApplicationKt`. The gRPC server listens on port `9090`.
The `messages` table is created automatically on the first start.

**3. Build the client**

```powershell
.\gradlew.bat :client:installDist
```

**4. Start two clients** (each in its own terminal)

```powershell
.\client\build\install\chat-client\bin\chat-client.bat alice
```

```powershell
.\client\build\install\chat-client\bin\chat-client.bat bob
```

Usage: `chat-client [name] [host] [port]`. The defaults are: ask for a name, `localhost`, `9090`.
Type a message and press Enter to send it. Type `/quit` to leave.

**Stopping:** `/quit` in each client, `Ctrl+C` for the server, then `docker compose down`.
To also delete the stored history, use `docker compose down -v`.

## Running the tests

```powershell
.\gradlew.bat :server:test

```powershell
.\gradlew.bat :server:test
```

The service tests use the in-memory message store, so they do not need Docker.

## Known limitations

- **Incoming messages can interrupt typing.** A message that arrives while you are typing is printed
  in the middle of your line. What you typed is not lost; press Enter as usual.
  Fixing this needs a terminal UI library.
- **A very slow client can hold up everyone.** Live events go through a shared buffer of 256 events.
  If one subscriber stops reading and falls 256 events behind, sending blocks until it catches up.
  Possible fixes: drop the oldest events for slow clients, or disconnect them.
- **No authentication, and names are not unique.** Anyone can use any name, and two clients can use the same one.
- **No encryption.** gRPC runs in plaintext, which is only suitable for local use.
- **Database errors are not translated.** If the database is down, a client sees a generic `UNKNOWN` error.

## Possible next steps

- Unique usernames and a `/who` command listing who is online
- Private messages
- Integration tests against a real Postgres (Testcontainers)
- Flyway migrations