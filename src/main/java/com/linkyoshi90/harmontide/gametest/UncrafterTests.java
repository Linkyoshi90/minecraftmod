package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.block.UncrafterBlockEntity;
import com.linkyoshi90.harmontide.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/** The uncrafter (2026-12-23): recipes read backwards, lossy by luck and wear, only on redstone, hoppers in at the input and out of the parts. */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class UncrafterTests {
    @GameTest(template = PLATFORM, timeoutTicks = 20, batch = "uncrafterReadsRecipesBackwards")
    public static void uncrafterReadsRecipesBackwards(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var recipes = level.getRecipeManager();
        var stick = UncrafterBlockEntity.undo(recipes, level.registryAccess(), Items.STICK);
        check(stick != null && stick.count() == 4 && stick.parts().size() == 2, "four sticks come from two planks: " + stick);
        for (ItemStack part : stick.parts()) check(part.is(ItemTags.PLANKS), "planks, not bamboo: " + part);
        var cake = UncrafterBlockEntity.undo(recipes, level.registryAccess(), Items.CAKE);
        check(cake != null, "a cake comes apart");
        for (ItemStack part : cake.parts()) check(!part.is(Items.MILK_BUCKET), "but its milk is gone for good");
        check(UncrafterBlockEntity.undo(recipes, level.registryAccess(), Items.DIRT) == null, "dirt is not crafted");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        check(Math.abs(UncrafterBlockEntity.chance(0, pick) - UncrafterBlockEntity.BASE_CHANCE) < 1e-4, "the base chance");
        check(UncrafterBlockEntity.chance(1000, pick) <= UncrafterBlockEntity.MAX_CHANCE, "never certain, however lucky");
        check(UncrafterBlockEntity.chance(-1000, pick) >= UncrafterBlockEntity.MIN_CHANCE, "never hopeless");
        check(UncrafterBlockEntity.chance(1, pick) > UncrafterBlockEntity.chance(0, pick), "luck helps");
        pick.setDamageValue(pick.getMaxDamage() / 2);
        check(UncrafterBlockEntity.chance(0, pick) < UncrafterBlockEntity.BASE_CHANCE * 0.51F, "a worn pick gives back less");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 140, batch = "uncrafterRunsOnRedstone")
    public static void uncrafterRunsOnRedstone(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3), above = pos.above(), below = pos.below(), side = pos.east();
        helper.setBlock(pos, ModBlocks.UNCRAFTER.get());
        UncrafterBlockEntity uncrafter = (UncrafterBlockEntity) helper.getBlockEntity(pos);
        check(!uncrafter.canPlaceItem(3, new ItemStack(Items.STICK)), "nothing goes into a parts slot");
        helper.setBlock(above, Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING, net.minecraft.core.Direction.DOWN));
        HopperBlockEntity in = (HopperBlockEntity) helper.getBlockEntity(above);
        in.setItem(0, new ItemStack(Items.STICK, 8));
        helper.runAfterDelay(60, () -> {
            ItemStack input = uncrafter.getItem(UncrafterBlockEntity.INPUT);
            check(input.is(Items.STICK) && input.getCount() == 8, "the hopper above fills the input: " + input);
            for (int i = 1; i < UncrafterBlockEntity.SLOTS; i++) check(uncrafter.getItem(i).isEmpty(), "and nothing happens without redstone");
            helper.setBlock(side, Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(75, () -> {
            check(uncrafter.getItem(UncrafterBlockEntity.INPUT).getCount() == 4, "one pulse takes one craft's worth: "
                    + uncrafter.getItem(UncrafterBlockEntity.INPUT));
            int planks = 0;
            for (int i = 1; i < UncrafterBlockEntity.SLOTS; i++) {
                ItemStack s = uncrafter.getItem(i);
                if (s.isEmpty()) continue;
                check(s.is(ItemTags.PLANKS), "only planks come out: " + s);
                planks += s.getCount();
            }
            check(planks <= 2, "never more than went in: " + planks);
            helper.setBlock(below, Blocks.HOPPER);
        });
        helper.runAfterDelay(110, () -> {
            check(uncrafter.getItem(UncrafterBlockEntity.INPUT).getCount() == 4, "a steady signal works once; the hopper below leaves the input");
            for (int i = 1; i < UncrafterBlockEntity.SLOTS; i++) check(uncrafter.getItem(i).isEmpty(), "the hopper below takes the parts");
            helper.succeed();
        });
    }
}
