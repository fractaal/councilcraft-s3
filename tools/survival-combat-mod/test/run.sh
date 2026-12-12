#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
source ./build.sh
mkdir -p build/check/META-INF
"$java/javac" --release 21 -proc:none -cp "$cp" -d build/check test/CombatCheck.java
cat > build/check/META-INF/neoforge.mods.toml <<'TOML'
modLoader="javafml"
loaderVersion="[4,)"
license="All Rights Reserved"
[[mods]]
modId="combatcheck"
version="1.0.0"
TOML
lab=$(mktemp -d "$PWD/build/lab.XXXXXX")
trap 'rm -rf "$lab"' EXIT
mkdir -p "$lab"/{mods,config}
"$java/jar" cf "$lab/mods/combatcheck.jar" -C build/check .
ln -s "$libs" "$lab/libraries"
cp "$server/eula.txt" "$lab/"
cp "$server/mods/hordium-1.0.3.jar" build/survival-combat-1.0.0.jar "$lab/mods/"
cp ../../config/hordium-common.toml "$lab/config/"
cat > "$lab/server.properties" <<'PROPERTIES'
server-ip=127.0.0.1
server-port=0
online-mode=false
level-type=minecraft:flat
generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains"}
generate-structures=false
PROPERTIES
cd "$lab"
timeout 120 "$java/java" -Xmx2G -XX:ActiveProcessorCount=4 @libraries/net/neoforged/neoforge/21.1.262/unix_args.txt nogui 2>&1 | tee ../check.log
grep -q 'COMBAT CHECK PASSED' ../check.log
