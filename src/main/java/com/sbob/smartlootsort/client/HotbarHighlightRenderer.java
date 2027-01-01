package com.sbob.smartlootsort.client;

import com.sbob.smartlootsort.SmartLootSortMod;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Draws rarity particles on top of the hotbar for highlighted items in slots 0-8.
 */
public final class HotbarHighlightRenderer implements LayeredDraw.Layer {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(
            SmartLootSortMod.MOD_ID, "hotbar_highlight_particles");

    private HotbarHighlightRenderer() {
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, LAYER_ID, new HotbarHighlightRenderer());
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isParticlesEnabled()
                || !HighlightSettings.isAreaParticlesEnabled(ParticleArea.HOTBAR)) {
            return;
        }
        if (minecraft.player == null || minecraft.gameMode == null || minecraft.options.hideGui) {
            return;
        }
        if (minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }

        long time = Util.getMillis();
        int baseX = graphics.guiWidth() / 2 - 88;
        int baseY = graphics.guiHeight() - 19;
        Inventory inventory = minecraft.player.getInventory();

        for (int i = 0; i < 9; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            VisualConfig config = HighlightSettings.getItemConfig(stack);
            if (!config.particlesActive()) {
                continue;
            }
            int count = HighlightSettings.resolveAreaParticleCount(ParticleArea.HOTBAR, config.rarity());
            long seed = i * 7349L + HighlightSettings.itemId(stack.getItem()).hashCode();
            ParticlePainter.drawSlotParticles(graphics, baseX + i * 20, baseY,
                    count, config.particleStyle(), config.color(),
                    seed, time);
        }
    }
}
