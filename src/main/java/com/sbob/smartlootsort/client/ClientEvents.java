package com.sbob.smartlootsort.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sbob.smartlootsort.ChestSorter;
import com.sbob.smartlootsort.SmartLootSortMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = SmartLootSortMod.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
            "key.smartlootsort.open_settings",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_H,
            "key.categories.smartlootsort");
    public static final KeyMapping TOGGLE_MOD = new KeyMapping(
            "key.smartlootsort.toggle_mod",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_K,
            "key.categories.smartlootsort");
    public static final KeyMapping LOCK_SLOT = new KeyMapping(
            "key.smartlootsort.lock_slot",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_LALT,
            "key.categories.smartlootsort");

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_SETTINGS);
        event.register(TOGGLE_MOD);
        event.register(LOCK_SLOT);
    }

    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        HotbarHighlightRenderer.register(event);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ensureMenuCursorVisible(minecraft, false);
        BlockEffectScanner.tick(minecraft);
        HandParticleEmitter.tick(minecraft);
        LootDropEffects.tick(minecraft);

        while (OPEN_SETTINGS.consumeClick()) {
            if (minecraft.screen == null) {
                minecraft.setScreen(new HighlightSettingsScreen());
            }
        }
        while (TOGGLE_MOD.consumeClick()) {
            boolean enabled = HighlightSettings.toggleModEnabled();
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable(enabled
                        ? "message.smartlootsort.mod_on"
                        : "message.smartlootsort.mod_off"), true);
            }
        }
    }

    /**
     * Keeps the OS cursor visible whenever a menu is open, including exclusive fullscreen
     * where GLFW can report CURSOR_NORMAL while the window still shows no cursor.
     */
    private static void ensureMenuCursorVisible(Minecraft minecraft, boolean resetCursorMode) {
        if (minecraft.screen == null) {
            return;
        }
        if (minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }

        long window = minecraft.getWindow().getWindow();
        if (window == 0L) {
            return;
        }

        int mode = GLFW.glfwGetInputMode(window, GLFW.GLFW_CURSOR);
        if (mode != GLFW.GLFW_CURSOR_NORMAL) {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        }
        if (resetCursorMode || mode != GLFW.GLFW_CURSOR_NORMAL) {
            // Force GLFW to re-apply the cursor mode so Windows releases any stale
            // hidden/fullscreen cursor state.
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        }
        // Re-assert the default arrow every tick and frame while the menu is open.
        // GLFW skips its own update when WindowFromPoint does not return the game
        // window, so set the Win32 arrow directly as a fallback as well.
        GLFW.glfwSetCursor(window, 0L);
        try {
            Win32Cursor.showArrow(window);
        } catch (Throwable ignored) {
            // Cursor fallback is optional; never let it break the client.
        }
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        ensureMenuCursorVisible(Minecraft.getInstance(), false);
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        ensureMenuCursorVisible(Minecraft.getInstance(), true);
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen && ChestSorter.isSupportedMenu(screen.getMenu())) {
            SidebarPanel.install(screen, event);
        }
    }

    @SubscribeEvent
    public static void onContainerBackground(ContainerScreenEvent.Render.Background event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        HighlightRenderer.render(screen, event.getGuiGraphics());

        SidebarPanel panel = SidebarPanel.get(screen);
        if (panel != null) {
            panel.syncLayout(screen);
            panel.renderBackground(event.getGuiGraphics());
        }
    }

    @SubscribeEvent
    public static void onContainerForeground(ContainerScreenEvent.Render.Foreground event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        HighlightRenderer.renderForeground(screen, event.getGuiGraphics());
        SlotLockManager.render(screen, event.getGuiGraphics());
        CursorTrailRenderer.render(screen, event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
    }

    @SubscribeEvent
    public static void onScreenMouseButtonPressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_RIGHT
                && event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            SidebarPanel panel = SidebarPanel.get(screen);
            if (panel != null && panel.handleRightClick(screen, event.getMouseX(), event.getMouseY())) {
                event.setCanceled(true);
                return;
            }
        }
        SlotLockManager.onMouseButtonPressed(event);
    }

    @SubscribeEvent
    public static void onScreenKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        SlotLockManager.onKeyPressed(event);
    }
}
