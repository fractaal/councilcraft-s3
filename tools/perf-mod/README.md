# CouncilCraft Diagnostics

Run `tools/perf-mod/build.sh` from the pack checkout with Java 21 and Prism's NeoForge 21.1.262 libraries. The jar installs on both sides. The optional channel lets older clients join without diagnostics.

Players see the offer on joining. Type `/ccperf allow` once to share with that server address or `/ccperf off` to decline, stop an active capture and disable future sharing. `/ccperf` shows the current choice. The preference is local to the instance in `config/ccperf.properties`. The setting is per address, so check it again after changing addresses.

The server console and RCON accept `perf capture @a 60` and `perf profile PlayerName 30`. Durations are 5–120 seconds. The game server logs requests and saved reports. Each request accepts one response per targeted connection. Clients with sharing disabled return no measurements. Reports are client-supplied. Do not use them as proof about a player or their machine.

The server retains the latest 100 JSON reports under `client-perf/`. Mount that directory read-only for the CouncilCraft site. The admin view at `/performance` requires both a site session and the separate diagnostics key.

- FPS and low 1% FPS use elapsed frame intervals. The low statistic inverts the mean duration of the slowest 1% of frames.
- CPU time covers the Minecraft render thread between frame starts. GPU time uses paired asynchronous OpenGL timestamps around rendering, excluding presentation. GPU time can overlap CPU work. Missing metrics carry a negative sentinel.
- A Java profile samples the Minecraft render thread roughly every 13 ms, including waits. Each sample records up to 16 Java method names (1,800 characters), starting at the current method. The sampler groups identical paths and keeps their counts. A sample with no readable methods appears as `[no Java frames]`. The profile has no per-sample timestamps and cannot show native call stacks or worker threads.
- With ccperf 1.1.0 on both ends, every sample contributes to the saved paths. The client compresses the profile after collection on a background thread. The server checks the counts and saves the same JSON format as before. If the compressed report exceeds the packet budget, the client asks for a shorter run.
- During an update, either end can still run 1.0.0. That version fits only the most common paths in 30,000 bytes. Sum `metrics.stacks[].count` and compare it with `metrics.samples` to check coverage. Use the latter as the denominator even on a partial report. There is no way to recover paths an old client omitted.
- The tick, heap and GC measurements are local to the Minecraft JVM. Allocation rate covers Java thread allocations. Server TPS uses ticks elapsed during the request. Ping is read at completion.

To check a build on an isolated NeoForge server, start with an undecided client. Request a capture and confirm no report is saved. Opt in, start a profile and use `/ccperf off` before it finishes. Confirm the cancellation. Opt in again and complete one profile and one plain capture. Run `python3 tools/perf-mod/test/check-report.py profile <report.json>` on the profile, then use `capture` for the other report. Check a busy 120-second profile so the result exceeds the old packet budget. Verify the dashboard requires the separate key.
