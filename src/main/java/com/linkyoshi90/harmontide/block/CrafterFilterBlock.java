package com.linkyoshi90.harmontide.block;

import com.linkyoshi90.harmontide.network.ModPayloads;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.List;

/** The crafter filter (CrafterFilterBlockEntity): set on a crafter; right-click it to give each square of the crafter its query. */
public class CrafterFilterBlock extends BaseEntityBlock {
    public static final MapCodec<CrafterFilterBlock> CODEC = simpleCodec(CrafterFilterBlock::new);

    public CrafterFilterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrafterFilterBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof CrafterFilterBlockEntity filter) {
            if (filter.crafter() == null) sp.displayClientMessage(Component.translatable("message.harmontide.crafter_filter.no_crafter"), true);
            PacketDistributor.sendToPlayer(sp, new ModPayloads.OpenCrafterFilter(pos, List.of(filter.queries())));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A player set a square's query: only near the filter. */
    public static void setQuery(ServerPlayer player, BlockPos pos, int square, String text) {
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
        if (player.level().getBlockEntity(pos) instanceof CrafterFilterBlockEntity filter) filter.setQuery(square, text);
    }
}
