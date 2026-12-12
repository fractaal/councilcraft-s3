#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
server=${1:-"$HOME/exosphere-aero-lab/lootcheck"}
java=${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}/bin
libs=$(realpath "$server/libraries")
cp="$server/mods/hordium-1.0.3.jar:$(find "$libs" -name '*.jar' ! -name '*-unpacked.jar' ! -name '*-slim.jar' | sort | paste -sd:)"
rm -rf build/classes
mkdir -p build/classes
"$java/javac" --release 21 -proc:none -cp "$cp" -d build/classes src/*.java
"$java/jar" cf build/hordium-waves-1.0.0.jar -C build/classes . -C res .
