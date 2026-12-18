package com.linkyoshi90.harmontide.item;

import com.linkyoshi90.harmontide.registry.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * The vanilla farm animals' milk: a plain milk bucket, marked with the animal when it isn't a cow's (the milk_source component), so the
 * cheese shelf makes goat's and sheep's cheese of it. A plain bucket with no mark is a cow's. Milked by hand any time
 * (entity.FarmMilking), and by the milking machine every five minutes (MilkingMachineBlockEntity.FARM_INTERVAL).
 */
public enum FarmMilk {
    COW, GOAT, SHEEP,
    /** Any other mob a pill has giving milk (InducedLactationPillItem): its bucket is named for it, its cheese is plain. */
    ANIMAL;

    /** Lang key of the animal's name in "Goat Cheese", "Bucket of Sheep Milk". */
    public Component animal() {
        return Component.translatable("farm_milk.harmontide." + this.name().toLowerCase(Locale.ROOT));
    }

    /** Which farm animal's milk she gives, or null if she isn't one (a mooshroom is a cow too). */
    @Nullable
    public static FarmMilk of(LivingEntity animal) {
        if (animal instanceof Cow) return COW;
        if (animal instanceof Goat) return GOAT;
        if (animal instanceof Sheep) return SHEEP;
        return null;
    }

    /** A bucket of this animal's milk. */
    public ItemStack bucket() {
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        if (this != COW) {
            milk.set(ModComponents.MILK_SOURCE.get(), this);
            milk.set(DataComponents.ITEM_NAME, Component.translatable("item.harmontide.farm_milk", this.animal()));
        }
        return milk;
    }

    /** A bucket of this mob's milk: a farm animal's own, or (for any other mob, by a pill) one named for her kind. */
    public static ItemStack bucketOf(LivingEntity animal) {
        FarmMilk farm = of(animal);
        if (farm != null) return farm.bucket();
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        milk.set(ModComponents.MILK_SOURCE.get(), ANIMAL);
        milk.set(DataComponents.ITEM_NAME, Component.translatable("item.harmontide.farm_milk", animal.getType().getDescription()));
        return milk;
    }

    /** Whose milk this bucket (or dairy food) is: the marked animal, a cow for unmarked plain milk, null for a family's. */
    @Nullable
    public static FarmMilk ofStack(ItemStack stack) {
        FarmMilk marked = stack.get(ModComponents.MILK_SOURCE.get());
        if (marked != null) return marked;
        return stack.is(Items.MILK_BUCKET) ? COW : null;
    }

    public static FarmMilk byName(String name) {
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return COW;
        }
    }
}
