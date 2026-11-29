package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.item.DragonDaughterEggItem;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** A dragon daughter's egg wears her kind's spawn egg colours (item/DragonDaughterEggItem). */
@EventBusSubscriber(modid = HarmontideMod.MODID, value = Dist.CLIENT)
public final class EnderTruceClient {
    private EnderTruceClient() {
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> DragonDaughterEggItem.color(stack, layer), ModItems.DRAGON_DAUGHTER_EGG.get());
    }
}
