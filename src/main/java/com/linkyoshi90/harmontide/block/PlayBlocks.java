package com.linkyoshi90.harmontide.block;

import com.linkyoshi90.harmontide.entity.PlayFurniture;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The adult furniture. Each one is only a scene while the adult option is on. */
public abstract class PlayBlocks extends HorizontalDirectionalBlock {
    protected PlayBlocks(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    protected abstract boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player);

    protected abstract VoxelShape shape();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) start(server, pos, state, sp);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return type != net.minecraft.world.level.pathfinder.PathComputationType.LAND && super.isPathfindable(state, type);
    }

    public static final class Pillory extends PlayBlocks {
        public static final MapCodec<Pillory> CODEC = simpleCodec(Pillory::new);

        public Pillory(Properties properties) { super(properties); }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            return PlayFurniture.pillory(level, pos, state, player);
        }
        @Override protected VoxelShape shape() { return Block.box(2, 0, 4, 14, 16, 12); }
    }

    public static final class Bench extends PlayBlocks {
        public static final MapCodec<Bench> CODEC = simpleCodec(Bench::new);

        public Bench(Properties properties) { super(properties); }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            return PlayFurniture.spank(level, pos, state, player);
        }
        @Override protected VoxelShape shape() { return Block.box(1, 0, 2, 15, 10, 14); }
    }

    public static final class Glory extends PlayBlocks {
        public static final MapCodec<Glory> CODEC = simpleCodec(Glory::new);

        public Glory(Properties properties) { super(properties); }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            return PlayFurniture.glory(level, pos, state, player);
        }
        @Override protected VoxelShape shape() { return Block.box(0, 0, 4, 16, 16, 12); }
    }

    public static final class Exam extends PlayBlocks {
        public static final MapCodec<Exam> CODEC = simpleCodec(Exam::new);

        public Exam(Properties properties) { super(properties); }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            return PlayFurniture.exam(level, pos, state, player);
        }
        @Override protected VoxelShape shape() { return Block.box(0, 0, 0, 16, 14, 16); }
    }

    public static final class Chest extends PlayBlocks {
        public static final MapCodec<Chest> CODEC = simpleCodec(Chest::new);

        public Chest(Properties properties) { super(properties); }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            return PlayFurniture.toy(level, pos, state, player);
        }
        @Override protected VoxelShape shape() { return Block.box(1, 0, 1, 15, 12, 15); }
    }

    public static final class Stage extends PlayBlocks {
        public static final MapCodec<Stage> CODEC = simpleCodec(Stage::new);

        public Stage(Properties properties) { super(properties); }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected boolean start(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            return PlayFurniture.stage(level, pos, state, player);
        }
        @Override protected VoxelShape shape() { return Block.box(0, 0, 0, 16, 5, 16); }
    }
}
