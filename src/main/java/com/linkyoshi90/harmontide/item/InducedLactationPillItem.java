package com.linkyoshi90.harmontide.item;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.registry.ModAttachments;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/**
 * The induced lactation pill (2026-12-18): fed to any grown mob, vanilla ones too (a pig, a wolf, a villager), she gives milk for
 * three days (ModAttachments.INDUCED_UNTIL). A bucket or the milking machine takes it from her (entity/FarmMilking, MilkingMachineBlockEntity);
 * one of the mod's girls simply counts as lactating (Lactation.isLactating). Another pill adds three more days.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID)
public class InducedLactationPillItem extends Item {
    public static final long DURATION = 72000L;

    public InducedLactationPillItem(Properties properties) {
        super(properties);
    }

    /** Gives her the pill. False for a baby or a player. */
    public static boolean feed(LivingEntity creature) {
        if (creature.isBaby() || creature instanceof Player || !creature.isAlive()) return false;
        long now = creature.level().getGameTime();
        long from = Math.max(now, creature.getData(ModAttachments.INDUCED_UNTIL));
        creature.setData(ModAttachments.INDUCED_UNTIL, from + DURATION);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.INDUCED_LACTATION_PILL.get()) || !(event.getTarget() instanceof LivingEntity creature)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!feed(creature)) return;
        stack.consume(1, event.getEntity());
        level.playSound(null, creature.blockPosition(), SoundEvents.GENERIC_EAT, creature.getSoundSource(), 0.8F, 1.3F);
        level.sendParticles(ParticleTypes.HEART, creature.getX(), creature.getY() + creature.getBbHeight() * 0.7, creature.getZ(), 4, 0.3, 0.2, 0.3, 0.02);
        event.getEntity().displayClientMessage(Component.translatable("message.harmontide.pill_taken", creature.getDisplayName()), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.harmontide.induced_lactation_pill.hint").withStyle(ChatFormatting.GRAY));
    }
}
