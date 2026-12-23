package com.linkyoshi90.harmontide.item;

import com.linkyoshi90.harmontide.entity.Dairy;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Cream and yogurt (2026-12-23), in any order on the grid: a bucket of milk (any family's or a cow's) and one to four bowls, plus a
 * sugar for yogurt. One bowl of cream or yogurt per bowl, with the milk's family and flavours (entity.Dairy); the bucket comes back.
 * Pam's HarvestCraft makes its own cream with its mixing bowl, so the two never clash.
 */
public class DairyBowlRecipe extends CustomRecipe {
    public static final int MAX_BOWLS = 4;
    private final boolean yogurt;

    public DairyBowlRecipe(CraftingBookCategory category, boolean yogurt) {
        super(category);
        this.yogurt = yogurt;
    }

    public static DairyBowlRecipe cream(CraftingBookCategory category) {
        return new DairyBowlRecipe(category, false);
    }

    public static DairyBowlRecipe yogurt(CraftingBookCategory category) {
        return new DairyBowlRecipe(category, true);
    }

    private Item food() {
        return this.yogurt ? ModItems.YOGURT.get() : ModItems.CREAM.get();
    }

    /** How many bowls, if the grid holds one milk, the bowls and (for yogurt) one sugar and nothing else; else 0. */
    private int bowls(CraftingInput input) {
        int milk = 0, bowls = 0, sugar = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            if (Dairy.isMilk(s)) milk++;
            else if (s.is(Items.BOWL)) bowls++;
            else if (s.is(Items.SUGAR)) sugar++;
            else return 0;
        }
        return milk == 1 && bowls >= 1 && bowls <= MAX_BOWLS && sugar == (this.yogurt ? 1 : 0) ? bowls : 0;
    }

    private static ItemStack milk(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) if (Dairy.isMilk(input.getItem(i))) return input.getItem(i);
        return ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return this.bowls(input) > 0;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        int bowls = this.bowls(input);
        return bowls == 0 ? ItemStack.EMPTY : Dairy.madeFrom(milk(input), this.food(), bowls);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return this.yogurt ? IceCreamRecipe.YOGURT.get() : IceCreamRecipe.CREAM.get();
    }
}
