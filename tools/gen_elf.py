#!/usr/bin/env python3
"""Elves (the elven family, see elf_field_guide.html): night elf, high elf, wood elf, blood elf, desert elf.

    python tools/gen_elf.py [species ...] [--previews]

The most human of the families: the girl_family biped with long pointed elf ears, boots and her people's clothes.
Props: the high elf's circlet (on the head), the wood elf's quiver (on her back), the desert elf's wide-brimmed hat
(bone `hat`), the blood elf's sword at her hip. Five skin/hair colourings per species.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import girl_family as F  # noqa: E402
import girl_lib as G  # noqa: E402
from girl_lib import H, cube, pick, noise, skin, CLEAR  # noqa: E402

SPECIES = {
    # fortieth wave (weather spirits): the sylph, a spirit of the wind with glassy wings, airy and quick, all pale blues and greens
    # forty-first wave: the doppelganger, a changeling of the fey roads who wears other faces; her own is ash-violet and silver
    "doppelganger_elf": dict(
        build="slim", outfit=dict(top=["corset", "mantle"], bottom="wrap_skirt", extras=["bracers"], colors=dict(cloth2="#1e1a26")),
        hair="ponytail", bangs="wispy", ears=None, legs="stockings", foot="shoe",
        pal=dict(SKIN="#8a7e98", HAIR="#dcdce8", FUR="#8a7e98", LIGHT="#b8b0c8", MARK="#3a3048", EYE="#d8e0f0", CLOTH="#24202e", TRIM="#c8ccdc",
                 extra=dict(boot="#14121a", stocking="#1e1a26", pelt="#2a2434")),
        variants={"ash": dict(SKIN="#8a8a8e", HAIR="#3a3a40", CLOTH="#2a2a30", TRIM="#9a9aa4"),
                  "ink": dict(SKIN="#4a4458", HAIR="#14121a", CLOTH="#0e0c14", TRIM="#7a6aa8", EYE="#a898e8"),
                  "pearl": dict(SKIN="#d8d0e0", HAIR="#f4f4f8", CLOTH="#e8e4f0", TRIM="#a8a0c0", EYE="#7a8ab0"),
                  "dusk": dict(SKIN="#9a7a8a", HAIR="#e8b8a8", CLOTH="#3a2434", TRIM="#e89a78", EYE="#f8d0a0")}),
    "sylph_elf": dict(
        build="slim", outfit=dict(top=["halter"], bottom="wrap_skirt", extras=["scarf"], colors=dict(cloth2="#c8ecf0", scarf="#e8fafc")),
        hair="ponytail", bangs="swept", ears="elf", legs="bare", foot="shoe", wings="fairy", wing_scale=1.7, flies=True,
        pal=dict(SKIN=skin("pale"), HAIR="#a8e0e8", FUR="#a8e0e8", LIGHT="#f0fcfc", MARK="#5ab0c0", EYE="#3a9ab0", CLOTH="#d8f4f4", TRIM="#8ad0dc",
                 extra=dict(wing="#c8f0f4", wing_vein="#8ad0dc", wing_alpha=170, boot="#8ad0dc")),
        variants={"dawn": dict(HAIR="#f8c8d8", CLOTH="#fce4ec", TRIM="#f0a8c0", extra=dict(wing="#fcd8e4", wing_vein="#f0a8c0", wing_alpha=170, boot="#f0a8c0")),
                  "gale": dict(HAIR="#7ad8b0", CLOTH="#d0f4e4", TRIM="#4ab890", extra=dict(wing="#c8f4e0", wing_vein="#4ab890", wing_alpha=170, boot="#4ab890")),
                  "storm": dict(HAIR="#8a96a8", CLOTH="#c8ced8", TRIM="#5a6a80", EYE="#5a6a80", extra=dict(wing="#c8d0dc", wing_vein="#5a6a80", wing_alpha=170, boot="#5a6a80")),
                  "sky": dict(HAIR="#7ab0f0", CLOTH="#d8e8fc", TRIM="#4a80d0", extra=dict(wing="#c8dcfc", wing_vein="#4a80d0", wing_alpha=170, boot="#4a80d0"))}),
    # thirty-seventh wave: the nymph: a spirit of the spring, dressed in a light green wrap, flowers wherever she stood
    "nymph_elf": dict(
        build="slim", outfit=dict(top=["halter"], bottom="wrap_skirt", extras=["pearls"], colors=dict(cloth2="#7ab85a")),
        hair="wavy", bangs="parted", ears="elf", legs="bare", foot="shoe",
        pal=dict(SKIN=skin("peach"), HAIR="#6aa85a", FUR="#6aa85a", LIGHT="#d8f0c0", MARK="#3a7a3a", EYE="#3a8a6a", CLOTH="#9ad87a", TRIM="#f0d8e0",
                 extra=dict(boot="#7a5a3a")),
        variants={"river": dict(HAIR="#5ab0d8", CLOTH="#a8e0f0", EYE="#2a6a9a"), "autumn": dict(HAIR="#c8703a", CLOTH="#e8a860"), "blossom": dict(HAIR="#f0a8c0", CLOTH="#f8d8e4"), "night": dict(HAIR="#3a3a6a", CLOTH="#5a5a9a", EYE="#c8c8f0")}),
    # thirty-sixth wave: the gnome: short and round-cheeked, a tall red hat, very still when you look
    "gnome_elf": dict(
        build="curvy", outfit=dict(top=["bandeau", "vest"], bottom="shorts", extras=["belt"], colors=dict(leather="#5a3a22")),
        hair="braid", bangs="parted", ears="elf", legs="boots", foot="shoe", gnome_hat=True,
        pal=dict(SKIN=skin("fair"), HAIR="#e8e0d0", FUR="#e8e0d0", LIGHT="#f4e8d8", MARK="#3a5a2a", EYE="#3a6ac8", CLOTH="#c83a2a", TRIM="#5a3a22",
                 extra=dict(boot="#5a3a22")),
        variants={"blue": dict(CLOTH="#2a5ab0"), "green": dict(CLOTH="#3a7a3a"), "yellow": dict(CLOTH="#d8a82a"), "ginger": dict(HAIR="#c8682a", CLOTH="#7a3a2a")}),
    # thirty-sixth wave: the dwarf: broad, braided, soot on her cheeks, and a real pickaxe in her hand
    "dwarf_elf": dict(
        build="strong", outfit=dict(top=["sarashi", "vest"], bottom="shorts", extras=["belt", "bracers"], colors=dict(leather="#5a3a22")),
        hair="braid", bangs="blunt", ears=None, legs="boots", foot="shoe",
        pal=dict(SKIN=skin("tan"), HAIR="#a8482a", FUR="#a8482a", LIGHT="#e8c8a0", MARK="#3a3a40", EYE="#3a5a7a", CLOTH="#6a6a70", TRIM="#e8c050",
                 extra=dict(boot="#3a2a1e")),
        variants={"black": dict(HAIR="#1e1a1a", FUR="#1e1a1a"), "gold": dict(HAIR="#e8c050", FUR="#e8c050"), "grey": dict(HAIR="#a8a8ac", FUR="#a8a8ac"), "copper": dict(HAIR="#c8703e", FUR="#c8703e", CLOTH="#4a6a7a")}),
    # thirty-second wave: the snow elf: pale, white-blonde, a fur-trimmed coat over bandeau and boots
    "snow_elf": dict(
        build="athletic", outfit=dict(top=["bandeau", "mantle"], bottom="shorts", extras=["belt", "scarf"], colors=dict(leather="#7a8a9a", scarf="#6a9ac8", pelt="#f0f0f4")),
        hair="braid", bangs="parted", ears="elf", legs="boots", foot="shoe",
        pal=dict(SKIN=skin("pale"), HAIR="#e8ecf4", FUR="#e8ecf4", LIGHT="#ffffff", MARK="#8ab0d0", EYE="#4a8ac8", CLOTH="#a8c8e0", TRIM="#e8ecf4",
                 extra=dict(boot="#7a8a9a")),
        variants={"aurora": dict(CLOTH="#3ac8a0", HAIR="#c8f0e0", EYE="#a858e8", TRIM="#a858e8"),
                  "pine": dict(CLOTH="#2a5a3e", HAIR="#c8a860", EYE="#3a8a4a"),
                  "dusk": dict(CLOTH="#5a4a8a", HAIR="#d8c8f0", EYE="#a87ae0"),
                  "ember": dict(CLOTH="#a83a2a", HAIR="#f0d8b8", EYE="#d8703a", TRIM="#f0d8b8")}),
    # sixteenth wave: the valkyrie, in mail and a winged helm, with great white wings and a sword at her hip
    "valkyrie_elf": dict(
        build="athletic", outfit=dict(top=["corset", "capelet"], bottom="wrap_skirt", extras=["bracers", "belt"], colors=dict(cloth2="#3a5a8a")),
        hair="braid", bangs="swept", ears=None, legs="boots", foot="shoe", wings="feather", wing_scale=1.15, flies=True, helm=True, sword=True,
        pal=dict(SKIN=skin("fair"), HAIR="#f0d890", FUR="#f0d890", LIGHT="#fff8e0", MARK="#a8a8b0", EYE="#4a7ab8", CLOTH="#b8bcc8", TRIM="#e8c050",
                 extra=dict(boot="#5a4a3a", helm="#c8ccd4", wing="#f4f2ee", wing_tip="#c8c4bc")),
        variants={"gold": dict(CLOTH="#d8b048", extra=dict(helm="#e8c050", cloth2="#7a2a2a")),
                  "raven": dict(HAIR="#1e1c24", EYE="#8a8a9a", extra=dict(wing="#2a2830", wing_tip="#141218", helm="#5a5a64", cloth2="#2a2a32")),
                  "red": dict(HAIR="#c8502a", extra=dict(cloth2="#8a1e1e", wing="#f4ece4", wing_tip="#a83a2a")),
                  "blue": dict(HAIR="#e8e4f0", EYE="#3a5ab8", extra=dict(cloth2="#1e3a7a", helm="#a8b8d8", wing="#e8f0fa", wing_tip="#6a8ab8"))}),
    "night_elf": dict(
        build="slim", outfit=dict(top=["halter", "capelet"], bottom="sarong", extras=["armlets"], colors=dict(cloth2="#2a2a4a")),
        hair="flowing", bangs="parted", ears="elf", legs="boots", foot="shoe",
        pal=dict(SKIN="#a088c8", HAIR="#eceaf4", FUR="#a088c8", LIGHT="#d8c8f0", MARK="#5a4a8a", EYE="#e8e0f8", CLOTH="#3a3a6a", TRIM="#c8c8e0",
                 extra=dict(boot="#2a2440")),
        variants={"indigo": dict(SKIN="#6a68b8", HAIR="#c8d0e0", CLOTH="#2a3a5a"),
                  "teal": dict(SKIN="#6aa8a8", HAIR="#a8e8c8", CLOTH="#2a4a4a", EYE="#e8f8a0"),
                  "dusk": dict(SKIN="#8a8aa8", HAIR="#2a2430", CLOTH="#4a2a4a"),
                  "moon": dict(SKIN="#c8b8e0", HAIR="#8ab0f0", CLOTH="#2a2a5a")}),
    # twenty-fifth wave: the Mad Hatter of Wonderland: purple hair, a blue coat, a huge hat, a teacup she never puts down
    "mad_hatter_elf": dict(
        build="curvy", outfit=dict(top=["sweater", "vest"], bottom="wrap_skirt", extras=["belt"], colors=dict(cloth2="#f0ece4", leather="#2a4ab0")),
        hair="flowing", bangs="swept", ears="elf", legs="stockings", foot="shoe", hatter=True,
        pal=dict(SKIN=skin("fair"), HAIR="#9a6ad8", FUR="#9a6ad8", LIGHT="#e0d0f8", MARK="#5a3a9a", EYE="#c84a6a", CLOTH="#2a4ab0", TRIM="#e84a4a",
                 extra=dict(boot="#1e2a6a", stocking="#f0ece4", hat="#2a4ab0", hat_band="#e84a4a", cup="#f8f8f8")),
        variants={"green": dict(HAIR="#e8a03a", CLOTH="#2a7a4a", extra=dict(boot="#1e4a2e", stocking="#f0ece4", hat="#2a7a4a", hat_band="#e8c040", cup="#f8f8f8")),
                  "plum": dict(HAIR="#e8a0c0", CLOTH="#5a2a7a", extra=dict(boot="#3a1a54", stocking="#f0ece4", hat="#5a2a7a", hat_band="#e8c040", cup="#f8f8f8")),
                  "red": dict(HAIR="#f0ece4", CLOTH="#a81e2a", extra=dict(boot="#5a0e14", stocking="#f0ece4", hat="#a81e2a", hat_band="#2a2a30", cup="#f8f8f8")),
                  "gold": dict(HAIR="#7a4ac8", CLOTH="#c8901e", extra=dict(boot="#5a3e10", stocking="#f0ece4", hat="#c8901e", hat_band="#2a4ab0", cup="#f8f8f8"))}),
    # twenty-fifth wave: the Angel: a small winged girl, a glowing halo, a plain dress; she flies
    "angel_elf": dict(
        build="petite", outfit=dict(top=["halter"], bottom="wrap_skirt", colors=dict(cloth2="#c8dcf4")),
        hair="bob", bangs="swept", ears=None, legs="bare", foot="shoe", wings="feather", wing_scale=0.8, flies=True, halo=True, glow=["halo"], glow_boost=1.2,
        pal=dict(SKIN=skin("fair"), HAIR="#8ab0e0", FUR="#8ab0e0", LIGHT="#e0ecfa", MARK="#5a80b8", EYE="#3a5a9a", CLOTH="#c8dcf4", TRIM="#f8e8a0",
                 extra=dict(boot="#e8e0d0", wing="#e0ecfa", wing_tip="#a8c4e8", halo="#f8e080")),
        variants={"white": dict(HAIR="#f4f0e8", CLOTH="#f8f8f8", extra=dict(boot="#e8e0d0", wing="#ffffff", wing_tip="#e0e0e8", halo="#f8e080")),
                  "gold": dict(HAIR="#e8c050", CLOTH="#f8ecc0", extra=dict(boot="#c8a040", wing="#f8ecc0", wing_tip="#e8c050", halo="#ffe860")),
                  "rose": dict(HAIR="#f0a8c0", CLOTH="#fce0ec", extra=dict(boot="#e8c8d0", wing="#fce8f0", wing_tip="#f0a8c0", halo="#f8e080")),
                  "grey": dict(HAIR="#6a6a74", CLOTH="#c8c8d0", extra=dict(boot="#8a8a94", wing="#c8c8d0", wing_tip="#6a6a74", halo="#e0e0f0"))}),
    "high_elf": dict(
        build="slim", outfit=dict(top=["kimono"], bottom="hakama", extras=["pearls"],
                                  colors=dict(kimono="#f4f2ea", kimono_trim="#d8b040", obi="#d8b040", cloth2="#f0ece0")),
        hair="flowing", bangs="wispy", ears="elf", legs="boots", foot="shoe", circlet=True,
        pal=dict(SKIN=skin("pale"), HAIR="#f0d070", FUR="#f0d070", LIGHT="#fff8d8", MARK="#c8a040", EYE="#3a8a5a", CLOTH="#f4f2ea", TRIM="#d8b040",
                 extra=dict(boot="#e8e0d0")),
        variants={"silver": dict(HAIR="#e0e4ec", EYE="#4a6aa8"),
                  "auburn": dict(HAIR="#a84a2a", EYE="#4a8a4a", extra=dict(kimono="#2a6a4a", obi="#d8b040", boot="#5a3a22")),
                  "ivory": dict(HAIR="#fbf8f0", EYE="#8a5ab8"),
                  "sun": dict(HAIR="#f0a868", EYE="#3a7ab0"),
                  # homage (2026-10-28): Princess Zelda (Zelda): golden-brown hair, a white and lilac gown, gold trim
                  "sage_princess": dict(HAIR="#c8944a", EYE="#3a6ac8", TRIM="#e8b840",
                                        extra=dict(kimono="#f8f6fc", kimono_trim="#e8b840", obi="#9a7ad0", cloth2="#d8c8f0", boot="#e8e0d0"))}),
    "wood_elf": dict(
        build="athletic", outfit=dict(top=["bandeau", "vest"], bottom="shorts", extras=["belt", "pouch", "bracers"], colors=dict(leather="#6a4a2a")),
        hair="braid", bangs="swept", ears="elf", legs="boots", foot="shoe", quiver=True, hero_cap=True,
        pal=dict(SKIN=skin("tan"), HAIR="#6a4422", FUR="#6a4422", LIGHT="#d8c098", MARK="#3a5a2a", EYE="#4a8a3a", CLOTH="#4a7a3a", TRIM="#a8884a",
                 extra=dict(boot="#4a3420")),
        variants={"autumn": dict(CLOTH="#a8582a", HAIR="#c8783a", TRIM="#d8a840"),
                  "moss": dict(CLOTH="#3a5a2a", HAIR="#1e1a16"),
                  "birch": dict(CLOTH="#a8a89a", HAIR="#e8d8a0", SKIN=skin("fair")),
                  "bark": dict(CLOTH="#4a3424", HAIR="#a8382a"),
                  # homage (2026-10-28): Link (Zelda): blonde, a green tunic and its long green cap, brown belt and boots
                  "green_hero": dict(CLOTH="#3a8a3a", HAIR="#f0d070", TRIM="#c8a050", SKIN=skin("fair"), EYE="#3a6ac8",
                                     extra=dict(boot="#5a3a1e", leather="#6a4a2a", cap="#3a8a3a"))}),
    "blood_elf": dict(
        build="athletic", outfit=dict(top=["corset", "halter"], bottom="loincloth", extras=["pauldron", "bracers", "belt"], colors=dict(cloth2="#5a1a1a")),
        hair="ponytail", bangs="jagged", ears="elf", legs="boots", foot="shoe", sword=True,
        pal=dict(SKIN=skin("fair"), HAIR="#c82a2a", FUR="#c82a2a", LIGHT="#f8c8a8", MARK="#5a1a1a", EYE="#f0c040", CLOTH="#8a1a2a", TRIM="#e8b840",
                 extra=dict(boot="#2a1414")),
        variants={"warped": dict(HAIR="#2ab8a8", CLOTH="#1a3a3a", TRIM="#4ae0c8", EYE="#4ae0c8"),
                  "ember": dict(HAIR="#f07a2a", CLOTH="#2a1a14", TRIM="#f0a040"),
                  "ash": dict(HAIR="#9a9aa0", CLOTH="#4a1a1a", SKIN=skin("grey")),
                  "gilded": dict(HAIR="#f0d070", CLOTH="#f0ece0", TRIM="#e8b840")}),
    "desert_elf": dict(
        build="athletic", outfit=dict(top=["sports", "vest"], bottom="shorts", extras=["scarf", "belt", "satchel"],
                                      colors=dict(scarf="#c83a2a", leather="#8a5a32")),
        hair="sidetail", bangs="messy", ears="elf", legs="boots", foot="shoe", hat=True,
        pal=dict(SKIN=skin("brown"), HAIR="#e8c890", FUR="#e8c890", LIGHT="#f8e8c8", MARK="#8a5a2a", EYE="#5aa8c8", CLOTH="#c8a878", TRIM="#c8a050",
                 extra=dict(boot="#6a4024", hat="#a87a4a")),
        variants={"dusk": dict(extra=dict(scarf="#6a3a8a", hat="#2a2420", boot="#2a2420", leather="#3a3028"), CLOTH="#4a4048"),
                  "sage": dict(extra=dict(scarf="#5a7a5a", hat="#8a8a72", boot="#4a4a3a"), CLOTH="#9aa08a"),
                  "rust": dict(extra=dict(scarf="#a83a1a", hat="#7a3a1a", boot="#4a2010"), CLOTH="#c8784a", HAIR="#7a3a1a"),
                  "bone": dict(extra=dict(scarf="#3a6ab0", hat="#f0e8d8", boot="#c8b8a0"), CLOTH="#f0e8d8", HAIR="#2a2420")}),
    # eleventh wave: the brownie, a tiny house spirit in ragged clothes (the red variant wears a little cap)
    # eighteenth wave: the domovoi, the Slavic house spirit behind the stove: straw hair, an embroidered smock, a red kerchief
    "domovoi_elf": dict(
        build="petite", outfit=dict(top=["sweater"], bottom="wrap_skirt", extras=["belt"], colors=dict(cloth2="#c82a2a", leather="#7a5a3a")),
        hair="braid", bangs="parted", ears="elf", legs="bare", foot="shoe", kerchief=True,
        pal=dict(SKIN=skin("peach"), HAIR="#d8b868", FUR="#d8b868", LIGHT="#f4e8c0", MARK="#3a2a1e", EYE="#3a6ac8", CLOTH="#f4f0e4", TRIM="#c82a2a",
                 extra=dict(boot="#5a3a22", kerchief="#c82a2a", kerchief_dot="#f4f0e4", soot=True)),
        variants={"blue": dict(TRIM="#2a4ab0", extra=dict(boot="#5a3a22", kerchief="#2a4ab0", kerchief_dot="#f4f0e4", soot=True, cloth2="#2a4ab0")),
                  "green": dict(TRIM="#2a7a3a", HAIR="#a87a3a", extra=dict(boot="#5a3a22", kerchief="#2a7a3a", kerchief_dot="#f8e070", soot=True, cloth2="#2a7a3a")),
                  "soot": dict(CLOTH="#8a8680", HAIR="#5a4a3a", TRIM="#3a3632",
                               extra=dict(boot="#2a2420", kerchief="#3a3632", kerchief_dot="#8a8680", soot=True, cloth2="#3a3632")),
                  "gold": dict(TRIM="#c8902a", HAIR="#f0e0a8", extra=dict(boot="#5a3a22", kerchief="#e8b030", kerchief_dot="#c82a2a", soot=True, cloth2="#c8902a"))}),
    "brownie_elf": dict(
        build="petite", outfit=dict(top=["sweater"], bottom="shorts", extras=["satchel"], colors=dict(cloth2="#4a3424", leather="#5a3a22")),
        hair="shaggy", bangs="messy", ears="elf", legs="bare", foot="shoe", brownie=True,
        pal=dict(SKIN=skin("tan"), HAIR="#5a3a22", FUR="#5a3a22", LIGHT="#c8a880", MARK="#3a2414", EYE="#3a7a3a", CLOTH="#7a5a3a", TRIM="#a88a5a",
                 extra=dict(boot="#3a2414", rags=True)),
        variants={"green": dict(CLOTH="#4a6a3a", HAIR="#3a2a1a"),
                  "grey": dict(CLOTH="#6a6a6e", HAIR="#8a8a8e", EYE="#5a6a8a"),
                  "red": dict(CLOTH="#8a4a2a", HAIR="#c8682a", extra=dict(boot="#3a2414", rags=True, cap="#b82a2a")),
                  "patched": dict(CLOTH="#8a6a4a", HAIR="#4a3424", extra=dict(boot="#3a2414", rags=True, patches=True))}),
    # ninth wave: the deep dark's elf, a sculk circlet and a sculk gem at her collar that glow teal (glow masks)
    "dark_elf": dict(
        build="slim", outfit=dict(top=["halter", "capelet"], bottom="sarong", extras=["bracers"], colors=dict(cloth2="#141c24")),
        hair="hime", bangs="wispy", ears="elf", legs="stockings", foot="shoe", sculk=True, glow=["sculk_band", "sculk_gem"],
        pal=dict(SKIN="#6a7a8a", HAIR="#e8eef4", FUR="#6a7a8a", LIGHT="#a8b8c8", MARK="#0e2a32", EYE="#4ae8e0", CLOTH="#1a2630", TRIM="#2ab8b0",
                 extra=dict(boot="#0e141a", stocking="#141c24", sculk="#0e3a44", sculk_glow="#4ae8e0")),
        variants={"ash": dict(SKIN="#8a8a8e", HAIR="#2a2a2e", CLOTH="#2a2a2e", TRIM="#7ad8e8"),
                  "abyss": dict(SKIN="#3a404a", HAIR="#b8c8d8", CLOTH="#0a0e12", TRIM="#2a8ab0", EYE="#2ab8e8",
                                extra=dict(boot="#06080a", stocking="#0a0e12", sculk="#0a2030", sculk_glow="#2ab8e8")),
                  "echo": dict(SKIN="#5a8a8e", HAIR="#0e3a44", CLOTH="#0e3a44", TRIM="#8af8f0",
                               extra=dict(boot="#06141a", stocking="#0e2a32", sculk="#062a32", sculk_glow="#8af8f0")),
                  "pale": dict(SKIN=skin("pale"), HAIR="#fbfbff", CLOTH="#2a3440", EYE="#8ad8f8")}),
}


def declare_hook(sp, d):
    out = []
    if d.get("circlet"):
        out += [("circlet", 8.75, .75, 8.75), ("gem", 1, 1, .5)]
    if d.get("quiver"):
        out += [("quiver", 2, 6, 2), ("fletch", 1.5, 1.5, 1.5)]
    if d.get("hat"):
        out += [("brim", 12, .5, 12), ("crown", 7, 3.5, 7), ("hatband", 7.25, .75, 7.25)]
    if d.get("sword"):
        out += [("scabbard", 1, 7, 1.5), ("hilt", 2.5, .75, .75)]
    if d.get("sculk"):
        out += [("sculk_band", 8.75, 1, 8.75), ("sculk_gem", 1.5, 1.5, .5)]
    if d.get("kerchief"):
        out += [("kerchief", 8.75, 3.5, 8.75), ("kerchief_knot", 2, 1.5, 1), ("kerchief_tail", 1.5, 2.5, .25)]
    if d.get("brownie"):
        out += [("bcap", 5.5, 3, 5.5), ("bcap_tip", 2, 2, 2)]
    if d.get("helm"):                                    # the valkyrie's winged helm
        out += [("helm", 8.75, 3, 8.75), ("helm_wing", .5, 3.5, 3)]
    if d.get("hero_cap"):                                # the green hero's long cap (drawn only on her)
        out += [("hcap", 8.75, 2.5, 8.75), ("hcap_tail", 3, 2.5, 6)]
    return out


def paint_hook(pt, pal, d):
    helm = G.shades(pal.extra.get("helm", "#c8ccd4"))
    pt("helm", "all", lambda f, x, y, w, h: pick(helm, 0.55 + 0.25 * (f == "up") + 0.15 * (y == h - 1) - 0.12 * (x % 6 == 0), x, y))
    pt("helm_wing", "all", lambda f, x, y, w, h: pick(G.shades(pal.extra.get("wing", "#f4f2ee")), 0.6 + 0.15 * (y % 2), x, y))
    gold = G.shades("#e8b840")
    pt("circlet", "all", lambda f, x, y, w, h: pick(gold, 0.6 + 0.25 * (x % 3 == 0), x, y))
    pt("gem", "all", lambda f, x, y, w, h: pick(G.shades("#3ad0a0"), 0.7, x, y))
    lea = G.shades("#6a4a2a")
    pt("quiver", "all", lambda f, x, y, w, h: pick(lea, 0.45 + 0.2 * (y % 4 == 0), x, y))
    pt("fletch", "all", lambda f, x, y, w, h: pick(G.shades("#e8e0d0"), 0.55 + 0.25 * (x % 2), x, y))
    hat = G.shades(pal.extra.get("hat", "#a87a4a"))
    pt("brim", "all", lambda f, x, y, w, h: pick(hat, 0.5 + (noise(x, y, 3) - 0.5) * 0.1, x, y))
    pt("crown", "all", lambda f, x, y, w, h: pick(hat, 0.55 + (noise(x, y, 4) - 0.5) * 0.1 - (0.1 if f == "up" and abs(x - w / 2) < 1 else 0), x, y))
    pt("hatband", "all", lambda f, x, y, w, h: pick(G.shades("#3a2a1e"), 0.4, x, y))
    pt("scabbard", "all", lambda f, x, y, w, h: pick(G.shades("#2a1a1a"), 0.45 + 0.3 * (y == 0), x, y))
    pt("hilt", "all", lambda f, x, y, w, h: pick(gold, 0.6, x, y))
    kc, kd = G.shades(pal.extra.get("kerchief", "#c82a2a")), G.shades(pal.extra.get("kerchief_dot", "#f4f0e4"))
    dotted = lambda f, x, y, w, h: pick(kd, 0.7, x, y) if (x % 3 == 1 and y % 3 == 1) else pick(kc, 0.5 + 0.12 * (f == "up"), x, y)
    pt("kerchief", "all", lambda f, x, y, w, h: CLEAR if f == "down" else dotted(f, x, y, w, h))
    pt("kerchief_knot", "all", lambda f, x, y, w, h: pick(kc, 0.45, x, y))
    pt("kerchief_tail", "all", dotted)
    if pal.extra.get("soot"):                            # a smudge of soot on her nose and cheek
        pt("head", ("north",), lambda f, x, y, w, h: pick(G.shades("#3a3432"), 0.45, x, y) if (x, y) in ((15, 22), (16, 22), (16, 21), (22, 24), (23, 24)) else None)
    capc = G.shades(pal.extra.get("cap", "#b82a2a"))
    pt("hcap", "all", lambda f, x, y, w, h: CLEAR if f == "down" or not pal.extra.get("cap") else pick(capc, 0.5 + 0.1 * (f == "up"), x, y))
    pt("hcap_tail", "all", lambda f, x, y, w, h: pick(capc, 0.45 + 0.1 * (y % 2), x, y) if pal.extra.get("cap") else CLEAR)
    pt("bcap", "all", lambda f, x, y, w, h: pick(capc, 0.5 + 0.1 * (y == 0), x, y) if pal.extra.get("cap") else CLEAR)
    pt("bcap_tip", "all", lambda f, x, y, w, h: pick(capc, 0.55, x, y) if pal.extra.get("cap") else CLEAR)
    if pal.extra.get("rags"):                            # ragged hems, and patches for the patched one
        for p in [p for p in H.PARTS if p.startswith(("sh_", "knit", "turtle", "short"))]:
            pt(p, "all", lambda f, x, y, w, h: CLEAR if f in ("north", "south", "east", "west") and y == h - 1 and x % 3 == 1
               else pick(G.shades("#c8a050" if (x // 3 + y // 3) % 3 == 0 else "#5a7a4a"), 0.5, x, y) if pal.extra.get("patches") and (x // 3 + y // 2) % 4 == 0
               else None)
    sk = G.shades(pal.extra.get("sculk", "#0e3a44"))
    glow = G.shades(pal.extra.get("sculk_glow", "#4ae8e0"))
    pt("sculk_band", "all", lambda f, x, y, w, h: pick(glow, 0.6, x, y) if (x * 7 + y * 3) % 9 == 0 else pick(sk, 0.4 + (noise(x, y, 41) - 0.5) * 0.2, x, y))
    pt("sculk_gem", "all", lambda f, x, y, w, h: pick(glow, 0.55 + 0.3 * (x == 0 and y == h - 1), x, y))


def build_hook(r, g, d):
    hy, z = g.hy, g.z
    if d.get("helm"):
        r.put("head", cube("helm", [-4.375, hy + 5.9, -4.375 + z], inflate=0.6),
              G.rot_cube("helm_wing", [-5.2, hy + 6.2, -1.0 + z], [-5.0, hy + 6.2, z], 0, 0, 20),
              G.rot_cube("helm_wing", [4.7, hy + 6.2, -1.0 + z], [5.0, hy + 6.2, z], 0, 0, -20))
    if d.get("circlet"):
        r.put("head", cube("circlet", [-4.375, hy + 5.6, -4.375 + z], inflate=0.55), cube("gem", [-0.5, hy + 5.5, -5.35 + z]))
    if d.get("quiver"):
        r.put("body", G.rot_cube("quiver", [-1.0, 14.5, 2.0 + z], [0, 17.5, 3.0 + z], 0, 0, 30),
              G.rot_cube("fletch", [-0.75, 20.3, 2.25 + z], [0, 17.5, 3.0 + z], 0, 0, 30))
    if d.get("hat"):
        r.add("hat", "head", [0, hy + 8.5, z], [cube("brim", [-6, hy + 8.3, -6 + z]), cube("crown", [-3.5, hy + 8.7, -3.5 + z]),
                                                cube("hatband", [-3.625, hy + 8.75, -3.625 + z])])
    if d.get("kerchief"):                                # a dotted kerchief over her hair, knotted at the nape, its ends hanging down
        r.add("kerchief", "head", [0, hy + 6, z], [cube("kerchief", [-4.375, hy + 5.4, -4.375 + z], inflate=0.65),
                                                   cube("kerchief_knot", [-1, hy + 4.6, 4.9 + z]),
                                                   G.rot_cube("kerchief_tail", [-1.6, hy + 2.2, 5.4 + z], [-0.6, hy + 4.6, 5.4 + z], 10, 0, -15),
                                                   G.rot_cube("kerchief_tail", [0.1, hy + 2.2, 5.4 + z], [0.6, hy + 4.6, 5.4 + z], 10, 0, 15)])
    if d.get("hero_cap"):                                # a long cap over her hair, its tail flopping down her back (drawn only on the green hero)
        r.add("hair_hcap", "head", [0, hy + 8, z], [cube("hcap", [-4.375, hy + 6.4, -4.375 + z], inflate=0.7),
                                                     G.rot_cube("hcap_tail", [-1.5, hy + 6.6, 3.6 + z], [0, hy + 8.4, 3.6 + z], 35, 0, 0)])
    if d.get("brownie"):                                 # a little pointed cap (drawn only on the red one)
        r.add("bcap", "head", [0, hy + 8.4, z], [cube("bcap", [-2.75, hy + 8.4, -2.75 + z]), cube("bcap_tip", [-1, hy + 11.2, -0.5 + z])])
    if d.get("sculk"):
        r.put("head", cube("sculk_band", [-4.375, hy + 6.0, -4.375 + z], inflate=0.55))
        r.put("body", cube("sculk_gem", [-0.75, 18.2, -2.4 + z]))
    if d.get("sword"):
        hw = G.S("hips")[0]
        r.put("body", G.rot_cube("scabbard", [-hw / 2 - 1.1, 6.0, -0.75 + z], [-hw / 2 - 0.6, 12.5, z], 20, 0, 0),
              G.rot_cube("hilt", [-hw / 2 - 1.85, 12.6, -0.375 + z], [-hw / 2 - 0.6, 12.5, z], 20, 0, 0))


def anim_extra(an, sp, d):
    """drawing a bow or a crossbow ("shoot"), a little bow of the head for a trade ("trade")"""
    Tk, hold, sym, merge = H.track, H.hold, H.sym, H.merge
    an.add("shoot", 1.0, False, merge({"body": {"rotation": hold(0, -20, 0)}, "head": {"rotation": hold(0, 20, 0)},
                                       "arm_l": {"rotation": hold(-90, 0, 0)},
                                       "arm_r": {"rotation": Tk((0, (-90, 0, 0)), (0.6, (-90, -40, 0)), (0.8, (-90, 0, 0)), (1, (-90, 0, 0)))}}))
    an.add("trade", 1.5, False, merge({"body": {"rotation": Tk((0, (0, 0, 0)), (0.5, (14, 0, 0)), (1.0, (14, 0, 0)), (1.5, (0, 0, 0)))},
                                       "eyelids": {"position": Tk((0, H.REST), (0.4, H.OUT_), (1.1, H.OUT_), (1.2, H.REST))}},
                                      sym("arm", hold(-20, 0, 0))))


_declare, _paint, _build = declare_hook, paint_hook, build_hook


def declare_hook(sp, d):                                 # twenty-fifth wave: the Hatter's hat and cup, the Angel's halo
    out = list(_declare(sp, d) or [])
    if d.get("hatter"):
        out += [("hhat_brim", 12.5, .75, 12.5), ("hhat_crown", 8.5, 6, 8.5), ("hhat_band", 8.75, 1.5, 8.75), ("tcup", 1.75, 1.5, 1.75)]
    if d.get("halo"):
        out += [("halo", 7, .5, 1), ("halo_s", 1, .5, 5)]
    return out


def paint_hook(pt, pal, d):
    _paint(pt, pal, d)
    if d.get("hatter"):
        hat, band, cup = G.shades(pal.extra["hat"]), G.shades(pal.extra["hat_band"]), G.shades(pal.extra["cup"])
        for p in ("hhat_brim", "hhat_crown"):
            pt(p, "all", lambda f, x, y, w, h: pick(hat, 0.45 + 0.15 * ((x + y) % 7 == 0), x, y))
        pt("hhat_band", "all", lambda f, x, y, w, h: CLEAR if f in ("up", "down") else pick(band, 0.55, x, y))
        pt("tcup", "all", lambda f, x, y, w, h: pick(cup, 0.7, x, y))
    if d.get("halo"):
        c = G.shades(pal.extra["halo"])
        for p in ("halo", "halo_s"):
            pt(p, "all", lambda f, x, y, w, h: pick(c, 0.75, x, y))


def build_hook(r, g, d):
    _build(r, g, d)
    hy, z = g.hy, g.z
    if d.get("hatter"):                                  # a wide brim over her hair, tipped a little; a teacup in her left hand
        r.add("hair_hhat", "head", [0, hy + 8, z], [G.rot_cube("hhat_brim", [-6.25, hy + 7.6, -6.25 + z], [0, hy + 8, z], 0, 0, 5),
                                                    G.rot_cube("hhat_crown", [-4.25, hy + 8.2, -4.25 + z], [0, hy + 8, z], 0, 0, 5),
                                                    G.rot_cube("hhat_band", [-4.375, hy + 8.2, -4.375 + z], [0, hy + 8, z], 0, 0, 5)])
        px, py, pz = r.b["hand_r"]["pivot"]
        r.add("teacup", "hand_l", [-px, py - 1.5, pz], [cube("tcup", [-px - 0.875, py - 2.0, pz - 2.25])])
    if d.get("halo"):                                    # a square ring floating over her head
        top = hy + 10.25
        r.add("hair_halo", "head", [0, top, z], [cube("halo", [-3.5, top, -3.0 + z]), cube("halo", [-3.5, top, 2.0 + z]),
                                                 cube("halo_s", [-3.5, top, -2.5 + z]), cube("halo_s", [2.5, top, -2.5 + z])])


# twenty-eighth wave: the Gandharva, the celestial musician of Hindu and Buddhist lore, a youth in a long robe with small blue wings and a lute slung on
# his back (it swings round to his hands when he plays); the Apsara, the celestial dancer, water-blue, in a full dancer's costume
SPECIES["gandharva_elf"] = dict(
    build="male", outfit=dict(top=["kimono"], bottom="hakama", extras=["armlets"], colors=dict(kimono="#3a6ac8", kimono_trim="#e8c050", obi="#e8c050", cloth2="#2a4a9a")),
    hair="bun", bangs="parted", ears="elf", legs="bare", foot="shoe", wings="feather", wing_scale=0.7, flies=True, lute=True,
    pal=dict(SKIN=skin("fair"), HAIR="#1e2e6a", FUR="#1e2e6a", LIGHT="#a8c4f4", MARK="#14204a", EYE="#2a3a7a", CLOTH="#3a6ac8", TRIM="#e8c050",
             extra=dict(boot="#c8a878", wing="#7ab0f0", wing_tip="#3a6ac8", lute="#b87a3a", lute_dark="#6a4018")),
    variants={"saffron": dict(HAIR="#2a1e14", CLOTH="#e8a02a", extra=dict(boot="#c8a878", wing="#f8d890", wing_tip="#e8a02a", lute="#b87a3a", lute_dark="#6a4018", kimono="#e8a02a")),
              "rose": dict(HAIR="#4a1e3a", CLOTH="#d86a8a", extra=dict(boot="#c8a878", wing="#f8c8d8", wing_tip="#d86a8a", lute="#8a4a2a", lute_dark="#4a2414", kimono="#d86a8a")),
              "green": dict(HAIR="#143a2a", CLOTH="#2a8a5a", extra=dict(boot="#c8a878", wing="#a8e8c0", wing_tip="#2a8a5a", lute="#b87a3a", lute_dark="#6a4018", kimono="#2a8a5a")),
              "white": dict(HAIR="#e8e8f0", CLOTH="#f0f0f4", extra=dict(boot="#c8a878", wing="#ffffff", wing_tip="#c8c8d8", lute="#d8b878", lute_dark="#8a6a3a", kimono="#f0f0f4"))})
SPECIES["apsara_elf"] = dict(
    build="curvy", outfit=dict(top=["halter"], bottom="wrap_skirt", extras=["armlets", "pearls"], colors=dict(cloth2="#2a8ae8")),
    hair="flowing", bangs="swept", ears=None, legs="bare", foot="shoe", dancer=True,
    pal=dict(SKIN=skin("tan"), HAIR="#3ab0f0", FUR="#3ab0f0", LIGHT="#c8ecfc", MARK="#1a70c0", EYE="#2a6ac8", CLOTH="#3ab0f0", TRIM="#e8c050", extra=dict(boot="#3ab0f0")),
    variants={"lotus": dict(HAIR="#f0a0c0", CLOTH="#f0a0c0", MARK="#c84a7a", extra=dict(boot="#f0a0c0")),
              "jade": dict(HAIR="#3ad0a0", CLOTH="#3ad0a0", MARK="#1a8a6a", extra=dict(boot="#3ad0a0")),
              "gold": dict(HAIR="#f0c850", CLOTH="#f0c850", MARK="#b88a1e", extra=dict(boot="#f0c850")),
              "night": dict(HAIR="#3a3ab0", CLOTH="#3a3ab0", MARK="#1e1e6a", EYE="#c8a040", extra=dict(boot="#3a3ab0"))})
_declare2, _paint2, _build2, _anim2 = declare_hook, paint_hook, build_hook, anim_extra


def declare_hook(sp, d):
    out = list(_declare2(sp, d) or [])
    if d.get("lute"):
        out += [("lute_bowl", 5, 5.5, 1.75), ("lute_neck", 1.25, 8, .75), ("lute_head", 1.5, 2, 1), ("lute_strings", 1, 12, .25)]
    return out


def paint_hook(pt, pal, d):
    _paint2(pt, pal, d)
    if d.get("lute"):
        wood, dark = G.shades(pal.extra["lute"]), G.shades(pal.extra["lute_dark"])
        pt("lute_bowl", "all", lambda f, x, y, w, h: pick(wood, 0.55 + 0.12 * (x % 6 < 2) - (0.25 if f == "north" and abs(y - h // 2) < 5 and abs(x - w // 2) < 5 else 0), x, y))
        pt("lute_neck", "all", lambda f, x, y, w, h: pick(dark, 0.5 + 0.2 * (y % 8 == 0), x, y))
        pt("lute_head", "all", lambda f, x, y, w, h: pick(dark, 0.4, x, y))
        pt("lute_strings", "all", lambda f, x, y, w, h: (240, 232, 200, 255) if x % 4 < 2 else CLEAR)


def build_hook(r, g, d):
    _build2(r, g, d)
    if d.get("lute"):                                    # slung on his back, the neck over his shoulder; "play" swings it round to the front
        cx, cy, cz = 0.0, 16.0, g.z + 3.4
        held = lambda p, o: G.rot_cube(p, o, [cx, cy, cz], 0, 0, -38)
        r.add("hair_lute", "body", [cx, cy, cz], [held("lute_bowl", [cx - 2.5, cy - 4.0, cz - 0.875]), held("lute_neck", [cx - 0.625, cy + 1.5, cz - 0.375]),
                                                  held("lute_head", [cx - 0.75, cy + 9.5, cz - 0.5]), held("lute_strings", [cx - 0.5, cy - 2.5, cz - 0.95])])


def anim_extra(an, sp, d):
    _anim2(an, sp, d)
    Tk, hold, merge = H.track, H.hold, H.merge
    if d.get("lute"):
        an.add("play", 1.0, True, merge({"hair_lute": {"position": hold(0, -1.5, -7.0), "rotation": hold(0, 0, -18)},
                                         "head": {"rotation": Tk((0, (6, 0, 0)), (0.5, (10, 4, 0)), (1.0, (6, 0, 0)))},
                                         "arm_l": {"rotation": hold(-62, 28, 0)},
                                         "arm_r": {"rotation": Tk((0, (-58, -22, 0)), (0.25, (-44, -30, 0)), (0.5, (-58, -22, 0)), (0.75, (-44, -30, 0)), (1.0, (-58, -22, 0)))}}))
    if d.get("dancer"):
        an.add("dance", 2.0, True, merge({"root": {"position": Tk((0, (0, 0, 0)), (0.5, (1.0, 0.5, 0)), (1.0, (0, 0, 0)), (1.5, (-1.0, 0.5, 0)), (2.0, (0, 0, 0)))},
                                          "body": {"rotation": Tk((0, (0, 0, 0)), (0.5, (0, 14, -6)), (1.0, (0, 0, 0)), (1.5, (0, -14, 6)), (2.0, (0, 0, 0)))},
                                          "arm_r": {"rotation": Tk((0, (-160, 0, -10)), (1.0, (-60, -40, 0)), (2.0, (-160, 0, -10)))},
                                          "arm_l": {"rotation": Tk((0, (-60, 40, 0)), (1.0, (-160, 0, 10)), (2.0, (-60, 40, 0)))},
                                          "leg_r": {"rotation": Tk((0, (0, 0, 0)), (0.5, (-20, 0, 0)), (1.0, (0, 0, 0)), (2.0, (0, 0, 0)))},
                                          "leg_l": {"rotation": Tk((0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.5, (-20, 0, 0)), (2.0, (0, 0, 0)))}}))


# thirtieth wave: the Knocker, the Cornish mine spirit, short and stout in a miner's kerchief; Kaguya, the moon's exiled princess; the Ophanim, the wheel covered in eyes,
# a pale woman inside a turning ring of them; the Norn, a weaver of fate in undyed wool
SPECIES["knocker_elf"] = dict(
    build="strong", outfit=dict(top=["sweater"], bottom="shorts", extras=["belt"], colors=dict(leather="#5a3a22", cloth2="#4a3a2a")),
    hair="bun", bangs="messy", ears="elf", legs="bare", foot="shoe",
    pal=dict(SKIN=skin("tan"), HAIR="#7a4a22", FUR="#7a4a22", LIGHT="#d8b890", MARK="#4a2a14", EYE="#3a2a1a", CLOTH="#8a6a3a", TRIM="#c8a040", extra=dict(boot="#3a2a1a")),
    variants={"copper": dict(HAIR="#c8622a", CLOTH="#5a6a3a", extra=dict(boot="#3a2a1a")), "soot": dict(SKIN=skin("fair"), HAIR="#2a2622", CLOTH="#3a3a42", extra=dict(boot="#1e1a18")),
              "tin": dict(HAIR="#a8a8b0", CLOTH="#5a6270", extra=dict(boot="#3a3a42")), "ochre": dict(HAIR="#c89a4a", CLOTH="#a87a2a", extra=dict(boot="#3a2a1a"))})
SPECIES["kaguya_elf"] = dict(
    build="slim", outfit=dict(top=["kimono"], bottom="hakama", extras=["pearls"], colors=dict(kimono="#f4f0f8", kimono_trim="#b8a0e0", obi="#b8a0e0", cloth2="#e8e0f4")),
    hair="hime", bangs="blunt", ears=None, legs="bare", foot="shoe",
    pal=dict(SKIN=skin("pale"), HAIR="#1a1a24", FUR="#1a1a24", LIGHT="#e8e0f4", MARK="#0e0e14", EYE="#6a4ac8", CLOTH="#f4f0f8", TRIM="#b8a0e0", extra=dict(boot="#e8e0f4")),
    variants={"silver": dict(HAIR="#d8dce8", extra=dict(boot="#e8e0f4")), "bamboo": dict(HAIR="#2a4a2a", EYE="#3a8a4a", extra=dict(boot="#d8ecd0", kimono="#e4f0dc")),
              "rose": dict(HAIR="#4a1e3a", EYE="#c83a7a", extra=dict(boot="#f4d8e4", kimono="#f8e4ec")), "gold": dict(HAIR="#e8c860", EYE="#a87a1e", extra=dict(boot="#f8ecc8", kimono="#fcf4dc"))})
SPECIES["ophanim_elf"] = dict(
    build="slim", outfit=dict(top=["halter"], bottom="wrap_skirt", colors=dict(cloth2="#e8e4d8")),
    hair="flowing", bangs="parted", ears=None, legs="bare", foot="shoe", flies=True, halo=True, wheel=True, glow=["halo", "wheel"], glow_boost=1.2,
    pal=dict(SKIN=skin("fair"), HAIR="#e8dcc0", FUR="#e8dcc0", LIGHT="#fff8e8", MARK="#b89a58", EYE="#e8b030", CLOTH="#f4f0e4", TRIM="#e8c050",
             extra=dict(boot="#e8dcc0", halo="#f8e080", wheel="#e8c050", wheel_eye="#2a4a9a")),
    variants={"silver": dict(HAIR="#d8dce8", extra=dict(boot="#d8dce8", halo="#e8ecf8", wheel="#c8ccd8", wheel_eye="#2a4a9a")), "ember": dict(HAIR="#e88a4a", extra=dict(boot="#e88a4a", halo="#f8a050", wheel="#e8702a", wheel_eye="#2a1a14")),
              "azure": dict(HAIR="#a8c8f0", extra=dict(boot="#a8c8f0", halo="#a8e0f8", wheel="#5a9ae8", wheel_eye="#f8e080")), "pale": dict(HAIR="#f4f4f0", extra=dict(boot="#f4f4f0", halo="#ffffff", wheel="#e8e8e0", wheel_eye="#8a4a1e"))})
SPECIES["norn_elf"] = dict(
    build="standard", outfit=dict(top=["kimono"], bottom="hakama", colors=dict(kimono="#c8bca8", kimono_trim="#5a4a3a", obi="#5a4a3a", cloth2="#a89a84")),
    hair="braid", bangs="parted", ears=None, legs="bare", foot="shoe",
    pal=dict(SKIN=skin("fair"), HAIR="#b8b4ac", FUR="#b8b4ac", LIGHT="#e8e4dc", MARK="#6a665e", EYE="#3a5a7a", CLOTH="#c8bca8", TRIM="#5a4a3a", extra=dict(boot="#5a4a3a")),
    variants={"past": dict(HAIR="#e8e4dc", extra=dict(boot="#5a4a3a")), "present": dict(HAIR="#c8a040", EYE="#3a7a4a", extra=dict(boot="#5a4a3a")),
              "future": dict(HAIR="#3a3a48", EYE="#8a4ac8", extra=dict(boot="#2a2a34")), "red": dict(HAIR="#a83a2a", extra=dict(boot="#5a2a1e"))})
_declare3, _paint3, _build3 = declare_hook, paint_hook, build_hook


def declare_hook(sp, d):
    out = list(_declare3(sp, d) or [])
    if d.get("wheel"):
        out += [("wheel_h", 18, 1, 1), ("wheel_v", 1, 18, 1), ("wheel_eye", 1.5, 1.5, .25)]
    return out


def paint_hook(pt, pal, d):
    _paint3(pt, pal, d)
    if d.get("wheel"):
        rim, iris = G.shades(pal.extra["wheel"]), G.shades(pal.extra["wheel_eye"])
        for p in ("wheel_h", "wheel_v"):
            pt(p, "all", lambda f, x, y, w, h: pick(rim, 0.7, x, y))
        pt("wheel_eye", "all", lambda f, x, y, w, h: pick(iris, 0.3, x, y) if abs(x - w // 2) < 2 and abs(y - h // 2) < 2 else (248, 244, 232, 255))


def build_hook(r, g, d):
    _build3(r, g, d)
    if d.get("wheel"):                                   # a square ring of eyes behind her, turning
        cy, z = 17.0, g.z + 4.0
        eyes = [cube("wheel_eye", [x - 0.75, y - 0.75, z - 0.4]) for x, y in ((-6, cy + 8.5), (0, cy + 8.5), (6, cy + 8.5), (-6, cy - 8.5), (0, cy - 8.5), (6, cy - 8.5), (-8.5, cy - 4), (-8.5, cy + 4), (8.5, cy - 4), (8.5, cy + 4))]
        r.add("hair_wheel", "root", [0, cy, z], [cube("wheel_h", [-9, cy + 8, z]), cube("wheel_h", [-9, cy - 9, z]), cube("wheel_v", [-9, cy - 9, z]), cube("wheel_v", [8, cy - 9, z])] + eyes)


# homage looks of the thirtieth wave (POP_CULTURE_VARIANTS.md)
SPECIES["night_elf"]["variants"]["night_warden"] = dict(HAIR="#3a7a6a", CLOTH="#3a2a5a", TRIM="#c8c8d8", SKIN=skin("lilac"))


SPECIES["dark_elf"]["variants"]["shadow_ranger"] = dict(HAIR="#f0f0f4", SKIN="#3a3444", CLOTH="#1e1e2a", TRIM="#a8a8c8", EYE="#a858f0")   # homage look of the thirty-sixth wave (POP_CULTURE_VARIANTS.md)


_declare0, _paint0, _build0 = declare_hook, paint_hook, build_hook


def declare_hook(sp, d):                                 # thirty-sixth wave: the gnome's tall pointed hat
    out = _declare0(sp, d) or []
    return out + ([("gn_hat_a", 9.5, 3, 9.5), ("gn_hat_b", 7, 3.5, 7), ("gn_hat_c", 4.5, 3.5, 4.5), ("gn_hat_d", 2, 3, 2)] if d.get("gnome_hat") else [])


def paint_hook(pt, pal, d):
    _paint0(pt, pal, d)
    if d.get("gnome_hat"):
        for p in ("gn_hat_a", "gn_hat_b", "gn_hat_c", "gn_hat_d"):
            pt(p, "all", lambda f, x, y, w, h: pick(pal.CLOTH, 0.5 + (noise(x, y, 51) - 0.5) * 0.12 - 0.04 * (y % 4 == 0), x, y))


def build_hook(r, g, d):
    _build0(r, g, d)
    if d.get("gnome_hat"):
        hy, z = g.hy, g.z
        r.add("hair_gnome_hat", "head", [0, hy + 8, z], [cube("gn_hat_a", [-4.75, hy + 6.5, -4.75 + z]), cube("gn_hat_b", [-3.5, hy + 9.5, -3.5 + z]),
                                                          cube("gn_hat_c", [-2.25, hy + 13, -2.25 + z]), cube("gn_hat_d", [-1, hy + 16.5, -1 + z])])


if __name__ == "__main__":
    F.run_family("elf", SPECIES, declare_hook, paint_hook, build_hook, anim_extra)
