package com.sbob.smartlootsort.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

/**
 * Draws rarity highlights behind items in container slots and animated slot particles
 * in the foreground. Both respect the per-area switches for hotbar, inventory and containers.
 */
public final class HighlightRenderer {
    private static final int SLOT_SIZE = 16;
    private static final int FILL_ALPHA = 0x55;
    private static final int BORDER_ALPHA = 0xE0;

    private HighlightRenderer() {
    }

    public static void render(AbstractContainerScreen<?> screen, GuiGraphics graphics) {
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isHighlightEnabled()) {
            return;
        }

        long time = Util.getMillis();
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();

        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem() || slot.x < 0 || slot.y < 0) {
                continue;
            }

            if (!HighlightSettings.isAreaHighlightEnabled(slotArea(screen, slot))) {
                continue;
            }

            VisualConfig config = HighlightSettings.getItemConfig(slot.getItem());
            if (!config.highlightActive()) {
                continue;
            }

            float pulse = pulseFactor(config.rarity(), time);
            int fill = ParticlePainter.argb(Math.round(FILL_ALPHA * pulse), config.color());
            int border = ParticlePainter.argb(Math.round(BORDER_ALPHA * pulse), config.color());
            int x = left + slot.x;
            int y = top + slot.y;
            int right = x + SLOT_SIZE;
            int bottom = y + SLOT_SIZE;

            graphics.fill(x, y, right, bottom, fill);
            graphics.fill(x, y, right, y + 1, border);
            graphics.fill(x, bottom - 1, right, bottom, border);
            graphics.fill(x, y, x + 1, bottom, border);
            graphics.fill(right - 1, y, right, bottom, border);
        }
    }

    public static void renderForeground(AbstractContainerScreen<?> screen, GuiGraphics graphics) {
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isParticlesEnabled()) {
            return;
        }

        long time = Util.getMillis();

        // Foreground is posted while the pose is translated to the GUI origin, so slot
        // coordinates must not include guiLeft/guiTop here (unlike the Background event).
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem() || slot.x < 0 || slot.y < 0) {
                continue;
            }

            ParticleArea area = slotArea(screen, slot);
            if (!HighlightSettings.isAreaParticlesEnabled(area)) {
                continue;
            }

            VisualConfig config = HighlightSettings.getItemConfig(slot.getItem());
            if (!config.particlesActive()) {
                continue;
            }

            int count = HighlightSettings.resolveAreaParticleCount(area, config.rarity());
            long seed = slot.index * 7349L + HighlightSettings.itemId(slot.getItem().getItem()).hashCode();
            ParticlePainter.drawSlotParticles(graphics, slot.x, slot.y,
                    count, config.particleStyle(), config.color(),
                    seed, time);
        }
    }

    /**
     * Maps a slot to its particle/highlight area: the player's hotbar row, the player's
     * inventory slots (including crafting and armor in the inventory screen) or container slots.
     */
    public static ParticleArea slotArea(AbstractContainerScreen<?> screen, Slot slot) {
        Player player = Minecraft.getInstance().player;
        Inventory inventory = player != null ? player.getInventory() : null;
        if (screen.getMenu() instanceof InventoryMenu) {
            return inventory != null && slot.container == inventory && isHotbarIndex(slot.getContainerSlot())
                    ? ParticleArea.HOTBAR
                    : ParticleArea.INVENTORY;
        }
        if (inventory != null && slot.container == inventory) {
            return isHotbarIndex(slot.getContainerSlot()) ? ParticleArea.HOTBAR : ParticleArea.INVENTORY;
        }
        return ParticleArea.CHEST;
    }

    private static boolean isHotbarIndex(int containerSlot) {
        return containerSlot >= 0 && containerSlot < 9;
    }

    /**
     * Returns a factor in [0.55, 1.0] for pulsing rarities and 1.0 for all other rarities.
     */
    public static float pulseFactor(HighlightRarity rarity, long timeMs) {
        if (rarity == null || !rarity.hasDefaultPulse() || rarity.pulsePeriodMs() <= 0L) {
            return 1.0F;
        }
        double phase = (timeMs % rarity.pulsePeriodMs()) / (double) rarity.pulsePeriodMs();
        double wave = 0.5 + 0.5 * Math.sin(phase * Math.PI * 2.0);
        return (float) (0.55 + 0.45 * wave);
    }
}
