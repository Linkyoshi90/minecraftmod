package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.Dairy;
import com.linkyoshi90.harmontide.item.DairyBowlRecipe;
import com.linkyoshi90.harmontide.item.FamilyMilk;
import com.linkyoshi90.harmontide.registry.ModComponents;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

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
        check(new ItemStack(ModItems.CREAM.get()).is(c("cream")), "cream is in c:cream");
        check(new ItemStack(ModItems.YOGURT.get()).is(c("yogurt")), "yogurt is in c:yogurt");
        check(new ItemStack(ModItems.CREAM.get()).getCraftingRemainingItem().is(Items.BOWL), "cream leaves its bowl");
        helper.succeed();
    }

    /** Cream from milk and bowls, yogurt with a sugar too: one per bowl, her family kept. */
    @GameTest(template = PLATFORM, timeoutTicks = 20, batch = "creamAndYogurtFromMilk")
    public static void creamAndYogurtFromMilk(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack milk = new ItemStack(ModItems.MILK.get(FamilyMilk.values()[0]).get());
        var cream = DairyBowlRecipe.cream(CraftingBookCategory.MISC);
        var yogurt = DairyBowlRecipe.yogurt(CraftingBookCategory.MISC);
        CraftingInput two = CraftingInput.of(3, 1, List.of(milk, new ItemStack(Items.BOWL), new ItemStack(Items.BOWL)));
        check(cream.matches(two, level) && !yogurt.matches(two, level), "milk and bowls make cream");
        ItemStack made = cream.assemble(two, level.registryAccess());
        check(made.is(ModItems.CREAM.get()) && made.getCount() == 2, "one per bowl: " + made);
        check(made.get(ModComponents.MILK_FAMILY.get()) == FamilyMilk.values()[0], "her family kept");
        check(Dairy.seconds(made) > 0, "with her effects");
        CraftingInput sweet = CraftingInput.of(3, 1, List.of(milk, new ItemStack(Items.SUGAR), new ItemStack(Items.BOWL)));
        check(yogurt.matches(sweet, level) && !cream.matches(sweet, level), "a sugar makes it yogurt");
        check(yogurt.assemble(sweet, level.registryAccess()).is(ModItems.YOGURT.get()), "yogurt");
        CraftingInput dry = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BOWL), new ItemStack(Items.BOWL)));
        check(!cream.matches(dry, level), "no milk, no cream");
        helper.succeed();
    }
}
