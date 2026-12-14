#!/usr/bin/env bash
set -euo pipefail
ENV_FILE="${HOME}/apps/bff.env"
JAR="${HOME}/apps/bff.jar"
LOG="${HOME}/apps/bff.log"
sed -i 's/\r$//' "$ENV_FILE" 2>/dev/null || true
set -a
# shellcheck source=/dev/null
source "$ENV_FILE"
set +a
pkill -f 'bff.jar' 2>/dev/null || true
sleep 1
: > "$LOG"
nohup java -jar "$JAR" >> "$LOG" 2>&1 &
echo "started BFF PID $!"
sleep 12
tail -n 50 "$LOG"
ss -tlnp | grep 8080 || true