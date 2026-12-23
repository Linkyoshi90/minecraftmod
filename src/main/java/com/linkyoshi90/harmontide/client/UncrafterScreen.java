package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.menu.UncrafterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The uncrafter's screen: the dispenser's 3×3 frame moved right for the parts, an input slot drawn on its left, an arrow between,
 * and a hint that it runs on redstone.
 */
public class UncrafterScreen extends AbstractContainerScreen<UncrafterMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");
    /** The dispenser texture's grid starts here; the uncrafter's is drawn at UncrafterMenu.GRID_X. */
    private static final int DISPENSER_GRID_X = 61;

    public UncrafterScreen(UncrafterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        g.blit(BACKGROUND, x, y, 0, 0, this.imageWidth, this.imageHeight);
        int from = x + DISPENSER_GRID_X, to = x + UncrafterMenu.GRID_X - 1;
        g.fill(from, y + 16, from + 54, y + 70, 0xFFC6C6C6);                  // the dispenser's grid painted out, drawn again to the right
        g.blit(BACKGROUND, to, y + 16, DISPENSER_GRID_X, 16, 54, 54);
        slot(g, x + UncrafterMenu.INPUT_X - 1, y + UncrafterMenu.INPUT_Y - 1);
        int ax = x + 62, ay = y + 39;                                         // an arrow from the input to the parts
        g.fill(ax, ay, ax + 22, ay + 3, 0xFF8B8B8B);
        for (int i = 0; i < 5; i++) g.fill(ax + 22 + i, ay - 4 + i, ax + 23 + i, ay + 7 - i, 0xFF8B8B8B);
    }

    /** A vanilla-looking 18×18 slot frame. */
    private static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(this.font, Component.translatable("gui.harmontide.uncrafter.redstone"), 8, 60, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}
