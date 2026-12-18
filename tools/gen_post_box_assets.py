#!/usr/bin/env python3
"""Post box, forever scout pack, comeback letter and induced lactation pill (2026-12-18): the post box's painted block
(a red pillar box with a slot), the three item textures, models, recipes, loot, pickaxe tag and lang.

    uv run --no-project --with pillow python tools/gen_post_box_assets.py
"""
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_realm_assets import ASSETS, DATA, RES, dump  # noqa: E402
from gen_milk_assets import add_lang  # noqa: E402

TEX = os.path.join(ASSETS, "textures")

RED, RED_D, RED_L, BLACK, GOLD = (178, 34, 34), (122, 20, 22), (214, 66, 58), (34, 22, 22), (232, 190, 72)


def px(img, pts, c):
    for x, y in pts:
        img.putpixel((x, y), c + (255,))


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img.putpixel((x, y), c + (255,))


def post_box_textures():
    side = Image.new("RGBA", (16, 16))
    rect(side, 0, 0, 15, 15, RED)
    for x in range(16):                      # shading: lit left, dark right, a band top and bottom
        for y in range(16):
            if x == 0 or y == 0:
                side.putpixel((x, y), RED_L + (255,))
            if x == 15 or y == 15:
                side.putpixel((x, y), RED_D + (255,))
    rect(side, 1, 2, 14, 2, RED_D)
    rect(side, 1, 13, 14, 13, RED_D)
    front = side.copy()
    rect(front, 3, 5, 12, 6, BLACK)           # the letter slot
    rect(front, 3, 7, 12, 7, RED_D)
    rect(front, 5, 9, 10, 11, GOLD)           # a little brass plate
    rect(front, 6, 10, 9, 10, (180, 140, 40))
    top = Image.new("RGBA", (16, 16))
    rect(top, 0, 0, 15, 15, RED_D)
    rect(top, 1, 1, 14, 14, RED)
    rect(top, 3, 3, 12, 12, RED_L)
    os.makedirs(os.path.join(TEX, "block"), exist_ok=True)
    side.save(os.path.join(TEX, "block", "post_box_side.png"))
    front.save(os.path.join(TEX, "block", "post_box_front.png"))
    top.save(os.path.join(TEX, "block", "post_box_top.png"))


def recolour(src, dst, mapping):
    img = Image.open(src).convert("RGBA")
    out = img.copy()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = img.getpixel((x, y))
            if a:
                out.putpixel((x, y), mapping(r, g, b) + (a,))
    out.save(dst)


def item_textures():
    item = os.path.join(TEX, "item")
    # the forever scout pack: the scout's pack, dyed a deep blue with gold where it was light
    def blue(r, g, b):
        v = (r + g + b) / 3
        if v > 170:
            return GOLD
        return (int(v * 0.35), int(v * 0.5), int(min(255, v * 1.15 + 20)))
    recolour(os.path.join(item, "scout_pack.png"), os.path.join(item, "forever_scout_pack.png"), blue)
    # the comeback letter: the love letter, cream paper with a blue seal instead of red
    def letter(r, g, b):
        if r > g + 40 and r > b + 40:        # the red seal / heart
            return (60, 96, 196)
        v = (r + g + b) / 3
        return (min(255, int(v * 1.02 + 6)), min(255, int(v * 0.97 + 4)), int(v * 0.82))
    recolour(os.path.join(item, "love_letter.png"), os.path.join(item, "comeback_letter.png"), letter)
    # the pill: a fat two-toned capsule, pink and white, lying diagonally, outlined and shaded
    pill = Image.new("RGBA", (16, 16))
    (ax, ay), (bx, by) = (4.0, 11.5), (11.5, 4.0)
    dx, dy = bx - ax, by - ay
    ln = (dx * dx + dy * dy) ** 0.5
    for y in range(16):
        for x in range(16):
            px_, py_ = x + 0.5, y + 0.5
            t = max(0.0, min(1.0, ((px_ - ax) * dx + (py_ - ay) * dy) / (ln * ln)))
            qx, qy = ax + t * dx, ay + t * dy
            d = ((px_ - qx) ** 2 + (py_ - qy) ** 2) ** 0.5
            side = ((px_ - ax) * dy - (py_ - ay) * dx) / ln          # >0 below-right: shadow
            if d <= 2.6:
                pinkish = t < 0.5
                base = (236, 112, 164) if pinkish else (246, 242, 236)
                dark = (184, 70, 120) if pinkish else (190, 184, 178)
                lite = (255, 182, 212) if pinkish else (255, 255, 255)
                c = dark if side > 1.0 else lite if side < -1.2 else base
                if abs(t - 0.5) * ln < 0.5:
                    c = (150, 60, 100)                               # the seam
                pill.putpixel((x, y), c + (255,))
            elif d <= 3.4:
                pill.putpixel((x, y), (70, 36, 54, 255))
    pill.save(os.path.join(item, "induced_lactation_pill.png"))


def add_to_tag(path, value):
    with open(path, encoding="utf-8") as fh:
        tag = json.load(fh)
    if value not in tag["values"]:
        tag["values"].append(value)
        dump(path, tag)


def main():
    post_box_textures()
    item_textures()
    m = os.path.join(ASSETS, "models")
    dump(os.path.join(m, "block", "post_box.json"), {
        "parent": "minecraft:block/orientable",
        "textures": {"front": "harmontide:block/post_box_front", "side": "harmontide:block/post_box_side", "top": "harmontide:block/post_box_top"}})
    dump(os.path.join(ASSETS, "blockstates", "post_box.json"), {"variants": {
        f"facing={d}": ({"model": "harmontide:block/post_box", "y": y} if y else {"model": "harmontide:block/post_box"})
        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    dump(os.path.join(m, "item", "post_box.json"), {"parent": "harmontide:block/post_box"})
    for name in ("forever_scout_pack", "comeback_letter", "induced_lactation_pill"):
        dump(os.path.join(m, "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "harmontide:item/" + name}})
    dump(os.path.join(DATA, "loot_table", "blocks", "post_box.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
        "entries": [{"type": "minecraft:item", "name": "harmontide:post_box"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    add_to_tag(os.path.join(RES, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json"), "harmontide:post_box")
    dump(os.path.join(DATA, "recipe", "post_box.json"), {
        "type": "minecraft:crafting_shaped", "category": "decorations",
        "pattern": ["III", "RCR", "III"],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "R": {"item": "minecraft:red_dye"}, "C": {"tag": "c:chests"}},
        "result": {"id": "harmontide:post_box", "count": 1}})
    dump(os.path.join(DATA, "recipe", "forever_scout_pack.json"), {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "harmontide:scout_pack"}, {"item": "minecraft:compass"}, {"item": "minecraft:paper"}, {"item": "minecraft:gold_ingot"}],
        "result": {"id": "harmontide:forever_scout_pack", "count": 1}})
    dump(os.path.join(DATA, "recipe", "induced_lactation_pill.json"), {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:milk_bucket"}, {"item": "minecraft:sugar"}, {"item": "minecraft:glow_berries"}, {"item": "minecraft:golden_carrot"}],
        "result": {"id": "harmontide:induced_lactation_pill", "count": 4}})
    add_lang({
        "block.harmontide.post_box": "Post Box",
        "item.harmontide.forever_scout_pack": "Forever Scout Pack",
        "item.harmontide.forever_scout_pack.hint": "Give it to a friend and she leaves for good, posting home what she finds",
        "item.harmontide.comeback_letter": "Comeback Letter",
        "item.harmontide.comeback_letter.to": "To %s",
        "item.harmontide.comeback_letter.hint": "Leave it in a post box for a day and she comes home",
        "item.harmontide.induced_lactation_pill": "Induced Lactation Pill",
        "item.harmontide.induced_lactation_pill.hint": "Any grown mob gives milk for three days",
        "message.harmontide.wanderer_left": "%s shoulders the pack and sets off for good. She'll post home what she finds.",
        "message.harmontide.wanderer_refused": "%s doesn't know you well enough to leave on your word",
        "message.harmontide.wanderer_posted": "A parcel from %s arrived in your post box",
        "message.harmontide.wanderer_back": "%s read your letter and came home!",
        "message.harmontide.mimic_sorry": "<%s> I-I'm so sorry! I didn't mean to scare you! Here, take this, please don't hurt me!",
        "message.harmontide.respawn_waiting": "%s fell at %s, %s, %s, but she'll wake again at your bed",
        "message.harmontide.respawned": "%s is back at your bed",
        "message.harmontide.pill_taken": "%s will give milk for a while",
        "farm_milk.harmontide.animal": "Animal",
        "harmontide.configuration.friendsRespawn": "Friends Respawn at Your Bed",
    })


if __name__ == "__main__":
    main()
