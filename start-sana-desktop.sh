#!/usr/bin/env zsh
set -e
export JAVA_HOME="$HOME/.local/dev/lib/jvm"
export PATH="$JAVA_HOME/bin:$HOME/.local/dev/bin:$HOME/.local/bin:$PATH"

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "Starting PostgreSQL 16..."
pg_ctl -D "$HOME/.local/pgdata" -l "$HOME/.local/pgdata/postgres.log" status >/dev/null 2>&1 || \
  pg_ctl -D "$HOME/.local/pgdata" -l "$HOME/.local/pgdata/postgres.log" start

echo "Launching Sana Smart Clinic (100% Pure Java 21 Desktop Application)..."
cd "$SCRIPT_DIR/backend"
exec java \
  -Xdock:name="Sana" \
  -Dserver.port=0 \
  -Dloader.main=com.sana.health.desktop.SanaDesktopApplication \
  -jar target/sana-health-1.0.0.jar
