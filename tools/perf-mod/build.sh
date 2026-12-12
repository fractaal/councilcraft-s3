#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p build/classes
cp="$(python3 -I ../combatkick-mod/classpath.py)"
lwjgl="$HOME/.local/share/PrismLauncher/libraries/org/lwjgl"
cp="$cp:$lwjgl/lwjgl/3.3.3/lwjgl-3.3.3.jar:$lwjgl/lwjgl-opengl/3.3.3/lwjgl-opengl-3.3.3.jar"
/usr/lib/jvm/java-21-openjdk/bin/javac -proc:none --release 21 -cp "$cp" -d build/classes src/ccperf/*.java
/usr/lib/jvm/java-21-openjdk/bin/jar cf ../../mods/ccperf-1.0.0.jar -C build/classes . -C res .
