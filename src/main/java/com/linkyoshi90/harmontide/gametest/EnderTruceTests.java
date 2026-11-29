package com.linkyoshi90.harmontide.gametest;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.Bonded;
import com.linkyoshi90.harmontide.entity.EnderTruce;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.item.DragonDaughterEggItem;
import com.linkyoshi90.harmontide.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.PLATFORM;
import static com.linkyoshi90.harmontide.gametest.HarpyTestUtil.check;

/**
 * The truce with the Ender Dragon (entity/EnderTruce). The test server has no End, so the dragon is met in the test world (with no
 * fight to end there, she keeps still afterwards): the bed scene, her peace, and her daughters' eggs.
 */
@GameTestHolder(HarmontideMod.MODID)
@PrefixGameTestTemplate(false)
public class EnderTruceTests {

    private static BlockPos bed(GameTestHelper helper) {
        BlockPos foot = new BlockPos(3, 2, 3), head = foot.north();
        helper.setBlock(foot, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(head, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD));
        return helper.absolutePos(head);
    }

    private static EnderDragon dragon(GameTestHelper helper, float healthPart) {
        EnderDragon d = helper.spawn(EntityType.ENDER_DRAGON, new BlockPos(4, 12, 4));
        d.setNoAi(true);
        d.setHealth(d.getMaxHealth() * healthPart);
        return d;
    }

    @GameTest(template = PLATFORM, timeoutTicks = 60, batch = "strongEnderDragonIgnoresTheBed")
    public static void strongEnderDragonIgnoresTheBed(GameTestHelper helper) {
        ServerPlayer p = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2));
        EnderDragon d = dragon(helper, 0.8F);
        check(!EnderTruce.start(p, d, bed(helper)), "above half her health she fights on");
        d.discard();
        HarpyTestUtil.remove(p);
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 400, batch = "weakEnderDragonMakesPeaceInBed")
    public static void weakEnderDragonMakesPeaceInBed(GameTestHelper helper) {
        ServerPlayer p = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2));
        p.setData(EnderTruce.OWED, 0);
        EnderDragon d = dragon(helper, 0.4F);
        check(EnderTruce.start(p, d, bed(helper)), "worn down, she answers the bed");
        check(p.isSleeping(), "the player lies down");
        helper.runAfterDelay(EnderTruce.ARRIVES + 5, () -> check(d.distanceToSqr(Vec3.atCenterOf(p.getSleepingPos().orElseThrow())) < 36,
                "she came down beside the bed"));
        helper.succeedWhen(() -> {
            check(d.getTags().contains(EnderTruce.CALMED), "she is at peace");
            check(!p.isSleeping(), "the player is up again");
            check(p.getData(EnderTruce.OWED) == EnderTruce.DAUGHTERS, "daughters owed");
            float before = d.getHealth();
            d.hurt(helper.getLevel().damageSources().playerAttack(p), 20.0F);
            check(d.getHealth() == before, "she is not hurt any more");
            check(EnderTruce.giveDaughters(p) == EnderTruce.DAUGHTERS, "three eggs on leaving");
            check(p.getInventory().countItem(ModItems.DRAGON_DAUGHTER_EGG.get()) == EnderTruce.DAUGHTERS, "three eggs in the bag");
            boolean ender = false;
            for (ItemStack s : p.getInventory().items) ender |= DragonDaughterEggItem.species(s) == GirlSpecies.ENDER_DRAGON;
            check(ender, "one of them is always an Ender Dragon girl");
            check(EnderTruce.giveDaughters(p) == 0, "only once");
            d.discard();
            HarpyTestUtil.remove(p);
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 60, batch = "dragonDaughterHatchesFondButFatherless")
    public static void dragonDaughterHatchesFondButFatherless(GameTestHelper helper) {
        ServerPlayer p = HarpyTestUtil.survivalPlayer(helper, new BlockPos(2, 2, 2));
        ItemStack egg = DragonDaughterEggItem.of(GirlSpecies.WYVERN_DRAGON);
        check(DragonDaughterEggItem.species(egg) == GirlSpecies.WYVERN_DRAGON, "the egg knows her kind");
        p.setItemInHand(InteractionHand.MAIN_HAND, egg);
        BlockPos ground = helper.absolutePos(new BlockPos(4, 1, 4));
        egg.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
        AbstractMonsterGirl girl = null;
        for (AbstractMonsterGirl g : helper.getLevel().getEntitiesOfClass(AbstractMonsterGirl.class, new net.minecraft.world.phys.AABB(ground).inflate(3))) {
            if (g.getSpecies() == GirlSpecies.WYVERN_DRAGON) girl = g;
        }
        check(girl != null, "a wyvern hatched");
        check(!girl.isBaby(), "grown already");
        check(girl.getAffection(p) >= Bonded.FULL_AFFECTION, "wholly fond of the player: " + girl.getAffection(p));
        check(girl.getFather() == null, "she doesn't take them for her father");
        check(p.getMainHandItem().isEmpty(), "the egg is used up");
        girl.discard();
        HarpyTestUtil.remove(p);
        helper.succeed();
    }
}
