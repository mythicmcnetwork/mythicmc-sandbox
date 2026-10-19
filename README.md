# Sandbox by Vicente_1313

[![CI](https://github.com/mythicmcnetwork/mythicmc-sandbox/actions/workflows/ci.yml/badge.svg)](https://github.com/mythicmcnetwork/mythicmc-sandbox/actions/workflows/ci.yml)

A Minestom server where each player gets their own sandbox: a plot to build in, with members,
WorldEdit-style tools and a menu-driven scripting engine. It ran on the MythicMC network until the
network shut down.

The build tools are a port of [Minikloon](https://github.com/Minikloon)'s Kloon build server
([KloonInnovations/GameServer-Public](https://github.com/KloonInnovations/GameServer-Public)). Big
thanks to him for open-sourcing it. Other credits are [below](#credits).

## Features

### Sandboxes
- Every player owns several sandboxes (`/sandbox`) and grows them from 500 to 1000 blocks across
  with Sandbox Stars, which they earn from new visitors.
- Members with five roles (Guest, Builder, Decorator, Creator, Manager), one-visit invites,
  visitor mode and vanish.
- `/browse` lists public sandboxes best first. Owners can spend stars on a featured spot, and every
  sandbox keeps a guestbook of its visitors.
- Items, effects and gamemode belong to the sandbox you're standing in, so nothing leaks between them.
- Backups you can restore, plus an audit log of who changed what and when.
- Game rules for guest gamemode, fall damage, flight and time of day. PvP can be on or off per
  sandbox, with modern or legacy (1.8-style) combat.
- Regions with their own rules (PvP, building, flight and more), enter and leave logic, and
  resettable areas for mines.

### Build tools
- Selections, including Magic Selection, which picks out a whole object (a tree, a lamp) in one click.
- Fill, replace, copy and paste, move, stack, layer, laser, path, erosion, blend and waypoints.
- Shape brushes: sphere, cube, cylinder, pyramid, dome, disc, walls, spike, diamond, torus and helix.
- Masks, plus patterns (weighted random, grid and gradient), with undo and redo for all of it.
- WorldEdit-style commands: `//set`, `//rep`, `//walls`, `//sphere`, `//cyl`, `//pyramid`,
  `//paste`, `//rotate`, `//flip`, `//mirror`, `//shift` and `//schem`, with saved blueprints.

### No-code scripting
- 20 triggers (interact, attack, proximity, region enter and leave, item use, commands, block break,
  place and redstone power, damage, death, timers and more), 52 actions and 23 conditions.
- Control flow (if, repeat, for each player, delay), variables and math expressions.
- NPCs with skins, movement, particles and branching dialogue.
- Custom items, custom inventory menus, custom `/commands`, block triggers, reusable functions,
  presets and schedules.
- Scripted scoreboards, stats and leaderboards, and placeholders for any text.
- Camera cinematics you can play for visitors.

### Studios and decoration
- A particle studio for effects and trails, and a sound studio for composing note-block tunes.
- Holograms, item frames and paintings.
- A custom head browser backed by [minecraft-heads.com](https://minecraft-heads.com). It needs
  an API key from them, see [Configuration](#configuration).

### Generated worlds
- Up to three large generated worlds per player, with their own terrain generators (biomes, noise
  and surface rules), decorations and blueprints. Worlds are built on entry and unloaded when idle.

### Vanilla gameplay
- Block placement rules, fluids and redstone.
- Chests (including double chests), crafting, furnaces, campfires and the other workstations.

### Server
- English and Spanish. With `SANDBOX_PREVIEW` on, each player gets their client's language.
- A chat filter with your own word lists, and spam protection.
- Online mode or Velocity forwarding, plus offline mode for local testing.

## Sandbox 2.0

Sandbox 2.0 was the next big update, and it was in progress when the network shut down. A lot of
systems were going to be reworked, and it was never finished. This repo is the server as it stood
at that point.

The pieces of 2.0 that already work sit behind `SANDBOX_PREVIEW` (on by default in `start.sh` and
`.env.local.example`):

- Magic Selection and the Path tool
- The Gradient pattern
- The Custom Heads browser (`/heads`). It only works with a
  [minecraft-heads.com](https://minecraft-heads.com) API key in `HEADS_APP_UUID` and `HEADS_API_KEY`.
- Per-player language, picked from the client. The Spanish translation is incomplete.

Expect rough edges there. Set `SANDBOX_PREVIEW=false` to run without them.

## Quick start

You need **Java 25** and a **Minecraft 26.2** client. That's it, Maven comes with the repo.

```sh
git clone https://github.com/mythicmcnetwork/mythicmc-sandbox.git
cd mythicmc-sandbox
./start.sh
```

The first run downloads dependencies and builds the server, which takes a few minutes. When you see
`Sandbox by Vicente_1313 server started successfully.`, open Minecraft, add the server
`localhost`, and join.

Out of the box the server runs in **offline mode for local testing**: anyone can join under any name.
Read [Opening it to players](#opening-it-to-players) before you share the address.

### Just want the jar?

Every change to `main` is built, tested and published on the
[Releases page](https://github.com/mythicmcnetwork/mythicmc-sandbox/releases): **Latest build** tracks
`main`, and numbered releases are the stable ones. Download `sandbox-minestom.jar` into an empty
folder and run it with Java 25:

```sh
ENV=LOCAL java -jar sandbox-minestom.jar
```

`ENV=LOCAL` is offline test mode; see [Configuration](#configuration) for the rest. Settings can also
go in a `.env.local` file next to the jar.

## Installing Java 25

Check what you have with `java -version`. If it says 25 or newer, skip this.

- **macOS:** `brew install openjdk@25`. `start.sh` finds the Homebrew install on its own.
- **Linux:** install a JDK 25 from your package manager, or download Temurin 25 from
  [adoptium.net](https://adoptium.net).
- **Windows:** install Temurin 25 from [adoptium.net](https://adoptium.net) (tick "Set JAVA_HOME"),
  then run the commands in this guide from Git Bash or WSL, since `start.sh` and `mvnw` are shell
  scripts.

## Running the server

`start.sh` builds the server when needed and starts it:

| Command | What it does |
|---|---|
| `./start.sh` | Build if there is no jar yet, then run in this terminal |
| `./start.sh --build` | Rebuild with your code changes first (skips tests) |
| `./start.sh --verify` | Clean build with the full test suite |
| `./start.sh --bg` | Run in the background, logging to `server/sandbox.log` |
| `./start.sh --status` | Is it running, and on which port? |
| `./start.sh --stop` | Stop it cleanly |

Flags combine: `./start.sh --build --bg` rebuilds and restarts in the background.

**Always stop the server with `--stop` or Ctrl+C**, not by killing the process. Shutting down saves
every loaded sandbox; a hard kill loses what was built since the last autosave.

Prefer to manage it yourself? Build once with `./mvnw package -DskipTests` and run
`java -jar target/sandbox-minestom.jar` with your settings in the environment or `.env.local`.

From IntelliJ: open the folder as a Maven project, set the Project SDK to Java 25, open
`src/main/java/com/mythicmc/sandboxmc/Main.java` and press Play on `main()`.

## Configuration

Settings come from environment variables or a `.env.local` file in the repo folder. Start from the
example:

```sh
cp .env.local.example .env.local
```

| Setting | Default | What it does |
|---|---|---|
| `ENV` | `LOCAL` | `LOCAL` allows offline mode for testing |
| `ONLINE_MODE` | unset | `true` checks every player against Mojang, for a public server |
| `VELOCITY_SECRET` | unset | Your Velocity forwarding secret, when running behind a proxy |
| `SERVER_PORT` | `25565` | Port to listen on |
| `SERVER_HOST` | `0.0.0.0` | Address to listen on |
| `SANDBOX_ROOT` | `server` | Folder for worlds, player data and backups |
| `SANDBOX_DEV_ADMINS` | unset | Comma-separated usernames who get the admin tools |
| `SANDBOX_ALLOWLIST` | unset | Comma-separated usernames; when set, only they may join |
| `SANDBOX_LANG` | `en` | Default language, `en` or `es`. With `SANDBOX_PREVIEW` on, players get their client's language |
| `SANDBOX_PREVIEW` | `true` | Turn on newer features that are still being finished |
| `HEADS_APP_UUID`, `HEADS_API_KEY` | unset | Enables the `/heads` browser, using a [minecraft-heads.com](https://minecraft-heads.com) API app |

## Opening it to players

Pick one way for players to connect:

- **Directly:** set `ONLINE_MODE=true` in `.env.local`. Every player is checked against Mojang,
  just like a vanilla server. Forward your port (25565 by default).
- **Behind Velocity:** turn on modern forwarding in Velocity and copy its forwarding secret into
  `VELOCITY_SECRET`. Your Velocity version must support Minecraft 26.2 natively.

Either one overrides offline mode. Run with none of them (and no `ENV=LOCAL`) and the server
refuses to start rather than run unprotected by accident.

Want a private beta first? Set `SANDBOX_ALLOWLIST=YourName,FriendName`.

## Admins

Make yourself admin with `SANDBOX_DEV_ADMINS=YourName` in `.env.local` (comma-separated for more
than one). Admins get the staff tools: `/admin`, `/find`, sandbox reviews, backups and performance
stats. Everyone else is a regular player, and every player can create up to three generated worlds.

## Chat filter

The chat filter reads word lists from `server/data/wordlists/`, one word per line:
`slurs_en.txt`, `blocked_en.txt`, `profanity_en.txt` and the same with `_es`. None ship with the
server, and a missing file just means an empty list, so add your own.

## Your data and backups

Everything the server saves lives in `server/` (or your `SANDBOX_ROOT`):

- `worlds/` the sandboxes and generated worlds
- `data/` players, stars, settings and other saved state
- `backups/` the snapshots players can restore from in-game

To back up the whole server, stop it and copy that folder.

## Troubleshooting

- **"Invalid Version" when joining.** The server accepts exactly one Minecraft version, 26.2. Switch
  your client to it. Behind Velocity, update Velocity so it supports 26.2 natively; ViaVersion can't
  bridge the gap to this server.
- **Server stops with "Auth: no VELOCITY_SECRET and no ONLINE_MODE".** Pick a mode in `.env.local`,
  see [Opening it to players](#opening-it-to-players).
- **`UnsupportedClassVersionError` or "release version 25 not supported".** You're on an older Java.
  Install Java 25 and make sure `java -version` shows it.
- **"Address already in use".** Something else is on the port. Run `./start.sh --status`, or set a
  different `SERVER_PORT`.

## For developers

Built on [Minestom](https://minestom.net), a server library rather than a plugin host, so this is a
plain Java app with a `main()`.

```sh
./mvnw test                 # full test suite
./mvnw test -Dtest=OneTest  # one test class
```

Tests write to `target/test-work` and never boot a real server.

```
pom.xml                   dependencies and the fat-jar build
start.sh                  build and run helper
src/main/java/com/mythicmc/sandboxmc/
  Main.java               entry point; boot/ wires the game modules
  plot/                   per-sandbox inventory, effects, gamemode and world
  house/                  player sandboxes and their world storage
  build/                  creative build suite
  engine/                 no-code engine: behaviours, triggers, conditions, actions, functions
  worldgen/               generated worlds, decorations and blueprints
  block/                  vanilla block rules on top of blocksandstuff
  core/                   menus, holograms, config and auth helpers
src/main/java/net/minestom/   a few reviewed overrides of upstream Minestom classes
src/main/resources/       strings.json (all player-facing text) and assets
```

Save paths go through `SandboxPaths.data(...)`, `.worlds(...)` and `.backups(...)`, never a
hardcoded path.

## Credits

- The creative build suite under `build/` is ported from [Minikloon](https://github.com/Minikloon)'s
  [KloonInnovations/GameServer-Public](https://github.com/KloonInnovations/GameServer-Public),
  MIT License, Copyright (c) 2025 Kloon Innovations inc. Their MIT notice applies to the ported code.
- [Minestom](https://github.com/Minestom/Minestom), the server library this runs on.
- [minecraft-heads.com](https://minecraft-heads.com) for the head catalog behind `/heads` (needs
  your own API key).
- blocksandstuff (`org.everbuild.blocksandstuff`, published at `mvn.everbuild.org`) for vanilla block
  placement, block behaviour and fluids.
- The redstone power network is based on [BasicRedstone](https://github.com/TogAr2/BasicRedstone)
  (MIT, Copyright (c) 2021 Bloepiloepi), and per-house PvP uses
  [MinestomPvP](https://github.com/TogAr2/MinestomPvP).
- Built for the MythicMC network.

## License

**Sandbox by Vicente_1313.** MIT with an attribution requirement, see [LICENSE](LICENSE).

Use it, change it, host it, even commercially. The one condition: keep the credit visible to your
players. That means `/credits` stays in, every player sees the credit once (the first-join welcome
does this), and public pages about your server's gamemode say "Sandbox by Vicente_1313". You may
translate or restyle the credit, not remove or hide it.

Third-party parts keep their own licenses (KloonInnovations build suite and BasicRedstone under MIT,
Minestom under Apache 2.0), with notices in `src/main/resources/META-INF/`.
