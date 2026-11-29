package com.linkyoshi90.harmontide.item;

import com.linkyoshi90.harmontide.entity.Bonded;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.registry.ModGirls;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

import javax.annotation.Nullable;
import java.util.List;

/**
 * An egg of one of the Ender Dragon's daughters (entity/EnderTruce): it looks like that dragon kind's spawn egg, and the girl who
 * hatches from it is a grown dragon who is wholly fond of whoever hatched her, but who does not take them for her father.
 */
public class DragonDaughterEggItem extends Item {
    public DragonDaughterEggItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(GirlSpecies species) {
        ItemStack stack = new ItemStack(com.linkyoshi90.harmontide.registry.ModItems.DRAGON_DAUGHTER_EGG.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("Species", species.id());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    @Nullable
    public static GirlSpecies species(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        String id = data.copyTag().getString("Species");
        if (id.isEmpty()) return null;
        try {
            GirlSpecies s = GirlSpecies.byId(id);
            return s != null && s.family() == GirlSpecies.Family.DRAGON ? s : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** The egg's two colours, as that kind's spawn egg (layer 0 the shell, layer 1 the spots). */
    public static int color(ItemStack stack, int layer) {
        GirlSpecies s = species(stack);
        if (s == null) return 0xFF1E1C24;
        return 0xFF000000 | (layer == 0 ? s.eggColor() : s.eggSpots());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || ctx.getPlayer() == null) return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
        GirlSpecies s = species(ctx.getItemInHand());
        if (s == null) return InteractionResult.FAIL;
        BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
        AbstractMonsterGirl girl = ModGirls.type(s).create(level);
        if (girl == null) return InteractionResult.FAIL;
        girl.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, ctx.getPlayer().getYRot() + 180, 0);
        girl.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.SPAWN_EGG, null);
        girl.setBaby(false);
        girl.setFather(null);
        girl.setAffection(ctx.getPlayer().getUUID(), Bonded.FULL_AFFECTION);
        girl.setPersistenceRequired();
        level.addFreshEntity(girl);
        level.sendParticles(ParticleTypes.DRAGON_BREATH, girl.getX(), girl.getY() + 1, girl.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, at, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.NEUTRAL, 1.0F, 0.8F);
        ctx.getItemInHand().consume(1, ctx.getPlayer());
        ctx.getPlayer().displayClientMessage(Component.translatable("message.harmontide.ender_truce.hatched",
                Component.translatable("entity.harmontide." + s.id())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getName(ItemStack stack) {
        GirlSpecies s = species(stack);
        return s == null ? super.getName(stack) : Component.translatable("item.harmontide.dragon_daughter_egg.of", Component.translatable("entity.harmontide." + s.id()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tip.harmontide.dragon_daughter_egg").withStyle(ChatFormatting.GRAY));
    }
}
