package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.item.PlayItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Body and item scenes. They do not conceive, and they do not use the bed poses. */
public final class PlayActs {
    private static final String COLLAR = "PlayCollar";
    private static final String COLLAR_CMD = "PlayCollarCmd";
    private static final String COLLAR_UNTIL = "PlayCollarUntil";
    private static final String INK = "PlayInk";
    private static final String INK_UNTIL = "PlayInkUntil";
    private static final String NEED = "PlayNeed";
    private static final String NEED_TOLD = "PlayNeedTold";
    private static final Map<UUID, UUID> COLLARS = new HashMap<>();
    private static final String INK_BY = "PlayInkBy";
    private static final Map<UUID, Long> SWELL = new HashMap<>();
    private static final Map<UUID, Long> INKED = new HashMap<>();

    private PlayActs() {}

    public static boolean handles(PlayItem.Kind kind, Mob mob) {
        if (!(mob instanceof Bonded) || mob.isBaby() || Nsfw.man(mob)) return false;
        if (kind == PlayItem.Kind.SWELL) return Play.family(mob) == GirlSpecies.Family.SLIME;
        if (kind == PlayItem.Kind.DARE) return Play.dareBody(mob);
        return true;
    }

    public static void resume(Mob mob) {
        if (mob.getPersistentData().hasUUID(COLLAR)) COLLARS.put(mob.getUUID(), mob.getPersistentData().getUUID(COLLAR));
        if (mob.getPersistentData().contains(INK)) INKED.put(mob.getUUID(), mob.getPersistentData().getLong(INK_UNTIL));
    }

    public static boolean use(PlayItem.Kind kind, ServerPlayer player, Mob mob) {
        if (!Nsfw.on()) {
            Play.bar(player, "message.harmontide.play.closed");
            return false;
        }
        if (!Play.girl(mob, player)) {
            Play.bar(player, "message.harmontide.play.nobody");
            return false;
        }
        if (kind == PlayItem.Kind.BELT && player.isShiftKeyDown() && Play.locked(player)) {
            belt(player, mob);
            return true;
        }
        if (Play.holds(player) || Play.busy(mob)) {
            Play.bar(player, "message.harmontide.play.busy");
            return false;
        }
        return switch (kind) {
            case ROPE -> rope(player, mob);
            case CANDLE -> start(player, mob, Play.Kind.WAX, 120, false, "message.harmontide.play.wax");
            case BRUSH -> ink(player, mob);
            case BLINDFOLD -> blindfold(player, mob);
            case FOCUS -> start(player, mob, Play.Kind.TRANCE, 200, false, "message.harmontide.play.trance");
            case BELT -> belt(player, mob);
            case GIANTESS -> giant(player, mob);
            case STONE -> start(player, mob, Play.Kind.STATUE, 160, false, "message.harmontide.play.statue");
            case COLLAR -> collar(player, mob);
            case DARE -> dare(player, mob);
            case SWELL -> swell(player, mob);
        };
    }

    public static void tick(MinecraftServer server) {
        for (Play.Scene scene : held(server)) {
            ServerPlayer player = server.getPlayerList().getPlayer(scene.player);
            Mob mob = Play.mob(server, scene.mob);
            if (player == null || mob == null || !player.isAlive() || !mob.isAlive() || player.level() != mob.level()
                    || !(player.level() instanceof ServerLevel level)) {
                if (player != null && mob != null) cleanup(player, mob, scene);
                else if (mob != null && (scene.kind == Play.Kind.GIANT || scene.kind == Play.Kind.ENGULF)) Play.unscale(mob);
                Play.finish(server, scene);
                continue;
            }
            if (mob.getLastHurtByMob() == player && mob.hurtTime > 0) {
                cleanup(player, mob, scene);
                Play.say(player, "message.harmontide.play.stopped", mob.getDisplayName());
                Play.finish(server, scene);
                continue;
            }
            boolean done = step(level, player, mob, scene);
            if (done || ++scene.ticks >= scene.limit) {
                cleanup(player, mob, scene);
                Play.finish(server, scene);
            }
        }
        long now = server.overworld().getGameTime();
        tickCollars(server, now);
        tickSwell(server, now);
        tickInk(server, now);
        if (!GameTestHooks.isGametestServer() && Nsfw.on()) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) need(player);
        }
    }

    private static java.util.List<Play.Scene> held(MinecraftServer server) {
        java.util.List<Play.Scene> list = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Play.Scene scene = Play.scene(player);
            if (scene != null && !furniture(scene.kind)) list.add(scene);
        }
        return list;
    }

    private static boolean furniture(Play.Kind kind) {
        return kind == Play.Kind.PILLORY || kind == Play.Kind.SPANK || kind == Play.Kind.GLORY
                || kind == Play.Kind.EXAM || kind == Play.Kind.TOY || kind == Play.Kind.STAGE;
    }

    private static boolean step(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        return switch (scene.kind) {
            case COIL, TIE, TENTACLE, TEASE -> close(level, player, mob, scene, 0.7);
            case SWALLOW -> swallow(level, player, mob, scene);
            case ENGULF -> engulf(level, player, mob, scene);
            case SILK -> silk(level, player, mob, scene);
            case FLIGHT -> flight(level, player, mob, scene);
            case BREATH -> breath(level, player, mob, scene);
            case KNOT -> close(level, player, mob, scene, 0.45);
            case TRANCE -> trance(level, player, mob, scene);
            case BLINDFOLD -> blind(level, player, mob, scene);
            case STATUE -> statue(level, player, mob, scene);
            case WAX -> wax(level, player, mob, scene);
            case GIANT -> giantStep(player, mob, scene);
            default -> false;
        };
    }

    private static boolean dare(ServerPlayer player, Mob mob) {
        boolean alt = player.isShiftKeyDown();
        GirlSpecies.Family family = Play.family(mob);
        if (family == GirlSpecies.Family.LAMIA) {
            if (alt) return swallow(player, mob, "message.harmontide.play.swallow.lamia");
            return start(player, mob, Play.Kind.COIL, 160, false, "message.harmontide.play.coil");
        }
        if (family == GirlSpecies.Family.SLIME) {
            if (alt) return swallow(player, mob, "message.harmontide.play.swallow.slime");
            return start(player, mob, Play.Kind.ENGULF, 160, false, "message.harmontide.play.engulf");
        }
        if (family == GirlSpecies.Family.DRAGON) {
            if (alt) return swallow(player, mob, "message.harmontide.play.swallow.dragon");
            return flight(player, mob);
        }
        if (mob instanceof AbstractHarpy) return flight(player, mob);
        if (family == GirlSpecies.Family.MERFOLK) return breath(player, mob);
        if (family == GirlSpecies.Family.ARACHNE) return silk(player, mob);
        if (family == GirlSpecies.Family.MOLLUSK || family == GirlSpecies.Family.FLORA) {
            return start(player, mob, Play.Kind.TENTACLE, 160, false, "message.harmontide.play.tentacle");
        }
        if (family == GirlSpecies.Family.CANID) return knot(player, mob);
        return false;
    }

    private static boolean swallow(ServerPlayer player, Mob mob, String key) {
        return start(player, mob, Play.Kind.SWALLOW, 200, false, key);
    }

    private static boolean rope(ServerPlayer player, Mob mob) {
        if (Play.family(mob) == GirlSpecies.Family.ARACHNE) return silk(player, mob);
        return start(player, mob, Play.Kind.TIE, 160, false, "message.harmontide.play.tie");
    }

    private static boolean silk(ServerPlayer player, Mob mob) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        BlockPos up = mob.blockPosition().above(2);
        if (level.getBlockState(up).blocksMotion() || level.getBlockState(up.above()).blocksMotion()) {
            return start(player, mob, Play.Kind.TIE, 160, false, "message.harmontide.play.silk.low");
        }
        return start(player, mob, Play.Kind.SILK, 200, false, "message.harmontide.play.silk");
    }

    private static boolean flight(ServerPlayer player, Mob mob) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        if (!start(player, mob, Play.Kind.FLIGHT, 160, false, mob instanceof AbstractHarpy
                ? "message.harmontide.play.flight.harpy" : "message.harmontide.play.flight.dragon")) return false;
        Play.Scene scene = Play.scene(player);
        if (scene == null) return false;
        scene.sx = mob.getX();
        scene.sy = mob.getY();
        scene.sz = mob.getZ();
        float rad = mob.getYRot() * Mth.DEG_TO_RAD;
        double x = mob.getX() - Mth.sin(rad) * 8.0;
        double z = mob.getZ() + Mth.cos(rad) * 8.0;
        scene.lx = x;
        scene.lz = z;
        scene.ly = Play.ground(level, x, mob.getY(), z);
        return true;
    }

    private static boolean breath(ServerPlayer player, Mob mob) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        BlockPos water = pool(level, mob.blockPosition());
        boolean wet = water != null;
        if (!start(player, mob, Play.Kind.BREATH, 120, wet, wet ? "message.harmontide.play.breath" : "message.harmontide.play.breath.dry")) return false;
        Play.Scene scene = Play.scene(player);
        if (scene != null && water != null) {
            scene.sx = water.getX() + 0.5;
            scene.sy = water.getY();
            scene.sz = water.getZ() + 0.5;
        }
        return true;
    }

    private static boolean knot(ServerPlayer player, Mob mob) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        if (Play.locked(player)) {
            Play.say(player, "message.harmontide.play.belt.stop", mob.getDisplayName());
            return false;
        }
        if (!Play.covered(level, mob, player)) return false;
        return start(player, mob, Play.Kind.KNOT, 160, false, Condom.line(mob, player, "message.harmontide.play.knot"));
    }

    private static boolean blindfold(ServerPlayer player, Mob mob) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        if (!start(player, mob, Play.Kind.BLINDFOLD, 200, false, "message.harmontide.play.blind")) return false;
        Play.Scene scene = Play.scene(player);
        if (scene == null) return false;
        float rad = mob.getYRot() * Mth.DEG_TO_RAD;
        double x = mob.getX() - Mth.sin(rad) * 7.0;
        double z = mob.getZ() + Mth.cos(rad) * 7.0;
        scene.lx = x;
        scene.lz = z;
        scene.ly = Play.ground(level, x, mob.getY(), z);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 220, 0, false, false, true));
        return true;
    }

    private static boolean giant(ServerPlayer player, Mob mob) {
        boolean shrink = player.isShiftKeyDown();
        if (!start(player, mob, Play.Kind.GIANT, 200, shrink, shrink
                ? "message.harmontide.play.giant.you" : "message.harmontide.play.giant.her")) return false;
        if (shrink) Play.scale(player, 0.35);
        else Play.scale(mob, 2.2);
        return true;
    }

    private static boolean belt(ServerPlayer player, Mob mob) {
        if (player.isShiftKeyDown()) {
            if (!Play.locked(player)) return false;
            Play.setLocked(player, false);
            Play.Scene scene = Play.scene(player);
            if (scene != null && scene.kind == Play.Kind.TEASE && player.getServer() != null) Play.finish(player.getServer(), scene);
            Play.say(player, "message.harmontide.play.belt.off", mob.getDisplayName());
            return true;
        }
        if (!Play.locked(player)) {
            Play.setLocked(player, true);
            Play.say(player, "message.harmontide.play.belt.on", mob.getDisplayName());
            return true;
        }
        return start(player, mob, Play.Kind.TEASE, 160, false, "message.harmontide.play.belt.tease");
    }

    private static boolean collar(ServerPlayer player, Mob mob) {
        if (player.isShiftKeyDown()) {
            if (!player.getUUID().equals(owner(mob))) return false;
            mob.getPersistentData().remove(COLLAR);
            mob.getPersistentData().remove(COLLAR_CMD);
            mob.getPersistentData().remove(COLLAR_UNTIL);
            COLLARS.remove(mob.getUUID());
            Play.say(player, "message.harmontide.play.collar.off", mob.getDisplayName());
            return true;
        }
        UUID have = owner(mob);
        if (have == null) {
            mob.getPersistentData().putUUID(COLLAR, player.getUUID());
            COLLARS.put(mob.getUUID(), player.getUUID());
            Play.say(player, "message.harmontide.play.collar.on", mob.getDisplayName());
            return true;
        }
        if (!have.equals(player.getUUID())) return false;
        if (Orders.holdsPlace(mob)) {
            Play.bar(player, "message.harmontide.play.collar.duty", mob.getDisplayName());
            return false;
        }
        int cmd = (mob.getPersistentData().getInt(COLLAR_CMD) + 1) % 4;
        if (!mob.getPersistentData().contains(COLLAR_CMD)) cmd = 0;
        mob.getPersistentData().putInt(COLLAR_CMD, cmd);
        mob.getPersistentData().putLong(COLLAR_UNTIL, player.level().getGameTime() + 600);
        COLLARS.put(mob.getUUID(), player.getUUID());
        Play.say(player, "message.harmontide.play.collar." + cmd, mob.getDisplayName());
        return true;
    }

    private static boolean ink(ServerPlayer player, Mob mob) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        int word = mob.getRandom().nextInt(5);
        mob.getPersistentData().putInt(INK, word);
        mob.getPersistentData().putLong(INK_UNTIL, level.getGameTime() + 2400);
        mob.getPersistentData().putUUID(INK_BY, player.getUUID());
        INKED.put(mob.getUUID(), level.getGameTime() + 2400);
        Component written = Component.translatable("message.harmontide.play.ink.word." + word);
        Play.say(player, "message.harmontide.play.ink", mob.getDisplayName(), written);
        for (Mob other : level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8.0), m -> m != mob && Play.girl(m, player))) {
            Play.say(player, "message.harmontide.play.ink.read", other.getDisplayName(), written);
        }
        return true;
    }

    private static boolean swell(ServerPlayer player, Mob mob) {
        if (Play.family(mob) != GirlSpecies.Family.SLIME) return false;
        Play.scale(mob, 1.35);
        SWELL.put(mob.getUUID(), player.level().getGameTime() + 600);
        Play.say(player, "message.harmontide.play.swell", mob.getDisplayName());
        Play.blush(mob, 200);
        return true;
    }

    private static boolean start(ServerPlayer player, Mob mob, Play.Kind kind, int limit, boolean alt, String key) {
        if (!Play.begin(player, mob, kind, null, limit, alt)) return false;
        Play.say(player, key, mob.getDisplayName());
        return true;
    }

    private static boolean close(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene, double gap) {
        float yaw = Play.face(player.getX() - mob.getX(), player.getZ() - mob.getZ());
        if (scene.ticks == 0) {
            scene.sx = player.getX();
            scene.sy = player.getY();
            scene.sz = player.getZ();
        }
        float rad = yaw * Mth.DEG_TO_RAD;
        Play.pin(mob, scene.sx - Mth.sin(rad) * gap, scene.sy, scene.sz + Mth.cos(rad) * gap, yaw + 180.0F);
        Play.pin(player, scene.sx, scene.sy, scene.sz, yaw, false);
        if (scene.ticks % 40 == 0) hearts(level, mob);
        if (scene.ticks == 70 && scene.kind == Play.Kind.TEASE) Play.say(player, "message.harmontide.play.belt.mid", mob.getDisplayName());
        if (scene.ticks == scene.limit - 1 && scene.kind == Play.Kind.KNOT) {
            Play.say(player, Condom.line(mob, player, "message.harmontide.play.knot.done"), mob.getDisplayName());
        }
        return false;
    }

    private static boolean swallow(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Play.pin(mob, mob.getX(), mob.getY(), mob.getZ(), mob.getYRot());
        Play.pin(player, mob.getX(), mob.getY() + mob.getBbHeight() * 0.45, mob.getZ(), player.getYRot(), false);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 15, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 15, 0, false, false, false));
        if (scene.ticks % 20 == 0) {
            level.playSound(null, mob.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.5F, 0.6F);
        }
        if (player.hurtTime > 0) {
            Play.say(player, "message.harmontide.play.swallow.out", mob.getDisplayName());
            return true;
        }
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.swallow.done", mob.getDisplayName());
        return false;
    }

    private static boolean engulf(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        close(level, player, mob, scene, 0.2);
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 15, 0, false, false, false));
        if (scene.ticks == 0) Play.scale(mob, 1.2);
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.engulf.done", mob.getDisplayName());
        return false;
    }

    private static boolean silk(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Play.pin(mob, mob.getX(), mob.getY(), mob.getZ(), Play.face(player.getX() - mob.getX(), player.getZ() - mob.getZ()));
        Play.pin(player, mob.getX(), mob.getY() + 2.0, mob.getZ(), player.getYRot(), false);
        if (scene.ticks % 40 == 0) level.sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY(), player.getZ(), 6, 0.2, 0.3, 0.2, 0.0);
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.silk.done", mob.getDisplayName());
        return false;
    }

    private static boolean flight(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        double t = scene.ticks / (double) scene.limit;
        double arc = Math.sin(t * Math.PI) * 6.0;
        double x = Mth.lerp(t, scene.sx, scene.lx);
        double z = Mth.lerp(t, scene.sz, scene.lz);
        double y = Mth.lerp(t, scene.sy, scene.ly) + arc;
        float yaw = Play.face(scene.lx - scene.sx, scene.lz - scene.sz);
        Play.pin(mob, x, y, z, yaw);
        Play.pin(player, x, y + mob.getBbHeight() * 0.6, z, yaw, false);
        player.fallDistance = 0.0F;
        mob.fallDistance = 0.0F;
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.flight.done", mob.getDisplayName());
        return false;
    }

    private static boolean breath(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        double x = scene.alt ? scene.sx : player.getX();
        double y = scene.alt ? scene.sy : player.getY();
        double z = scene.alt ? scene.sz : player.getZ();
        if (scene.ticks == 0 && !scene.alt) {
            scene.sx = x;
            scene.sy = y;
            scene.sz = z;
        }
        float yaw = mob.getYRot();
        Play.pin(player, x, y, z, yaw, false);
        Play.pin(mob, x + 0.6, y, z, yaw + 180.0F);
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false, true));
        player.setAirSupply(player.getMaxAirSupply());
        if (scene.ticks == 40) Play.say(player, "message.harmontide.play.breath.two", mob.getDisplayName());
        if (scene.ticks == 80) Play.say(player, "message.harmontide.play.breath.one", mob.getDisplayName());
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.breath.up", mob.getDisplayName());
        return false;
    }

    private static boolean trance(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        if (scene.ticks < 70) {
            if (mob.distanceToSqr(player) > 4.0) mob.getNavigation().moveTo(player, 0.9);
            else mob.getNavigation().stop();
        } else if (scene.ticks == 70) {
            mob.getNavigation().stop();
            Play.say(player, "message.harmontide.play.trance.kneel", mob.getDisplayName());
        } else if (scene.ticks == 140) {
            Play.say(player, "message.harmontide.play.trance.speak", mob.getDisplayName());
        }
        Play.pin(mob, mob.getX(), mob.getY(), mob.getZ(), Play.face(player.getX() - mob.getX(), player.getZ() - mob.getZ()));
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.trance.wake", mob.getDisplayName());
        return false;
    }

    private static boolean blind(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false, true));
        double dx = scene.lx - mob.getX();
        double dz = scene.lz - mob.getZ();
        if (dx * dx + dz * dz > 0.2) {
            double len = Math.sqrt(dx * dx + dz * dz);
            double step = 0.08;
            double x = mob.getX() + dx / len * step;
            double z = mob.getZ() + dz / len * step;
            Play.pin(mob, x, Play.ground(level, x, mob.getY() + 1.0, z), z, Play.face(dx, dz));
        }
        if (scene.ticks % 20 == 0) {
            level.playSound(null, mob.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.6F, 1.4F);
        }
        if (scene.ticks % 40 == 0) Play.bar(player, "message.harmontide.play.blind." + way(player, mob));
        if (player.distanceToSqr(mob) > 12.0 * 12.0) {
            Play.say(player, "message.harmontide.play.blind.lost", mob.getDisplayName());
            return true;
        }
        if (scene.ticks == scene.limit - 1) {
            Play.say(player, player.distanceToSqr(mob) < 16.0 ? "message.harmontide.play.blind.found" : "message.harmontide.play.blind.missed", mob.getDisplayName());
        }
        return false;
    }

    private static boolean statue(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        if (scene.ticks == 0) {
            scene.sx = player.getX();
            scene.sy = player.getY();
            scene.sz = player.getZ();
        }
        Play.pin(player, scene.sx, scene.sy, scene.sz, player.getYRot(), false);
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 15, 4, false, false, true));
        double ang = scene.ticks * 0.08;
        Play.pin(mob, scene.sx + Math.cos(ang) * 1.3, scene.sy, scene.sz + Math.sin(ang) * 1.3,
                Play.face(scene.sx - mob.getX(), scene.sz - mob.getZ()));
        if (scene.ticks == scene.limit - 1) {
            level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.5F, 1.4F);
            level.sendParticles(ParticleTypes.ASH, player.getX(), player.getEyeY(), player.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            Play.say(player, "message.harmontide.play.statue.done", mob.getDisplayName());
        }
        return false;
    }

    private static boolean wax(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        close(level, player, mob, scene, 0.8);
        if (scene.ticks % 10 == 0) {
            level.sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.15, 0.2, 0.15, 0.0);
        }
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.wax.done", mob.getDisplayName());
        return false;
    }

    private static boolean giantStep(ServerPlayer player, Mob mob, Play.Scene scene) {
        Play.pin(mob, mob.getX(), mob.getY(), mob.getZ(), Play.face(player.getX() - mob.getX(), player.getZ() - mob.getZ()));
        double y = mob.getY() + mob.getBbHeight() * (scene.alt ? 0.55 : 0.72);
        Play.pin(player, mob.getX() + 0.35, y, mob.getZ(), player.getYRot(), false);
        player.fallDistance = 0.0F;
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.giant.done", mob.getDisplayName());
        return false;
    }

    private static void cleanup(ServerPlayer player, Mob mob, Play.Scene scene) {
        player.removeEffect(MobEffects.INVISIBILITY);
        player.removeEffect(MobEffects.DARKNESS);
        player.removeEffect(MobEffects.BLINDNESS);
        player.removeEffect(MobEffects.WATER_BREATHING);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        player.fallDistance = 0.0F;
        if (scene.kind == Play.Kind.FLIGHT || scene.kind == Play.Kind.SILK) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false, true));
        }
        if (scene.kind == Play.Kind.GIANT) {
            if (scene.alt) Play.unscale(player);
            else Play.unscale(mob);
        }
        if (scene.kind == Play.Kind.ENGULF) Play.unscale(mob);
        if (scene.kind == Play.Kind.SWALLOW) {
            player.moveTo(mob.getX() + 1.0, mob.getY(), mob.getZ(), player.getYRot(), 0.0F);
        }
    }

    private static void tickCollars(MinecraftServer server, long now) {
        for (UUID id : new ArrayList<>(COLLARS.keySet())) {
            Mob mob = Play.mob(server, id);
            UUID owner = COLLARS.get(id);
            if (mob == null || !mob.isAlive() || owner == null) continue;
            if (Play.busy(mob)) continue;
            if (now >= mob.getPersistentData().getLong(COLLAR_UNTIL)) continue;
            if (!(server.getPlayerList().getPlayer(owner) instanceof ServerPlayer player) || player.level() != mob.level()) continue;
            if (Orders.holdsPlace(mob)) continue;
            int cmd = mob.getPersistentData().getInt(COLLAR_CMD);
            if (cmd == 0) {
                if (mob.distanceToSqr(player) > 6.0) mob.getNavigation().moveTo(player, 1.05);
                else mob.getNavigation().stop();
            } else if (cmd == 1) {
                mob.getNavigation().stop();
            } else if (cmd == 2) {
                mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
                Play.blush(mob, 40);
            } else {
                if (mob.distanceToSqr(player) > 2.5) mob.getNavigation().moveTo(player, 0.8);
                else mob.getNavigation().stop();
            }
        }
    }

    private static void tickSwell(MinecraftServer server, long now) {
        for (UUID id : new ArrayList<>(SWELL.keySet())) {
            Mob mob = Play.mob(server, id);
            if (mob == null || now >= SWELL.get(id)) {
                if (mob != null) Play.unscale(mob);
                SWELL.remove(id);
            }
        }
    }

    private static void tickInk(MinecraftServer server, long now) {
        for (UUID id : new ArrayList<>(INKED.keySet())) {
            Mob mob = Play.mob(server, id);
            if (mob == null || now >= INKED.get(id) || mob.isInWaterOrRain()) {
                if (mob != null && mob.isInWaterOrRain() && mob.getPersistentData().hasUUID(INK_BY)) {
                    if (server.getPlayerList().getPlayer(mob.getPersistentData().getUUID(INK_BY)) instanceof ServerPlayer player) {
                        Play.say(player, "message.harmontide.play.ink.wash", mob.getDisplayName());
                    }
                }
                if (mob != null) {
                    mob.getPersistentData().remove(INK);
                    mob.getPersistentData().remove(INK_UNTIL);
                    mob.getPersistentData().remove(INK_BY);
                }
                INKED.remove(id);
            }
        }
    }

    private static void need(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        if (player.tickCount % 20 != 0) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        int need = player.getPersistentData().getInt(NEED) + 1;
        int told = player.getPersistentData().getInt(NEED_TOLD);
        if (need >= 200 && told < 1) {
            told = 1;
            Play.bar(player, "message.harmontide.play.need.1");
        }
        if (need >= 400 && told < 2) {
            told = 2;
            Play.bar(player, "message.harmontide.play.need.2");
        }
        if (need >= 600) {
            if (told < 3) {
                told = 3;
                Play.bar(player, "message.harmontide.play.need.3");
            }
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false, true));
        }
        if (need >= 200 && privateEnough(level, player)) {
            need = 0;
            told = 0;
            Play.say(player, "message.harmontide.play.need.done");
        }
        player.getPersistentData().putInt(NEED, Math.min(need, 600));
        player.getPersistentData().putInt(NEED_TOLD, told);
    }

    private static boolean privateEnough(ServerLevel level, ServerPlayer player) {
        if (!player.isShiftKeyDown()) return false;
        if (!level.getBlockState(player.blockPosition().above(2)).blocksMotion()) return false;
        AABB box = player.getBoundingBox().inflate(10.0);
        if (!level.getEntitiesOfClass(Villager.class, box, v -> true).isEmpty()) return false;
        if (!level.getEntitiesOfClass(Mob.class, box, m -> m instanceof Bonded).isEmpty()) return false;
        for (ServerPlayer other : level.players()) {
            if (other != player && other.distanceToSqr(player) < 100.0) return false;
        }
        return true;
    }

    private static BlockPos pool(ServerLevel level, BlockPos origin) {
        for (int dy = -2; dy <= 2; dy++) for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            BlockPos pos = origin.offset(dx, dy, dz);
            if (level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).isEmpty()
                    && !level.getBlockState(pos.above()).blocksMotion()) return pos;
        }
        return null;
    }

    private static String way(ServerPlayer player, Mob mob) {
        float face = Play.face(mob.getX() - player.getX(), mob.getZ() - player.getZ());
        float diff = Mth.wrapDegrees(face - player.getYRot());
        if (Math.abs(diff) < 40.0F) return "ahead";
        if (diff > 0.0F && diff < 140.0F) return "left";
        if (diff < 0.0F && diff > -140.0F) return "right";
        return "behind";
    }

    private static UUID owner(Mob mob) {
        return mob.getPersistentData().hasUUID(COLLAR) ? mob.getPersistentData().getUUID(COLLAR) : null;
    }

    private static void hearts(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getEyeY(), mob.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
    }
}
