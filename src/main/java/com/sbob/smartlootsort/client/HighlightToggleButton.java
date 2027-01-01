package com.sbob.smartlootsort.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Sidebar button that toggles the rarity highlights and shows the current state as a small dot.
 */
public class HighlightToggleButton extends Button {
    private static final int DOT_ON = 0xFF39D353;
    private static final int DOT_OFF = 0xFF777777;
    private static final int DOT_BORDER = 0xFF10141C;

    protected HighlightToggleButton(Button.Builder builder) {
        super(builder);
        this.refreshTooltip();
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);

        int dotX = this.getX() + 5;
        int dotY = this.getY() + this.getHeight() / 2 - 2;
        guiGraphics.fill(dotX - 1, dotY - 1, dotX + 5, dotY + 5, DOT_BORDER);
        guiGraphics.fill(dotX, dotY, dotX + 4, dotY + 4, HighlightSettings.isHighlightEnabled() ? DOT_ON : DOT_OFF);
    }

    @Override
    public void onPress() {
        boolean enabled = HighlightSettings.toggleHighlight();
        this.refreshTooltip();
        super.onPress();

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            Component message = Component.translatable(enabled
                    ? "message.smartlootsort.highlight_on"
                    : "message.smartlootsort.highlight_off");
            player.displayClientMessage(message, true);
        }
    }

    public void refreshTooltip() {
        Component tooltip = Component.translatable(HighlightSettings.isHighlightEnabled()
                ? "tooltip.smartlootsort.highlight_on"
                : "tooltip.smartlootsort.highlight_off");
        this.setTooltip(Tooltip.create(tooltip));
    }
}
