#!/usr/bin/env python3
"""A side-by-side sheet of finished models as they are in the assets (front and back, full body), to compare species.

    uv run --no-project --with pillow python tools/harpy_sheet.py out.png crow_harpy roc_harpy ...
    uv run --no-project --with pillow python tools/harpy_sheet.py out.png --family crow      # the crow rig's species
    uv run --no-project --with pillow python tools/harpy_sheet.py out.png --variants crow_harpy   # every colour of one

Renders with beautify_model's lit renderer (the same look as its compare sheets), labels each pair with the model name.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import beautify_model as BM  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402

FAMILIES = {
    "crow": ["crow", "reliquary_dove", "skycrow", "garuda", "poultry", "alkonost", "yatagarasu", "ironbeak", "roc", "condorune"],
    "flamingo": ["flamingo", "swan", "ibisking", "bennu", "ibiset", "mirror_crane"],
    "phoenix": ["phoenix", "hummingbird", "motmora", "ziz", "zhuque"],
    "owl": ["owl", "argentowlis", "lechuza", "stigowl"],
    "ostrich": ["ostrich", "landharpy", "emu", "emberu"],
    "seagull": ["seagull", "pelican", "duck", "pumpkingull"],
    "toucan": ["toucan", "macaw"],
}


def to_img(rows):
    h, w = len(rows), len(rows[0])
    im = Image.new("RGBA", (w, h))
    im.putdata([px for row in rows for px in row])
    return im


YAWS = [(0, 0), (150, 6)]          # front and back; --yaws 0,90,150 for more


def views(n, W):
    if YAWS == [(0, 0), (150, 6)]:
        return BM.views_of(n, before=False, W=W, full_only=True)
    doc = BM.json.load(open(BM.os.path.join(BM.GEO, n + ".geo.json"), encoding="utf-8"))
    tex = BM.SF.load_png(BM.os.path.join(BM.ENT, n + ".png"))
    anim = BM._idle(BM.os.path.join(BM.ANIM, n + ".animation.json"), n)
    cubes = [c for b in doc["minecraft:geometry"][0]["bones"] for c in b.get("cubes", [])]
    lo, hi = min(c["origin"][1] for c in cubes), max(c["origin"][1] + c["size"][1] for c in cubes)
    full = W * 0.9 / max(8, hi - lo)
    return [BM.render_lit(doc, tex, anim, 0, yaw, pitch, W, W, full, (40, 44, 46, 255), (0, (lo + hi) / 2)) for yaw, pitch in YAWS]


def sheet(names, out, W=260, texture=None):
    cols = 4 if len(YAWS) <= 2 else 2
    cells = []
    for n in names:
        if texture:
            # render the geo with another of its textures (a colour variant): swap the file in for the render only
            path = os.path.join(BM.ENT, n + ".png")
            orig = open(path, "rb").read()
            try:
                open(path, "wb").write(open(os.path.join(BM.ENT, texture(n)), "rb").read())
                vs = views(n, W)
            finally:
                open(path, "wb").write(orig)
        else:
            vs = views(n, W)
        cells.append((n, [to_img(v) for v in vs]))
    cw, ch = W * len(YAWS), W + 18
    rows = (len(cells) + cols - 1) // cols
    img = Image.new("RGBA", (cols * cw, rows * ch), (40, 44, 46, 255))
    d = ImageDraw.Draw(img)
    for i, (n, ims) in enumerate(cells):
        x, y = (i % cols) * cw, (i // cols) * ch
        for k, v in enumerate(ims):
            img.paste(v, (x + k * W, y))
        d.text((x + 6, y + W + 2), n, fill=(255, 255, 255, 255))
    img.save(out)
    print("sheet ->", out)


def main():
    global YAWS
    args = sys.argv[1:]
    if "--yaws" in args:
        i = args.index("--yaws")
        YAWS = [(int(y), 6 if int(y) else 0) for y in args[i + 1].split(",")]
        del args[i:i + 2]
    out = args.pop(0)
    if args and args[0] == "--family":
        names = [s + "_harpy" for s in FAMILIES[args[1]]]
    elif args and args[0] == "--variants":
        base = args[1]
        files = sorted(f for f in os.listdir(BM.ENT) if f.startswith(base + "_") and f.endswith(".png")
                       and not any(t in f for t in ("glow", "hatchling", "_e.png", "_n.png")))
        names = [base]
        sheet(names, out)
        return
    else:
        names = args
    sheet(names, out)


if __name__ == "__main__":
    main()
