#!/usr/bin/env python3
"""Build the opt-in "CouncilCraft Low VRAM" resource pack.

Every block and item texture in the given mod jars that is larger than CAP pixels on a side
(per animation frame) is divided by a power of two until its longer side is CAP, or as near as
it gets with both sides staying multiples of 16 (so the atlas keeps its 4 mipmap levels) and the
aspect ratio exact (connected-texture layouts such as Fusion's check it). Normal and specular
maps (_n, _s) are shrunk the same way, so shader packs still find maps of the size they expect.
Animated strips are shrunk frame by frame, and explicit frame sizes in .mcmeta files are scaled
to match.

Block and item textures all go into one texture atlas on the GPU. In the pack on 2026-12-03 they
came to 53 million pixels, an 8192x8192 atlas; capped at 32 px they come to about 22 million,
and the game then built an 8192x4096 atlas, half the video memory.

    python3 -I tools/lowvram/make.py <mods dir> <output zip> [cap]
"""
import io
import json
import os
import re
import struct
import sys
import zipfile

from PIL import Image

PACK_FORMAT = 34  # Minecraft 1.21.1
TEXTURE = re.compile(r"assets/([^/]+)/textures/(block|item)/(.+)\.png$")
SKIP_JARS = re.compile(r"physics-mod", re.I)  # Ben's local-only extra, not in the pack


def frame_size(z, name, names, w, h):
    """Width and height of one frame, and the parsed .mcmeta (or None)."""
    meta = None
    if name + ".mcmeta" in names:
        try:
            meta = json.loads(z.read(name + ".mcmeta"))
        except (ValueError, KeyError):
            meta = None
    anim = meta.get("animation") if isinstance(meta, dict) else None
    if anim is None:
        return w, h, meta
    side = min(w, h)
    return anim.get("width", side), anim.get("height", side), meta


def target(fw, fh, cap):
    """New frame size: the frame divided by the largest power of two that brings its longer
    side down to CAP or as close as it gets while both sides stay multiples of 16. Dividing
    both sides by the same whole number keeps the aspect ratio exact, which connected-texture
    layouts (Fusion's 'pieced' 5:1 and the like) check, and multiples of 16 keep the atlas's
    4 mipmap levels."""
    k = 1
    while max(fw, fh) // k > cap and (fw // (2 * k)) % 16 == 0 and (fh // (2 * k)) % 16 == 0 \
            and fw % (2 * k) == 0 and fh % (2 * k) == 0:
        k *= 2
    return fw // k, fh // k


def main():
    mods, out = sys.argv[1], sys.argv[2]
    cap = int(sys.argv[3]) if len(sys.argv) > 3 else 32
    seen, written, before, after = set(), 0, 0, 0
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as pack:
        pack.writestr("pack.mcmeta", json.dumps({"pack": {
            "pack_format": PACK_FORMAT,
            "description": f"CouncilCraft Low VRAM: block and item textures capped at {cap}px"}}, indent=2))
        for jar in sorted(os.listdir(mods)):
            if not jar.endswith(".jar") or SKIP_JARS.search(jar):
                continue
            try:
                z = zipfile.ZipFile(os.path.join(mods, jar))
            except zipfile.BadZipFile:
                continue
            names = set(z.namelist())
            for name in sorted(names):
                if not TEXTURE.match(name) or name in seen:
                    continue
                seen.add(name)
                raw = z.read(name)
                if raw[:8] != b"\x89PNG\r\n\x1a\n":
                    continue
                w, h = struct.unpack(">II", raw[16:24])
                fw, fh, meta = frame_size(z, name, names, w, h)
                if fw <= 0 or fh <= 0 or w % fw or h % fh:
                    continue  # odd strip layout: leave it alone
                before += fw * fh
                if max(fw, fh) <= cap:
                    after += fw * fh
                    continue
                nw, nh = target(fw, fh, cap)
                if (nw, nh) == (fw, fh):
                    after += fw * fh
                    continue
                cols, rows = w // fw, h // fh
                img = Image.open(io.BytesIO(raw)).convert("RGBA")
                small = img.resize((nw * cols, nh * rows), Image.Resampling.BOX)
                buf = io.BytesIO()
                small.save(buf, "PNG", optimize=True)
                pack.writestr(name, buf.getvalue())
                if meta is not None:
                    anim = meta.get("animation")
                    if isinstance(anim, dict):
                        if "width" in anim:
                            anim["width"] = nw
                        if "height" in anim:
                            anim["height"] = nh
                    pack.writestr(name + ".mcmeta", json.dumps(meta))
                after += nw * nh
                written += 1
    print(f"{written} textures shrunk; atlas pixels {before / 1e6:.1f} M -> {after / 1e6:.1f} M")


if __name__ == "__main__":
    main()
