package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.block.CrafterFilterBlockEntity;
import com.linkyoshi90.harmontide.block.ItemQuery;
import com.linkyoshi90.harmontide.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Predicate;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/** The crafter filter (2026-12-22): its query language, and items routed through it into the crafter's squares. */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class CrafterFilterTests {

    private static boolean q(String query, ItemStack stack) {
        try {
            return ItemQuery.parse(query).test(stack);
        } catch (ItemQuery.Error e) {
            throw new AssertionError("'" + query + "' should read: " + e.getMessage());
        }
    }

    private static void broken(String query) {
        try {
            ItemQuery.parse(query);
        } catch (ItemQuery.Error e) {
            return;
        }
        throw new AssertionError("'" + query + "' should not read");
    }

    @GameTest(template = PLATFORM, timeoutTicks = 20, batch = "crafterFilterQueriesRead")
    public static void crafterFilterQueriesRead(GameTestHelper helper) {
        ItemStack bread = new ItemStack(Items.BREAD), log = new ItemStack(Items.OAK_LOG), named = new ItemStack(Items.PAPER);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Cheese Recipe"));
        check(q("id = minecraft:bread", bread) && !q("id = minecraft:bread", log), "id");
        check(q("item type = minecraft:bread", bread) && q("type = 'minecraft:logs'", log), "type is the id or a tag");
        check(q("tag = minecraft:logs", log) && q("tag = '#minecraft:logs'", log) && !q("tag = minecraft:logs", bread), "tags");
        check(q("tag like 'minecraft:log%'", log), "tag like");
        check(q("mod = minecraft", bread) && q("source = 'Minecraft'", bread) && !q("source = pipez", bread), "the mod it comes from");
        check(q("name like '%cheese%'", named) && q("NAME LIKE '%CHEESE%'", named) && !q("name like '%cheese%'", bread), "anvil names, any case");
        check(q("name = Bread", bread), "the item's own name: " + bread.getHoverName().getString());
        check(q("name matches 'ch(ee)+se'", named) && q("name like 'Cheese R_cipe'", named), "regex and _");
        check(q("where id in (minecraft:apple, 'minecraft:bread')", bread) && q("id not in (minecraft:apple)", bread), "in, not in");
        check(q("tag = minecraft:logs or (mod = minecraft and not id = minecraft:oak_log)", bread), "or, and, not, brackets");
        check(q("id != minecraft:apple", bread) && !q("id <> minecraft:bread", bread), "!= and <>");
        check(q("any", log), "any takes everything");
        Predicate<ItemStack> none = ItemQuery.parseOrNothing("");
        check(!none.test(bread), "an empty query takes nothing");
        broken("name lik 'x'");
        broken("name like 'x");
        broken("colour = red");
        broken("(id = minecraft:bread");
        broken("name matches '(['");
        broken("id = minecraft:bread bread");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 120, batch = "crafterFilterRoutesBySquare")
    public static void crafterFilterRoutesBySquare(GameTestHelper helper) {
        BlockPos crafterPos = new BlockPos(3, 2, 3), filterPos = crafterPos.above(), hopperPos = filterPos.above();
        helper.setBlock(crafterPos, Blocks.CRAFTER);
        helper.setBlock(filterPos, ModBlocks.CRAFTER_FILTER.get());
        CrafterBlockEntity crafter = (CrafterBlockEntity) helper.getBlockEntity(crafterPos);
        CrafterFilterBlockEntity filter = (CrafterFilterBlockEntity) helper.getBlockEntity(filterPos);
        filter.setQuery(0, "id = minecraft:bread");
        filter.setQuery(2, "id = minecraft:bread");
        filter.setQuery(4, "tag = minecraft:logs");
        filter.setQuery(1, "id = minecraft:stick");
        crafter.setSlotState(1, false);                                   // a square switched off on the crafter takes nothing
        check(filter.insert(new ItemStack(Items.STICK), false).getCount() == 1, "a stick finds only a disabled square");
        check(filter.insert(new ItemStack(Items.DIRT), true).getCount() == 1, "dirt matches no square");
        helper.setBlock(hopperPos, Blocks.HOPPER);
        HopperBlockEntity hopper = (HopperBlockEntity) helper.getBlockEntity(hopperPos);
        hopper.setItem(0, new ItemStack(Items.BREAD, 4));
        hopper.setItem(1, new ItemStack(Items.OAK_LOG, 1));
        hopper.setItem(2, new ItemStack(Items.DIRT, 1));
        helper.runAfterDelay(100, () -> {
            check(crafter.getItem(0).is(Items.BREAD) && crafter.getItem(2).is(Items.BREAD)
                    && crafter.getItem(0).getCount() + crafter.getItem(2).getCount() == 4, "bread shared between its two squares: "
                    + crafter.getItem(0) + ", " + crafter.getItem(2));
            check(Math.abs(crafter.getItem(0).getCount() - crafter.getItem(2).getCount()) <= 1, "evenly");
            check(crafter.getItem(4).is(Items.OAK_LOG), "the log in the middle");
            for (int i : new int[] {1, 3, 5, 6, 7, 8}) check(crafter.getItem(i).isEmpty(), "nothing in square " + (i + 1));
            boolean dirtLeft = false;
            for (int i = 0; i < hopper.getContainerSize(); i++) if (hopper.getItem(i).is(Items.DIRT)) dirtLeft = true;
            check(dirtLeft, "the dirt stays in the hopper");
            helper.succeed();
        });
    }
}
