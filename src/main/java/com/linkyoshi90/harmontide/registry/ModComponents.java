package com.linkyoshi90.harmontide.registry;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.item.FamilyMilk;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Data on item stacks: whose milk a dairy food was made from, what she had been eating, and how long a cheese has aged (entity.Dairy). */
public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, HarmontideMod.MODID);

    /** The clade a butter, cheese, ice cream or meal was made from (old family names still read: FamilyMilk.byName). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FamilyMilk>> MILK_FAMILY = COMPONENTS.registerComponentType("milk_family",
            b -> b.persistent(Codec.STRING.xmap(FamilyMilk::byName, FamilyMilk::name)).networkSynchronized(NeoForgeStreamCodecs.enumCodec(FamilyMilk.class)));
    /** The branch of the tree of life a branch charm stands for (entity.Clade). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.linkyoshi90.harmontide.entity.Clade>> CLADE = COMPONENTS.registerComponentType("clade",
            b -> b.persistent(Codec.STRING.xmap(com.linkyoshi90.harmontide.entity.Clade::valueOf, com.linkyoshi90.harmontide.entity.Clade::name))
                    .networkSynchronized(NeoForgeStreamCodecs.enumCodec(com.linkyoshi90.harmontide.entity.Clade.class)));
    /** What she had eaten from the fridge or a friend's hand before she was milked: one effect each, on top of the family's. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Holder<MobEffect>>>> MILK_DIET = COMPONENTS.registerComponentType("milk_diet",
            b -> b.persistent(MobEffect.CODEC.listOf()).networkSynchronized(MobEffect.STREAM_CODEC.apply(ByteBufCodecs.list())));
    /** Ticks a cheese has aged underground on a cheese shelf. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHEESE_AGE = COMPONENTS.registerComponentType("cheese_age",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** A goat's or sheep's milk bucket, and the cheese made from it (item.FarmMilk); a plain bucket without it is a cow's. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.linkyoshi90.harmontide.item.FarmMilk>> MILK_SOURCE = COMPONENTS.registerComponentType("milk_source",
            b -> b.persistent(Codec.STRING.xmap(com.linkyoshi90.harmontide.item.FarmMilk::byName, com.linkyoshi90.harmontide.item.FarmMilk::name))
                    .networkSynchronized(NeoForgeStreamCodecs.enumCodec(com.linkyoshi90.harmontide.item.FarmMilk.class)));

    /** Where a scout pack (or forever scout pack) sends its scout, set on the scout board (entity/ScoutBoard). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.linkyoshi90.harmontide.entity.ScoutBoard.Target>> SCOUT_TARGET = COMPONENTS.registerComponentType("scout_target",
            b -> b.persistent(com.linkyoshi90.harmontide.entity.ScoutBoard.Target.CODEC).networkSynchronized(com.linkyoshi90.harmontide.entity.ScoutBoard.Target.STREAM));

    private ModComponents() {}
}
