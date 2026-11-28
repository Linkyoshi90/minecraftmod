package com.linkyoshi90.harmontide.entity.ai;

import com.linkyoshi90.harmontide.entity.BedCall;
import com.linkyoshi90.harmontide.entity.BedSharing;
import com.linkyoshi90.harmontide.entity.Bonded;
import com.linkyoshi90.harmontide.entity.Group;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHooks;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A monster girl who trusts a player enough ({@link Bonded#BED_AFFECTION}) may join them when they lie down in a
 * bed: once a night she makes up her mind ({@link Bonded#bedChance}, better the more she likes them), comes over,
 * hops into the bed beside them and lies down. If the player sleeps right through to morning she is expecting
 * (see {@code BedSharing}). Nothing more than that is shown, unless the nsfw option is on: then she says so, and a
 * biped kneels astride him and bounces while anyone else rocks along the mattress
 * (see {@link com.linkyoshi90.harmontide.entity.Nsfw}). The night still passes as it always does.
 * When he has called out and she is pregnant, resting, or has already declined the night, she sometimes comes anyway
 * and kneels for a blowjob. That does not share the bed and does not conceive. The young stay out. A grown daughter
 * still needs a condom in his inventory, and it is not used up.
 * <p>
 * Under a full moon her hormones answer the moonlight: she comes without fail, eyes aglow ({@link Bonded#isMoonstruck}),
 * and waits by the bed while another has her turn. Once she has had hers she is expecting, her eyes go back to normal
 * and, worn out, she lies down to sleep beside the bed. The night waits until the last of them is done.
 */
public class ShareBedGoal<T extends PathfinderMob & Bonded> extends Goal {
    public static final double RANGE = 24.0;
    /** Close enough to the bed to hop in. */
    private static final double HOP_DISTANCE_SQR = 2.5 * 2.5;
    private static final int GIVE_UP_TICKS = 600;
    /** How long a full-moon turn in the bed lasts. */
    public static final int TURN_TICKS = 200;
    /** Where she waits for her turn. */
    private static final double WAIT_DISTANCE_SQR = 3.0 * 3.0;
    /** How long the blowjob lasts once she is kneeling, and how often an unwilling girl offers one. */
    private static final int ORAL_TICKS = 200;
    private static final int ORAL_ODDS = 3;
    /** Girls on their way to kneel, or already kneeling. Other scenes leave them alone. */
    private static final Set<Mob> ORAL = Collections.newSetFromMap(new WeakHashMap<>());

    private final T mob;
    private Player partner;
    private BlockPos bed;
    private int scanDelay;
    private int ticks;
    private boolean inBed;
    /** Tonight is a full moon (decided when she sets off). */
    private boolean moon;
    private int turn;
    /** Her turn is over: she sleeps beside the bed until morning. */
    private boolean spent;
    /** The night (day number) she last made up her mind about, and about whom. */
    private long decidedNight = -1;
    @Nullable
    private UUID decidedFor;
    private boolean decidedYes;
    /** She is giving a blowjob instead of sharing the bed. */
    private boolean oral;
    private boolean oralFinished;
    private int posed;
    private long oralNight = -1;
    @Nullable
    private UUID oralFor;
    private boolean oralYes;
    private boolean oralDone;

    /** True while she is coming to kneel, or kneeling. Not a night in the bed. */
    public static boolean offeringOral(Mob mob) {
        return ORAL.contains(mob);
    }

    public ShareBedGoal(T mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (--this.scanDelay > 0) return false;
        this.scanDelay = 20;
        if (this.mob.isOrderedToSit() || this.mob.getTarget() != null || this.mob.isInWater() || Group.guest(this.mob)) return false;
        if (this.busyElsewhere()) return false;
        boolean sexOk = this.mob.canShareBed();
        // Pregnant, resting, or otherwise not up for sex can still be grown. The young, and the men, are not offered a blowjob.
        if (!sexOk && (com.linkyoshi90.harmontide.entity.Nsfw.man(this.mob)
                || !this.mob.getGestation().ignoringTerm(this.mob::canShareBed))) return false;
        boolean onPost = com.linkyoshi90.harmontide.entity.Orders.holdsPlace(this.mob);   // a guard only leaves her post when called
        Player best = null;
        for (Player p : this.mob.level().players()) {
            if (!p.isSleeping() || p.isSpectator() || p.distanceToSqr(this.mob) > RANGE * RANGE) continue;
            if (onPost && !(p instanceof ServerPlayer caller && BedCall.isCalling(caller))) continue;
            if (!this.mob.trustsEnoughForBed(p)) {
                // The old bed refusal, and the same line if he called and she might have knelt instead.
                boolean called = p instanceof ServerPlayer sp && BedCall.isCalling(sp);
                if ((sexOk || called) && this.mob.level() instanceof ServerLevel server) {
                    com.linkyoshi90.harmontide.entity.Condom.mention(server, this.mob, p);
                }
                continue;
            }
            if (best == null || p.distanceToSqr(this.mob) < best.distanceToSqr(this.mob)) best = p;
        }
        if (best == null || best.getSleepingPos().isEmpty()) return false;
        if (com.linkyoshi90.harmontide.entity.Play.locked(best)) return false;
        if (sexOk && this.wantsTo(best)) {
            this.oral = false;
            this.partner = best;
            this.bed = best.getSleepingPos().get();
            return true;
        }
        if (!this.oralInstead(best)) return false;
        this.oral = true;
        this.partner = best;
        this.bed = best.getSleepingPos().get();
        if (this.bedTaken()) {   // someone is already having sex there
            this.oral = false;
            this.partner = null;
            this.bed = null;
            return false;
        }
        return true;
    }

    /** A blowjob, instead of the night. Only when he called, and only sometimes, and never on the test server. */
    private boolean oralInstead(Player player) {
        if (GameTestHooks.isGametestServer() || !com.linkyoshi90.harmontide.entity.Nsfw.on()) return false;
        if (!(player instanceof ServerPlayer caller) || !BedCall.isCalling(caller)) return false;
        if (com.linkyoshi90.harmontide.entity.Nsfw.man(this.mob)) return false;
        if (!this.mob.getGestation().ignoringTerm(this.mob::canShareBed)) return false;
        return this.oralTonight(player);
    }

    /** One roll a night. After she has knelt, she does not come back for another. */
    private boolean oralTonight(Player player) {
        long night = (this.mob.level().getDayTime() + 12000L) / 24000L;
        if (this.oralDone && night == this.oralNight && player.getUUID().equals(this.oralFor)) return false;
        if (night != this.oralNight || !player.getUUID().equals(this.oralFor)) {
            this.oralNight = night;
            this.oralFor = player.getUUID();
            this.oralDone = false;
            this.oralYes = this.mob.getRandom().nextInt(ORAL_ODDS) == 0;
        }
        return this.oralYes;
    }

    /** Already in some other scene. The bed goal should not pull her out of it for a blowjob. */
    private boolean busyElsewhere() {
        if (com.linkyoshi90.harmontide.entity.Play.busy(this.mob)) return true;
        return com.linkyoshi90.harmontide.entity.WildEncounter.active(this.mob)
                || com.linkyoshi90.harmontide.entity.Breastfeed.active(this.mob)
                || com.linkyoshi90.harmontide.entity.Horniness.active(this.mob)
                || Group.active(this.mob)
                || com.linkyoshi90.harmontide.entity.Bathing.active(this.mob)
                || com.linkyoshi90.harmontide.entity.Dreaming.active(this.mob)
                || com.linkyoshi90.harmontide.entity.NpcSex.active(this.mob)
                || com.linkyoshi90.harmontide.entity.MorningOral.posing(this.mob)
                || com.linkyoshi90.harmontide.entity.MorningOral.pending(this.mob);
    }

    /** One roll per night and player: tonight she either comes or she doesn't. */
    private boolean wantsTo(Player player) {
        long night = (this.mob.level().getDayTime() + 12000L) / 24000L;   // from noon to noon: a whole night is one roll
        if (night != this.decidedNight || !player.getUUID().equals(this.decidedFor)) {
            this.decidedNight = night;
            this.decidedFor = player.getUUID();
            this.decidedYes = BedSharing.fullMoon(this.mob.level()) || this.mob.getRandom().nextFloat() < this.mob.bedChanceFor(player) + com.linkyoshi90.harmontide.entity.Missing.bedBonus(this.mob, player);
        }
        return this.decidedYes;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.partner == null || !this.partner.isAlive() || !this.partner.isSleeping() || this.mob.getTarget() != null
                || this.mob.isOrderedToSit() || Group.guest(this.mob)) return false;
        if (this.oral) return !this.oralFinished && !this.bedTaken() && (this.inBed || this.ticks < GIVE_UP_TICKS);
        return this.spent || this.mob.canShareBed() && (this.inBed || this.ticks < GIVE_UP_TICKS);
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.turn = 0;
        this.inBed = false;
        this.spent = false;
        this.posed = 0;
        this.oralFinished = false;
        if (this.oral) {
            this.moon = false;
            ORAL.add(this.mob);
            return;
        }
        this.moon = BedSharing.fullMoon(this.mob.level());
        if (this.moon && !BedSharing.nightWaits(this.partner)) {   // the first of them to answer the moon tonight
            this.partner.displayClientMessage(Component.translatable("message.harmontide.full_moon_visitors"), false);
        }
        this.mob.setMoonstruck(this.moon);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /**
     * Where she lies: on the mattress beside the sleeper, her feet at the foot end and her head on the pillow
     * (she faces the foot of the bed; the "lie" pose tips her over backwards).
     */
    public static Vec3 spotInBed(Level level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        Direction facing = state.hasProperty(BedBlock.FACING) ? state.getValue(BedBlock.FACING) : Direction.NORTH;
        Direction side = facing.getClockWise();
        Vec3 headCentre = Vec3.atBottomCenterOf(head);
        return headCentre.add(facing.getStepX() * -1.1 + side.getStepX() * 0.3, 0.5625, facing.getStepZ() * -1.1 + side.getStepZ() * 0.3);
    }

    /** The direction she faces while in the bed (towards its foot). */
    public static float yawInBed(Level level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        Direction facing = state.hasProperty(BedBlock.FACING) ? state.getValue(BedBlock.FACING) : Direction.NORTH;
        return facing.getOpposite().toYRot();
    }

    @Override
    public void tick() {
        if (this.oral) {
            this.tickOral();
            return;
        }
        this.ticks++;
        if (this.spent) {
            this.mob.getNavigation().stop();
            if (this.ticks % 20 == 0) this.mob.settleInBed();   // whatever else she started, she lies back down
            return;
        }
        if (this.inBed) {
            this.stayInBed();
            if (this.moon && ++this.turn >= TURN_TICKS && !Group.holding(this.mob)) this.finishTurn();
            return;
        }
        this.mob.getLookControl().setLookAt(this.partner);
        Vec3 spot = spotInBed(this.mob.level(), this.bed);
        if (this.moon && this.bedTaken()) {   // her turn will come: wait close by (the wait does not count against giving up)
            this.ticks = 0;
            if (this.mob.distanceToSqr(spot) <= WAIT_DISTANCE_SQR) this.mob.getNavigation().stop();
            else if (this.mob.tickCount % 10 == 0) this.mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
            return;
        }
        if (this.mob.distanceToSqr(spot) > HOP_DISTANCE_SQR) {
            if (this.ticks % 10 == 1) this.mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
            return;
        }
        // hop in
        this.mob.getNavigation().stop();
        this.inBed = true;
        this.mob.getGestation().setSharingWith(this.partner.getUUID());
        this.mob.settleInBed();
        if (!(this.mob.level() instanceof ServerLevel server) || !(this.partner instanceof ServerPlayer sleeper)
                || !com.linkyoshi90.harmontide.entity.Nsfw.say(server, this.mob, sleeper, com.linkyoshi90.harmontide.entity.Nsfw.Kind.BED)) {
            this.partner.displayClientMessage(Component.translatable("message.harmontide.into_bed", this.mob.getDisplayName()), false);   // in chat: who it is
        }
        this.mob.level().playSound(null, this.bed, SoundEvents.WOOL_STEP, SoundSource.NEUTRAL, 0.8F, 1.1F);
        this.stayInBed();
    }

    private void stayInBed() {
        Vec3 spot = spotInBed(this.mob.level(), this.bed);
        float yaw = yawInBed(this.mob.level(), this.bed);
        this.mob.getNavigation().stop();
        this.mob.setDeltaMovement(Vec3.ZERO);
        // Over his face this round, Group places her. Otherwise she rides, or she lies still.
        if (!Group.onFace(this.mob) && (!(this.mob.level() instanceof ServerLevel server) || !(this.partner instanceof ServerPlayer sleeper)
                || !com.linkyoshi90.harmontide.entity.Nsfw.rock(server, this.mob, sleeper, spot, yaw, this.bed))) {
            com.linkyoshi90.harmontide.entity.Nsfw.lieDown(this.mob);
            this.mob.moveTo(spot.x, spot.y, spot.z, yaw, 0.0F);
            this.mob.setYBodyRot(yaw);
            this.mob.setYHeadRot(yaw);
        }
        if (this.ticks % 60 == 0 && this.mob.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, this.mob.getX(), this.mob.getY() + 0.5, this.mob.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    /** Beside his hips. She kneels there. She does not get into the bed, so the morning does not conceive. */
    private void tickOral() {
        this.ticks++;
        if (this.partner == null || this.bed == null) return;
        this.mob.getLookControl().setLookAt(this.partner, 30.0F, 30.0F);
        Vec3 spot = oralSpot(this.mob.level(), this.bed);
        float yaw = oralYaw(this.mob.level(), this.bed);
        if (!this.inBed) {
            if (this.mob.distanceToSqr(spot) > HOP_DISTANCE_SQR) {
                if (this.ticks % 10 == 1) this.mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
                return;
            }
            this.inBed = true;
            this.posed = 0;
            this.mob.getNavigation().stop();
            if (this.partner instanceof ServerPlayer sleeper) {
                String key = com.linkyoshi90.harmontide.entity.Condom.line(this.mob, sleeper, "message.harmontide.bed_oral");
                sleeper.displayClientMessage(Component.translatable(key, this.mob.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), false);
            }
            this.mob.blushFor(ORAL_TICKS + 40);
        }
        this.mob.getNavigation().stop();
        this.mob.setDeltaMovement(Vec3.ZERO);
        this.mob.moveTo(spot.x, spot.y, spot.z, yaw, 24.0F);
        this.mob.setYBodyRot(yaw);
        this.mob.setYHeadRot(yaw);
        this.mob.fallDistance = 0.0F;
        setOral(this.mob);
        if (this.ticks % 20 == 0 && this.mob.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, this.mob.getX(), this.mob.getEyeY(), this.mob.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
        }
        if (++this.posed >= ORAL_TICKS) {
            this.oralFinished = true;
            this.oralDone = true;
        }
    }

    /** On the floor beside the mattress, level with his hips. */
    private static Vec3 oralSpot(Level level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        Direction facing = state.hasProperty(BedBlock.FACING) ? state.getValue(BedBlock.FACING) : Direction.NORTH;
        Direction foot = facing.getOpposite();
        Direction side = facing.getClockWise();
        Vec3 headCentre = Vec3.atBottomCenterOf(head);
        return headCentre.add(foot.getStepX() * 0.75 + side.getStepX() * 0.65, 0.0, foot.getStepZ() * 0.75 + side.getStepZ() * 0.65);
    }

    /** From that side, looking across the bed at him. */
    private static float oralYaw(Level level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        Direction facing = state.hasProperty(BedBlock.FACING) ? state.getValue(BedBlock.FACING) : Direction.NORTH;
        return facing.getCounterClockWise().toYRot();
    }

    private static void setOral(Mob mob) {
        if (mob instanceof com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl girl) {
            girl.setAction(com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl.Action.ORAL);
        } else if (mob instanceof com.linkyoshi90.harmontide.entity.AbstractHarpy harpy) {
            harpy.setAction(com.linkyoshi90.harmontide.entity.AbstractHarpy.Action.ORAL);
        } else if (mob instanceof com.linkyoshi90.harmontide.entity.AbstractAnuran anuran) {
            anuran.setAction(com.linkyoshi90.harmontide.entity.AbstractAnuran.Action.ORAL);
        }
    }

    private static void clearOral(Mob mob) {
        if (mob instanceof com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl girl
                && girl.getAction() == com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl.Action.ORAL) {
            girl.setAction(com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl.Action.NONE);
        } else if (mob instanceof com.linkyoshi90.harmontide.entity.AbstractHarpy harpy
                && harpy.getAction() == com.linkyoshi90.harmontide.entity.AbstractHarpy.Action.ORAL) {
            harpy.setAction(com.linkyoshi90.harmontide.entity.AbstractHarpy.Action.NONE);
        } else if (mob instanceof com.linkyoshi90.harmontide.entity.AbstractAnuran anuran
                && anuran.getAction() == com.linkyoshi90.harmontide.entity.AbstractAnuran.Action.ORAL) {
            anuran.setAction(com.linkyoshi90.harmontide.entity.AbstractAnuran.Action.NONE);
        }
    }

    /** Someone else is in the bed with the sleeper right now. */
    private boolean bedTaken() {
        UUID sleeper = this.partner.getUUID();
        return !this.mob.level().getEntitiesOfClass(Mob.class, new AABB(this.bed).inflate(3.0),
                m -> m != this.mob && m instanceof Bonded b && sleeper.equals(b.getGestation().getSharingWith())).isEmpty();
    }

    /** Her full-moon turn is over: she is expecting, the moon lets go of her, and she lies down beside the bed to sleep. */
    private void finishTurn() {
        if (this.mob.level() instanceof ServerLevel server && this.partner instanceof ServerPlayer player) BedSharing.nightShared(server, player, this.mob);
        this.mob.setMoonstruck(false);
        this.climbOut();
        this.inBed = false;
        this.spent = true;
        this.mob.settleInBed();
    }

    private void climbOut() {
        this.mob.leaveBed();
        // climb out beside the bed rather than staying perched on the mattress
        BlockPos out = findSpotBeside(this.mob.level(), this.bed);
        if (out != null) this.mob.moveTo(out.getX() + 0.5, out.getY(), out.getZ() + 0.5, this.mob.getYRot(), 0.0F);
    }

    public boolean isInBed() {
        return this.inBed;
    }

    @Override
    public void stop() {
        if (this.oral) {
            ORAL.remove(this.mob);
            clearOral(this.mob);
            this.mob.getNavigation().stop();
            this.oral = false;
            this.oralFinished = false;
            this.inBed = false;
            this.partner = null;
            this.bed = null;
            return;
        }
        if (this.inBed) this.climbOut();
        if (this.spent) this.mob.leaveBed();   // morning: she wakes up
        // sharingWith is cleared by BedSharing once the night is over; if she gave up early, forget it now.
        // A full-moon turn cut short frees the bed for the next one (and she is out of it for tonight, so the night can't hang on her).
        if (this.moon || this.partner == null || !this.partner.isSleeping()) this.mob.getGestation().setSharingWith(null);
        if (this.moon) this.decidedYes = false;
        this.mob.setMoonstruck(false);
        this.spent = false;
        this.inBed = false;
        this.partner = null;
        this.bed = null;
    }

    /** A free, walkable block within two blocks of the bed. */
    @Nullable
    public static BlockPos findSpotBeside(Level level, BlockPos bed) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(bed.offset(-2, 0, -2), bed.offset(2, 0, 2))) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) continue;
            if (!level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) continue;
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            double dist = pos.distSqr(bed);
            if (dist < bestDist) {
                bestDist = dist;
                best = pos.immutable();
            }
        }
        return best;
    }
}
