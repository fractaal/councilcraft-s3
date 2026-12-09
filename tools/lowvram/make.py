#!/usr/bin/env python3
"""Build the "CouncilCraft Low VRAM" resource pack.

Block and item textures all go into one texture atlas on the GPU, and Voxy keeps a copy of it on the heap. In the pack
on 2026-12-09 they came to 54 million pixels, an 8192x8192 atlas. Under 33.6 million the game builds 8192x4096 instead:
half the video memory, and half Voxy's copy.

What gets smaller is decided by how many texture pixels land on one block face, read from the mods' block and item
models (Ben, 2026-12-09: a plain block is recognised by its texture, a modelled block by its shape, so plain blocks keep
at least 16 pixels per face and models give up detail first):

- Plain blocks: textures a model spreads over whole block faces, a blockstate names (Chipped's connected tiles), or
  connected-texture sheets. They keep their detail up to BLOCK_FACE pixels per face and never go below 16. Sheets are
  never shrunk: one image holds many faces, so capping the image once squeezed Create's andesite casing to 4 pixels.
- Model textures: UV maps of machines, furniture and other shaped models, and textures drawn by code (GeckoLib,
  block entities), which are taken to be 16 pixels per face. They go down to MODEL_FACE pixels per face.
- Items: capped at ITEM pixels on a side.

Images stay multiples of 16 on both sides, so the atlas keeps its 4 mipmap levels, and keep their aspect ratio
(connected-texture layouts check it). Normal and specular maps (_n, _s) shrink with their texture. Animated strips are
shrunk frame by frame, and explicit frame sizes in .mcmeta files are scaled to match. Vanilla's own textures are not
in the pack.

    python3 -I tools/lowvram/make.py <mods dir> <minecraft client jar> <output zip>
"""
import io
import json
import os
import re
import struct
import sys
import zipfile
from collections import defaultdict

from PIL import Image

PACK_FORMAT = 34  # Minecraft 1.21.1
BLOCK_FACE, MODEL_FACE, ITEM = 32, 4, 32
TEXTURE = re.compile(r"assets/([^/]+)/textures/(block|item)/(.+)\.png$")
SKIP_JARS = re.compile(r"physics-mod", re.I)  # Ben's local-only extra, not in the pack
# Connected-texture sheets: Create-style *_connected and *_ct, Create's vault layouts (also used by Create Deco's
# shipping containers), and CTM's *_ctm / *-ctm. Fusion's sheets are found by their .mcmeta.
SHEET_NAME = re.compile(r"connected|_ct(?=[._])|_ct_|[-_]ctm(?=[._])|vault_(?:side|top|bottom|front)_(?:medium|large)", re.I)
FACE_AXES = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}
SPRITE = "sprite"  # used flat, as an item's generated sprite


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


def is_sheet(name, meta):
    """A connected-texture sheet: many block faces in one image."""
    return bool(SHEET_NAME.search(name)) or (isinstance(meta, dict) and any(k != "animation" for k in meta))


def tex_id(ref):
    return ref if ":" in ref else "minecraft:" + ref


def read_assets(jars, textures):
    """Every model in the jars, and the texture ids blockstates name as connected-texture tiles (Athena's ctm_textures)."""
    models, named = {}, set()
    for path in jars:
        try:
            z = zipfile.ZipFile(path)
        except (zipfile.BadZipFile, FileNotFoundError):
            continue
        for n in z.namelist():
            m = re.match(r"assets/([^/]+)/(models|blockstates)/(.+)\.json$", n)
            if not m:
                continue
            try:
                data = json.loads(z.read(n))
            except (ValueError, UnicodeDecodeError):
                continue
            if m.group(2) == "models":
                models.setdefault(f"{m.group(1)}:{m.group(3)}", data)
            else:
                tiles = data.get("ctm_textures") if isinstance(data, dict) else None
                if isinstance(tiles, dict):
                    named.update(tex_id(v) for v in tiles.values() if isinstance(v, str) and tex_id(v) in textures)
    return models, named


def face_pixels(models, textures):
    """texture id -> how it is used: pixels per block face for each model face, SPRITE, or None (unmeasurable)."""
    uses = defaultdict(list)
    for mid in models:
        chain, seen = [], set()
        while mid and mid not in seen and isinstance(models.get(mid), dict):
            seen.add(mid)
            chain.append(models[mid])
            parent = models[mid].get("parent")
            mid = tex_id(parent) if isinstance(parent, str) else None
        tex, elements, loader = {}, None, None
        generated = mid in ("minecraft:builtin/generated", "minecraft:item/generated") or any(
            isinstance(m.get("parent"), str) and tex_id(m["parent"]) in ("minecraft:builtin/generated", "minecraft:item/generated") for m in chain)
        for m in reversed(chain):
            if isinstance(m.get("textures"), dict):
                tex.update(m["textures"])
        for m in chain:
            if elements is None and isinstance(m.get("elements"), list):
                elements = m["elements"]
            if loader is None and m.get("loader"):
                loader = m["loader"]

        def resolve(ref, depth=0):
            while isinstance(ref, str) and ref.startswith("#") and depth < 16:
                ref, depth = tex.get(ref[1:]), depth + 1
            return tex_id(ref) if isinstance(ref, str) and not ref.startswith("#") else None

        if elements is None:
            for key, ref in tex.items():
                t = resolve(ref)
                if t in textures and key != "particle":
                    uses[t].append(SPRITE if generated and key.startswith("layer") else None)
            continue
        for el in elements:
            f, t = el.get("from"), el.get("to")
            if not (isinstance(f, list) and isinstance(t, list) and len(f) == 3 and len(t) == 3):
                continue
            for face, spec in (el.get("faces") or {}).items():
                if face not in FACE_AXES or not isinstance(spec, dict):
                    continue
                tid = resolve(spec.get("texture"))
                if tid not in textures:
                    continue
                a, b = FACE_AXES[face]
                fu, fv = abs(t[a] - f[a]), abs(t[b] - f[b])
                uv = spec.get("uv") or [0, 0, fu, fv]
                if not (isinstance(uv, list) and len(uv) == 4):
                    continue
                su, sv = abs(uv[2] - uv[0]), abs(uv[3] - uv[1])
                if spec.get("rotation") in (90, 270):
                    su, sv = sv, su
                w, h = textures[tid]
                for span, size, px in ((su, fu, w), (sv, fv, h)):
                    if span > 0 and size > 0:
                        uses[tid].append(px * span / size)
        if loader:  # a custom loader may draw more than its elements show
            for ref in tex.values():
                t = resolve(ref)
                if t in textures and not uses[t]:
                    uses[t].append(None)
    return uses


def classify(tid, name, meta, fw, uses, named):
    """(kind, pixels per block face now). Plain: every model face that uses it shows the whole image width."""
    u = uses.get(tid, [])
    measured = [x for x in u if isinstance(x, float)]
    if is_sheet(name, meta) or tid in named:
        return "sheet", None
    if measured:
        if all(abs(x - fw) <= fw * 0.05 for x in measured):
            return "plain", float(fw)
        return "model", min(measured)
    if SPRITE in u or "/item/" in name:
        return "item", None
    return "model", 16.0  # drawn by code or through a custom loader: taken to be 16 px per face


def plan(fw, fh, kind, per_face):
    """New frame size, halving while the rule allows and the sides stay multiples of 16."""
    def halvable(k):
        return fw % (2 * k) == 0 and fh % (2 * k) == 0 and (fw // (2 * k)) % 16 == 0 and (fh // (2 * k)) % 16 == 0
    k = 1
    if kind == "item":
        while max(fw, fh) // k > ITEM and halvable(k):
            k *= 2
    elif kind in ("plain", "model"):
        floor = BLOCK_FACE if kind == "plain" else MODEL_FACE
        while per_face / (2 * k) >= floor and halvable(k):
            k *= 2
    return fw // k, fh // k


def main():
    mods, vanilla, out = sys.argv[1], sys.argv[2], sys.argv[3]
    jars = [os.path.join(mods, j) for j in sorted(os.listdir(mods)) if j.endswith(".jar") and not SKIP_JARS.search(j)]
    found, sizes = {}, {}  # texture id -> (jar, entry name, frame w, frame h, meta)
    for path in jars:
        try:
            z = zipfile.ZipFile(path)
        except zipfile.BadZipFile:
            continue
        names = set(z.namelist())
        for name in sorted(names):
            m = TEXTURE.match(name)
            if not m:
                continue
            tid = f"{m.group(1)}:{m.group(2)}/{m.group(3)}"
            if tid in found:
                continue
            raw = z.read(name)
            if raw[:8] != b"\x89PNG\r\n\x1a\n":
                continue
            w, h = struct.unpack(">II", raw[16:24])
            fw, fh, meta = frame_size(z, name, names, w, h)
            if fw <= 0 or fh <= 0 or w % fw or h % fh:
                continue  # odd strip layout: leave it alone
            found[tid] = (path, name, fw, fh, meta)
            sizes[tid] = (fw, fh)
    models, named = read_assets(jars + [vanilla], sizes)
    uses = face_pixels(models, sizes)

    decided = {}  # texture id -> (kind, pixels per face); a normal or specular map follows its texture
    for tid, (path, name, fw, fh, meta) in found.items():
        decided[tid] = classify(tid, name, meta, fw, uses, named)
    for tid in found:
        base = tid[:-2] if tid.endswith(("_n", "_s")) else None
        if base in decided:
            decided[tid] = decided[base]
    jar_cache = {}
    counts, px_before, px_after, written = defaultdict(int), defaultdict(int), defaultdict(int), 0
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as pack:
        pack.writestr("pack.mcmeta", json.dumps({"pack": {
            "pack_format": PACK_FORMAT,
            "description": f"CouncilCraft Low VRAM: model textures down to {MODEL_FACE} px per block face, plain blocks kept"}}, indent=2))
        for tid, (path, name, fw, fh, meta) in sorted(found.items()):
            kind, per_face = decided[tid]
            nw, nh = plan(fw, fh, kind, per_face)
            counts[kind] += 1
            px_before[kind] += fw * fh
            px_after[kind] += nw * nh
            if (nw, nh) == (fw, fh):
                continue
            z = jar_cache.get(path) or jar_cache.setdefault(path, zipfile.ZipFile(path))
            raw = z.read(name)
            w, h = struct.unpack(">II", raw[16:24])
            cols, rows = w // fw, h // fh
            img = Image.open(io.BytesIO(raw)).convert("RGBA")
            small = img.resize((nw * cols, nh * rows), Image.Resampling.BOX)
            buf = io.BytesIO()
            small.save(buf, "PNG", optimize=True)
            pack.writestr(name, buf.getvalue())
            if isinstance(meta, dict) and isinstance(meta.get("animation"), dict):
                anim = meta["animation"]
                if "width" in anim:
                    anim["width"] = nw
                if "height" in anim:
                    anim["height"] = nh
                pack.writestr(name + ".mcmeta", json.dumps(meta))
            written += 1
    for k in sorted(counts):
        print(f"{k:6s} {counts[k]:6d} textures, {px_before[k] / 1e6:5.1f} M -> {px_after[k] / 1e6:5.1f} M pixels")
    print(f"{written} textures shrunk; atlas pixels {sum(px_before.values()) / 1e6:.1f} M -> {sum(px_after.values()) / 1e6:.1f} M"
          " (8192x4096 holds 33.6 M, and needed under about 28 M in practice)")


if __name__ == "__main__":
    main()
