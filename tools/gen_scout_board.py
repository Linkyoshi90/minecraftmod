#!/usr/bin/env python3
"""The scout board's places (2026-12-19, entity/ScoutBoard): reads the fail percentages from scout_board.xlsx (the yellow column on
each tab, and the two settings on "Read me") and writes data/harmontide/scout_board/destinations.json. Edit the sheet, rerun this.

    uv run --no-project --with openpyxl python tools/gen_scout_board.py
"""
import json
import os

from openpyxl import load_workbook

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHEET = os.path.join(REPO, "scout_board.xlsx")
OUT = os.path.join(REPO, "src", "main", "resources", "data", "harmontide", "scout_board", "destinations.json")

# pool name on the Biomes tab -> the biome whose finds stand for it (Scouting.LANDS picks the pool by the biome's name)
BIOMES = {
    "Plains (fallback)": "minecraft:plains", "Forest": "minecraft:forest", "Cherry & meadow": "minecraft:cherry_grove",
    "River & beach": "minecraft:river", "Savanna": "minecraft:savanna", "Taiga": "minecraft:taiga", "Desert": "minecraft:desert",
    "Hills": "minecraft:windswept_hills", "Mushroom": "minecraft:mushroom_fields", "Swamp": "minecraft:swamp", "Jungle": "minecraft:jungle",
    "Dark forest": "minecraft:dark_forest", "Badlands": "minecraft:badlands", "Snow & ice": "minecraft:snowy_plains", "Ocean": "minecraft:ocean",
    "Lush caves": "minecraft:lush_caves", "Dripstone": "minecraft:dripstone_caves", "Deep dark": "minecraft:deep_dark",
    "Nether": "minecraft:nether_wastes", "Nether forests": "minecraft:crimson_forest", "The End": "minecraft:the_end",
}

V = "minecraft:chests/"
VANILLA = {
    "Village (plains/desert/savanna/snowy/taiga house)": [V + "village/village_" + b + "_house" for b in ("plains", "desert", "savanna", "snowy", "taiga")],
    "Village workshops": [V + "village/village_" + w for w in ("weaponsmith", "toolsmith", "armorer", "cartographer", "mason", "fisher", "fletcher",
                                                             "butcher", "tannery", "shepherd", "temple")],
    "Igloo": [V + "igloo_chest"], "Ruined portal": [V + "ruined_portal"], "Shipwreck (map)": [V + "shipwreck_map"],
    "Shipwreck (supplies)": [V + "shipwreck_supply"], "Shipwreck (treasure)": [V + "shipwreck_treasure"], "Buried treasure": [V + "buried_treasure"],
    "Ocean ruins (small)": [V + "underwater_ruin_small"], "Ocean ruins (big)": [V + "underwater_ruin_big"], "Desert pyramid": [V + "desert_pyramid"],
    "Jungle temple": [V + "jungle_temple"], "Pillager outpost": [V + "pillager_outpost"], "Dungeon (spawner room)": [V + "simple_dungeon"],
    "Mineshaft": [V + "abandoned_mineshaft"], "Stronghold (corridor/crossing)": [V + "stronghold_corridor", V + "stronghold_crossing"],
    "Stronghold library": [V + "stronghold_library"], "Woodland mansion": [V + "woodland_mansion"],
    "Trial chambers (supplies)": [V + "trial_chambers/" + t for t in ("supply", "corridor", "entrance", "intersection_barrel")],
    "Trial chambers (vault rewards)": [V + "trial_chambers/reward", V + "trial_chambers/intersection"],
    "Ancient city": [V + "ancient_city", V + "ancient_city_ice_box"], "Nether fortress": [V + "nether_bridge"],
    "Bastion (bridge)": [V + "bastion_bridge"], "Bastion (hoglin stable)": [V + "bastion_hoglin_stable"], "Bastion (other)": [V + "bastion_other"],
    "Bastion treasure room": [V + "bastion_treasure"], "End city": [V + "end_city_treasure"],
}

H = "harmontide:chests/"
HARMONTIDE = {
    "Wayside inn": [H + "wayside_inn"], "Centaur camp": [H + "centaur_camp"], "Oasis": [H + "oasis"], "Order chapel": [H + "order_chapel"],
    "Graveyard": [H + "graveyard"], "Merfolk grotto": [H + "merfolk_grotto"], "Labyrinth": [H + "labyrinth"], "Sky island": [H + "sky_island"],
    "Realm shrine": [H + "realm_shrine"], "Realm manor": [H + "realm_manor"], "Demon spire (library)": [H + "demon_spire_library"],
    "Demon spire (treasury)": [H + "demon_spire_treasury"], "Dragon lair": [H + "dragon_lair"],
}


def slug(name):
    out = "".join(c if c.isalnum() else "_" for c in name.lower())
    while "__" in out:
        out = out.replace("__", "_")
    return out.strip("_")


def rows(ws, fail_header="Fail %"):
    head = [c.value for c in ws[1]]
    col = head.index(fail_header)
    for r in ws.iter_rows(min_row=2, values_only=True):
        if r[0] and isinstance(r[col], (int, float)):
            yield r[0], float(r[col])


def main():
    wb = load_workbook(SHEET, data_only=True)
    readme = wb["Read me"]
    settings = {readme.cell(r, 1).value: readme.cell(r, 2).value for r in range(1, readme.max_row + 1)}
    out = {"friendship_bonus": float(settings.get("Friendship bonus at 100 friendship", 0.25)),
           "modded_fail": float(settings.get("Default fail % for other mods' structures", 0.30)), "destinations": []}
    for tab, group, table in (("Biomes", "biomes", BIOMES), ("Vanilla structures", "vanilla", VANILLA), ("Harmontide structures", "harmontide", HARMONTIDE)):
        for name, fail in rows(wb[tab]):
            if name not in table:
                raise SystemExit(f"{tab}: no place known for row '{name}' (add it to tools/gen_scout_board.py)")
            d = {"id": f"{group}/{slug(name)}", "group": group, "name": name, "fail": round(fail, 4)}
            if group == "biomes":
                d["biome"] = table[name]
            else:
                d["tables"] = table[name]
            out["destinations"].append(d)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(out, fh, indent=2)
    print(f"{len(out['destinations'])} places -> {OUT}")


if __name__ == "__main__":
    main()
