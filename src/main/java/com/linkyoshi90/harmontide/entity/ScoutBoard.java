package com.linkyoshi90.harmontide.entity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.network.ModPayloads;
import com.linkyoshi90.harmontide.registry.ModComponents;
import com.linkyoshi90.harmontide.registry.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The scout board (2026-12-19, block/ScoutBoardBlock): right-clicked with a scout pack or a forever scout pack, it lets the player pick where
 * the scout goes, from data/harmontide/scout_board/destinations.json (written from scout_board.xlsx by tools/gen_scout_board.py): a biome's
 * pool (Scouting's finds) or a structure's chest loot tables, each with its chance to fail. Other mods' chest loot tables are listed on
 * their own at the file's modded_fail. A friend lowers the chance with friendship (friendship_bonus at 100). A failed trip brings back
 * only a small part of the pool, its cheaper things, fewer of them.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID)
public final class ScoutBoard {
    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final ResourceLocation FILE = HarmontideMod.id("scout_board/destinations.json");
    public static final String MODDED = "modded";

    /** A place to scout: a biome's pool ({@code biome}) or chest loot tables ({@code tables}), and its chance to fail. */
    public record Destination(String id, String group, String name, float fail, @Nullable String biome, List<ResourceLocation> tables) {
        public boolean isBiome() {
            return this.biome != null;
        }
    }

    /** What a pack is set to: the place's id, and its name for the tooltip. */
    public record Target(String id, String name) {
        public static final Codec<Target> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Target::id), Codec.STRING.fieldOf("name").forGetter(Target::name)).apply(i, Target::new));
        public static final StreamCodec<ByteBuf, Target> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Target::id,
                ByteBufCodecs.STRING_UTF8, Target::name, Target::new);
    }

    /** One line on the board, as the client sees it. */
    public record Entry(String id, String group, String name, float fail) {
        public static final StreamCodec<ByteBuf, Entry> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Entry::id,
                ByteBufCodecs.STRING_UTF8, Entry::group, ByteBufCodecs.STRING_UTF8, Entry::name, ByteBufCodecs.FLOAT, Entry::fail, Entry::new);
    }

    /** What a trip brought back, and whether it went badly. */
    public record Trip(List<ItemStack> loot, boolean failed) {}

    private static List<Destination> fromFile = List.of();
    private static float friendshipBonus = 0.25F, moddedFail = 0.30F;
    @Nullable
    private static Map<String, Destination> all;

    private ScoutBoard() {}

    // --- the places ---------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(new SimplePreparableReloadListener<JsonObject>() {
            @Override
            protected JsonObject prepare(ResourceManager manager, ProfilerFiller profiler) {
                var resource = manager.getResource(FILE);
                if (resource.isEmpty()) return new JsonObject();
                try (Reader reader = resource.get().openAsReader()) {
                    return JsonParser.parseReader(reader).getAsJsonObject();
                } catch (Exception e) {
                    LOGGER.warn("Couldn't read the scout board's places ({}): {}", FILE, e.toString());
                    return new JsonObject();
                }
            }

            @Override
            protected void apply(JsonObject json, ResourceManager manager, ProfilerFiller profiler) {
                load(json);
            }
        });
    }

    static void load(JsonObject json) {
        List<Destination> list = new ArrayList<>();
        if (json.has("friendship_bonus")) friendshipBonus = json.get("friendship_bonus").getAsFloat();
        if (json.has("modded_fail")) moddedFail = json.get("modded_fail").getAsFloat();
        if (json.has("destinations")) {
            for (JsonElement el : json.getAsJsonArray("destinations")) {
                JsonObject o = el.getAsJsonObject();
                List<ResourceLocation> tables = new ArrayList<>();
                if (o.has("tables")) for (JsonElement t : o.getAsJsonArray("tables")) tables.add(ResourceLocation.parse(t.getAsString()));
                list.add(new Destination(o.get("id").getAsString(), o.get("group").getAsString(), o.get("name").getAsString(),
                        o.get("fail").getAsFloat(), o.has("biome") ? o.get("biome").getAsString() : null, List.copyOf(tables)));
            }
        }
        fromFile = List.copyOf(list);
        all = null;                                                            // worked out again against the new loot tables
    }

    /** Every place on the board: the file's whose loot tables exist, then other mods' chest loot tables. */
    public static Map<String, Destination> all(MinecraftServer server) {
        if (all != null) return all;
        var known = new java.util.HashSet<>(server.reloadableRegistries().getKeys(Registries.LOOT_TABLE));
        Map<String, Destination> out = new LinkedHashMap<>();
        for (Destination d : fromFile) {
            if (d.isBiome()) {
                out.put(d.id(), d);
                continue;
            }
            List<ResourceLocation> have = d.tables().stream().filter(known::contains).toList();
            if (!have.isEmpty()) out.put(d.id(), new Destination(d.id(), d.group(), d.name(), d.fail(), null, have));
        }
        List<ResourceLocation> modded = known.stream().filter(k -> k.getPath().startsWith("chests/")
                && !k.getNamespace().equals("minecraft") && !k.getNamespace().equals(HarmontideMod.MODID)).sorted().toList();
        for (ResourceLocation k : modded) {
            String id = MODDED + "/" + k.getNamespace() + "/" + k.getPath().substring("chests/".length());
            out.put(id, new Destination(id, MODDED, prettyName(k), moddedFail, null, List.of(k)));
        }
        all = Collections.unmodifiableMap(out);
        return all;
    }

    /** "somemod:chests/ruins/big_vault" -> "Ruins big vault (somemod)". */
    static String prettyName(ResourceLocation table) {
        String path = table.getPath().substring("chests/".length()).replace('/', ' ').replace('_', ' ').trim();
        return (path.isEmpty() ? path : Character.toUpperCase(path.charAt(0)) + path.substring(1)) + " (" + table.getNamespace() + ")";
    }

    @Nullable
    public static Destination get(MinecraftServer server, @Nullable String id) {
        return id == null || id.isEmpty() ? null : all(server).get(id);
    }

    @Nullable
    public static Destination of(MinecraftServer server, ItemStack pack) {
        Target t = pack.get(ModComponents.SCOUT_TARGET.get());
        return t == null ? null : get(server, t.id());
    }

    /** Her chance to fail there: the place's, less up to friendship_bonus of it as her friendship goes to 100. */
    public static float failChance(Destination d, int affection) {
        return Math.max(0.0F, d.fail() * (1.0F - friendshipBonus * Math.min(100, Math.max(0, affection)) / 100.0F));
    }

    // --- choosing on the board ----------------------------------------------------------------------------------------

    public static boolean isPack(ItemStack stack) {
        return stack.is(ModItems.SCOUT_PACK.get()) || stack.is(ModItems.FOREVER_SCOUT_PACK.get());
    }

    /** The board was right-clicked with a pack: show the player the places. */
    public static void open(ServerPlayer player, InteractionHand hand) {
        List<Entry> entries = new ArrayList<>();
        for (Destination d : all(player.getServer()).values()) entries.add(new Entry(d.id(), d.group(), d.name(), d.fail()));
        Target t = player.getItemInHand(hand).get(ModComponents.SCOUT_TARGET.get());
        PacketDistributor.sendToPlayer(player, new ModPayloads.OpenScoutBoard(entries, hand.ordinal(), t == null ? "" : t.id()));
    }

    /** The player picked a place (or "" for her own home, as before the board). */
    public static void choose(ServerPlayer player, int handIndex, String id) {
        InteractionHand hand = InteractionHand.values()[Math.floorMod(handIndex, 2)];
        ItemStack pack = player.getItemInHand(hand);
        if (!isPack(pack) || Scouting.hasFinds(pack)) return;
        if (id.isEmpty()) {
            pack.remove(ModComponents.SCOUT_TARGET.get());
            player.displayClientMessage(Component.translatable("message.harmontide.scout_board_home"), true);
            return;
        }
        Destination d = get(player.getServer(), id);
        if (d == null) return;
        pack.set(ModComponents.SCOUT_TARGET.get(), new Target(d.id(), d.name()));
        player.displayClientMessage(Component.translatable("message.harmontide.scout_board_set", d.name(), Math.round(d.fail() * 100)), true);
    }

    // --- the trip -----------------------------------------------------------------------------------------------------

    /**
     * What a trip to {@code d} brings back: {@code rolls} is the scout's (and her party's) finds, as Scouting counts them. A structure's
     * chest is opened once for every five of those. With {@code post} (a forever scout's parcel) it's one chest, or half the finds.
     */
    public static Trip trip(ServerLevel level, Destination d, int rolls, int affection, RandomSource random, @Nullable Player luck) {
        boolean failed = random.nextFloat() < failChance(d, affection);
        List<ItemStack> loot;
        if (d.isBiome()) {
            ResourceKey<Biome> biome = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(d.biome()));
            loot = failed ? Scouting.finds(biome, Math.max(1, rolls / 4), 0, random)         // a few common things, never the rare one
                    : Scouting.finds(biome, rolls, affection, random);
        } else {
            int chests = failed ? 1 : Math.max(1, Math.round(rolls / 5.0F));
            loot = new ArrayList<>();
            for (int i = 0; i < chests; i++) loot.addAll(open(level, d.tables().get(random.nextInt(d.tables().size())), random, luck));
            if (failed) loot = scraps(loot, random);
            loot = merge(loot);
        }
        return new Trip(loot.size() > Scouting.CAPACITY ? new ArrayList<>(loot.subList(0, Scouting.CAPACITY)) : loot, failed);
    }

    private static List<ItemStack> open(ServerLevel level, ResourceLocation table, RandomSource random, @Nullable Player luck) {
        LootTable loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table));
        LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, luck != null ? luck.position() : Vec3.ZERO);
        if (luck != null) params.withParameter(LootContextParams.THIS_ENTITY, luck).withLuck(luck.getLuck());
        List<ItemStack> out = new ArrayList<>();
        loot.getRandomItems(params.create(LootContextParamSets.CHEST), random.nextLong(), out::add);
        return out;
    }

    /** A failed trip's share: the cheapest third of what was there (two or three stacks at most), each halved. */
    static List<ItemStack> scraps(List<ItemStack> found, RandomSource random) {
        List<ItemStack> sorted = new ArrayList<>(found.stream().filter(s -> !s.isEmpty()).toList());
        Collections.shuffle(sorted, new java.util.Random(random.nextLong()));
        sorted.sort(Comparator.comparingInt(ScoutBoard::value));
        int keep = Math.min(2 + random.nextInt(2), Math.max(1, sorted.size() / 3));
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < Math.min(keep, sorted.size()); i++) {
            ItemStack s = sorted.get(i).copy();
            s.setCount(Math.max(1, s.getCount() / 2));
            out.add(s);
        }
        return out;
    }

    private static final TagKey<Item> GEMS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "gems"));
    private static final TagKey<Item> INGOTS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ingots"));
    private static final TagKey<Item> STORAGE = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "storage_blocks"));

    /** A rough worth, to tell the cheap things in a chest from the good ones. */
    static int value(ItemStack s) {
        int v = s.getRarity().ordinal() * 4;
        if (s.isEnchanted() || s.has(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS)) v += 4;
        if (s.getMaxStackSize() == 1) v += 3;
        else if (s.getMaxStackSize() <= 16) v += 1;
        if (s.is(GEMS) || s.is(STORAGE)) v += 4;
        else if (s.is(INGOTS)) v += 2;
        return v;
    }

    private static List<ItemStack> merge(List<ItemStack> in) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : in) {
            if (s.isEmpty()) continue;
            ItemStack rest = s.copy();
            for (ItemStack held : out) {
                if (!ItemStack.isSameItemSameComponents(held, rest)) continue;
                int move = Math.min(rest.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(move);
                rest.shrink(move);
                if (rest.isEmpty()) break;
            }
            if (!rest.isEmpty()) out.add(rest);
        }
        return out;
    }

    public static String percent(float fail) {
        return String.format(Locale.ROOT, "%d%%", Math.round(fail * 100));
    }
}
