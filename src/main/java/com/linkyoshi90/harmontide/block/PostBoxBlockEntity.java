package com.linkyoshi90.harmontide.block;

import com.linkyoshi90.harmontide.entity.Wanderers;
import com.linkyoshi90.harmontide.item.ComebackLetterItem;
import com.linkyoshi90.harmontide.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * A post box (2026-12-18): a chest of 27 slots, owned by whoever placed it. Friends sent off for good with a forever scout pack
 * (entity/Wanderers) post what they find into their friend's post boxes. A hopper under it takes everything out except comeback letters:
 * a letter left in a post box for a whole day (LETTER_WAIT) brings its girl home beside the box, and the letter is used up.
 */
public class PostBoxBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOTS = 27;
    /** A day: how long a comeback letter has to sit in the box. */
    public static final long LETTER_WAIT = 24000L;
    private static final int[] ALL = IntStream.range(0, SLOTS).toArray();

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    @Nullable
    private UUID owner;
    /** When each letter in the box (by its girl) was first seen here. */
    private final Map<UUID, Long> letters = new HashMap<>();

    public PostBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POST_BOX.get(), pos, state);
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        this.setChanged();
        if (this.level instanceof ServerLevel server && owner != null) Wanderers.get(server.getServer()).addBox(owner, server, this.worldPosition);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel server && this.owner != null) Wanderers.get(server.getServer()).addBox(this.owner, server, this.worldPosition);
    }

    /** Puts as much of it as fits in; what's left over. */
    public ItemStack post(ItemStack stack) {
        ItemStack rest = stack.copy();
        for (int i = 0; i < SLOTS && !rest.isEmpty(); i++) {
            ItemStack held = this.items.get(i);
            if (held.isEmpty()) {
                this.items.set(i, rest);
                rest = ItemStack.EMPTY;
            } else if (ItemStack.isSameItemSameComponents(held, rest)) {
                int move = Math.min(rest.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(move);
                rest.shrink(move);
            }
        }
        this.setChanged();
        return rest;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PostBoxBlockEntity box) {
        if (level.getGameTime() % 20 != 0 || !(level instanceof ServerLevel server)) return;
        long now = server.getGameTime();
        java.util.Set<UUID> here = new java.util.HashSet<>();
        for (int i = 0; i < SLOTS; i++) {
            UUID girl = ComebackLetterItem.girl(box.items.get(i));
            if (girl == null) continue;
            here.add(girl);
            long since = box.letters.computeIfAbsent(girl, g -> {
                box.setChanged();
                return now;
            });
            if (now - since >= LETTER_WAIT && Wanderers.get(server.getServer()).comeHome(server, pos, girl)) {
                box.items.set(i, ItemStack.EMPTY);                           // the letter is used up: she's home
                box.setChanged();
            }
        }
        if (box.letters.keySet().retainAll(here)) box.setChanged();          // a letter taken out starts over when it's put back
    }

    /** For a test: as if each letter here had sat in the box this long already. */
    public void ageLetters(long ticks) {
        this.letters.replaceAll((k, v) -> v - ticks);
    }

    // --- the container ----------------------------------------------------------------------------------------------

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.harmontide.post_box");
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
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return true;
    }

    /** A hopper takes everything but the comeback letters: they have to stay in the box. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !(stack.getItem() instanceof ComebackLetterItem);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (this.owner != null) tag.putUUID("Owner", this.owner);
        ListTag list = new ListTag();
        this.letters.forEach((girl, since) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("Girl", girl);
            e.putLong("Since", since);
            list.add(e);
        });
        tag.put("Letters", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.letters.clear();
        for (Tag t : tag.getList("Letters", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            if (e.hasUUID("Girl")) this.letters.put(e.getUUID("Girl"), e.getLong("Since"));
        }
    }
}
