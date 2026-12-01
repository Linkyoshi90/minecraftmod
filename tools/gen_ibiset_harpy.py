#!/usr/bin/env python3
"""Ibiset Harpy - the flamingo's geometry and animations (gen_flamingo_harpy.py) in a Harmontide ibis's colours.

    python tools/gen_ibiset_harpy.py                 # write the three asset files and the variants
    python tools/gen_ibiset_harpy.py --preview x.png # also render preview sheets

Field guide (twenty-fourth wave): a slim blue ibis hung with gold, a scribe of the old temples. Once a day she brings her
friend an enchanted book. Variants (ibiset_harpy_<variant>.png): sacred, scarlet, glossy, gold. Keep in sync with IbisetHarpy.Variant.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import harpy_lib as H  # noqa: E402
import gen_flamingo_harpy as Fl  # noqa: E402
import flamingo_kits as FK  # noqa: E402
from harpy_lib import rgb, ramp  # noqa: E402

NAME = "ibiset_harpy"
Fl.NAME = NAME                                     # the flamingo's model and animations, under her name
FK.LOOK = "ibiset"                                  # her own mesh on the flamingo's rig (flamingo_kits.py)

R = lambda *c: ramp([rgb(*x) for x in c])


def ibis(hair, fea, flight, bib, skirt, beak, tip, leg, eye=None):
    """a palette set: the harpy palette, and the bib, skirt, flight feather and beak ramps the flamingo paints with"""
    p = Fl.variant_pal(hair, fea, eye)
    p.LEG = R(*leg)
    return dict(pal=p, bib=R(*bib), skirt=R(*skirt), flight=R(*flight), beak=(R(*beak), R(*tip)))


GOLD_TIP = [(40, 34, 30), (70, 60, 50), (110, 92, 70)]
DARK_LEG = [(30, 32, 40), (50, 54, 64), (74, 78, 90), (100, 104, 118), (130, 134, 148)]
AMBER = [(120, 80, 10), (180, 130, 20), (230, 184, 50), (250, 222, 130), (255, 246, 210)]
BEAK = [(40, 44, 54), (70, 76, 90), (110, 116, 130), (150, 156, 170)]
# the American white ibis: all white with black wingtips, a red bill and legs, pale blue eyes; the blue is her tabard
DEFAULT = ibis(
    [(186, 186, 190), (214, 214, 218), (234, 234, 236), (246, 246, 248), (252, 252, 252), (255, 255, 255)],
    [(190, 190, 196), (216, 216, 222), (234, 234, 238), (246, 246, 248), (252, 252, 252), (255, 255, 255), (255, 255, 255)],
    [(10, 10, 12), (20, 20, 24), (34, 34, 40), (52, 52, 60), (80, 80, 90), (120, 120, 130), (170, 170, 180)],
    [(150, 110, 30), (200, 156, 50), (236, 200, 90), (250, 228, 150)],
    [(30, 60, 150), (70, 110, 200), (230, 190, 90), (250, 228, 150)],
    [(190, 70, 60), (220, 100, 86), (238, 132, 116), (250, 166, 150)], [(110, 30, 30), (150, 50, 46), (190, 80, 70)],
    [(180, 60, 56), (210, 90, 80), (232, 120, 106), (246, 156, 140), (254, 196, 184)],
    eye=[(80, 110, 140), (120, 150, 180), (160, 190, 214), (200, 220, 236), (236, 244, 250)])

VARIANTS = {
    # sacred: the white and black of the sacred ibis of the Nile
    "sacred": ibis([(150, 150, 156), (190, 190, 196), (220, 220, 226), (240, 240, 244), (250, 250, 252), (255, 255, 255)],
                    [(140, 140, 148), (180, 180, 188), (214, 214, 220), (236, 236, 240), (248, 248, 250), (254, 254, 255), (255, 255, 255)],
                    [(8, 8, 10), (16, 16, 20), (26, 26, 32), (40, 40, 48), (60, 60, 70), (90, 90, 100), (130, 130, 140)],
                    [(200, 160, 60), (226, 190, 90), (244, 214, 130), (252, 236, 180)],
                    [(20, 20, 26), (60, 60, 70), (230, 190, 90), (252, 236, 180)], BEAK, GOLD_TIP, DARK_LEG, eye=AMBER),
    # scarlet: the scarlet ibis of the mangroves
    "scarlet": ibis([(110, 10, 16), (160, 24, 26), (206, 44, 40), (236, 84, 70), (248, 134, 116), (254, 196, 180)],
                     [(90, 8, 12), (140, 18, 20), (190, 34, 32), (226, 66, 56), (244, 110, 94), (250, 170, 154), (255, 224, 214)],
                     [(30, 4, 8), (50, 8, 12), (84, 12, 16), (120, 18, 22), (160, 30, 30), (200, 60, 54), (230, 110, 96)],
                     [(200, 160, 60), (226, 190, 90), (244, 214, 130), (252, 236, 180)],
                     [(120, 14, 20), (190, 40, 36), (230, 190, 90), (252, 236, 180)], BEAK, GOLD_TIP, DARK_LEG, eye=AMBER),
    # glossy: the bronze and green sheen of the glossy ibis
    "glossy": ibis([(40, 22, 20), (70, 38, 30), (104, 60, 40), (140, 90, 56), (176, 130, 84), (214, 184, 136)],
                    [(30, 18, 18), (56, 32, 28), (88, 52, 38), (124, 80, 50), (70, 120, 90), (120, 170, 130), (190, 220, 180)],
                    [(10, 16, 14), (16, 28, 24), (24, 44, 36), (36, 66, 52), (54, 96, 74), (84, 130, 100), (130, 170, 140)],
                    [(200, 160, 60), (226, 190, 90), (244, 214, 130), (252, 236, 180)],
                    [(60, 34, 26), (110, 70, 44), (230, 190, 90), (252, 236, 180)], BEAK, GOLD_TIP, DARK_LEG, eye=AMBER),
    # gold: a scribe in the temple's gold
    "gold": ibis([(110, 74, 10), (160, 112, 20), (206, 152, 36), (236, 190, 70), (248, 222, 130), (254, 244, 200)],
                  [(80, 52, 6), (130, 90, 14), (180, 130, 28), (222, 170, 50), (244, 204, 100), (250, 230, 170), (255, 248, 226)],
                  [(50, 34, 6), (84, 56, 10), (124, 86, 16), (166, 120, 24), (206, 156, 40), (232, 192, 80), (248, 226, 140)],
                  [(20, 40, 110), (40, 70, 160), (80, 120, 210), (140, 176, 240)],
                  [(30, 60, 150), (70, 110, 200), (230, 190, 90), (250, 228, 150)], BEAK, GOLD_TIP, DARK_LEG, eye=[(20, 40, 100), (36, 70, 160), (60, 110, 210), (100, 150, 236), (170, 200, 250)]),
}


def paint(v=None):
    """the flamingo's painter with her skirt, flight feathers and jewellery recoloured (module globals there)"""
    v = v or DEFAULT
    Fl.LEAF, Fl.BLACK = v["skirt"], v["flight"]
    Fl.RING = ramp([rgb(196, 150, 50), rgb(232, 190, 80), rgb(250, 226, 150)])           # gold bracers and pendant
    return FK.paint(Fl.paint(v["pal"], v["bib"], v["beak"]), v)


def write_variants():
    tex_dir = os.path.join(H.REPO, "src", "main", "resources", "assets", "harmontide", "textures", "entity")
    for k, v in VARIANTS.items():
        H.write_png(os.path.join(tex_dir, f"{NAME}_{k}.png"), paint(v))
    print(f"{NAME}: {len(VARIANTS)} variants ({', '.join(VARIANTS)})")


if __name__ == "__main__":
    FK.declare()
    H.run(NAME, paint, FK.build_model, Fl.animations, speak="sing", head_center=(0, 23.5 + Fl.L), body_center=(0, 15.5 + Fl.L),
          face_views=[("idle", 0, 0, 0), ("sing", 0.5, 0, 0), ("stand1", 2.0, 0, 0), ("idle", 0, -40, 8)])
    write_variants()
