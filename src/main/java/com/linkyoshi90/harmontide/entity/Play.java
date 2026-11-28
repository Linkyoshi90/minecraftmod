package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Standalone adult scenes. They do not conceive, they do not use the bed poses, and the young stay out.
 * A son does not get her wording. Animals are not part of this. While the belt is locked, sex scenes refuse.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID)
public final class Play {
    public static final String BELT = "PlayBelt";
    private static final String HELD = "PlayHeld";
    private static final String PIN = "PlayPinned";
    private static final String OLD_SCALE = "PlayOldScale";

    public enum Kind {
        PILLORY, SPANK, GLORY, EXAM, TOY, STAGE,
        COIL, SWALLOW, ENGULF, TENTACLE, SILK, TIE, FLIGHT, BREATH, KNOT,
        TRANCE, BLINDFOLD, TEASE, STATUE, WAX, GIANT
    }

    public static final class Scene {
        public final Kind kind;
        public final UUID player;
        public final UUID mob;
        @Nullable public final BlockPos pos;
        public final int limit;
        public final boolean alt;
        public int ticks;
        public double sx, sy, sz, lx, ly, lz;
        public float yaw;
        public int count;

        public Scene(Kind kind, UUID player, UUID mob, @Nullable BlockPos pos, int limit, boolean alt) {
            this.kind = kind;
            this.player = player;
            this.mob = mob;
            this.pos = pos;
            this.limit = limit;
            this.alt = alt;
        }
    }

    private static final Map<UUID, Scene> BY_PLAYER = new HashMap<>();
    private static final Map<UUID, Scene> BY_MOB = new HashMap<>();
    private static final Map<UUID, UUID> SCALED = new HashMap<>();

    private Play() {}

    public static boolean locked(Player player) {
        return player != null && player.getPersistentData().getBoolean(BELT);
    }

    public static void setLocked(Player player, boolean on) {
        player.getPersistentData().putBoolean(BELT, on);
    }

    public static boolean holds(Player player) {
        return player != null && BY_PLAYER.containsKey(player.getUUID());
    }

    public static boolean busy(Mob mob) {
        return mob != null && BY_MOB.containsKey(mob.getUUID());
    }

    public static boolean scaled(Mob mob) {
        return mob != null && SCALED.containsKey(mob.getUUID());
    }

    /** Grown, a friend or a wife, and not one of the men. The young fail {@link Bonded#canShareBed}. */
    public static boolean girl(Mob mob, Player player) {
        if (!Nsfw.on() || !(mob instanceof Bonded bonded) || player == null) return false;
        if (!mob.isAlive() || mob.isBaby() || !player.isAlive() || player.isSpectator() || Nsfw.man(mob)) return false;
        if (!bonded.canShareBed()) return false;
        if (Marriage.married(mob, player)) return true;
        return bonded.getAffection(player) >= Orders.AFFECTION;
    }

    /** Sex with his grown daughter still needs a condom in hand. Nothing here conceives, and the condom is not used up. */
    public static boolean covered(ServerLevel level, Mob mob, ServerPlayer player) {
        if (Condom.allows(mob, player)) return true;
        Condom.mention(level, mob, player);
        return false;
    }

    @Nullable
    public static GirlSpecies.Family family(Mob mob) {
        if (mob instanceof AbstractMonsterGirl girl) return girl.getSpecies().family();
        return null;
    }

    public static boolean dareBody(Mob mob) {
        if (mob instanceof AbstractHarpy) return true;
        GirlSpecies.Family family = family(mob);
        return family == GirlSpecies.Family.LAMIA || family == GirlSpecies.Family.SLIME
                || family == GirlSpecies.Family.DRAGON || family == GirlSpecies.Family.MERFOLK
                || family == GirlSpecies.Family.ARACHNE || family == GirlSpecies.Family.MOLLUSK
                || family == GirlSpecies.Family.FLORA || family == GirlSpecies.Family.CANID;
    }

    @Nullable
    public static Mob partnerNear(ServerLevel level, Vec3 at, ServerPlayer player, double range) {
        if (!Nsfw.on() || holds(player)) return null;
        Mob best = null;
        double bestDist = range * range;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(range), m -> girl(m, player) && !busy(m))) {
            double dist = mob.distanceToSqr(at);
            if (dist < bestDist) {
                bestDist = dist;
                best = mob;
            }
        }
        return best;
    }

    public static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    public static void bar(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    public static void blush(Mob mob, int ticks) {
        if (mob instanceof Bonded bonded) bonded.blushFor(ticks);
    }

    public static boolean begin(ServerPlayer player, Mob mob, Kind kind, @Nullable BlockPos pos, int limit, boolean alt) {
        if (holds(player) || busy(mob) || !girl(mob, player)) return false;
        Scene scene = new Scene(kind, player.getUUID(), mob.getUUID(), pos == null ? null : pos.immutable(), limit, alt);
        BY_PLAYER.put(player.getUUID(), scene);
        BY_MOB.put(mob.getUUID(), scene);
        mob.setTarget(null);
        mob.getNavigation().stop();
        blush(mob, limit + 40);
        return true;
    }

    @Nullable
    public static Scene scene(Player player) {
        return player == null ? null : BY_PLAYER.get(player.getUUID());
    }

    public static void finish(MinecraftServer server, Scene scene) {
        if (BY_PLAYER.get(scene.player) != scene) return;
        BY_PLAYER.remove(scene.player);
        BY_MOB.remove(scene.mob);
        ServerPlayer player = server.getPlayerList().getPlayer(scene.player);
        if (player != null) unpin(player);
        Mob mob = mob(server, scene.mob);
        if (mob != null) unpin(mob);
    }

    @Nullable
    public static Mob mob(MinecraftServer server, UUID id) {
        if (id == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof Mob mob) return mob;
        }
        return null;
    }

    public static void pin(ServerPlayer player, double x, double y, double z, float yaw, boolean lie) {
        player.getPersistentData().putBoolean(HELD, true);
        player.stopRiding();
        player.setSprinting(false);
        player.setDeltaMovement(Vec3.ZERO);
        player.moveTo(x, y, z, yaw, lie ? 30.0F : 0.0F);
        player.setYHeadRot(yaw);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 6, false, false, true));
        if (lie) {
            player.setSwimming(true);
            player.setPose(Pose.SWIMMING);
        }
    }

    public static void unpin(ServerPlayer player) {
        if (player == null || !player.getPersistentData().getBoolean(HELD)) return;
        player.getPersistentData().remove(HELD);
        player.setSwimming(false);
        player.setDeltaMovement(Vec3.ZERO);
        if (player.getPose() == Pose.SWIMMING) player.setPose(Pose.STANDING);
    }

    public static void pin(Mob mob, double x, double y, double z, float yaw) {
        mob.getPersistentData().putBoolean(PIN, true);
        mob.noPhysics = true;
        mob.setDeltaMovement(Vec3.ZERO);
        mob.getNavigation().stop();
        mob.moveTo(x, y, z, yaw, 0.0F);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        mob.fallDistance = 0.0F;
    }

    public static void unpin(Mob mob) {
        if (mob == null || !mob.getPersistentData().getBoolean(PIN)) return;
        mob.getPersistentData().remove(PIN);
        mob.noPhysics = false;
        mob.setDeltaMovement(Vec3.ZERO);
    }

    public static void scale(net.minecraft.world.entity.LivingEntity entity, double value) {
        var attr = entity.getAttribute(Attributes.SCALE);
        if (attr == null) return;
        if (!entity.getPersistentData().contains(OLD_SCALE)) {
            entity.getPersistentData().putDouble(OLD_SCALE, attr.getBaseValue());
        }
        attr.setBaseValue(value);
        if (entity instanceof Mob mob) SCALED.put(mob.getUUID(), entity.getUUID());
    }

    public static void unscale(net.minecraft.world.entity.LivingEntity entity) {
        if (!entity.getPersistentData().contains(OLD_SCALE)) return;
        var attr = entity.getAttribute(Attributes.SCALE);
        if (attr != null) attr.setBaseValue(entity.getPersistentData().getDouble(OLD_SCALE));
        entity.getPersistentData().remove(OLD_SCALE);
        if (entity instanceof Mob mob) SCALED.remove(mob.getUUID());
    }

    public static float face(double dx, double dz) {
        return (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
    }

    public static Vec3 front(BlockPos pos, net.minecraft.core.Direction facing, double dist) {
        return Vec3.atBottomCenterOf(pos).add(facing.getStepX() * dist, 0.0, facing.getStepZ() * dist);
    }

    /** Solid ground at or below the point, or the point itself when nothing is near. */
    public static double ground(ServerLevel level, double x, double y, double z) {
        int min = level.getMinBuildHeight();
        int top = Mth.floor(y);
        for (int at = top; at > top - 20 && at > min; at--) {
            BlockPos feet = BlockPos.containing(x, at, z);
            if (level.getBlockState(feet).blocksMotion() && !level.getBlockState(feet.above()).blocksMotion()) return at + 1.0;
        }
        return y;
    }

    @SubscribeEvent
    public static void onServer(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        PlayFurniture.tick(server);
        PlayActs.tick(server);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !holds(player)) unscale(player);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) return;
        if (mob.getPersistentData().getBoolean(PIN) && !busy(mob)) unpin(mob);
        if (mob.getPersistentData().contains(OLD_SCALE) && !scaled(mob)) unscale(mob);
        PlayActs.resume(mob);
    }
}
