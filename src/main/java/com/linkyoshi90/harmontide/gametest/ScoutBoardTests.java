package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.Orders;
import com.linkyoshi90.harmontide.entity.ScoutBoard;
import com.linkyoshi90.harmontide.entity.Scouting;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.registry.ModComponents;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;
import static com.linkyoshi90.harmontide.gametest.JackalopeTests.spawn;

/** The scout board: its places, picking one for a pack, trips that go well or badly, a scout sent to a picked place (2026-12-19). */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class ScoutBoardTests {

    @GameTest(template = PLATFORM, timeoutTicks = 40, batch = "scoutBoardListsEveryPlace")
    public static void scoutBoardListsEveryPlace(GameTestHelper helper) {
        Map<String, ScoutBoard.Destination> all = ScoutBoard.all(helper.getLevel().getServer());
        check(all.size() >= 61, "the sheet's 61 places are on the board: " + all.size());
        ScoutBoard.Destination desert = all.get("biomes/desert"), temple = all.get("vanilla/jungle_temple"), lair = all.get("harmontide/dragon_lair");
        check(desert != null && desert.isBiome() && desert.fail() == 0.15F, "the desert, at the sheet's 15%");
        check(temple != null && temple.tables().contains(ResourceLocation.parse("minecraft:chests/jungle_temple")), "the jungle temple's chests");
        check(lair != null && lair.fail() == 0.6F, "the dragon lair, at 60%");
        check(all.get("vanilla/village_workshops").tables().size() == 11, "all eleven workshops: " + all.get("vanilla/village_workshops").tables());
        check(ScoutBoard.failChance(temple, 100) == temple.fail() * 0.75F, "a full friend fails a quarter less often");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 40, batch = "scoutBoardSetsThePack")
    public static void scoutBoardSetsThePack(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2), "board-picker");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.FOREVER_SCOUT_PACK.get()));
        ScoutBoard.choose(player, 0, "vanilla/jungle_temple");
        ScoutBoard.Target t = player.getMainHandItem().get(ModComponents.SCOUT_TARGET.get());
        check(t != null && t.id().equals("vanilla/jungle_temple") && t.name().equals("Jungle temple"), "the pack is set for the jungle temple: " + t);
        ScoutBoard.choose(player, 0, "nowhere/at_all");
        check(player.getMainHandItem().get(ModComponents.SCOUT_TARGET.get()).id().equals("vanilla/jungle_temple"), "a place not on the board changes nothing");
        ScoutBoard.choose(player, 0, "");
        check(!player.getMainHandItem().has(ModComponents.SCOUT_TARGET.get()), "her own home clears it");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUNDLE));
        ScoutBoard.choose(player, 0, "biomes/desert");
        check(!player.getMainHandItem().has(ModComponents.SCOUT_TARGET.get()), "only packs are set");
        HarpyTestUtil.remove(player);
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 40, batch = "scoutTripsGoWellOrBadly")
    public static void scoutTripsGoWellOrBadly(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        RandomSource random = RandomSource.create(7);
        ScoutBoard.Destination temple = ScoutBoard.get(server, "vanilla/jungle_temple");
        ScoutBoard.Destination sure = new ScoutBoard.Destination("t/sure", "vanilla", "sure", 0.0F, null, temple.tables());
        ScoutBoard.Destination doomed = new ScoutBoard.Destination("t/doomed", "vanilla", "doomed", 1.0F, null, temple.tables());
        int good = 0, bad = 0;
        for (int i = 0; i < 10; i++) {
            ScoutBoard.Trip ok = ScoutBoard.trip(helper.getLevel(), sure, 10, 50, random, null);
            check(!ok.failed(), "a place that never fails doesn't");
            good += ok.loot().stream().mapToInt(ItemStack::getCount).sum();
            ScoutBoard.Trip poor = ScoutBoard.trip(helper.getLevel(), doomed, 10, 0, random, null);
            check(poor.failed() && poor.loot().size() <= 3, "a failed trip brings two or three stacks at most: " + poor.loot());
            bad += poor.loot().stream().mapToInt(ItemStack::getCount).sum();
        }
        check(good > bad * 2, "a good trip brings far more than a bad one: " + good + " vs " + bad);
        ScoutBoard.Destination desert = ScoutBoard.get(server, "biomes/desert");
        ScoutBoard.Destination badDesert = new ScoutBoard.Destination("t/desert", "biomes", "desert", 1.0F, desert.biome(), List.of());
        for (int i = 0; i < 20; i++) {
            ScoutBoard.Trip poor = ScoutBoard.trip(helper.getLevel(), badDesert, 12, 0, random, null);   // (friendship would lower the 100%)
            check(poor.failed(), "a place that always fails does, to a new friend");
            check(poor.loot().stream().noneMatch(s -> s.is(Items.GOLD_INGOT)), "a bad trip never finds the rare one");
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 60, batch = "scoutGoesWhereTheBoardSays")
    public static void scoutGoesWhereTheBoardSays(GameTestHelper helper) {
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2), "board-scout");
        AbstractMonsterGirl girl = spawn(helper, GirlSpecies.CAPYBARA_RODENT, new BlockPos(4, 2, 4));
        girl.setAffection(player.getUUID(), Orders.AFFECTION);
        ItemStack pack = new ItemStack(ModItems.SCOUT_PACK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pack);
        ScoutBoard.choose(player, 0, "vanilla/desert_pyramid");
        check(Scouting.send(girl, player, player.getMainHandItem()), "she sets off");
        check(Scouting.returnDue(player, true).size() == 1, "and comes back");
        helper.runAfterDelay(2, () -> {
            ItemStack back = ItemStack.EMPTY;
            for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(16))) {
                if (e.getItem().is(ModItems.SCOUT_PACK.get())) back = e.getItem();
            }
            check(!back.isEmpty() && Scouting.hasFinds(back), "with a full pack");
            ScoutBoard.Target t = back.get(ModComponents.SCOUT_TARGET.get());
            check(t != null && t.id().equals("vanilla/desert_pyramid"), "still set for the desert pyramid");
            check(back.get(DataComponents.CONTAINER).nonEmptyStream().noneMatch(s -> s.is(Items.CACTUS)), "pyramid loot, not her home's finds");
            HarpyTestUtil.remove(player);
            helper.succeed();
        });
    }
}
