package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideConfig;
import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.block.MilkingMachineBlockEntity;
import com.linkyoshi90.harmontide.block.PostBoxBlockEntity;
import com.linkyoshi90.harmontide.entity.BedRespawn;
import com.linkyoshi90.harmontide.entity.Lactation;
import com.linkyoshi90.harmontide.entity.Orders;
import com.linkyoshi90.harmontide.entity.Wanderers;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.entity.girl.SlimeGirl;
import com.linkyoshi90.harmontide.item.ComebackLetterItem;
import com.linkyoshi90.harmontide.item.FarmMilk;
import com.linkyoshi90.harmontide.item.InducedLactationPillItem;
import com.linkyoshi90.harmontide.registry.ModBlocks;
import com.linkyoshi90.harmontide.registry.ModComponents;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;
import static com.linkyoshi90.harmontide.gametest.JackalopeTests.spawn;

/** The post box, forever scout pack and comeback letter, the sorry mimic, friends back at the bed, the induced lactation pill (2026-12-18). */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class PostAndReturnTests {

    @GameTest(template = PLATFORM, timeoutTicks = 100, batch = "postBoxKeepsLettersFromHoppers")
    public static void postBoxKeepsLettersFromHoppers(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(2, 2, 2), boxPos = hopper.above();
        helper.setBlock(hopper, Blocks.HOPPER);
        helper.setBlock(boxPos, ModBlocks.POST_BOX.get());
        PostBoxBlockEntity box = (PostBoxBlockEntity) helper.getBlockEntity(boxPos);
        box.setItem(0, ComebackLetterItem.of(UUID.randomUUID(), "Nobody"));
        box.setItem(1, new ItemStack(Items.DIRT, 3));
        helper.runAfterDelay(60, () -> {
            HopperBlockEntity h = (HopperBlockEntity) helper.getBlockEntity(hopper);
            int dirt = 0;
            for (int i = 0; i < h.getContainerSize(); i++) {
                check(!h.getItem(i).is(ModItems.COMEBACK_LETTER.get()), "the letter never goes down the hopper");
                if (h.getItem(i).is(Items.DIRT)) dirt += h.getItem(i).getCount();
            }
            check(dirt == 3, "everything else does: " + dirt);
            check(box.getItem(0).is(ModItems.COMEBACK_LETTER.get()), "the letter stays in the box");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 200, batch = "foreverScoutPackAndComebackLetter")
    public static void foreverScoutPackAndComebackLetter(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2), "post-wanderer");
        AbstractMonsterGirl girl = spawn(helper, GirlSpecies.CAPYBARA_RODENT, new BlockPos(4, 2, 4));
        UUID id = girl.getUUID();
        AbstractMonsterGirl stranger = spawn(helper, GirlSpecies.HORSE_CENTAUR, new BlockPos(9, 2, 9));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FOREVER_SCOUT_PACK.get()));
        player.interactOn(stranger, InteractionHand.MAIN_HAND);
        check(stranger.isAlive() && player.getMainHandItem().is(ModItems.FOREVER_SCOUT_PACK.get()), "a stranger won't leave on your word");
        girl.setAffection(player.getUUID(), Orders.AFFECTION);
        player.interactOn(girl, InteractionHand.MAIN_HAND);
        check(girl.isRemoved(), "a friend sets off for good");
        Wanderers data = Wanderers.get(helper.getLevel().getServer());
        check(data.isAway(id), "and is away");
        ItemStack letter = ItemStack.EMPTY;
        for (ItemStack s : player.getInventory().items) if (ComebackLetterItem.girl(s) != null) letter = s;
        check(id.equals(ComebackLetterItem.girl(letter)), "the pack became her comeback letter");
        check(!player.getInventory().contains(new ItemStack(ModItems.FOREVER_SCOUT_PACK.get())), "the pack is gone");
        BlockPos boxPos = new BlockPos(7, 2, 3);
        helper.setBlock(boxPos, ModBlocks.POST_BOX.get());
        PostBoxBlockEntity box = (PostBoxBlockEntity) helper.getBlockEntity(boxPos);
        box.setOwner(player.getUUID());
        check(data.postDue(helper.getLevel().getServer(), true) >= 1, "she posts what she found into her friend's box");
        boolean any = false;
        for (int i = 0; i < box.getContainerSize(); i++) if (!box.getItem(i).isEmpty()) any = true;
        check(any, "there's something in the box");
        for (int i = 0; i < box.getContainerSize(); i++) box.setItem(i, ItemStack.EMPTY);
        box.setItem(5, letter.copy());
        letter.setCount(0);
        helper.runAfterDelay(30, () -> {
            check(data.isAway(id), "a letter just put in doesn't call her yet");
            box.ageLetters(PostBoxBlockEntity.LETTER_WAIT);
        });
        helper.runAfterDelay(70, () -> {
            check(!data.isAway(id), "a day in the box and she comes home");
            check(helper.getLevel().getEntity(id) instanceof AbstractMonsterGirl back && back.isAlive(), "she is here again");
            check(box.getItem(5).isEmpty(), "and the letter is used up");
            HarpyTestUtil.remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 100, batch = "foundOutMimicSaysSorry")
    public static void foundOutMimicSaysSorry(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2), "post-mimic");
        BlockPos loot = new BlockPos(6, 2, 6);
        helper.setBlock(loot, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(loot)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 11L);
        SlimeGirl mimic = SlimeGirl.springMimic(helper.getLevel(), helper.absolutePos(loot), player);
        check(mimic != null, "the chest was a mimic");
        float health = mimic.getHealth();
        boolean hurt = mimic.hurt(mimic.damageSources().playerAttack(player), 4.0F);
        check(!hurt && mimic.getHealth() == health, "hit once found out, she isn't hurt");
        check(mimic.isSorry() && mimic.getAction() == AbstractMonsterGirl.Action.BOW, "she bows, sorry: " + mimic.getAction());
        check(!mimic.hurt(mimic.damageSources().playerAttack(player), 4.0F), "and can't be hurt for a bit");
        int gifts = helper.getLevel().getEntitiesOfClass(ItemEntity.class, mimic.getBoundingBox().inflate(3)).size();
        check(gifts >= 1, "she leaves a few things from a dungeon chest's loot: " + gifts);
        check(mimic.isFleeing(), "then runs off");
        HarpyTestUtil.remove(player);
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 120, batch = "friendComesBackAtTheBed")
    public static void friendComesBackAtTheBed(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2), "post-respawn");
        boolean was = HarmontideConfig.FRIENDS_RESPAWN.get();
        HarmontideConfig.FRIENDS_RESPAWN.set(true);
        boolean faint = HarmontideConfig.FRIENDS_FAINT.get();
        HarmontideConfig.FRIENDS_FAINT.set(false);
        BlockPos bed = new BlockPos(10, 2, 10);
        player.setRespawnPosition(helper.getLevel().dimension(), helper.absolutePos(bed), 0.0F, true, false);
        AbstractMonsterGirl friend = spawn(helper, GirlSpecies.CAPYBARA_RODENT, new BlockPos(4, 2, 4));
        UUID id = friend.getUUID();
        friend.setAffection(player.getUUID(), Orders.AFFECTION);
        friend.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        friend.hurt(friend.damageSources().generic(), 10000);
        check(friend.isRemoved(), "she falls, and slips away");
        BedRespawn data = BedRespawn.get(helper.getLevel().getServer());
        check(data.isWaiting(id), "and waits to come back at her friend's bed");
        helper.runAfterDelay(40, () -> {
            // only this test's ground, and never a merfolk scale: a mermaid in a test running alongside sheds them when hurt
            var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, friend.getBoundingBox().inflate(4).intersect(helper.getBounds()),
                    e -> !e.getItem().is(com.linkyoshi90.harmontide.registry.ModItems.MERFOLK_SCALE.get()));
            check(dropped.isEmpty(), "she drops nothing where she fell: " + dropped.stream().map(e -> e.getItem().toString()).toList());
            data.respawnDue(helper.getLevel().getServer());
            check(helper.getLevel().getEntity(id) instanceof AbstractMonsterGirl back && back.isAlive() && back.getHealth() == back.getMaxHealth()
                    && back.getMainHandItem().is(Items.IRON_SWORD) && back.blockPosition().closerThan(helper.absolutePos(bed), 3), "she's back at the bed, whole, sword in hand");
            check(!data.isWaiting(id), "no longer waiting");
            HarmontideConfig.FRIENDS_RESPAWN.set(was);
            HarmontideConfig.FRIENDS_FAINT.set(faint);
            HarpyTestUtil.remove(player);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 140, batch = "pillMakesAPigGiveMilk")
    public static void pillMakesAPigGiveMilk(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(1, 2, 1), "post-pill");
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(3, 2, 2));
        pig.setNoAi(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(pig, InteractionHand.MAIN_HAND);
        check(player.getMainHandItem().is(Items.BUCKET), "a pig gives no milk on its own");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INDUCED_LACTATION_PILL.get(), 2));
        player.interactOn(pig, InteractionHand.MAIN_HAND);
        check(Lactation.inducedAnimal(pig) && player.getMainHandItem().getCount() == 1, "the pill is taken");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(pig, InteractionHand.MAIN_HAND);
        ItemStack milk = player.getMainHandItem();
        check(milk.is(Items.MILK_BUCKET) && milk.get(ModComponents.MILK_SOURCE.get()) == FarmMilk.ANIMAL, "a bucket of pig's milk: " + milk);
        AbstractMonsterGirl girl = spawn(helper, GirlSpecies.CAPYBARA_RODENT, new BlockPos(8, 2, 8));
        check(!Lactation.isLactating(girl), "a girl isn't lactating by herself");
        InducedLactationPillItem.feed(girl);
        check(Lactation.isLactating(girl), "a pill and she is");
        BlockPos machinePos = new BlockPos(2, 2, 2);
        helper.setBlock(machinePos, ModBlocks.MILKING_MACHINE.get());
        MilkingMachineBlockEntity machine = (MilkingMachineBlockEntity) helper.getBlockEntity(machinePos);
        machine.setOwner(player.getUUID());
        machine.store().setItem(0, new ItemStack(Items.BUCKET, 2));
        helper.runAfterDelay(100, () -> {
            ItemStack out = machine.store().getItem(MilkingMachineBlockEntity.OUTPUT);
            check(out.is(Items.MILK_BUCKET) && out.get(ModComponents.MILK_SOURCE.get()) == FarmMilk.ANIMAL, "the machine milks her too: " + out);
            HarpyTestUtil.remove(player);
            helper.succeed();
        });
    }
}
