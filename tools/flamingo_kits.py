#!/usr/bin/env python3
"""Looks for the harpies on the flamingo's rig (gen_flamingo_harpy.py), so each one has a mesh of her own (2026-12-01).

The swan, ibisking, bennu, ibiset and mirror crane used to be the flamingo's model in other colours. Each now picks a LOOK
here: the flamingo's skeleton, long legs, beak headpiece and animations, with her own hair, headpiece, outfit, wings and
tail. The flamingo herself is not built from this module (her shipped model was adjusted by hand).

    import gen_flamingo_harpy as Fl, flamingo_kits as FK
    FK.LOOK = "swan"
    FK.declare()                                         # instead of Fl.declare_parts()
    H.run(NAME, paint, FK.build_model, Fl.animations, ...)
    def paint(v=None): ...; return FK.paint(Fl.paint(...), v)

Bones are the flamingo's (Java and the animations name them); props above the head go in a bone named hair_crest.
"""
import math

import harpy_lib as H
import gen_flamingo_harpy as Fl
from harpy_lib import cube, hang, mirror_cube, pick, noise, rgb, ramp, CLEAR, BROAD

LOOK = None              # swan | ibisking | bennu | ibiset | crane

EXTRA = {
    "swan": [("tutu", 11, .75, 10), ("tutu2", 9.5, .75, 8.5), ("bun", 3, 3, 2.5), ("tiara", 7, .75, .5), ("tiara_f", .75, 2.5, .25),
             ("sec_s", 1.75, 11, .5), ("prim_s", 1.75, 11.5, .5)],
    "ibisking": [("lappet", 1.75, 7, 1.25), ("nemes_back", 5, 6, 1), ("nemes_band", 9.75, 1.25, 9.75), ("wesekh", 6, 2, .25),
                 ("robe", 2, 11, .5), ("robe_side", .5, 11, 2.5), ("lace", 1.25, 7, .5)],
    "bennu": [("hplume", .5, 10, .25), ("bplume", 1.25, 6, .25), ("kilt", 5.75, 4.5, 4.25), ("kilt_f", 2, 5, .25),
              ("sec_h", 1.75, 10, .5), ("prim_h", 1.75, 12, .5)],
    "ibiset": [("strand_b", 1.5, 4.5, 1), ("quill", .5, 7, .5), ("tabard", 3.5, 9, .25), ("book", 1.25, 3, 2.5), ("tail_r", 1.5, 5.5, .5)],
    "crane": [("topknot", 2.5, 2.5, 2.5), ("hairpin", 5, .25, .25), ("mirror", 2.5, 2.5, .25), ("hakama", 2.25, 9, .5),
              ("hakama_side", .5, 9, 2.5), ("bustle", 1.5, 6.5, .5)],
}
# standard parts a look never builds (texture space)
DROP = {
    "swan": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "sec_a", "sec_b", "prim_a", "prim_b", "strand_l1", "strand_l2", "bang_d"},
    "ibisking": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "bang_a", "bang_b", "bang_c", "bang_d", "bang_e", "frame",
                 "strand_s1", "strand_s2", "strand_m1", "strand_m2", "strand_l1", "strand_l2", "tuft", "ahoge", "ahoge_tip", "hfeather"},
    "bennu": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "sec_a", "sec_b", "prim_a", "prim_b", "strand_s1", "strand_s2", "strand_m2", "bang_d"},
    "ibiset": {"tassel", "strand_m1", "strand_m2", "strand_l1", "strand_l2", "bang_d", "tail_f", "tail_g"},
    "crane": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "strand_s1", "strand_s2", "strand_m1", "strand_m2", "bang_d", "tail_f", "tail_g",
              "tuft", "ahoge", "ahoge_tip"},
}


def declare():
    Fl.declare_parts()
    for args in EXTRA[LOOK]:
        H.part(*args)
    for p in DROP[LOOK]:
        H.PARTS.pop(p, None)


C, HG, L = Fl.C, Fl.HG, Fl.L


def panels(part, side_part, ytop=13.7, z_front=-2.75, z_back=2.25, n_front=5, n_back=4, flare=6):
    out = []
    for i in range(n_front):
        out.append(HG(part, -3.0 + 5.0 * i / (n_front - 1), ytop, z_front - 0.12 * (i % 2), (i - (n_front - 1) / 2) * 2, -flare))
    for i in range(n_back):
        out.append(HG(part, -3.0 + 5.0 * i / (n_back - 1), ytop, z_back + 0.12 * (i % 2), (i - (n_back - 1) / 2) * 2, flare))
    h = H.PARTS[side_part]["size"][1]
    for z in (-2.2, 0.0):
        sp = C(side_part, [-3.45, ytop - h, z], pivot=[-3.2, ytop, z + 1.25], rotation=[0, 0, -flare])
        out += [sp, mirror_cube(sp)]
    return out


def up(p, x, y, z, rx, rz=0):
    """a part standing up from (x, y, z), tilted about its foot"""
    w, h, d = H.PARTS[p]["size"]
    return C(p, [x - w / 2, y, z - d / 2], pivot=[x, y, z], rotation=[rx, 0, rz])


# ----------------------------------------------------------------------------- geometry
def build_model():
    k = LOOK
    m = H.Model(Fl.NAME)
    bone = m.bone
    bone("root", None, [0, 0, 0])

    body = [
        C("hips", [-2.5, 12, -1.75]), C("midriff", [-1.75, 13.25, -1.25]), C("chest", [-2.5, 16, -1.625]),
        C("collar", [-1.75, 19, -1.375]), C("sash", [-2.75, 12.6, -2.0]), C("back_cover", [-1.75, 15.5, 1.625]),
        C("pendant", [-0.5, 12.8, -2.3]),
    ]
    bust = C("bust", [-2.25, 16.9, -2.375])
    body += [bust, mirror_cube(bust)]
    if k == "ibisking":
        body.append(C("wesekh", [-3.0, 17.9, -2.85], pivot=[0, 19.85, -2.45], rotation=[-38, 0, 0]))
        body.append(C("wesekh", [-3.0, 17.9, 2.25], pivot=[0, 19.85, 2.35], rotation=[34, 0, 0]))
    elif k == "bennu":
        for i, x in enumerate((-2.6, -1.4, -0.2, 1.0)):
            body.append(HG("bplume", x, 17.6, -2.55 - 0.05 * (i % 2), (i - 1.5) * 3, -6))
    elif k == "ibiset":
        body.append(HG("tabard", -1.75, 19.6, -2.65, 0, -4))
        body.append(HG("tabard", -1.75, 19.6, 1.95, 0, 4))
        body.append(C("book", [2.6, 10.6, -1.25], pivot=[3.2, 13.6, 0], rotation=[0, 0, 6]))
    elif k == "crane":
        body.append(C("mirror", [-1.25, 16.3, -2.7]))
        body += [HG("tassel", -1.0, 16.4, -2.75, 4, -4), HG("tassel", 0.0, 16.4, -2.75, -4, -4)]
    bone("body", "root", [0, 12 + L, 0], body)

    sk = []
    if k == "ibiset":                                   # her feather skirt stays under the tabard
        front = [("leaf_m", -3.0, 8), ("leaf_l", -1.5, -4), ("leaf_m", -0.2, 3), ("leaf_l", 1.0, -3), ("leaf_m", 2.0, 8)]
        for i, (p, x, rz) in enumerate(front):
            sk.append(HG(p, x, 13.7, -2.7 - 0.15 * (i % 2), rz, -9))
        for i, (p, x, rz) in enumerate((("leaf_m", -3.0, 3), ("leaf_l", -1.0, -2), ("leaf_l", 0.8, 3), ("leaf_m", 2.0, -3))):
            sk.append(HG(p, x, 13.7, 2.2 + 0.15 * (i % 2), rz, 9))
        for z in (-2.2, 0.0):
            sk.append(C("leaf_side", [-3.4, 8.2, z], pivot=[-3.15, 13.7, z + 1.25], rotation=[0, 0, -9]))
            sk.append(mirror_cube(sk[-1]))
    elif k == "swan":                                   # a tutu: two stiff layers standing out from the hips
        sk += [C("tutu", [-5.5, 12.3, -5.0], pivot=[0, 12.6, 0], rotation=[-4, 0, 0]), C("tutu2", [-4.75, 13.0, -4.25], pivot=[0, 13.4, 0], rotation=[-4, 0, 0])]
    elif k == "ibisking":
        sk += panels("robe", "robe_side", flare=4)
    elif k == "bennu":
        sk += [C("kilt", [-2.875, 9.4, -2.125]), HG("kilt_f", -1.0, 13.8, -2.45, 0, -4)]
    elif k == "crane":
        sk += panels("hakama", "hakama_side", n_front=4, flare=7)
    bone("skirt", "body", [0, 13.7 + L, 0], sk)

    head = [C("head", [-4, 20, -4]), C("hair_cap", [-4, 20, -4], inflate=0.75)]
    ear_r = C("ear", [-5.0, 21.7, -1.2])
    head += [ear_r, mirror_cube(ear_r)]
    if k == "ibisking":
        head.append(C("nemes_band", [-4.875, 27.0, -4.875]))
    else:
        for i, (p, x, rz) in enumerate((("bang_e", -5.0, -8), ("bang_a", -3.1, 6), ("bang_a", -1.4, -4), ("bang_c", 0.2, 6),
                                        ("bang_a", 1.7, -5), ("bang_b", 3.2, 9))):
            head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz))
        head.append(HG("frame", -4.9, 28, -5.0, -6))
        head.append(mirror_cube(head[-1]))
    if k in ("swan", "bennu", "ibiset"):
        for x, z in ((-2.0, -0.6), (0.6, -1.8), (2.4, 0.2)):
            head.append(C("tuft", [x - 1, 28.2, z - 0.75], pivot=[x, 28.2, z], rotation=[-18, 0, -x * 8]))
    if k != "ibisking":
        head.append(HG("hfeather", 4.6, 28.0, -2.8, -24))
    bone("head", "body", [0, 20 + L, 0], head)

    bone("eyelids", "head", [0, 23.5 + L, -3.8], [C("eyelids", [-3.25, 21.75, -3.9])])
    bone("mouth", "head", [0, 21 + L, -3.8], [C("mouth", [-0.875, 20.25, -3.9])])
    bone("beak", "head", [0, 27.6 + L, -4.2], [C("beak_u", [-1.25, 26.4, -9.0], pivot=[0, 27.6, -4.2], rotation=[-8, 0, 0]),
                                               C("beak_tip", [-1.25, 24.6, -10.4], pivot=[0, 26.6, -9.0], rotation=[45, 0, 0])])
    bone("beak_jaw", "beak", [0, 26.6 + L, -4.4], [C("beak_lo", [-1.0, 25.5, -8.6], pivot=[0, 26.6, -4.4], rotation=[-4, 0, 0])])

    if k == "ibisking":                                 # the nemes: lappets in front of the shoulders, a fall of cloth behind
        side = [C("lappet", [-6.0, 19.4, -2.6], pivot=[-5.1, 26.4, -2.0], rotation=[0, 0, -4])]
        back = [C("nemes_back", [-2.5, 21.0, 4.2], pivot=[0, 27.0, 4.7], rotation=[8, 0, 0])]
    elif k == "ibiset":                                 # a short bob
        side = [HG(*s) for s in (("strand_b", -6.0, 26.6, -3.2, -5, 0), ("strand_b", -6.1, 26.6, -1.6, -7, 0),
                                 ("strand_b", -6.0, 26.6, 0.2, -8, 2), ("strand_b", -5.9, 26.6, 1.8, -9, 3))]
        back = [HG("strand_b", -4.6 + 1.05 * i, 27.2, 4.85 + 0.2 * (i % 2), (-4.6 + 1.05 * i) * 1.5, 8) for i in range(9)]
    elif k == "swan":                                   # a dancer's bun, a few loose strands at the temples
        side = [HG("strand_s1", -6.1, 26.0, -3.4, -6, 0), HG("strand_s2", -6.2, 26.0, -1.6, -8, 0)]
        back = [C("bun", [-1.5, 25.2, 4.4]), HG("strand_s1", -0.75, 25.4, 5.2, 0, 10)]
    else:                                               # bennu, crane: long and straight
        side = [HG(*s) for s in (("strand_m1" if k == "bennu" else "strand_l1", -6.1, 26.2, -3.2, -3, 0),
                                 ("strand_l1", -6.2, 26.4, -1.4, -4, 0), ("strand_l2", -6.1, 26.4, 0.6, -4, 2),
                                 ("strand_l1", -6.0, 26.4, 2.4, -5, 3))]
        back = [HG("strand_l1" if i % 2 else "strand_l2", -5.0 + 0.95 * i, 27.0, 4.9 + 0.2 * (i % 2), (-5.0 + 0.95 * i) * 0.8, 4 + i % 2)
                for i in range(11)]
    bone("hair_side_r", "head", [-4.7, 27 + L, 0], side, mirror=True)
    bone("hair_back", "head", [0, 27 + L, 4.5], back)
    bone("ahoge", "head", [0, 28.5 + L, -1], [
        C("ahoge", [-0.5, 28.5, -1.5]),
        C("ahoge", [-0.35, 29.8, -1.5], pivot=[0, 29.8, -1], rotation=[0, 0, -20]),
        C("ahoge_tip", [0.1, 31.0, -1.5], pivot=[0.5, 31.1, -1], rotation=[0, 0, -50]),
    ] if k in ("swan", "bennu", "ibiset") else [])

    crest = []
    if k == "swan":
        crest = [C("tiara", [-3.5, 28.3, -4.95])] + [up("tiara_f", x, 28.9, -4.7, 12, -x * 9) for x in (-2.0, -1.0, 0.0, 1.0, 2.0)]
    elif k == "bennu":                                  # the heron's two long black nape plumes
        crest = [HG("hplume", x, 27.6, 3.8, x * 6, 72) for x in (-0.6, 0.3)]
    elif k == "ibiset":                                 # a quill tucked behind her right ear
        crest = [up("quill", -5.2, 21.5, 0.8, -24, 18)]
    elif k == "crane":                                  # her red crown: a topknot with a hairpin through it
        crest = [C("topknot", [-1.25, 28.4, -0.25]), C("hairpin", [-2.5, 29.5, 0.9], pivot=[0, 29.6, 1.0], rotation=[0, 0, 10])]
    if crest:
        bone("hair_crest", "head", [0, 28 + L, 0], crest)

    bone("arm_r", "body", [-3.25, 19.5 + L, 0], [C("arm_up", [-4.0, 16, -0.75])], mirror=True)
    bone("forearm_r", "arm_r", [-3.25, 16 + L, 0], [
        C("forearm", [-4.0, 13, -0.75]), C("bracer", [-4.5, 13.6, -1.25]),
        HG("cuff_f", -4.15, 13.8, -1.45, 4, -6), HG("cuff_f", -3.25, 13.8, -1.45, -4, -6),
    ], mirror=True)
    bone("hand_r", "forearm_r", [-3.25, 13 + L, 0], [
        C("palm", [-4.0, 11.5, -0.5]), C("fingers", [-4.0, 10.5, -0.5]), C("thumb", [-2.5, 11.5, -0.25]),
    ], mirror=True)

    w = [C("wing_base", [-7, 10, 2.3])]
    rows = [(19.5, (-7.0, -5.0), ("cov_a", "cov_a")), (16.8, (-8.0, -6.0, -4.5), ("cov_a", "cov_b", "cov_a")),
            (14.1, (-8.5, -6.5, -4.5), ("cov_b", "cov_b", "cov_b")), (11.4, (-7.5, -5.5, -4.5), ("cov_c", "cov_c", "cov_c"))]
    for r, (ytop, xs, ps) in enumerate(rows):
        for x, p in zip(xs, ps):
            w.append(C(p, [x, ytop - 3, 3.3 + 0.2 * r]))
    if k == "swan":                                     # big swan wings
        w += [HG("sec_s", -9.75 + 1.25 * i, 12.8, 2.3 + 0.25 * (i % 2), -10 + 2 * i) for i in range(6)]
        pr = [HG("prim_s", x, 12.8, 2.8 + 0.25 * (i % 2), a) for i, (x, a) in enumerate(zip((-11.0, -9.5, -8.0, -6.5, -5.0), (-20, -15, -10, -6, -2)))]
    elif k == "bennu":                                  # a heron's broad, fingered wings
        w += [HG("sec_h", -10.0 + 1.3 * i, 12.6, 2.3 + 0.25 * (i % 2), -12 + 2.4 * i) for i in range(6)]
        pr = [HG("prim_h", x, 12.6, 2.8 + 0.25 * (i % 2), a) for i, (x, a) in enumerate(zip((-12.0, -10.5, -9.0, -7.5, -6.0), (-30, -23, -16, -10, -4)))]
    else:
        for i, (x, ang) in enumerate(zip((-8.5, -7.25, -6, -4.75, -3.5), (-8, -6, -4, -2, 0))):
            w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5, 2.3 + 0.25 * (i % 2), ang))
        pr = [HG("prim_a" if i < 2 else "prim_b", x, 12.5, 2.8 + 0.25 * (i % 2), ang)
              for i, (x, ang) in enumerate(zip((-9.0, -7.75, -6.5, -5.25), (-14, -10, -6, -2)))]
    bone("wing_r", "body", [-2.5, 19 + L, 2.3], w, mirror=True)
    bone("wing_tip_r", "wing_r", [-7, 12.5 + L, 3.0], pr, mirror=True)

    tail = [C("tail_fluff", [-1.75, 12.2, 2.2])]
    if k == "ibisking":                                 # the sacred ibis's black lace plumes drooping over her tail
        tail += [HG("lace", -2.9 + 1.15 * i, 13.4, 3.4 + 0.2 * (i % 2), -12 + 6 * i, 34) for i in range(5)]
    elif k == "ibiset":
        tail += [HG("tail_r", -3.4 + 1.3 * i, 12.9, 3.4 + 0.2 * (i % 2), -16 + 8 * i, 6) for i in range(5)]
    elif k == "crane":                                  # the crane's bustle: black inner feathers curling down over the tail
        tail += [HG("bustle", -3.5 + 1.2 * i, 13.6, 3.3 + 0.25 * (i % 2), -20 + 8 * i, 38 - 4 * abs(i - 2.5)) for i in range(6)]
    else:
        for i, (x, ang) in enumerate(zip((-2.6, -1.4, -0.2, 1.0), (-4, -1.5, 1.5, 4))):
            tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", x, 12.7, 3.4 + 0.25 * (i % 2), ang, 4))
    bone("tail", "body", [0, 13.2 + L, 3], tail)

    cx = -1.25
    bone("leg_r", "root", [cx, 12 + L, 0], [C("thigh", [cx - 1, 9.5, -1]), C("fluff", [cx - 1.25, 8.5, -1.25])], mirror=True)
    bone("shin_r", "leg_r", [cx, 9 + L, 0], [cube("fl_shin", [cx - .5, 1, -.5]), cube("ankle", [cx - 1, 1, -1])], mirror=True)
    foot = [cube("heel", [cx - 1, 0, -1])]
    for dx, spread in ((-1.0, 10), (0.0, -10)):
        x = cx + dx
        foot += [cube("toe1", [x, 0, -3.5], pivot=[cx, .5, -1], rotation=[0, spread, 0]),
                 cube("talon", [x, 0, -5.0], pivot=[cx, .5, -1], rotation=[0, spread, 0])]
    for dx in (-1.0, 0.0):
        foot += [cube("htoe", [cx + dx, 0, 0.75]), cube("htalon", [cx + dx, 0, 2.0])]
    bone("foot_r", "shin_r", [cx, 1, 0], foot, mirror=True)
    return m


# ----------------------------------------------------------------------------- texture
WHITE = ramp([rgb(196, 192, 186), rgb(226, 222, 216), rgb(244, 242, 238), rgb(255, 255, 252)])
RED = ramp([rgb(120, 16, 20), rgb(176, 30, 32), rgb(214, 52, 46), rgb(240, 96, 80)])
BRONZE = ramp([rgb(110, 70, 30), rgb(170, 120, 60), rgb(220, 180, 110), rgb(250, 230, 180)])
LEATHER = ramp([rgb(60, 30, 24), rgb(96, 50, 36), rgb(132, 76, 52), rgb(170, 110, 76)])
PAPER = ramp([rgb(196, 176, 140), rgb(226, 210, 176), rgb(244, 234, 210)])


def paint(tex, v):
    """the look's own parts, painted onto the flamingo painter's texture (tex) with the variant's ramps"""
    pt = H.Painter.__new__(H.Painter)
    pt.T = tex
    pal, SK, FL, BIB, GOLD = v["pal"], v["skirt"], v["flight"], v["bib"], Fl.RING
    FEA = pal.FEA
    fea = lambda p, *spec, **kw: H.feather_fn(p, *spec, **kw)
    flight = H.Pal()
    flight.FEA = FL

    # ---- swan
    def tulle(f, x, y, w, h):
        if f in ("up", "down"):
            r = math.hypot((x + 0.5 - w / 2) / (w / 2), (y + 0.5 - h / 2) / (h / 2))
            if r > 1.0:
                return CLEAR
            a = math.atan2(y + 0.5 - h / 2, x + 0.5 - w / 2)
            t = 0.55 + 0.25 * (math.cos(a * 16) > 0.6) + 0.15 * r - (0.15 if f == "down" else 0)
            return pick(BIB, t + (noise(x, y, 71) - 0.5) * 0.1, x, y)
        return pick(BIB, 0.8, x, y)
    pt("tutu", "all", tulle)
    pt("tutu2", "all", tulle)
    pt("bun", "all", lambda f, x, y, w, h: pick(pal.HAIR, 0.5 + 0.25 * (((x + y) // 2) % 3 == 0) + (noise(x, y, 72) - 0.5) * 0.1, x, y))
    pt("tiara", "all", lambda f, x, y, w, h: GOLD[2] if (f == "north" and x % 4 == 2) else pick(GOLD, 0.5, x, y))
    pt("tiara_f", "all", lambda f, x, y, w, h: fea(pal, 4, 5, 6, rounded=True)(f, x, h - 1 - y, w, h))
    pt("sec_s", "all", fea(pal, 3, 4, 5, rounded=True))
    pt("prim_s", "all", fea(flight, 2, 3, 4))

    # ---- ibisking
    def stripes(f, x, y, w, h):
        return GOLD[1] if (y // 2) % 2 == 0 else pick(SK, 0.15, x, y)
    pt("lappet", "all", stripes)
    pt("nemes_back", "all", stripes)
    pt("nemes_band", "all", lambda f, x, y, w, h: GOLD[2] if y == 0 else pick(GOLD, 0.45, x, y))
    if LOOK == "ibisking":                          # the nemes covers her hair: the hair cap takes its stripes
        for f in H.FACES:
            if ("hair_cap", f) not in H.RECT or f in H.PARTS["hair_cap"]["skip"]:
                continue
            x0, y0, w, h = H.RECT[("hair_cap", f)]
            for yy in range(h):
                for xx in range(w):
                    if tex[y0 + yy][x0 + xx][3] > 0:
                        tex[y0 + yy][x0 + xx] = GOLD[1] if ((yy if f != "up" else xx) // 3) % 2 == 0 else pick(SK, 0.15, xx, yy)

    def wesekh(f, x, y, w, h):
        if f not in BROAD:
            return GOLD[1]
        row = y // 2
        return (GOLD[2], pick(SK, 0.7, x, y), RED[2], GOLD[1])[row % 4] if (x + row) % 2 == 0 else GOLD[0]
    pt("wesekh", "all", wesekh)

    def pleats(ramp_, base=0.6, hem=GOLD):
        def fn(f, x, y, w, h):
            if f in ("up", "down"):
                return ramp_[1]
            if y >= h - 2:
                return hem[2] if (x + y) % 2 else hem[1]
            return pick(ramp_, base + (0.18 if x % 3 == 0 else 0) - (0.12 if f in ("east", "west") else 0) + (noise(x, y, 73) - 0.5) * 0.08, x, y)
        return fn
    pt("robe", "all", pleats(SK))
    pt("robe_side", "all", pleats(SK))
    pt("lace", "all", fea(flight, 1, 2, 3, rounded=True))

    # ---- bennu
    pt("hplume", "all", lambda f, x, y, w, h: pick(FL, 0.15 + 0.2 * y / h, x, y) if y < h - 1 or x == 0 else CLEAR)
    pt("bplume", "all", fea(pal, 4, 5, 5))
    pt("kilt", "all", pleats(SK, 0.55))
    pt("kilt_f", "all", lambda f, x, y, w, h: GOLD[2] if (x in (0, w - 1) or y >= h - 2) else pick(GOLD, 0.35 + 0.3 * (y % 3 == 0), x, y))
    pt("sec_h", "all", fea(pal, 1, 2, 3))
    pt("prim_h", "all", fea(flight, 1, 2, 3))

    # ---- ibiset
    pt("quill", "all", lambda f, x, y, w, h: fea(pal, 4, 5, 6)(f, x, h - 1 - y, w, h) if y > 2 else pick(FL, 0.2, x, y))

    def tabard(f, x, y, w, h):
        if f not in BROAD:
            return SK[1]
        if x in (0, w - 1) or y >= h - 2:
            return GOLD[2] if (x + y) % 2 else GOLD[1]
        if f == "north" and 10 <= y <= 15 and abs(x - w / 2 + 0.5) <= (2 if y in (10, 15) else 3) and not (11 < y < 14 and abs(x - w / 2 + 0.5) < 1):
            return GOLD[2]                              # an eye: the scribes' sign
        return pick(SK, 0.45 + (noise(x, y, 74) - 0.5) * 0.12, x, y)
    pt("tabard", "all", tabard)
    pt("book", "all", lambda f, x, y, w, h: PAPER[2] if (f == "west" and 0 < y < h - 1) else
       (GOLD[2] if (f in BROAD and y == h // 2 and x % 2 == 0) else pick(LEATHER, 0.5 + (noise(x, y, 75) - 0.5) * 0.15, x, y)))
    pt("tail_r", "all", fea(pal, 3, 4, 4, rounded=True))

    # ---- crane
    pt("topknot", "all", lambda f, x, y, w, h: pick(RED, 0.6 + 0.2 * (f == "up") + (noise(x, y, 76) - 0.5) * 0.15, x, y))
    pt("hairpin", "all", lambda f, x, y, w, h: GOLD[2] if x < 2 else GOLD[1])

    def mirror(f, x, y, w, h):
        if f not in BROAD:
            return BRONZE[0]
        r = math.hypot(x + 0.5 - w / 2, y + 0.5 - h / 2) / (w / 2)
        if r > 1.0:
            return CLEAR
        if r > 0.78:
            return BRONZE[1]
        return BRONZE[3] if (x - y) in (-1, 0, 1) and f == "north" else pick(BRONZE, 0.75 - 0.3 * r, x, y)
    pt("mirror", "all", mirror)
    pt("hakama", "all", pleats(SK, 0.4, hem=ramp([SK[0], SK[0], SK[1]])))
    pt("hakama_side", "all", pleats(SK, 0.4, hem=ramp([SK[0], SK[0], SK[1]])))
    pt("bustle", "all", fea(flight, 0, 1, 2, rounded=True))
    if LOOK == "crane":                             # a crane's secondaries are black and her primaries white
        for p in ("sec_a", "sec_b"):
            pt(p, "all", fea(flight, 0, 1, 2))
        for p in ("prim_a", "prim_b"):
            pt(p, "all", fea(pal, 4, 5, 6))
        pt("tassel", "all", lambda f, x, y, w, h: RED[2] if y < h - 1 else RED[1])
    return tex
