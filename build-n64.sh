#!/bin/sh
set -eu
CDPATH='' cd -- "$(dirname -- "$0")"
engine=../kengine
if [ -f kengine.local ]; then
    IFS= read -r engine < kengine.local || [ -n "$engine" ]
fi
if [ ! -x "$engine/gradlew" ]; then
    echo 'Put the path to your Kengine checkout in kengine.local.' >&2
    exit 1
fi
./gradlew bakeWorld "$@"
exec "$engine/gradlew" -p "$engine" -I "$PWD/n64.init.gradle.kts" \
    -PkengineGameDir="$PWD" -Pkengine.enableNintendo64=true \
    :games:external-astralia:buildN64Z64 "$@"
