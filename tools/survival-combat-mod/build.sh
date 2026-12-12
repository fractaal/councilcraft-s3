#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
server=$(realpath "${1:-$HOME/exosphere-aero-lab/lootcheck}")
java=${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}/bin
libs=$(realpath "$server/libraries")
cp="$server/mods/hordium-1.0.3.jar:$libs/net/neoforged/neoforge/21.1.262/neoforge-21.1.262-server.jar:$(find "$libs" -name '*.jar' ! -name '*-unpacked.jar' ! -name '*-slim.jar' | sort | paste -sd:)"
rm -rf build/classes
mkdir -p build/classes
"$java/javac" --release 21 -proc:none -cp "$cp" -d build/classes src/*.java
"$java/jar" cf build/survival-combat-1.0.0.jar -C build/classes . -C res .
