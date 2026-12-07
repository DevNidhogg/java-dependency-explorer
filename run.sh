#!/bin/sh
cd "$(dirname "$0")"
exec java -jar dist/app.jar "$@"
