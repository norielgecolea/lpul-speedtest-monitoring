#!/bin/sh
set -eu

HOUR=${1:-6}
MINUTE=${2:-0}
DIR=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
chmod +x "$DIR/post-speedtest.sh"
LINE="$MINUTE $HOUR * * * $DIR/post-speedtest.sh"
(crontab -l 2>/dev/null | grep -v "post-speedtest.sh" || true
 printf '%s\n' "$LINE") | crontab -
echo "Scheduled post-speedtest.sh every day at ${HOUR}:$(printf '%02d' "$MINUTE") on this machine's local clock."
