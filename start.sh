#!/usr/bin/env bash
# Build (if needed) and run the sandbox server. Needs Java 25 (the pinned Minestom ships Java 25 bytecode).
# In IntelliJ you can skip this and press Play on Main.main(); this is the CLI path.
#
#   ./start.sh                 build if the jar is missing, then run in the foreground
#   ./start.sh --build         force an incremental rebuild first (the dev loop)
#   ./start.sh --verify        clean build with the full test suite
#   ./start.sh --bg            run detached, logging to server/sandbox.log
#   ./start.sh --stop          stop the running server and exit
#   ./start.sh --status        say whether it is up, on which port, and exit
#
# Flags combine: `./start.sh --build --bg` is the usual "restart it with my changes" line.
set -euo pipefail
cd "$(dirname "$0")"

JAR="target/sandbox-minestom.jar"

# Direct connect by default: point a client at localhost:25565 and join.
export SERVER_HOST="${SERVER_HOST:-0.0.0.0}"
export SERVER_PORT="${SERVER_PORT:-25565}"
# Offline mode (no Mojang auth) only boots with ENV=LOCAL. For a public server set ONLINE_MODE=true,
# or VELOCITY_SECRET behind a Velocity proxy, in .env.local. See .env.local.example.
export ENV="${ENV:-LOCAL}"

# --- process control -------------------------------------------------------------------------
# Matched against the exact jar invocation, so this never reaches for an unrelated java process.
running_pid() {
  pgrep -f -- "-jar $JAR" 2>/dev/null | head -1
}

# Identical strings (head textures above all: every placed head holds its own copy) share one array
# in memory.
JVM_FLAGS=(-XX:+UseStringDeduplication)

# SIGTERM, not SIGKILL: the shutdown hook is what flushes every loaded plot to disk, and killing
# outright loses whatever was built since the last autosave. Escalate only if it will not go.
stop_server() {
  local pid
  pid="$(running_pid || true)"
  [[ -n "$pid" ]] || { echo "Not running."; return 0; }
  echo "Stopping sandbox (pid $pid) ..."
  kill -TERM "$pid" 2>/dev/null || true
  for _ in $(seq 1 30); do
    kill -0 "$pid" 2>/dev/null || { echo "Stopped."; return 0; }
    sleep 1
  done
  echo "Did not exit in 30s; killing."
  kill -KILL "$pid" 2>/dev/null || true
}

status_server() {
  local pid
  pid="$(running_pid || true)"
  if [[ -z "$pid" ]]; then
    echo "sandbox: down"
    return 0
  fi
  echo "sandbox: up (pid $pid)"
  lsof -nP -p "$pid" 2>/dev/null | awk '/LISTEN/ {print "  listening " $9}'
}

# --- flags -----------------------------------------------------------------------------------
BUILD=""
BACKGROUND=""
for arg in "$@"; do
  case "$arg" in
    --stop)    stop_server; exit 0 ;;
    --status)  status_server; exit 0 ;;
    --verify)  BUILD="verify" ;;
    --build)   BUILD="incremental" ;;
    --bg)      BACKGROUND="1" ;;
    *) echo "Unknown flag: $arg" >&2; exit 2 ;;
  esac
done

# --- toolchain -------------------------------------------------------------------------------
# Pick a JDK 25 or newer: JAVA_HOME if it qualifies, then common install locations, then whatever
# java is on PATH. macOS `java_home -v 25` happily returns an older JDK when 25 is absent, so every
# candidate is checked for its real major version before it is used.
jdk_major() {
  [[ -x "$1/bin/javac" ]] || return 1
  "$1/bin/javac" -version 2>&1 | sed -n 's/^javac \([0-9]*\).*/\1/p'
}

JH=""
for candidate in \
  "${JAVA_HOME:-}" \
  /opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home \
  /usr/local/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home \
  /usr/lib/jvm/temurin-25-jdk* \
  /usr/lib/jvm/java-25-openjdk* \
  "$(/usr/libexec/java_home -v 25 2>/dev/null || true)"; do
  [[ -n "$candidate" ]] || continue
  major="$(jdk_major "$candidate" || true)"
  if [[ -n "$major" && "$major" -ge 25 ]]; then
    JH="$candidate"
    break
  fi
done
if [[ -n "$JH" ]]; then
  export JAVA_HOME="$JH"
  export PATH="$JH/bin:$PATH"
fi

# Never two at once. Both processes would hold the same SANDBOX_ROOT open and autosave the same
# plots over each other. Stop before building, too: the running JVM loads classes lazily from the
# jar, so swapping it underneath crashes the shutdown hook and the final save never runs.
stop_server

# --- build -----------------------------------------------------------------------------------
# `--build` is the dev loop: recompile what changed, skip tests, go. `--verify` is a clean build
# with the full test suite, for when the tests are the point.
case "$BUILD" in
  verify)
    echo "Building $JAR (clean, with tests) ..."
    ./mvnw -q -e clean package
    ;;
  incremental)
    echo "Building $JAR ..."
    # Offline first: skipping the remote check is most of the time once deps are cached. A
    # dependency change is the one case that misses, so fall back online.
    ./mvnw -q -o package -DskipTests || ./mvnw -q package -DskipTests
    ;;
  *)
    if [[ ! -f "$JAR" ]]; then
      echo "Building $JAR ..."
      ./mvnw -q -o package -DskipTests || ./mvnw -q package -DskipTests
    fi
    ;;
esac

# --- environment -----------------------------------------------------------------------------
# Local config (gitignored). Copy .env.local.example to .env.local and fill it in; anything set
# there reaches the server. In IntelliJ, the server reads .env.local itself.
if [[ -f .env.local ]]; then
  set -a
  # shellcheck source=/dev/null
  source .env.local
  set +a
fi

# Runtime state (worlds/, data/, backups/) lives under SANDBOX_ROOT, kept out of the repo root here.
export SANDBOX_ROOT="${SANDBOX_ROOT:-server}"
# Unshipped features (see util/Preview.java) are on for local runs.
export SANDBOX_PREVIEW="${SANDBOX_PREVIEW:-true}"
mkdir -p "$SANDBOX_ROOT"
LOG="$SANDBOX_ROOT/sandbox.log"

echo "Starting sandbox on $SERVER_HOST:$SERVER_PORT ..."
if [[ -n "$BACKGROUND" ]]; then
  nohup java "${JVM_FLAGS[@]}" -jar "$JAR" > "$LOG" 2>&1 &
  echo "Detached as pid $!, logging to $LOG"
else
  exec java "${JVM_FLAGS[@]}" -jar "$JAR"
fi
