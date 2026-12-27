#!/bin/sh
set -eu

if [ "${RELEASE_COMMAND:-}" = "1" ]; then
    exec "$@"
fi

exec java $JAVA_OPTS -Dserver.port="${PORT:-8080}" -jar /app/app.jar "$@"
