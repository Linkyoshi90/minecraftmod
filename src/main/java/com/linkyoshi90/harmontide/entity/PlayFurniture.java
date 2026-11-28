package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;

/** Furniture scenes. A second use of the same block lets them out. Nothing here conceives. */
public final class PlayFurniture {
    private PlayFurniture() {}

    public static void tick(MinecraftServer server) {
        for (Play.Scene scene : held(server)) {
            if (!furniture(scene.kind)) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(scene.player);
            Mob mob = Play.mob(server, scene.mob);
            if (player == null || mob == null || !player.isAlive() || !mob.isAlive() || player.level() != mob.level()
                    || !(player.level() instanceof ServerLevel level)) {
                Play.finish(server, scene);
                continue;
            }
            if (hurt(mob, player) || (scene.pos != null && !still(level, scene))) {
                Play.say(player, "message.harmontide.play.stopped", mob.getDisplayName());
                Play.finish(server, scene);
                continue;
            }
            boolean done = switch (scene.kind) {
                case PILLORY -> pillory(level, player, mob, scene);
                case SPANK -> spank(level, player, mob, scene);
                case GLORY -> glory(level, player, mob, scene);
                case EXAM -> exam(level, player, mob, scene);
                case TOY -> toy(level, player, mob, scene);
                case STAGE -> stage(level, player, mob, scene);
                default -> true;
            };
            if (done || ++scene.ticks >= scene.limit) Play.finish(server, scene);
        }
    }

    private static boolean furniture(Play.Kind kind) {
        return kind == Play.Kind.PILLORY || kind == Play.Kind.SPANK || kind == Play.Kind.GLORY
                || kind == Play.Kind.EXAM || kind == Play.Kind.TOY || kind == Play.Kind.STAGE;
    }

    private static java.util.List<Play.Scene> held(MinecraftServer server) {
        java.util.List<Play.Scene> list = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Play.Scene scene = Play.scene(player);
            if (scene != null && furniture(scene.kind)) list.add(scene);
        }
        return list;
    }

    public static boolean pillory(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return use(level, pos, state, player, ModBlocks.PILLORY.get(), Play.Kind.PILLORY, 300, false);
    }

    public static boolean spank(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return use(level, pos, state, player, ModBlocks.SPANKING_BENCH.get(), Play.Kind.SPANK, 100, false);
    }

    public static boolean glory(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return use(level, pos, state, player, ModBlocks.GLORY_HOLE.get(), Play.Kind.GLORY, 160, true);
    }

    public static boolean exam(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return use(level, pos, state, player, ModBlocks.EXAM_TABLE.get(), Play.Kind.EXAM, 180, false);
    }

    public static boolean toy(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return use(level, pos, state, player, ModBlocks.TOY_CHEST.get(), Play.Kind.TOY, 160, true);
    }

    public static boolean stage(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        return use(level, pos, state, player, ModBlocks.STAGE.get(), Play.Kind.STAGE, 200, false);
    }

    private static boolean use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, net.minecraft.world.level.block.Block block,
                               Play.Kind kind, int limit, boolean sexual) {
        if (!Nsfw.on()) return false;
        Play.Scene already = Play.scene(player);
        if (already != null && already.pos != null && already.pos.equals(pos)) {
            Mob mob = Play.mob(level.getServer(), already.mob);
            if (mob != null) Play.say(player, "message.harmontide.play.out", mob.getDisplayName());
            Play.finish(level.getServer(), already);
            return true;
        }
        Mob mob = Play.partnerNear(level, Vec3.atCenterOf(pos), player, 5.0);
        if (mob == null) {
            Play.bar(player, "message.harmontide.play.nobody");
            return false;
        }
        if (Play.locked(player) && sexual && !(kind == Play.Kind.TOY && player.isShiftKeyDown())) {
            Play.say(player, "message.harmontide.play.belt.stop", mob.getDisplayName());
            return false;
        }
        if (sexual && !(kind == Play.Kind.TOY && player.isShiftKeyDown()) && !Play.covered(level, mob, player)) return false;
        if (!Play.begin(player, mob, kind, pos, limit, player.isShiftKeyDown())) return false;
        String key = switch (kind) {
            case PILLORY -> player.isShiftKeyDown() ? "message.harmontide.play.pillory.her" : "message.harmontide.play.pillory.you";
            case SPANK -> player.isShiftKeyDown() ? "message.harmontide.play.spank.her" : "message.harmontide.play.spank.you";
            case GLORY -> Condom.line(mob, player, "message.harmontide.play.glory");
            case EXAM -> "message.harmontide.play.exam";
            case TOY -> player.isShiftKeyDown() ? "message.harmontide.play.toy.her" : Condom.line(mob, player, "message.harmontide.play.toy.him");
            case STAGE -> "message.harmontide.play.stage";
            default -> "message.harmontide.play.stopped";
        };
        Play.say(player, key, mob.getDisplayName());
        level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6F, 0.8F);
        return true;
    }

    private static boolean pillory(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Direction facing = facing(level, scene.pos);
        float yaw = facing.toYRot();
        Vec3 locked = Vec3.atBottomCenterOf(scene.pos);
        Vec3 free = Play.front(scene.pos, facing, 1.15);
        if (scene.alt) {
            Play.pin(mob, locked.x, locked.y, locked.z, yaw);
            Play.pin(player, free.x, free.y, free.z, yaw + 180.0F, false);
        } else {
            Play.pin(player, locked.x, locked.y, locked.z, yaw, false);
            Play.pin(mob, free.x, free.y, free.z, yaw + 180.0F);
        }
        if (scene.ticks == 80 || scene.ticks == 180) {
            Play.say(player, "message.harmontide.play.pillory.tease", mob.getDisplayName());
            hearts(level, mob);
        }
        return false;
    }

    private static boolean spank(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Direction facing = facing(level, scene.pos);
        float yaw = facing.toYRot();
        Vec3 bent = Vec3.atBottomCenterOf(scene.pos).add(0, 0.45, 0);
        Vec3 stand = Play.front(scene.pos, facing.getOpposite(), 0.85);
        if (scene.alt) {
            Play.pin(mob, bent.x, bent.y, bent.z, yaw);
            mob.setXRot(30.0F);
            Play.pin(player, stand.x, stand.y, stand.z, yaw, false);
        } else {
            Play.pin(player, bent.x, bent.y, bent.z, yaw, true);
            Play.pin(mob, stand.x, stand.y, stand.z, yaw);
        }
        if (scene.ticks > 0 && scene.ticks % 20 == 0 && scene.count < 5) {
            scene.count++;
            level.playSound(null, scene.pos, SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.7F, 0.9F + scene.count * 0.05F);
            level.sendParticles(ParticleTypes.CRIT, bent.x, bent.y + 0.4, bent.z, 4, 0.15, 0.1, 0.15, 0.0);
            Play.blush(mob, 40);
            Play.say(player, "message.harmontide.play.spank.count", mob.getDisplayName(), scene.count);
        }
        return false;
    }

    private static boolean glory(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Direction facing = facing(level, scene.pos);
        Vec3 hers = Play.front(scene.pos, facing, 0.85);
        Vec3 his = Play.front(scene.pos, facing.getOpposite(), 0.85);
        Play.pin(mob, hers.x, hers.y, hers.z, facing.getOpposite().toYRot());
        Play.pin(player, his.x, his.y, his.z, facing.toYRot(), false);
        if (scene.ticks % 40 == 0) hearts(level, mob);
        if (scene.ticks == scene.limit - 1) Play.say(player, Condom.line(mob, player, "message.harmontide.play.glory.done"), mob.getDisplayName());
        return false;
    }

    private static boolean exam(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Direction facing = facing(level, scene.pos);
        Vec3 table = Vec3.atBottomCenterOf(scene.pos).add(0, 0.85, 0);
        Vec3 side = Play.front(scene.pos, facing.getClockWise(), 0.9);
        Play.pin(player, table.x, table.y, table.z, facing.toYRot(), true);
        Play.pin(mob, side.x, side.y, side.z, facing.getCounterClockWise().toYRot());
        if (scene.ticks == 50) Play.say(player, "message.harmontide.play.exam.mid", mob.getDisplayName());
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.exam.done", mob.getDisplayName());
        if (scene.ticks % 40 == 0) hearts(level, mob);
        return false;
    }

    private static boolean toy(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        Direction facing = facing(level, scene.pos);
        Vec3 at = Play.front(scene.pos, facing, 0.7);
        Vec3 other = Play.front(scene.pos, facing, 1.6);
        if (scene.alt) {
            Play.pin(mob, at.x, at.y, at.z, facing.getOpposite().toYRot());
            Play.pin(player, other.x, other.y, other.z, facing.toYRot(), false);
        } else {
            Play.pin(player, at.x, at.y, at.z, facing.getOpposite().toYRot(), false);
            Play.pin(mob, other.x, other.y, other.z, facing.toYRot());
        }
        if (scene.ticks % 40 == 0) hearts(level, mob);
        if (scene.ticks == scene.limit - 1) {
            String key = scene.alt ? "message.harmontide.play.toy.done" : Condom.line(mob, player, "message.harmontide.play.toy.him.done");
            Play.say(player, key, mob.getDisplayName());
        }
        return false;
    }

    private static boolean stage(ServerLevel level, ServerPlayer player, Mob mob, Play.Scene scene) {
        float yaw = player.getYRot() + 180.0F;
        Vec3 at = Vec3.atBottomCenterOf(scene.pos);
        Play.pin(mob, at.x, at.y + 0.32, at.z, yaw);
        bare(mob);
        if (player.distanceToSqr(at) > 12.0 * 12.0) {
            Play.say(player, "message.harmontide.play.stage.left", mob.getDisplayName());
            return true;
        }
        for (Villager villager : level.getEntitiesOfClass(Villager.class, mob.getBoundingBox().inflate(10.0), v -> !v.isBaby() && !v.isSleeping())) {
            villager.getLookControl().setLookAt(mob, 30.0F, 30.0F);
            if (villager.distanceToSqr(mob) < 36.0) villager.getNavigation().stop();
        }
        if (scene.ticks == 60) Play.say(player, "message.harmontide.play.stage.watch", mob.getDisplayName());
        if (scene.ticks % 40 == 0) hearts(level, mob);
        if (scene.ticks == scene.limit - 1) Play.say(player, "message.harmontide.play.stage.done", mob.getDisplayName());
        return false;
    }

    private static void bare(Mob mob) {
        if (mob instanceof com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl girl) girl.bareFor(30);
        else if (mob instanceof AbstractHarpy harpy) harpy.bareFor(30);
        else if (mob instanceof AbstractAnuran anuran) anuran.bareFor(30);
    }

    private static boolean still(ServerLevel level, Play.Scene scene) {
        BlockState state = level.getBlockState(scene.pos);
        return switch (scene.kind) {
            case PILLORY -> state.is(ModBlocks.PILLORY.get());
            case SPANK -> state.is(ModBlocks.SPANKING_BENCH.get());
            case GLORY -> state.is(ModBlocks.GLORY_HOLE.get());
            case EXAM -> state.is(ModBlocks.EXAM_TABLE.get());
            case TOY -> state.is(ModBlocks.TOY_CHEST.get());
            case STAGE -> state.is(ModBlocks.STAGE.get());
            default -> false;
        };
    }

    private static Direction facing(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    private static boolean hurt(Mob mob, ServerPlayer player) {
        return mob.getLastHurtByMob() == player && mob.hurtTime > 0;
    }

    private static void hearts(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getEyeY(), mob.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
    }
}
