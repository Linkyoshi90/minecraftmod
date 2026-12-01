#!/usr/bin/env python3
"""Looks for the harpies on the ostrich's rig (gen_ostrich_harpy.py), so each one has a mesh of her own (2026-12-01).

The landharpy, emu and emberu used to be the ostrich's model in other colours. Each now picks a LOOK: the ostrich's
skeleton and animations with her own hair, outfit, wings, tail and feet. The ostrich herself keeps her own build_model.

    import gen_ostrich_harpy as Os, ostrich_kits as OK
    OK.LOOK = "emu"
    OK.declare()                                         # instead of Os.declare_parts()
    def paint(v=None): v = v or DEFAULT; return OK.paint(Os.paint(v), v)
    H.run(NAME, paint, OK.build_model, Os.animations, ...)

    landharpy - never bothered with the sky: a short wolf-cut, an open denim jacket, a red neckerchief, torn jeans,
                folded white wings with grey tips, big talons
    emu       - shaggy all over: a mane of drooping hair, a shaggy feather mantle, tiny wings, a drooping rump plume
                instead of a fan, three-toed feet, a woven bag on her hip
    emberu    - the emu's shaggy build, two beaded braids, a beaded headband with charms and two upright plumes,
                bead necklaces, armbands, a string skirt, pale paint dots and lines on her skin
"""
import harpy_lib as H
import gen_ostrich_harpy as Os
from harpy_lib import cube, mirror_cube, pick, noise, rgb, ramp, CLEAR, BROAD

LOOK = None              # landharpy | emu | emberu | cassowrath

SHAGGY = [("sec_a", 2, 4, .5), ("sec_b", 2, 4, .5), ("prim_a", 1.75, 4.5, .5), ("prim_b", 1.75, 4.5, .5),
          ("tail_f", 2, 8, .5), ("tail_g", 2, 8, .5), ("toe1", 1, 1, 3), ("talon", 1, .5, 1.75)]
EXTRA = {
    "landharpy": [("jacket", 6.75, 4.25, 4.25, ("down",)), ("sleeve", 2.25, 2.25, 2.25, ("up", "down")), ("kerchief", 2.75, 2, .25),
                  ("jean_t", 4.25, 3.25, 4.25, ("up", "down")), ("jean_k", 3.75, 2.75, 3.75, ("up", "down")),
                  ("jean_c", 3.5, 3, 3.5, ("up", "down")), ("seat", 6.25, 1.5, 4), ("claw_big", 1.75, 1, 3.25), ("claw_small", 1.25, .75, 2)],
    "emu": SHAGGY + [("shag", 1.5, 7, .5), ("bag", 2.25, 2.5, 1.25), ("bag_loop", .5, 1.5, .5)],
    "emberu": SHAGGY + [("shag", 1.5, 6, .5), ("braid", 1.25, 13, 1.25), ("bead", 1, 1, 1), ("headband", 10, 1, 10, ("up", "down")),
                        ("charm_h", .75, 2, .25), ("neckl_a", 4.5, .5, .5), ("neckl_b", 5.5, .5, .5), ("armband", 2.25, .75, 2.25, ("up", "down")),
                        ("string", .5, 5.5, .5)],
    "cassowrath": SHAGGY[4:] + [("shag", 1.5, 8, .5), ("quill", .5, 6.5, .5), ("wattle", 1, 2.5, .5), ("dagger", 1.25, .75, 3)],
}
_RUNNER = {"toe_big", "claw_big", "toe_small", "claw_small", "strand_xl1", "strand_xl2", "leaf_l", "leaf_side", "tassel", "bang_d",
           "ahoge_tip", "strand_s1", "strand_s2", "back_cover"}
DROP = {
    "landharpy": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "back_cover", "choker", "strand_l1", "strand_l2", "strand_xl1",
                  "strand_xl2", "hfeather", "bang_d", "ahoge_tip"},
    "emu": _RUNNER | {"hfeather"},
    "emberu": _RUNNER,
    "cassowrath": (_RUNNER - {"strand_xl1"}) | {"hfeather", "sec_a", "sec_b", "prim_a", "prim_b", "cov_c", "strand_m2", "tuft"},
}


def declare(base=None):
    (base or Os.declare_parts)()
    for args in EXTRA[LOOK]:
        H.part(*args)
    for p in DROP[LOOK]:
        H.PARTS.pop(p, None)


C, HG, CH, HGH, L, HEAD = Os.C, Os.HG, Os.CH, Os.HGH, Os.L, Os.HEAD


def build_model():
    k = LOOK
    runner = k in ("emu", "emberu", "cassowrath")
    m = H.Model(Os.NAME)
    bone = m.bone
    bone("root", None, [0, 0, 0])

    # ---- torso
    body = [
        C("hips", [-3.0, 12, -1.875]), C("midriff", [-1.75, 13.25, -1.25]), C("chest", [-3.0, 15.75, -1.875]),
        C("collar", [-2.25, 19, -1.625]), C("neck", [-1.25, 20, -1.25]),
        C("sash", [-3.25, 12.6, -2.125]), C("pendant", [-0.5, 17.0, -3.4]), C("cord", [-1.5, 18.55, -3.0]),
    ]
    if k != "landharpy":
        body.append(C("choker", [-1.5, 20.1, -1.5]))
    bust = C("bust", [-2.75, 16.5, -3.125])
    body += [bust, mirror_cube(bust)]
    for i, x in enumerate((-2.75, -1.75, -0.75, 0.25, 1.25, 2.0)):
        body.append(HG("trim", x, 15.9, -2.75, 6 if i % 2 else -6))
    if k == "landharpy":                                # an open denim jacket and a neckerchief
        body += [C("jacket", [-3.375, 15.5, -2.125]), HG("kerchief", -1.375, 20.7, -1.95, 0, -8)]
    elif k in ("emu", "cassowrath"):                    # a shaggy mantle of hair-like feathers, two layers, open at the front
        for layer, (yt, rxk) in enumerate(((20.2, 10), (17.2, 8))):
            for i in range(6):
                x = -3.4 + 1.2 * i
                body.append(HG("shag", x, yt, 2.45 + 0.2 * layer, (x + 0.75) * 3, rxk))
            for z in (-1.2, 0.5):
                r = HG("shag", -3.9 - 0.2 * layer, yt, z, -16)
                body += [r, mirror_cube(r)]
        r = HG("shag", -4.0, 20.2, -2.6, -10, -12)          # falling over the shoulders in front
        body += [r, mirror_cube(r)]
        if k == "cassowrath":                           # two red wattles hanging from the front of her neck
            r = HG("wattle", -1.15, 21.2, -1.75, 8, -10)
            body += [r, mirror_cube(r)]
    else:                                               # emberu: bead necklaces and a shaggy cape at the back
        body += [C("neckl_a", [-2.25, 19.05, -1.95]), C("neckl_b", [-2.75, 18.55, -2.2])]
        for i in range(6):
            x = -3.4 + 1.2 * i
            body.append(HG("shag", x, 20.2, 2.45, (x + 0.75) * 3, 10))
        for z in (-1.0, 0.6):
            r = HG("shag", -3.9, 20.2, z, -16)
            body += [r, mirror_cube(r)]
    bone("body", "root", [0, 12 + L, 0], body)

    # ---- skirt
    sk = []
    if k == "landharpy":                                # the seat of her jeans (the legs carry the rest)
        sk.append(C("seat", [-3.125, 11.75, -2.0]))
    else:
        for i, (p, x, rz) in enumerate((("leaf_m", -2.2, 3), ("leaf_s", -0.7, -2), ("leaf_m", 0.7, 2))):
            sk.append(HG(p, x, 13.7, -2.95 - 0.15 * (i % 2), rz, -9))
        if k == "emu":                                  # a woven bag on her hip, for whatever she lifts out of a chest
            sk += [HG("bag_loop", -3.9, 13.9, -0.25, -6), HG("bag", -4.75, 12.6, -0.625, -6)]
        elif k == "emberu":                             # a string skirt with bead tips over the apron
            for i in range(5):
                x = -3.2 + 0.55 * i
                for xx in (x, -x - 0.5):
                    sk.append(HG("string", xx, 13.7, -2.65 - 0.1 * (i % 2), (xx + 0.25) * 2, -8))
            for i in range(9):
                x = -3.2 + 0.75 * i
                sk.append(HG("string", x, 13.7, 2.3 + 0.1 * (i % 2), (x + 0.25) * 2, 8))
            for z in (-1.4, -0.2, 1.0):
                r = HG("string", -3.55, 13.7, z, -10)
                sk += [r, mirror_cube(r)]
    bone("skirt", "body", [0, 13.7 + L, 0], sk)

    # ---- head
    head = [CH("head", [-4, 20, -4]), CH("hair_cap", [-4, 20, -4], inflate=0.75)]
    ear_r = CH("ear", [-5.0, 21.7, -1.2])
    head += [ear_r, mirror_cube(ear_r)]
    wild = {"landharpy": 1.6, "emu": 1.4, "emberu": 0.6, "cassowrath": 0.4}[k]
    bangs = (("bang_e", -5.0, -6), ("bang_a", -3.1, 4), ("bang_b", -1.4, -3), ("bang_c", 0.2, 4), ("bang_a", 1.7, -4), ("bang_b", 3.2, 7))
    if k == "emberu":                                   # parted in the middle under the headband
        bangs = (("bang_e", -5.0, -4), ("bang_c", -3.1, 3), ("bang_a", -1.5, 2), ("bang_a", 0.0, -2), ("bang_c", 1.6, -3), ("bang_b", 3.2, 4))
    for i, (p, x, rz) in enumerate(bangs):
        head.append(HGH(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz * wild))
    head.append(HGH("frame", -4.9, 28, -5.0, -4))
    head.append(mirror_cube(head[-1]))
    tufts = {"landharpy": ((-2.6, -1.0), (0.2, -2.4), (2.6, -0.6), (-1.0, 1.8), (1.6, 2.0)),
             "emu": ((-2.4, -1.2), (0.6, -1.8), (2.4, 0.2), (-0.8, 1.8)),
             "emberu": ((-1.4, 0.4), (1.4, 1.0)), "cassowrath": ()}[k]
    for x, z in tufts:
        head.append(CH("tuft", [x - 1.1, 28.2, z - 0.9], pivot=[x, 28.2, z], rotation=[-z * 8, 0, -x * 8]))
    bone("head", "body", [0, 20 + HEAD, 0], head)

    bone("eyelids", "head", [0, 23.5 + HEAD, -3.65], [CH("eyelids", [-3.25, 21.75, -3.7])])
    bone("mouth", "head", [0, 21 + HEAD, -3.65], [CH("mouth", [-1.125, 20.25, -3.7])])
    bone("brows", "head", [0, 25.5 + HEAD, -3.65], [CH("brows", [-3.25, 24.75, -3.7])])

    if k == "landharpy":                                # a short shaggy wolf-cut
        side = [HGH(*s) for s in (("strand_s1", -6.0, 26.6, -3.3, -14, 0), ("strand_s2", -6.2, 26.6, -1.5, -18, 2),
                                  ("strand_m1", -6.0, 26.6, 0.6, -14, 5), ("strand_s1", -5.8, 26.6, 2.4, -20, 8))]
        names = ["strand_m1", "strand_s2", "strand_m2", "strand_s1"]
        back = [HGH(names[i % 4], -4.8 + 1.2 * i, 26.8, 5.2 + 0.3 * (i % 2), (-4.8 + 1.2 * i) * 3.0, 14 + 4 * (i % 2)) for i in range(9)]
    elif k == "emu":                                    # an unkempt mane drooping every way
        side = [HGH(*s) for s in (("strand_m1", -6.1, 26.4, -3.3, -10, -2), ("strand_l2", -6.4, 26.2, -1.6, -14, 0),
                                  ("strand_l1", -6.4, 26.4, 0.6, -12, 4), ("strand_m2", -6.1, 26.4, 2.4, -16, 7))]
        names = ["strand_l1", "strand_m2", "strand_l2", "strand_m1"]
        back = [HGH(names[i % 4], -5.4 + 0.9 * i, 27.0, 4.9 + 0.3 * (i % 3), (-5.4 + 0.9 * i) * 2.6, 7 + 3 * (i % 3)) for i in range(13)]
    elif k == "cassowrath":                             # long, sleek, straight blue-black hair
        side = [HGH(*s) for s in (("strand_m1", -6.0, 26.4, -3.3, -2, 0), ("strand_l1", -6.1, 26.4, -1.5, -3, 0),
                                  ("strand_l2", -6.0, 26.4, 0.5, -3, 2), ("strand_l1", -5.9, 26.4, 2.3, -4, 3))]
        back = [HGH("strand_xl1" if i % 3 == 1 else ("strand_l1" if i % 2 else "strand_l2"), -5.0 + 0.95 * i, 27.0, 4.9 + 0.2 * (i % 2),
                    (-5.0 + 0.95 * i) * 0.6, 4 + i % 2) for i in range(11)]
    else:                                               # emberu: two beaded braids in front, long straight hair behind
        side = [HGH("strand_m1", -6.0, 26.4, -0.6, -4, 2)]
        bw, bh, bd = H.PARTS["braid"]["size"]
        bx, by, bz = -5.6, 26.6, -3.0
        piv, rot = [bx + bw / 2, by + HEAD, bz + bd / 2], [-4, 0, -3]
        side += [cube("braid", [bx, by + HEAD - bh, bz], pivot=piv, rotation=rot),
                 cube("bead", [bx + 0.125, by + HEAD - bh - 1, bz + 0.125], pivot=piv, rotation=rot)]
        back = [HGH("strand_l1" if i % 2 else "strand_l2", -4.8 + 1.07 * i, 27.0, 4.9 + 0.2 * (i % 2), (-4.8 + 1.07 * i) * 0.8, 5 + i % 2)
                for i in range(10)]
    bone("hair_side_r", "head", [-4.7, 27 + HEAD, 0], side, mirror=True)
    bone("hair_back", "head", [0, 27 + HEAD, 4.5], back)

    if k == "emberu":                                   # beaded headband, charms at the temples, two plumes standing up behind
        crest = [CH("headband", [-5, 26.4, -5])]
        for x in (-5.2, 4.45):
            crest.append(HGH("charm_h", x, 26.6, -2.4, 0, 0))
        for x, rz in ((-1.6, 14), (0.35, -14)):
            crest.append(HGH("hfeather", x, 27.6, 4.4, rz, 162))
        bone("hair_crest", "head", [0, 28 + HEAD, 0], crest)
    if k == "cassowrath":                               # her horn casque (bone of its own, as before)
        bone("casque", "head", [0, 28.4 + HEAD, -1], [CH("casque", [-1, 28.4, -2.5], pivot=[0, 28.4, -1], rotation=[-18, 0, 0])])

    # ---- arms
    arm = [C("arm_up", [-4.625, 16, -0.875])]
    if k == "landharpy":
        arm.append(C("sleeve", [-4.875, 17.4, -1.125]))
    elif k == "emberu":
        arm.append(C("armband", [-4.875, 17.6, -1.125]))
    bone("arm_r", "body", [-3.75, 19.5 + L, 0], arm, mirror=True)
    bone("forearm_r", "arm_r", [-3.75, 16 + L, 0], [
        C("forearm", [-4.625, 13, -0.875]), C("bracer", [-5.0, 13.6, -1.25]),
        HG("cuff_f", -4.65, 13.8, -1.45, 4, -6), HG("cuff_f", -3.75, 13.8, -1.45, -4, -6), HG("cuff_f", -4.15, 13.8, 1.0, 0, 6),
    ], mirror=True)
    bone("hand_r", "forearm_r", [-3.75, 13 + L, 0], [
        C("palm", [-4.5, 11.5, -0.5]), C("fingers", [-4.5, 10.5, -0.5]), C("thumb", [-3.0, 11.5, -0.25]),
    ], mirror=True)

    # ---- wings
    w = [C("wing_base", [-5.5, 13.5, 2.3])]
    rows = [(19.5, (-5.5, -3.75), ("cov_a", "cov_a")), (17.2, (-6.25, -4.5), ("cov_a", "cov_b")), (14.9, (-5.5, -3.75), ("cov_c", "cov_c"))]
    if runner:
        rows = rows[:2]                                 # tiny wings, nearly hidden in the shag
    for r, (ytop, xs, ps) in enumerate(rows):
        for x, p in zip(xs, ps):
            w.append(C(p, [x, ytop - 2.5, 3.3 + 0.2 * r]))
    if k == "cassowrath":                               # no feathers at all: a few bare black quills
        secs = []
        w += [HG("quill", x, 15.0, 2.6 + 0.2 * (i % 2), a) for i, (x, a) in enumerate(zip((-6.6, -5.6, -4.6, -3.6), (-14, -9, -5, -1)))]
    elif k == "landharpy":                              # kept folded: hanging straight down her back
        secs = zip((-6.5, -5.2, -3.9, -2.6), (-4, -3, -1, 0))
    else:
        secs = zip((-7.5, -6.0, -4.5, -3.0), (-9, -6, -3, 0))
    for i, (x, ang) in enumerate(secs):
        w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 15.5, 2.3 + 0.25 * (i % 2), ang))
    bone("wing_r", "body", [-2.5, 19 + L, 2.3], w, mirror=True)
    tips = zip((-7.6, -6.3, -5.0, -3.7), (-6, -4, -2, 0)) if k == "landharpy" else zip((-9.0, -7.25, -5.5, -3.75), (-20, -14, -8, -2))
    if k == "cassowrath":
        tips = []
    pr = [HG("prim_a" if i % 2 == 0 else "prim_b", x, 15.5, 2.8 + 0.25 * (i % 2), ang) for i, (x, ang) in enumerate(tips)]
    bone("wing_tip_r", "wing_r", [-6, 15.5 + L, 3.0], pr, mirror=True)

    # ---- tail
    tail = [C("tail_fluff", [-1.75, 12.2, 2.2])]
    if runner:                                          # no fan: a shaggy plume drooping over the rump
        for i, ang in enumerate((-14, -9, -4, 0, 4, 9, 14)):
            tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", -1.0 + 0.95 * (i - 3), 13.0, 3.3 + 0.25 * (i % 2), ang, 5))
    else:                                               # landharpy: a smaller, lower fan
        for i, ang in enumerate((-18, -9, 0, 9, 18)):
            tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", -1.0 + 1.1 * (i - 2), 12.7, 3.4 + 0.25 * (i % 2), ang, 12))
    bone("tail", "body", [0, 13.2 + L, 3], tail)

    # ---- legs
    cx = -2.0
    leg = [C("thigh", [cx - 1.875, 10.5, -1.875]), C("thigh_low", [cx - 1.625, 8.0, -1.625])]
    shin = [cube("shin", [cx - 1.125, 2, -1.125]), cube("calf", [cx - 1.5, 10.0, -1.1]), cube("ankle", [cx - 1.125, 1, -1.125])]
    if k == "landharpy":                                # torn jeans, cut off below the knee
        leg += [C("jean_t", [cx - 2.125, 10.4, -2.125]), C("jean_k", [cx - 1.875, 7.9, -1.875])]
        shin.append(cube("jean_c", [cx - 1.75, 11.6, -1.35]))
    bone("leg_r", "root", [cx, 12 + L, 0], leg, mirror=True)
    bone("shin_r", "leg_r", [cx, 9 + L, 0], shin, mirror=True)
    foot = [cube("heel", [cx - 1.25, 0, -1.25])]
    if runner:                                          # three forward toes, no hind toe, like a real emu
        for dx, ry, ln in ((-1.6, 16, 0.0), (-0.5, 0, 0.5), (0.6, -16, 0.0)):
            x = cx + dx
            piv = [x + 0.5, 0.5, -1.0]
            claw = "dagger" if (k == "cassowrath" and dx > 0) else "talon"       # the cassowary's dagger on the inner toe
            cl = H.PARTS[claw]["size"][2]
            foot += [cube("toe1", [x, 0, -4.0 - ln], pivot=piv, rotation=[0, ry, 0]),
                     cube(claw, [x - (0.125 if claw == "dagger" else 0), 0, -4.0 - ln - cl], pivot=piv, rotation=[0, ry, 0])]
    else:                                               # landharpy: the ostrich's two toes with much bigger claws
        foot += [cube("toe_big", [cx - 0.25, 0, -5.25]),
                 cube("claw_big", [cx - 0.375, 0, -8.5], pivot=[cx + .5, 1.0, -5.25], rotation=[20, 0, 0]),
                 cube("toe_small", [cx - 1.75, 0, -4.25]),
                 cube("claw_small", [cx - 1.875, 0, -6.25], pivot=[cx - 1.25, .75, -4.25], rotation=[16, 0, 0])]
    bone("foot_r", "shin_r", [cx, 1, 0], foot, mirror=True)
    return m


# ----------------------------------------------------------------------------- texture
RED = ramp([rgb(90, 16, 18), rgb(150, 30, 30), rgb(200, 56, 50), rgb(236, 120, 104)])
STITCH = rgb(214, 156, 70)
WHITE = ramp([rgb(196, 196, 200), rgb(230, 230, 234), rgb(250, 250, 252)])


def paint(tex, v):
    pt = H.Painter.__new__(H.Painter)
    pt.T = tex
    pal, CLOTH, LEATHER, ACC = v.pal, v.cloth, v.leather, v.accent
    FEA, HAIR, SKIN = pal.FEA, pal.HAIR, pal.SKIN

    def shaggy(R, base, seed=91):
        """hair-like plumage: thin streaks, ragged tips"""
        def fn(f, x, y, w, h):
            if f in ("up", "down"):
                return pick(R, base, x, y)
            s = noise(x, 0, seed + w)
            if y >= h - 1 - int(s * 4) and (x + y) % 2 == 0:
                return CLEAR
            t = base + 0.30 * (s - 0.5) + 0.18 * (y / h) + (0.10 if x % 2 == 0 else -0.04) + (noise(x, y, seed + 1) - 0.5) * 0.08
            return pick(R, t, x, y)
        return fn

    # ---- landharpy
    def denim(base, cut=None, torn=False, lapels=False):
        def fn(f, x, y, w, h):
            if lapels and f == "north" and 5 <= x < w - 5:
                return CLEAR                               # the jacket hangs open
            if lapels and f == "up" and 5 <= x < w - 5 and 3 <= y < h - 3:
                return CLEAR
            if cut and y >= h - 2 and f not in ("up", "down"):
                return WHITE[1] if (x + y) % 3 == 0 else (CLEAR if y == h - 1 and noise(x, y, 95) > 0.5 else pick(CLOTH, base + 0.25, x, y))
            if torn and f == "north" and h // 3 <= y < h - 2 and 3 <= x < w - 3:
                return WHITE[0] if y % 2 == 0 and noise(x, y, 96) > 0.35 else CLEAR      # ripped knees: threads and skin
            if f in ("east", "west") and x == w // 2 and y % 2 == 0:
                return STITCH                              # side seam
            t = base + (0.10 if (x + y) % 3 == 0 else 0) + (noise(x, y, 97) - 0.5) * 0.14
            return pick(CLOTH, t, x, y)
        return fn
    pt("jacket", "all", denim(0.62, lapels=True))
    pt("jacket", ("north",), lambda f, x, y, w, h: STITCH if x in (4, w - 5) and y % 2 == 0 else
       (ACC[2] if (x, y) in ((2, 3), (w - 3, 3)) else denim(0.62, lapels=True)(f, x, y, w, h)))
    pt("sleeve", "all", denim(0.58, cut=True))
    pt("jean_t", "all", denim(0.40))
    pt("jean_k", "all", denim(0.40, torn=True))
    pt("jean_c", "all", denim(0.40, cut=True))
    pt("seat", "all", lambda f, x, y, w, h: STITCH if (f == "south" and x in (w // 4, 3 * w // 4) and y % 2 == 0)
       else pick(CLOTH, 0.36 + (0.10 if (x + y) % 3 == 0 else 0), x, y))

    def kerchief(f, x, y, w, h):
        if f in BROAD and abs(x + 0.5 - w / 2) > (w / 2) * (1 - y / h) + 0.5:
            return CLEAR                                   # a triangle, point down
        if (x // 2 + y // 2) % 3 == 0 and y > 0:
            return WHITE[2]                                # paisley-ish dots
        return pick(RED, 0.55 + (noise(x, y, 98) - 0.5) * 0.15, x, y)
    pt("kerchief", "all", kerchief)
    if LOOK == "landharpy":
        grey = H.feather_fn(pal, 6, 5, 2, None, True, True)     # white wings with grey tips
        for p in ("sec_a", "sec_b", "prim_a", "prim_b", "tail_f", "tail_g"):
            pt(p, "all", grey)

    # ---- emu and emberu
    pt("quill", "all", lambda f, x, y, w, h: pick(FEA, 0.12 + 0.2 * (y == 0) + (noise(x, y, 102) - 0.5) * 0.1, x, y))
    WAT = v.wattle or ramp([rgb(100, 14, 20), rgb(160, 26, 32), rgb(212, 52, 50), rgb(240, 100, 86)])
    pt("wattle", "all", lambda f, x, y, w, h: pick(WAT, 0.6 - 0.3 * (y / h) + (noise(x, y, 103) - 0.5) * 0.15, x, y))
    pt("dagger", "all", lambda f, x, y, w, h: pal.TALON[1] if (f == "up" or y == 0) else pal.TALON[0])
    if LOOK in ("emu", "emberu", "cassowrath"):
        for p, base in (("sec_a", 0.35), ("sec_b", 0.30), ("prim_a", 0.25), ("prim_b", 0.28), ("tail_f", 0.30), ("tail_g", 0.36)):
            pt(p, "all", shaggy(FEA, base))
        pt("shag", "all", shaggy(FEA, 0.38, 93))
        pt("toe1", "all", lambda f, x, y, w, h: pick(pal.LEG, 0.25 if (f in ("east", "west", "up") and y % 3 == 2) else 0.5, x, y))
        pt("talon", "all", lambda f, x, y, w, h: pal.TALON[1] if f == "up" else pal.TALON[0])

    def bag(f, x, y, w, h):
        if y < 2:
            return pick(CLOTH, 0.2, x, y)
        return pick(CLOTH, 0.45 + (0.25 if (x + y) % 4 == 0 or (x - y) % 4 == 0 else 0) + (noise(x, y, 99) - 0.5) * 0.1, x, y)
    pt("bag", "all", bag)
    pt("bag_loop", "all", lambda f, x, y, w, h: LEATHER[1])

    # ---- emberu
    PAINT = CLOTH[3]
    pt("braid", "all", lambda f, x, y, w, h: pick(HAIR, 0.25 + (0.35 if (y + (x % 2) * 2) % 4 < 2 else 0.05) + (noise(x, y, 100) - 0.5) * 0.08, x, y)
       if not (f in ("up", "down")) else HAIR[2])
    pt("bead", "all", lambda f, x, y, w, h: ACC[2] if (x + y) % 3 == 0 else ACC[1])
    pt("headband", "all", lambda f, x, y, w, h: (ACC[2] if x % 4 == 1 else (PAINT if x % 4 == 3 else LEATHER[1])) if 1 <= y < h - 1 else LEATHER[0])
    pt("charm_h", "all", lambda f, x, y, w, h: ACC[1] if y >= h - 3 else LEATHER[0])
    pt("neckl_a", "all", lambda f, x, y, w, h: ACC[2] if x % 2 == 0 else PAINT)
    pt("neckl_b", "all", lambda f, x, y, w, h: ACC[1] if x % 3 else LEATHER[2])
    pt("armband", "all", lambda f, x, y, w, h: ACC[2] if (x + y) % 2 == 0 else ACC[1])
    pt("string", "all", lambda f, x, y, w, h: ACC[2] if y >= h - 2 else (PAINT if y % 5 == 4 else LEATHER[1]))
    if LOOK == "emberu":
        pt("shag", "all", lambda f, x, y, w, h: PAINT if (f == "south" and y % 6 == 3 and x % 2 == 0) else shaggy(FEA, 0.38, 93)(f, x, y, w, h))

        def body_paint(dense):
            def fn(f, x, y, w, h):
                if f in ("up", "down"):
                    return None
                if y in (1, 2) and dense:
                    return PAINT                           # a painted band
                if y % 3 == 1 and (x + 2 * (y // 3)) % 4 == 0 and y > 3:
                    return PAINT                           # rows of dots
                return None
            return fn
        for p in ("thigh", "thigh_low", "arm_up"):
            pt(p, "all", body_paint(True))
        for p in ("forearm", "midriff"):
            pt(p, "all", body_paint(False))
    return tex
