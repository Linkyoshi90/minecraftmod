package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.block.CrafterFilterBlockEntity;
import com.linkyoshi90.harmontide.block.ItemQuery;
import com.linkyoshi90.harmontide.network.ModPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Predicate;

/**
 * The crafter filter's grid (block/CrafterFilterBlockEntity): the crafter's nine squares; click one to write its query in the field below.
 * Under the field it says whether the query reads (and where it goes wrong if not) and whether the item in your hand would go there.
 * A square's query is sent when you pick another square or close the screen.
 */
public final class CrafterFilterScreen extends Screen {
    private static final int CELL = 30, GRID = CELL * 3;

    private final BlockPos pos;
    private final String[] queries = new String[CrafterFilterBlockEntity.SQUARES];
    private final String[] sent = new String[CrafterFilterBlockEntity.SQUARES];
    private int selected = -1;
    private EditBox field;
    private Component status = Component.empty();
    private int statusColour = 0xFFAAAAAA;

    private CrafterFilterScreen(BlockPos pos, List<String> queries) {
        super(Component.translatable("gui.harmontide.crafter_filter.title"));
        this.pos = pos;
        for (int i = 0; i < this.queries.length; i++) {
            this.queries[i] = i < queries.size() ? queries.get(i) : "";
            this.sent[i] = this.queries[i];
        }
    }

    public static void open(BlockPos pos, List<String> queries) {
        if (Minecraft.getInstance().player != null) Minecraft.getInstance().setScreen(new CrafterFilterScreen(pos, queries));
    }

    private int gridLeft() {
        return this.width / 2 - GRID / 2;
    }

    private int gridTop() {
        return 30;
    }

    @Override
    protected void init() {
        int w = Math.min(360, this.width - 20);
        int top = this.gridTop() + GRID + 14;
        this.field = new EditBox(this.font, this.width / 2 - w / 2, top, w, 18, Component.translatable("gui.harmontide.crafter_filter.query"));
        this.field.setMaxLength(CrafterFilterBlockEntity.MAX_LENGTH);
        this.field.setHint(Component.translatable("gui.harmontide.crafter_filter.hint"));
        this.field.setResponder(s -> {
            if (this.selected >= 0) this.queries[this.selected] = s;
            this.check();
        });
        this.field.visible = this.selected >= 0;
        if (this.selected >= 0) this.field.setValue(this.queries[this.selected]);
        this.addRenderableWidget(this.field);
        int by = top + 44;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.harmontide.crafter_filter.clear"), b -> {
            if (this.selected >= 0) this.field.setValue("");
        }).bounds(this.width / 2 - 102, by, 98, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose()).bounds(this.width / 2 + 4, by, 98, 20).build());
        this.check();
    }

    private void select(int square) {
        this.send();
        this.selected = square;
        this.field.visible = true;
        this.field.setValue(this.queries[square]);
        this.setFocused(this.field);
        this.field.setFocused(true);
        this.check();
    }

    /** Sends every square whose query changed. */
    private void send() {
        for (int i = 0; i < this.queries.length; i++) {
            if (this.queries[i].equals(this.sent[i])) continue;
            PacketDistributor.sendToServer(new ModPayloads.SetCrafterFilter(this.pos, i, this.queries[i]));
            this.sent[i] = this.queries[i];
        }
    }

    private void check() {
        if (this.selected < 0) {
            this.status = Component.translatable("gui.harmontide.crafter_filter.pick");
            this.statusColour = 0xFFAAAAAA;
            return;
        }
        String q = this.queries[this.selected];
        if (q.isBlank()) {
            this.status = Component.translatable("gui.harmontide.crafter_filter.empty");
            this.statusColour = 0xFFAAAAAA;
            return;
        }
        try {
            Predicate<ItemStack> p = ItemQuery.parse(q);
            ItemStack held = Minecraft.getInstance().player.getMainHandItem();
            this.status = held.isEmpty() ? Component.translatable("gui.harmontide.crafter_filter.ok")
                    : Component.translatable(p.test(held) ? "gui.harmontide.crafter_filter.takes" : "gui.harmontide.crafter_filter.refuses", held.getHoverName());
            this.statusColour = 0xFF7CE07C;
        } catch (ItemQuery.Error e) {
            this.status = Component.translatable("gui.harmontide.crafter_filter.error", e.getMessage(), e.at + 1);
            this.statusColour = 0xFFF06060;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = this.gridLeft(), y = this.gridTop();
        if (button == 0 && mouseX >= x && mouseX < x + GRID && mouseY >= y && mouseY < y + GRID) {
            this.select((int) ((mouseY - y) / CELL) * 3 + (int) ((mouseX - x) / CELL));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        this.send();
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
        int x0 = this.gridLeft(), y0 = this.gridTop();
        g.fill(x0 - 3, y0 - 3, x0 + GRID + 3, y0 + GRID + 3, 0xFF8B8B8B);
        for (int i = 0; i < 9; i++) {
            int x = x0 + (i % 3) * CELL, y = y0 + (i / 3) * CELL;
            boolean hover = mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL;
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, i == this.selected ? 0xFF4A7A4A : hover ? 0xFF5A5A5A : 0xFF373737);
            String q = this.queries[i];
            if (q.isBlank()) {
                g.drawCenteredString(this.font, "-", x + CELL / 2, y + CELL / 2 - 4, 0xFF777777);
            } else {
                boolean ok = true;
                try {
                    ItemQuery.parse(q);
                } catch (ItemQuery.Error e) {
                    ok = false;
                }
                String shortText = this.font.plainSubstrByWidth(q, CELL - 4);
                g.drawString(this.font, shortText, x + 2, y + CELL / 2 - 4, ok ? 0xFFFFFFFF : 0xFFF06060);
            }
            if (hover && !q.isBlank()) g.renderTooltip(this.font, this.font.split(Component.literal(q), 240), mouseX, mouseY);
        }
        int top = this.gridTop() + GRID + 14;
        if (this.selected >= 0) {
            g.drawString(this.font, Component.translatable("gui.harmontide.crafter_filter.square", this.selected + 1), this.field.getX(), top - 11, 0xFFFFFFFF);
        }
        g.drawWordWrap(this.font, this.status, this.field.getX(), top + 22, this.field.getWidth(), this.statusColour);
        g.drawWordWrap(this.font, Component.translatable("gui.harmontide.crafter_filter.help"), this.width / 2 - Math.min(360, this.width - 20) / 2,
                top + 72, Math.min(360, this.width - 20), 0xFF999999);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
