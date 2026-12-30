# CouncilCraft Season 3: packwiz repo

CouncilCraft season 3 runs BM Exosphere 2 Aero. This is the pack definition, on Minecraft 1.21.1 with NeoForge 21.1.262. It starts from the "BM - Exosphere 2 Aero (Clean) v1.5" build that a friend made, with their 2026-11-10 combat update on top, and adds our sky-island terrain, extra biome mods and a set of cozy mods (farming, cooking, decoration). Pack version `1.5.1+sky.7`.

It holds no mod jars except our own. Every other mod, resource pack and shader is a small `.pw.toml` file that pins an exact version and hash and says where to download it (398 from Modrinth, 119 from CurseForge). Configs, KubeJS scripts, quests and datapacks are real files in the repo.

## What is in the repo

| Path | What it is |
|---|---|
| `pack.toml`, `index.toml` | The packwiz pack and its file index. Rebuilt by `packwiz refresh`. |
| `mods/*.pw.toml` | One file per mod. `side` says where it installs: `both`, or `client` for mods the live server doesn't run (Sodium, Iris and so on). |
| `mods/skyislands-1.0.0.jar` | Our own terrain mod. |
| `mods/combatkick-1.0.0.jar` | Our own client-side combat feel mod (see 1.5.1+sky.4). |
| `mods/memtweaks-1.0.0.jar` | Our own client-side memory and startup mod (see 1.5.1+sky.7 and sky.8). |
| `resourcepacks/`, `shaderpacks/`, `datapacks/` | Metadata for packs hosted on Modrinth, plus the few that exist nowhere else as plain files. |
| `config/`, `kubejs/`, `scripts/`, `defaultconfigs/` | Pack configuration and quests (from v1.5). `config/fml.toml` is left out on purpose, see "Server notes". |
| `global_packs/` | Datapacks and resource packs loaded by the Global Packs mod (see below). |
| `tools/skyislands-mod/` | Source for our terrain mod and a `build.sh`. |
| `tools/combatkick-mod/` | Source for Combat Kick and a `build.sh`, which compiles against a Prism Launcher NeoForge 21.1.262 install. |
| `tools/memtweaks-mod/` | Source for Memory Tweaks and a `build.sh`, built the same way as Combat Kick. |
| [`tools/perf-mod/`](tools/perf-mod/README.md) | CouncilCraft Diagnostics. Opt in with `/ccperf allow` or stop sharing with `/ccperf off`. Since sky.44 the client and server keep every sampled render-thread path when both have updated. |
| `tools/worldgen/` | `settings-archipelago.json` (the island settings in use), the older `settings-lakes.json` and `settings-islands.json`, and `gen_java.py`, which turns settings into the datapack's noise settings. |
| `tools/worldgen-lab/` | A test-server mod with a web viewer for tuning the terrain, plus benchmarks (`/api/tile`, `/api/fullgen`). Run it with `run-lab.sh` on a copy of a server folder, never on the live one. |
| `tools/tests/` | Scripts used to check generated worlds (structure placement, terrain comparison, water). |
| `tools/prism/` | Builds the Prism Launcher instance zip for players. |
| `docs/` | Notes from the friend's v1.5 export. |

Files in `tools/`, `docs/` and `*.md` are listed in `.packwizignore`, so installs don't copy them.

## World generation

Three datapacks touch how the world is built. They are independent, so know which ones are on.

| Pack | Where | What it does |
|---|---|---|
| **Aero Island Structures** (friend's) | `global_packs/required_data/`, always on | Cataclysm, Better Dungeons and other underground structures were being placed at fixed heights (for example y=-30) in the void under the islands. This pack only lets them generate where the world's `final_density` is solid at that spot. |
| **Aero Sky Islands** (ours) | `global_packs/optional_data/`, off by default | An archipelago: islands in a continuous range of sizes from continents to small islets, with lakes, in up to three height layers, and a taller world (build limit y=511). The small islets are spaced so most are within grapple range (64 blocks) of another. Needs `mods/skyislands-1.0.0.jar`. The mod also puts ocean monuments in a few deep lakes (see "Ocean monuments in lakes"). |
| **Aero Mainlands** (friend's, "test") | `global_packs/optional_data/`, off by default | An alternative world shape. It replaces the same `minecraft:overworld` noise settings as Aero Sky Islands, so never enable both. |

### Using Aero Sky Islands: new worlds only
Our pack changes the overworld's height and terrain. On a world that already has chunks, new chunks would not line up with old ones and there would be a hard seam at the border. Only enable it when creating a world.

- **Dedicated server:** before the first start of a new world, copy `global_packs/optional_data/Aero Sky Islands` into `<world>/datapacks/`.
- **Singleplayer:** tick it on the Data Packs screen when creating the world.

To change the islands, edit `tools/worldgen/settings-archipelago.json` and regenerate:
`python3 tools/worldgen/gen_java.py settings-archipelago.json <exosphere overworld.json> out.json`, where `overworld.json` is `data/minecraft/worldgen/noise_settings/overworld.json` from the `exosphere` mod jar. Put `out.json` in the datapack. If the Exosphere mod updates, regenerate against its new file.

## Installing

### Players (Prism Launcher)
1. Download `councilcraft-s3-prism.zip` from the [latest release](https://github.com/fractaal/councilcraft-s3/releases/latest).
2. In Prism: Add Instance, Import, and pick the zip.
3. Launch it. The first launch downloads about 1 GB of mods; if a window lists mods to download by hand, follow its links, put the files where it says, and launch again.

The instance has a pre-launch command that runs the packwiz installer against `https://raw.githubusercontent.com/fractaal/councilcraft-s3/main/pack.toml`, so every launch picks up whatever is on `main`. Memory is set to 6 to 7.25 GB (7424 MB): in play the game keeps about 3.75 GB of live data on the heap (sky.33, measured on a test client on 2026-12-09; 4.5 GB at sky.30), which leaves about 3.5 GB of room for the garbage collector, and the whole process takes about 5 GB more than the heap, so more of a 16 GB machine is left for everything else. Lowering memory in an existing instance is done in Prism (Edit, Settings, Java); a pack update can't change it. The zip itself never needs updating; to make it again, run `tools/prism/make-instance.sh <pack.toml URL> <label>`.

### Dedicated server
In an **empty** folder:
`java -jar packwiz-installer-bootstrap.jar -g -s server <URL of pack.toml>`

Don't run it directly over a live server folder. On a first run the installer writes the pack's version of every config file, which would replace settings tuned on the server. Install into an empty folder, diff it against the live one, and copy over what you want.

### Updating the pack
Change files or run `packwiz update <mod>`, then `packwiz refresh`, bump `version` in `pack.toml`, and publish.

The refresh is needed after any change to a file the index lists, including a config only the server reads: the installer downloads every listed file to every client and checks it against the hash in `index.toml`, so with a stale hash every client's installer reports that file as a failed download (packwiz-installer's hash check; caught before a push on 2026-11-16, so not seen on a real client). To check before publishing, hash each file `index.toml` lists and compare.

## Server notes
- Keep `maxThreads = 1` in the server's `config/fml.toml`. With parallel mod construction, boot deadlocked between `libjf` and Mixin. `libjf` is no longer in the pack, but 1 is the setting every server boot has been tested with. The friend's v1.5 has `maxThreads = -1` in its client config, so the repo ships no `fml.toml` and each side keeps its own.
- Do not add Chunky or C2ME. They break against Sable's chunk hooks.
- On the server, set `timeout=15` in `config/packetfixer.properties`. The pack ships `120`, and on NeoForge Packet Fixer then sends keepalives only every 120 seconds while the server still drops a client it hasn't heard from in 30. Players get "Timed out" while JEI loads after joining.
- Sable sends physics traffic over UDP on the game port, so open the port for UDP as well as TCP.
- `ghosts` and `e4mc` are marked `client`: the live server doesn't run them today. Change their `side` if that should change.
- Distant terrain comes from Voxy, not Distant Horizons. Voxy is Fabric-only, so clients run the original Voxy jar (0.2.16-beta, built for 1.21.11) through **Roxy**, a NeoForge compatibility layer that its author has verified with Forgified Fabric API 0.116.14. **Voxy Server Side** (`side = "both"`) lets the server send distant terrain and generate missing terrain for it. Its server config is `config/vss-server-config.yaml`; it has no reload command, so changes need a restart. Its network channels are optional, so players without Voxy can still join.
- Voxy Server Side's generation loads chunks through the server the way Chunky does. It ran for 25 minutes at 40 chunks at a time on the VM (2026-11-10) without Sable errors, but keep an eye on it.
- **Fractal's Peripherals must reach the server and the clients together.** Its packet channel is required, so the server refuses a client without the mod and a client with it can't join a server without it. Its server settings are in `config/fractals_peripherals-common.toml` on the server only: `contentUrl`, `contentSecret`, `fileServerAddress` and `ingestKey` (0.4.0; `listUrl` is gone). The two secrets, and the attestation key it keeps beside them in `config/`, must never go in this repo.
- **Mind Palace** (`mods/mindpalace-0.1.0.jar`, on both sides; added in 1.5.1+sky.22). `/mindpalace` puts your mind in a creative superflat dimension with its own inventory and save while your body sleeps where you stood; `/wake`, anything that hurts the body, a friend's right-click, dying there or logging out brings you back. The sleeping body is an entity of its own, so a game without the mod can't join a server with it; a game with it joins a server without it (tried in its rig), so the pack can go out before the server's restart. Source, how it works and what was tested: `~/CodeProjects/MinecraftMods/mindpalace` on Ben's machine (`README.md`).
- **Fractal’s Nemeses 0.18.1** replaces 0.12.1 on both sides. Update server and pack together and relaunch. The midgame update adds adaptive boss phases, new siphons, Spite, True Strike and combat warnings. Rending uses at least 20 HP for its percentage calculation. Copy the tested world tier settings into the server's `config/nemesis-server.toml` when upgrading. See `~/CodeProjects/MinecraftMods/nemesis/README.md` for the settings and tests.
- **Midgame update (1.5.1+sky.36)** adds Antarchy, Bosses of Mass Destruction, Born in Chaos, The Bumblezone, Champions Unofficial, Allthemodium (with All the Ores), Oritech: Productive Bees and Thaumaturge. TechKeeper's champion combat settings and XP apply. Champions use the ordinary bag system with no additional bag rolls. Integrated API provides oversized structure blocks. Remove Structure Expansion on both sides because the mods conflict. The operator command `/structure clean` goes away. Apply `defaultconfigs/champions-server.toml` to the existing world's `serverconfig` when installing and include the Aero Champions datapack.
- **Heavier Weapons must be on the server before clients get it.** Its hitstop packet channel is required, so a client with the mod can't join a server without it. The server decides hitstop lengths from its own `config/heavier_weapons.properties`, so copy the pack's version there too.

## Recipe lists released after JEI loads (1.5.1+sky.53, 2026-12-31)

Client only; the server needs nothing. While JEI loads, it reads every recipe's ingredients, and ModernFix caches each
one's list of matching items. In this pack that leaves about 204,000 lists (2.5 million item stacks) that Java kept for
over half an hour, because nothing reads them again. Memory Tweaks now lets go of any burst of
10,000 or more lists made between two ticks, which is what JEI's loading looks like, a minute after it was made.
ModernFix builds a list again when a recipe page asks for it.

Measured with the full pack in a lab client at 7 GB, option off (on an earlier build of the change) and on, after a
full collection: 4,562 to 4,176 MiB of live heap. The memory comes back at a later garbage collection, not at once.
Going through the lists took at most 1.2 ms a tick. There is no matched comparison of frame rate. To turn it off, set
`releaseIngredientLists = false` in `config/memtweaks-client.toml`. The check for which lists are cleared and when is
`tools/memtweaks-mod/test/run-burst-check.sh`.

## Nemesis reunions (1.5.1+sky.49)

Relaunch the pack after the server updates. Nemeses 0.22.0 can also connect before the restart. A rival you defeated or one that killed you can hunt you down later. When you spot it, only you get the camera close-up. Nearby players can see the subtitles and hear it speak. Space or Enter finishes a line or advances the scene. Attacking the rival interrupts the introduction.

Repeated distant arrows can teach a rival Echoing or Overreach. A named rival can try a counter during the fight and keep it if it kills you. Face the incoming return arrow or the mob sending a melee echo and raise a shield before it hits to block it.

## Frame Tweaks (1.5.1+sky.48)

Prism installs [CouncilCraft Frame Tweaks](tools/frametweaks-mod/README.md) on your next launch. It reduces repeated work when the client updates mobs, checks relics and draws changing text. It also limits overlapping boiler hisses to one pair per side per burst. Busy boilers may sound quieter. To restore all four pairs, open Mods → CouncilCraft Frame Tweaks → Config, turn off `limitBoilerHisses` and rejoin the world. No server restart is needed.

## Ranged Overreach and combat timing (1.5.1+sky.47)

Relaunch Minecraft through your launcher for Fractal’s Nemeses 0.21.0.

- **Every Nemeses boss has Greater Overreach.** Each also gets Greater Echoing, Gluttonous or Usurping.
- Land a damaging projectile from outside melee range and watch for the amber chain. You have half a
  second to duck behind cover or blink before the pull starts. Greater can pull you toward a second
  enemy. Once the pull begins, walking and jumping are locked. You can still blink.
- On arrival Plain roots you for one second and Greater for two. Long melee hits still root you
  immediately, with the Greater throw at the end. You can attack or blink while rooted.
  SNARED ends as soon as you can move. Reduced Reach lasts five seconds.
- **SAPPED** means Health Siphon is holding some of your max HP. It drains 3%, 4% or 5% per second
  for five seconds. A damaging melee or projectile hit on the caster interrupts its charge or drain.
  The caster keeps what it already took. Other siphons and Parasitic keep working.
- **Reprisal** spreads the combined damage of your mistimed hits across six rising pulses.
  Leaving the red ring before the first 1.5 seconds still avoids all six.
- **Greater Stalwart** releases a violet Overload wave after 0.8 seconds. It travels 64 blocks in
  two seconds. Jump as the wave reaches you.

## Escaping a fight (1.5.1+sky.46)

Relaunch Minecraft from your launcher to get Fractal’s Nemeses 0.20.0.

- **Reprisal can kill you.** Two mistimed melee hits against the same enemy can mark you.
  Cross the red boundary within 1.5 seconds to avoid the first pulse and its buff purge.
  Getting out after a pulse still cancels the remaining hits.
- **Overreach** catches long melee hits. Lesser still pulls you in. Plain roots you for 0.8 seconds.
  Greater roots you for a second, then throws you toward the enemy at the other end of the second
  amber chain. Blink out during the root to break the chain. The five-second SNARED timer shows how
  long you lose extra reach. You can move again sooner.
- **Silencing** lets your first escape through. When the violet ring appears, you have a second to
  break sight with the caster. Lesser seals the ability you just used for three seconds. Plain seals
  teleports and dashes for three seconds. Greater also seals active spells and lasts four seconds.
- **Echoing** can return a spectral copy of your arrow. The original shot resolves normally.
  Move sideways when the copy launches or get behind cover. Greater aims ahead if you keep moving
  in one direction.

## No Traits and Warded visibility (1.5.1+sky.45)

Relaunch Minecraft from your launcher to get Fractal’s Nemeses 0.19.1.

- **No Traits**. Use Popped Chorus Fruit on an Apothic Spawner to keep its future non-boss mobs
  free of Nemeses traits. Use another Popped Chorus Fruit with Quartz in your offhand to reverse
  it. The Quartz stays in your hand. No AI is a separate upgrade. Normal mob attacks, Champion
  abilities, and loot still work.
- **Warded**. Shields and other combat effects now draw on custom models, including Brutalfly.
  When you aim at an active Greater ward, a small blue shield above your crosshair counts down
  to the opening. It splits and turns gold while the ward is open. Spite can still reflect damage.

## Fractal’s Nemeses 0.19.0 (1.5.1+sky.43)

Relaunch Minecraft from your launcher for this update. The red Reprisal ring gives you 1.5 seconds
to get out. The shared reflected damage allowance now refills by 10% of max health per tick.
It still starts at 40%. Spawner mobs use the ordinary world-tier trait chances by default.

The server can adjust combat settings during play. New warnings reflect the updated timings.
Existing warnings keep the timing you saw when they appeared.

## Boss fixes (1.5.1+sky.42)

Relaunch Minecraft from your launcher to update. Fractal’s Nemeses 0.18.2 fixes missing boss
defenses in Antarchy, Born in Chaos, Deeper and Darker, Eternal Starlight and Thaumaturge.
Existing bosses also get their missing traits when loaded. Tamed Hercules Beetles stay friendly.

## Fractal’s Nemeses (1.5.1+sky.41)

Relaunch Minecraft from your launcher to pick up this update. New enemies that roll traits get
a threat paired with Warded, Stalwart or Undying. The chances of rolling traits stay the same.

A mistimed swing leaves your attack speed alone and reduces outgoing damage instead. Watch
the sword icon for BLUNTED. Breaking a plain ward adds 15 percentage points up to 60% for
1.5 seconds. Hitting a closed Greater ward adds 25 points up to 100% for 3 seconds. Each
mistake refreshes the penalty. The gold opening lets a hit through with any remaining penalty.

Dodge Echoes, jump Stalwart shockwaves and leave the red Reprisal circle. Repeated Greater Echo
hits suppress healing and new absorption until you avoid them for two seconds. Greater Blighting
blocks both in its aura. After a death save, MORTAL shows the three seconds before another save
can trigger.

## True Strike, wards and siphons (1.5.1+sky.40)

Fractal’s Nemeses 0.12.1 runs on both sides. Update the server and relaunch the client together.
The gold eye warns that a hostile mob’s next contact can pierce passive evasion. A successful hit flashes
and shows PIERCED, with absorption and health shown separately. Move clear or raise a shield.

The rates are 5%, 10%, 15%, 20% and 30% from Haven through Pinnacle. Lesser, plain and Greater True Strike
replace those rates with 50%, 75% and 100%. Armor and enchantments can reduce the unblocked damage to a
minimum of 10% on a piercing hit. Absorption takes that damage first. Simply Swords deflection still works.

Every tagged boss now starts with Greater Warded, Purging, Spite and Stalwart. Signature traits and adaptation still apply. A closed ward costs two seconds of
melee recovery. Fully extended Spite thorns still reflect during the gold opening, Stalwart and hit
cooldowns. IMPALED shows absorption and health lost. Lesser and plain stop at 1% health. Greater can
kill, and death saves can still fire. An equipped totem saves you at 1 HP and leaves the remaining
PURGED timer intact. Regeneration, absorption and Second Chance cannot return until PURGED expires.

Watch for the directional glow up to six blocks outside cast range. Once in range, plain charges take
one second and Greater charges take a quarter second. A pink tether and SLUGGISH indicate Attack Speed
Siphoning. Break sight or get more than 12 blocks away. Bosses can learn it from rapid swings.

Within 16 blocks of the nearest player, normal and trial spawners roll traits for hostile mobs at
10%, 25%, 45%, 70% and 100% from Haven to Pinnacle (`spawnerChance`). Spawner health and damage stay unchanged.

## Midgame updates 1.5.1+sky.38 and sky.39

Eternal Starlight adds a dimension. Mowzie’s Mobs adds encounters. Simply More and Too Many Bows add gear.
Simply Tooltips now runs on both sides. Install the six changed jars together, including Fractal’s Nemeses 0.11.1.
Relaunch Minecraft from the launcher to update.

New wild enemies use the nearest player's world tier when they spawn. Set these lists in the server's
`config/nemesis-server.toml` when upgrading. An existing config keeps its old trait chances.

```toml
healthMultiplier = [2.0, 3.0, 5.0, 7.0, 10.0]
attackMultiplier = [2.0, 2.5, 3.0, 4.0, 5.0]
eliteChance = [0.10, 0.16, 0.24, 0.34, 0.45]
```

Greater Ward and Spite can trigger together when you close in or wind up an attack. Gold means you can hit through the
shell. If the thorns are fully extended, you'll still take damage back. A melee swing into the closed Greater
Ward now costs two seconds of recovery. Breaking a Lesser or plain Ward still costs only the hit it absorbs.

The Low VRAM resource pack targets 2 pixels per face on detailed models. Plain blocks and items keep the 16-pixel
target and connected sheets keep their original layout. On a fresh test client the block atlas measured 8192×4096.

## Low VRAM in the midgame update (1.5.1+sky.36)

With the new content, Minecraft allocated an 8192×8192 atlas even after regenerating the pack at the old settings. The Low VRAM pack now targets 16 px for plain block faces and items. Connected sheets retain their original resolution and the model target stays at 4 px per face. The test client allocated 8192×4096 with these settings. Other resource packs can change the result.

## Low VRAM pack keeps plain blocks sharp (1.5.1+sky.34, 2026-12-10)

sky.33's Low VRAM pack capped every block and item image at 32 px. A connected-texture sheet holds many block faces in
one image, so Create's andesite casing, Rechiseled's patterns and the like went to 4 px per face (Ben saw it in his
builds). Fixing only that left the atlas at 8192x8192, because nearly all of the saving came from shrinking textures
below 16 px per face. So the pack now decides by how many texture pixels land on one block face, read from the mods'
block and item models, and follows Ben's rule (2026-12-09): a plain block is recognised by its texture and a modelled
block by its shape, so plain blocks never go below 16 px per face and models give up detail first.

| Kind | Textures | Atlas pixels before | After |
|---|---|---|---|
| Plain blocks: textures that cover whole block faces; high-res ones come down to 32 px per face | 25,311 | 8.4 M | 6.7 M |
| Connected-texture sheets and Chipped's connected tiles: never shrunk | 12,596 | 12.4 M | 12.4 M |
| Model textures: machines, furniture, and textures drawn by code, which are taken to be 16 px per face; down to 4 px per face | 10,310 | 27.2 M | 4.6 M |
| Items: capped at 32 px | 11,672 | 6.0 M | 3.8 M |

54.0 M pixels to 27.5 M, and the game builds an 8192x4096 atlas (Ben's game and the test client both logged it): about
170 MiB less video memory and 128 MB less heap (Voxy's copy of the atlas) than without the pack. Images stay multiples of
16, so the atlas keeps its 4 mipmap levels and Create's machines, mostly 16 px images already, don't change. What does
change, at 4 px per face: Oritech's machines, Handcrafted's furniture, Simple Hats, Cluttered, Steam 'n' Rails' bogeys,
and a few screens and text atlases drawn by code (Bits 'n' Bobs' nixie letters, Mekanism's digital miner screen). Ben
auditioned it in his own game and found the models fine at 4 px. 8 px per face for models would not fit 8192x4096
(32.7 M pixels; 28.8 M already didn't).

**Rebuild it whenever mods with block or item textures are added**, or their textures stay full size:
`python3 -I tools/lowvram/make.py <a folder of the pack's mod jars> <the Minecraft 1.21.1 client jar> "resourcepacks/CouncilCraft Low VRAM.zip"`.
Its last line gives the atlas pixels; above about 28 M the game falls back to 8192x8192 and the pack saves nothing.

## Low VRAM pack on by default, lighter Iron's Spells pages in JEI (1.5.1+sky.33, 2026-12-09)

Client memory. Nothing changes on the server. In a heap dump of the full pack after the same tour as sky.31's, live
heap was 291 MB lower than with sky.32 (4,040 MB to 3,749 MB):

- **The "CouncilCraft Low VRAM" resource pack is on for everyone** (Ben, 2026-12-09: on by default, and players who
  don't like the blurrier textures turn it off themselves). Memory Tweaks adds it to a game's resource packs once, at
  the first launch that has it, saves the options and writes `memtweaks/low-vram-pack-turned-on`; after that it never
  touches the list again, so turning the pack off in Options > Resource Packs keeps it off. With it, the block atlas is
  8192x4096 instead of 8192x8192: half the atlas's video memory, and Voxy's copy of the atlas on the heap went from
  293 MB to 165 MB. The pack was rebuilt from the current mods (2,699 textures shrunk, 54.0 to 22.4 million atlas
  pixels). sky.34 changed how it decides what to shrink, and the rebuild command is there.
- **Iron's Spells' Imbue pages in JEI list each spell once** (`jeiImbueLowestLevelOnly`). Each of the 270 Arcane Anvil
  Imbue pages (one per imbuable item) listed every spell at every level, about 2,000 scrolls and 2,000 imbued items,
  all kept by JEI. Now each spell appears once, at its lowest level: Iron's Spells' JEI data went from 177 MB to 45 MB.
  Looking up (U or R) a higher-level scroll or an item imbued at a higher level no longer finds the Imbue page.

## Memory Tweaks: bundled jars read from disk, smaller Voxy caches (1.5.1+sky.32, 2026-12-09)

Client memory. Nothing changes on the server. In a heap dump of the full pack after the same tour as sky.31's, live
heap was 287 MB lower than with sky.31 (4,327 MB to 4,040 MB):

- **Bundled jars read from disk** (`nestedJarsOnDisk`, which replaces `shareNestedJars`). The JDK reads a jar that sits
  inside another mod's jar whole into memory, once for each of NeoForge's layers; sharing the copies still left 190 MB.
  Memory Tweaks now writes each one to `memtweaks/nested-jars` in the game folder (289 files, 191 MB on disk) and points
  the readers at those files, so none stays in memory. A file is checked against the jar each launch and rewritten if
  it differs; files from older mod versions are deleted. A full resource reload (F3+T) after the move logged the same
  errors as one without it.
- **Voxy section cache 512** (was 1024; Voxy's own is 2048): 258 MB to 130 MB. Voxy reads sections back from its own
  database more often when you turn back toward terrain you've left; how that feels hasn't been tried on a slow disk.
- **Voxy spare section arrays 64** (Voxy's own is 400): at most 16 MB instead of 100 MB of emptied arrays kept for reuse.

The two Voxy settings are now in a `[voxy]` section of `config/memtweaks-client.toml`. NeoForge drops the old
`voxySectionCacheSize` key at the next launch, so every player gets 512, including anyone who had set their own size.

## Memory Tweaks lets go of Mekanism's model event (1.5.1+sky.31, 2026-12-09)

Memory Tweaks' lazy model replacement (`lazyModelReplaceAll`) keeps each mod's model-wrapping function so it can apply
it when ModernFix bakes a model later. Mekanism's function (in the pack since sky.28) holds on to its bake event, and
through it to ModernFix's set of every model location, 2.5 million entries. Kept with the function, that set stayed in
memory for the whole session: 108.5 MB of live heap in a heap dump of the full pack. Once the model events are over
nothing reads it, so Memory Tweaks now empties it then and logs `Model replaceAll: emptied the set of ... model
locations`. In a second dump of the same test, Memory Tweaks held 1.2 MB. None of the mods whose functions are kept
(Mekanism, Display Delight, Fetzi's Asian Deco, Create Thrusters, Icy's Better Horses) reads the event's model map
after the event.

## Compact Crafting's block search (1.5.1+sky.27, 2026-12-03)

Compact Crafting 4.0.1 asks, for every block that is broken or placed, whether a crafting field guards it. It looked for
the field's projectors by reading about 16,000 blocks around the change, and only then asked whether any field held it.
A live nuke (2026-12-03) spent 86% of its freeze there, 5 and a half minutes. The optional mixin
`CompactFieldSearchMixin` in `skyislands` asks the world's active fields first, and leaves the original to run whenever a
field holds the block, so fields behave as before.

Lab, one Oritech low-yield nuke on a block of stone built the same way each time (a nuke's shape is random):

| | Old jar (`b61ffd21`) | With the mixin (`f519eeae`) |
|---|---|---|
| Stone destroyed | 102,255 | 85,158 |
| Time behind, all told | 180 s | 37 s |
| Longest freeze | 50 s | 10 s |
| Time per block of stone | 1.8 ms | 0.4 ms |

With a field in the lab, both jars: a turtle digs inside an idle field, can't inside one that is crafting ("Cannot break
protected block"), can outside it, and a cube broken by that dig no longer crafts. If a Compact Crafting update moves
`FieldHelper.checkBlockPlacement`, the mixin stops applying and the old search comes back.

## What changed in 1.5.1+sky.10 (2026-11-16)
- **Fractal's Peripherals added** (`mods/fractals-peripherals-1.21.1-0.3.3.jar`, on both sides). Screens that a ComputerCraft computer draws on, built from the mod's monitor blocks: several stacked layers with their own opacity, and pictures and clips shown by id, which each player's game downloads for itself (from the Minecraft server's own file server since 0.4.0, from the CouncilCraft website before). Speakers that play sounds the same way, on up to eight channels each (music and an announcement at once), with all speakers playing a sound kept in step and each heard from its own place. 0.3.2 replaced 0.3.1, 0.3.0, 0.2.0 and 0.1.0 here before any of them was released: 0.3.1 made speakers work on a Sable airship, and 0.3.2 fixes a fault that used up the game's sound channels. It is Ben's fork of Tom's Peripherals; the source, the Lua calls and what was tested are in the private repo `fractaal/toms-peripherals-councilcraft` (`councilcraft/README.md`). Screens are self-lit, like a ComputerCraft monitor. 0.3.3 (2026-11-17, the day 0.3.2 went live) gives speakers Sound Physics Remastered's reverb, which they had none of, and makes a speaker fall silent when its last computer is disconnected. A game on 0.3.2 can still join a 0.3.3 server; a game on 0.3.3 hears no speakers on a 0.3.2 server, so the server is updated first. 0.4.0 (2026-11-23) makes the mod keep its own files: the server holds a content store and serves it to players' games itself, a program adds its own pictures and sounds with `fp.put`, and the website is just one service that uploads into it. `fp.list` is gone; a program asks the website for a board's list itself, with a token from `fp.attest`. Nothing a game runs changed, so a 0.3.3 game joins a 0.4.0 server and shows and plays everything (tried in the rig on 2026-11-23); the server went first that day and the pack followed. 0.5.0 (2026-11-23, pack 1.5.1+sky.13) fixes the drawing calls: colours with alpha that blend (`0xRRGGBB` is still solid), everything cut off at a screen's edges instead of raising an error, one `drawText` with size, padding, rotation and unicode options in place of `drawTextSmart` and `drawTextRotated`, and the rest in the mod's README under "Drawing". It also stops a screen throwing errors and freezing when the monitor that holds its GPU is broken, and removes the GPU block and its two chips: a placed one becomes air, the one in the world then being on fractal's airship. Games and the server must both have 0.5.0, so it went out in one sitting. 0.5.1 (2026-12-01, pack 1.5.1+sky.21) stops a clip shown on two layers at once flashing back to its first frame each time it moves on, which made otenlamiughh's screen jitter (`sign.lua` with one background keeps that clip on a hidden layer); it changes only what a game draws, so a 0.5.1 game joins the 0.5.0 server and the server's jar can wait.
- **To put pictures on a wall:** build a flat rectangle of its monitors, put a ComputerCraft computer against any of them, and on the computer run `wget https://councilcraft.filmic.dev/slideshow.lua` and then `slideshow <board name>`. Boards are made on the website, under Updraft Outdoor.
- This release also carries the menu clean-up in the next section, the coaster fix in `skyislands`, and the Loot Recycler and quest-book changes made the same day.

## Old-pack promotion removed from the menus (2026-11-16)
The menus still carried the hosting offer and links of the pack this one started from. Client only; nothing changes on the server. Checked with screenshots of the title, Multiplayer, Options and pause screens in a test launch.

- **BisectHosting Server Integration Menu removed** (`mods/bisect-mod.pw.toml`, `config/bhmenu-client.toml` and its two FancyMenu layouts). It put a "Need a server?" entry in the server list and a "Public Servers" button on the Multiplayer screen, both under the original pack author's partner id.
- **Multiplayer screen** (`mpscreenexosphere.txt`): the "25% Discount Code" line and the "Play Together" link button are gone, and the seven vanilla buttons are back in two centred rows.
- **Main menu** (`Beyond Mines.txt`): the "BM Hub" tile is now a **Mods** tile that opens the mod list, which the main menu had no button for. It keeps its place and picture so the layout is unchanged. The hub screen itself (`beyondmineshub.txt`, its entry in `custom_gui_screens.txt`, the `assets/bm_hub` pictures) is deleted.
- **Pause menu**: "BM: Hub" and "BM: Website" are gone and the rows above moved down to close the gap.
- **Options screen**: the "Beyond Mines" website button is gone, which uncovers the vanilla "Online..." button it sat on.
- **Quest book** (Getting Started chapter): the welcome subtitle reads "Welcome to CouncilCraft Season 3!", the welcome chat message says to ask in chat and no longer links to the original pack's Discord, and the second page of the Hero of the Village quest, about that community's Discord role and donations, is gone. **Not on the live server yet as of this commit:** in multiplayer the quest book comes from the server, so its copy of `config/ftbquests/quests/chapters/getting_started.snbt` and `config/ftbquests/quests/lang/` needs the same three edits and a quest reload before players see them.
- **Left alone:** the credits screen, which names the people who made the original pack.

## What changed in 1.5.1+sky.8 (2026-11-14)
The pack is now called **CouncilCraft Season 3** (`pack.toml`, the game window title, the loading screen's "Finalizing" line, the Prism template). The line under the main menu's buttons reads "CouncilCraft Season 3" in place of the old pack's Discord invite (`config/fancymenu/customization/Beyond Mines.txt`). Quest text, the BM Hub button and the hosting offer on the Multiplayer screen still come from the pack it started from. The rest is client startup time. Nothing changes on the server. Measured with scratch launches of Ben's client, killed at the title screen: 105 s before any of this work, about 62 s with the Memory Tweaks changes below plus the startup agent, and 51.5 s once the agent's class cache is warm.

- **Crash Assistant removed.** It opened a "crashed without a crash report" window whenever the game was closed abruptly, and its messages pointed players at another pack's Discord.
- **Memory Tweaks** (`client`, source in `tools/memtweaks-mod/`) gained startup fixes. Each has a switch in Mods > Memory Tweaks > Config:
  - **Reuse Model Location List** (`reuseModelLocationList`). A list of every block state's model, 2.5 million entries, was built once by ModernFix, once more for each Puzzles Lib mod that uses model events, and again by ModernFix a few seconds later. It is now built once per resource load. About 6 s.
  - **Lazy Model Replacement** (`lazyModelReplaceAll`). Create Thrusters, Fetzi's Asian Deco and Display Delight wrap their models by asking for every model in the game to be replaced, which made ModernFix walk all of them and bake and keep theirs at startup. The wrapping now happens when a model is first baked. About 4.5 s, and those models stay out of memory until needed.
  - **Lazy Model File Entries** (`lazyModelFileEntries`). More Axolotl Variants API loops over the list of model files, and with ModernFix each entry it touched was parsed, so every model file in the game was parsed and thrown away. About 5 s.
  - **Trust EMF Folder Listing** (`trustEmfFolderListing`). Entity Model Features lists its model folders, then still asked every mod pack about each file the listing hadn't found. About 2 s.
  - **Trace log events dropped.** NeoForge built and queued a TRACE line for every event sent to every mod and then discarded them. About 4 s. `-Dmemtweaks.keepTraceLogs=true` turns this off.
  - **Startup Banner** (`startupBanner`). Shows "fractalWARP STARTUP BOOST 9000 ACTIVE" on the first loading screen when the startup agent is loaded, which is now the default. The same switch hides the agent's copy of the banner on the early loading window. After the spinner a clock counts this start against the previous one ("32s / 54s"; red once it runs a quarter past it; "COLD START 32s" while the agent's class cache is being rebuilt, which happens on the first start after any mod change). When the loading screen closes, the menu shows the result in the same spot for about 10 s before it fades: "Started in 54s. Would have taken ~105s.", or "Cold start: took 79s. Your next start should be much faster." Times count from the start of the Java process to the first frame of the menu; the same line goes to the log as `Startup banner: ...`, and a warm start's time is kept in `startupfix/last-start.txt` for the next clock. **The "would have taken" figure is an estimate, not a measurement:** the start's time times 2 with the two JVM flags below, or times 1.75 without them, which are the ratios measured on one machine between the pack before this work (105 s) and after it. It replaced a warm-against-cold comparison, which said little because a cold start already has every fix except the class cache. On the early loading window the clock stands still from about 17 s until the loading screen takes over, because that window stops redrawing once Minecraft owns it.
- **Early loading screen restored.** The pack's settings always asked for Drippy's early loading window (`drippy_early_window`) and carried a finished design for it, but the add-on that provides it was never in the pack, so the game showed no window, then a black one, for the first part of startup. Added **Drippy Early Loading Module** 3.1.5 (`client`), which shows the pack's picture, logo and progress bar from about 2 s after launch, and **Drippy macOS Early Loading Patch** (`client`), because the module draws with OpenGL calls macOS doesn't support. The patch is built for module 3.1.2; 3.1.5's classes are identical, and on Linux it loads and stays inactive, but it hasn't been run on a Mac. Known limit: the module ignores window resizes until Minecraft's main thread starts polling events (about 14 s in), so on a tiling window manager the picture would sit in a corner on a red background until then. The startup agent (below) fixes that.
- **Logging config:** Log Begone's two phrases moved to Async Logger's substring filter (`config/asynclogger.toml`, `config/logbegone.json`). Log Begone compiled a regular expression for every log line.
- **Startup agent** (`mods/startupfix-1.0.0.jar`, source in `tools/startupfix/`). Fixes for things mods cannot reach: the JDK 21 module resolver's cubic loop (about 19 s under G1, 65 s under ZGC), Mixin's opcode-name lookup, Roxy's conversion of Voxy's jar on every launch, a disk cache of transformed classes (about 5 to 8 s; the first launch after any mod change records it, so that one is slower), and the early loading window following resizes from its first frame. It also draws the "fractalWARP" banner on the early loading window.
  - **On by default, no Java arguments.** NeoForge runs the jar's early hook in the first half second of a client launch; the hook starts a short-lived helper Java process that attaches to the game and loads the same jar as a Java agent (about 0.2 s). Measured the same as loading it with `-javaagent`. On a server the hook does nothing.
  - **Opting out:** `enabled=false` in `config/startupfix.properties` (written on the first launch), or name parts in its `off=` line: `resolver, opcodes, roxy, transformcache, earlywindow, earlybanner`.
  - **If attaching fails** (a Java started with `-XX:+DisableAttachMechanism`, or a runtime without the `jdk.attach` module) the game starts as it would without the agent and prints `[startupfix] not active: ...`. Java prints a warning that an agent was loaded dynamically; that is expected.
  - **Two JVM flags are worth about 7 s more** and cannot be set from inside the game: `-XX:SymbolTableSize=4194304 -XX:MetaspaceSize=1g` (after `-XX:+UnlockExperimentalVMOptions`). The Prism template now has them, so new imports get them; an existing instance needs them added by hand in Settings > Java > Java arguments. Scratch launches to the title screen on one machine: about 52 to 54 s with the flags, about 59 to 61 s without, against 105 s before any of this.
  - **Not tested:** Windows and macOS (the attach step and the helper process are plain JDK features, but only Linux was run), and Prism's downloaded Java on those systems. On macOS the early-window parts are skipped.

## What changed in 1.5.1+sky.7 (2026-11-14)
Client memory and startup time. Nothing changes on the server. Measured on Ben's client from heap dumps and launch logs: about 2.4 GB less live heap (8.6 GB to 6.25 GB under ZGC; an estimated 6.7 GB to 4.8 GB under the G1 settings players get) and about 48 seconds less from launch to title screen.

- **Memory Tweaks** (`client`, our own mod, source in `tools/memtweaks-mod/`). Settings are in Mods > Memory Tweaks > Config, which edits `config/memtweaks-client.toml`; the pack doesn't ship that file, so a player's own values survive pack updates. Each part logs what it did under `memtweaks` in `logs/latest.log`, and each can be turned off:
  - **One in-memory copy of each bundled jar** (`shareNestedJars`). NeoForge opens every jar that is bundled inside another mod's jar up to three times, and the JDK reads each one fully into memory. This points the duplicates at one copy: 351 MB freed.
  - **Voxy section cache size** (`voxySectionCacheSize`, default 1024). Voxy hard-codes 2048 recently used world sections at about 262 KB each and never shrinks the cache. 1024 saves about 270 MB; raise it if you have memory to spare.
  - **Entity textures out of the block atlas** (`entityTexturesOutOfBlockAtlas`). The Grappling Hook mod's atlas file adds the whole `entity` texture folder to the block atlas, and a folder entry applies to every mod, so 42 of the atlas's 99 megapixels were other mods' entity textures. This limits that one entry to the Grappling Hook mod's own two textures. The atlas goes from 16384x8192 to 8192x8192, which also halves Voxy's in-memory copy of it and the video memory the atlas takes. If something that used to render shows the purple and black missing texture, turn this off and press F3+T.
  - **Shared model faces** (`shareIdenticalQuads`). 74% of the 5.8 million baked model faces were exact copies of another, because models for different states of a block repeat the same faces. This keeps one of each: about 300 MB. If blocks render with wrong or missing faces, turn this off.
- **MoreCulling removed.** On every resource load it asked for the baked model of every non-solid block state on the main thread: 41 seconds of each launch, and it defeated ModernFix's build-on-first-use for models and block shape caches. Without it, live heap is 1.15 GB lower. What it gave in return was extra hidden-face culling on non-solid blocks, leaves and item frames; Ben saw no frame rate difference without it.

## What changed in 1.5.1+sky.6 (2026-11-14)
Combat Kick (`client`) and the grappling hook.

- **Settings in game:** Mods > Combat Kick > Config edits `config/combatkick-client.toml`. The pack no longer ships that file, so NeoForge writes it with Combat Kick's defaults (which now include the pack's `strength = 0.5`) and a player's own edits survive pack updates.
- **Heavier Weapons' screen shake** has its own slider there, "Heavier Weapons Screen Shake" (`heavierWeaponsShake`, 0 turns it off). It multiplies the shake Heavier Weapons already applies (1.5x in its config), and like Combat Kick's own kick it also follows the vanilla Screen Effect Scale slider.
- **Punchier grappling hook** (`config/grapplemod-common.json` and `grapplemod-properties.json`, server and clients): climbing the rope with sneak+W/S is twice as fast (`climbSpeed` 0.3 to 0.6 blocks per tick), W/A/S/D builds swing momentum 1.5 times as fast (`playerMovementMultiplier` 1.0 to 1.5, the mod's cap is 2), and the hook flies at 4.5 blocks per tick instead of 2.9 (a 64-block throw in about 0.7 s instead of 1.1 s; the cap is 5). Hooks customised at the modifier block keep their own values.
- **Kill insignia back to 1x** of the GUI scale, from 1.25x: the diamond, the portraits and the `xN` counter. The hearts line and the combat report stay at normal text size, as before.

## What changed in 1.5.1+sky.5 (2026-11-13)
Combat Kick (`client`, source in `tools/combatkick-mod/`) now rewards kills, tuned by Ben in singleplayer. Settings are in `config/combatkick-client.toml`; NeoForge reloads it while the game runs. Nothing changes on the server.

- **Kill insignia** above the hotbar when you kill a hostile mob: a diamond with the mob's portrait crossed out, and the other mob types from the streak orbiting it. It grows more elaborate and hotter in colour (white, yellow, orange, red) as the streak builds. Each kill fires a lens-flare starburst and a diamond pulse, both bigger with the streak (capped at x40), and an XP ding that rises in pitch, with an echo.
- **Streak counter** (`xN`) that jumps in size on each kill and eases back, and a running count of the hearts of damage you've dealt under it. Damage counts only your own hits: each drop in a mob's health is matched to the hits the server reported just before it.
- **Streak window**: 5 s after one kill, growing to 15 s at x20. The insignia stays up for the whole window and fades in its last second; then a combat report fades in, e.g. `x47 KILL STREAK | TOTAL DAMAGE 147.5` and a heart. The timers stop while singleplayer is paused.
- **Ragdoll hits**, only with Physics Mod ragdolls installed (not part of the pack): the killing swing drives the body part it struck, the way the swing was going, and the rest of the body follows through its joints. Without Physics Mod these hooks are skipped.

## What changed in 1.5.1+sky.4 (2026-11-13)
Combat feel, tuned by Ben in singleplayer. Measured over 90 s of fighting with Java Flight Recorder, the three mods below plus Physics Mod took about 2% of the render thread, less than Better Combat itself.

- **Better Combat – Heavier Weapons** (`both`): hitstop. On a hit the swing animation and the struck mob freeze for a few ticks, the mob's knockback is held until the freeze ends, and the camera jitters. Lengths per weapon category in `config/heavier_weapons.properties`, about 1.5 times the mod's defaults (sword 4 ticks, claymore 9, hammer and greathammer 10, crits +4), plus Simply Swords' greataxe, greathammer, warglaive and chakram, which the mod doesn't list. Its sound is on, camera shake 1.5×, mob shake 3×.
- **BloodyParticles!** (`client`): per-mob blood on hit. 3× particles, 4× on crits, the bloodier low-health overlay.
- **Combat Kick** (ours, `client`, source in `tools/combatkick-mod/`):
  - Each Better Combat hit kicks the camera in the direction of the swing (read from the attack animation's name), and a damped spring sways it back. Slower weapons, combo finishers, crits and multi-target hits kick harder, and kicks stack to a cap. It moves only the view, never your aim.
  - Heavier Weapons zeroes WASD input during hitstop, which also cancels sprinting. Combat Kick puts the input back, so you keep moving and sprinting through the freeze.
  - Tuned in `config/combatkick-client.toml` (shipped at `strength = 0.5`; from sky.6 that's the built-in default and the file isn't shipped); NeoForge reloads it while the game runs.
- **KubeJS web server off** (`kubejs/config/web_server.json`): its accept loop kept a whole CPU core busy on Ben's client.
- Physics Mod ragdolls were tried alongside and are Ben's own client addition, not part of the pack.

## What changed in 1.5.1+sky.3 (2026-11-12)
All of it is in the terrain mod and the Aero Sky Islands datapack, and it needs a new world.

- **Rivers pick their own course.** A river now searches for a route through low ground from open water near its lake's middle, is smoothed into curves, meanders, changes width, and cuts through every island it crosses. Banks have uneven slopes. Structures are not placed within 20 blocks of a river.
- **Lake chains** (the `chains` object in the archipelago settings): a lake can drain into a lower neighbour's lake instead of off the edge, across a bridge of land where there is open sky between the islands, gently or as a waterfall off a ledge.
- **Land bridges** (the `landBridges` object): natural stone arches between neighbouring main islands, wide enough to ride a horse across. Each island bridges to its best neighbour and sometimes a second, which makes chains and branches, not a mesh. A bridge is broad and deep where it leaves each island and slender in the middle.
- **Structures over open sky** (`StructureFootings` in the mod):
  - A surface structure that used to land on the bottom of the world is planned at a made-up ground height, about the height of the islands in that part of the sky, and gets an island of its own under it. In a 784-block lab area this took the structure count from 66 to 71 or 72 and cost no measurable chunk speed.
  - An underground structure floating in the open gets a mass of rock under it.
  - Support pillars with no land to stand on are cut. They used to run to the bottom of the world.
  - `-Dskyislands.structureIslands=false` turns off the made-up ground and the islands, `-Dskyislands.structureFootings=false` all of it.
- **Fixes:** river water no longer hangs in the air off an island's edge where the game blends a bank away, and a land bridge no longer loses 64-block stretches (bridge tiles shared cache keys).
- **Grappling hook** (config): keeps your momentum after you let go, and its horizontal speed cap is doubled to 8 blocks per tick.

Not checked: none of the 1.5.1+sky.3 terrain has been timed on the VPS yet; the lab numbers are from a desktop.

## What changed in 1.5.1+sky.2
- **Terrain:** the archipelago settings replace the lakes settings. Small islets are 1.5 times as dense as in the first archipelago test, so the median gap to the nearest islet is 20 blocks. A bug that clipped about a fifth of the islet land is fixed.
- **Biome mods:** TerraBlender, Oh The Biomes We've Gone (with Oh The Trees You'll Grow), Nature's Spirit, Geophilic and RoadWeaver. Countered's Terrain Slabs was tried and dropped: it cost about a fifth of chunk generation time (see the speed table).
- **Rivers and banks are ours; Streams Reflowing is gone (2026-11-12).** On our islands Streams carved almost no streams: in a 656-block lab area, its carving on against off differed by about 900 water columns of puddles and no flowing water, and no setting changed that (any biome as a mouth, joining dead ends, a real land-height estimate, sea level at y 150, planning first, 3x wetness). Instead the terrain mod gives each lake island an outflow river (the `rivers` object in the archipelago settings): a channel from the lake across its low side to the island's edge, cutting a gorge where the land is higher, with the water a block lower every 3 to 6 blocks so it runs as flowing water once the chunk ticks and pours off the edge as a waterfall. The mod's `banks` and `bank_plants` features (added to overworld biomes by the datapack's biome modifiers) dress every water edge in rings of biome materials (bed, waterline, bank, outer ring) and add grass, ferns, sugar cane, seagrass and lily pads. In the lab, 64 chunks around a river matched with the generation shortcuts on and off, and dropping Streams gives back its 10-17% of chunk generation time.
- **Cozy mods:** the Let's Do family (Farm & Charm, Meadow, Vinery, Beachparty, Alpine Whispers, Camping, Furniture, Hearth & Timber, HerbalBrews, Lili's Pottery, WilderNature, Corn Expansion and the Farm & Charm compat add-ons), Farmer's Delight add-ons (Chef's Delight, End's, Expanded, Nature's and Ocean's Delight, Farmer's Knives), decoration mods (Handcrafted, Cluttered, Twigs, Macaw's Paths and Pavings, Paintings and Holidays, Fairy Lights, Fetzi's Asian Decoration, Dusty Decorations, Diagonal Windows, Sooty Chimneys, Supplementaries Squared, Dark Paintings, Perfect Plushies, Simple Hats), animal mods (Friends For Life, Icy's Better Horses, More Axolotl Variants, Animal Feeding Trough, No Animal Tempt Delay), farming tweaks (Crops Love Rain, Grass Seeds, Universal Bone Meal, Smarter Farmers), and Sit, Spud's Shops, Storage Labels, Stack Refill, Block Runner, ColoredWater, Modonomicon and Typewriter Day Counter. Client-only: 3D Skin Layers, Subtle Effects, Sound Physics Remastered, the Fresh Animations packs, Fancy Beds, Better Grass, Bushy Pink Petals, Create Touch-Ups and two shader packs.
- **Forgiving Void:** falling into the void drops you back from y=520 above your last solid ground (`config/forgivingvoid-common.toml`). Landing does damage equal to your full health (`RELATIVE_MAX`, 100%), so you survive only by landing in water, clutching a water bucket or reducing the damage (Feather Falling, Protection). A gravestone keeps your items if you die.
- **Removed:** `libjf` and Respackopts, which deadlocked the client on most launches. The Bushy Pink Petals resource pack was written for Respackopts. Without it, the pack applies all of its model changes and has no option screen.
- **Left out on purpose:**
  - `[Let's Do Addon] Compat`: its recipe mixin crashed datapack loading ("Not a JSON Object: null").
  - Let's Do BloomingNature and Biolith: Biolith's feature sorter and Oh The Biomes We've Gone's FeatureRecycler crashed the first chunk generation ("Index 11 out of bounds for length 11").
- **Pinned versions:** Stack Refill stays on 6.1, because 6.2 needs Collective 8.61 and the pack has 8.57. More Axolotl Variants and its API are pinned to their NeoForge builds, because Modrinth tags the Fabric jars for both loaders.
- Typewriter Day Counter is a datapack, so it lives in `global_packs/required_data/` instead of `mods/`.
- `kubejs/server_scripts/homestead_compat.js` (ported from the Homestead modpack) lets Farm & Charm flour and Create wheat flour be crafted into each other, because each mod's recipes only accept its own.

## What changed from the previous Aero build
- **Removed (22 mods):** Refined Storage and its add-ons, Integrated Dynamics and its add-ons (Integrated Crafting, Terminals, Tunnels, Cyclops Core, Common Capabilities), LaserIO, Super Factory Manager, Retro Factory Manager, Tempad, Simple Teleporters, Tele Pastries, Cable Tiers, Extra Disks, Create Rail Grinding, Resourceful Config, RS Infinity Booster, RS Polymorph and Replication RS2 Bridge. A world that has items or networks from these will lose them.
- **Added (37 mods):** mainly the dungeon and structure mods (Dungeon Crawl, Yung's Better Dungeons and Nether Fortresses, Dungeons and Taverns, Golem Dungeons, Raided), Iron's Spells 'n Spellbooks with Cataclysm Spellbooks and related libraries, Compact Machines, Toms Storage, Cooking for Blockheads, Comforts, Create Central Kitchen, Bountiful, plus performance mods (Noisium, More Culling, Let Me Despawn, Accelerated Decay). `libjf` goes from 3.17.4 to 3.17.7.
- **Quests:** 31 quests repaired, and new Aero Field Guide, Aero Workshop, Bounty Board, Iron's Spells and Traveler's Quest chapters. See `docs/EXPORT-CLEANUP-v1.5-from-friend.md`.
- **Combat update (2026-11-10, pack 1.5.1):** adds Hordium 1.0.3 (random raids) and Enhanced Celestials 2 (Core 2.0.3.4 and Default Lunar Events 2.0.1.4, with CorgiLib and Data Anchor), the `Aero Combat` datapack and resource pack in `global_packs/required_*`, `config/hordium-common.toml`, and six updated quest files. Aero Combat defines five craftable Gate Pearls (Gateways to Eternity) and five Hordium raids that unlock from world day 7 to 20 on moon phases 2 and 6. It also makes blood moons 1.5 times as dangerous and keeps them off those phases. The friend's notes are in `docs/COMBAT-UPDATE-2026-11-10-from-friend.md`. Their Apotheosis final-wave idea is not implemented.

## What was checked
All of this ran on a test server built from these mods with our terrain.

- The server boots with the v1.5 server-side mod set and our terrain mod.
- **Noisium and our terrain:** generated the same area with and without Noisium. Terrain shape and lake water were identical (98.3% of columns matched, and the same 98.2% matched between two runs with no change at all; the rest were tree and boulder placement). Our lake-water mixin still works with it.
- **Speed:** a 64-chunk pre-generation ran at 149 to 159 chunks per second between 32 and 62 chunks out with Noisium, and 148 to 155 without it, so Noisium makes no measurable difference here. The previous build measured 121 to 137 chunks per second at 54 to 116 chunks out.
- **Structure fix on our terrain:** without it, 8 of 10 Better Dungeons small dungeons had little or no ground under them, and the Ancient City (y -52 to -22) and Cataclysm's Ancient Factory (y -31 to 0) sat far below every island. With it, the three small dungeons that generated in a 1.5 km square all had ground under at least 56% of their footprint. The cost is that these structures become much rarer: about 27 times fewer small dungeons per chunk (3 in 9,216 chunks against 10 in 1,133), the nearest Better Dungeons skeleton dungeon moved from 45 to 2,848 blocks from spawn, the nearest Ancient City from 473 to 4,945, and the nearest Ancient Factory from 6.6 km to 34 km. The Amethyst Nest was 21.6 km away without the fix and wasn't found within the search range with it, and the Soul Black Smith wasn't found in either.
- **Repo itself:** every metafile parses, there are no duplicate filenames, the server-side set matches the server that booted, and all 393 Modrinth download links return 200 with the right file size.

- **Combat update on the test server:** boots with no new errors. Gateways registered 17 gateways (12 before, plus the 5 new ones), and Hordium loaded 8 raids (its 3 samples plus the 5 new ones). All 18 modded mobs the new definitions use (Cataclysm, Iron's Spells, Friends & Foes, Raided) summon. `/hordium why aero_combat:sky_raiders` on our terrain passes the sky and dimension checks and waits only for day 14 and the moon phase. Terrain and lake water are unchanged.

### Chunk generation speed on the VPS (1.5.1+sky.2, 2026-11-11)
Measured with `/api/fullgen` in copies of the VPS server folder (8 vCPU, 16 GB), the real server stopped, each copy on a fresh seed-2 world. Each number is one new 33×33-chunk area taken to FULL with non-ticking tickets, after a warm-up area.

| Mod set | Full chunks per second (three areas) |
|---|---|
| Everything, with Terrain Slabs and default Streams | 9.7, 19.7, 14.3 |
| Without Terrain Slabs, default Streams | 19.1, 20.6, 14.7 |
| Without Terrain Slabs, tuned Streams | 21.4, 23.0, 17.6 |
| **Without Terrain Slabs and Streams (what ships)** | 23.1, 23.5, 17.4 |
| Without all the 2026-11-11 biome mods (and Nature's Delight, which needs Nature's Spirit) | 28.4, 36.2, 27.4 |

- Sustained rocket flight at view distance 8 needs roughly 35 new chunks per second.
- During generation the server used about 3 of the 8 cores on average. Its worldgen threads spent most of their time waiting for work, not on locks, so the cost per chunk sets the speed almost directly.
- Profiles (JFR) of the full pack: the biome stage spends extra time in Lithostitched's biome injector and the larger climate search, the surface stage in TerraBlender's surface rules, and the features stage in Terrain Slabs and Streams Reflowing's river carver. In every mod set, about a fifth of the noise stage goes to patches that several mods put on vanilla's structure-blending code (`Beardifier`), and cave features (dripstone, glow lichen, moss) and ores spend time searching the empty space between islands.
- The VPS showed 11 to 20% CPU steal during these runs, so expect the numbers to vary.

### Chunk generation shortcuts in the terrain mod (2026-11-11)
`skyislands` takes four shortcuts in sky-island worlds (class `skyislands.FastGen`). Start the server with `-Dskyislands.fastgen=false` to turn them all off.
1. **No structure blending where there is nothing to blend.** When none of the Beardifier's fields hold anything (vanilla's lists, YUNG's API and Moog's Structures lists, a RoadWeaver plan with an empty density stamp), the chunk gets vanilla's zero blending density instead. Unknown data keeps blending on and is logged once.
2. **All-air cells are skipped.** In those chunks, a 4x4x4 cell whose interpolation corners are all below zero, with no lake water, is left as air without working out its 64 blocks (about 92% of cells).
3. **Cheaper lake lookups.** Each chunk first checks whether any lake island can reach it, and island lookups go through a per-thread cache.
4. **No decoration in empty sky.** Biomes that exist only more than 16 blocks from any land don't get their features tried, and an ore blob whose surroundings are all air isn't placed block by block (it still draws the same random numbers).
5. **No biome lookups high in the sky.** Above the highest point any nearby island can reach (from each island's parameters at their noise maxima, plus 40 blocks), and never below y=240, a column's biome samples reuse the first one: depth only falls with height and the other climate parameters don't change, so the multi-noise result is the same. On the VPS this skipped about a quarter of all biome lookups (Lithostitched's biome injection is most of their cost).
6. **Excessive Utilities' red orchid** reads every block from y=-64 to 16 of its chunk looking for redstone ore; it is skipped where that band is all air, since it then finds nothing and draws no random numbers.

Checked on the VPS: 432 chunks through the world's generator with the shortcuts on and off differ in no block and in none of their 995,328 biome samples (including lakes and chunks with roads or structures kept blending). Full chunks from a world with the shortcuts differ from a world without them in 18.9% of block columns, the same as two worlds without them differ from each other (19.1%, decoration that depends on chunk generation order). Speed in the same three areas went from 21.4, 22.9, 17.0 (and 23.8, 24.6, 17.1 in a second run) to 28.5, 38.3, 16.8 full chunks per second.

Rerun both checks (`/api/fastcheck` and `/api/colhash` in the worldgen lab) after adding or updating mods that touch world generation.

### Structure and oil density in sky-island worlds (2026-11-11)
**Off by default since 2026-11-11 (1x).** Most of the sky is empty, so most structure placements land on nothing. With `-Dskyislands.structureDensity=2`, `skyislands.StructureDensity` packs every overworld structure set (random-spread placement) twice as densely: spacing and separation divided by the square root of 2, from the values all datapacks leave (so Beyond Mines' own spacings are the starting point). Sets that can also generate in the Nether or the End, and strongholds, are left alone. `/locate` and explorer maps search the same grid. It only affects land generated afterwards. When it was on at 2x, the VPS packed 143 of 144 sets closer (for example Better Dungeons' small dungeons 10/6 to 7/4 chunks, Cataclysm's Ancient Factory 112/70 to 79/49).

The Aero Sky Islands datapack also doubles oil: Oritech oil springs 1 in 350 chunks to 1 in 175 (1 in 120 to 1 in 60 in desert-pyramid biomes), PneumaticCraft oil lakes 1 in 25 to 1 in 12 on the surface and 1 in 6 to 1 in 3 underground.

### Seas: floating oceans (branch `ocean-seas`; live since the 2026-12-02 03:29 PHT restart, the ocean-content fixes below not yet)
Ben asked for real ocean biomes after the lake monuments. A **sea** is a lake island made as big as islands get (radius 275) with a basin 40 blocks deep across 90% of it: a floating sea with a strip of shore and the odd islet. Its water reports the game's own ocean biome, so the ocean's plants, structures and mobs come with it. Off unless the archipelago settings have a `seas` object (`{}` takes the defaults: `chance` 0.004, one main-island cell in 250; `radius` 275; `depth` 40; `width` 0.9; `cities` 0.5, the share of seas that try for a Sunken City; `skip`, a list of island cells as `[x, z]` pairs that never become seas).

- **Biome:** inside a sea's water area, from 8 blocks under its bed up through the sky, the overworld's biome source reports the ocean variant for the column's temperature (the game's own bands: frozen, cold, plain, lukewarm, warm), deep where the water is 25 or deeper; its bank (within the terrain's 12-block `lakeBank` of the water, no more than 4 above it) reports beach, snowy where frozen (`SeaBiomes`). Caves under the bed keep their biomes. The answer comes from Lithostitched's `InjectorBiomeSource.getNoiseBiome` (`SeaBiomeSourceMixin`), the outermost biome lookup in this pack both for a chunk's biome fill and for direct biome-source questions (structure checks, `/locate`, Structure Essentials' fast lookup, stronghold rings). Nature's Spirit's injectors run inside it, so they can't re-pick an inland biome over a sea. The terrain is put on the source when the overworld's generator state is made (`ChunkGeneratorMixin`, `SeaBiomes.attach`), which logs `[skyislands] Seas report ocean biomes, with beaches on their shores.` and refuses (seas stay land, with an error) if the source can't pick the ocean biomes. TerraBlender's default region already lists every vanilla ocean.
- **Sea level:** there are two in this world. `Level.getSeaLevel()` is the game's constant 63 (no level overrides it), and the chunk generator's is the settings' -64. The ocean spawn rules read the first (fish and squid only within 13 blocks under it, glow squid 33 under, drowned 5 under, turtles on sand under 4 above) and icebergs the second, so none of them work in a sea at y 127-227. Five mixins (`SeaLevel*Mixin`) give each the sea's own water level inside a sea and leave the original value everywhere else. Left as they are: drowned swimming up to y 63 (`DrownedSwimUpGoal`) and the air an ocean ruin leaves where its drowned spawn.
- **Monuments:** every sea without a Sunken City gets one, through the lake-monument code.
- **Sunken Cities** (Ben, 2026-12-02: "this is basically like idk seas and oceans so this would be in scope"): Cataclysm's Sunken City, the Leviathan's home, stands in the middle of some seas (`SunkenCities`, "Sunken Cities" in `SkyTerrain`). Cataclysm on its own can't put one in a sea: it wants ocean or river everywhere within 29 blocks of the generator's sea level (y -64, where no sea reports ocean), and it always builds at a fixed y 19, in the void here. So, as with lake monuments, the terrain says where cities go, and the city is Cataclysm's own `cataclysm:sunken_city`, laid out by its own code, with its deeplings, coralssus, both altars and the Leviathan.
  - *Which seas.* Half the seas roll for one (`cities`, from a hash of the cell's own). A sea that rolled is shaped for it: at least a rough disk as wide as its radius, open water at the full 40 depth with no islets and no ley channels within 165 blocks of its middle (fading back to an ordinary sea's over the next 40), and its underside at least 92 under the water there. The city then goes at the chunk corner nearest the middle if, every 8 blocks within 140 of it, the water is open, deep ocean (25 or deeper) and over at least 6 blocks of rock under the city's lowest floor. What still gets in the way is another island's coast reaching into the sea; such a sea keeps its monument instead. Don't change `cities` once seas exist: it changes those seas' terrain.
  - *Where in the sea.* As under an ocean: the city's base 44 under the water (the game's sea level 63 over Cataclysm's y 19), so its dome and towers stand out of the water, its streets and buildings fill the basin, and its flooded lower floor, with the Leviathan's altar, is dug into the island under the bed. The ocean biome reaches down through the city there.
  - *What the mod changes to get there.* Cataclysm's grid (`cataclysm:cataclysm_random_spread`, one chunk per 100 × 100-chunk cell, none within 10 chunks of where the monuments' grid tries one) gives a city sea's chunk in a cell that has one and nothing else (`SunkenCitySpreadMixin`), so `/locate` and the Eye of Abyss find it. The terrain's answer replaces Cataclysm's checks and its layout is built at the sea's height (`StructureMixin`, `SunkenCityStructureMixin`, calling Cataclysm's own `Sunken_City_Structure.start`). Its biome list reads as every biome, as a monument's does, for Structure Essentials' fast lookup. Lithostitched wraps the city in a `DelegatingStructure` to give it Exosphere's height filter (y -42 to 256, which the city's base at 42-212 passes), so the registry holds the wrapper: the code recognises the city by its biome list and checks the mixin on Cataclysm's own class. Boot logs `[skyislands] Sunken Cities generate in seas in the sky-island overworld.`, or a warning saying what's missing (then seas that rolled a city have neither a city nor a monument).
  - *How many.* On the live seed over the explored area, 50 of the 251 seas: one city per 9,400 × 9,400 blocks. In an ordinary world Cataclysm's grid would give very roughly one per 5,500 × 5,500 (an estimate from its spacing, the share of a world that is deep ocean and the monument exclusion, not measured), so about three times as many; `cities` at 1 would roughly double ours, but every sea would then take the rounder city shape. The nearest the live world can still build (not on the skip list) is at 8147 4260, about 6,900 blocks from the bases at 2600 150. `/api/seas` gives each city's chunk (`cityChunkX`, `cityChunkZ`).
- **How many:** on the live seed, 251 seas over x -32,000 to 40,000 and z -32,000 to 30,000, one per 4,200 × 4,200 blocks; the nearest at 2358 3458 (water at y 210), 4,200 blocks from spawn. `/api/seas` in the worldgen lab lists them.
- **Existing land:** a sea reshapes its whole island, so a sea next to saved chunks would meet old terrain at a seam. `tools/tests/sea_sites.py` checks a list against a world's region files and prints the `skip` list: on the live world on 2026-12-01, 13 of the 251 touch saved land (`[[-27, -31], [-10, 16], [-4, 20], [4, -20], [7, 22], [8, 12], [13, 18], [16, 5], [16, 12], [20, -6], [23, -3], [31, -12], [36, -14]]`), so 238 would generate as players reach them.

- **Icebergs, guardians, ocean ruins:** the datapack overrides `minecraft:iceberg_packed` and `iceberg_blue` (in `Aero Sky Islands`) with a `heightmap OCEAN_FLOOR_WG` step, so their biome filter looks at the sea bed, not the bottom of the world, and `SeaLevelIcebergMixin` builds them at the sea's level. Guardians' open-water check (`SeaLevelGuardianMixin`) and an ocean ruin's drowned markers (`SeaLevelOceanRuinMixin`) measure from the sea's level too. Fish and squid get about half vanilla's rate per spawn try, because the spawner picks y from -64 up.
- **Beaches:** Ben, 2026-12-01: "seas have beaches sure". `SkyTerrain.BEACH_RISE` is 4 because the game's turtles spawn on sand under 4 above the sea level.

#### Everything ocean in the pack, checked in seas (2026-12-02)
Ben, relayed by mission control on 2026-12-02: "im expecting oceans, seas, and the relevant structures modded and unmodded so players encounter all the content". The list comes from the running game, not the data files: the worldgen lab's `/api/biome?id=` gives a biome's spawns and features after every mod's changes (some mods add theirs in code) and the structures whose biome list names it. `/api/seastructures?x0&z0&x1&z1` then runs, for every grid chunk of every structure set that lands in a sea, the game's own pick and `Structure.generate`, and reports what stood where against the sea's water and bed, without generating a chunk; `/api/trystructure?id&cx&cz` does one structure layer by layer; `/api/seaspawns?x&z&r` runs each listed mob's spawn checks over loaded sea chunks; `/api/blocks?x&z&r` counts blocks. All in `tools/worldgen-lab`; the lab runs either on Unixboat or as a copy on Ben's MacBook (`~/exosphere-lab`, `start-mac.sh`, JDK in `~/exosphere-lab/jdk`, tunnelled to ports 8767 and 25595).

What a sea now gets, measured over the 251 seas of the explored area (structures) and in five generated test seas (blocks and mobs):
- **Structures:** ocean ruins (cold 350, warm 94), ocean shipwrecks (315), ocean ruined portals (278), monuments (199, with their elder guardians), buried treasure (145) and beached shipwrecks (104) on the beaches, Sunken Cities (49), Medieval Buildings' ship (47), Supplementaries' galleon (11), Trek's underwater sword, pirate ship, offshore platform, trade posts, cottage/tower/villager/mushroom/sleepy islands, coves and floating farm, its ice spikes and towers in frozen seas, Nova's conduit ruin and Trident Trial Monument, Iron's Spellbooks' icebreaker, Moog's palm island. Any-biome structures land in seas too (Artifact Towers' tower stands on the bed with its top out; Moog's soaring structures, SkyVillages and the airships float over them).
- **Features:** kelp, seagrass, sea pickles, all five corals, icebergs with blue ice, ice, clay/sand/gravel disks, magma; Dusty Decorations' marine fossils and sea glass, Expanded Delight's and Modern Industrialization's salt ore, Cultural Delights' salt, Twigs' seashells and pebbles, Supplementaries' barnacles, palms and coconuts (Ecologics, Beachparty, Oh The Biomes We've Gone), Beachparty's seashells.
- **Mobs:** cod, salmon, tropical fish, pufferfish, squid, glow squid, dolphins, drowned, turtles and Friends & Foes' crabs on beaches, polar bears and both mods' penguins on frozen seas, Friends & Foes' barnacles, Cataclysm's deeplings (by its own random roll; priests, warlocks and coral golems only once a Leviathan has been beaten, its rule). Naturalist adds no sea creatures in this pack.

What was broken and what fixed it (all only change what generates in a sea's water, except the river fix):
- **Ocean shipwrecks generated nowhere:** Exosphere's `minecraft:shipwrecks` set holds only the beached one. The datapack adds `skyislands:shipwrecks` (vanilla's spacing 24/4) with only `minecraft:shipwreck`, narrows `has_structure/shipwreck` to `#minecraft:is_ocean` (Exosphere had added beaches and rivers), and restores vanilla's shipwreck definition (Beyond Mines gives it `beard_thin`, which beards it at its planned y 90, under a sea's bed).
- **Structure height questions saw no sea water** (`NoiseBasedChunkGeneratorMixin`): the game answers `getBaseHeight`, `getFirstOccupiedHeight` and `getBaseColumn` from a one-column noise chunk with the generator's own fluid picker, which has no lake or sea water, so the world surface over a sea read as its bed. A column in a sea's water now gets the picker the noise fill uses (`SeaBiomes.seaColumnPicker`); lakes and land are as before. That put Supplementaries' galleon (it must sit at the surface) and Trek's islands (start 11-13 under the surface) where they belong; before, every galleon and most islands were refused.
- **Made-up land round structures in seas** (`StructureFootings`): a surface structure planned near the terrain's smoothed island height with no land within 20 blocks below got an island built under it, so a galleon sat in a grass ring and a shipwreck stood in a rock spire up to the surface; and the cut of dangling supports walks down until air, through water. A structure in a sea's water no longer gets either (rock under underground pieces still does).
- **Supplementaries' galleon** (`SeaGalleonMixin`): wants the surface at the generator's sea level (-64) and an ocean-like continentalness from the climate noise; in a sea's water it gets the sea's level and the sea stands for open ocean.
- **Friends & Foes' barnacle** (`SeaLevelBarnacleMixin`): spawned only 5 under the level's sea level (63), as drowned did.
- **Features pinned to vanilla's sea level:** a placement step `skyislands:sea_relative` (`SeaRelativePlacement`, `from` water or bed, `offset`, nothing outside a sea) replaces the absolute height range in the datapack's copies of Dusty Decorations' marine fossils (bed -24..-3, buried -40..-6) and sea glass (water -3..0), Expanded Delight's salt ore (bed -30..-2), Beachparty's sand waves (water -3) and the game's blue ice (water -33..-2, with `SeaLevelBlueIceMixin` for its own 63 check).
- **Fixed heights:** the Trident Trial Monument (y 41) and the Acropolis (y 200) start at those heights' distance from vanilla's sea level, from the sea's surface (`WORLD_SURFACE_WG` -22 and +137) in the datapack's copies. The Trident Monument also came off Aero Island Structures' `#aero_islands:fixed_height` (a friend's datapack that keeps fixed-height structures out of the void by asking for solid ground 2 under the start, through a Lithostitched spawn condition): its start 22 under a sea's surface is in open water, so it was refused at 2 of its 3 deep-sea spots and built only where an islet stood (lab, 2026-12-02: without it all three pass, and the one at -12765 -25453 stands with its walls and pillars on the bed, y 94, and its top out of the water, as in vanilla). It only accepts deep ocean, which only seas have, so the void rule had nothing left to guard for it.
- **Monuments' Water Chests came up empty** (`WaterChestTypeMixin`, 2026-12-03; it affects every world, not only seas): Irregular Implements (1.12.1, and 1.12.2, its latest) puts a Water Chest with the loot table `irregular_implements:chests/ocean_monument_chest` in each monument's core room, and registers the Water Chest's block entity type with a factory that builds a Nature Chest entity (`SpecialChestBlockEntity.Companion.water` reads `NATURE_CHEST`). The game uses that factory to load a saved chest, refuses the entity ("Invalid block entity irregular_implements:nature_chest ... got Block{irregular_implements:water_chest}") and drops what it held, so a monument's chest lost its loot once its chunk had been saved and loaded, and a Water Chest a player fills loses its contents when its chunk next loads. Placing one uses the block's own factory, which has the right type. The mixin makes `water` use the Water Chest's type. Lab (same seed, the same saved chests loaded after a restart): on the old jar the monument's chest lost its loot table and two filled chests came back empty, each with that error; on the new jar all three kept their contents through two restarts. The client never uses that factory (its renderers build chests with the right types).
- **River routing threw** `ArrayIndexOutOfBoundsException` in `SkyTerrain.course` when a steep link's fall lay past its course's end (`rv.upLevel`), so every column of every tile within reach of that river failed, chunk generation included (pre-existing: live logged it on 2026-11-12 and 11-13, only in `/locate`). The index is clamped; only tiles that couldn't generate before change.

**Left as they are:**
- **Rare ocean structures are very rare, and stay so (Ben, 2026-12-02: "they *do* spawn? like my ask was that vanilla structures and modded structures on sea stuff spawn. this seems to be that, barring rates"):** in all 251 seas the Acropolis's grid reaches a sea 40 times and never a warm one (0 placed), the Icebreaker 1, the Trident Trial Monument 1 (3 with the tag fix above), Trek's frozen spikes 1-3. They place where their grid lands in the right sea. The Acropolis, never placed naturally, was checked in a warm sea (-11192 1832, water 173): the lab's step-by-step try passes there (warm ocean at its point, start box y 145-401) and `place structure cataclysm:acropolis` builds it whole, floating over the sea as it does over a vanilla warm ocean. Why so rare: a structure set picks one spot per grid cell and builds only if that spot's biome fits, and sea water is about 1.2% of the map (34 of about 2,700 Acropolis cells, 35 of 3,100 Icebreaker cells, 227 of 19,000 Trek cells landed in one), so the rare sets' big cells (Acropolis 80 chunks, Icebreaker 75, Trident 200) reach only one sea in 6 to 80. The spot then has to be the right kind of sea: of sampled sea water 3.2% is warm (the Acropolis's only biome), 7.5% frozen (the Icebreaker's and Trek's icy ones), 54% deep and not warm (the Trident Monument's). Cataclysm also refuses an Acropolis within 10 chunks of any grid spot of `#cataclysm:acropolis_avoid` (ocean monuments, Sunken City, Cursed Pyramid; `CataclysmRandomSpread`'s super exclusion zone, through vanilla `hasStructureChunkInRange`, so it counts spots that never build), which threw out 30 of its 40. Expected counts at those shares: Acropolis about 0.3, Icebreaker about 3, so 0 and 1 are chance, not a fault. All 7 frozen Trek spots got a frozen Trek structure.

**Still open:**
- **Sky Whales** spawn over seas (they spawn over `IS_OCEAN`).
- **Ecologics' thin ice** isn't seen in frozen seas though the feature works when placed by command; **Beachparty's sand waves** can't place, since a sea's beach biome stops at the waterline; **sea glass** is rare on the thin beaches. Not checked: whether an island can float over a sea, which would then report ocean too.

Checked in a lab server with the full pack on the live seed: (2026-12-01, the biome-source hook): the six seas nearest spawn all report ocean at their middle, and none is lost to Nature's Spirit's regions (about two thirds of the world). With a real game client in the 2358 3458 sea, two minutes brought 21-24 cod, 2-4 salmon, 4-6 squid, 5-6 glow squid, 1-2 dolphins and 5 drowned within 128 blocks. Across its east shore, samples run ocean, then a 10-15 block beach strip of mostly sand at the waterline, then the island's own biome. `/locate` finds cold and warm ocean ruins, its monument and Trek's underwater sword; the rarer mod ocean structures (Iron's icebreaker, Moog's palm island, Nova's conduit ruin) are 14,000-18,000 blocks away, and Cataclysm's searches gave no answer (before Sunken Cities). Sunken Cities (2026-12-02, same lab): `/locate structure cataclysm:sunken_city` from inside the 2358 3458 and 4548 1489 seas answers at the chunk the terrain planned (0 blocks away); with the chunks generated, each has its dome out of the water, its altar of abyss in the flooded lower floor (2329 135 3479 and 4567 139 1465) and its altar of amethyst; the first had 36 deeplings, 12 deepling brutes, 17 anglers, 2 priests, 2 warlocks and 12 coralssus; rock under the lowest floor at all seven points tried under the first; the second, after the biome change, deep ocean from its arena (y 139) up; `/locate structure minecraft:monument` from the first city goes to another lake's monument, and the 4379 3338 sea, which rolled a city but has another island's coast in the way, keeps its monument. No error named the city's code. Earlier, with the first version: at the 2358 3458 sea, `execute if biome` reports deep ocean from y 165 to 215, its bed holds 4,110 kelp, 1,764 seagrass and 2,828 tall seagrass over 72 chunks, an ocean ruin (cold) generated on the bed at y 181 and an ocean ruined portal at y 199, and `/locate structure minecraft:monument` finds its monument 175 blocks from the middle. The other terrain of the world doesn't change: a sea is one island's genes, and no other island's.

### Ocean monuments in lakes (1.5.1+sky.17, 2026-11-25)
A sky-island world has no ocean biome, so the game never built an ocean monument: the live world's 318,782 chunks held none on 2026-11-16. The terrain mod now puts them in lakes (`skyislands.LakeMonuments`, and "Monument lakes" in `SkyTerrain`). It is the game's own `minecraft:monument`, built by the game's code, with its guardians, three elder guardians, sponges and gold.

- **Which lakes.** A lake island gets a monument if it rolls under `chance` (0.17, from a hash of its own, so no island changes shape) and its lake has room: the lake's open water for 36 blocks around a chunk corner, the island going on for at least 6 blocks under the monument's lowest block, and water averaging `minDepth` (20) or deeper over the monument's 58×58 box. The monument stands in the deepest such place, its top 2 blocks under the surface as in an ocean, and digs itself into the bed where the lake is shallower than it is tall. Both numbers can be set in a `monuments` object in the archipelago settings; `"chance": 0` turns monuments off. Only the overworld gets them: Excessive Utilities' quantum quarry dimension reuses the overworld's noise settings, and would otherwise grow a copy of each where nobody goes.
- **How many.** On the live seed, within 8,000 blocks of the origin: 2,509 main islands, 931 of them lake islands, 222 with room for a monument, 93 of those in water 20 or deeper, 15 with a monument. Over the 72,000 × 62,000 blocks the live world reaches, 273: one per 4,000 × 4,000 blocks.
- **What the mod changes to get there.** The game tries one chunk per 32×32-chunk cell for a monument, picked at random; a cell with a monument lake gives that lake's chunk instead, so `/locate structure minecraft:monument` and ocean explorer maps find them. The terrain's answer replaces the game's two biome checks. The monument is built at the game's fixed height (y 39) and moved to the lake, and its pieces fill with water up to the lake's level instead of the world's sea level (-64 here). A saved monument is rebuilt from the seed whenever its chunk loads, and goes back to the height it was saved at.
- **Two things that got in the way.** Structure Essentials' fast structure lookup skips any chunk whose biome isn't on the structure's biome list before it asks whether the structure can generate, so `/locate` scanned its whole radius and found nothing; a monument's biome list now reads as every biome, and in worlds without sky islands the mod keeps the game's deep-ocean rule itself. And `StructureFootings` took the monument for a surface structure with no ground and built it a slab of land in the air over the lake; monuments are left out of that.
- **Only in chunks generated from now on.** The game decides a chunk's structures once. Of the 273 lakes, 6 were already generated on the live world on 2026-11-25 and get nothing by themselves, at 576 896, 1312 2496, -2320 2000, 1152 3872, 3600 -1392 and 3840 -4784; none was half generated, which would have cut a monument off at the old chunks. `tools/tests/monument_sites.py` redoes that check from the worldgen lab's `/api/monuments` list.
- **By command.** `/place structure minecraft:monument <x> <y> <z>` at one of those places builds the monument there, in old chunks too (the height is the lake's, whatever y says); anywhere else it fails. The game keeps no record of a structure placed by command, so guardians don't respawn in it and `/locate` doesn't list it.

Checked in a lab server with the full pack on the live seed (2026-11-25):
- Monuments generated at five lakes by loading their chunks. The game reports a `minecraft:monument` at each, with 3 elder guardians; the three looked at closely are whole in a top-down picture and have their 8 gold blocks, and the 58×23×58 boxes of two hold no air block at all. One of them, in a frozen lake, was built half before and half after a server restart and has no seam.
- In Excessive Utilities' quantum quarry dimension, at the place of an overworld monument: no monument (0 prismarine bricks against 6,822 in the overworld).
- `/locate` answers in under a second, and skips a monument lake that was generated before the change.
- With the old jar on the same seed: no monument, and `/locate` finds none. Two 16×16-chunk areas away from any monument lake, generated with the old jar and the new one: the same 15 structures at the same places, heights and sizes, and 99.79% of 165,888 columns with the same top block (two runs of one jar differ more than that, see Noisium above).
- On terrain the old jar generated, `/place` at a monument lake built a whole, flooded monument (no air in its box, 3 elder guardians, 8 gold blocks), and the game reported no structure there.

### Structure template upgrades (2026-11-11)
About three quarters of the pack's 8,930 structure templates were saved by older Minecraft versions, and upgrading one with DataFixerUpper happens the first time it is used, during chunk generation. A teleport into fresh land froze the VPS for 35 seconds, about 90% of it upgrading templates. `skyislands` now keeps a disk cache of upgraded templates (`skyislands-cache/structures-<data version>-<mod list hash>/`, 84 MB), filled by a low-priority background thread after the server starts (187 s on the first boot with a new mod list; later boots only check hashes). The same thread first builds DataFixerUpper's upgrade rules for all 47 old data versions. On each boot it re-upgrades 25 cached entries and compares them; on the first check, none differed. Loading one fresh far chunk took 12.2 s with only the rules warmed and 1.9 to 5.0 s with the cache. Turn them off with `-Dskyislands.dfuWarmup=false` and `-Dskyislands.structureCache=false`; delete the folder to rebuild the cache.

### Tried and dropped
- **ScalableLux** (0.3.0-alpha.0.8, with Sable's incompatibility overridden and the one-line sub-level light fix from Sable issue #1638 applied in `skyislands`): lighting left the worldgen threads, but full generation got slower in the same areas (14.2 against 17.7 chunks per second, warm-up area 7.7 against 20). Not shipped. The Sable fix stays in `skyislands` as an optional mixin; it changes nothing without ScalableLux.
- **C2ME and Moonrise:** Sable's tracker has open incompatibility issues for both (#634, #727, #318).

### Speed on the VPS after these changes (2026-11-11)
Same three areas, full chunks per second: 34.1, 45.2, 22.3 (no shortcuts: 21.4, 22.9, 17.0).

### Not checked yet
- Joining the VPS on 1.5.1+sky.2 with a client, including whether Advanced Loot Info now gets its data (DirectAuth, which held it back, is gone).
- Starting a Hordium raid or a Gate Pearl needs a player in game, so whether raiders find somewhere to stand on small or steep islands is untested.
- A full install through the packwiz installer. The 119 CurseForge entries can only be resolved by the installer at install time, so any mod whose author blocks third-party downloads would show up then as a manual download.
- The Prism instance zip has not been imported and launched.
