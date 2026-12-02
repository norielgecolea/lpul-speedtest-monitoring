#!/bin/sh
set -eu

DIR=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
LOG="$DIR/speedtest-agent.log"

log() {
  printf '%s %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$1" | tee -a "$LOG"
}

if [ -f "$DIR/agent.env" ]; then
  tmp=$(mktemp)
  tr -d '\r' < "$DIR/agent.env" > "$tmp"
  set -a
  # shellcheck disable=SC1090
  . "$tmp"
  set +a
  rm -f "$tmp"
fi

if [ -z "${BASE_URL:-}" ] || [ -z "${AGENT_KEY:-}" ]; then
  log "BASE_URL and AGENT_KEY are required in agent.env or the environment."
  exit 1
fi

BASE_URL=${BASE_URL%/}
BIN=${SPEEDTEST_BIN:-speedtest}
PAYLOAD=$(mktemp)
trap 'rm -f "$PAYLOAD"' EXIT

if [ -n "${JSON_FILE:-}" ]; then
  cp "$JSON_FILE" "$PAYLOAD"
else
  if ! "$BIN" --accept-license --accept-gdpr --format=json > "$PAYLOAD"; then
    log "speedtest failed. Install Ookla Speedtest CLI and confirm it is on PATH."
    exit 1
  fi
fi

if curl -fsS -X POST "$BASE_URL/api/ingest/reports" \
  -H "Content-Type: application/json" \
  -H "X-Agent-Key: $AGENT_KEY" \
  --data-binary @"$PAYLOAD"; then
  printf '\n'
  log "Posted speed test."
else
  log "Posting the speed test failed."
  exit 1
fi
