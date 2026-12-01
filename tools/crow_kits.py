#!/usr/bin/env python3
"""Body kits for the harpies on the crow's rig (gen_crow_harpy.py), so each one has a mesh of her own (2026-12-01).

Ten harpies share the crow's bones and animations. They used to share her cubes too, and told apart only by colour. A Kit
picks, per harpy: her hairstyle, a crest or headpiece, what she wears round her neck, the shape of her wings and tail, her
outfit, her legs and a prop. The crow's own kit (Kit()) builds exactly the crow as before.

    import gen_crow_harpy as Cr, crow_kits as K
    Cr.KIT = K.Kit(hair="bob", crest="halo", ...)        # before Cr.declare_parts()

The bones never change (Java and the animations name them); only their cubes do. Props above the head go in a bone named
hair_crest (hidden under a hat like the rest of the hair).
"""
import math
from dataclasses import dataclass

import harpy_lib as H
from harpy_lib import CLEAR, BROAD, pick, noise, ramp, rgb


@dataclass
class Kit:
    hair: str = "crow"          # crow | bob | hime | mane | fluffy | crop | pony | long | messy | twin
    crest: str = "tufts"        # tufts | jay | eagle | spikes | comb | crown | kokoshnik | sun | halo | none
    ruff: str = "crow"          # crow | fluff | scarf | band | gold | gorget | eri | hackle | coins | none
    wings: str = "fingered"     # fingered | round | pointed | great
    pale_secondaries: bool = False   # the secondaries in the ruff's colour (the condor's white wing patch)
    tail: str = "wedge"         # wedge | fan | fork | upright | plumes | square | long | graduated
    outfit: str = "wrap"        # wrap | robe | apron | armor | kimono | royal | courier | tribal | poncho | thief
    legs: str = "bare"          # bare | feathered
    prop: str = "pouch"         # pouch | scroll | none


CROW = Kit()

# ----------------------------------------------------------------------------- the extra parts each option needs
EXTRA = {
    ("hair", "bob"): [("strand_b", 1.5, 4.5, 1)],
    ("hair", "hime"): [("bang_h", 1.75, 3.5, .5)],
    ("hair", "fluffy"): [("strand_c", 2.25, 8, 1.5), ("strand_d", 2, 4, 2)],
    ("hair", "crop"): [("strand_b", 1.5, 4.5, 1)],
    ("hair", "pony"): [("strand_p", 2, 11, 1.5), ("tie", 1.75, 1.5, 1.5)],
    ("hair", "messy"): [("strand_b", 1.5, 4.5, 1)],
    ("hair", "twin"): [("strand_p", 2, 11, 1.5), ("tie", 1.75, 1.5, 1.5)],
    ("crest", "jay"): [("crest_f", 1.25, 5.5, .5)],
    ("crest", "eagle"): [("crest_f", 1.25, 5.5, .5)],
    ("crest", "spikes"): [("spike", 1, 6, .5)],
    ("crest", "comb"): [("comb_a", .75, 2, 1.75), ("comb_b", .75, 2.75, 1.75)],
    ("crest", "crown"): [("crown_a", 5.5, 1.5, 5.5), ("crown_b", 4, 2, 4), ("crown_c", 2.5, 2, 2.5), ("crown_d", 1, 2, 1),
                         ("crown_e", .5, 3, 2.5)],
    ("crest", "kokoshnik"): [("kok", 9, 5.5, .5)],
    ("crest", "sun"): [("sun", 8.5, 8.5, .25)],
    ("crest", "halo"): [("halo", 7, .25, 7)],
    ("ruff", "crow"): [("ruff", 1.5, 2.5, .5), ("ruff_side", .5, 2.5, 1.5)],
    ("ruff", "fluff"): [("puff", 2.25, 2, 1.75)],
    ("ruff", "scarf"): [("scarf", 4.5, 1.5, 3.75), ("scarf_tail", 1.25, 6, .25)],
    ("ruff", "band"): [("neckband", 4.25, 1.5, 3.5)],
    ("ruff", "gold"): [("gcollar", 5.5, 1.75, .25)],
    ("ruff", "gorget"): [("gorget", 4.5, 1.75, 3.75)],
    ("ruff", "eri"): [("eri", 1, 4, .25)],
    ("ruff", "hackle"): [("hackle", 1.5, 4.5, .5)],
    ("ruff", "coins"): [("coin", 1, 1, .25), ("chain", 4.5, .25, .25)],
    ("wings", "round"): [("sec_r", 1.5, 7, .5), ("prim_r", 1.5, 7.5, .5)],
    ("wings", "pointed"): [("prim_p", 1.5, 13, .5)],
    ("wings", "great"): [("sec_g", 1.75, 10, .5), ("prim_g", 2, 13, .5)],
    ("tail", "fan"): [("tail_r", 1.5, 6.5, .5)],
    ("tail", "fork"): [("tail_long", 1.5, 13, .5), ("tail_s", 1.5, 6, .5)],
    ("tail", "upright"): [("sickle", 1.5, 8, .5)],
    ("tail", "plumes"): [("plume", 1, 12, .25), ("tail_s", 1.5, 6, .5)],
    ("tail", "square"): [("tail_sq", 1.75, 7, .5)],
    ("tail", "long"): [("tail_long", 1.5, 13, .5)],
    ("tail", "graduated"): [("tail_mag", 1.5, 17, .5), ("tail_long", 1.5, 13, .5), ("tail_s", 1.5, 6, .5)],
    ("outfit", "robe"): [("robe", 2, 9, .5), ("robe_side", .5, 9, 2.5)],
    ("outfit", "apron"): [("dress", 2, 6.5, .5), ("dress_side", .5, 6.5, 2.5), ("apron", 4.5, 6, .25), ("bib", 3, 2.5, .25),
                          ("bow", 2.5, 1.25, .5)],
    ("outfit", "armor"): [("pauldron", 2.75, 1.5, 2.75), ("breastplate", 5.25, 3, .5), ("tasset", 2, 4, .5), ("greave", 2.25, 3.5, 2.25)],
    ("outfit", "kimono"): [("kim", 2, 9.5, .5), ("kim_side", .5, 9.5, 2.5), ("obi", 5.75, 2.25, 4.25), ("obi_bow", 3.5, 2, 1),
                           ("sode", 2.25, 4.5, 3.25), ("sleeve_up", 2, 3.5, 2), ("bell", .75, .75, .75)],
    ("outfit", "royal"): [("dhoti", 3, 8, .25), ("dress", 2, 6.5, .5), ("dress_side", .5, 6.5, 2.5), ("armlet", 2, .75, 2)],
    ("outfit", "courier"): [("shorts", 5.5, 2, 4), ("strap", .75, 7.5, .25), ("satchel", 3, 2.5, 1.5), ("letter", 2, 1.5, .25)],
    ("outfit", "tribal"): [("fskirt", 1.5, 6, .5), ("armlet", 2, .75, 2)],
    ("outfit", "poncho"): [("poncho", 6.5, 4.5, .25), ("dress", 2, 6.5, .5), ("dress_side", .5, 6.5, 2.5)],
    ("outfit", "thief"): [("shorts", 5.5, 2, 4), ("capelet", 6.75, 4.5, .25), ("pouchlet", 1.25, 1.5, 1)],
    ("legs", "feathered"): [("trousers", 2.5, 5, 2.5)],
    ("prop", "pouch"): [("pouch", 2, 2, 1.5), ("trinket", .5, 1.5, .5), ("key", .5, 2, .25), ("clip", 1, 1, .5)],
    ("prop", "scroll"): [("scroll", 1, 3.5, 1), ("seal", .75, .75, .25)],
}


def declare(kit):
    for field in ("hair", "crest", "ruff", "wings", "tail", "outfit", "legs", "prop"):
        for args in EXTRA.get((field, getattr(kit, field)), []):
            H.part(*args)


STRANDS = {"crow": {"strand_s1", "strand_s2", "strand_l1"}, "hime": {"strand_m1", "strand_l1", "strand_l2"},
           "mane": {"strand_l1", "strand_l2", "strand_m1", "strand_m2"}, "pony": {"strand_s1", "strand_s2"}, "twin": {"strand_s1", "strand_s2"},
           "long": {"strand_m1", "strand_m2", "strand_l1", "strand_l2"}, "messy": {"strand_s1", "strand_s2"}}


def prune(kit):
    """drop the standard parts this kit never builds, so her texture stays small"""
    drop = {"bang_d", "bang_e"}
    drop |= {"strand_s1", "strand_s2", "strand_m1", "strand_m2", "strand_l1", "strand_l2"} - STRANDS.get(kit.hair, set())
    if kit.hair != "crow":
        drop.add("hfeather")
    if kit.hair in ("hime", "crop"):
        drop.add("frame")
    if kit.outfit != "wrap":
        drop |= {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel"}
    if kit.outfit not in ("wrap", "courier", "tribal", "royal", "armor"):
        drop.add("bracer")
    if kit.outfit not in ("wrap", "courier", "tribal", "royal"):
        drop.add("trim")
    if kit.outfit == "kimono":
        drop |= {"cuff_f", "sash", "buckle"}
    if kit.wings in ("round", "great"):
        drop |= {"sec_a", "sec_b"}
    if kit.wings != "fingered":
        drop |= {"prim_a", "prim_b"}
    if kit.tail != "wedge":
        drop |= {"tail_f", "tail_g"}
    if kit.crest not in ("tufts", "none", "sun"):
        drop |= {"ahoge", "ahoge_tip"}
    if kit.crest != "tufts" and kit.hair != "mane":
        drop.add("tuft")
    for p in drop:
        H.PARTS.pop(p, None)


# ----------------------------------------------------------------------------- geometry (C / HG lift by the crow's L)
def hair(kit, C, HG):
    """(head cubes, hair_side_r cubes, hair_back cubes) for every style but the crow's own"""
    s = kit.hair
    head, side, back = [], [], []
    if s in ("bob", "fluffy"):
        for i, (p, x, rz) in enumerate((("bang_a", -4.6, -4), ("bang_c", -3.1, 3), ("bang_a", -1.6, -2), ("bang_c", -0.1, 2),
                                        ("bang_a", 1.4, -3), ("bang_c", 2.9, 4))):
            head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz))
    elif s == "hime":
        for i in range(6):
            head.append(HG("bang_h", -4.7 + 1.55 * i, 28.4, -5.35 + 0.1 * (i % 2), 0))
    elif s == "crop":
        for i, x in enumerate((-4.4, -2.8, -1.2, 0.4, 2.0)):
            head.append(HG("bang_a", x, 28.5, -5.35 + 0.1 * (i % 2), -14))
    else:                                       # mane, pony, long, messy: the crow's swept bangs, wilder for the mane
        k = 1.8 if s == "mane" else 1.0
        for i, (p, x, rz) in enumerate((("bang_b", -4.6, -7), ("bang_a", -3.0, 5), ("bang_c", -1.6, -4), ("bang_a", -0.1, 6),
                                        ("bang_c", 1.4, -5), ("bang_b", 3.0, 8))):
            head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz * k))
    if s not in ("hime", "crop"):
        head.append(HG("frame", -4.9, 28, -5.0, -4))
        head.append(H.mirror_cube(head[-1]))

    if s == "bob":
        side = [("strand_b", -6.0, 26.6, -3.2, -5, 0), ("strand_b", -6.1, 26.6, -1.6, -7, 0),
                ("strand_b", -6.0, 26.6, 0.2, -8, 2), ("strand_b", -5.9, 26.6, 1.8, -9, 3)]
        back = [("strand_b", -4.6 + 1.05 * i, 27.2, 4.85 + 0.2 * (i % 2), (-4.6 + 1.05 * i) * 1.5, 8) for i in range(9)]
    elif s == "hime":
        side = [("strand_m1", -6.0, 26.4, -3.3, -2, 0), ("strand_l1", -6.1, 26.6, -1.5, -3, 0),
                ("strand_l2", -6.0, 26.6, 0.5, -3, 2), ("strand_l1", -5.9, 26.6, 2.3, -4, 3)]
        back = [("strand_l1" if i % 2 else "strand_l2", -5.0 + 0.95 * i, 27.0, 4.9 + 0.2 * (i % 2), (-5.0 + 0.95 * i) * 0.6, 4 + i % 2)
                for i in range(11)]
    elif s == "mane":
        side = [("strand_m1", -6.2, 26.4, -3.2, -14, 0), ("strand_m2", -6.5, 26.0, -1.4, -18, 2),
                ("strand_m1", -6.4, 26.4, 0.6, -16, 4), ("strand_m2", -6.2, 26.4, 2.4, -20, 6)]
        names = ["strand_l1", "strand_m1", "strand_l2", "strand_m2"]
        back = [(names[i % 4], -5.4 + 0.9 * i, 27.0, 4.8 + 0.3 * (i % 3), (-5.4 + 0.9 * i) * 4.0, 10 + 3 * (i % 3)) for i in range(13)]
        for x, rz, rx in ((-1.6, -30, -10), (0.4, 20, -20), (2.0, 40, -6)):
            head.append(C("tuft", [x - 0.75, 28.2, -0.5], pivot=[x, 28.2, 0.25], rotation=[rx, 0, rz]))
    elif s == "fluffy":
        side = [("strand_d", -6.6, 27.0, -3.0, -10, 0), ("strand_d", -6.8, 24.4, -1.2, -14, 4), ("strand_d", -6.5, 27.0, 1.0, -12, 6)]
        back = [("strand_c", -5.6 + 1.25 * i, 27.6, 4.7 + 0.25 * (i % 2), (-5.6 + 1.25 * i) * 3.0, 12 + 4 * (i % 2)) for i in range(9)]
    elif s == "crop":
        side = [("strand_b", -5.9, 26.8, -2.8, -4, 0)]
        back = [("strand_b", -3.9 + 1.3 * i, 27.0, 4.8, (-3.9 + 1.3 * i) * 1.5, 4) for i in range(7)]
    elif s == "pony":
        side = [("strand_s1", -6.1, 26.4, -3.2, -6, 0), ("strand_s2", -6.0, 26.4, -1.0, -8, 2)]
        back = [("strand_s1", -4.4 + 1.1 * i, 26.6, 4.9, (-4.4 + 1.1 * i) * 2, 6) for i in range(9)]
        back += [("strand_p", x, 28.6, 5.3 + 0.2 * k, rz, 26) for k, (x, rz) in enumerate(((-2.2, -6), (-1.0, 0), (0.2, 6)))]
    elif s == "long":
        side = [("strand_m1", -6.1, 26.2, -3.2, -6, 0), ("strand_m2", -6.3, 25.4, -1.6, -9, 0),
                ("strand_l1", -6.2, 26.2, 0.6, -7, 3), ("strand_l2", -6.0, 26.2, 2.4, -10, 4)]
        back = [("strand_l1" if i % 2 else "strand_l2", -4.8 + 0.96 * i, 26.8, 4.9 + 0.3 * (i % 3), (-4.8 + 0.96 * i) * 2.0, 6 + 2 * (i % 3))
                for i in range(11)]
    elif s == "twin":                           # a magpie's mischief: twin tails high on the head
        side = [("strand_s1", -6.1, 26.4, -3.2, -6, 0), ("strand_s2", -6.0, 26.4, -1.0, -8, 2)]
        back = [("strand_s1" if i % 2 else "strand_s2", -4.4 + 1.1 * i, 26.6, 4.9, (-4.4 + 1.1 * i) * 2, 6) for i in range(9)]
    elif s == "messy":
        side = [("strand_s1", -6.2, 26.4, -3.0, -12, 0), ("strand_b", -6.3, 26.4, -0.6, -16, 4), ("strand_s2", -6.1, 26.4, 1.8, -14, 6)]
        back = [("strand_s1" if i % 2 else "strand_s2", -4.6 + 1.15 * i, 27.0, 4.8 + 0.25 * (i % 2), (-4.6 + 1.15 * i) * 3.5, 14 + 3 * (i % 2))
                for i in range(9)]
    out_back = [HG(*b) for b in back]
    if s == "pony":
        out_back.append(C("tie", [-0.875, 27.4, 4.6]))
    side_out = [HG(*sd) for sd in side]
    if s == "twin":                             # each tail hangs from high behind the ear, flaring out (mirrored with hair_side_r)
        side_out += [HG("strand_p", -6.4, 28.8, 2.6, -24, 16), C("tie", [-6.6, 27.6, 2.4])]
    return head, side_out, out_back


def crest(kit, C):
    """cubes of the hair_crest bone (pivot at the crown)"""
    s, out = kit.crest, []

    def up(p, x, y, z, rx, rz=0):
        w, h, d = H.PARTS[p]["size"]
        return C(p, [x - w / 2, y, z - d / 2], pivot=[x, y, z], rotation=[rx, 0, rz])
    if s == "jay":
        for i, rx in enumerate((-18, -32, -46, -60)):
            out.append(up("crest_f", 0, 28.2, -1.6 + 1.0 * i, rx))
    elif s == "eagle":
        for sx in (-1, 1):
            for k, (rx, rz) in enumerate(((-58, 22), (-70, 36))):
                out.append(up("crest_f", sx * 1.0, 27.8, 2.0 + 0.6 * k, rx, sx * rz))
    elif s == "spikes":
        for x, z, rx in ((-1.8, 0.0, -48), (0.0, -0.6, -40), (1.8, 0.0, -48), (-1.0, 1.8, -68), (1.0, 1.8, -68)):
            out.append(up("spike", x, 28.2, z, rx, -x * 9))
    elif s == "comb":
        for p, z in (("comb_a", -2.6), ("comb_b", -0.9), ("comb_a", 0.8)):
            out.append(up(p, 0, 28.3, z, -6))
    elif s == "crown":
        out += [C("crown_a", [-2.75, 28.5, -2.75]), C("crown_b", [-2.0, 30.0, -2.0]), C("crown_c", [-1.25, 32.0, -1.25]),
                C("crown_d", [-0.5, 34.0, -0.5])]
        e = C("crown_e", [-5.3, 24.2, -1.6], pivot=[-5.05, 27.2, -0.35], rotation=[0, 0, -10])
        out += [e, H.mirror_cube(e)]
    elif s == "kokoshnik":
        out.append(C("kok", [-4.5, 27.6, -3.4], pivot=[0, 27.6, -3.15], rotation=[-12, 0, 0]))
    elif s == "sun":
        out.append(C("sun", [-4.25, 22.8, 6.6]))
    elif s == "halo":
        out.append(C("halo", [-3.5, 31.2, -3.5], pivot=[0, 31.3, 0], rotation=[-8, 0, 0]))
    return out


def ruff(kit, C, HG):
    s, out = kit.ruff, []
    if s == "fluff":
        for k in range(10):
            th = 360.0 * k / 10
            a = math.radians(th)
            cx, cz = -3.0 * math.sin(a), -2.6 * math.cos(a)
            out.append(C("puff", [cx - 1.125, 17.9, cz - 0.875], inflate=0.15, pivot=[cx, 18.9, cz], rotation=[0, th, 0]))
    elif s == "scarf":
        out.append(C("scarf", [-2.25, 18.8, -1.875]))
        out.append(HG("scarf_tail", -2.2, 19.8, 2.0, -14, 16))
        out.append(HG("scarf_tail", -1.0, 19.6, 2.1, -4, 12))
    elif s == "band":
        out.append(C("neckband", [-2.125, 18.85, -1.75]))
    elif s == "gold":
        out.append(C("gcollar", [-2.75, 18.1, -2.7], pivot=[0, 19.85, -2.4], rotation=[-34, 0, 0]))
        out.append(C("gcollar", [-2.75, 18.1, 2.2], pivot=[0, 19.85, 2.3], rotation=[30, 0, 0]))
    elif s == "gorget":
        out.append(C("gorget", [-2.25, 18.7, -1.875]))
    elif s == "eri":
        e = C("eri", [-1.35, 15.6, -2.95], pivot=[-0.85, 19.6, -2.8], rotation=[0, 0, -24])
        out += [e, H.mirror_cube(e)]
    elif s == "coins":                          # a necklace of stolen coins
        out.append(C("chain", [-2.25, 19.2, -1.75]))
        for i in range(7):
            x = -2.15 + 0.72 * i
            out.append(HG("coin", x - 0.5, 19.2 - 0.18 * (3 - abs(i - 3)), -1.95, (i - 3) * 6, -10))
    elif s == "hackle":
        for i, x in enumerate((-2.4, -0.9, 0.6, 2.0)):
            out.append(HG("hackle", x, 20.4, -2.25 - 0.1 * (i % 2), (-1) ** i * 5, -34))
            out.append(HG("hackle", x, 20.4, 1.85 + 0.1 * (i % 2), (-1) ** i * 5, 34))
        for z in (-1.0, 0.6):
            r = HG("hackle", -3.6, 20.4, z, -32)
            out += [r, H.mirror_cube(r)]
    return out


def wings(kit, C, HG):
    """(secondaries for wing_r, primaries for wing_tip_r)"""
    s = kit.wings
    if s == "round":
        sec = [HG("sec_r", x, 12.5, 2.3 + 0.25 * (i % 2), ang) for i, (x, ang) in enumerate(zip((-9.5, -8.25, -7, -5.75, -4.5), (-8, -6, -4, -2, 0)))]
        pr = [HG("prim_r", x, 12.5, 2.8 + 0.25 * (i % 2), ang) for i, (x, ang) in enumerate(zip((-10.0, -8.5, -7.0, -5.5), (-16, -11, -6, -2)))]
    elif s == "pointed":
        sec = [HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5, 2.3 + 0.25 * (i % 2), ang)
               for i, (x, ang) in enumerate(zip((-9.5, -8.25, -7, -5.75, -4.5), (-8, -6, -4, -2, 0)))]
        pr = [HG("prim_p", x, 12.5, 2.8 + 0.25 * (i % 2), ang) for i, (x, ang) in enumerate(zip((-9.6, -8.6, -7.6, -6.6, -5.6), (-14, -11, -8, -5, -2)))]
    else:   # great
        xs = [-11.25 + 1.3 * i for i in range(6)]
        sec = [HG("sec_g", x, 12.8, 2.3 + 0.25 * (i % 2), ang) for i, (x, ang) in enumerate(zip(xs, (-14, -11, -8, -5, -2, 0)))]
        sec.append(C("cov_c", [-11.5, 8.4, 3.9]))
        pr = [HG("prim_g", x, 12.8, 2.8 + 0.25 * (i % 2), ang)
              for i, (x, ang) in enumerate(zip((-13.5, -12.0, -10.5, -9.0, -7.5, -6.0, -4.5), (-38, -31, -24, -17, -11, -6, -2)))]
    return sec, pr


def tail(kit, HG):
    s = kit.tail
    if s == "fan":
        return [HG("tail_r", -4.4 + 1.2 * i, 12.9, 3.4 + 0.2 * (i % 2), -24 + 8 * i, 6) for i in range(7)]
    if s == "fork":
        return ([HG("tail_long", -3.2, 12.8, 3.6, -16, 8), HG("tail_long", 1.7, 12.8, 3.6, 16, 8)]
                + [HG("tail_s", x, 12.8, 3.4, a, 6) for x, a in ((-2.0, -5), (-0.75, 0), (0.5, 5))])
    if s == "upright":
        return [HG("sickle", -3.2 + 1.35 * i, 13.2, 3.6 + 0.2 * (i % 2), -24 + 12 * i, 138 - 8 * abs(i - 2)) for i in range(5)]
    if s == "plumes":
        return ([HG("tail_s", x, 12.8, 3.4, a, 8) for x, a in ((-2.6, -10), (-0.75, 0), (1.1, 10))]
                + [HG("plume", x, 12.6, 3.9, a, 30) for x, a in ((-1.4, -7), (0.4, 7))])
    if s == "square":
        return [HG("tail_sq", -4.2 + 1.3 * i, 12.8, 3.4 + 0.2 * (i % 2), -10 + 4 * i, 8) for i in range(6)]
    if s == "long":
        return [HG("tail_long", x, 12.7, 3.4 + 0.25 * (i % 2), ang, 7) for i, (x, ang) in enumerate(zip((-3.3, -2.0, -0.75, 0.5, 1.8), (-8, -4, 0, 4, 8)))]
    if s == "graduated":                        # the magpie's: two very long middle feathers, each pair out shorter
        return ([HG("tail_mag", x, 12.7, 3.5 + 0.2 * i, a, 8) for i, (x, a) in enumerate(((-1.3, -2), (-0.2, 2)))]
                + [HG("tail_long", x, 12.7, 3.4, a, 8) for x, a in ((-2.5, -7), (1.0, 7))]
                + [HG("tail_s", x, 12.7, 3.3, a, 8) for x, a in ((-3.6, -12), (2.1, 12))])
    return None


def panels(part, side_part, C, HG, z_front=-2.75, z_back=2.25, ytop=13.7, n_front=5, n_back=4, flare=6):
    """a closed skirt of overlapping panels round the hips"""
    out = []
    for i in range(n_front):
        x = -3.0 + 5.0 * i / max(1, n_front - 1)
        out.append(HG(part, x, ytop, z_front - 0.12 * (i % 2), (i - (n_front - 1) / 2) * 2, -flare))
    for i in range(n_back):
        x = -3.0 + 5.0 * i / max(1, n_back - 1)
        out.append(HG(part, x, ytop, z_back + 0.12 * (i % 2), (i - (n_back - 1) / 2) * 2, flare))
    h = H.PARTS[side_part]["size"][1]
    for z in (-2.2, 0.0):
        sp = C(side_part, [-3.45, ytop - h, z], pivot=[-3.2, ytop, z + 1.25], rotation=[0, 0, -flare])
        out += [sp, H.mirror_cube(sp)]
    return out


def outfit(kit, C, HG, cx):
    """{bone: extra cubes}; and the crow's own pieces this outfit drops"""
    s = kit.outfit
    add = {"body": [], "skirt": [], "arm_r": [], "forearm_r": [], "shin_r": []}
    if s == "robe":
        add["skirt"] = panels("robe", "robe_side", C, HG)
    elif s == "apron":
        add["skirt"] = panels("dress", "dress_side", C, HG, flare=10) + [HG("apron", -2.25, 13.9, -3.1, 0, -9)]
        add["body"] = [C("bib", [-1.5, 16.0, -2.7]), C("bow", [-1.25, 12.6, 2.0])]
    elif s == "armor":
        add["body"] = [C("breastplate", [-2.625, 16.0, -2.95])]
        p = C("pauldron", [-4.75, 18.6, -1.375], pivot=[-3.25, 19.6, 0], rotation=[0, 0, 16])
        add["arm_r"] = [p]
        add["skirt"] = ([HG("tasset", x, 13.6, -2.75 - 0.1 * (i % 2), (i - 1) * 4, -12) for i, x in enumerate((-3.0, -1.0, 1.0))]
                        + [HG("tasset", x, 13.6, 2.25 + 0.1 * (i % 2), (i - 1) * 4, 12) for i, x in enumerate((-3.0, -1.0, 1.0))])
        add["shin_r"] = [H.cube("greave", [cx - 1.125, 5.0, -1.125])]
    elif s == "kimono":
        add["skirt"] = panels("kim", "kim_side", C, HG, flare=4)
        add["body"] = [C("obi", [-2.875, 12.3, -2.125]), C("obi_bow", [-1.75, 12.4, 2.05])]
        add["body"] += [C("bell", [x, 11.6, -2.55]) for x in (-1.4, -0.375, 0.65)]
        add["arm_r"] = [C("sleeve_up", [-4.25, 15.75, -1.0])]
        add["forearm_r"] = [C("sode", [-4.375, 11.6, -1.25])]
    elif s == "royal":
        add["skirt"] = panels("dress", "dress_side", C, HG, flare=8) + [HG("dhoti", -1.5, 13.8, -3.05, 0, -5)]
        add["arm_r"] = [C("armlet", [-4.25, 17.6, -1.0])]
        add["shin_r"] = [H.cube("armlet", [cx - 1.0, 2.6, -1.0])]
    elif s == "courier":
        add["skirt"] = [C("shorts", [-2.75, 11.7, -2.0])]
        add["body"] = [C("strap", [-0.375, 13.2, -2.6], pivot=[0, 16.95, -2.475], rotation=[0, 0, 38]),
                       C("satchel", [2.5, 10.4, -1.0]), C("letter", [3.0, 12.4, -0.5], pivot=[4.0, 12.4, -0.4], rotation=[0, 0, 8])]
    elif s == "tribal":
        sk = []
        for i in range(6):
            x = -3.2 + 1.2 * i
            sk.append(HG("fskirt", x, 13.8, -2.75 - 0.12 * (i % 2), (i - 2.5) * 5, -10))
            sk.append(HG("fskirt", x, 13.8, 2.25 + 0.12 * (i % 2), (i - 2.5) * 5, 10))
        for z in (-1.4, 0.6):
            r = HG("fskirt", -3.9, 13.8, z, -22)
            sk += [r, H.mirror_cube(r)]
        add["skirt"] = sk
        add["arm_r"] = [C("armlet", [-4.25, 17.6, -1.0])]
    elif s == "poncho":
        add["skirt"] = panels("dress", "dress_side", C, HG, flare=8)
        add["body"] = [C("poncho", [-3.25, 15.2, -2.95], pivot=[0, 19.7, -2.6], rotation=[-9, 0, 0]),
                       C("poncho", [-3.25, 15.2, 2.0], pivot=[0, 19.7, 2.2], rotation=[9, 0, 0])]
    elif s == "thief":                          # shorts, a short capelet, a belt hung with little pouches
        add["skirt"] = [C("shorts", [-2.75, 11.7, -2.0])] + [C("pouchlet", [x, 11.3, -2.6]) for x in (-2.7, 1.45)]
        add["body"] = [C("capelet", [-3.375, 15.4, 1.9], pivot=[0, 19.9, 2.0], rotation=[10, 0, 0])]
    return add


# ----------------------------------------------------------------------------- painting
SILVER = ramp([rgb(90, 96, 112), rgb(150, 158, 178), rgb(210, 216, 232)])
WHITE = ramp([rgb(196, 192, 186), rgb(226, 222, 216), rgb(244, 242, 238), rgb(255, 255, 252)])
COMB = ramp([rgb(120, 16, 20), rgb(176, 30, 32), rgb(214, 52, 46), rgb(240, 96, 80)])
SUN = ramp([rgb(170, 30, 20), rgb(214, 70, 26), rgb(240, 130, 40), rgb(252, 196, 80), rgb(255, 236, 160)])
LEATHER = ramp([rgb(20, 14, 12), rgb(44, 30, 24), rgb(78, 54, 40), rgb(110, 80, 58)])
PAPER = ramp([rgb(196, 176, 140), rgb(226, 210, 176), rgb(244, 234, 210)])


def flip(fn):
    """a feather painter for a part that points up: its tip at the top"""
    return lambda f, x, y, w, h: fn(f, x, h - 1 - y, w, h)


def paint(pt, v, kit):
    pal, rpal = v.pal, v.ruff
    CLOTH, BEAD = v.cloth, v.bead
    sh = lambda *ix: tuple(min(6, i + v.shift) for i in ix)
    feather = lambda p, *spec, **kw: H.feather_fn(p, *spec, **kw)

    # ---- hair extras: strand_* and bang_* are painted by H.paint_hair; the tie is metal
    pt("tie", "all", lambda f, x, y, w, h: BEAD[2] if (x + y) % 3 == 0 else pick(BEAD, 0.4, x, y))

    # ---- crests
    pt("crest_f", "all", flip(feather(pal, 1, 2, 3)) if kit.crest == "jay" else flip(feather(rpal, *sh(1, 2, 4))))
    tip = BEAD[2]
    spike = flip(feather(pal, 0, 1, 2))
    pt("spike", "all", lambda f, x, y, w, h: tip if (f in BROAD and abs(x - w // 2) == ((y // 2) % 2)) else spike(f, x, y, w, h))
    for p in ("comb_a", "comb_b"):
        pt(p, "all", lambda f, x, y, w, h: CLEAR if (f in ("north", "south", "east", "west") and y == 0 and (x + 1) % 3 == 0)
           else pick(COMB, 0.65 - 0.4 * y / h + (noise(x, y, 81) - 0.5) * 0.12, x, y))

    def gold(gem=None):
        def fn(f, x, y, w, h):
            if gem is not None and f in BROAD and (x - w // 2) % 4 == 0 and y == h // 2:
                return gem
            if y == 0 or y == h - 1:
                return BEAD[2]
            return pick(BEAD, 0.45 + (noise(x, y, 83) - 0.5) * 0.3, x, y)
        return fn
    gem = CLOTH[1] if kit.outfit != "royal" else rgb(190, 30, 50)
    for p in ("crown_a", "crown_b", "crown_c"):
        pt(p, "all", gold(gem))
    pt("crown_d", "all", lambda f, x, y, w, h: BEAD[2])
    pt("crown_e", "all", lambda f, x, y, w, h: CLEAR if (f in ("east", "west") and y > h * 0.6 and abs(x - w / 2 + 0.5) > (h - y) * 0.5)
       else gold(gem)(f, x, y, w, h))

    def kok(f, x, y, w, h):
        if f in BROAD:
            u, vv = (x + 0.5 - w / 2) / (w / 2), (h - y - 0.5) / h
            if vv > 1.0 - u * u * 0.95:
                return CLEAR                                       # the arch
            if vv > 0.96 - u * u * 0.95 or y == h - 1:
                return BEAD[2]
            if (x + y) % 5 == 0 and y < h - 3:
                return WHITE[3]                                    # pearls
            return pick(CLOTH, 0.55 + 0.25 * vv, x, y)
        return BEAD[1]
    pt("kok", "all", kok)

    def sun(f, x, y, w, h):
        if f not in BROAD:
            return SUN[1]
        r = math.hypot(x + 0.5 - w / 2, y + 0.5 - h / 2) / (w / 2)
        ang = math.atan2(y + 0.5 - h / 2, x + 0.5 - w / 2)
        if r > 1.0 or (r > 0.78 and math.cos(ang * 12) < 0.3):
            return CLEAR                                           # rays
        return pick(SUN, 0.9 - 0.7 * r, x, y)
    pt("sun", "all", sun)

    def halo(f, x, y, w, h):
        r = math.hypot(x + 0.5 - w / 2, y + 0.5 - h / 2) / (w / 2)
        if f in ("up", "down"):
            return BEAD[2] if 0.72 <= r <= 0.86 else (BEAD[1] if 0.62 <= r <= 0.98 else CLEAR)
        return BEAD[1] if (x < 2 or x > w - 3) else CLEAR
    pt("halo", "all", halo)

    # ---- neck
    pt("puff", "all", lambda f, x, y, w, h: pick(rpal.FEA, min(1.0, 0.62 + 0.08 * v.shift + 0.25 * (1 - y / h) + (noise(x, y, 85) - 0.5) * 0.22), x, y)
       if not (f in BROAD + ("east", "west") and y == h - 1 and noise(x, y, 86) > 0.5) else CLEAR)

    def stripes(f, x, y, w, h):
        if y in (1, h - 2) and f not in ("up", "down"):
            return BEAD[1]
        return pick(CLOTH, 0.5 + (noise(x, y, 87) - 0.5) * 0.2 - (0.12 if f in ("east", "west") else 0), x, y)
    pt("scarf", "all", stripes)
    pt("scarf_tail", "all", lambda f, x, y, w, h: CLEAR if (y == h - 1 and x % 2) else (BEAD[1] if y in (h - 3,) else pick(CLOTH, 0.45 + (noise(x, y, 88) - 0.5) * 0.2, x, y)))

    def band(f, x, y, w, h):
        base = pick(rpal.FEA, 0.55 + (noise(x, y, 89) - 0.5) * 0.15, x, y)
        k = (x + y) % 6
        tint = (60, 150, 110) if k < 3 else (140, 80, 160)          # the rock dove's green and purple neck sheen
        return tuple(int(base[i] * 0.6 + tint[i] * 0.4) for i in range(3)) + (255,)
    pt("neckband", "all", band)
    pt("gcollar", "all", lambda f, x, y, w, h: (rgb(190, 30, 50) if (f in BROAD and y == h // 2 and x % 4 == 1) else gold()(f, x, y, w, h)))

    def plate(lines=True):
        def fn(f, x, y, w, h):
            if lines and f in BROAD and (y == h - 2 or (x == w // 2 and y < h - 2)):
                return BEAD[2]
            if f in BROAD and (x in (0, w - 1) or y == 0):
                return CLOTH[3]
            t = 0.45 + 0.25 * (1 - y / max(1, h)) + (noise(x, y, 91) - 0.5) * 0.1
            if f in ("east", "west"):
                t -= 0.12
            return pick(CLOTH, t, x, y)
        return fn
    for p in ("gorget", "pauldron", "breastplate", "tasset", "greave"):
        pt(p, "all", plate(p != "gorget"))
    pt("eri", "all", lambda f, x, y, w, h: pick(WHITE, 0.7, x, y))
    pt("hackle", "all", feather(rpal, *sh(1, 2, 3)))

    # ---- wings and tail
    wpal = rpal if kit.pale_secondaries else pal
    pt("sec_r", "all", feather(pal, 1, 2, 3, rounded=True))
    pt("prim_r", "all", feather(pal, 0, 1, 2, rounded=True))
    pt("prim_p", "all", feather(pal, 0, 1, 2, 0))
    pt("sec_g", "all", feather(wpal, *(sh(2, 3, 4) if kit.pale_secondaries else (1, 2, 3))))
    pt("prim_g", "all", feather(pal, 0, 1, 2))
    pt("tail_r", "all", feather(pal, 2, 3, 3, 0, rounded=True))
    pt("tail_long", "all", feather(pal, 0, 1, 3))
    pt("tail_s", "all", feather(pal, 1, 2, 3))
    pt("sickle", "all", feather(pal, 1, 2, 4, rounded=True))
    pt("plume", "all", feather(rpal, *sh(2, 3, 4), rounded=True))
    pt("tail_sq", "all", feather(pal, 1, 2, 3, 0, rounded=True))
    pt("fskirt", "all", feather(rpal, *sh(1, 2, 3)))
    pt("trousers", "all", lambda f, x, y, w, h: CLEAR if (f not in ("up", "down") and y >= h - 2 and noise(x, y, 93) > 0.45)
       else pick(pal.FEA, pal.fluff_t + 0.1 * ((x + y // 2) % 3 == 0) + (noise(x, y, 94) - 0.5) * 0.25 - 0.15 * (y / h), x, y))

    # ---- clothes
    def panel(trim_rows=2, pattern=None):
        def fn(f, x, y, w, h):
            if f in ("up", "down"):
                return CLOTH[1]
            if y >= h - trim_rows:
                return BEAD[2] if (y == h - 1 and x % 2 == 0) else BEAD[1]
            t = 0.45 + (noise(x, y, 95) - 0.5) * 0.16
            if f in BROAD and x % 4 == 0:
                t -= 0.12                                           # folds
            if pattern and pattern(x, y):
                t += 0.32
            if f in ("east", "west"):
                t -= 0.08
            return pick(CLOTH, t, x, y)
        return fn
    pt("robe", "all", panel())
    pt("robe_side", "all", panel())
    for p in ("dress", "dress_side"):
        pt(p, "all", panel(1, (lambda x, y: (x // 2 + y // 2) % 4 == 0) if kit.outfit == "apron" else None))
    asa = lambda x, y: (x + y) % 6 == 0 or (x - y) % 6 == 0                 # a hemp-leaf lattice on the kimono
    for p in ("kim", "kim_side", "sode"):
        pt(p, "all", panel(2, asa))
    pt("sleeve_up", "all", panel(0, asa))

    def obi(f, x, y, w, h):
        if f in ("up", "down"):
            return BEAD[0]
        if y in (1, h - 2):
            return pick(CLOTH, 0.2, x, y)                           # the cord
        return pick(BEAD, 0.35 + 0.3 * ((x // 2 + y) % 3 == 0), x, y)
    pt("obi", "all", obi)
    pt("obi_bow", "all", obi)
    pt("bell", "all", lambda f, x, y, w, h: BEAD[2] if (x + y) % 2 == 0 else BEAD[1])

    def apron(f, x, y, w, h):
        if f in BROAD and y == h - 1 and x % 3 == 1:
            return CLEAR                                            # lace scallops
        if f in BROAD and y == h - 2:
            return WHITE[1]
        if f == "north" and h // 3 <= y <= h // 3 + 3 and w // 3 <= x <= w - w // 3:
            return WHITE[1] if y in (h // 3, h // 3 + 3) or x in (w // 3, w - w // 3) else WHITE[3]   # the pocket
        return pick(WHITE, 0.6 + (noise(x, y, 97) - 0.5) * 0.15, x, y)
    pt("apron", "all", apron)
    pt("bib", "all", apron)
    pt("bow", "all", lambda f, x, y, w, h: pick(WHITE, 0.5 if x in (w // 2 - 1, w // 2) else 0.7, x, y))

    def dhoti(f, x, y, w, h):
        if f in BROAD and (x < 2 or x >= w - 2 or y >= h - 2):
            return BEAD[2] if (x + y) % 2 else BEAD[1]
        return pick(CLOTH, 0.5 + 0.2 * ((y // 3) % 2) + (noise(x, y, 98) - 0.5) * 0.1, x, y)
    pt("dhoti", "all", dhoti)
    pt("armlet", "all", gold(rgb(190, 30, 50) if kit.outfit == "royal" else None))
    pt("shorts", "all", lambda f, x, y, w, h: LEATHER[3] if y == 0 else pick(CLOTH, 0.3 + (noise(x, y, 99) - 0.5) * 0.12 + (0.1 if x % 6 == 0 else 0), x, y))
    # ---- the magpie's kit
    pt("tail_mag", "all", feather(pal, 0, 1, 2))
    COIN = ramp([rgb(150, 110, 30), rgb(214, 170, 60), rgb(248, 220, 120)])
    pt("coin", "all", lambda f, x, y, w, h: COIN[2] if (f in BROAD and (x + y) % 3 == 0) else COIN[1] if f in BROAD else COIN[0])
    pt("chain", "all", lambda f, x, y, w, h: COIN[1] if x % 2 else COIN[0])

    def capelet(f, x, y, w, h):
        if f not in BROAD:
            return CLOTH[0]
        if y >= h - 3 and abs(x + 0.5 - w / 2) > (h - y) * 3:
            return CLEAR                                   # cut to a point at the back
        if y < 2:
            return LEATHER[2]
        return pick(CLOTH, 0.35 + (noise(x, y, 101) - 0.5) * 0.12 - (0.08 if f == "north" else 0), x, y)
    pt("capelet", "all", capelet)
    pt("pouchlet", "all", lambda f, x, y, w, h: COIN[2] if (f == "north" and y == 1 and x == w // 2) else pick(LEATHER, 0.45 + 0.2 * (y < 2), x, y))
    pt("strap", "all", lambda f, x, y, w, h: LEATHER[2] if f in BROAD and x == 1 else LEATHER[1])

    def satchel(f, x, y, w, h):
        flap = y < h * 0.5
        if f == "north" and y == int(h * 0.5) and x == w // 2:
            return SILVER[2]
        return pick(LEATHER, (0.62 if flap else 0.45) + (noise(x, y, 101) - 0.5) * 0.2, x, y)
    pt("satchel", "all", satchel)
    pt("letter", "all", lambda f, x, y, w, h: COMB[1] if (f in BROAD and abs(x - w / 2 + 0.5) < 1 and y == h // 2) else pick(PAPER, 0.75, x, y))

    def poncho(f, x, y, w, h):
        if f in ("up", "down", "east", "west"):
            return CLOTH[1]
        if y >= h - 1:
            return CLEAR if x % 2 else BEAD[1]                      # fringe
        band_ = (y // 3) % 4
        if band_ == 1:
            return BEAD[1] if (x + y) % 4 < 2 else BEAD[2]          # a woven zigzag band
        if band_ == 3:
            return pick(CLOTH, 0.2, x, y)
        return pick(CLOTH, 0.55 + (noise(x, y, 103) - 0.5) * 0.15, x, y)
    pt("poncho", "all", poncho)
    pt("scroll", "all", lambda f, x, y, w, h: BEAD[2] if (y < 2 or y >= h - 2) else pick(PAPER, 0.7 - 0.2 * (x == 0), x, y))
    pt("seal", "all", lambda f, x, y, w, h: COMB[2] if (x + y) % 3 else COMB[1])

    # bare midriff under the clothes that would cover it
    if kit.outfit in ("kimono", "apron"):
        pt("midriff", "all", panel(0, asa if kit.outfit == "kimono" else None))
