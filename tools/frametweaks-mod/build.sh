#!/usr/bin/env bash
# Java 21, Prism's NeoForge 21.1.262 libraries and the matching CouncilCraft instance.
set -euo pipefail
cd "$(dirname "$0")"
export PATH="/usr/lib/jvm/java-21-openjdk/bin:$PATH"
prism="$HOME/.local/share/PrismLauncher"
mods=${PACK_MODS:-$prism/instances/exosphere-aero-voxy/minecraft/mods}
neo="$prism/libraries/net/neoforged/neoforge/21.1.262/neoforge-21.1.262-universal.jar"
mkdir -p build
out=$(mktemp -d build/classes.XXXXXX)
trap 'rm -rf "$out"' EXIT
unzip -p "$neo" 'META-INF/jarjar/mixinextras-neoforge-*.jar' > build/extras.jar
cp="$(python3 -I ../memtweaks-mod/classpath.py):build/extras.jar"
for jar in "$mods"/{immersive_melodies-*,architectury-*,Emojiful-*,relics-1.*,curios-neoforge-*,simplymore-*,create-1.*}.jar; do
    [[ -f $jar ]] || { echo "Missing $jar" >&2; exit 1; }
    cp="$cp:$jar"
done
javac --release 21 -proc:none -cp "$cp" -d "$out" src/frametweaks/*.java src/frametweaks/mixin/*.java
jar cf build/frametweaks-0.1.0.jar -C "$out" . -C res .
javac --release 21 -proc:none -cp "$out" -d "$out" test/ShortcodeTest.java
java -cp "$out" frametweaks.ShortcodeTest
if [[ ${1:-} == lab ]]; then
    mkdir -p "$out/lab/META-INF"
    unzip -q -j "$mods"/create-1.*.jar "META-INF/jarjar/ponder-*.jar" "META-INF/jarjar/Registrate-*.jar" -d "$out"
    cp="$cp:$out/*:$out"
    javac --release 21 -proc:none -cp "$cp" -d "$out/lab" test/FrameLab.java
    sed '/^\[\[mixins\]\]/,$d;s/frametweaks/framelab/;s/CouncilCraft Frame Tweaks/Frame Lab/' res/META-INF/neoforge.mods.toml > "$out/lab/META-INF/neoforge.mods.toml"
    jar cf build/framelab.jar -C "$out/lab" .
fi
