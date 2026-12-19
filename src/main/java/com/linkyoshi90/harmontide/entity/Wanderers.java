package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.block.PostBoxBlockEntity;
import com.linkyoshi90.harmontide.item.ComebackLetterItem;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Friends sent off for good with a forever scout pack (2026-12-18). She leaves the world (saved whole, here) and the pack becomes her
 * comeback letter. Now and then, between a quarter of a day and a day and a half apart, she posts home what she found in the lands her
 * kind lives in (Scouting.homeBiome and Scouting.finds, as a scout's pack holds) into one of her friend's post boxes (block/PostBoxBlockEntity),
 * waiting while none of them is loaded. Her letter left in a post box for a day brings her home beside it.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID)
public final class Wanderers extends SavedData {
    private static final String NAME = "harmontide_wanderers";
    public static final long MIN_GAP = 6000L, MAX_GAP = 36000L;
    /** Retried this often while none of her friend's post boxes is loaded or has room. */
    public static final long RETRY = 1200L;

    /** {@code dest}: the scout board's place her pack was set to, or "" for her home biome. */
    private record Away(CompoundTag girl, UUID owner, String name, String biome, int affection, long nextPost, String dest) {}

    private final Map<UUID, Away> away = new LinkedHashMap<>();
    /** Every post box, by owner: dimension and position. */
    private final Map<UUID, Set<String>> boxes = new HashMap<>();

    public static Wanderers get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Wanderers::new, Wanderers::load, null), NAME);
    }

    private static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.asLong();
    }

    public void addBox(UUID owner, ServerLevel level, BlockPos pos) {
        if (this.boxes.computeIfAbsent(owner, k -> new HashSet<>()).add(key(level, pos))) this.setDirty();
    }

    public void removeBox(UUID owner, ServerLevel level, BlockPos pos) {
        Set<String> set = this.boxes.get(owner);
        if (set != null && set.remove(key(level, pos))) this.setDirty();
    }

    public boolean isAway(UUID girl) {
        return this.away.containsKey(girl);
    }

    // --- sending her off --------------------------------------------------------------------------------------------

    /** A grown friend takes the pack and goes for good. Whether she went (the pack, then, is her comeback letter). */
    public static boolean send(Mob mob, Player player, ItemStack pack) {
        if (!(mob.level() instanceof ServerLevel level) || !(mob instanceof Bonded bonded) || mob.isBaby() || mob.isPassenger() || mob.isLeashed()) return false;
        int affection = bonded.getAffection(player);
        if (affection < Orders.AFFECTION) return false;
        CompoundTag saved = new CompoundTag();
        if (!mob.saveAsPassenger(saved)) return false;
        String name = mob.getDisplayName().getString();
        Wanderers data = get(level.getServer());
        long now = level.getServer().overworld().getGameTime();
        ScoutBoard.Destination dest = ScoutBoard.of(level.getServer(), pack);
        data.away.put(mob.getUUID(), new Away(saved, player.getUUID(), name, Scouting.homeBiome(level, mob).location().toString(), affection,
                now + gap(mob.getRandom()), dest == null ? "" : dest.id()));
        data.setDirty();
        ItemStack letter = ComebackLetterItem.of(mob.getUUID(), name);
        pack.shrink(1);
        if (!player.getInventory().add(letter)) player.drop(letter, false);
        level.playSound(null, mob.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("message.harmontide.wanderer_left", mob.getDisplayName()), false);
        mob.discard();
        return true;
    }

    private static long gap(RandomSource random) {
        return MIN_GAP + (long) (random.nextDouble() * (MAX_GAP - MIN_GAP));
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.FOREVER_SCOUT_PACK.get()) || !(event.getTarget() instanceof Mob girl) || !(girl instanceof Bonded)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide && !send(girl, event.getEntity(), stack)) {
            event.getEntity().displayClientMessage(Component.translatable("message.harmontide.wanderer_refused", girl.getDisplayName()), true);
        }
    }

    // --- her post ----------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 0) return;
        Wanderers data = get(server);
        if (!data.away.isEmpty()) data.postDue(server, false);
    }

    /** Sends every parcel that's due (or every one, with {@code now}). How many were posted. */
    public int postDue(MinecraftServer server, boolean now) {
        long time = server.overworld().getGameTime();
        int posted = 0;
        for (Map.Entry<UUID, Away> e : this.away.entrySet()) {
            Away a = e.getValue();
            if (!now && time < a.nextPost()) continue;
            PostBoxBlockEntity box = this.boxFor(server, a.owner());
            long next = time + RETRY;
            if (box != null) {
                RandomSource random = server.overworld().getRandom();
                ResourceKey<Biome> biome = ResourceKey.create(Registries.BIOME, ResourceLocation.parse(a.biome()));
                int rolls = Math.max(2, Scouting.baseRolls(a.affection()) / 2);
                ScoutBoard.Destination dest = ScoutBoard.get(server, a.dest());
                boolean poor = false;
                List<ItemStack> finds;
                if (dest != null) {
                    ScoutBoard.Trip trip = ScoutBoard.trip(server.overworld(), dest, rolls, a.affection(), random, server.getPlayerList().getPlayer(a.owner()));
                    finds = trip.loot();
                    poor = trip.failed();
                } else {
                    finds = Scouting.finds(biome, rolls, a.affection(), random);
                }
                for (ItemStack s : finds) box.post(s);                            // what doesn't fit is lost on the way
                box.getLevel().playSound(null, box.getBlockPos(), SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8F, 1.0F);
                ServerPlayer owner = server.getPlayerList().getPlayer(a.owner());
                if (owner != null) owner.displayClientMessage(Component.translatable(poor ? "message.harmontide.wanderer_posted_poor" : "message.harmontide.wanderer_posted", a.name()), true);
                next = time + gap(random);
                posted++;
            }
            e.setValue(new Away(a.girl(), a.owner(), a.name(), a.biome(), a.affection(), next, a.dest()));
            this.setDirty();
        }
        return posted;
    }

    /** One of the owner's post boxes that's loaded and has a free slot, or null. Forgets boxes that are gone. */
    @Nullable
    private PostBoxBlockEntity boxFor(MinecraftServer server, UUID owner) {
        Set<String> set = this.boxes.get(owner);
        if (set == null) return null;
        List<String> gone = new ArrayList<>();
        PostBoxBlockEntity found = null;
        for (String k : set) {
            int bar = k.lastIndexOf('|');
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(k.substring(0, bar))));
            BlockPos pos = BlockPos.of(Long.parseLong(k.substring(bar + 1)));
            if (level == null || !level.isLoaded(pos)) continue;
            if (!(level.getBlockEntity(pos) instanceof PostBoxBlockEntity box)) {
                gone.add(k);
                continue;
            }
            boolean room = false;
            for (int i = 0; i < box.getContainerSize(); i++) if (box.getItem(i).isEmpty()) room = true;
            if (room) {
                found = box;
                break;
            }
        }
        if (!gone.isEmpty()) {
            set.removeAll(gone);
            this.setDirty();
        }
        return found;
    }

    // --- coming home -------------------------------------------------------------------------------------------------

    /** Her letter has called her: she comes home beside the post box. False if she isn't away (or can't be placed). */
    public boolean comeHome(ServerLevel level, BlockPos box, UUID girl) {
        Away a = this.away.get(girl);
        if (a == null) return false;
        Entity entity = EntityType.loadEntityRecursive(a.girl(), level, x -> x);
        if (!(entity instanceof Mob mob)) return false;
        BlockPos at = box.above();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = box.relative(d);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                at = p;
                break;
            }
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, mob.getRandom().nextFloat() * 360F, 0);
        mob.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        if (!level.addFreshEntity(mob)) return false;
        this.away.remove(girl);
        this.setDirty();
        level.playSound(null, at, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.6F, 1.4F);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(a.owner());
        if (owner != null) {
            Missing.forgive(mob, owner);
            owner.displayClientMessage(Component.translatable("message.harmontide.wanderer_back", mob.getDisplayName()), false);
        }
        return true;
    }

    // --- saving ------------------------------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        this.away.forEach((id, a) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Id", id);
            e.put("Girl", a.girl());
            e.putUUID("Owner", a.owner());
            e.putString("Name", a.name());
            e.putString("Biome", a.biome());
            e.putInt("Affection", a.affection());
            e.putLong("Next", a.nextPost());
            if (!a.dest().isEmpty()) e.putString("Dest", a.dest());
            list.add(e);
        });
        tag.put("Away", list);
        ListTag boxes = new ListTag();
        this.boxes.forEach((owner, set) -> set.forEach(k -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Owner", owner);
            e.putString("Box", k);
            boxes.add(e);
        }));
        tag.put("Boxes", boxes);
        return tag;
    }

    private static Wanderers load(CompoundTag tag, HolderLookup.Provider registries) {
        Wanderers data = new Wanderers();
        for (Tag t : tag.getList("Away", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            data.away.put(e.getUUID("Id"), new Away(e.getCompound("Girl"), e.getUUID("Owner"), e.getString("Name"), e.getString("Biome"),
                    e.getInt("Affection"), e.getLong("Next"), e.getString("Dest")));
        }
        for (Tag t : tag.getList("Boxes", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            data.boxes.computeIfAbsent(e.getUUID("Owner"), k -> new HashSet<>()).add(e.getString("Box"));
        }
        return data;
    }
}
