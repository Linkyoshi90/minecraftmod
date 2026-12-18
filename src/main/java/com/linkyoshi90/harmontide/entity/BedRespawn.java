package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.HarmontideConfig;
import com.linkyoshi90.harmontide.HarmontideMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Friends come back (2026-12-18, the friendsRespawn option, on by default): a harpy, frog or girl who dies (after Fainting, if that's on)
 * comes back at the bed or respawn anchor of the online friend who likes her best, the way a player does: whole, with what she carried,
 * dropping nothing where she fell (she doesn't die: she slips away in a puff, and every friend hears she'll be at the bed). She waits for that spot to be loaded. /kill is still the end of her, and so is a friend with no bed.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID)
public final class BedRespawn extends SavedData {
    private static final String NAME = "harmontide_respawns";

    private record Waiting(CompoundTag girl, UUID girlId, UUID owner) {}

    private final List<Waiting> waiting = new ArrayList<>();

    public static BedRespawn get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(BedRespawn::new, BedRespawn::load, null), NAME);
    }

    /** The online friend she likes best, with a bed or anchor to come back to; null if there's none. */
    @Nullable
    public static ServerPlayer ownerOf(Mob mob) {
        if (!(mob instanceof Bonded bonded) || !(mob.level() instanceof ServerLevel level)) return null;
        ServerPlayer best = null;
        int most = Orders.AFFECTION - 1;
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            int a = bonded.getAffection(p);
            if (a > most && p.getRespawnPosition() != null) {
                most = a;
                best = p;
            }
        }
        return best;
    }

    /**
     * Right after Fainting (which goes first, if it's on): instead of dying she's saved whole and slips away in a puff, to wake at her
     * friend's bed. The death is cancelled, so nothing that marks a friend lost (the memorial poppy, widowhood, drops) happens.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !HarmontideConfig.friendsRespawn() || !(event.getEntity() instanceof Mob mob) || !(mob instanceof Bonded)
                || !(mob.level() instanceof ServerLevel level) || event.getSource().is(DamageTypes.GENERIC_KILL)) return;
        ServerPlayer owner = ownerOf(mob);
        if (owner == null) return;
        mob.setHealth(mob.getMaxHealth());                                     // whole again
        mob.clearFire();
        mob.removeAllEffects();
        mob.fallDistance = 0;
        mob.hurtTime = 0;
        mob.deathTime = 0;
        mob.stopRiding();
        mob.ejectPassengers();
        CompoundTag saved = new CompoundTag();
        if (!mob.saveAsPassenger(saved)) return;
        event.setCanceled(true);
        BedRespawn data = get(level.getServer());
        data.waiting.add(new Waiting(saved, mob.getUUID(), owner.getUUID()));
        data.setDirty();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 16, 0.3, 0.4, 0.3, 0.02);
        Component message = Component.translatable("message.harmontide.respawn_waiting", mob.getDisplayName(), mob.getBlockX(), mob.getBlockY(), mob.getBlockZ())
                .withStyle(ChatFormatting.YELLOW);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (((Bonded) mob).getAffection(p) >= Orders.AFFECTION) p.sendSystemMessage(message);
        }
        mob.discard();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 40 != 0) return;
        BedRespawn data = get(event.getServer());
        if (!data.waiting.isEmpty()) data.respawnDue(event.getServer());
    }

    /** Brings back everyone whose friend is online, with a bed in a loaded spot. How many came back. */
    public int respawnDue(MinecraftServer server) {
        int back = 0;
        for (Iterator<Waiting> it = this.waiting.iterator(); it.hasNext(); ) {
            Waiting w = it.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(w.owner());
            if (owner == null || owner.getRespawnPosition() == null) continue;
            ServerLevel level = server.getLevel(owner.getRespawnDimension());
            BlockPos bed = owner.getRespawnPosition();
            if (level == null || !level.isLoaded(bed)) continue;
            boolean stillHere = false;                                         // her body may still be fading where she fell
            for (ServerLevel l : server.getAllLevels()) if (l.getEntity(w.girlId()) != null) stillHere = true;
            if (stillHere) continue;
            Entity entity = EntityType.loadEntityRecursive(w.girl(), level, x -> x);
            if (!(entity instanceof Mob mob)) {
                it.remove();
                this.setDirty();
                continue;
            }
            Vec3 at = standUp(level, bed, mob);
            mob.moveTo(at.x, at.y, at.z, mob.getRandom().nextFloat() * 360F, 0);
            mob.setDeltaMovement(Vec3.ZERO);
            if (!level.addFreshEntity(mob)) continue;
            it.remove();
            this.setDirty();
            back++;
            level.playSound(null, mob.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.NEUTRAL, 0.6F, 1.3F);
            owner.sendSystemMessage(Component.translatable("message.harmontide.respawned", mob.getDisplayName()).withStyle(ChatFormatting.GREEN));
        }
        return back;
    }

    private static Vec3 standUp(ServerLevel level, BlockPos bed, Mob mob) {
        BlockState state = level.getBlockState(bed);
        if (state.getBlock() instanceof BedBlock) {
            var spot = BedBlock.findStandUpPosition(mob.getType(), level, bed, state.getValue(BedBlock.FACING), mob.getYRot());
            if (spot.isPresent()) return spot.get();
        }
        return Vec3.atBottomCenterOf(bed.above());
    }

    public boolean isWaiting(UUID girl) {
        for (Waiting w : this.waiting) if (w.girlId().equals(girl)) return true;
        return false;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Waiting w : this.waiting) {
            CompoundTag e = new CompoundTag();
            e.put("Girl", w.girl());
            e.putUUID("Id", w.girlId());
            e.putUUID("Owner", w.owner());
            list.add(e);
        }
        tag.put("Waiting", list);
        return tag;
    }

    private static BedRespawn load(CompoundTag tag, HolderLookup.Provider registries) {
        BedRespawn data = new BedRespawn();
        for (Tag t : tag.getList("Waiting", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            data.waiting.add(new Waiting(e.getCompound("Girl"), e.getUUID("Id"), e.getUUID("Owner")));
        }
        return data;
    }
}
