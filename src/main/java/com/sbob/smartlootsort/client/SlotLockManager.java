package com.sbob.smartlootsort.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Handles slot locking for the player's main inventory (indices 9-35):
 * Alt + left click toggles a lock, drop keys are blocked on locked slots and a tiny
 * padlock marker is drawn on top of every locked slot.
 */
final class SlotLockManager {
    private static final int LOCK_BACKING = 0xAA000000;
    private static final int LOCK_GOLD = 0xFFFFD166;
    private static final int LOCK_KEYHOLE = 0xFF2A2418;

    private SlotLockManager() {
    }

    static boolean isMainInventorySlot(Slot slot) {
        return slot != null
                && slot.container instanceof Inventory
                && HighlightSettings.isMainInventorySlot(slot.getContainerSlot());
    }

    private static boolean isLockModifierDown() {
        Minecraft minecraft = Minecraft.getInstance();
        long window = minecraft.getWindow().getWindow();
        InputConstants.Key boundKey = ClientEvents.LOCK_SLOT.getKey();
        if (window != 0L && boundKey != null) {
            if (boundKey.getType() == InputConstants.Type.KEYSYM
                    && InputConstants.isKeyDown(window, boundKey.getValue())) {
                return true;
            }
            if (boundKey.getType() == InputConstants.Type.MOUSE
                    && GLFW.glfwGetMouseButton(window, boundKey.getValue()) == GLFW.GLFW_PRESS) {
                return true;
            }
        }
        // KeyMapping.isDown() is not updated while a screen is open, but it still covers
        // non-standard input states; default Left Alt also accepts Right Alt via Screen.
        if (ClientEvents.LOCK_SLOT.isDown()) {
            return true;
        }
        return boundKey != null && boundKey.getValue() == InputConstants.KEY_LALT
                && Screen.hasAltDown();
    }

    static void onMouseButtonPressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT
                || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        if (!isLockModifierDown()) {
            return;
        }
        Slot slot = screen.getSlotUnderMouse();
        if (!isMainInventorySlot(slot)) {
            return;
        }
        int containerSlot = slot.getContainerSlot();
        boolean locked = HighlightSettings.toggleSlotLocked(containerSlot);
        event.setCanceled(true);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable(locked
                    ? "message.smartlootsort.slot_locked"
                    : "message.smartlootsort.slot_unlocked", containerSlot), true);
        }
    }

    static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options == null || minecraft.options.keyDrop == null
                || !minecraft.options.keyDrop.matches(event.getKeyCode(), event.getScanCode())) {
            return;
        }
        Slot slot = screen.getSlotUnderMouse();
        if (!isMainInventorySlot(slot) || !HighlightSettings.isSlotLocked(slot.getContainerSlot())) {
            return;
        }
        event.setCanceled(true);
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(
                    Component.translatable("message.smartlootsort.slot_drop_blocked"), true);
        }
    }

    /** Drawn during the container foreground pass, where coordinates are relative to guiLeft/guiTop. */
    static void render(AbstractContainerScreen<?> screen, GuiGraphics graphics) {
        for (Slot slot : screen.getMenu().slots) {
            if (slot.x < 0 || slot.y < 0 || !isMainInventorySlot(slot)) {
                continue;
            }
            if (!HighlightSettings.isSlotLocked(slot.getContainerSlot())) {
                continue;
            }
            drawPadlock(graphics, slot.x, slot.y);
        }
    }

    private static void drawPadlock(GuiGraphics graphics, int x, int y) {
        // Dark backing keeps the small icon readable over bright items.
        graphics.fill(x, y, x + 7, y + 8, LOCK_BACKING);
        // Shackle.
        graphics.fill(x + 2, y + 1, x + 5, y + 2, LOCK_GOLD);
        graphics.fill(x + 1, y + 2, x + 2, y + 3, LOCK_GOLD);
        graphics.fill(x + 5, y + 2, x + 6, y + 3, LOCK_GOLD);
        // Body.
        graphics.fill(x + 1, y + 3, x + 6, y + 7, LOCK_GOLD);
        // Keyhole.
        graphics.fill(x + 3, y + 4, x + 4, y + 6, LOCK_KEYHOLE);
    }
}
