package com.linkyoshi90.harmontide.block;

import com.linkyoshi90.harmontide.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.function.Predicate;

/**
 * The crafter filter (2026-12-22): sits on a crafter and takes items from hoppers and pipes, each into the crafter square whose query
 * (block/ItemQuery) it matches, so ingredients never land on top of a tool (a skillet put back after a craft is thrown out of the crafter
 * when its square isn't empty). A square without a query gets nothing; one item that matches no square stays where it was. Among squares
 * that take it, the emptiest goes first (as the crafter itself spreads items).
 */
public class CrafterFilterBlockEntity extends BlockEntity {
    public static final int SQUARES = 9, MAX_LENGTH = 256;

    private final String[] queries = new String[SQUARES];
    @SuppressWarnings("unchecked")
    private final Predicate<ItemStack>[] compiled = new Predicate[SQUARES];
    private final IItemHandler handler = new Handler();

    public CrafterFilterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRAFTER_FILTER.get(), pos, state);
        Arrays.fill(this.queries, "");
    }

    public String query(int square) {
        return this.queries[square];
    }

    public String[] queries() {
        return this.queries.clone();
    }

    public void setQuery(int square, String text) {
        if (square < 0 || square >= SQUARES) return;
        this.queries[square] = text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) : text;
        this.compiled[square] = null;
        this.setChanged();
    }

    private Predicate<ItemStack> test(int square) {
        if (this.compiled[square] == null) this.compiled[square] = ItemQuery.parseOrNothing(this.queries[square]);
        return this.compiled[square];
    }

    @Nullable
    public CrafterBlockEntity crafter() {
        return this.level != null && this.level.getBlockEntity(this.worldPosition.below()) instanceof CrafterBlockEntity c ? c : null;
    }

    public IItemHandler handler() {
        return this.handler;
    }

    /** The square this item goes into now: one whose query it matches, not disabled, empty or holding the same, the emptiest. -1 if none. */
    public int squareFor(CrafterBlockEntity crafter, ItemStack stack) {
        int best = -1, fewest = Integer.MAX_VALUE;
        for (int i = 0; i < SQUARES; i++) {
            if (crafter.isSlotDisabled(i) || !this.test(i).test(stack)) continue;
            ItemStack held = crafter.getItem(i);
            if (!held.isEmpty() && (!ItemStack.isSameItemSameComponents(held, stack) || held.getCount() >= held.getMaxStackSize())) continue;
            if (held.getCount() < fewest) {
                fewest = held.getCount();
                best = i;
            }
        }
        return best;
    }

    /** Puts what it can of the stack in, one at a time so the squares fill evenly; what's left. */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        CrafterBlockEntity crafter = this.crafter();
        if (crafter == null || stack.isEmpty()) return stack;
        ItemStack rest = stack.copy();
        int[] added = new int[SQUARES];
        while (!rest.isEmpty()) {
            int square = -1, fewest = Integer.MAX_VALUE;          // as squareFor, counting what this call already put in
            for (int i = 0; i < SQUARES; i++) {
                if (crafter.isSlotDisabled(i) || !this.test(i).test(rest)) continue;
                ItemStack held = crafter.getItem(i);
                int count = held.getCount() + added[i];
                if (!held.isEmpty() && !ItemStack.isSameItemSameComponents(held, rest)) continue;
                if (count >= rest.getMaxStackSize()) continue;
                if (count < fewest) {
                    fewest = count;
                    square = i;
                }
            }
            if (square < 0) break;
            added[square]++;
            rest.shrink(1);
        }
        if (!simulate) {
            for (int i = 0; i < SQUARES; i++) {
                if (added[i] == 0) continue;
                ItemStack held = crafter.getItem(i);
                if (held.isEmpty()) crafter.setItem(i, stack.copyWithCount(added[i]));
                else held.grow(added[i]);
            }
            crafter.setChanged();
        }
        return rest;
    }

    /** What hoppers and pipes see: one slot that's always empty, taking items in and never giving any out. */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return CrafterFilterBlockEntity.this.insert(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            CrafterBlockEntity crafter = CrafterFilterBlockEntity.this.crafter();
            return crafter != null && CrafterFilterBlockEntity.this.squareFor(crafter, stack) >= 0;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (String q : this.queries) list.add(StringTag.valueOf(q));
        tag.put("Queries", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ListTag list = tag.getList("Queries", Tag.TAG_STRING);
        for (int i = 0; i < SQUARES; i++) {
            this.queries[i] = i < list.size() ? list.getString(i) : "";
            this.compiled[i] = null;
        }
    }
}
