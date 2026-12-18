package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.HarmontideConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What a girl drops goes into the nearest chest or barrel with room instead of onto the ground, where it would despawn (the stashDrops
 * option). Every spawnAtLocation of the three base classes comes here. Not while she's dying (her loot falls where she falls), not when a
 * player stands right by her (it's being handed over), not inside loose() (a blow knocking things out of her), and not into a chest a structure still has unopened loot in.
 */
public final class Stash {
    /** How far she looks for a chest, in blocks. */
    public static final int RANGE = 16;
    /** A player this close is being given it. */
    public static final double HANDOVER = 3.0;

    /** Inside loose(): what she drops falls where she is (knocked out of her by a blow, say). Server thread only. */
    private static int looseDepth;

    private Stash() {}

    /** Runs it with her drops falling to the ground as before, not into chests. */
    public static void loose(Runnable dropping) {
        looseDepth++;
        try {
            dropping.run();
        } finally {
            looseDepth--;
        }
    }

    /** Puts as much of it as fits into chests near her; what didn't fit (or all of it, when she shouldn't stash) comes back. */
    public static ItemStack store(Mob mob, ItemStack stack) {
        if (stack.isEmpty() || !(mob.level() instanceof ServerLevel level) || !HarmontideConfig.stashDrops() || looseDepth > 0 || mob.isDeadOrDying() || mob.isRemoved()) return stack;
        if (level.getNearestPlayer(mob, HANDOVER) != null) return stack;
        ItemStack rest = stack.copy();
        for (Container chest : chestsNear(level, mob.blockPosition())) {
            rest = HopperBlockEntity.addItem(null, chest, rest, null);
            if (rest.isEmpty()) break;
        }
        if (rest.getCount() != stack.getCount()) level.playSound(null, mob.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.NEUTRAL, 0.5F, 1.0F);
        return rest;
    }

    /** Chests and barrels within range, nearest first. */
    static List<Container> chestsNear(ServerLevel level, BlockPos at) {
        List<BlockEntity> found = new ArrayList<>();
        ChunkPos here = new ChunkPos(at);
        int chunks = (RANGE >> 4) + 1;
        double rangeSqr = (double) RANGE * RANGE;
        for (int x = here.x - chunks; x <= here.x + chunks; x++) for (int z = here.z - chunks; z <= here.z + chunks; z++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (!(be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity)) continue;
                if (((RandomizableContainerBlockEntity) be).getLootTable() != null) continue;
                if (be.getBlockPos().distSqr(at) <= rangeSqr) found.add(be);
            }
        }
        found.sort(Comparator.comparingDouble(be -> be.getBlockPos().distSqr(at)));
        List<Container> out = new ArrayList<>(found.size());
        for (BlockEntity be : found) out.add((Container) be);
        return out;
    }
}
