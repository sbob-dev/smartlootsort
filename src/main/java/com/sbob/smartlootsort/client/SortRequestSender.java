package com.sbob.smartlootsort.client;

import com.sbob.smartlootsort.ChestSorter;
import com.sbob.smartlootsort.SortMode;
import com.sbob.smartlootsort.SortOptions;
import com.sbob.smartlootsort.SortRequestPayload;
import com.sbob.smartlootsort.SortTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sends a sort request to a server that has the mod installed, or falls back to ordinary
 * inventory clicks when playing on a server without the mod.
 */
public final class SortRequestSender {
    private SortRequestSender() {
    }

    public static void requestSort(SortTarget target) {
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen) {
            requestSort(screen, target);
        }
    }

    public static SortOptions currentOptions() {
        return new SortOptions(HighlightSettings.getSortMode(), HighlightSettings.getSortRules(),
                HighlightSettings.getLockedSlots());
    }

    public static void requestSort(AbstractContainerScreen<?> screen, SortTarget target) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }

        AbstractContainerMenu menu = screen.getMenu();
        if (player.containerMenu != menu || !ChestSorter.isSupportedMenu(menu)) {
            return;
        }

        if (!menu.getCarried().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.smartlootsort.cursor_not_empty"), true);
            return;
        }

        SortOptions options = currentOptions();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null && connection.hasChannel(SortRequestPayload.TYPE)) {
            ModAudio.playSortClick();
            PacketDistributor.sendToServer(SortRequestPayload.of(target, options));
            return;
        }

        // Fallback for servers without the mod: simulate ordinary left-click pickups/swaps.
        MultiPlayerGameMode gameMode = minecraft.gameMode;
        if (gameMode == null) {
            return;
        }
        ModAudio.playSortClick();
        ChestSorter.sortWithClicks(menu, player, target, options,
                slotIndex -> gameMode.handleInventoryMouseClick(menu.containerId, slotIndex, 0, ClickType.PICKUP, player));
    }

    /** Cycles the configured sorting mode and reports it in the action bar. */
    public static void toggleSortMode() {
        SortMode mode = HighlightSettings.toggleSortMode();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(Component.translatable(
                    "message.smartlootsort.sort_mode", Component.translatable(modeKey(mode))), true);
        }
    }

    public static String modeKey(SortMode mode) {
        return mode == SortMode.RARITY
                ? "screen.smartlootsort.sort_mode_rarity"
                : "screen.smartlootsort.sort_mode_standard";
    }
}
