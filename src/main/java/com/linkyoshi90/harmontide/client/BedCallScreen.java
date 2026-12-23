package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.BedCall;
import com.linkyoshi90.harmontide.network.ModPayloads;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * The vanilla in-bed screen during a call from bed: Leave Bed reads Cancel (it does the same thing), and a button to
 * skip the night appears once someone has joined. A small button hides the message log. The screen stays light while
 * the player lies awake.
 */
@EventBusSubscriber(modid = HarmontideMod.MODID, value = Dist.CLIENT)
public final class BedCallScreen {
    private static int stage = BedCall.NONE;
    /** He asked the bed screen to hide the message log. The buttons stay. */
    private static boolean hideChat;
    @Nullable
    private static Button leave;
    @Nullable
    private static Button skip;
    @Nullable
    private static Button chat;

    private BedCallScreen() {}

    public static void setStage(int newStage) {
        stage = newStage;
    }

    /** The message log should stay off while he is in bed. */
    public static boolean hidingChat() {
        return hideChat;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InBedChatScreen screen)) return;
        leave = null;
        for (var listener : event.getListenersList()) {
            if (listener instanceof Button button) leave = button;
        }
        skip = Button.builder(Component.translatable("gui.harmontide.skip_night"), b -> PacketDistributor.sendToServer(new ModPayloads.SkipNight()))
                .bounds(screen.width / 2 - 100, screen.height - 64, 200, 20).build();
        event.addListener(skip);
        chat = Button.builder(Component.translatable("gui.harmontide.hide_chat"), b -> hideChat = !hideChat)
                .bounds(screen.width - 84, 4, 80, 20).build();
        event.addListener(chat);
        refresh();
    }

    /**
     * With the log hidden, the bed screen draws only its buttons: Leave Bed, Skip Night and Show Chat. His chat setting is never touched.
     * (It used to be set to Hidden for each frame, but the vanilla bed screen then draws nothing but Leave Bed, so Show Chat vanished
     * and the log stayed hidden for the rest of the session.)
     */
    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof InBedChatScreen)) return;
        refresh();
        hideInput(event.getScreen());
        if (!hideChat) return;
        event.setCanceled(true);
        for (Button button : new Button[] {leave, skip, chat}) {
            if (button != null && button.visible) button.render(event.getGuiGraphics(), event.getMouseX(), event.getMouseY(), event.getPartialTick());
        }
    }

    /** The text box is part of the bed screen, not the message log. Hide it with the log. The buttons stay. */
    private static void hideInput(Screen screen) {
        for (GuiEventListener listener : screen.children()) {
            if (listener instanceof EditBox box) box.visible = !hideChat;
        }
    }

    private static void refresh() {
        if (skip != null) skip.visible = stage == BedCall.JOINED;
        if (chat != null) chat.setMessage(Component.translatable(hideChat ? "gui.harmontide.show_chat" : "gui.harmontide.hide_chat"));
        if (leave != null) leave.setMessage(Component.translatable(stage == BedCall.NONE ? "multiplayer.stopSleeping" : "gui.cancel"));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (stage != BedCall.NONE && event.getEntity() instanceof LocalPlayer player && player.isSleeping()) player.sleepCounter = 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stage = BedCall.NONE;
        hideChat = false;
    }
}
