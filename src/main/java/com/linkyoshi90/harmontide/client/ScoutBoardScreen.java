package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.entity.ScoutBoard;
import com.linkyoshi90.harmontide.network.ModPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The scout board's list (entity/ScoutBoard): tabs for biomes, vanilla structures, Harmontide's and other mods', a search box, and every
 * place with its chance to go badly. Clicking one sets the pack; "Her own home" clears it.
 */
public final class ScoutBoardScreen extends Screen {
    private static final String[] GROUPS = {"biomes", "vanilla", "harmontide", ScoutBoard.MODDED};
    private static final int ROW = 13, W = 300;

    private final List<ScoutBoard.Entry> entries;
    private final int hand;
    private final String current;
    private String group;
    private EditBox search;
    private List<ScoutBoard.Entry> shown = List.of();
    private double scroll;

    private ScoutBoardScreen(List<ScoutBoard.Entry> entries, int hand, String current) {
        super(Component.translatable("gui.harmontide.scout_board.title"));
        this.entries = entries;
        this.hand = hand;
        this.current = current;
        this.group = entries.stream().filter(e -> e.id().equals(current)).map(ScoutBoard.Entry::group).findFirst().orElse(GROUPS[0]);
    }

    public static void open(List<ScoutBoard.Entry> entries, int hand, String current) {
        if (Minecraft.getInstance().player != null) Minecraft.getInstance().setScreen(new ScoutBoardScreen(entries, hand, current));
    }

    private int left() {
        return this.width / 2 - W / 2;
    }

    private int listTop() {
        return 62;
    }

    private int listBottom() {
        return this.height - 36;
    }

    @Override
    protected void init() {
        int x = this.left();
        int tabW = W / GROUPS.length;
        for (int i = 0; i < GROUPS.length; i++) {
            String g = GROUPS[i];
            long n = this.entries.stream().filter(e -> e.group().equals(g)).count();
            Button tab = Button.builder(Component.translatable("gui.harmontide.scout_board.group." + g, n), b -> {
                this.group = g;
                this.scroll = 0;
                this.rebuildWidgets();
            }).bounds(x + i * tabW, 16, tabW - 2, 18).build();
            tab.active = n > 0 && !g.equals(this.group);
            this.addRenderableWidget(tab);
        }
        String text = this.search == null ? "" : this.search.getValue();
        this.search = new EditBox(this.font, x, 38, W, 16, Component.translatable("gui.harmontide.scout_board.search"));
        this.search.setHint(Component.translatable("gui.harmontide.scout_board.search"));
        this.search.setValue(text);
        this.search.setResponder(s -> {
            this.scroll = 0;
            this.filter();
        });
        this.addRenderableWidget(this.search);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.harmontide.scout_board.home"), b -> this.pick(""))
                .bounds(x, this.height - 28, W / 2 - 2, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> this.onClose())
                .bounds(x + W / 2 + 2, this.height - 28, W / 2 - 2, 20).build());
        this.filter();
    }

    private void filter() {
        String q = this.search.getValue().trim().toLowerCase(Locale.ROOT);
        List<ScoutBoard.Entry> out = new ArrayList<>();
        for (ScoutBoard.Entry e : this.entries) {
            if (q.isEmpty() ? e.group().equals(this.group) : e.name().toLowerCase(Locale.ROOT).contains(q)) out.add(e);   // a search looks in every tab
        }
        this.shown = out;
    }

    private void pick(String id) {
        PacketDistributor.sendToServer(new ModPayloads.ChooseScout(this.hand, id));
        this.onClose();
    }

    private int maxScroll() {
        return Math.max(0, this.shown.size() * ROW - (this.listBottom() - this.listTop()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - scrollY * ROW * 2));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        int x = this.left();
        if (button == 0 && mouseX >= x && mouseX < x + W && mouseY >= this.listTop() && mouseY < this.listBottom()) {
            int i = (int) ((mouseY - this.listTop() + this.scroll) / ROW);
            if (i >= 0 && i < this.shown.size()) {
                this.pick(this.shown.get(i).id());
                return true;
            }
        }
        return false;
    }

    /** Green when it rarely goes badly, red when it often does. */
    private static int colour(float fail) {
        return fail < 0.15F ? 0xFF7CE07C : fail < 0.35F ? 0xFFE8D060 : fail < 0.55F ? 0xFFF09A50 : 0xFFF06060;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = this.left(), top = this.listTop(), bottom = this.listBottom();
        g.drawCenteredString(this.font, this.title, this.width / 2, 4, 0xFFFFFFFF);
        g.fill(x - 2, top - 2, x + W + 2, bottom + 2, 0xE0101010);
        g.enableScissor(x, top, x + W, bottom);
        for (int i = 0; i < this.shown.size(); i++) {
            int y = top + i * ROW - (int) this.scroll;
            if (y + ROW < top || y > bottom) continue;
            ScoutBoard.Entry e = this.shown.get(i);
            boolean hover = mouseX >= x && mouseX < x + W && mouseY >= Math.max(y, top) && mouseY < Math.min(y + ROW, bottom);
            if (e.id().equals(this.current)) g.fill(x, y, x + W, y + ROW, 0x6040A040);
            else if (hover) g.fill(x, y, x + W, y + ROW, 0x40FFFFFF);
            g.drawString(this.font, this.font.plainSubstrByWidth(e.name(), W - 70), x + 4, y + 2, 0xFFFFFFFF);
            Component fail = Component.translatable("gui.harmontide.scout_board.fail", ScoutBoard.percent(e.fail()));
            g.drawString(this.font, fail, x + W - 4 - this.font.width(fail), y + 2, colour(e.fail()));
        }
        g.disableScissor();
        if (this.shown.isEmpty()) g.drawCenteredString(this.font, Component.translatable("gui.harmontide.scout_board.none"), this.width / 2, top + 8, 0xFFAAAAAA);
        int max = this.maxScroll();
        if (max > 0) {                                                       // a scroll bar
            int h = bottom - top, bar = Math.max(12, h * h / (h + max));
            int by = top + (int) ((h - bar) * this.scroll / max);
            g.fill(x + W - 2, by, x + W, by + bar, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
