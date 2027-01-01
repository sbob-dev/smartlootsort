package com.sbob.smartlootsort.client;

import com.sbob.smartlootsort.SortTarget;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The sort sidebar attached to a supported container screen.
 */
public final class SidebarPanel {
    private static final int PANEL_BORDER = 0xFF3E4A5C;
    private static final int PANEL_BACKGROUND = 0xE010141C;
    private static final int PANEL_BEVEL = 0xFF5A5A70;
    private static final int PANEL_SHADOW = 0x55000000;

    private static final Map<Screen, SidebarPanel> PANELS = new WeakHashMap<>();

    private final List<Button> buttons = new ArrayList<>();
    private final List<Button> sortButtons = new ArrayList<>();
    private SidebarLayout layout;

    private SidebarPanel(SidebarLayout layout) {
        this.layout = layout;
    }

    public static SidebarPanel install(AbstractContainerScreen<?> screen, ScreenEvent.Init.Post event) {
        SidebarLayout layout = SidebarLayout.compute(screen);
        SidebarPanel panel = new SidebarPanel(layout);

        panel.add(event, panel.createSortButton(layout, 0,
                "button.smartlootsort.sort_container",
                "tooltip.smartlootsort.sort_container",
                SortTarget.CONTAINER));
        panel.add(event, panel.createSortButton(layout, 1,
                "button.smartlootsort.sort_everything",
                "tooltip.smartlootsort.sort_everything",
                SortTarget.EVERYTHING));
        panel.add(event, panel.createSortButton(layout, 2,
                "button.smartlootsort.sort_inventory",
                "tooltip.smartlootsort.sort_inventory",
                SortTarget.PLAYER_INVENTORY));
        panel.add(event, Button.builder(Component.translatable("button.smartlootsort.toggle_highlights"), button -> {
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.highlight_on")))
                .bounds(layout.buttonX(), layout.buttonY(3), SidebarLayout.BUTTON_WIDTH, SidebarLayout.BUTTON_HEIGHT)
                .build(HighlightToggleButton::new));

        PANELS.put(screen, panel);
        return panel;
    }

    private Button createSortButton(SidebarLayout layout, int index, String labelKey, String tooltipKey, SortTarget target) {
        Button button = Button.builder(Component.translatable(labelKey), pressed -> SortRequestSender.requestSort(target))
                .tooltip(Tooltip.create(Component.translatable(tooltipKey)))
                .bounds(layout.buttonX(), layout.buttonY(index), SidebarLayout.BUTTON_WIDTH, SidebarLayout.BUTTON_HEIGHT)
                .build();
        this.sortButtons.add(button);
        return button;
    }

    private void add(ScreenEvent.Init.Post event, Button button) {
        this.buttons.add(button);
        event.addListener(button);
    }

    /**
     * Right-clicking any sort button switches the sorting mode without sorting immediately.
     */
    public boolean handleRightClick(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        this.syncLayout(screen);
        for (Button button : this.sortButtons) {
            if (mouseX >= button.getX() && mouseX < button.getX() + button.getWidth()
                    && mouseY >= button.getY() && mouseY < button.getY() + button.getHeight()) {
                SortRequestSender.toggleSortMode();
                return true;
            }
        }
        return false;
    }

    public static SidebarPanel get(Screen screen) {
        return PANELS.get(screen);
    }

    public void syncLayout(AbstractContainerScreen<?> screen) {
        SidebarLayout current = SidebarLayout.compute(screen);
        if (current.equals(this.layout)) {
            return;
        }

        this.layout = current;
        for (int i = 0; i < this.buttons.size(); i++) {
            Button button = this.buttons.get(i);
            button.setX(current.buttonX());
            button.setY(current.buttonY(i));
        }
    }

    public void renderBackground(GuiGraphics graphics) {
        SidebarLayout l = this.layout;
        int left = l.panelX();
        int top = l.panelY();
        int right = l.panelRight();
        int bottom = l.panelBottom();

        graphics.fill(left + 2, top + 2, right + 2, bottom + 2, PANEL_SHADOW);
        graphics.fill(left, top, right, bottom, PANEL_BORDER);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, PANEL_BACKGROUND);
        graphics.fill(left + 1, top + 1, right - 1, top + 2, PANEL_BEVEL);
        graphics.fill(left + 1, top + 1, left + 2, bottom - 1, PANEL_BEVEL);
    }
}
