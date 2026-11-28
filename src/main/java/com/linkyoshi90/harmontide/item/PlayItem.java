package com.linkyoshi90.harmontide.item;

import com.linkyoshi90.harmontide.entity.PlayActs;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;

/** An item that starts one adult scene when used on a grown girl. It is not used up, except the three draughts. */
public class PlayItem extends Item {
    public enum Kind {
        ROPE, CANDLE, BRUSH, BLINDFOLD, FOCUS, BELT, GIANTESS, STONE, COLLAR, DARE, SWELL
    }

    private final Kind kind;

    public PlayItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Mob mob) || !PlayActs.handles(kind, mob)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && PlayActs.use(kind, server, mob)
                && (kind == Kind.GIANTESS || kind == Kind.STONE || kind == Kind.SWELL)) {
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
