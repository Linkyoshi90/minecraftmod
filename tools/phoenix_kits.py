#!/usr/bin/env python3
"""Looks for the harpies on the phoenix's rig (gen_phoenix_harpy.py), so each one has a mesh of her own (2026-12-01).

The hummingbird, motmora, ziz and zhuque used to be the phoenix's model in other colours. Each now picks a LOOK: the
phoenix's skeleton and animations, with her own hair, headpiece, outfit, wings and tail. The phoenix herself keeps her
own build_model.

    import gen_phoenix_harpy as P, phoenix_kits as PK
    PK.LOOK = "ziz"
    PK.declare()                                         # instead of P.declare_parts()
    paint = PK.painter(P)                                # P.paint plus her own parts
    H.run(NAME, paint, PK.build_model, P.animations, ...)
"""
import math

import harpy_lib as H
import gen_phoenix_harpy as P
from harpy_lib import cube, hang, mirror_cube, pick, noise, rgb, ramp, CLEAR, BROAD

LOOK = None              # hummingbird | motmora | ziz | zhuque

EXTRA = {
    "hummingbird": [("strand_b", 1.5, 4, 1), ("needle", .5, .5, 6), ("flower", 2, 2, .5), ("gorget", 3.75, 1.5, .25),
                    ("petal", 2.25, 4.5, .5), ("prim_n", 1.25, 9, .5), ("tail_n", 1.25, 7, .5)],
    "motmora": [("braid", 1.5, 1.75, 1.5), ("bead", .75, .75, .75), ("huipil", 5.25, 6, .25), ("wrap", 5.75, 6, 4.25),
                ("racket_shaft", .25, 9, .25), ("racket", 1.5, 2.5, .25)],
    "ziz": [("puff", 2.25, 2, 1.75), ("circlet", 9, .75, 9), ("gem", 1, 1, .25), ("robe", 2, 12, .5), ("robe_side", .5, 12, 2.5),
            ("prim_z", 1.75, 14, .5), ("streamer", 1, 16, .25)],
    "zhuque": [("hbun", 2.75, 2.75, 2.75), ("hpin", .25, .25, 4), ("dangle", .25, 2.5, .25), ("sode", 2.25, 5, 3.25),
               ("sleeve_up", 2, 3.5, 2), ("ruqun", 2, 10, .5), ("ruqun_side", .5, 10, 2.5), ("jade", 1, 1.5, .25),
               ("zplume", 1.5, 14, .5)],
}
DROP = {
    "hummingbird": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "prim_a", "prim_b", "plume", "crest", "strand_m1", "strand_m2",
                    "strand_l1", "strand_l2", "bang_d", "bang_e", "tail_f", "tail_g"},
    "motmora": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "plume", "strand_l1", "strand_l2", "bang_d", "bang_e", "trim"},
    "ziz": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "prim_a", "prim_b", "plume", "crest", "bang_d", "bang_e", "trim", "sun"},
    "zhuque": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "plume", "crest", "strand_l1", "strand_l2", "bang_d", "bang_e", "trim",
               "bracer", "cuff_f", "sun", "tail_f", "tail_g"},
}


def declare():
    P.declare_parts()
    for args in EXTRA[LOOK]:
        H.part(*args)
    for p in DROP[LOOK]:
        H.PARTS.pop(p, None)


C, HG, L = P.C, P.HG, P.L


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


# ----------------------------------------------------------------------------- geometry
def build_model():
    k = LOOK
    m = H.Model(P.NAME)
    bone = m.bone
    bone("root", None, [0, 0, 0])

    body = [
        C("hips", [-2.5, 12, -1.75]), C("midriff", [-1.75, 13.25, -1.25]), C("chest", [-2.5, 16, -1.625]),
        C("collar", [-1.75, 19, -1.375]), C("sash", [-2.75, 12.6, -2.0]), C("back_cover", [-1.75, 15.5, 1.625]),
        C("cord", [-1.5, 18.55, -2.45]),
    ]
    bust = C("bust", [-2.25, 16.9, -2.375])
    body += [bust, mirror_cube(bust)]
    if k == "hummingbird":
        body.append(C("gorget", [-1.875, 18.7, -1.65]))
    elif k == "motmora":
        body += [C("sun", [-0.75, 16.9, -2.7]), HG("huipil", -2.625, 19.6, -2.75, 0, -3), HG("huipil", -2.625, 19.6, 2.0, 0, 3)]
    elif k == "ziz":
        for i in range(10):
            th = 36.0 * i
            a = math.radians(th)
            cx, cz = -3.0 * math.sin(a), -2.6 * math.cos(a)
            body.append(C("puff", [cx - 1.125, 17.9, cz - 0.875], inflate=0.2, pivot=[cx, 18.9, cz], rotation=[0, th, 0]))
    elif k == "zhuque":
        body.append(C("jade", [-0.5, 15.0, -2.75]))
    bone("body", "root", [0, 12 + L, 0], body)

    sk = []
    if k == "hummingbird":                              # a skirt of flower petals, flared out
        for i in range(6):
            sk.append(HG("petal", -3.6 + 1.3 * i, 13.8, -2.6, (i - 2.5) * 6, -22))
            sk.append(HG("petal", -3.6 + 1.3 * i, 13.8, 2.1, (i - 2.5) * 6, 22))
        for z in (-1.3, 0.3):
            r = HG("petal", -4.2, 13.8, z, -24)
            sk += [r, mirror_cube(r)]
    elif k == "motmora":
        sk.append(C("wrap", [-2.875, 8.0, -2.125]))
    elif k == "ziz":
        sk += panels("robe", "robe_side", flare=5)
    elif k == "zhuque":
        sk += panels("ruqun", "ruqun_side", flare=6)
    bone("skirt", "body", [0, 13.7 + L, 0], sk)

    head = [C("head", [-4, 20, -4]), C("hair_cap", [-4, 20, -4], inflate=0.75)]
    ear_r = C("ear", [-5.0, 21.7, -1.2])
    head += [ear_r, mirror_cube(ear_r)]
    for i, (p, x, rz) in enumerate((("bang_b", -4.6, -9), ("bang_a", -3.0, 6), ("bang_c", -1.6, -5), ("bang_a", -0.1, 7),
                                    ("bang_c", 1.4, -6), ("bang_b", 3.0, 10))):
        head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz * (1.6 if k == "ziz" else 1)))
    head.append(HG("frame", -4.9, 28, -5.0, -8))
    head.append(mirror_cube(head[-1]))
    if k == "motmora":
        for x, ang in ((-1.2, -16), (0.0, 0), (1.2, 16)):
            head.append(C("crest", [x - 0.5, 28.3, -0.5], pivot=[x, 28.3, 0], rotation=[-28, 0, ang]))
    bone("head", "body", [0, 20 + L, 0], head)

    bone("eyelids", "head", [0, 23.5 + L, -3.8], [C("eyelids", [-3.25, 21.75, -3.9])])
    bone("mouth", "head", [0, 21 + L, -3.8], [C("mouth", [-0.875, 20.25, -3.9])])

    if k == "hummingbird":                              # a pixie cut
        side = [HG("strand_b", -6.0, 26.6, -3.0, -8, 0), HG("strand_b", -6.1, 26.6, -0.8, -10, 2)]
        back = [HG("strand_s1" if i % 2 else "strand_s2", -4.4 + 1.1 * i, 27.2, 4.8, (-4.4 + 1.1 * i) * 2.5, 18) for i in range(9)]
    elif k == "motmora":                                # two braids with beaded ends
        side = [HG("strand_s1", -6.1, 26.2, -3.0, -6, 0)]
        side += [C("braid", [-6.0, 25.3 - 1.75 * j, -0.75 + 0.15 * j], pivot=[-5.25, 26.2, 0], rotation=[0, 0, -4]) for j in range(5)]
        side.append(C("bead", [-5.625, 16.0, -0.15]))
        back = [HG("strand_m1" if i % 2 else "strand_m2", -4.8 + 0.96 * i, 26.8, 4.9 + 0.3 * (i % 3), (-4.8 + 0.96 * i) * 1.6, 6) for i in range(11)]
    elif k == "zhuque":                                 # hair up in two buns, the nape short; two longer locks behind
        side = [HG("strand_m1", -6.1, 26.2, -3.2, -6, 0)]
        back = [HG("strand_s1" if i % 2 else "strand_s2", -3.8 + 0.95 * i, 26.6, 4.8, (-3.8 + 0.95 * i) * 1.8, 12) for i in range(9)]
        back += [HG("strand_m1", -1.2, 26.0, 5.2, -4, 4), HG("strand_m2", 1.2, 26.0, 5.2, 4, 4)]
    else:                                               # ziz: long hair streaming back in the high wind
        side = [HG(*s_) for s_ in (("strand_m1", -6.1, 26.2, -3.4, -14, 0), ("strand_l1", -6.4, 25.8, -1.6, -18, 6),
                                   ("strand_l2", -6.3, 26.2, 0.6, -20, 12), ("strand_l1", -6.0, 26.2, 2.4, -22, 16))]
        back = [HG(["strand_l1", "strand_l2", "strand_m1"][i % 3], -5.0 + 1.0 * i, 26.8, 4.9 + 0.3 * (i % 3), (-5.0 + i) * 3.0, 22 + 4 * (i % 3))
                for i in range(11)]
    bone("hair_side_r", "head", [-4.7, 27 + L, 0], side, mirror=True)
    bone("hair_back", "head", [0, 27 + L, 4.5], back)

    crest = []
    if k == "hummingbird":                              # her long bill worn over the brow, a flower behind her ear
        crest = [C("needle", [-0.25, 26.2, -10.6], pivot=[0, 26.45, -4.6], rotation=[-6, 0, 0]),
                 C("flower", [4.4, 25.4, -1.6], pivot=[5.4, 26.4, -1.35], rotation=[0, -70, 12])]
    elif k == "ziz":
        crest = [C("circlet", [-4.5, 27.0, -4.5], inflate=0.3), C("gem", [-0.5, 27.0, -4.95])]
    elif k == "zhuque":
        for sx in (-1, 1):
            crest.append(C("hbun", [sx * 2.9 - 1.375, 27.6, 0.4], pivot=[sx * 2.9, 29.0, 1.8], rotation=[-10, 0, sx * -12]))
        crest += [C("hpin", [1.9, 30.0, -1.0], pivot=[2.0, 30.1, 1.0], rotation=[0, 0, -20]),
                  HG("dangle", 2.7, 30.0, -1.0, 0, 0), HG("dangle", 3.3, 29.8, -0.6, 0, 0)]
    if crest:
        bone("hair_crest", "head", [0, 28 + L, 0], crest)

    arm = [C("arm_up", [-4.0, 16, -0.75])]
    fore = [C("forearm", [-4.0, 13, -0.75])]
    if k == "zhuque":
        arm.append(C("sleeve_up", [-4.25, 15.75, -1.0]))
        fore.append(C("sode", [-4.375, 11.4, -1.25]))
    else:
        fore += [C("bracer", [-4.5, 13.6, -1.25]),
                 HG("cuff_f", -4.15, 13.8, -1.45, 4, -6), HG("cuff_f", -3.25, 13.8, -1.45, -4, -6), HG("cuff_f", -3.65, 13.8, 1.0, 0, 6)]
    bone("arm_r", "body", [-3.25, 19.5 + L, 0], arm, mirror=True)
    bone("forearm_r", "arm_r", [-3.25, 16 + L, 0], fore, mirror=True)
    bone("hand_r", "forearm_r", [-3.25, 13 + L, 0], [
        C("palm", [-4.0, 11.5, -0.5]), C("fingers", [-4.0, 10.5, -0.5]), C("thumb", [-2.5, 11.5, -0.25]),
    ], mirror=True)

    w = [C("wing_base", [-7, 10, 2.3])]
    rows = [(19.5, (-7.0, -5.0), ("cov_a", "cov_a")), (16.8, (-8.5, -6.5, -4.5), ("cov_a", "cov_b", "cov_a")),
            (14.1, (-9.5, -7.5, -5.5), ("cov_b", "cov_b", "cov_b")), (11.4, (-8.5, -6.5, -4.5), ("cov_c", "cov_c", "cov_c"))]
    if k == "hummingbird":                              # small wings: fewer coverts
        rows = rows[:3]
    for r, (ytop, xs, ps) in enumerate(rows):
        for x, p in zip(xs, ps):
            w.append(C(p, [x, ytop - 3, 3.3 + 0.2 * r]))
    if k == "hummingbird":                              # narrow blades swept back
        w += [HG("sec_a" if i % 2 == 0 else "sec_b", x, 14.5, 2.3 + 0.25 * (i % 2), a) for i, (x, a) in enumerate(zip((-8.0, -6.75, -5.5), (-6, -3, 0)))]
        pr = [HG("prim_n", x, 13.0, 2.8 + 0.25 * (i % 2), a, 10) for i, (x, a) in enumerate(zip((-9.0, -8.0, -7.0, -6.0), (-8, -6, -4, -2)))]
    elif k == "ziz":                                    # wings that blot out the sun
        for i, (x, ang) in enumerate(zip((-10.0, -8.6, -7.2, -5.8, -4.4), (-14, -10, -6, -3, 0))):
            w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5, 2.3 + 0.25 * (i % 2), ang))
        pr = [HG("prim_z", x, 12.8, 2.8 + 0.25 * (i % 2), a) for i, (x, a) in enumerate(zip((-13.5, -12.0, -10.5, -9.0, -7.5, -6.0), (-40, -32, -24, -16, -9, -3)))]
    else:
        for i, (x, ang) in enumerate(zip((-9.5, -8.25, -7, -5.75, -4.5), (-12, -9, -6, -3, 0))):
            w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5, 2.3 + 0.25 * (i % 2), ang))
        pr = [HG("prim_a" if i % 2 == 0 else "prim_b", x, 12.5, 2.8 + 0.25 * (i % 2), ang)
              for i, (x, ang) in enumerate(zip((-10.5, -9, -7.5, -6, -4.5), (-28, -21, -14, -8, -3)))]
    bone("wing_r", "body", [-2.5, 19 + L, 2.3], w, mirror=True)
    bone("wing_tip_r", "wing_r", [-8, 12.5 + L, 3.0], pr, mirror=True)

    tail = [C("tail_fluff", [-1.75, 12.2, 2.2])]
    if k == "hummingbird":                              # a short forked tail
        tail += [HG("tail_n", x, 12.7, 3.4 + 0.2 * (i % 2), a, 10) for i, (x, a) in enumerate(zip((-2.6, -1.4, 0.2, 1.4), (-18, -8, 8, 18)))]
    elif k == "zhuque":                                 # five long flowing plumes
        tail += [HG("zplume", -3.4 + 1.3 * i, 12.8, 3.5 + 0.2 * (i % 2), -20 + 10 * i, 24 + 3 * abs(i - 2)) for i in range(5)]
    else:
        for i, (x, ang) in enumerate(zip((-3.5, -2.1, -0.75, 0.6, 2.0), (-18, -9, 0, 9, 18))):
            tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", x, 12.7, 3.4 + 0.25 * (i % 2), ang, 8))
        if k == "motmora":                              # the motmot's racket tail: two bare shafts ending in paddles
            for x, a in ((-1.1, -5), (0.85, 5)):
                tail.append(HG("racket_shaft", x, 12.6, 4.0, a, 16))
                tail.append(C("racket", [x - 0.625, 12.6 - 9.0 - 2.2, 4.0], pivot=[x + 0.125, 12.6, 4.125], rotation=[16, 0, a]))
        elif k == "ziz":
            tail += [HG("streamer", x, 12.6, 4.0, a, 20) for x, a in ((-1.4, -6), (0.4, 6))]
    bone("tail", "body", [0, 13.2 + L, 3], tail)

    cx = -1.25
    bone("leg_r", "root", [cx, 12 + L, 0], [C("thigh", [cx - 1, 9.5, -1]), C("fluff", [cx - 1.25, 8.5, -1.25])], mirror=True)
    bone("shin_r", "leg_r", [cx, 9 + L, 0], [cube("shin", [cx - .75, 2, -.75]), cube("ankle", [cx - 1, 1, -1]),
                                              cube("legband", [cx - .875, 6.5, -.875])], mirror=True)
    foot = [cube("heel", [cx - 1, 0, -1])]
    for dx in (-2.0, -0.5, 1.0):
        x = cx + dx
        foot += [cube("toe1", [x, 0, -3.5]), cube("toe2", [x, 0, -5.5]),
                 cube("talon", [x, 0, -7.5], pivot=[x + .5, .5, -5.5], rotation=[22, 0, 0])]
    foot += [cube("htoe", [cx - .5, 0, 1]), cube("htalon", [cx - .5, 0, 2.5], pivot=[cx, .5, 2.5], rotation=[-22, 0, 0])]
    bone("foot_r", "shin_r", [cx, 1, 0], foot, mirror=True)
    return m


# ----------------------------------------------------------------------------- texture
RUBY = ramp([rgb(110, 8, 30), rgb(170, 16, 44), rgb(220, 40, 60), rgb(250, 110, 120)])
WHITE = ramp([rgb(200, 204, 214), rgb(226, 230, 238), rgb(244, 246, 250), rgb(255, 255, 255)])
JADE = ramp([rgb(20, 96, 64), rgb(36, 136, 90), rgb(70, 176, 124), rgb(160, 230, 190)])
BLACK = ramp([rgb(14, 14, 18), rgb(30, 30, 36), rgb(50, 50, 58)])


def painter(Pmod):
    def paint(v=None):
        v = v or Pmod.DEFAULT
        return extras(Pmod.paint(v), v)
    return paint


def extras(tex, v):
    pt = H.Painter.__new__(H.Painter)
    pt.T = tex
    pal, SILK, GOLD = v.pal, v.silk, v.gold
    FEA = pal.FEA
    fea = lambda *spec, **kw: H.feather_fn(pal, *spec, **kw)

    # ---- hummingbird
    pt("needle", "all", lambda f, x, y, w, h: BLACK[1] if (f == "north" or (f in ("east", "west", "up", "down") and x < 4)) else BLACK[2])

    def flower(f, x, y, w, h):
        if f not in BROAD:
            return SILK[2]
        r = math.hypot(x + 0.5 - w / 2, y + 0.5 - h / 2) / (w / 2)
        ang = math.atan2(y + 0.5 - h / 2, x + 0.5 - w / 2)
        if r > 1.0 or (r > 0.55 and math.cos(ang * 5) < -0.2):
            return CLEAR
        return GOLD[3] if r < 0.3 else pick(RUBY, 0.9 - 0.4 * r, x, y)
    pt("flower", "all", flower)
    pt("gorget", "all", lambda f, x, y, w, h: pick(RUBY, 0.55 + 0.35 * ((x + y) % 3 == 0) + (noise(x, y, 61) - 0.5) * 0.2, x, y))

    def petal(f, x, y, w, h):
        if f not in BROAD:
            return SILK[2]
        u = (x + 0.5 - w / 2) / (w / 2)
        t = y / max(1, h - 1)
        if abs(u) > math.sin(math.pi * min(1.0, 0.15 + t)) * 1.05 or (t > 0.85 and abs(u) > 0.5):
            return CLEAR                                    # a rounded petal
        return pick(SILK, 0.85 - 0.4 * t - (0.15 if abs(u) < 0.15 else 0), x, y)
    pt("petal", "all", petal)
    pt("prim_n", "all", fea(1, 2, 3))
    pt("tail_n", "all", fea(1, 2, 4, 0))

    # ---- motmora
    pt("braid", "all", lambda f, x, y, w, h: pick(pal.HAIR, 0.35 + 0.35 * ((x + y) % 4 < 2) + (noise(x, y, 62) - 0.5) * 0.1, x, y))
    pt("bead", "all", lambda f, x, y, w, h: GOLD[2] if (x + y) % 2 else RUBY[2])

    def woven(f, x, y, w, h):
        if f not in BROAD:
            return SILK[1]
        if y < 2 or y >= h - 2:
            return GOLD[1]
        band = (y // 4) % 3
        if band == 1 and (x + y) % 4 in (0, 1):
            return RUBY[2] if (x // 4) % 2 else pick(FEA, 0.55, x, y)    # a woven zigzag in the plumage colours
        return pick(SILK, 0.6 + (noise(x, y, 63) - 0.5) * 0.15, x, y)
    pt("huipil", "all", woven)
    pt("wrap", "all", lambda f, x, y, w, h: pick(FEA, 0.15, x, y) if f in ("up", "down") else
       (GOLD[1] if y >= h - 2 else pick(FEA, 0.25 + 0.15 * ((x // 3) % 2) + (noise(x, y, 64) - 0.5) * 0.1, x, y)))
    pt("racket_shaft", "all", lambda f, x, y, w, h: pick(FEA, 0.15, x, y))
    pt("racket", "all", lambda f, x, y, w, h: CLEAR if (f in BROAD and (y in (0, h - 1)) and x in (0, w - 1))
       else (BLACK[0] if y >= h - 3 else pick(FEA, 0.55, x, y)))

    # ---- ziz
    pt("puff", "all", lambda f, x, y, w, h: CLEAR if (f in BROAD + ("east", "west") and y == h - 1 and noise(x, y, 65) > 0.5)
       else pick(WHITE, 0.7 + 0.25 * (1 - y / h) + (noise(x, y, 66) - 0.5) * 0.2, x, y))
    pt("circlet", "all", lambda f, x, y, w, h: CLEAR if f in ("up", "down") else (GOLD[3] if y == 0 else GOLD[1 + (x % 3 == 0)]))
    pt("gem", "all", lambda f, x, y, w, h: pick(pal.EYE, 0.8 if (x + y) % 2 else 0.5, x, y))

    def robe(f, x, y, w, h):
        if f in ("up", "down"):
            return SILK[1]
        if y >= h - 2:
            return GOLD[2] if (x + y) % 2 else GOLD[1]
        return pick(SILK, 0.55 + (0.2 if x % 3 == 0 else 0) - (0.1 if f in ("east", "west") else 0) + (noise(x, y, 67) - 0.5) * 0.08, x, y)
    pt("robe", "all", robe)
    pt("robe_side", "all", robe)
    pt("prim_z", "all", fea(1, 3, 6))
    pt("streamer", "all", lambda f, x, y, w, h: pick(FEA, (y / h) * 1.0, x, y))     # runs the whole rainbow down its length

    # ---- zhuque
    pt("hbun", "all", lambda f, x, y, w, h: pick(pal.HAIR, 0.4 + 0.3 * (((x + y) // 2) % 3 == 0) + (noise(x, y, 68) - 0.5) * 0.1, x, y))
    pt("hpin", "all", lambda f, x, y, w, h: GOLD[3] if x < 2 else GOLD[2])
    pt("dangle", "all", lambda f, x, y, w, h: GOLD[2] if y < h - 2 else JADE[2])
    pt("jade", "all", lambda f, x, y, w, h: pick(JADE, 0.55 + 0.3 * (x == 1 and y < h - 1), x, y))

    def hanfu(trim=2):
        def fn(f, x, y, w, h):
            if f in ("up", "down"):
                return SILK[1]
            if trim and y >= h - trim:
                return GOLD[2] if (x + y) % 2 else GOLD[1]
            cloud = (x + 2 * (y // 6)) % 8 in (0, 1) and y % 6 in (2, 3)          # a cloud scroll pattern
            return pick(SILK, 0.5 + (0.3 if cloud else 0) + (0.1 if x % 4 == 0 else 0) + (noise(x, y, 69) - 0.5) * 0.08, x, y)
        return fn
    for p in ("sode", "ruqun", "ruqun_side"):
        pt(p, "all", hanfu())
    pt("sleeve_up", "all", hanfu(0))
    pt("zplume", "all", fea(1, 3, 6, 5))
    return tex
