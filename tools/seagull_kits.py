#!/usr/bin/env python3
"""Looks for the harpies on the seagull's rig (gen_seagull_harpy.py), so each one has a mesh of her own (2026-12-01).

The pelican, duck and pumpkingull used to be the gull's model in other colours. Each now picks a LOOK: the gull's
skeleton and animations with her own hair, outfit, wings and tail. The seagull herself keeps her own build_model.
Every bone keeps its name (the ahoge bone carries the pelican's crest).

    import gen_seagull_harpy as S, seagull_kits as SK
    SK.LOOK = "duck"
    SK.declare()                                         # instead of S.declare_parts()
    def paint(v=None): pal, wings, k = v or DEFAULT; return SK.paint(S.paint(pal, wings, k), pal, wings, k)
    H.run(NAME, paint, SK.build_model, S.animations, ...)

    pelican     - a fisher of the estuaries: soft shoulder-length hair, a shaggy crest at the back of her head, an orange
                  pouch-coloured cowl, great broad wings with long fingered primaries, a fishing net over a short wrap,
                  a creel with a fish tail sticking out
    duck        - ready for the rain she smells coming: a neat bob with a ducktail flip, a white neck ring, a yellow rain
                  cape with the hood down, a yellow oilcloth skirt, rubber boots, a blue speculum on her wings, the drake's curl
    pumpkingull - autumn: twin tails tied with leaf bows, a round lobed pumpkin skirt, puffed sleeves (her pumpkin cap is
                  added by gen_pumpkingull_harpy.py)
"""
import harpy_lib as H
import gen_seagull_harpy as S
from harpy_lib import cube, mirror_cube, pick, noise, rgb, ramp, CLEAR, BROAD

LOOK = None              # pelican | duck | pumpkingull

EXTRA = {
    "pelican": [("crest_f", 1, 5, .5), ("cowl", 5.25, 1.75, 4, ("up", "down")), ("net", 2.5, 6, .25), ("creel", 2.25, 2.5, 1.75),
                ("fishtail", 1.25, 1.5, .25), ("sec_a", 1.75, 10, .5), ("sec_b", 1.75, 10, .5), ("prim_o", 2, 13, .5)],
    "duck": [("ring", 4, .5, 3.25, ("up", "down")), ("rcape", 6.5, 6, .25), ("hood_down", 5, 2.5, 2), ("boot", 2, 3.5, 2),
             ("boot_top", 2.5, .75, 2.5, ("down",)), ("curl", 1, 2, .5), ("flip", 1.5, 2.5, .5), ("prim_a", 1.5, 8, .5), ("prim_b", 1.5, 8, .5)],
    "pumpkingull": [("lobe", 2.25, 3.25, 1.75), ("bow", 2, 1.25, .5), ("puff", 2.25, 2, 2.25)],
}
DROP = {
    "pelican": {"kerchief", "knot", "leaf_l", "leaf_side", "tassel", "prim_a", "prim_b", "strand_l1", "strand_l2", "bang_d"},
    "duck": {"kerchief", "knot", "strand_m1", "strand_m2", "strand_l1", "strand_l2", "tassel", "bang_d"},
    "pumpkingull": {"kerchief", "knot", "leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "strand_m2", "bang_d"},
}


def declare():
    S.declare_parts()
    for args in EXTRA[LOOK]:
        H.part(*args)
    for p in DROP[LOOK]:
        H.PARTS.pop(p, None)


C, HG, L = S.C, S.HG, S.L


def build_model():
    k = LOOK
    m = H.Model(S.NAME)
    bone = m.bone
    bone("root", None, [0, 0, 0])

    # ---- torso
    body = [
        C("hips", [-2.5, 12, -1.75]), C("midriff", [-1.75, 13.25, -1.25]), C("chest", [-2.5, 16, -1.625]),
        C("collar", [-1.75, 19, -1.375]), C("sash", [-2.75, 12.6, -2.0]), C("back_cover", [-1.75, 15.5, 1.625]),
        C("pendant", [-0.5, 16.6, -2.55]),
    ]
    bust = C("bust", [-2.25, 16.9, -2.375])
    body += [bust, mirror_cube(bust)]
    if k == "pelican":
        body.append(C("cowl", [-2.625, 18.4, -2.0]))
    elif k == "duck":
        body += [C("ring", [-2.0, 19.4, -1.625]),
                 C("rcape", [-3.25, 13.6, 1.9], pivot=[0, 19.6, 2.0], rotation=[6, 0, 0]),
                 C("hood_down", [-2.5, 18.2, 1.7], pivot=[0, 20.2, 2.2], rotation=[14, 0, 0])]
    bone("body", "root", [0, 12 + L, 0], body)

    # ---- skirt
    sk = []
    if k == "pelican":                                  # a short wrap under a fishing net, a creel on her hip
        for i, (p, x, rz) in enumerate((("leaf_m", -2.6, 3), ("leaf_s", -1.0, -2), ("leaf_m", 0.6, 2))):
            sk.append(HG(p, x, 13.7, -2.6 - 0.12 * (i % 2), rz, -8))
        for i, (p, x, rz) in enumerate((("leaf_m", -2.6, 3), ("leaf_m", -0.4, -2), ("leaf_s", 1.4, 3))):
            sk.append(HG(p, x, 13.7, 2.1 + 0.12 * (i % 2), rz, 8))
        for i in range(3):
            x = -3.4 + 2.15 * i
            sk.append(HG("net", x, 13.8, -2.95, (i - 1) * 6, -12))
            sk.append(HG("net", x, 13.8, 2.55, (i - 1) * 6, 12))
        for z in (-1.4, 0.2):
            r = HG("net", -3.6, 13.8, z, -14)
            sk += [r, mirror_cube(r)]
        sk += [HG("creel", 2.9, 13.2, -1.0, 6), C("fishtail", [3.35, 12.4, -0.2], pivot=[4.0, 12.4, -0.1], rotation=[0, 0, 18])]
    elif k == "duck":                                   # a flared oilcloth skirt (the gull's strips, painted yellow)
        front = [("leaf_m", -3.0, 7), ("leaf_m", -1.5, -3), ("leaf_s", -0.2, 2), ("leaf_m", 1.0, -2), ("leaf_m", 2.0, 8)]
        for i, (p, x, rz) in enumerate(front):
            sk.append(HG(p, x, 13.7, -2.7 - 0.15 * (i % 2), rz, -14))
        for i, (p, x, rz) in enumerate((("leaf_m", -3.0, 5), ("leaf_m", -1.0, -2), ("leaf_m", 0.8, 3), ("leaf_m", 2.0, -5))):
            sk.append(HG(p, x, 13.7, 2.2 + 0.15 * (i % 2), rz, 14))
        for z in (-2.2, 0.0):
            sk.append(C("leaf_side", [-3.4, 8.7, z], pivot=[-3.15, 13.7, z + 1.25], rotation=[0, 0, -16]))
            sk.append(mirror_cube(sk[-1]))
    else:                                               # pumpkingull: a round skirt of pumpkin lobes
        n = 10
        import math
        for i in range(n):
            a = 2 * math.pi * (i + 0.5) / n
            x, z = 2.9 * math.sin(a), -2.3 * math.cos(a)
            w, h, d = H.PARTS["lobe"]["size"]
            ry = -math.degrees(a)
            sk.append(cube("lobe", [x - w / 2, 13.9 - h + L, z - d / 2], pivot=[x, 13.9 + L, z], rotation=[-14 * math.cos(a), ry, 14 * math.sin(a)]))
    bone("skirt", "body", [0, 13.7 + L, 0], sk)

    # ---- head
    head = [C("head", [-4, 20, -4]), C("hair_cap", [-4, 20, -4], inflate=0.75)]
    ear_r = C("ear", [-5.0, 21.7, -1.2])
    head += [ear_r, mirror_cube(ear_r)]
    bangs = {"pelican": (("bang_e", -5.0, -4), ("bang_b", -3.1, 3), ("bang_a", -1.4, -2), ("bang_c", 0.2, 3), ("bang_a", 1.7, -3), ("bang_b", 3.2, 5)),
             "duck": (("bang_c", -5.0, 0), ("bang_a", -3.1, 0), ("bang_a", -1.4, 0), ("bang_a", 0.2, 0), ("bang_a", 1.7, 0), ("bang_c", 3.2, 0)),
             "pumpkingull": (("bang_e", -5.0, -6), ("bang_a", -3.1, 5), ("bang_c", -1.4, -3), ("bang_a", 0.2, 4), ("bang_c", 1.7, -4), ("bang_b", 3.2, 7))}[k]
    for i, (p, x, rz) in enumerate(bangs):
        head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz))
    head.append(HG("frame", -4.9, 28, -5.0, -3))
    head.append(mirror_cube(head[-1]))
    if k != "duck":
        for x, z in ((-2.0, -0.6), (0.6, -1.8), (2.4, 0.2)):
            head.append(C("tuft", [x - 1, 28.2, z - 0.75], pivot=[x, 28.2, z], rotation=[-18, 0, -x * 8]))
    bone("head", "body", [0, 20 + L, 0], head)

    bone("eyelids", "head", [0, 23.5 + L, -3.8], [C("eyelids", [-3.25, 21.75, -3.9])])
    bone("mouth", "head", [0, 21 + L, -3.8], [C("mouth", [-0.875, 20.25, -3.9])])

    if k == "pelican":                                  # soft waves to the shoulders
        side = [HG(*s) for s in (("strand_m1", -6.1, 26.2, -3.3, -5, 0), ("strand_s2", -6.3, 25.4, -1.8, -7, 0),
                                 ("strand_m2", -6.2, 26.2, 0.6, -6, 3), ("strand_m1", -6.0, 26.2, 2.4, -8, 4))]
        names = ["strand_m1", "strand_m2", "strand_s1", "strand_m2"]
        back = [HG(names[i % 4], -4.8 + 0.96 * i, 26.8, 4.9 + 0.3 * (i % 3), (-4.8 + 0.96 * i) * 1.2, 5 + 2 * (i % 3)) for i in range(11)]
    elif k == "duck":                                   # a neat bob, the nape flipped up into a ducktail
        side = [HG(*s) for s in (("strand_s1", -5.9, 26.4, -3.3, -2, 0), ("strand_s2", -6.0, 26.4, -1.4, -2, 0),
                                 ("strand_s1", -6.0, 26.4, 0.6, -3, 2), ("strand_s2", -5.9, 26.4, 2.4, -3, 3))]
        back = [HG("strand_s1" if i % 2 else "strand_s2", -4.8 + 0.96 * i, 26.8, 4.9 + 0.15 * (i % 2), 0, 3) for i in range(11)]
        for x, rz in ((-2.2, 20), (-0.75, 6), (0.75, -6), (2.2, -20)):
            back.append(HG("flip", x - 0.75, 20.6, 5.0, rz, 150))
    else:                                               # pumpkingull: twin tails high at the back, tied with leaf bows
        side = [HG("strand_s1", -5.9, 26.2, -3.3, -6, 0),
                HG("strand_l1", -5.4, 27.6, 2.2, -24, 14), HG("strand_l2", -5.0, 27.4, 3.0, -16, 18),
                C("bow", [-6.2, 26.7, 2.0], pivot=[-5.2, 27.3, 2.25], rotation=[0, 20, 0])]
        back = [HG("strand_s1" if i % 2 else "strand_s2", -4.0 + 1.0 * i, 26.8, 4.9 + 0.2 * (i % 2), (-4.0 + i) * 1.5, 6) for i in range(9)]
    bone("hair_side_r", "head", [-4.7, 27 + L, 0], side, mirror=True)
    bone("hair_back", "head", [0, 27 + L, 4.5], back)
    if k == "pelican":                                  # the ahoge bone carries her shaggy nuchal crest
        bone("ahoge", "head", [0, 28.5 + L, -1], [HG("crest_f", x, 28.4, 3.6, rz, 66) for x, rz in ((-1.4, 14), (-0.5, 0), (0.4, -14))])
    else:
        bone("ahoge", "head", [0, 28.5 + L, -1], [
            C("ahoge", [-0.5, 28.5, -1.5]),
            C("ahoge", [-0.35, 29.8, -1.5], pivot=[0, 29.8, -1], rotation=[0, 0, -20]),
            C("ahoge_tip", [0.1, 31.0, -1.5], pivot=[0.5, 31.1, -1], rotation=[0, 0, -50]),
        ])

    # ---- arms
    arm = [C("arm_up", [-4.0, 16, -0.75])]
    if k == "pumpkingull":
        arm.append(C("puff", [-4.375, 17.2, -1.125]))
    bone("arm_r", "body", [-3.25, 19.5 + L, 0], arm, mirror=True)
    bone("forearm_r", "arm_r", [-3.25, 16 + L, 0], [
        C("forearm", [-4.0, 13, -0.75]), C("bracer", [-4.5, 13.6, -1.25]),
        HG("cuff_f", -4.15, 13.8, -1.45, 4, -6), HG("cuff_f", -3.25, 13.8, -1.45, -4, -6),
    ], mirror=True)
    bone("hand_r", "forearm_r", [-3.25, 13 + L, 0], [
        C("palm", [-4.0, 11.5, -0.5]), C("fingers", [-4.0, 10.5, -0.5]), C("thumb", [-2.5, 11.5, -0.25]),
    ], mirror=True)

    # ---- wings
    w = [C("wing_base", [-7, 10, 2.3])]
    rows = [(19.5, (-7.0, -5.0), ("cov_a", "cov_a")), (16.8, (-8.5, -6.5, -4.5), ("cov_a", "cov_b", "cov_a")),
            (14.1, (-9.5, -7.5, -5.5), ("cov_b", "cov_b", "cov_b")), (11.4, (-8.5, -6.5, -4.5), ("cov_c", "cov_c", "cov_c"))]
    if k == "duck":
        rows = rows[:3]                                 # short, rounded wings
    for r, (ytop, xs, ps) in enumerate(rows):
        for x, p in zip(xs, ps):
            w.append(C(p, [x, ytop - 3, 3.3 + 0.2 * r]))
    if k == "pelican":                                  # broad: long secondaries all along the arm
        secs = zip((-10.5, -9.0, -7.5, -6.0, -4.5, -3.0), (-10, -8, -6, -4, -2, 0))
    elif k == "duck":
        secs = zip((-8.5, -7.25, -6.0, -4.75, -3.5), (-8, -6, -4, -2, 0))
    else:
        secs = zip((-9.5, -8.25, -7, -5.75, -4.5), (-10, -7.5, -5, -2.5, 0))
    for i, (x, ang) in enumerate(secs):
        w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5 if k != "duck" else 13.5, 2.3 + 0.25 * (i % 2), ang))
    bone("wing_r", "body", [-2.5, 19 + L, 2.3], w, mirror=True)
    if k == "pelican":                                  # long fingered primaries
        pr = [HG("prim_o", x, 12.8, 2.8 + 0.25 * (i % 2), a)
              for i, (x, a) in enumerate(zip((-13.0, -11.5, -10.0, -8.5, -7.0, -5.5), (-38, -30, -22, -15, -8, -3)))]
    elif k == "duck":
        pr = [HG("prim_a" if i < 2 else "prim_b", x, 13.5, 2.8 + 0.25 * (i % 2), ang)
              for i, (x, ang) in enumerate(zip((-9.5, -8.2, -6.9, -5.6), (-18, -13, -8, -3)))]
    else:
        pr = [HG("prim_a" if i < 2 else "prim_b", x, 12.5, 2.8 + 0.25 * (i % 2), ang)
              for i, (x, ang) in enumerate(zip((-10.5, -9, -7.5, -6, -4.5), (-22, -16, -11, -6, -2)))]
    bone("wing_tip_r", "wing_r", [-8, 12.5 + L, 3.0], pr, mirror=True)

    # ---- tail
    tail = [C("tail_fluff", [-1.75, 12.2, 2.2])]
    if k == "duck":                                     # a short pointed tail and the drake's curl above it
        for i, (x, ang) in enumerate(zip((-2.6, -1.5, -0.5, 0.5, 1.5), (-14, -7, 0, 7, 14))):
            tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", x - 0.25, 12.7, 3.4 + 0.25 * (i % 2), ang, 20))
        tail += [HG("curl", -0.5, 13.4, 3.6, 0, 150), C("curl", [-0.5, 15.0, 4.6], pivot=[0, 15.2, 4.6], rotation=[-60, 0, 0])]
    else:
        for i, (x, ang) in enumerate(zip((-3.3, -2.0, -0.875, 0.25, 1.5), (-8, -4, 0, 4, 8))):
            tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", x, 12.7, 3.4 + 0.25 * (i % 2), ang, 6))
    bone("tail", "body", [0, 13.2 + L, 3], tail)

    # ---- legs
    cx = -1.25
    bone("leg_r", "root", [cx, 12 + L, 0], [C("thigh", [cx - 1, 9.5, -1]), C("fluff", [cx - 1.25, 8.5, -1.25])], mirror=True)
    shin = [cube("shin", [cx - .75, 2, -.75]), cube("ankle", [cx - 1, 1, -1])]
    if k == "duck":                                     # rubber boots
        shin += [cube("boot", [cx - 1, 1.0, -1]), cube("boot_top", [cx - 1.25, 4.25, -1.25])]
    bone("shin_r", "leg_r", [cx, 9 + L, 0], shin, mirror=True)
    foot = [cube("heel", [cx - 1, 0, -1])]
    for dx, spread in ((-1.5, 14), (-0.5, 0), (0.5, -14)):
        x = cx + dx
        foot += [cube("toe1", [x, 0, -3.5], pivot=[cx, .5, -1], rotation=[0, spread, 0]),
                 cube("toe2", [x, 0, -5.5], pivot=[cx, .5, -1], rotation=[0, spread, 0])]
    bone("foot_r", "shin_r", [cx, 1, 0], foot, mirror=True)
    return m


# ----------------------------------------------------------------------------- texture
YELLOW = ramp([rgb(170, 120, 10), rgb(220, 170, 20), rgb(246, 210, 50), rgb(254, 236, 120)])
SPECULUM = ramp([rgb(30, 30, 110), rgb(50, 60, 170), rgb(90, 110, 220)])
WICKER = ramp([rgb(90, 62, 30), rgb(140, 102, 54), rgb(190, 150, 90)])
FISH = ramp([rgb(80, 96, 110), rgb(140, 160, 176), rgb(206, 220, 230)])
WELLY = ramp([rgb(20, 50, 30), rgb(34, 80, 46), rgb(54, 112, 66), rgb(90, 150, 100)])
PUMPKIN = ramp([rgb(150, 66, 10), rgb(206, 100, 20), rgb(236, 138, 34), rgb(250, 176, 70)])


def paint(tex, pal, wings, kerchief):
    pt = H.Painter.__new__(H.Painter)
    pt.T = tex
    FEA = pal.FEA
    fea = lambda *spec, **kw: H.feather_fn(pal, *spec, **kw)

    # ---- pelican
    pt("crest_f", "all", fea(5, 4, 3))
    pt("prim_o", "all", fea(1, 0, 0))                      # black flight feathers
    pt("cowl", "all", lambda f, x, y, w, h: pick(kerchief, 0.35 + 0.4 * (y / h) + (noise(x, y, 61) - 0.5) * 0.12, x, y))

    def net(f, x, y, w, h):
        if f not in BROAD:
            return S.ROPE[1]
        if (x + y) % 4 == 0 or (x - y) % 4 == 0:
            return pick(S.ROPE, 0.5 + (noise(x, y, 62) - 0.5) * 0.3, x, y)
        if y >= h - 2 and x % 4 == 1:
            return pick(S.BRASS, 0.6, x, y)                # floats on the hem
        return CLEAR
    pt("net", "all", net)
    pt("creel", "all", lambda f, x, y, w, h: pick(WICKER, 0.35 + 0.35 * ((x + (y // 2) * 2) % 4 < 2) - 0.2 * (y == 0), x, y))
    pt("fishtail", "all", lambda f, x, y, w, h: CLEAR if (f in BROAD and y == 0 and x == w // 2) else pick(FISH, 0.3 + 0.5 * (y / h), x, y))

    # ---- duck
    pt("ring", "all", lambda f, x, y, w, h: rgb(250, 250, 250))
    def oil(base):
        def fn(f, x, y, w, h):
            if y >= h - 1 and f not in ("up", "down"):
                return YELLOW[0]
            return pick(YELLOW, base + (0.08 if (x + y) % 5 == 0 else 0) - (0.12 if f in ("east", "west") else 0) + (noise(x, y, 63) - 0.5) * 0.08, x, y)
        return fn
    pt("rcape", "all", oil(0.55))
    pt("hood_down", "all", oil(0.48))
    welly = lambda f, x, y, w, h: pick(WELLY, 0.5 + 0.2 * (f == "up") - 0.12 * (f in ("east", "west")) + (noise(x, y, 66) - 0.5) * 0.08, x, y)
    pt("boot", "all", welly)                               # green wellies
    pt("boot_top", "all", welly)
    pt("curl", "all", fea(1, 1, 0))
    pt("flip", "all", lambda f, x, y, w, h: pick(pal.HAIR, 0.35 + 0.35 * (y / h) + (noise(x, y, 64) - 0.5) * 0.1, x, y))
    if LOOK == "duck":
        for p in ("leaf_s", "leaf_m", "leaf_side"):
            pt(p, "all", oil(0.55))

        def speculum(base):                             # the duck's blue wing patch, edged in white
            def fn(f, x, y, w, h):
                t = y / max(1, h - 1)
                if f in BROAD and 0.55 <= t < 0.85:
                    return pick(SPECULUM, 0.4 + 0.4 * (t - 0.55) / 0.3, x, y)
                if f in BROAD and (0.50 <= t < 0.55 or 0.85 <= t < 0.91):
                    return rgb(248, 248, 248)
                return base(f, x, y, w, h)
            return fn
        for p in ("sec_a", "sec_b"):
            pt(p, "all", speculum(fea(*wings[p][:3])))

    # ---- pumpkingull
    pt("lobe", "all", lambda f, x, y, w, h: pick(PUMPKIN, 0.62 - 0.28 * (x == 0 or x == w - 1) - 0.25 * (y / h) + 0.15 * (f == "up")
                                                 + (noise(x, y, 65) - 0.5) * 0.08, x, y))
    LEAF = kerchief
    pt("bow", "all", lambda f, x, y, w, h: pick(LEAF, 0.6 - 0.3 * (abs(x - w // 2) < 1), x, y))
    pt("puff", "all", lambda f, x, y, w, h: pick(PUMPKIN, 0.6 - 0.25 * (x % 3 == 0) + 0.1 * (f == "up"), x, y))
    return tex
