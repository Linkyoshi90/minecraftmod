# Scout board: places to scout and their fail chances

Fill in the **Fail %** column (my suggestion is already there; change any number). On a failed trip the scout comes back
with a small part of that pool, from its cheaper items only. Once you've set the numbers, these tables become the board's settings.

## Biomes (the scout loot we already have, `entity/Scouting.LANDS`)

Biomes are grouped by name: each group shares one pool. The **last item is the rare find** (more likely at higher friendship).
Modded biomes fall into a group by the same name words (any `*_forest` is Forest, and so on).

| Pool | Biomes it covers | Loot | Fail % |
|---|---|---|---|
| Plains (fallback) | plains, the_void, any modded biome that matches nothing | wheat seeds, wheat, leather, oak log, flint, *gold nugget* | 5 |
| Forest | forest, birch_forest, old_growth_birch_forest, windswept_forest | oak log, birch log, apple, stick, honeycomb, *golden apple* | 5 |
| Cherry & meadow | cherry_grove, meadow, flower_forest, sunflower_plains | cherry log, pink petals, honeycomb, poppy, dandelion, *amethyst shard* | 5 |
| River & beach | river, frozen_river, beach, snowy_beach, stony_shore | clay ball, sand, sugar cane, cod, gravel, *turtle scute* | 5 |
| Savanna | savanna, savanna_plateau, windswept_savanna | acacia log, wheat, leather, short grass, *emerald* | 10 |
| Taiga | taiga, old_growth_pine_taiga, old_growth_spruce_taiga | spruce log, sweet berries, fern, podzol, leather, *emerald* | 10 |
| Desert | desert | sand, cactus, sandstone, dead bush, *gold ingot* | 15 |
| Hills | windswept_hills, windswept_gravelly_hills | cobblestone, raw copper, coal, raw iron, *emerald* | 15 |
| Mushroom | mushroom_fields | red/brown mushroom, mycelium, mushroom stew, *golden carrot* | 10 |
| Swamp | swamp, mangrove_swamp | mud, lily pad, vine, slime ball, mangrove propagule, *emerald* | 15 |
| Jungle | jungle, sparse_jungle, bamboo_jungle | bamboo, cocoa beans, melon slice, jungle log, vine, *gold nugget* | 15 |
| Dark forest | dark_forest | dark oak log, red mushroom, cobweb, bone, *emerald* | 20 |
| Badlands | badlands, eroded_badlands, wooded_badlands | red sand, terracotta, gold nugget, dead bush, *raw gold* | 15 |
| Snow & ice | snowy_plains, snowy_taiga, snowy_slopes, grove, ice_spikes, frozen_peaks, jagged_peaks, stony_peaks | snowball, ice, packed ice, spruce log, rabbit hide, *blue ice* | 20 |
| Ocean | ocean, deep/warm/lukewarm/cold/frozen oceans | kelp, prismarine shard, prismarine crystals, sea pickle, seagrass, *nautilus shell* | 20 |
| Lush caves | lush_caves | glow berries, moss block, azalea, spore blossom, clay ball, *lapis lazuli* | 15 |
| Dripstone | dripstone_caves | pointed dripstone, dripstone block, raw copper, raw iron, *diamond* | 25 |
| Deep dark | deep_dark | sculk, echo shard, bone, amethyst shard, *echo shard* | 50 |
| Nether | nether_wastes, soul_sand_valley, basalt_deltas | quartz, glowstone dust, magma cream, blaze powder, soul sand, *ancient debris* | 40 |
| Nether forests | crimson_forest, warped_forest | crimson fungus, warped fungus, weeping vines, shroomlight, nether wart, *ancient debris* | 35 |
| The End | the_end, end_highlands, end_midlands, end_barrens, small_end_islands | chorus fruit, end stone, ender pearl, *shulker shell* | 45 |

Small oddities you may want fixed while we're here: **stony_peaks** lands in Snow & ice (the word "peaks"), and **snowy_beach / frozen_river**
land in River & beach rather than Snow & ice. **Deep dark** has echo shard twice (common *and* rare).

## Vanilla structures (their real chest loot tables)

| Structure | Loot table(s) | Main loot | Fail % |
|---|---|---|---|
| Village (plains/desert/savanna/snowy/taiga house) | `village/village_*_house` | bread, crops, saplings, flowers, books, an emerald or two | 5 |
| Village workshops | `village/village_{weaponsmith,toolsmith,armorer,cartographer,mason,fisher,fletcher,butcher,tannery,shepherd,temple}` | iron gear, tools, maps, arrows, meat, leather, wool, emeralds, rarely diamonds | 5 |
| Igloo | `igloo_chest` | apples, coal, gold nuggets, stone axe, emerald, *golden apple* | 10 |
| Ruined portal | `ruined_portal` | obsidian, flint & steel, gold nuggets/ingots, golden tools and armour, glistering melon, *enchanted golden apple, gold block, lodestone* | 15 |
| Shipwreck (map) | `shipwreck_map` | buried treasure map, paper, feathers, compass, clock, coast trim | 10 |
| Shipwreck (supplies) | `shipwreck_supply` | paper, potatoes, carrots, wheat, coal, gunpowder, TNT, leather armour, suspicious stew | 10 |
| Shipwreck (treasure) | `shipwreck_treasure` | iron, gold, emeralds, diamonds, lapis, XP bottles | 20 |
| Buried treasure | `buried_treasure` | *heart of the sea*, iron, gold, emeralds, diamonds, TNT, prismarine crystals | 25 |
| Ocean ruins (small) | `underwater_ruin_small` | coal, stone axe, rotten flesh, wheat, emerald, treasure map | 15 |
| Ocean ruins (big) | `underwater_ruin_big` | gold, emerald, golden apple, fishing rod, enchanted book, treasure map | 25 |
| Desert pyramid | `desert_pyramid` | bones, rotten flesh, gold, iron, emeralds, diamonds, saddle, horse armour, enchanted books, dune trim, *enchanted golden apple* | 30 |
| Jungle temple | `jungle_temple` | bamboo, bones, gold, iron, emeralds, diamonds, saddle, horse armour, enchanted book, wild trim | 30 |
| Pillager outpost | `pillager_outpost` | crossbow, arrows, wheat, carrots, potatoes, dark oak logs, iron, XP bottles, goat horn, sentry trim | 35 |
| Dungeon (spawner room) | `simple_dungeon` | bones, gunpowder, string, bread, iron, gold, saddle, music discs, name tag, golden apple, enchanted book | 25 |
| Mineshaft | `abandoned_mineshaft` | rails, torches, coal, iron, gold, lapis, redstone, diamonds, name tag, golden apple, glow berries | 25 |
| Stronghold (corridor/crossing) | `stronghold_corridor`, `stronghold_crossing` | ender pearls, iron, gold, redstone, diamonds, bread, apples, iron gear, saddle, horse armour, enchanted book, eye trim | 40 |
| Stronghold library | `stronghold_library` | books, paper, empty maps, compass, enchanted books | 40 |
| Woodland mansion | `woodland_mansion` | lead, name tag, gold, bread, music discs, golden apple, diamond chestplate/hoe, enchanted books, vex trim, *enchanted golden apple* | 50 |
| Trial chambers (supplies) | `trial_chambers/supply`, `corridor`, `entrance`, `intersection_barrel` | arrows, potions, baked potato, glow berries, bamboo, candles, tuff, scaffolding, emeralds, honeycomb | 30 |
| Trial chambers (vault rewards) | `trial_chambers/reward*`, `intersection` | emeralds, diamonds, crossbow, ominous bottle, wind charges, flow/bolt trims, mineral blocks, *heavy core / enchanted golden apple* | 50 |
| Ancient city | `ancient_city`, `ancient_city_ice_box` | echo shards, sculk catalyst/sensor, disc fragment, swift sneak book, diamond leggings/hoe, ward & silence trims, *enchanted golden apple*, ice box food | 65 |
| Nether fortress | `nether_bridge` | gold, iron, diamonds, golden sword/chestplate, nether wart, obsidian, saddle, horse armour, rib trim | 45 |
| Bastion (bridge) | `bastion_bridge` | lodestone, crossbow, spectral arrows, gilded blackstone, crying obsidian, gold | 50 |
| Bastion (hoglin stable) | `bastion_hoglin_stable` | diamond shovel/pick, netherite scrap, ancient debris, saddle, gold blocks, golden carrots, nether plants | 50 |
| Bastion (other) | `bastion_other` | crossbows, netherite scrap, ancient debris, magma cream, crying obsidian, pigstep disc, gold | 50 |
| Bastion treasure room | `bastion_treasure` | netherite ingot/scrap, ancient debris, gold blocks, diamonds, diamond gear, snout trim, *enchanted golden apple* | 65 |
| End city | `end_city_treasure` | diamonds, iron, gold, emeralds, enchanted diamond/iron gear, saddle, horse armour, spire trim (no elytra: that's an item frame, not loot) | 60 |

## Harmontide structures (`data/harmontide/loot_table/chests`)

| Structure | Main loot | Fail % |
|---|---|---|
| Wayside inn | apple, baked potato, bread, cake, cooked beef, honey bottle, milk, map, emerald | 5 |
| Centaur camp | apple, bread, carrot, golden carrot, arrows, bow, lead, leather, saddle | 15 |
| Oasis | melon, sugar cane, books, clock, compass, lapis, gold, emerald, golden apple, diamond | 20 |
| Order chapel | bread, candles, books, gold nuggets, golden apple, holy water, splash holy water | 30 |
| Graveyard | bones, candles, soul lantern, books, gold nuggets, iron, emerald, golden apple, music disc 13 | 30 |
| Merfolk grotto | tropical fish, sea pickle, prismarine, nautilus shell, turtle scute, books, gold, emerald, trident, *heart of the sea* | 30 |
| Labyrinth | wheat, string, milk, books, iron, gold, saddle, golden horse armour, golden apple, diamond | 40 |
| Sky island | apple, feathers, firework rockets, phantom membrane, books, amethyst, emerald, *elytra* | 45 |
| Realm shrine | purple candles, weepcap, heartfruit, heartfruit tart, books, amethyst, gold, emerald, realm censer | 35 |
| Realm manor | weepcap, heartfruit, books, amethyst, gold, realm silver ingot/sword, realm censer | 45 |
| Demon spire (library) | paper, books, writable book, lapis, amethyst, XP bottles, heartfruit | 45 |
| Demon spire (treasury) | gold, emerald, diamond, golden apple, heartfruit, realm silver ingot/sword, realm censer, netherite scrap, *enchanted golden apple* | 60 |
| Dragon lair | gold nuggets/ingots, raw gold, amethyst, emerald, diamond, golden helmet/sword, golden apple, *enchanted golden apple* | 60 |

## Open questions (answer whichever you like; otherwise I'll go with the default in brackets)

- Should a place only be pickable once the scout (or anyone) has found it? (No: everything is on the board from the start.)
- Does the success roll get better with friendship? (Yes: up to a quarter less likely to fail at 100 friendship.)
- How long is a board trip? (Same as a scout pack trip; a forever scout keeps posting from the chosen place.)
- Structures from other mods: list their chest loot tables on the board automatically, at a default fail %? (Yes, 30%.)
