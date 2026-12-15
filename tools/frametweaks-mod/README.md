# CouncilCraft Frame Tweaks

Season 3 ships this client mod starting in 1.5.1+sky.48. Build with `./build.sh` on Ben's machine. The script uses the same Java 21 and Prism NeoForge 21.1.262 classpath as Memory Tweaks, plus the target jars in the installed pack. Set `PACK_MODS` to use a different matching mods directory.

The pack distributes `mods/frametweaks-0.1.0.jar`. For a pack rollback, remove that jar from the pack, refresh the index and publish a new version. For local comparisons, use an unmanaged test copy so the launcher does not reinstall the jar. There is no server install.

## What changes

- Create 6.0.10 keeps one position per boiler face per burst. It still plays both the extinguish and steam sounds from that position. A busy machine may sound less dense. To restore the original maximum of four positions, turn off `limitBoilerHisses` in Mods → CouncilCraft Frame Tweaks → Config, or set it to false in `config/frametweaks-client.toml` while the game is closed. Rejoin to recreate the sound pools.
- Simply More 1.3.0_alpha5 keeps the bound registry reference for Dazzled. Every mob still checks its current effects. Reliquary's cloak hook and other calls to Mob.getTarget also go through this path.
- Immersive Melodies 0.8.0 checks the world side before looking up an instrument pickup rule. The only caller in this pack already discards the answer in a client world. The integrated server still evaluates the rule. Recheck callers of EntityEquiper.canPickUp on upgrades.
- Relics 0.12.13 looks directly at live stacks in the regular inventory and Curios when no slot references are needed. This avoids constructing references during collision checks. Slot-reference requests and subclasses still use the original code. Recheck both visitSlots implementations on upgrades.
- Emojiful 5.2.4 skips regexes known to require a pair of colons when a label contains fewer than two. Mixed aliases and custom patterns still run. Text with two or more colons retains the original behavior.

These are mixins against specific implementations. Check the target jars when the pack changes. No entity ticks are dropped. Nothing here changes shader compilation, terrain rendering, tick rate or server gameplay.

## Tests

The normal build runs the shortcode classifier tests. `./build.sh lab` additionally builds `build/framelab.jar`. **Keep the lab jar out of player instances.** It is an automated test mod that creates a world and shuts the client down. Use a disposable full-pack client, the pack defaults with emoji rendering on, and the two jars in its mods directory. Launch with JVM argument `-Dframe.lab=true`. The test creates a fresh peaceful flat world and exercises the actual mixin targets. Check the last run in `frame-lab.log` in the game directory for `FRAME_LAB PASS` or `FRAME_LAB FAIL`. The test also flips the boiler option for a second tank and restores it.

For a comparison without the optimization jar, keep only the lab jar alongside the stock pack and add `-Dframe.baseline=true`. For title-screen text timing only, add `-Dframe.textOnly=true`. Compare the same number of loaded emojis. The inventory timing compares stock subclasses that inherit the original method with the exact classes in the same JVM. These timings are diagnostic and do not predict gameplay FPS.

## Measuring gameplay

The slow capture put 455 of 3,168 render-thread samples in tickNonPassenger and 177 in a parked boiler sound path. These are inclusive wall-time samples. Timing a whole stack cannot predict the benefit of changing a few operations inside it.

For a before/after comparison, use the same machine, camera position and view direction near operating boilers. Match the shader pack and settings, F3 visibility, render distance and nearby entity population. Wait for recipe indexing and shader linking to settle. Capture a foreground minute with `ccperf profile PlayerName 60`, repeat with the jar, then repeat the baseline. Compare the client tick time, frame time percentiles, 1% lows, GPU time and share of samples waiting on boiler audio. Record the boiler count and activity. A trip away from the base changes too many variables to measure the fix.

## Text comparison, December 15

A separate off-screen NeoForge 21.1.262 run loaded Emojiful and a test listener, then repeated with only the two emoji mixins enabled. Both runs loaded 1,970 entries. Each batch sent `FPS: 0` through `FPS: 1499` directly to `getEmojiFormattedString`, the path taken on a cache miss. Every label came back unchanged with no matches.

| Six batches in order, milliseconds | Median per 1,500 labels |
| --- | ---: |
| Stock 328.7, 205.2, 228.7, 233.9, 193.1, 277.4 | 231.3 ms |
| Patched 42.6, 9.1, 9.9, 8.9, 8.1, 11.6 | 9.5 ms |

These are local timings of synthetic strings in two separate launches with other work running. Normal play also uses a text cache. The effect depends on how often the HUD produces new strings.

## Full client check, December 15

On Linux, an off-screen copy of the sky.47 client entered a new flat world with the integrated server. The client used a null OpenAL backend. All six mixins applied. The default and restored boiler settings produced 4 and 16 PlaySoundEvents respectively for queues with four positions on each of two faces. Both faces used the two-tick window and the client played equal counts of candle extinguish and steam. The test checked requests, not perceived volume.

A Glitchy Mantle added and removed within one tick was visible and then absent from both the inventory and Curios results. Slot references still resolved the item. In four alternating runs of 20,000 paired inventory and Curios scans with no relics present, the original inherited paths took 360, 137, 83 and 52 ms. The direct paths took 86, 62, 57 and 31 ms. The JVM was warming up, so treat this as a directional check only. The instrument eligibility check returned false on the client and true for a zombie on the integrated server. The test checked Dazzled against the built-in registry and retained a separate Stun reference. Mixed custom aliases, formatting and ordinary shortcodes passed.

This does not establish a frame rate on a player's laptop or in Lungbarrow. The shader-linking stall and the bulk of world rendering are outside the changes.
