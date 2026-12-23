package com.linkyoshi90.harmontide.menu;

import com.linkyoshi90.harmontide.block.UncrafterBlockEntity;
import com.linkyoshi90.harmontide.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The uncrafter's input on the left and its nine parts slots in a 3×3 grid; only the input takes items (UncrafterBlockEntity). */
public class UncrafterMenu extends AbstractContainerMenu {
    /** Where the slots are drawn (client/UncrafterScreen draws the same frame). */
    public static final int INPUT_X = 35, INPUT_Y = 35, GRID_X = 98, GRID_Y = 17;
    private static final int OWN = UncrafterBlockEntity.SLOTS;
    private final Container container;

    public UncrafterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(UncrafterBlockEntity.SLOTS));
    }

    public UncrafterMenu(int id, Inventory inventory, Container container) {
        super(ModMenus.UNCRAFTER.get(), id);
        checkContainerSize(container, OWN);
        this.container = container;
        container.startOpen(inventory.player);
        this.addSlot(new Slot(container, UncrafterBlockEntity.INPUT, INPUT_X, INPUT_Y));
        for (int i = 0; i < UncrafterBlockEntity.OUTPUTS; i++) {
            this.addSlot(new Slot(container, 1 + i, GRID_X + (i % 3) * 18, GRID_Y + (i / 3) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < OWN) {                                                  // the input or a part, into the inventory
            if (!this.moveItemStackTo(stack, OWN, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, UncrafterBlockEntity.INPUT, UncrafterBlockEntity.INPUT + 1, false)) {
            return ItemStack.EMPTY;                                         // from the inventory only into the input
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}
