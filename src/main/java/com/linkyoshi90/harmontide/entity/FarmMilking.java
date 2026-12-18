package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.item.FarmMilk;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A bucket on a grown goat or sheep, by hand and any time: her own milk (item.FarmMilk), not a cow's. A cow still gives vanilla's
 * plain bucket. Any other mob an induced lactation pill is working on gives a bucket named for her kind. The milking machine's five-minute
 * wait is only the machine's.
 */
@EventBusSubscriber(modid = com.linkyoshi90.harmontide.HarmontideMod.MODID)
public final class FarmMilking {
    private FarmMilking() {}

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof net.minecraft.world.entity.LivingEntity animal) || animal.isBaby()) return;
        FarmMilk farm = FarmMilk.of(animal);
        boolean pill = farm == null && Lactation.inducedAnimal(animal);         // any other mob a pill has giving milk
        if (!pill && (farm == null || farm == FarmMilk.COW)) return;
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(event.getHand());
        if (!held.is(Items.BUCKET)) return;
        if (!player.level().isClientSide) {
            player.playSound(animal instanceof Goat goat && goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_MILK
                    : animal instanceof Goat ? SoundEvents.GOAT_MILK : SoundEvents.COW_MILK, 1.0F, 1.0F);
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(held, player, FarmMilk.bucketOf(animal)));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
    }
}
