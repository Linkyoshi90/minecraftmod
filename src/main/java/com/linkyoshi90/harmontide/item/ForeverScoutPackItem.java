package com.linkyoshi90.harmontide.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Hand it to a grown friend and she leaves for good, posting home what she finds (entity/Wanderers). It becomes her comeback letter. */
public class ForeverScoutPackItem extends Item {
    public ForeverScoutPackItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.harmontide.forever_scout_pack.hint").withStyle(ChatFormatting.GRAY));
    }
}
