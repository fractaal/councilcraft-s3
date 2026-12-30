#!/usr/bin/env bash
# Compile only the production policy and the test doubles. Never put the doubles in the mod jar.
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf -- "$classes"' EXIT
javac --release 21 -proc:none -d "$classes" src/memtweaks/IngredientLists.java test/BurstCheck.java
java -XX:+UseSerialGC -XX:-DisableExplicitGC -Xmx64m -cp "$classes" memtweaks.BurstCheck
