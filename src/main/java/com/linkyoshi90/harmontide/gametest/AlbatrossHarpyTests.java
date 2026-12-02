package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.AlbatrossHarpy;
import com.linkyoshi90.harmontide.entity.ai.SkittishGoal;
import com.linkyoshi90.harmontide.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/** Run with: ./gradlew runGameTestServer. Floor is at relative y=1. */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class AlbatrossHarpyTests {

    @GameTest(template = PLATFORM, timeoutTicks = 400, batch = "albatrossVanishesWhenApproached")
    public static void vanishesWhenApproached(GameTestHelper helper) {
        // Spawned like a natural spawn: helper.spawn would mark her persistent, and persistent mobs never vanish.
        AlbatrossHarpy albatross = ModEntities.ALBATROSS_HARPY.get().spawn(helper.getLevel(), helper.absolutePos(new BlockPos(7, 2, 7)),
                MobSpawnType.NATURAL);
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(7, 2, 12));
        helper.succeedWhen(() -> {
            check(albatross.isRemoved(), "a wild albatross should vanish when approached");
            HarpyTestUtil.remove(player);
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 400, batch = "albatrossLetsTrustedPeopleClose")
    public static void letsTrustedPeopleClose(GameTestHelper helper) {
        AlbatrossHarpy albatross = helper.spawn(ModEntities.ALBATROSS_HARPY.get(), new BlockPos(7, 2, 7));
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(7, 2, 10));
        albatross.setAffection(player, AlbatrossHarpy.TRUSTING);
        helper.onEachTick(() -> check(albatross.goalSelector.getAvailableGoals().stream()
                .noneMatch(g -> g.isRunning() && g.getGoal() instanceof SkittishGoal), "fled from someone she trusts"));
        helper.runAtTickTime(300, () -> {
            check(!albatross.isRemoved(), "vanished despite trusting the player");
            HarpyTestUtil.remove(player);
            helper.succeed();
        });
    }

    // attempts: where she circles and lands is random; she must take the fish in two of three tries
    @GameTest(template = PLATFORM, timeoutTicks = 1500, batch = "albatrossTakesFoodLeftOutForHer", attempts = 3, requiredSuccesses = 2)
    public static void takesFoodLeftOutForHer(GameTestHelper helper) {
        AlbatrossHarpy albatross = helper.spawn(ModEntities.ALBATROSS_HARPY.get(), new BlockPos(11, 2, 7));
        // Keeping a respectful distance, sneaking, as the field guide advises.
        ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(1, 2, 1));
        player.setShiftKeyDown(true);
        helper.onEachTick(() -> player.setShiftKeyDown(true));
        ItemEntity fish = helper.spawnItem(Items.COD, new BlockPos(11, 2, 11));
        fish.setThrower(player);
        helper.succeedWhen(() -> {
            check(albatross.getAffection(player) >= 2, "hasn't taken the fish yet (she is " + String.format("%.1f", albatross.getY() - fish.getY()) + " above it, "
                    + String.format("%.1f", Math.sqrt(albatross.distanceToSqr(fish.getX(), albatross.getY(), fish.getZ()))) + " across, fish alive " + fish.isAlive() + ", holding " + albatross.isHoldingSomething() + ")");
            HarpyTestUtil.remove(player);
        });
    }

    @GameTest(template = PLATFORM, batch = "albatrossNeedsAClearingToLand")
    public static void needsAClearingToLand(GameTestHelper helper) {
        BlockPos open = helper.absolutePos(new BlockPos(4, 2, 4));
        BlockPos cramped = helper.absolutePos(new BlockPos(10, 2, 10));
        helper.setBlock(new BlockPos(11, 2, 11), Blocks.OAK_LOG);
        check(AlbatrossHarpy.isClearing(helper.getLevel(), open), "flat open ground should be a clearing");
        check(!AlbatrossHarpy.isClearing(helper.getLevel(), cramped), "a tree trunk next to the spot should spoil it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 800, batch = "albatrossFollowsShips")
    public static void albatrossFollowsShips(GameTestHelper helper) {
        SeagullHarpyTests.buildSea(helper, false);
        com.linkyoshi90.harmontide.entity.AlbatrossHarpy bird = helper.spawn(com.linkyoshi90.harmontide.registry.ModEntities.ALBATROSS_HARPY.get(), new BlockPos(2, 3, 12));
        net.minecraft.server.level.ServerPlayer player = HarpyTestUtil.survivalPlayer(helper, new BlockPos(12, 3, 2));
        net.minecraft.world.entity.vehicle.Boat boat = SeagullHarpyTests.mannedBoat(helper, new BlockPos(12, 2, 2), player);
        helper.succeedWhen(() -> {
            boolean following = bird.goalSelector.getAvailableGoals().stream()
                    .anyMatch(g -> g.isRunning() && g.getGoal() instanceof com.linkyoshi90.harmontide.entity.ai.FollowBoatGoal f && f.getBoat() == boat);
            check(following && bird.isAlive() && bird.distanceToSqr(boat) < 10.0 * 10.0, "the wild albatross isn't flying with the boat");
            HarpyTestUtil.remove(player);
        });
    }
}
