package com.sbob.smartlootsort.client;

import java.util.Objects;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Geometry of the sort sidebar: a small panel holding the four action buttons.
 * The panel is placed to the right of the container GUI when it fits, otherwise to the left,
 * and is clamped to the window in all cases.
 */
public final class SidebarLayout {
    public static final int PADDING = 3;
    public static final int BUTTON_WIDTH = 64;
    public static final int BUTTON_HEIGHT = 20;
    public static final int BUTTON_GAP = 2;
    public static final int BUTTON_COUNT = 4;
    public static final int PANEL_WIDTH = PADDING * 2 + BUTTON_WIDTH;
    public static final int PANEL_HEIGHT = PADDING * 2 + BUTTON_COUNT * BUTTON_HEIGHT + (BUTTON_COUNT - 1) * BUTTON_GAP;
    private static final int MARGIN = 4;

    private final int panelX;
    private final int panelY;

    private SidebarLayout(int panelX, int panelY) {
        this.panelX = panelX;
        this.panelY = panelY;
    }

    public static SidebarLayout compute(AbstractContainerScreen<?> screen) {
        int guiLeft = screen.getGuiLeft();
        int guiTop = screen.getGuiTop();
        int oneSide = guiLeft + screen.getXSize() + MARGIN;

        int maxX = Math.max(0, screen.width - PANEL_WIDTH);
        int maxY = Math.max(0, screen.height - PANEL_HEIGHT);

        int panelX = oneSide;
        if (panelX > maxX) {
            panelX = guiLeft - MARGIN - PANEL_WIDTH;
        }
        panelX = clamp(panelX, 0, maxX);
        int panelY = clamp(guiTop, 0, maxY);

        return new SidebarLayout(panelX, panelY);
    }

    private static int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        return Math.min(value, max);
    }

    public int panelX() {
        return this.panelX;
    }

    public int panelY() {
        return this.panelY;
    }

    public int panelRight() {
        return this.panelX + PANEL_WIDTH;
    }

    public int panelBottom() {
        return this.panelY + PANEL_HEIGHT;
    }

    public int buttonX() {
        return this.panelX + PADDING;
    }

    public int buttonY(int index) {
        return this.panelY + PADDING + index * (BUTTON_HEIGHT + BUTTON_GAP);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SidebarLayout other)) {
            return false;
        }
        return this.panelX == other.panelX && this.panelY == other.panelY;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.panelX, this.panelY);
    }
}
