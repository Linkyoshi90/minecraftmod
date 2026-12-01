#!/usr/bin/env python3
"""Looks for the harpies on the toucan's rig (gen_toucan_harpy.py), so each one has a mesh of her own (2026-12-01).

The macaw used to be the toucan's model in other colours. She now picks a LOOK: the toucan's skeleton and animations
(the beak and beak_jaw bones keep their names, so the clack still works) with her own build. The toucan keeps hers.

    import gen_toucan_harpy as Tc, toucan_kits as TK
    TK.LOOK = "macaw"
    TK.declare()                                         # instead of Tc.declare_parts()
    def paint(v=None): ...; return TK.paint(Tc.paint(...))
    H.run(NAME, paint, TK.build_model, Tc.animations, ...)

    macaw - a short, deep, hooked parrot's beak instead of the toucan's long one; the macaw's very long pointed tail;
            long pointed wings; long layered hair; a ruff of short feathers round her shoulders; a skirt of long
            two-coloured feather panels
"""
import harpy_lib as H
import gen_toucan_harpy as Tc
from harpy_lib import mirror_cube, pick, noise, CLEAR, BROAD

LOOK = None              # macaw

EXTRA = {
    "macaw": [("beak_u", 3.5, 2.5, 4.25), ("beak_tip", 2.5, 2.25, 1.5), ("beak_lo", 3, 1.25, 3.25),
              ("tail_f", 1.5, 17, .5), ("tail_g", 1.5, 15, .5), ("prim_a", 1.5, 12, .5), ("prim_b", 1.5, 12, .5),
              ("ruff_f", 1.25, 2.5, .5), ("fpanel", 1.5, 7, .5)],
}
DROP = {
    "macaw": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "hfeather", "bang_d", "strand_s1", "strand_s2"},
}


def declare():
    Tc.declare_parts()
    for args in EXTRA[LOOK]:
        H.part(*args)
    for p in DROP[LOOK]:
        H.PARTS.pop(p, None)


C, HG, L = Tc.C, Tc.HG, Tc.L
cube = H.cube


def build_model():
    m = H.Model(Tc.NAME)
    bone = m.bone
    bone("root", None, [0, 0, 0])

    body = [
        C("hips", [-2.5, 12, -1.75]), C("midriff", [-1.75, 13.25, -1.25]), C("chest", [-2.5, 16, -1.625]),
        C("collar", [-1.75, 19, -1.375]), C("sash", [-2.75, 12.6, -2.0]), C("back_cover", [-1.75, 15.5, 1.625]),
        C("pendant", [-0.5, 12.8, -2.3]),
    ]
    bust = C("bust", [-2.25, 16.9, -2.375])
    body += [bust, mirror_cube(bust)]
    for i in range(5):                                  # a ruff of short feathers round her shoulders
        x = -3.1 + 1.25 * i
        body.append(HG("ruff_f", x, 20.2, 1.9, (i - 2) * 8, 40))
    for z in (-1.2, 0.4):
        r = HG("ruff_f", -3.2, 20.2, z, -50)
        body += [r, mirror_cube(r)]
    bone("body", "root", [0, 12 + L, 0], body)

    sk = []                                             # long feather panels, gold at the top, her colour at the tips
    for i in range(6):
        x = -3.2 + 1.15 * i
        sk.append(HG("fpanel", x, 13.7, -2.7 - 0.12 * (i % 2), (i - 2.5) * 4, -10))
        sk.append(HG("fpanel", x, 13.7, 2.2 + 0.12 * (i % 2), (i - 2.5) * 4, 10))
    for z in (-1.6, -0.1, 1.2):
        r = HG("fpanel", -3.5, 13.7, z, -14)
        sk += [r, mirror_cube(r)]
    bone("skirt", "body", [0, 13.7 + L, 0], sk)

    head = [C("head", [-4, 20, -4]), C("hair_cap", [-4, 20, -4], inflate=0.75)]
    ear_r = C("ear", [-5.0, 21.7, -1.2])
    head += [ear_r, mirror_cube(ear_r)]
    for i, (p, x, rz) in enumerate((("bang_e", -5.0, -5), ("bang_b", -3.1, 4), ("bang_a", -1.4, -3), ("bang_c", 0.2, 4),
                                    ("bang_a", 1.7, -4), ("bang_b", 3.2, 6))):
        head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz))
    head.append(HG("frame", -4.9, 28, -5.0, -4))
    head.append(mirror_cube(head[-1]))
    for x, z in ((-2.0, -0.6), (0.6, -1.8), (2.4, 0.2)):
        head.append(C("tuft", [x - 1, 28.2, z - 0.75], pivot=[x, 28.2, z], rotation=[-18, 0, -x * 8]))
    bone("head", "body", [0, 20 + L, 0], head)

    bone("eyelids", "head", [0, 23.5 + L, -3.8], [C("eyelids", [-3.25, 21.75, -3.9])])
    bone("mouth", "head", [0, 21 + L, -3.8], [C("mouth", [-0.875, 20.25, -3.9])])
    # a parrot's beak: short and deep, the tip hooked down over the lower mandible
    bone("beak", "head", [0, 27.6 + L, -4.2], [C("beak_u", [-1.75, 26.8, -8.3], pivot=[0, 27.6, -4.2], rotation=[-6, 0, 0]),
                                               C("beak_tip", [-1.25, 25.4, -9.3], pivot=[0, 27.6, -8.3], rotation=[20, 0, 0])])
    bone("beak_jaw", "beak", [0, 26.6 + L, -4.4], [C("beak_lo", [-1.5, 25.7, -7.6], pivot=[0, 26.6, -4.4], rotation=[-4, 0, 0])])

    # long layered hair
    side = [HG(*s) for s in (("strand_m1", -6.1, 26.2, -3.3, -6, 0), ("strand_l2", -6.3, 25.6, -1.8, -8, 0),
                             ("strand_l1", -6.2, 26.2, 0.6, -7, 3), ("strand_m2", -6.0, 26.2, 2.4, -9, 4))]
    bone("hair_side_r", "head", [-4.7, 27 + L, 0], side, mirror=True)
    names = ["strand_l1", "strand_m1", "strand_l2", "strand_m2"]
    back = [HG(names[i % 4], -4.8 + 0.96 * i, 26.8, 4.9 + 0.3 * (i % 3), (-4.8 + 0.96 * i) * 1.4, 6 + 2 * (i % 3)) for i in range(11)]
    bone("hair_back", "head", [0, 27 + L, 4.5], back)
    bone("ahoge", "head", [0, 28.5 + L, -1], [
        C("ahoge", [-0.5, 28.5, -1.5]),
        C("ahoge", [-0.35, 29.8, -1.5], pivot=[0, 29.8, -1], rotation=[0, 0, -20]),
        C("ahoge_tip", [0.1, 31.0, -1.5], pivot=[0.5, 31.1, -1], rotation=[0, 0, -50]),
    ])

    bone("arm_r", "body", [-3.25, 19.5 + L, 0], [C("arm_up", [-4.0, 16, -0.75])], mirror=True)
    bone("forearm_r", "arm_r", [-3.25, 16 + L, 0], [
        C("forearm", [-4.0, 13, -0.75]), C("bracer", [-4.5, 13.6, -1.25]),
        HG("cuff_f", -4.15, 13.8, -1.45, 4, -6), HG("cuff_f", -3.25, 13.8, -1.45, -4, -6),
    ], mirror=True)
    bone("hand_r", "forearm_r", [-3.25, 13 + L, 0], [
        C("palm", [-4.0, 11.5, -0.5]), C("fingers", [-4.0, 10.5, -0.5]), C("thumb", [-2.5, 11.5, -0.25]),
    ], mirror=True)

    # long pointed wings
    w = [C("wing_base", [-7, 10, 2.3])]
    rows = [(19.5, (-7.0, -5.0), ("cov_a", "cov_a")), (16.8, (-8.5, -6.5, -4.5), ("cov_a", "cov_b", "cov_a")),
            (14.1, (-9.5, -7.5, -5.5), ("cov_b", "cov_b", "cov_b")), (11.4, (-8.5, -6.5, -4.5), ("cov_c", "cov_c", "cov_c"))]
    for r, (ytop, xs, ps) in enumerate(rows):
        for x, p in zip(xs, ps):
            w.append(C(p, [x, ytop - 3, 3.3 + 0.2 * r]))
    for i, (x, ang) in enumerate(zip((-9.5, -8.25, -7, -5.75, -4.5), (-10, -7.5, -5, -2.5, 0))):
        w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5, 2.3 + 0.25 * (i % 2), ang))
    bone("wing_r", "body", [-2.5, 19 + L, 2.3], w, mirror=True)
    pr = [HG("prim_a" if i < 2 else "prim_b", x, 12.5, 2.8 + 0.25 * (i % 2), ang)
          for i, (x, ang) in enumerate(zip((-10.5, -9, -7.5, -6, -4.5), (-18, -13, -9, -5, -2)))]
    bone("wing_tip_r", "wing_r", [-7, 12.5 + L, 3.0], pr, mirror=True)

    # the macaw's long, narrow, pointed tail
    tail = [C("tail_fluff", [-1.75, 12.2, 2.2])]
    for i, (x, ang, p) in enumerate(((-1.9, -6, "tail_g"), (-0.75, -2, "tail_f"), (0.0, 2, "tail_f"), (0.65, 6, "tail_g"))):
        tail.append(HG(p, x - 0.25, 12.7, 3.4 + 0.2 * (i % 2), ang, 10))
    bone("tail", "body", [0, 13.2 + L, 3], tail)

    cx = -1.25
    bone("leg_r", "root", [cx, 12 + L, 0], [C("thigh", [cx - 1, 9.5, -1]), C("fluff", [cx - 1.25, 8.5, -1.25])], mirror=True)
    bone("shin_r", "leg_r", [cx, 9 + L, 0], [cube("shin", [cx - .75, 2, -.75]), cube("ankle", [cx - 1, 1, -1])], mirror=True)
    foot = [cube("heel", [cx - 1, 0, -1])]
    for dx, spread in ((-1.0, 10), (0.0, -10)):
        x = cx + dx
        foot += [cube("toe1", [x, 0, -3.5], pivot=[cx, .5, -1], rotation=[0, spread, 0]),
                 cube("talon", [x, 0, -5.0], pivot=[cx, .5, -1], rotation=[0, spread, 0])]
    for dx in (-1.0, 0.0):
        foot += [cube("htoe", [cx + dx, 0, 0.75]), cube("htalon", [cx + dx, 0, 2.0])]
    bone("foot_r", "shin_r", [cx, 1, 0], foot, mirror=True)
    return m


def paint(tex, pal):
    pt = H.Painter.__new__(H.Painter)
    pt.T = tex
    FEA, LEAF = pal.FEA, Tc.LEAF
    pt("ruff_f", "all", H.feather_fn(pal, 4, 5, 6, None, True, False))

    def panel(f, x, y, w, h):
        if f not in BROAD:
            return FEA[2]
        t = y / max(1, h - 1)
        if t > 0.8 and abs(x + 0.5 - w / 2) > (1 - t) * w * 2.5:
            return CLEAR                                   # a pointed feather tip
        if x == w // 2:
            return FEA[1]                                  # shaft
        if t < 0.55:
            return pick(LEAF, 0.5 + 0.2 * (1 - t) + (noise(x, y, 71) - 0.5) * 0.1, x, y)
        return pick(FEA, 0.35 + 0.3 * (t - 0.55) + (noise(x, y, 72) - 0.5) * 0.1, x, y)
    pt("fpanel", "all", panel)
    return tex
