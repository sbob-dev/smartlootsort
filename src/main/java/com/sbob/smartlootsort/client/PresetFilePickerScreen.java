package com.sbob.smartlootsort.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * In-game file picker for importing a Smart Loot Sort config JSON. It starts in the player's
 * Downloads folder, lists sub-folders and {@code *.json} files, and has shortcuts to the
 * Downloads folder, saved presets and the game directory. Using an in-game screen keeps the
 * picker working on every platform and in headless/AWT-disabled JVM setups.
 */
public final class PresetFilePickerScreen extends Screen {
    private static final int PANEL_BORDER = 0xFF3E4A5C;
    private static final int PANEL_BACKGROUND = 0xE610141C;
    private static final int PANEL_BEVEL = 0xFF5A5A70;
    private static final int PANEL_SHADOW = 0x55000000;
    private static final int ACCENT = 0xFFFFD166;
    private static final int TEXT_MUTED = 0xFF9AA6B8;
    private static final int TEXT_DIM = 0xFF6F7B8C;
    private static final int TEXT_ERROR = 0xFFFF6B6B;
    private static final int TEXT_FOLDER = 0xFF8FC7FF;
    private static final int TEXT_FILE = 0xFFDCE3EE;
    private static final int ROW_HEIGHT = 14;

    private final HighlightSettingsScreen parent;
    private Path directory;
    private final List<Path> entries = new ArrayList<>();
    private int scrollRow;
    @Nullable
    private Path selectedFile;
    private String loadError = "";

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int innerX;
    private int innerW;
    private int titleY;
    private int pathY;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int visibleRows;
    private int statusY;
    private int footerY;
    private int footerH;
    @Nullable
    private Button upButton;
    @Nullable
    private Button importButton;

    public PresetFilePickerScreen(HighlightSettingsScreen parent) {
        super(Component.translatable("screen.smartlootsort.picker_title"));
        this.parent = parent;
        this.directory = PresetManager.exportsDirectory().toAbsolutePath().normalize();
    }

    @Override
    protected void init() {
        super.init();
        this.panelW = Math.min(440, Math.max(200, this.width - 16));
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = 12;
        this.panelH = Math.max(110, this.height - 20);
        int pad = this.panelW >= 420 ? 12 : 10;
        this.innerX = this.panelX + pad;
        this.innerW = this.panelW - pad * 2;
        boolean dense = this.height < 270 || this.innerW < 360;

        this.titleY = this.panelY + (dense ? 7 : 10);
        this.pathY = this.titleY + 12;
        int navY = this.pathY + 12;
        int navH = dense ? 16 : 18;
        int navGap = 3;
        int navW = Math.max(30, (this.innerW - navGap * 3) / 4);
        this.listX = this.innerX;
        this.listY = navY + navH + (dense ? 5 : 7);
        this.listW = this.innerW;
        this.footerH = dense ? 18 : 20;
        this.footerY = this.panelY + this.panelH - pad - this.footerH;
        this.statusY = this.footerY - 11;
        this.listH = Math.max(ROW_HEIGHT, this.statusY - 4 - this.listY);
        this.visibleRows = Math.max(1, this.listH / ROW_HEIGHT);

        Button downloadsButton = Button.builder(
                        Component.translatable("screen.smartlootsort.picker_downloads"),
                        button -> this.goTo(PresetManager.exportsDirectory()))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.picker_downloads")))
                .bounds(this.innerX, navY, navW, navH)
                .build();
        Button presetsButton = Button.builder(
                        Component.translatable("screen.smartlootsort.picker_presets"),
                        button -> this.goTo(PresetManager.presetsDirectory()))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.picker_presets")))
                .bounds(this.innerX + (navW + navGap), navY, navW, navH)
                .build();
        Button gameButton = Button.builder(
                        Component.translatable("screen.smartlootsort.picker_game"),
                        button -> this.goTo(PresetManager.gameDirectory()))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.picker_game")))
                .bounds(this.innerX + (navW + navGap) * 2, navY, navW, navH)
                .build();
        this.upButton = Button.builder(
                        Component.translatable("screen.smartlootsort.picker_up"),
                        button -> this.goUp())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.picker_up")))
                .bounds(this.innerX + (navW + navGap) * 3, navY, navW, navH)
                .build();
        this.upButton.active = this.directory.getParent() != null;
        this.addRenderableWidget(downloadsButton);
        this.addRenderableWidget(presetsButton);
        this.addRenderableWidget(gameButton);
        this.addRenderableWidget(this.upButton);

        int footerW = Math.max(40, (this.innerW - 4) / 2);
        this.importButton = Button.builder(
                        Component.translatable("screen.smartlootsort.picker_import"),
                        button -> this.importSelected())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.picker_import")))
                .bounds(this.innerX, this.footerY, footerW, this.footerH)
                .build();
        Button cancelButton = Button.builder(
                        Component.translatable("screen.smartlootsort.picker_cancel"),
                        button -> this.cancel())
                .bounds(this.innerX + this.innerW - footerW, this.footerY, footerW, this.footerH)
                .build();
        this.addRenderableWidget(this.importButton);
        this.addRenderableWidget(cancelButton);

        this.refreshEntries();
        this.clampScroll();
        this.updateImportButton();
    }

    private void goTo(Path target) {
        Path normalized = target.toAbsolutePath().normalize();
        try {
            Files.createDirectories(normalized);
        } catch (IOException | RuntimeException e) {
            // The listing below reports a missing or unreadable folder.
        }
        if (!Files.isDirectory(normalized)) {
            this.loadError = Component.translatable("screen.smartlootsort.picker_read_error").getString();
            return;
        }
        this.directory = normalized;
        this.selectedFile = null;
        this.scrollRow = 0;
        if (this.upButton != null) {
            this.upButton.active = normalized.getParent() != null;
        }
        this.refreshEntries();
        this.clampScroll();
        this.updateImportButton();
    }

    private void goUp() {
        Path parentDirectory = this.directory.getParent();
        if (parentDirectory != null) {
            this.goTo(parentDirectory);
        }
    }

    private void refreshEntries() {
        this.entries.clear();
        try {
            this.entries.addAll(PresetManager.listJsonDirectory(this.directory));
            this.loadError = "";
        } catch (IOException | RuntimeException e) {
            this.loadError = Component.translatable("screen.smartlootsort.picker_read_error").getString();
        }
    }

    private void clampScroll() {
        int maxScroll = Math.max(0, this.entries.size() - this.visibleRows);
        this.scrollRow = Math.max(0, Math.min(this.scrollRow, maxScroll));
    }

    private void updateImportButton() {
        if (this.importButton != null) {
            this.importButton.active = this.selectedFile != null;
        }
    }

    private void moveSelection(int delta) {
        if (this.entries.isEmpty()) {
            return;
        }
        int current = this.selectedFile == null ? -1 : this.entries.indexOf(this.selectedFile);
        int start = current >= 0 ? current : (delta > 0 ? this.scrollRow - 1 : this.scrollRow + this.visibleRows);
        for (int i = start + delta; i >= 0 && i < this.entries.size(); i += delta) {
            Path entry = this.entries.get(i);
            if (Files.isDirectory(entry)) {
                continue;
            }
            this.selectedFile = entry;
            if (i < this.scrollRow) {
                this.scrollRow = i;
            } else if (i >= this.scrollRow + this.visibleRows) {
                this.scrollRow = i - this.visibleRows + 1;
            }
            this.clampScroll();
            this.updateImportButton();
            return;
        }
    }

    private void importSelected() {
        Path file = this.selectedFile;
        if (file == null) {
            return;
        }
        Minecraft.getInstance().setScreen(this.parent);
        this.parent.finishImportFromFile(file);
    }

    private void cancel() {
        Minecraft.getInstance().setScreen(this.parent);
        this.parent.finishImportFromFile(null);
    }

    @Override
    public void onClose() {
        this.cancel();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && mouseX >= this.listX && mouseX < this.listX + this.listW
                && mouseY >= this.listY && mouseY < this.listY + this.listH) {
            int row = (int) ((mouseY - this.listY) / ROW_HEIGHT);
            int index = this.scrollRow + row;
            if (row >= 0 && row < this.visibleRows && index >= 0 && index < this.entries.size()) {
                Path entry = this.entries.get(index);
                if (Files.isDirectory(entry)) {
                    this.goTo(entry);
                } else {
                    this.selectedFile = entry;
                    this.updateImportButton();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.entries.size() > this.visibleRows && mouseX >= this.listX
                && mouseX < this.listX + this.listW && mouseY >= this.listY
                && mouseY < this.listY + this.listH) {
            if (scrollY != 0.0) {
                this.scrollRow -= (int) Math.signum(scrollY);
                this.clampScroll();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
            this.moveSelection(keyCode == GLFW.GLFW_KEY_DOWN ? 1 : -1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.selectedFile != null) {
                this.importSelected();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.fill(0, 0, this.width, this.height, 0x99000000);
        drawPanel(guiGraphics, this.panelX, this.panelY, this.panelW, this.panelH);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, this.titleY, 0xFFFFFFFF);
        guiGraphics.drawString(this.font, this.compactPath(this.directory.toString(), this.innerW),
                this.innerX, this.pathY, TEXT_MUTED, false);

        guiGraphics.fill(this.listX, this.listY, this.listX + this.listW, this.listY + this.listH,
                0x5510141C);
        drawBorder(guiGraphics, this.listX, this.listY, this.listX + this.listW,
                this.listY + this.listH, 0xFF2A3342);

        if (!this.loadError.isEmpty()) {
            guiGraphics.drawCenteredString(this.font, this.loadError,
                    this.listX + this.listW / 2, this.listY + (this.listH - 9) / 2, TEXT_ERROR);
        } else if (this.entries.isEmpty()) {
            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("screen.smartlootsort.picker_empty"),
                    this.listX + this.listW / 2, this.listY + (this.listH - 9) / 2, TEXT_DIM);
        } else {
            boolean scrollable = this.entries.size() > this.visibleRows;
            int contentRight = this.listX + this.listW - (scrollable ? 6 : 0);
            int textWidth = Math.max(20, contentRight - this.listX - 10);
            boolean overList = mouseX >= this.listX && mouseX < this.listX + this.listW
                    && mouseY >= this.listY && mouseY < this.listY + this.listH;
            int hoveredRow = overList ? (int) ((mouseY - this.listY) / ROW_HEIGHT) : -1;
            for (int row = 0; row < this.visibleRows; row++) {
                int index = this.scrollRow + row;
                if (index >= this.entries.size()) {
                    break;
                }
                Path entry = this.entries.get(index);
                int rowY = this.listY + row * ROW_HEIGHT;
                boolean isDirectory = Files.isDirectory(entry);
                boolean selected = !isDirectory && entry.equals(this.selectedFile);
                boolean hovered = row == hoveredRow;
                if (selected) {
                    guiGraphics.fill(this.listX + 1, rowY + 1, contentRight, rowY + ROW_HEIGHT,
                            0x553A4A66);
                } else if (hovered) {
                    guiGraphics.fill(this.listX + 1, rowY + 1, contentRight, rowY + ROW_HEIGHT,
                            0x22FFFFFF);
                }
                if (selected) {
                    drawBorder(guiGraphics, this.listX, rowY, contentRight, rowY + ROW_HEIGHT, ACCENT);
                }
                String name = entry.getFileName().toString();
                if (isDirectory) {
                    name = name + "/";
                }
                int color = isDirectory ? TEXT_FOLDER : (selected ? 0xFFFFFFFF : TEXT_FILE);
                guiGraphics.drawString(this.font, this.ellipsize(name, textWidth),
                        this.listX + 5, rowY + (ROW_HEIGHT - 8) / 2, color, false);
            }
            if (scrollable) {
                int barX = this.listX + this.listW - 4;
                guiGraphics.fill(barX, this.listY + 1, barX + 2, this.listY + this.listH - 1,
                        0x55000000);
                int thumbH = Math.max(10, (this.listH - 2) * this.visibleRows / this.entries.size());
                int maxScroll = this.entries.size() - this.visibleRows;
                int thumbY = this.listY + 1 + (maxScroll <= 0 ? 0
                        : (this.listH - 2 - thumbH) * this.scrollRow / maxScroll);
                guiGraphics.fill(barX, thumbY, barX + 2, thumbY + thumbH, 0xFF5A6A82);
            }
        }

        if (this.loadError.isEmpty()) {
            if (this.selectedFile != null) {
                String name = this.ellipsize(this.selectedFile.getFileName().toString(),
                        Math.max(40, this.innerW - 40));
                guiGraphics.drawCenteredString(this.font,
                        Component.translatable("screen.smartlootsort.picker_selected", name),
                        this.width / 2, this.statusY, TEXT_MUTED);
            } else {
                guiGraphics.drawCenteredString(this.font,
                        Component.translatable("screen.smartlootsort.picker_select_hint"),
                        this.width / 2, this.statusY, TEXT_DIM);
            }
        }
    }

    private String compactPath(String full, int maxWidth) {
        if (this.font.width(full) <= maxWidth) {
            return full;
        }
        String prefix = "...";
        int budget = Math.max(0, maxWidth - this.font.width(prefix));
        String tail = full;
        while (!tail.isEmpty() && this.font.width(tail) > budget) {
            tail = tail.substring(1);
        }
        return prefix + tail;
    }

    private String ellipsize(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String suffix = "...";
        int budget = Math.max(0, maxWidth - this.font.width(suffix));
        return this.font.plainSubstrByWidth(text, budget) + suffix;
    }

    private static void drawPanel(GuiGraphics guiGraphics, int x, int y, int width, int height) {
        int right = x + width;
        int bottom = y + height;
        guiGraphics.fill(x + 2, y + 2, right + 2, bottom + 2, PANEL_SHADOW);
        guiGraphics.fill(x, y, right, bottom, PANEL_BORDER);
        guiGraphics.fill(x + 1, y + 1, right - 1, bottom - 1, PANEL_BACKGROUND);
        guiGraphics.fill(x + 1, y + 1, right - 1, y + 2, PANEL_BEVEL);
        guiGraphics.fill(x + 1, y + 1, x + 2, bottom - 1, PANEL_BEVEL);
    }

    private static void drawBorder(GuiGraphics guiGraphics, int left, int top, int right, int bottom,
            int color) {
        guiGraphics.fill(left, top, right, top + 1, color);
        guiGraphics.fill(left, bottom - 1, right, bottom, color);
        guiGraphics.fill(left, top, left + 1, bottom, color);
        guiGraphics.fill(right - 1, top, right, bottom, color);
    }
}
