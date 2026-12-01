"""Say which seas would change terrain next to chunks a world has already generated.

usage: python3 -I sea_sites.py <world dir> <seas.json> [reach]

seas.json is the worldgen lab's /api/seas answer for the world's seed. A sea reshapes its whole island, out to
`reach` blocks from its centre (default 520: a radius-275 sea island's lobes, coast warp and shared warp). The game
keeps chunks it has saved, so a sea whose reach touches a saved chunk would meet old terrain at a seam. Those seas'
cells belong in the settings' "seas": {"skip": [[cellX, cellZ], ...]}; this prints that list. Reads only the region
files' chunk tables, so it is quick; run `save-all flush` first for an exact answer.
"""
import json, os, struct, sys

world, seas = sys.argv[1], json.load(open(sys.argv[2]))["seas"]
reach = float(sys.argv[3]) if len(sys.argv) > 3 else 520.0
saved = set()
for f in os.listdir(os.path.join(world, "region")):
    if not f.endswith(".mca"):
        continue
    rx, rz = map(int, f.split(".")[1:3])
    with open(os.path.join(world, "region", f), "rb") as fh:
        head = fh.read(4096)
    for i in range(min(1024, len(head) // 4)):
        if struct.unpack(">I", head[i * 4:i * 4 + 4])[0] >> 8:
            saved.add((rx * 32 + i % 32, rz * 32 + i // 32))
skip = []
for s in seas:
    if s.get("skipped"):
        continue
    cx0, cx1 = int((s["x"] - reach) // 16), int((s["x"] + reach) // 16)
    cz0, cz1 = int((s["z"] - reach) // 16), int((s["z"] + reach) // 16)
    near = sum(1 for cx in range(cx0, cx1 + 1) for cz in range(cz0, cz1 + 1)
               if (cx, cz) in saved and ((cx * 16 + 8 - s["x"]) ** 2 + (cz * 16 + 8 - s["z"]) ** 2) <= reach * reach)
    if near:
        skip.append([s["cellX"], s["cellZ"]])
        print("TOUCHES SAVED LAND: sea at %d %d (cell %d %d), %d saved chunks within %d blocks" % (s["x"], s["z"], s["cellX"], s["cellZ"], near, reach))
print("%d seas: %d clear of saved land, %d would meet it" % (len(seas), len(seas) - len(skip), len(skip)))
print("skip list:", json.dumps(skip))
