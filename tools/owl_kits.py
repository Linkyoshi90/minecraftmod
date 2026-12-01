#!/usr/bin/env python3
"""Looks for the harpies on the owl's rig (gen_owl_harpy.py), so each one has a mesh of her own (2026-12-01).

The argentowlis, lechuza and stigowl used to be the owl's model in other colours. Each now picks a LOOK: the owl's
skeleton and animations with her own hair, headpiece, outfit, wings and legs. The owl herself keeps her own build_model.

    import gen_owl_harpy as Ow, owl_kits as OK
    OK.LOOK = "lechuza"
    OK.declare()                                         # instead of Ow.declare_parts()
    def paint(v=None): ...; return OK.paint(Ow.paint(...), v)
    H.run(NAME, paint, OK.build_model, Ow.animations, ...)
"""
import math

import harpy_lib as H
import gen_owl_harpy as Ow
from harpy_lib import cube, hang, mirror_cube, pick, noise, rgb, ramp, CLEAR, BROAD

LOOK = None              # argentowlis | lechuza | stigowl

EXTRA = {
    "argentowlis": [("big_tuft", 3, 6, 1.5), ("shag", 1.5, 5, .5), ("fskirt", 1.5, 6.5, .5), ("prim_o", 2, 13, .5),
                    ("trousers", 2.75, 5, 2.75)],
    "lechuza": [("brim", 10.5, .5, 10.5), ("hat1", 6.5, 3, 6.5), ("hat2", 4.5, 3, 4.5), ("hat3", 2.75, 3, 2.75), ("hat4", 1.25, 2.5, 1.25),
                ("hatband", 6.75, .75, 6.75), ("rag", 2, 10, .5), ("rag_side", .5, 10, 2.5), ("shawl", 6.5, 4, .25)],
    "stigowl": [("hood", 9.5, 9.5, 9.5), ("hood_tail", 4, 6, .5), ("cape", 7, 13, .25), ("clasp", 1.25, 1.25, .25),
                ("lantern", 1.5, 2, 1.5), ("lantern_top", 1, .5, 1), ("lantern_ring", .25, 1, .25)],
}
DROP = {
    "argentowlis": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "mantle", "eartuft", "prim_a", "prim_b", "bang_d", "bang_e",
                    "strand_s1", "strand_s2", "hfeather", "ahoge", "ahoge_tip", "tuft"},
    "lechuza": {"leaf_s", "leaf_m", "leaf_l", "leaf_side", "tassel", "eartuft", "strand_m2", "bang_d", "bang_e",
                "strand_s1", "strand_s2", "hfeather", "ahoge", "ahoge_tip", "tuft"},
    "stigowl": {"mantle", "strand_l1", "strand_l2", "strand_m2", "bang_d", "bang_e", "strand_s1", "strand_s2", "hfeather", "ahoge",
                "ahoge_tip", "tuft"},
}


def declare():
    Ow.declare_parts()
    for args in EXTRA[LOOK]:
        H.part(*args)
    for p in DROP[LOOK]:
        H.PARTS.pop(p, None)


C, HG, L = Ow.C, Ow.HG, Ow.L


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


def build_model():
    k = LOOK
    m = H.Model(Ow.NAME)
    bone = m.bone
    bone("root", None, [0, 0, 0])

    body = [
        C("hips", [-2.5, 12, -1.75]), C("midriff", [-1.75, 13.25, -1.25]), C("chest", [-2.5, 16, -1.625]),
        C("collar", [-1.75, 19, -1.375]), C("sash", [-2.75, 12.6, -2.0]), C("back_cover", [-1.75, 15.5, 1.625]),
        C("pendant", [-0.5, 16.8, -2.6]), C("cord", [-1.5, 18.2, -2.45]), HG("charm", 2.2, 12.6, -2.15, 4, 0),
    ]
    if k == "lechuza":
        body.append(C("mantle", [-3.25, 17.4, -2.25]))
    bust = C("bust", [-2.25, 16.9, -2.375])
    body += [bust, mirror_cube(bust)]
    for i, x in enumerate((-2.5, -1.5, -0.5, 0.5, 1.5)):
        body.append(HG("trim", x, 17.5, -2.4, 6 if i % 2 else -6))
    if k == "argentowlis":                              # a shaggy capelet of long feathers, two layers
        for layer, (yt, rxk) in enumerate(((20.6, 30), (19.2, 22))):
            for i in range(5):
                x = -3.0 + 1.25 * i
                body.append(HG("shag", x, yt, -2.4 - 0.2 * layer, (i - 2) * 6, -rxk))
                body.append(HG("shag", x, yt, 2.0 + 0.2 * layer, (i - 2) * 6, rxk))
            for z in (-1.4, 0.4):
                r = HG("shag", -3.9 - 0.3 * layer, yt, z, -30)
                body += [r, mirror_cube(r)]
    elif k == "lechuza":
        body.append(C("shawl", [-3.25, 15.4, 2.3], pivot=[0, 19.4, 2.4], rotation=[8, 0, 0]))
    elif k == "stigowl":
        body += [C("cape", [-3.5, 7.0, 2.4], pivot=[0, 20.0, 2.5], rotation=[7, 0, 0]),
                 C("clasp", [-0.625, 18.6, -2.75]),
                 HG("lantern_ring", 2.75, 12.6, -0.75, 0, 0), C("lantern_top", [2.375, 11.1, -1.25]), C("lantern", [2.125, 9.1, -1.5])]
    bone("body", "root", [0, 12 + L, 0], body)

    sk = []
    if k == "argentowlis":                              # a skirt of long feathers
        for i in range(6):
            x = -3.2 + 1.2 * i
            sk.append(HG("fskirt", x, 13.8, -2.75 - 0.12 * (i % 2), (i - 2.5) * 5, -10))
            sk.append(HG("fskirt", x, 13.8, 2.25 + 0.12 * (i % 2), (i - 2.5) * 5, 10))
        for z in (-1.4, 0.6):
            r = HG("fskirt", -3.9, 13.8, z, -22)
            sk += [r, mirror_cube(r)]
    elif k == "lechuza":                                # a long tattered witch's robe
        sk += panels("rag", "rag_side", flare=7)
    else:
        front = [("leaf_l", -3.0, 4), ("leaf_m", -1.5, -3), ("leaf_l", -0.2, 2), ("leaf_m", 1.0, -2), ("leaf_l", 2.0, 5)]
        for i, (p, x, rz) in enumerate(front):
            sk.append(HG(p, x, 13.7, -2.7 - 0.15 * (i % 2), rz, -8))
        for i, (p, x, rz) in enumerate((("leaf_l", -3.0, 3), ("leaf_m", -1.0, -2), ("leaf_l", 0.8, 3), ("leaf_m", 2.0, -3))):
            sk.append(HG(p, x, 13.7, 2.2 + 0.15 * (i % 2), rz, 8))
        for z in (-2.2, 0.0):
            sk.append(C("leaf_side", [-3.4, 8.2, z], pivot=[-3.15, 13.7, z + 1.25], rotation=[0, 0, -9]))
            sk.append(mirror_cube(sk[-1]))
        sk.append(HG("tassel", -2.7, 13.4, -3.1, -3, -4))
    bone("skirt", "body", [0, 13.7 + L, 0], sk)

    head = [C("head", [-4, 20, -4]), C("hair_cap", [-4, 20, -4], inflate=0.75)]
    ear_r = C("ear", [-5.0, 21.7, -1.2])
    head += [ear_r, mirror_cube(ear_r)]
    wild = 1.8 if k == "argentowlis" else 1.0
    for i, (p, x, rz) in enumerate((("bang_b", -4.6, -5), ("bang_a", -3.0, 4), ("bang_c", -1.6, -3), ("bang_a", -0.1, 5),
                                    ("bang_c", 1.4, -4), ("bang_b", 3.0, 6))):
        head.append(HG(p, x, 28.4, -5.35 + 0.1 * (i % 2), rz * wild))
    head.append(HG("frame", -4.9, 28, -5.0, -4))
    head.append(mirror_cube(head[-1]))
    if k == "stigowl":                                  # her ear tufts poke through the hood (its own bone, below)
        tuft_r = C("eartuft", [-3.6, 27.6, -1.6], pivot=[-2.6, 27.6, -1.0], rotation=[-14, 0, -12])
        head += [tuft_r, mirror_cube(tuft_r)]
    elif k == "argentowlis":                            # huge shaggy tufts, two each side
        for rz, dz in ((-34, 0.0), (-52, 1.2)):
            t = C("big_tuft", [-5.0, 27.2, -2.6 + dz], pivot=[-3.5, 27.2, -1.85 + dz], rotation=[-12, 0, rz])
            head += [t, mirror_cube(t)]
    bone("head", "body", [0, 20 + L, 0], head)
    if k == "stigowl":                                  # a deep hood: a bone of its own, so the face tools never take it for her head
        bone("hair_hood", "head", [0, 20 + L, 0], [C("hood", [-4.75, 20.4, -4.3])])

    bone("eyelids", "head", [0, 23.5 + L, -3.8], [C("eyelids", [-3.25, 21.75, -3.9])])
    bone("mouth", "head", [0, 21 + L, -3.8], [C("mouth", [-0.875, 20.25, -3.9])])

    if k == "argentowlis":                              # a wild mane
        side = [HG(*s) for s in (("strand_m1", -6.2, 26.4, -3.2, -14, 0), ("strand_m2", -6.5, 26.0, -1.4, -18, 2),
                                 ("strand_l1", -6.4, 26.4, 0.6, -16, 4), ("strand_l2", -6.2, 26.4, 2.4, -20, 6))]
        names = ["strand_l1", "strand_m1", "strand_l2", "strand_m2"]
        back = [HG(names[i % 4], -5.4 + 0.9 * i, 27.0, 4.8 + 0.3 * (i % 3), (-5.4 + 0.9 * i) * 4.0, 10 + 3 * (i % 3)) for i in range(13)]
    elif k == "lechuza":                                # long, straight, a witch's
        side = [HG(*s) for s in (("strand_m1", -6.0, 26.2, -3.3, -2, 0), ("strand_l1", -6.1, 26.4, -1.5, -3, 0),
                                 ("strand_l2", -6.0, 26.4, 0.5, -3, 2), ("strand_l1", -5.9, 26.4, 2.3, -4, 3))]
        back = [HG("strand_l1" if i % 2 else "strand_l2", -5.0 + 0.95 * i, 27.0, 4.9 + 0.2 * (i % 2), (-5.0 + 0.95 * i) * 0.6, 4 + i % 2)
                for i in range(11)]
    else:                                               # stigowl: two locks out of the hood, the hood's tail behind
        side = [HG("strand_m1", -5.9, 24.0, -4.0, -2, -4)]
        back = [C("hood_tail", [-2.0, 23.6, 5.2], pivot=[0, 29.6, 5.4], rotation=[6, 0, 0])]
    bone("hair_side_r", "head", [-4.7, 27 + L, 0], side, mirror=True)
    bone("hair_back", "head", [0, 27 + L, 4.5], back)

    if k == "lechuza":                                  # a tall crooked witch's hat
        bone("hair_crest", "head", [0, 28 + L, 0], [
            C("brim", [-5.25, 28.6, -5.25], pivot=[0, 28.85, 0], rotation=[-6, 0, 0]),
            C("hatband", [-3.375, 28.95, -3.375], pivot=[0, 28.85, 0], rotation=[-6, 0, 0]),
            C("hat1", [-3.25, 29.0, -3.25], pivot=[0, 28.85, 0], rotation=[-6, 0, 0]),
            C("hat2", [-2.25, 31.6, -1.9], pivot=[0, 31.8, 0.3], rotation=[-14, 0, 4]),
            C("hat3", [-1.375, 34.0, -0.6], pivot=[0, 34.2, 0.8], rotation=[-26, 0, 8]),
            C("hat4", [-0.625, 35.8, 1.0], pivot=[0, 36.0, 1.6], rotation=[-48, 0, 14]),
        ])

    bone("arm_r", "body", [-3.25, 19.5 + L, 0], [C("arm_up", [-4.0, 16, -0.75])], mirror=True)
    bone("forearm_r", "arm_r", [-3.25, 16 + L, 0], [
        C("forearm", [-4.0, 13, -0.75]), C("bracer", [-4.5, 13.6, -1.25]),
        HG("cuff_f", -4.15, 13.8, -1.45, 4, -6), HG("cuff_f", -3.25, 13.8, -1.45, -4, -6),
    ], mirror=True)
    bone("hand_r", "forearm_r", [-3.25, 13 + L, 0], [
        C("palm", [-4.0, 11.5, -0.5]), C("fingers", [-4.0, 10.5, -0.5]), C("thumb", [-2.5, 11.5, -0.25]),
    ], mirror=True)

    w = [C("wing_base", [-7, 10, 2.3])]
    rows = [(19.5, (-7.5, -5.5), ("cov_a", "cov_a")), (16.8, (-9.0, -7.0, -5.0), ("cov_a", "cov_b", "cov_a")),
            (14.1, (-10.0, -8.0, -6.0), ("cov_b", "cov_b", "cov_b")), (11.4, (-9.0, -7.0, -5.0), ("cov_c", "cov_c", "cov_c"))]
    for r, (ytop, xs, ps) in enumerate(rows):
        for x, p in zip(xs, ps):
            w.append(C(p, [x, ytop - 3, 3.3 + 0.2 * r]))
    for i, (x, ang) in enumerate(zip((-10.0, -8.6, -7.2, -5.8, -4.4), (-9, -6.5, -4, -2, 0))):
        w.append(HG("sec_a" if i % 2 == 0 else "sec_b", x, 12.5, 2.3 + 0.25 * (i % 2), ang))
    if k == "argentowlis":                              # great fingered wings
        pr = [HG("prim_o", x, 12.8, 2.8 + 0.25 * (i % 2), a)
              for i, (x, a) in enumerate(zip((-13.0, -11.5, -10.0, -8.5, -7.0, -5.5), (-36, -28, -21, -14, -8, -3)))]
    else:
        pr = [HG("prim_a" if i % 2 == 0 else "prim_b", x, 12.5, 2.8 + 0.25 * (i % 2), ang)
              for i, (x, ang) in enumerate(zip((-10.8, -9.3, -7.8, -6.3, -4.8), (-15, -11, -8, -5, -2)))]
    bone("wing_r", "body", [-2.5, 19 + L, 2.3], w, mirror=True)
    bone("wing_tip_r", "wing_r", [-8, 12.5 + L, 3.0], pr, mirror=True)

    tail = [C("tail_fluff", [-1.75, 12.2, 2.2])]
    for i, (x, ang) in enumerate(zip((-3.3, -2.0, -0.875, 0.25, 1.5), (-12, -6, 0, 6, 12))):
        tail.append(HG("tail_f" if i % 2 == 0 else "tail_g", x, 12.7, 3.4 + 0.25 * (i % 2), ang, 8))
    bone("tail", "body", [0, 13.2 + L, 3], tail)

    cx = -1.25
    bone("leg_r", "root", [cx, 12 + L, 0], [C("thigh", [cx - 1, 9.5, -1]), C("fluff", [cx - 1.25, 8.5, -1.25])], mirror=True)
    shin = [cube("shin", [cx - 1, 1.5, -1]), cube("ankle", [cx - 1, 1, -1])]
    if k == "argentowlis":
        shin.append(cube("trousers", [cx - 1.375, 4.6, -1.375]))
    bone("shin_r", "leg_r", [cx, 9 + L, 0], shin, mirror=True)
    foot = [cube("heel", [cx - 1, 0, -1])]
    for dx in (-2.0, -0.5, 1.0):
        x = cx + dx
        foot += [cube("toe1", [x, 0, -3.5]), cube("talon", [x, 0, -5.5], pivot=[x + .5, .5, -3.5], rotation=[28, 0, 0])]
    foot += [cube("htoe", [cx - .5, 0, 1]), cube("htalon", [cx - .5, 0, 2.5], pivot=[cx, .5, 2.5], rotation=[-26, 0, 0])]
    bone("foot_r", "shin_r", [cx, 1, 0], foot, mirror=True)
    return m


# ----------------------------------------------------------------------------- texture
HAT = ramp([rgb(14, 10, 18), rgb(26, 20, 32), rgb(42, 34, 50), rgb(64, 54, 74)])
SILVER = ramp([rgb(90, 96, 112), rgb(150, 158, 178), rgb(210, 216, 232), rgb(240, 244, 252)])
BRASS = ramp([rgb(110, 80, 30), rgb(170, 130, 50), rgb(220, 180, 80)])
FLAME = ramp([rgb(220, 120, 30), rgb(250, 180, 60), rgb(255, 230, 140)])


def paint(tex, v):
    pt = H.Painter.__new__(H.Painter)
    pt.T = tex
    pal, MOSS = v["pal"], v["moss"]
    FEA = pal.FEA
    fea = lambda *spec, **kw: H.feather_fn(pal, *spec, **kw)

    def barred(f, x, y, w, h, base):
        t = base + (0.22 if (y + x // 3) % 5 == 0 else 0) + (noise(x, y, 81) - 0.5) * 0.12
        return pick(FEA, t, x, y)

    # ---- argentowlis
    pt("big_tuft", "all", lambda f, x, y, w, h: CLEAR if (f in BROAD + ("east", "west") and y < 3 and (x + y) % 2 == 0)
       else barred(f, x, h - 1 - y, w, h, 0.3 + 0.3 * (1 - y / h)))
    sh = fea(1, 2, 4)
    pt("shag", "all", lambda f, x, y, w, h: sh(f, x, y, w, h) if not (f in BROAD and y % 4 == 0 and (x + y) % 3 == 0) else pick(FEA, 0.75, x, y))
    pt("fskirt", "all", fea(1, 2, 3))
    pt("prim_o", "all", fea(1, 2, 3))
    pt("trousers", "all", lambda f, x, y, w, h: CLEAR if (f not in ("up", "down") and y >= h - 2 and noise(x, y, 82) > 0.45)
       else barred(f, x, y, w, h, 0.45))

    # ---- lechuza
    def hat(f, x, y, w, h):
        return pick(HAT, 0.45 + 0.2 * (f == "up") + (noise(x, y, 83) - 0.5) * 0.2 + (0.15 if (x + y) % 9 == 0 else 0), x, y)
    for p in ("brim", "hat1", "hat2", "hat3", "hat4"):
        pt(p, "all", hat)
    pt("hatband", "all", lambda f, x, y, w, h: CLEAR if f in ("up", "down") else (BRASS[2] if f == "north" and abs(x - w // 2) < 2 else pick(MOSS, 0.35, x, y)))

    def rag(f, x, y, w, h):
        if f in ("up", "down"):
            return pick(HAT, 0.4, x, y)
        r = h - 1 - y
        if r < 6 and noise(x // 2, 0, 84 + w) * 6 > r + 1:
            return CLEAR                                   # a tattered hem
        return pick(HAT, 0.35 + 0.25 * (y / h) + (0.12 if x % 4 == 0 else 0) + (noise(x, y, 85) - 0.5) * 0.12, x, y)
    pt("rag", "all", rag)
    pt("rag_side", "all", rag)

    def shawl(f, x, y, w, h):
        if f not in BROAD:
            return MOSS[1]
        if abs(x + 0.5 - w / 2) > (w / 2) * (1 - y / h) + 1:
            return CLEAR                                   # a triangle, point down
        if y < 2:
            return MOSS[3]
        return pick(MOSS, 0.45 + 0.25 * ((x + y) % 4 == 0) + (noise(x, y, 86) - 0.5) * 0.1, x, y)
    pt("shawl", "all", shawl)

    # ---- stigowl
    def hood(f, x, y, w, h):
        if f == "north":
            if 6 <= x < w - 6 and y >= 5:
                return CLEAR                               # her face shows through a deep opening
            if x in (5, w - 6) and y >= 4 or (y == 4 and 5 <= x < w - 5):
                return SILVER[2]                           # a silver edge round the opening
            return pick(MOSS, 0.5 + (noise(x, y, 87) - 0.5) * 0.1, x, y)
        if f == "down":
            return CLEAR
        if f == "up" and 2 <= x < w - 2 and 2 <= y < h - 2 and abs(x - w / 2 + 0.5) > 2.5 and y < h // 2:
            return CLEAR                                   # slits where the ear tufts come through
        return pick(MOSS, 0.4 + 0.2 * ((x + y // 3) % 7 == 0) + (noise(x, y, 88) - 0.5) * 0.12 - (0.08 if f == "south" else 0), x, y)
    pt("hood", "all", hood)
    pt("hood_tail", "all", lambda f, x, y, w, h: CLEAR if (f in BROAD and y >= h - 3 and abs(x + 0.5 - w / 2) > (h - y) * 0.7)
       else pick(MOSS, 0.4 + (noise(x, y, 89) - 0.5) * 0.12, x, y))

    def cape(f, x, y, w, h):
        if f not in BROAD:
            return MOSS[1]
        if y >= h - 2:
            return SILVER[1] if x % 2 else CLEAR
        bar = (y + x // 4) % 6 == 0                        # silver-blue barring
        return SILVER[1] if bar and f == "south" else pick(MOSS, 0.4 + (noise(x, y, 90) - 0.5) * 0.12 - 0.1 * (y / h), x, y)
    pt("cape", "all", cape)
    pt("clasp", "all", lambda f, x, y, w, h: SILVER[3] if (x + y) % 2 == 0 else SILVER[2])
    pt("lantern", "all", lambda f, x, y, w, h: BRASS[1] if (x in (0, w - 1) or y in (0, h - 1)) else
       (pick(FLAME, 0.4 + 0.4 * (y < h // 2), x, y) if f not in ("up", "down") else BRASS[0]))
    pt("lantern_top", "all", lambda f, x, y, w, h: BRASS[2] if f == "up" else BRASS[1])
    pt("lantern_ring", "all", lambda f, x, y, w, h: BRASS[2])
    return tex
