#!/bin/sh
set -eu

exec java $JAVA_OPTS -jar /app/app.jar --spring.profiles.active=fly-release --server.port=0
