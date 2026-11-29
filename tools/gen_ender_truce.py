#!/usr/bin/env python3
"""Item model and lang for the truce with the Ender Dragon (entity/EnderTruce, item/DragonDaughterEggItem). Adds only missing keys.

    uv run --no-project --with pillow python tools/gen_ender_truce.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_milk_assets  # noqa: E402

M = "message.harmontide.ender_truce."
G = "journal.harmontide.guide."

LANG = {
    "item.harmontide.dragon_daughter_egg": "Dragon Daughter Egg",
    "item.harmontide.dragon_daughter_egg.of": "Dragon Daughter Egg (%s)",
    "tip.harmontide.dragon_daughter_egg": "One of the Ender Dragon's daughters: she hatches grown, and fond of you",
    M + "falters": "The Ender Dragon's wings falter. She looks at the bed, then at you, and comes down wearily.",
    M + "joins": "Too tired to fight any longer, she settles into the bed beside you. Everything goes dark.",
    M + "joins_sfw": "Too tired to fight any longer, she curls up around the bed and rests her head beside you. Everything goes dark.",
    M + "kin": "<Ender Dragon> At last... with you, I can bring forth a new generation of my own kin.",
    M + "kin_sfw": "<Ender Dragon> At last I can rest... and bring forth a new generation of my own kin.",
    M + "at_peace": "The Ender Dragon rises, calm now, and goes to rest above the portal. The way onward lies open.",
    M + "daughters_later": "Something tells you her daughters will find you once you leave the End.",
    M + "daughters": "Three dragon eggs are waiting for you: the Ender Dragon's daughters.",
    M + "hatched": "A %s hatches from the egg, already grown. She is very fond of you.",
    G + "ender_truce.title": "A truce with the Ender Dragon",
    G + "ender_truce": "The Ender Dragon need not be slain. Wear her down to half her health, then crouch and use a bed in the End. "
                       "It won't blow up, and she comes to you instead of fighting on. "
                       "Afterwards she is at peace and rests above the portal, and nothing harms her or is harmed by her. "
                       "The End opens just as if she had fallen: the exit portal, a gateway, her egg and her experience. "
                       "When you leave the End, three of her daughters' eggs are yours: one always an Ender Dragon girl like her mother, the others random dragon kinds. "
                       "Each hatches a grown dragon who is wholly fond of you, though she doesn't take you for her father.",
}


def main():
    path = os.path.join(gen_milk_assets.ASSETS, "models", "item", "dragon_daughter_egg.json")
    with open(path, "w", encoding="utf-8", newline="\n") as fh:
        json.dump({"parent": "minecraft:item/template_spawn_egg"}, fh, indent=2)
        fh.write("\n")
    gen_milk_assets.add_lang(LANG)


if __name__ == "__main__":
    main()
