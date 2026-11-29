package com.linkyoshi90.harmontide.entity;

import com.linkyoshi90.harmontide.HarmontideConfig;
import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.girl.GirlSpecies;
import com.linkyoshi90.harmontide.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingScanningPhase;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * A truce with the Ender Dragon. Once the fight has brought her down to half her health, crouch and use a bed in the End (instead of
 * it blowing up) and you lie down; she comes down to you, too weary to fight on, and joins you (with the nsfw option off she only curls
 * up round the bed to rest). The screen goes dark. She says that at last she can bring forth a new generation of her kin.
 * <p>
 * From then on she is at peace: she perches over the exit portal, watching, and neither takes nor deals harm. Everything that comes of
 * slaying her happens anyway: the exit portal opens, a gateway appears, her egg (the first time), her experience and the advancement.
 * When the player who lay with her leaves the End, they get three eggs of dragon daughters (item/DragonDaughterEggItem): one always an
 * Ender Dragon girl like her mother, the others random dragon kinds. They hatch fond of the player, but don't take them for their father.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID)
public final class EnderTruce {
    /** On a dragon: the scene is under way / she has made her peace. */
    public static final String CALMING = "harmontide.ender_calming", CALMED = "harmontide.ender_calmed";
    /** Scene timing (ticks): she arrives, the screen darkens, she speaks, the player wakes. */
    public static final int ARRIVES = 70, SPEAKS = 110, DONE = 190;
    /** How many daughters' eggs the player gets on leaving the End. */
    public static final int DAUGHTERS = 3;

    /** On a player: daughters' eggs owed to them for when they leave the End. */
    public static final Supplier<AttachmentType<Integer>> OWED = ModAttachments.ATTACHMENT_TYPES.register("ender_daughters_owed",
            () -> AttachmentType.builder(() -> 0).serialize(com.mojang.serialization.Codec.INT).copyOnDeath().build());

    private static final Map<UUID, Scene> SCENES = new HashMap<>();

    private EnderTruce() {
    }

    public static void init() {
    }

    private static final class Scene {
        final ServerPlayer player;
        final EnderDragon dragon;
        final BlockPos bed;
        final Vec3 from;
        int ticks;

        Scene(ServerPlayer player, EnderDragon dragon, BlockPos bed) {
            this.player = player;
            this.dragon = dragon;
            this.bed = bed;
            this.from = dragon.position();
        }
    }

    // --- starting it -----------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onBedClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isCrouching()) return;
        if (!(player.level() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        BlockState state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof BedBlock)) return;
        EnderDragon dragon = weakDragon(level);
        if (dragon == null) return;                                                    // not worn down yet: the bed blows up as ever
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? event.getPos() : event.getPos().relative(state.getValue(BedBlock.FACING));
        start(player, dragon, head);
    }

    /** The End's dragon if she is worn down to half her health or less and not at peace already, else null. */
    @Nullable
    public static EnderDragon weakDragon(ServerLevel level) {
        if (!HarmontideConfig.enderTruce()) return null;
        for (EnderDragon d : level.getDragons()) if (weak(d)) return d;
        return null;
    }

    public static boolean weak(EnderDragon d) {
        return d.isAlive() && d.getHealth() <= d.getMaxHealth() / 2 && !d.getTags().contains(CALMED) && !d.getTags().contains(CALMING)
                && d.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.DYING;
    }

    /** Lays the player down in the bed and brings the dragon down to them. Whether it began. */
    public static boolean start(ServerPlayer player, EnderDragon dragon, BlockPos bedHead) {
        if (!weak(dragon) || SCENES.containsKey(player.getUUID())) return false;
        player.startSleeping(bedHead);
        dragon.addTag(CALMING);
        dragon.setNoAi(true);
        dragon.setDeltaMovement(Vec3.ZERO);
        SCENES.put(player.getUUID(), new Scene(player, dragon, bedHead));
        say(player, "message.harmontide.ender_truce.falters");
        player.serverLevel().playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0F, 0.6F);
        return true;
    }

    private static void say(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    private static String nsfwKey(String key) {
        return key + (HarmontideConfig.nsfw() ? "" : "_sfw");
    }

    // --- the scene ---------------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!SCENES.isEmpty()) {
            for (Scene s : new ArrayList<>(SCENES.values())) tick(s);
        }
        ServerLevel end = event.getServer().getLevel(Level.END);
        if (end != null && event.getServer().getTickCount() % 2 == 0) {
            for (EnderDragon d : end.getDragons()) if (d.getTags().contains(CALMED)) keepCalm(d);
        }
    }

    private static void tick(Scene s) {
        ServerPlayer p = s.player;
        EnderDragon d = s.dragon;
        s.ticks++;
        if (!d.isAlive() || p.isRemoved() || p.level() != d.level()) {
            abort(s);
            return;
        }
        if (s.ticks < ARRIVES) {                                                       // she glides down beside the bed
            if (!p.isSleeping()) {
                abort(s);
                return;
            }
            Vec3 to = Vec3.atBottomCenterOf(s.bed).add(0, 3.5, 0);
            double t = s.ticks / (double) ARRIVES;
            double ease = t * t * (3 - 2 * t);
            Vec3 at = s.from.lerp(to, ease);
            d.setPos(at.x, at.y, at.z);
            float yaw = (float) (Math.atan2(to.x - s.from.x, to.z - s.from.z) * -180.0 / Math.PI) + 180.0F;
            d.setYRot(yaw);
            d.yBodyRot = yaw;
            return;
        }
        if (s.ticks == ARRIVES) {
            say(p, nsfwKey("message.harmontide.ender_truce.joins"));
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DONE - ARRIVES + 20, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DONE - ARRIVES + 20, 0, false, false));
            p.serverLevel().playSound(null, s.bed, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
        if (s.ticks == SPEAKS) say(p, nsfwKey("message.harmontide.ender_truce.kin"));
        if (s.ticks >= DONE) finish(s);
    }

    private static void abort(Scene s) {
        SCENES.remove(s.player.getUUID());
        s.dragon.removeTag(CALMING);
        s.dragon.setNoAi(false);
        if (s.dragon.isAlive()) s.dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
    }

    /** The night is over: she is at peace, and the End opens as if she had been slain. */
    private static void finish(Scene s) {
        SCENES.remove(s.player.getUUID());
        ServerPlayer p = s.player;
        EnderDragon d = s.dragon;
        if (p.isSleeping()) p.stopSleepInBed(false, true);
        d.removeTag(CALMING);
        d.addTag(CALMED);
        d.setHealth(d.getMaxHealth());
        say(p, "message.harmontide.ender_truce.at_peace");
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.DRAGON_BREATH, d.getX(), d.getY() + 2, d.getZ(), 60, 3, 2, 3, 0.02);
        EndDragonFight fight = level.getDragonFight();
        if (fight != null && level.dimension() == Level.END) {
            boolean first = !fight.hasPreviouslyKilledDragon();
            fight.setDragonKilled(d);
            ExperienceOrb.award(level, d.position(), first ? 12000 : 500);
            d.setNoAi(false);
            d.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
        }
        awardKill(p);
        p.setData(OWED, p.getData(OWED) + DAUGHTERS);
        say(p, "message.harmontide.ender_truce.daughters_later");
    }

    /** "Free the End": the advancement for slaying her, earned by making peace instead. */
    private static void awardKill(ServerPlayer p) {
        var adv = p.server.getAdvancements().get(ResourceLocation.withDefaultNamespace("end/kill_dragon"));
        if (adv == null) return;
        var progress = p.getAdvancements().getOrStartProgress(adv);
        for (String criterion : progress.getRemainingCriteria()) p.getAdvancements().award(adv, criterion);
    }

    /** At peace: she perches over the portal watching (never long enough to turn on anyone), or flies there to perch. */
    private static void keepCalm(EnderDragon d) {
        var phase = d.getPhaseManager().getCurrentPhase().getPhase();
        if (phase == EnderDragonPhase.SITTING_SCANNING) {
            ((DragonSittingScanningPhase) d.getPhaseManager().getCurrentPhase()).scanningTime = 0;
        } else if (phase == EnderDragonPhase.SITTING_ATTACKING || phase == EnderDragonPhase.SITTING_FLAMING) {
            d.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
        } else if (phase != EnderDragonPhase.LANDING_APPROACH && phase != EnderDragonPhase.LANDING && phase != EnderDragonPhase.DYING) {
            d.getPhaseManager().setPhase(EnderDragonPhase.LANDING_APPROACH);
        }
        if (d.getHealth() < d.getMaxHealth()) d.setHealth(d.getMaxHealth());
    }

    public static boolean calm(net.minecraft.world.entity.Entity e) {
        if (e instanceof net.minecraft.world.entity.boss.EnderDragonPart part) e = part.parentMob;
        return e instanceof EnderDragon d && (d.getTags().contains(CALMED) || d.getTags().contains(CALMING));
    }

    /** At peace means at peace: she is not hurt, and she hurts no one. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (calm(event.getEntity()) || (event.getSource().getEntity() != null && calm(event.getSource().getEntity()))) event.setCanceled(true);
    }

    // --- her daughters ---------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom() == Level.END && event.getEntity() instanceof ServerPlayer p) giveDaughters(p);
    }

    /** The eggs owed to a player who made peace with her: random dragon kinds, fond of them. Returns how many were given. */
    public static int giveDaughters(ServerPlayer p) {
        int owed = p.getData(OWED);
        if (owed <= 0) return 0;
        p.setData(OWED, 0);
        List<GirlSpecies> dragons = new ArrayList<>();
        for (GirlSpecies s : GirlSpecies.values()) if (s.family() == GirlSpecies.Family.DRAGON) dragons.add(s);
        for (int i = 0; i < owed; i++) {                                              // the first is always one of her own kind
            GirlSpecies kind = i % DAUGHTERS == 0 ? GirlSpecies.ENDER_DRAGON : dragons.get(p.getRandom().nextInt(dragons.size()));
            ItemStack egg = com.linkyoshi90.harmontide.item.DragonDaughterEggItem.of(kind);
            if (!p.getInventory().add(egg)) p.drop(egg, false);
        }
        say(p, "message.harmontide.ender_truce.daughters");
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SNIFFER_EGG_CRACK, SoundSource.PLAYERS, 1.0F, 0.8F);
        return owed;
    }

    /** For tests and the test command: whether a scene is under way for this player. */
    public static boolean inScene(ServerPlayer p) {
        return SCENES.containsKey(p.getUUID());
    }

    public static CompoundTag eggData(GirlSpecies s) {
        CompoundTag t = new CompoundTag();
        t.putString("Species", s.id());
        return t;
    }

    static ItemStack withData(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }
}
