package com.example.collectall;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

/**
 * Open Orders -> Collect Items and press J.
 * Loop: page has items -> click "Drop"; page empty -> click "Next Page"; neither -> stop.
 * Press J again or close the menu to stop.
 */
public class CollectAllClient implements ClientModInitializer {

    // ---- Menu layout ----
    private static final int ITEM_SLOTS_END = 45;   // slots 0..44 = order items
    private static final int BUTTON_ROW_START = 45; // bottom row 45..53 = buttons
    private static final int BUTTON_ROW_END = 54;
    private static final int FALLBACK_DROP_SLOT = 52;
    private static final int FALLBACK_NEXT_SLOT = 53;
    private static final String DROP_NAME = "drop";
    private static final String NEXT_NAME = "next";
    private static final int TOGGLE_KEY = 74;       // 74 = J

    // ---- Timing in ticks (20 = 1 second). Raise if the server lags. ----
    private static final int DELAY_AFTER_DROP = 8;
    private static final int DELAY_AFTER_ARROW = 12;

    private static Screen currentScreen = null;
    private static boolean running = false;
    private static int cooldown = 0;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            currentScreen = screen;
            ScreenEvents.remove(screen).register(s -> {
                if (currentScreen == s) currentScreen = null;
            });
            if (screen instanceof AbstractContainerScreen<?>) {
                ScreenKeyboardEvents.afterKeyPress(screen).register((s, keyEvent) -> {
                    if (keyEvent.key() == TOGGLE_KEY) {
                        toggle(client, (AbstractContainerScreen<?>) s);
                    }
                });
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(CollectAllClient::tick);
    }

    private static void toggle(Minecraft mc, AbstractContainerScreen<?> screen) {
        if (mc.player == null) return;
        AbstractContainerMenu menu = mc.player.containerMenu;
        int slots = menu.slots.size();
        if (slots < BUTTON_ROW_END) {
            msg(mc, "This menu has only " + slots + " slots, need a 6-row menu.");
            return;
        }
        running = !running;
        cooldown = 0;
        if (running) {
            StringBuilder sb = new StringBuilder();
            for (int i = BUTTON_ROW_START; i < BUTTON_ROW_END; i++) {
                var st = menu.getSlot(i).getItem();
                sb.append(i).append("=").append(st.isEmpty() ? "-" : st.getHoverName().getString()).append(" | ");
            }
            msg(mc, "Started. Bottom row: " + sb);
            msg(mc, "Drop slot = " + findSlot(menu, DROP_NAME, FALLBACK_DROP_SLOT)
                    + ", Next slot = " + findSlot(menu, NEXT_NAME, FALLBACK_NEXT_SLOT));
        } else {
            msg(mc, "Stopped");
        }
    }

    /** Finds a bottom-row slot whose item name contains the text; falls back to a fixed slot. */
    private static int findSlot(AbstractContainerMenu menu, String text, int fallback) {
        for (int i = BUTTON_ROW_START; i < BUTTON_ROW_END; i++) {
            var st = menu.getSlot(i).getItem();
            if (!st.isEmpty() && st.getHoverName().getString().toLowerCase().contains(text)) {
                return i;
            }
        }
        return fallback;
    }

    private static boolean slotNamed(AbstractContainerMenu menu, String text) {
        for (int i = BUTTON_ROW_START; i < BUTTON_ROW_END; i++) {
            var st = menu.getSlot(i).getItem();
            if (!st.isEmpty() && st.getHoverName().getString().toLowerCase().contains(text)) return true;
        }
        return false;
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) { running = false; return; }

        if (!running) return;
        if (!(currentScreen instanceof AbstractContainerScreen<?>)) { running = false; return; }
        if (cooldown > 0) { cooldown--; return; }

        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu.slots.size() < BUTTON_ROW_END) { running = false; return; }

        if (pageHasItems(menu)) {
            click(mc, menu, findSlot(menu, DROP_NAME, FALLBACK_DROP_SLOT));
            cooldown = DELAY_AFTER_DROP;
        } else if (slotNamed(menu, NEXT_NAME)) {
            click(mc, menu, findSlot(menu, NEXT_NAME, FALLBACK_NEXT_SLOT));
            cooldown = DELAY_AFTER_ARROW;
        } else {
            running = false;
            msg(mc, "Done - nothing left to collect");
        }
    }

    private static boolean pageHasItems(AbstractContainerMenu menu) {
        for (int i = 0; i < ITEM_SLOTS_END; i++) {
            if (!menu.getSlot(i).getItem().isEmpty()) return true;
        }
        return false;
    }

    private static void click(Minecraft mc, AbstractContainerMenu menu, int slot) {
        mc.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.PICKUP, mc.player);
    }

    private static void msg(Minecraft mc, String text) {
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[CollectAll] " + text));
    }
}
