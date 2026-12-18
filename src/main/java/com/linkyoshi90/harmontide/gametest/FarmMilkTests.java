package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideConfig;
import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.block.CheeseShelfBlockEntity;
import com.linkyoshi90.harmontide.block.MilkingMachineBlockEntity;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.item.FarmMilk;
import com.linkyoshi90.harmontide.registry.ModAttachments;
import com.linkyoshi90.harmontide.registry.ModBlocks;
import com.linkyoshi90.harmontide.registry.ModComponents;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/** The milking machine on cows, goats and sheep, their cheeses, its milk slot, and girls putting their drops into chests (2026-12-18). */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class FarmMilkTests {
    private static final BlockPos MACHINE = new BlockPos(2, 2, 2);

    private static MilkingMachineBlockEntity machine(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.MILKING_MACHINE.get());
        MilkingMachineBlockEntity m = (MilkingMachineBlockEntity) helper.getBlockEntity(MACHINE);
        m.setOwner(UUID.randomUUID());
        return m;
    }

    private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type) {
        T animal = helper.spawn(type, MACHINE.east());
        animal.setNoAi(true);
        return animal;
    }

    @GameTest(template = PLATFORM, timeoutTicks = 120, batch = "farmMachineMilksEveryFiveMinutes")
    public static void machineMilksASheepEveryFiveMinutes(GameTestHelper helper) {
        MilkingMachineBlockEntity m = machine(helper);
        m.store().setItem(0, new ItemStack(Items.BUCKET, 4));
        Mob sheep = still(helper, EntityType.SHEEP);
        helper.runAfterDelay(90, () -> {
            ItemStack out = m.store().getItem(MilkingMachineBlockEntity.OUTPUT);
            check(out.is(Items.MILK_BUCKET) && out.get(ModComponents.MILK_SOURCE.get()) == FarmMilk.SHEEP, "sheep's milk in the milk slot");
            check(m.store().countItem(Items.MILK_BUCKET) == 1, "once, then she waits");
            long next = sheep.getData(ModAttachments.NEXT_MILK);
            check(next - helper.getLevel().getGameTime() > MilkingMachineBlockEntity.FARM_INTERVAL - 200, "five minutes until the next");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 120, batch = "farmMachineBucketsCannotBlockIt")
    public static void bucketsFromHoppersLeaveTheMilkSlotFree(GameTestHelper helper) {
        MilkingMachineBlockEntity m = machine(helper);
        var hopper = m.hopperHandler();
        for (int i = 0; i < MilkingMachineBlockEntity.SLOTS; i++) hopper.insertItem(i, new ItemStack(Items.BUCKET, 16), false);
        check(m.store().getItem(MilkingMachineBlockEntity.OUTPUT).isEmpty(), "no buckets in the milk slot");
        still(helper, EntityType.COW);
        helper.runAfterDelay(90, () -> {
            check(m.store().getItem(MilkingMachineBlockEntity.OUTPUT).is(Items.MILK_BUCKET), "a packed store still milks the cow");
            check(!hopper.extractItem(MilkingMachineBlockEntity.OUTPUT, 1, false).isEmpty(), "and the milk comes out");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 60, batch = "farmMilkByHandAndCheese")
    public static void goatsByHandAndEachMilksOwnCheese(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(5, 2, 5));
        Mob goat = still(helper, EntityType.GOAT);
        goat.setData(ModAttachments.NEXT_MILK, helper.getLevel().getGameTime() + 6000);   // the machine's wait doesn't stop a hand
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        ItemStack milk = player.getMainHandItem();
        check(milk.is(Items.MILK_BUCKET) && FarmMilk.ofStack(milk) == FarmMilk.GOAT, "a goat's bucket by hand");
        check(FarmMilk.ofStack(new ItemStack(Items.MILK_BUCKET)) == FarmMilk.COW, "a plain bucket is a cow's");

        helper.setBlock(new BlockPos(4, 2, 2), ModBlocks.CHEESE_SHELF.get());
        CheeseShelfBlockEntity shelf = (CheeseShelfBlockEntity) helper.getBlockEntity(new BlockPos(4, 2, 2));
        check(shelf.addMilk(milk) && shelf.addMilk(FarmMilk.SHEEP.bucket()) && shelf.addMilk(new ItemStack(Items.MILK_BUCKET)), "on the shelf");
        check(shelf.store().getItem(0).get(ModComponents.MILK_SOURCE.get()) == FarmMilk.GOAT, "goat cheese");
        check(shelf.store().getItem(1).get(ModComponents.MILK_SOURCE.get()) == FarmMilk.SHEEP, "sheep cheese");
        check(shelf.store().getItem(2).get(ModComponents.MILK_SOURCE.get()) == FarmMilk.COW, "cow cheese");
        check(helper.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING).stream()
                .noneMatch(r -> r.value().getResultItem(helper.getLevel().registryAccess()).is(ModItems.CHEESE.get())), "no cheese from the crafting grid");
        HarpyTestUtil.remove(player);
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 40, batch = "girlsStashDrops")
    public static void girlsPutTheirDropsInAChest(GameTestHelper helper) {
        boolean was = HarmontideConfig.STASH_DROPS.get();
        HarmontideConfig.STASH_DROPS.set(true);
        BlockPos chestAt = new BlockPos(5, 2, 5);
        helper.setBlock(chestAt, Blocks.CHEST);
        AbstractMonsterGirl girl = JackalopeTests.spawn(helper, GirlSpecies.values()[0], new BlockPos(1, 2, 1));
        girl.setNoAi(true);
        check(girl.spawnAtLocation(new ItemStack(Items.EGG, 3)) == null, "nothing left on the ground");
        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(chestAt);
        check(chest.countItem(Items.EGG) == 3, "the eggs are in the chest");
        HarmontideConfig.STASH_DROPS.set(false);
        check(girl.spawnAtLocation(new ItemStack(Items.FEATHER)) != null, "off: it falls as before");
        HarmontideConfig.STASH_DROPS.set(was);
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(10)).forEach(e -> e.discard());
        helper.succeed();
    }
}
