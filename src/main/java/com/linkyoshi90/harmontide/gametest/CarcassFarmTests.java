package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideConfig;
import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.Carcass;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/** Mob farms and carcasses (2026-12-20): an animal dying over a hopper drops its loot as ever; a carcass over a hopper empties into it. */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class CarcassFarmTests {

    private static int count(GameTestHelper helper, HopperBlockEntity hopper, BlockPos near, Item item) {
        int n = 0;
        for (int i = 0; i < hopper.getContainerSize(); i++) if (hopper.getItem(i).is(item)) n += hopper.getItem(i).getCount();
        for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(near)).inflate(3))) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
        }
        return n;
    }

    @GameTest(template = PLATFORM, timeoutTicks = 60, batch = "animalOverHopperDropsAsEver")
    public static void animalOverHopperDropsAsEver(GameTestHelper helper) {
        boolean was = HarmontideConfig.FOOD_WEB.get();
        HarmontideConfig.FOOD_WEB.set(true);
        BlockPos hopperPos = new BlockPos(3, 2, 3), wildPos = new BlockPos(9, 2, 9);
        helper.setBlock(hopperPos, Blocks.HOPPER);
        Cow farmed = helper.spawn(EntityType.COW, hopperPos.above());
        Cow wild = helper.spawn(EntityType.COW, wildPos);
        farmed.setNoAi(true);
        wild.setNoAi(true);
        farmed.hurt(farmed.damageSources().inWall(), 1000);
        wild.hurt(wild.damageSources().inWall(), 1000);
        helper.runAfterDelay(40, () -> {
            HarmontideConfig.FOOD_WEB.set(was);
            HopperBlockEntity hopper = (HopperBlockEntity) helper.getBlockEntity(hopperPos);
            check(count(helper, hopper, hopperPos, Items.BEEF) >= 1, "the farmed cow's beef went down the hopper");
            check(helper.getLevel().getEntitiesOfClass(Carcass.class, new AABB(helper.absolutePos(hopperPos)).inflate(2)).isEmpty(), "and left no carcass");
            check(!helper.getLevel().getEntitiesOfClass(Carcass.class, new AABB(helper.absolutePos(wildPos)).inflate(2)).isEmpty(), "a wild cow still leaves one");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 80, batch = "carcassOverHopperEmptiesIntoIt")
    public static void carcassOverHopperEmptiesIntoIt(GameTestHelper helper) {
        BlockPos hopperPos = new BlockPos(4, 2, 4);
        Cow cow = helper.spawn(EntityType.COW, hopperPos.above());
        cow.setNoAi(true);
        Carcass c = Carcass.of(helper.getLevel(), cow);           // made before the hopper was there (an old farm's carcass)
        cow.discard();
        check(c != null && c.meat() == 8, "a cow's carcass with all its meat");
        helper.setBlock(hopperPos, Blocks.HOPPER);
        helper.runAfterDelay(50, () -> {
            check(c.isRemoved(), "over a hopper, it's gone");
            HopperBlockEntity hopper = (HopperBlockEntity) helper.getBlockEntity(hopperPos);
            check(count(helper, hopper, hopperPos, Items.BEEF) == 8, "with all eight beef into the hopper");
            check(count(helper, hopper, hopperPos, Items.LEATHER) == 2 && count(helper, hopper, hopperPos, Items.BONE) >= 1, "its leather and a bone too");
            helper.succeed();
        });
    }
}
