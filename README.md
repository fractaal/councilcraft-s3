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

The instance has a pre-launch command that runs the packwiz installer against `https://raw.githubusercontent.com/fractaal/councilcraft-s3/main/pack.toml`, so every launch picks up whatever is on `main`. Memory is set to 6 to 8 GB: in play the game keeps about 4.7 GB of live data on the heap, and the whole process takes about 5 GB more than the heap, so 8 GB leaves room on a 16 GB machine. The zip itself never needs updating; to make it again, run `tools/prism/make-instance.sh <pack.toml URL> <label>`.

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
- **Heavier Weapons must be on the server before clients get it.** Its hitstop packet channel is required, so a client with the mod can't join a server without it. The server decides hitstop lengths from its own `config/heavier_weapons.properties`, so copy the pack's version there too.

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

### Seas: floating oceans (prototype, branch `ocean-seas`, 2026-12-01, not live)
Ben asked for real ocean biomes after the lake monuments. A **sea** is a lake island made as big as islands get (radius 275) with a basin 40 blocks deep across 90% of it: a floating sea with a strip of shore and the odd islet. Its water reports the game's own ocean biome, so the ocean's plants, structures and mobs come with it. Off unless the archipelago settings have a `seas` object (`{}` takes the defaults: `chance` 0.004, one main-island cell in 250; `radius` 275; `depth` 40; `width` 0.9; `skip`, a list of island cells as `[x, z]` pairs that never become seas).

- **Biome:** inside a sea's water area, from 8 blocks under its bed up through the sky, `SkyBiomes` reports the ocean variant for the column's temperature (the game's own bands: frozen, cold, plain, lukewarm, warm), deep where the water is 25 or deeper (`SeaBiomes`). Caves under the bed keep their biomes. `SeaPossibleBiomesMixin` puts the ocean biomes on the overworld biome source's list, which the game needs to order their features and keep their structure sets; `SeaStructureBiomeMixin` lets a structure's biome check (which asks the biome source, not the chunk) see the sea.
- **Sea level:** there are two in this world. `Level.getSeaLevel()` is the game's constant 63 (no level overrides it), and the chunk generator's is the settings' -64. The ocean spawn rules read the first (fish and squid only within 13 blocks under it, glow squid 33 under, drowned 5 under, turtles on sand under 4 above) and icebergs the second, so none of them work in a sea at y 127-227. Five mixins (`SeaLevel*Mixin`) give each the sea's own water level inside a sea and leave the original value everywhere else. Left as they are: drowned swimming up to y 63 (`DrownedSwimUpGoal`) and the air an ocean ruin leaves where its drowned spawn.
- **Monuments:** every sea gets one, through the lake-monument code.
- **How many:** on the live seed, 251 seas over x -32,000 to 40,000 and z -32,000 to 30,000, one per 4,200 × 4,200 blocks; the nearest at 2358 3458 (water at y 210), 4,200 blocks from spawn. `/api/seas` in the worldgen lab lists them.
- **Existing land:** a sea reshapes its whole island, so a sea next to saved chunks would meet old terrain at a seam. `tools/tests/sea_sites.py` checks a list against a world's region files and prints the `skip` list: on the live world on 2026-12-01, 13 of the 251 touch saved land (`[[-27, -31], [-10, 16], [-4, 20], [4, -20], [7, 22], [8, 12], [13, 18], [16, 5], [16, 12], [20, -6], [23, -3], [31, -12], [36, -14]]`), so 238 would generate as players reach them.

**Not done yet** (the research is in `/home/benjude/exosphere-aero-lab/monument/research/{biome-hook,ocean-life}/REPORT.md`):
- **Nature's Spirit replaces the ocean in about 64% of the world.** Its five Lithostitched alternate layouts re-pick the biome after `SkyBiomes` has answered, from the climate point (continentalness 1, so an inland biome), in their regions. The fix is to hook Lithostitched's `InjectorBiomeSource.getNoiseBiome`, the outermost lookup on both the chunk fill and direct biome-source queries, instead of `SkyBiomes` and `SeaStructureBiomeMixin`, with the terrain set on the biome source in `ChunkGenerator.createState`. The lab's test sea happened to be outside those regions.
- **`SeaPossibleBiomesMixin` isn't needed:** TerraBlender's default region already puts all the vanilla oceans on the list. It can go.
- **Icebergs** still won't place: their placement has no height step, so the biome filter looks at the bottom of the world, which isn't ocean. A datapack override of `minecraft:iceberg_packed` and `iceberg_blue` adding a `heightmap OCEAN_FLOOR_WG` step fixes that.
- **Not seen yet:** fish, squid and guardians actually spawning. The packcheck client joined the lab and was dropped ("Timed out") while the server generated fresh terrain round it, and the session ran out of time.
- **Decisions for Ben:** whether seas should get beach shores (turtles, buried treasure, beached shipwrecks), whether Sky Whales should spawn over them, and how the pack's ocean mods (Naturalist and others) look there.

Checked in a lab server with the full pack on the live seed: at the 2358 3458 sea, `execute if biome` reports deep ocean from y 165 to 215, its bed holds 4,110 kelp, 1,764 seagrass and 2,828 tall seagrass over 72 chunks, an ocean ruin (cold) generated on the bed at y 181 and an ocean ruined portal at y 199, and `/locate structure minecraft:monument` finds its monument 175 blocks from the middle. The other terrain of the world doesn't change: a sea is one island's genes, and no other island's.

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
