package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.item.FamilyMilk;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/**
 * Pam's HarvestCraft 2 (2026-12-22): its recipes ask for c:milk, c:cheese, c:butter and c:icecream (read from pamhc2foodcore and
 * pamhc2foodextended for 1.21.1), so every milk, cheese, butter and ice cream of ours is in those tags, and a milk used up in a crafting
 * grid gives its bucket or bottle back.
 */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class PamCompatTests {
    private static TagKey<Item> c(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    @GameTest(template = PLATFORM, timeoutTicks = 20, batch = "pamRecipesTakeOurDairy")
    public static void pamRecipesTakeOurDairy(GameTestHelper helper) {
        for (FamilyMilk milk : FamilyMilk.values()) {
            ItemStack bucket = new ItemStack(ModItems.MILK.get(milk).get());
            check(bucket.is(c("milk")), milk + " milk is in c:milk");
            check(bucket.getCraftingRemainingItem().is(Items.BUCKET), milk + " milk leaves its bucket");
        }
        check(new ItemStack(ModItems.HOLSTAUR_MILK.get()).is(c("milk")), "holstaur milk is in c:milk");
        check(new ItemStack(ModItems.HOLSTAUR_MILK.get()).getCraftingRemainingItem().is(Items.GLASS_BOTTLE), "and leaves its bottle");
        check(new ItemStack(ModItems.CHEESE.get()).is(c("cheese")), "cheese is in c:cheese");
        check(new ItemStack(ModItems.BUTTER.get()).is(c("butter")), "butter is in c:butter");
        check(new ItemStack(ModItems.ICE_CREAM.get()).is(c("icecream")), "ice cream is in c:icecream");
        helper.succeed();
    }
}
