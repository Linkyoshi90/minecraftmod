package com.linkyoshi90.harmontide.block;

import com.linkyoshi90.harmontide.menu.UncrafterMenu;
import com.linkyoshi90.harmontide.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The uncrafter (2026-12-23): one input slot and nine output slots. Each redstone pulse takes apart one craft's worth of the input
 * (UncrafterBlock): the crafting recipe that makes it most cheaply, read backwards. Each ingredient comes back only by chance, better
 * with the luck of whoever placed it and worse the more worn the item is. Never all of them for certain: an uncrafter is lossy.
 * Players and hoppers can only put things into the input; hoppers and pipes take from the outputs.
 */
public class UncrafterBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int INPUT = 0, OUTPUTS = 9, SLOTS = 1 + OUTPUTS;
    /** The chance each ingredient comes back, before luck and wear; and the bounds luck can push it to. */
    public static final float BASE_CHANCE = 0.6F, LUCK_STEP = 0.08F, MIN_CHANCE = 0.2F, MAX_CHANCE = 0.95F;
    private static final int[] INPUT_SLOTS = {INPUT};
    private static final int[] OUTPUT_SLOTS = java.util.stream.IntStream.range(1, SLOTS).toArray();

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    @Nullable
    private UUID owner;

    public UncrafterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.UNCRAFTER.get(), pos, state);
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        this.setChanged();
    }

    /** The luck the chances go by: the owner's, if they're on the server. */
    public float luck() {
        if (this.owner == null || !(this.level instanceof ServerLevel server)) return 0;
        ServerPlayer player = server.getServer().getPlayerList().getPlayer(this.owner);
        return player == null ? 0 : player.getLuck();
    }

    /** The chance each ingredient of this stack comes back. */
    public static float chance(float luck, ItemStack stack) {
        float c = Mth.clamp(BASE_CHANCE + LUCK_STEP * luck, MIN_CHANCE, MAX_CHANCE);
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) c *= 1 - (float) stack.getDamageValue() / stack.getMaxDamage();
        return c;
    }

    // --- taking things apart ------------------------------------------------------------------------------------------

    /** A crafting recipe read backwards: how many of the item it makes, and what each ingredient gives back. */
    public record Undo(int count, List<ItemStack> parts) {}

    private static WeakReference<RecipeManager> builtFor = new WeakReference<>(null);
    private static Map<Item, Undo> undos = Map.of();

    /** How this item comes apart, if any crafting recipe makes it. */
    @Nullable
    public static Undo undo(RecipeManager recipes, HolderLookup.Provider registries, Item item) {
        synchronized (UncrafterBlockEntity.class) {
            if (builtFor.get() != recipes) {
                undos = build(recipes.getAllRecipesFor(RecipeType.CRAFTING), registries);
                builtFor = new WeakReference<>(recipes);
            }
            return undos.get(item);
        }
    }

    /**
     * For each item, the plain crafting recipe that costs the fewest ingredients per item made (so a stick goes back to planks, not
     * bamboo). Special recipes (dyeing, repairs, fireworks) are skipped, and so are recipes that take the item itself. An ingredient
     * that leaves something in the grid (a milk bucket in a cake) is used up for good: it gives nothing back.
     */
    static Map<Item, Undo> build(java.util.Collection<RecipeHolder<CraftingRecipe>> recipes, HolderLookup.Provider registries) {
        Map<Item, Undo> best = new HashMap<>();
        Map<Item, Float> cost = new HashMap<>();
        for (RecipeHolder<CraftingRecipe> holder : recipes) {
            CraftingRecipe recipe = holder.value();
            if (recipe.isSpecial()) continue;
            ItemStack result;
            try {
                result = recipe.getResultItem(registries);
            } catch (RuntimeException e) {
                continue;
            }
            if (result.isEmpty()) continue;
            List<ItemStack> parts = new ArrayList<>();
            int ingredients = 0;
            boolean usable = true;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                ingredients++;
                if (ingredient.test(result)) {
                    usable = false;
                    break;
                }
                ItemStack[] options = ingredient.getItems();
                if (options.length == 0) continue;
                ItemStack part = options[0].copyWithCount(1);
                if (part.hasCraftingRemainingItem()) continue;
                parts.add(part);
            }
            if (!usable || ingredients == 0 || parts.isEmpty()) continue;
            float per = (float) ingredients / result.getCount();
            Float had = cost.get(result.getItem());
            if (had != null && had <= per) continue;
            cost.put(result.getItem(), per);
            best.put(result.getItem(), new Undo(result.getCount(), List.copyOf(parts)));
        }
        return best;
    }

    /** One redstone pulse: takes one craft's worth of the input apart, if it comes apart and the outputs have room. */
    public boolean uncraft() {
        if (!(this.level instanceof ServerLevel server)) return false;
        ItemStack input = this.items.get(INPUT);
        if (input.isEmpty()) return false;
        Undo undo = undo(server.getRecipeManager(), server.registryAccess(), input.getItem());
        if (undo == null || input.getCount() < undo.count()) return false;
        RandomSource random = server.getRandom();
        float chance = chance(this.luck(), input);
        List<ItemStack> back = new ArrayList<>();
        for (ItemStack part : undo.parts()) if (random.nextFloat() < chance) back.add(part.copy());
        NonNullList<ItemStack> outputs = NonNullList.withSize(OUTPUTS, ItemStack.EMPTY);
        for (int i = 0; i < OUTPUTS; i++) outputs.set(i, this.items.get(1 + i).copy());
        for (ItemStack part : back) if (!put(outputs, part)) return false;    // no room: it waits, nothing is lost
        for (int i = 0; i < OUTPUTS; i++) this.items.set(1 + i, outputs.get(i));
        input.shrink(undo.count());
        this.setChanged();
        server.playSound(null, this.worldPosition, SoundEvents.CRAFTER_CRAFT, SoundSource.BLOCKS, 1.0F, 0.7F);
        return true;
    }

    private static boolean put(NonNullList<ItemStack> outputs, ItemStack part) {
        for (ItemStack held : outputs) {
            if (!held.isEmpty() && ItemStack.isSameItemSameComponents(held, part) && held.getCount() < held.getMaxStackSize()) {
                held.grow(1);
                return true;
            }
        }
        for (int i = 0; i < outputs.size(); i++) {
            if (outputs.get(i).isEmpty()) {
                outputs.set(i, part);
                return true;
            }
        }
        return false;
    }

    // --- the container ------------------------------------------------------------------------------------------------

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.harmontide.uncrafter");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new UncrafterMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    /** Only the input takes anything, by hand or by hopper. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : side == Direction.UP ? INPUT_SLOTS : java.util.stream.IntStream.range(0, SLOTS).toArray();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == INPUT;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != INPUT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (this.owner != null) tag.putUUID("Owner", this.owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
