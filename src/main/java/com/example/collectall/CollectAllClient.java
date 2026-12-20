package com.example.collectall;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.lwjgl.glfw.GLFW;

/**
 * Open Orders -> Collect Items and press J.
 * Loop: page has items -> click dropper; page empty -> click arrow; no arrow -> stop.
 * Press J again or close the menu to stop.
 */
public class CollectAllClient implements ClientModInitializer {

    // ---- Menu layout (6-row chest) ----
    private static final int ITEM_SLOTS_END = 45;  // slots 0..44 = order items
    private static final int DROPPER_SLOT = 52;
    private static final int ARROW_SLOT = 53;
    private static final String TITLE_MATCH = "Collect Items";
    private static final int TOGGLE_KEY = GLFW.GLFW_KEY_J;

    // ---- Timing in ticks (20 = 1 second). Raise if the server lags. ----
    private static final int DELAY_AFTER_DROP = 8;
    private static final int DELAY_AFTER_ARROW = 12;

    private static boolean running = false;
    private static boolean wasDown = false;
    private static int cooldown = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(CollectAllClient::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) { running = false; return; }

        boolean onScreen = isCollectScreen(mc);
        boolean down = onScreen
                && GLFW.glfwGetKey(mc.getWindow().handle(), TOGGLE_KEY) == GLFW.GLFW_PRESS;
        if (down && !wasDown) {
            running = !running;
            cooldown = 0;
            msg(mc, running ? "Started" : "Stopped");
        }
        wasDown = down;

        if (!running) return;
        if (!onScreen) { running = false; return; }
        if (cooldown > 0) { cooldown--; return; }

        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu.slots.size() <= ARROW_SLOT) { running = false; return; }

        if (pageHasItems(menu)) {
            click(mc, menu, DROPPER_SLOT);
            cooldown = DELAY_AFTER_DROP;
        } else if (!menu.getSlot(ARROW_SLOT).getItem().isEmpty()) {
            click(mc, menu, ARROW_SLOT);
            cooldown = DELAY_AFTER_ARROW;
        } else {
            running = false;
            msg(mc, "Done - nothing left to collect");
        }
    }

    private static boolean isCollectScreen(Minecraft mc) {
        return mc.screen instanceof AbstractContainerScreen<?> s
                && s.getTitle().getString().contains(TITLE_MATCH);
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
        mc.gui.setOverlayMessage(Component.literal("[CollectAll] " + text), false);
    }
}
