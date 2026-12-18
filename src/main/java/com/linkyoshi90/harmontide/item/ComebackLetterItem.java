package com.linkyoshi90.harmontide.item;

import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * What a forever scout pack becomes once its girl has left (entity/Wanderers): it names her. Left in a post box for a day, it calls her
 * home, and is used up when she comes.
 */
public class ComebackLetterItem extends Item {
    public ComebackLetterItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(UUID girl, String name) {
        ItemStack letter = new ItemStack(ModItems.COMEBACK_LETTER.get());
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Girl", girl);
        tag.putString("Name", name);
        letter.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return letter;
    }

    /** The girl this letter calls home, or null for a blank one. */
    @Nullable
    public static UUID girl(ItemStack stack) {
        if (!(stack.getItem() instanceof ComebackLetterItem)) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.hasUUID("Girl") ? tag.getUUID("Girl") : null;
    }

    public static String name(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getString("Name");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String name = name(stack);
        if (!name.isEmpty()) tooltip.add(Component.translatable("item.harmontide.comeback_letter.to", name).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.harmontide.comeback_letter.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
