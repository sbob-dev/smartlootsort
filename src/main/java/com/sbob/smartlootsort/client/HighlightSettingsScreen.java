package com.sbob.smartlootsort.client;

import com.sbob.smartlootsort.SmartLootSortMod;
import com.sbob.smartlootsort.SortMode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Client-only settings screen for rarity highlights, block effects, particle areas,
 * sorting options, slot locks, performance limits and JSON presets.
 */
public final class HighlightSettingsScreen extends Screen {
    private static final int PANEL_BORDER = 0xFF3E4A5C;
    private static final int PANEL_BACKGROUND = 0xE610141C;
    private static final int PANEL_BEVEL = 0xFF5A5A70;
    private static final int PANEL_SHADOW = 0x55000000;
    private static final int ACCENT = 0xFFFFD166;
    private static final int TEXT_SECTION = 0xFFB8C6DA;
    private static final int TEXT_MUTED = 0xFF9AA6B8;
    private static final int TEXT_DIM = 0xFF6F7B8C;
    private static final int TEXT_OK = 0xFF7CFC8A;
    private static final int TEXT_ERROR = 0xFFFF6B6B;
    private static final int SLOT = 18;
    private static final int RARITY_GAP = 2;
    private static final int PRESET_STATUS_LINES = 3;
    private static final long PRESET_EXPORT_FEEDBACK_MS = 15000L;
    private static final int[] PALETTE = {
            0xFFFFFF, 0xC8C8C8, 0xFF5555, 0xFF8800, 0xFFD700, 0xFFFF55,
            0x55FF55, 0x00AAFF, 0x5555FF, 0xAA00FF, 0xFF55FF, 0xFF3366
    };

    private final List<Target> allItems = new ArrayList<>();
    private final List<Target> allBlocks = new ArrayList<>();
    private final List<Target> visibleTargets = new ArrayList<>();
    private final Map<HighlightRarity, Button> rarityButtons = new EnumMap<>(HighlightRarity.class);
    private final Map<Section, Button> sectionButtons = new EnumMap<>(Section.class);
    private final Map<ParticleArea, Button> areaTabButtons = new EnumMap<>(ParticleArea.class);
    private final List<PresetManager.PresetDescriptor> presets = new ArrayList<>();

    private Section section = Section.ITEMS;
    private ParticleArea selectedArea = ParticleArea.INVENTORY;
    private Tab tab = Tab.ALL;
    private String searchText = "";
    private int scrollRow;
    @Nullable
    private Target selectedTarget;
    private HighlightEntry draft = HighlightEntry.inactive(
            ResourceLocation.fromNamespaceAndPath("smartlootsort", "empty"));
    private boolean updatingWidgets;

    private Component feedback = Component.empty();
    private String feedbackDetail = "";
    private int feedbackColor = TEXT_OK;
    private long feedbackUntil;

    // Editor widgets.
    private Button tabAllButton;
    private Button tabConfiguredButton;
    private EditBox searchBox;
    private RGBSlider redSlider;
    private RGBSlider greenSlider;
    private RGBSlider blueSlider;
    private EditBox hexBox;
    private EditBox priorityBox;
    private Button particleButton;
    private Button styleButton;
    private Button patternButton;
    private Button beamButton;
    private OptionSlider beamHeightSlider;
    private Button soundButton;
    private Button soundTypeButton;
    private OptionSlider soundPitchSlider;
    private Button enableAllButton;
    private Button disableAllButton;
    private Button saveButton;
    private Button deleteButton;
    private Button globalHighlightButton;
    private Button globalParticlesButton;
    private Button globalCursorButton;
    private Button globalSoundButton;

    // Area page widgets.
    private Button areaHighlightButton;
    private Button areaParticlesButton;
    private OptionSlider areaCountSlider;

    // General page widgets.
    private Button masterModButton;
    private OptionSlider maxDistanceSlider;
    private OptionSlider maxItemsSlider;
    private OptionSlider maxBlocksSlider;
    private Button massItemsOnButton;
    private Button massItemsOffButton;
    private Button massBlocksOnButton;
    private Button massBlocksOffButton;

    // Sort page widgets.
    private Button sortModeButton;
    private Button clearLocksButton;

    // Preset page widgets.
    private EditBox presetNameBox;
    private Button presetSaveButton;
    private Button presetExportButton;
    private Button presetImportButton;
    private String presetName = "";
    private int presetScrollRow;

    // Shared page layout.
    private int topTabX;
    private int topTabY;
    private int topTabH;
    private int topTabGap;
    private int contentBottom;
    private int areaX;
    private int areaY;
    private int areaW;
    private int areaH;
    private int areaInnerX;
    private int areaInnerW;
    private int areaHeaderY;
    private boolean pageDense;

    // Area page layout.
    private int areaPageDescY;
    private int areaTabsY;
    private int areaTabH;
    private int areaTabW;
    private int areaTabsGap;
    private int areaDescriptionY;
    private int areaRowsY;
    private int areaRowH;
    private int areaRowGap;

    // Editor layout.
    private int leftX;
    private int leftY;
    private int leftW;
    private int leftH;
    private int rightX;
    private int rightY;
    private int rightW;
    private int rightH;
    private int tabsY;
    private int tabH;
    private int searchY;
    private int searchH;
    private int gridX;
    private int gridY;
    private int gridCols;
    private int gridRows;
    private int gridW;
    private int gridH;
    private int scrollX;
    private int scrollY;
    private int scrollW;
    private int scrollH;
    private int editorInnerX;
    private int editorInnerW;
    private int headerY;
    private int headerSize;
    private int rarityLabelY;
    private int rarityButtonsX;
    private int rarityButtonsY;
    private int rarityButtonW;
    private int rarityButtonH;
    private int rarityCols;
    private int colorSectionY;
    private int colorRowY;
    private int hexX;
    private int hexY;
    private int hexW;
    private int hexH;
    private int priorityLabelX;
    private int priorityBoxX;
    private int priorityBoxW;
    private int previewX;
    private int previewY;
    private int paletteX;
    private int paletteY;
    private int swatchSize;
    private int swatchGap;
    private int sliderX;
    private int sliderY;
    private int sliderW;
    private int sliderH;
    private int effectsLabelY;
    private int particleRowY;
    private int particleButtonW;
    private int particleButtonH;
    private int effectsGap;
    private int patternRowY;
    private int beamHeightY;
    private int beamSliderH;
    private int soundRowY;
    private int soundPitchY;
    private int actionsLabelY;
    private int toggleAllRowY;
    private int actionRowY;
    private boolean compactLayout;
    private int actionButtonW;
    private int actionButtonH;

    // General page layout.
    private int generalMasterY;
    private int generalMasterH;
    private int generalGlobalLabelY;
    private int generalGlobalY;
    private int generalGlobalH;
    private int generalGlobalGap;
    private int generalPerfLabelY;
    private int generalSlidersY;
    private int generalSliderH;
    private int generalSliderStep;
    private int generalMassLabelY;
    private int generalMassRow1Y;
    private int generalMassRow2Y;
    private int generalMassH;
    private int generalMassLabelW;
    private int generalNoteY;

    // Sort page layout.
    private int sortModeLabelY;
    private int sortModeY;
    private int sortModeH;
    private int sortModeDescY;
    private int sortRightClickY;
    private int sortLocksLabelY;
    private int sortLocksValueY;
    private int sortLockHintY;
    private int sortClearY;
    private int sortClearH;
    private int sortFeedbackY;

    // Preset page layout.
    private int presetSaveLabelY;
    private int presetInputY;
    private int presetInputH;
    private int presetListLabelY;
    private int presetListX;
    private int presetListY;
    private int presetListW;
    private int presetListH;
    private int presetRowH;
    private int presetVisibleRows;
    private int presetFooterY;
    private int presetFooterH;
    private int presetHintY;

    public HighlightSettingsScreen() {
        super(Component.translatable("screen.smartlootsort.title"));

        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) {
                continue;
            }
            ItemStack icon = new ItemStack(item);
            ResourceLocation id = HighlightSettings.itemId(item);
            allItems.add(new Target(Section.ITEMS, id, item, null, icon,
                    icon.getHoverName().getString().toLowerCase(Locale.ROOT),
                    id.toString().toLowerCase(Locale.ROOT)));
        }
        allItems.sort(Comparator.comparing(Target::searchName).thenComparing(Target::searchId));

        for (Block block : BuiltInRegistries.BLOCK) {
            Item item = block.asItem();
            if (item == Items.AIR) {
                continue;
            }
            ItemStack icon = new ItemStack(item);
            ResourceLocation id = HighlightSettings.blockId(block);
            allBlocks.add(new Target(Section.BLOCKS, id, null, block, icon,
                    icon.getHoverName().getString().toLowerCase(Locale.ROOT),
                    id.toString().toLowerCase(Locale.ROOT)));
        }
        allBlocks.sort(Comparator.comparing(Target::searchName).thenComparing(Target::searchId));

        this.selectInitialTarget();
    }

    private List<Target> allFor(Section which) {
        return which == Section.ITEMS ? this.allItems : this.allBlocks;
    }

    private void selectInitialTarget() {
        if (!this.section.editor()) {
            return;
        }
        List<Target> source = this.allFor(this.section);
        Set<ResourceLocation> configured = this.section == Section.ITEMS
                ? HighlightSettings.getConfiguredItemIds()
                : HighlightSettings.getConfiguredBlockIds();
        Target initial = null;
        for (Target target : source) {
            if (configured.contains(target.id())) {
                initial = target;
                break;
            }
        }
        if (initial == null && !source.isEmpty()) {
            initial = source.get(0);
        }
        this.selectedTarget = initial;
        this.draft = this.effectiveEntry(initial);
    }

    private HighlightEntry effectiveEntry(@Nullable Target target) {
        if (target == null) {
            return HighlightEntry.inactive(ResourceLocation.fromNamespaceAndPath("smartlootsort", "empty"));
        }
        if (target.section() == Section.ITEMS && target.item() != null) {
            return HighlightSettings.getEffectiveEntry(target.item());
        }
        HighlightEntry explicit = HighlightSettings.getBlockEntry(target.id());
        if (explicit != null) {
            return explicit;
        }
        return HighlightEntry.inactive(target.id());
    }

    @Nullable
    private HighlightEntry explicitEntry(Target target) {
        return target.section() == Section.ITEMS
                ? HighlightSettings.getEntry(target.id())
                : HighlightSettings.getBlockEntry(target.id());
    }

    @Nullable
    private HighlightEntry automaticEntry(Target target) {
        return target.section() == Section.ITEMS && target.item() != null
                ? HighlightSettings.getAutomaticEntry(target.item())
                : null;
    }

    @Override
    protected void init() {
        super.init();
        if (this.section.editor()
                && (this.selectedTarget == null || this.selectedTarget.section() != this.section)) {
            this.selectInitialTarget();
        }

        this.clearWidgetReferences();
        this.computeLayout();
        this.initSectionTabs();
        switch (this.section) {
            case ITEMS, BLOCKS -> {
                this.rebuildVisibleTargets();
                this.initTargetWidgets();
                this.refreshAllEditorWidgets();
            }
            case AREAS -> {
                this.initAreaTabWidgets();
                this.initAreaWidgets();
            }
            case GENERAL -> this.initGeneralWidgets();
            case SORT -> this.initSortWidgets();
            case PRESETS -> this.initPresetWidgets();
        }
    }

    private void clearWidgetReferences() {
        this.tabAllButton = null;
        this.tabConfiguredButton = null;
        this.searchBox = null;
        this.redSlider = null;
        this.greenSlider = null;
        this.blueSlider = null;
        this.hexBox = null;
        this.priorityBox = null;
        this.particleButton = null;
        this.styleButton = null;
        this.patternButton = null;
        this.beamButton = null;
        this.beamHeightSlider = null;
        this.soundButton = null;
        this.soundTypeButton = null;
        this.soundPitchSlider = null;
        this.enableAllButton = null;
        this.disableAllButton = null;
        this.saveButton = null;
        this.deleteButton = null;
        this.globalHighlightButton = null;
        this.globalParticlesButton = null;
        this.globalCursorButton = null;
        this.globalSoundButton = null;
        this.areaHighlightButton = null;
        this.areaParticlesButton = null;
        this.areaCountSlider = null;
        this.masterModButton = null;
        this.maxDistanceSlider = null;
        this.maxItemsSlider = null;
        this.maxBlocksSlider = null;
        this.massItemsOnButton = null;
        this.massItemsOffButton = null;
        this.massBlocksOnButton = null;
        this.massBlocksOffButton = null;
        this.sortModeButton = null;
        this.clearLocksButton = null;
        this.presetNameBox = null;
        this.presetSaveButton = null;
        this.presetExportButton = null;
        this.presetImportButton = null;
        this.rarityButtons.clear();
        this.sectionButtons.clear();
        this.areaTabButtons.clear();
    }

    private void initSectionTabs() {
        Section[] sections = Section.values();
        int count = sections.length;
        int usable = Math.max(240, this.width - this.topTabX * 2 - this.topTabGap * (count - 1));
        int tabW = Math.max(44, Math.min(112, usable / count));
        int totalW = tabW * count + this.topTabGap * (count - 1);
        int startX = Math.max(this.topTabX, (this.width - totalW) / 2);
        boolean shortLabels = tabW < 68;
        for (int i = 0; i < count; i++) {
            Section value = sections[i];
            Component label = shortLabels && value == Section.SORT
                    ? Component.translatable("screen.smartlootsort.tab_sort_short")
                    : value.displayName();
            Button button = Button.builder(label, pressed -> this.setSection(value))
                    .bounds(startX + i * (tabW + this.topTabGap), this.topTabY, tabW, this.topTabH)
                    .build();
            this.sectionButtons.put(value, button);
            this.addRenderableWidget(button);
        }
    }

    // ------------------------------------------------------------------
    // Editor widgets
    // ------------------------------------------------------------------

    private void initTargetWidgets() {
        int innerLeftX = this.leftX + 5;
        int innerLeftW = Math.max(60, this.leftW - 10);
        int tabGap = 3;
        int tabW = Math.max(30, (innerLeftW - tabGap) / 2);

        this.tabAllButton = Button.builder(this.tabLabel(Tab.ALL), button -> this.setTab(Tab.ALL))
                .tooltip(Tooltip.create(Component.translatable(this.section == Section.BLOCKS
                        ? "tooltip.smartlootsort.tab_all_blocks"
                        : "tooltip.smartlootsort.tab_all")))
                .bounds(innerLeftX, this.tabsY, tabW, this.tabH)
                .build();
        this.tabConfiguredButton = Button.builder(this.tabLabel(Tab.CONFIGURED),
                        button -> this.setTab(Tab.CONFIGURED))
                .tooltip(Tooltip.create(Component.translatable(this.section == Section.BLOCKS
                        ? "tooltip.smartlootsort.tab_configured_blocks"
                        : "tooltip.smartlootsort.tab_configured")))
                .bounds(innerLeftX + tabW + tabGap, this.tabsY, innerLeftW - tabW - tabGap, this.tabH)
                .build();
        this.addRenderableWidget(this.tabAllButton);
        this.addRenderableWidget(this.tabConfiguredButton);

        Component searchHint = Component.translatable(this.section == Section.BLOCKS
                ? "screen.smartlootsort.search_blocks"
                : "screen.smartlootsort.search");
        this.searchBox = new EditBox(this.font, innerLeftX, this.searchY, innerLeftW, this.searchH, searchHint);
        this.searchBox.setHint(searchHint);
        this.searchBox.setMaxLength(48);
        this.searchBox.setValue(this.searchText);
        this.searchBox.setResponder(text -> {
            if (!this.updatingWidgets) {
                this.searchText = text;
                this.scrollRow = 0;
                this.rebuildVisibleTargets();
            }
        });
        this.addRenderableWidget(this.searchBox);

        this.rarityButtons.clear();
        HighlightRarity[] rarities = HighlightRarity.values();
        for (int i = 0; i < rarities.length; i++) {
            HighlightRarity rarity = rarities[i];
            int col = i % this.rarityCols;
            int row = i / this.rarityCols;
            int x = this.rarityButtonsX + col * (this.rarityButtonW + RARITY_GAP);
            int y = this.rarityButtonsY + row * (this.rarityButtonH + RARITY_GAP);
            Button button = Button.builder(rarity.displayName(), pressed -> this.chooseRarity(rarity))
                    .bounds(x, y, this.rarityButtonW, this.rarityButtonH)
                    .build();
            this.rarityButtons.put(rarity, button);
            this.addRenderableWidget(button);
        }

        this.hexBox = new EditBox(this.font, this.hexX, this.hexY, this.hexW, this.hexH,
                Component.translatable("screen.smartlootsort.hex"));
        this.hexBox.setHint(Component.translatable("screen.smartlootsort.hex"));
        this.hexBox.setMaxLength(7);
        this.hexBox.setFilter(value -> value.matches("#?[0-9a-fA-F]{0,6}"));
        this.hexBox.setResponder(this::onHexChanged);
        this.addRenderableWidget(this.hexBox);

        this.priorityBox = new EditBox(this.font, this.priorityBoxX, this.hexY, this.priorityBoxW, this.hexH,
                Component.translatable("screen.smartlootsort.priority"));
        this.priorityBox.setMaxLength(3);
        this.priorityBox.setFilter(value -> value.matches("[0-9]{0,3}"));
        this.priorityBox.setResponder(this::onPriorityChanged);
        this.addRenderableWidget(this.priorityBox);

        this.redSlider = new RGBSlider(this.sliderX, this.sliderY, this.sliderW, this.sliderH, "R",
                (this.draft.getColor() >> 16) & 0xFF, value -> this.onSliderChanged(0, value));
        this.greenSlider = new RGBSlider(this.sliderX, this.sliderY + this.sliderH + 1, this.sliderW,
                this.sliderH, "G", (this.draft.getColor() >> 8) & 0xFF, value -> this.onSliderChanged(1, value));
        this.blueSlider = new RGBSlider(this.sliderX, this.sliderY + (this.sliderH + 1) * 2, this.sliderW,
                this.sliderH, "B", this.draft.getColor() & 0xFF, value -> this.onSliderChanged(2, value));
        this.addRenderableWidget(this.redSlider);
        this.addRenderableWidget(this.greenSlider);
        this.addRenderableWidget(this.blueSlider);

        int effectGap = this.effectsGap;
        int soundButtonX = this.compactLayout ? this.editorInnerX + this.particleButtonW + effectGap : this.editorInnerX;
        int soundButtonY = this.compactLayout ? this.beamHeightY : this.soundRowY;
        int patternX = this.compactLayout
                ? this.editorInnerX
                : this.editorInnerX + (this.particleButtonW + effectGap) * 2;
        int patternY = this.compactLayout ? this.patternRowY : this.particleRowY;
        int beamButtonX = this.compactLayout ? this.editorInnerX + this.particleButtonW + effectGap : this.editorInnerX;
        int beamButtonY = this.compactLayout ? this.patternRowY : this.beamHeightY;
        int beamSliderX = this.compactLayout ? this.editorInnerX : this.editorInnerX + this.particleButtonW + effectGap;
        int beamSliderW = this.compactLayout
                ? this.particleButtonW
                : Math.max(40, this.editorInnerW - this.particleButtonW - effectGap);
        int soundTypeX = this.compactLayout ? this.editorInnerX : this.editorInnerX + this.particleButtonW + effectGap;
        int pitchX = this.compactLayout
                ? this.editorInnerX + this.particleButtonW + effectGap
                : this.editorInnerX + (this.particleButtonW + effectGap) * 2;

        this.particleButton = Button.builder(Component.empty(), button -> this.cycleParticleOverride())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.particles_toggle")))
                .bounds(this.editorInnerX, this.particleRowY, this.particleButtonW, this.particleButtonH)
                .build();
        this.styleButton = Button.builder(Component.empty(), button -> this.cycleParticleStyle())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.style_toggle")))
                .bounds(this.editorInnerX + this.particleButtonW + effectGap, this.particleRowY,
                        this.particleButtonW, this.particleButtonH)
                .build();
        this.addRenderableWidget(this.particleButton);
        this.addRenderableWidget(this.styleButton);

        this.patternButton = Button.builder(Component.empty(), button -> this.cycleParticlePattern())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.pattern_toggle")))
                .bounds(patternX, patternY, this.particleButtonW, this.particleButtonH)
                .build();
        this.beamButton = Button.builder(Component.empty(), button -> this.toggleLootBeam())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.beam_toggle")))
                .bounds(beamButtonX, beamButtonY, this.particleButtonW, this.particleButtonH)
                .build();
        this.addRenderableWidget(this.patternButton);
        this.addRenderableWidget(this.beamButton);

        this.beamHeightSlider = new OptionSlider(beamSliderX, this.beamHeightY,
                beamSliderW, this.beamSliderH,
                10, 50, Math.round(this.draft.getBeamHeight() * 10.0F),
                value -> Component.translatable(this.compactLayout
                        ? "screen.smartlootsort.beam_height_short"
                        : "screen.smartlootsort.beam_height", value / 10.0F),
                this::onBeamHeightChanged);
        this.beamHeightSlider.setTooltip(Tooltip.create(
                Component.translatable("tooltip.smartlootsort.beam_height")));
        this.addRenderableWidget(this.beamHeightSlider);

        this.soundButton = Button.builder(Component.empty(), button -> this.toggleLootSound())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.sound_toggle")))
                .bounds(soundButtonX, soundButtonY, this.particleButtonW, this.particleButtonH)
                .build();
        this.soundTypeButton = Button.builder(Component.empty(), button -> this.cycleLootSoundType())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.sound_type_toggle")))
                .bounds(soundTypeX, this.soundRowY, this.particleButtonW, this.particleButtonH)
                .build();
        this.addRenderableWidget(this.soundButton);
        this.addRenderableWidget(this.soundTypeButton);

        this.soundPitchSlider = new OptionSlider(pitchX, this.soundPitchY,
                this.particleButtonW, this.beamSliderH,
                50, 200, Math.round(this.draft.getLootSoundPitch() * 100.0F),
                value -> Component.translatable(this.compactLayout
                        ? "screen.smartlootsort.sound_pitch_short"
                        : "screen.smartlootsort.sound_pitch", value / 100.0F),
                this::onSoundPitchChanged);
        this.soundPitchSlider.setTooltip(Tooltip.create(
                Component.translatable("tooltip.smartlootsort.sound_pitch")));
        this.addRenderableWidget(this.soundPitchSlider);

        this.enableAllButton = Button.builder(
                        Component.translatable("screen.smartlootsort.enable_all"),
                        button -> this.setDraftAllEffects(true))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.enable_all")))
                .bounds(this.editorInnerX, this.toggleAllRowY, this.actionButtonW, this.actionButtonH)
                .build();
        this.disableAllButton = Button.builder(
                        Component.translatable("screen.smartlootsort.disable_all"),
                        button -> this.setDraftAllEffects(false))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.disable_all")))
                .bounds(this.editorInnerX + this.actionButtonW + 4, this.toggleAllRowY,
                        this.actionButtonW, this.actionButtonH)
                .build();
        this.addRenderableWidget(this.enableAllButton);
        this.addRenderableWidget(this.disableAllButton);

        this.saveButton = Button.builder(Component.translatable("screen.smartlootsort.save"),
                        button -> this.saveDraft())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.save")))
                .bounds(this.editorInnerX, this.actionRowY, this.actionButtonW, this.actionButtonH)
                .build();
        this.deleteButton = Button.builder(Component.translatable("screen.smartlootsort.delete"),
                        button -> this.deleteDraft())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.delete")))
                .bounds(this.editorInnerX + this.actionButtonW + 4, this.actionRowY,
                        this.actionButtonW, this.actionButtonH)
                .build();
        this.addRenderableWidget(this.saveButton);
        this.addRenderableWidget(this.deleteButton);
    }

    // ------------------------------------------------------------------
    // Footer widgets and area tabs
    // ------------------------------------------------------------------

    private void initGlobalButtons() {
        int gap = this.generalGlobalGap;
        int halfW = Math.max(40, (this.areaInnerW - gap) / 2);
        int row2Y = this.generalGlobalY + this.generalGlobalH + gap;
        this.globalHighlightButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleHighlight();
                    this.updateGlobalButtons();
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.global_highlight")))
                .bounds(this.areaInnerX, this.generalGlobalY, halfW, this.generalGlobalH)
                .build();
        this.globalParticlesButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleParticles();
                    this.updateGlobalButtons();
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.global_particles")))
                .bounds(this.areaInnerX + halfW + gap, this.generalGlobalY, halfW, this.generalGlobalH)
                .build();
        this.globalCursorButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleCursorTrail();
                    this.updateGlobalButtons();
                    this.updateAreaWidgets();
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.cursor_trail")))
                .bounds(this.areaInnerX, row2Y, halfW, this.generalGlobalH)
                .build();
        this.globalSoundButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleSound();
                    this.updateGlobalButtons();
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.global_sounds")))
                .bounds(this.areaInnerX + halfW + gap, row2Y, halfW, this.generalGlobalH)
                .build();
        this.addRenderableWidget(this.globalHighlightButton);
        this.addRenderableWidget(this.globalParticlesButton);
        this.addRenderableWidget(this.globalCursorButton);
        this.addRenderableWidget(this.globalSoundButton);
        this.updateGlobalButtons();
    }

    private void initAreaTabWidgets() {
        ParticleArea[] areas = {ParticleArea.INVENTORY, ParticleArea.HOTBAR, ParticleArea.CHEST,
                ParticleArea.HAND, ParticleArea.CURSOR};
        boolean shortLabels = this.areaTabW < 64;
        for (int i = 0; i < areas.length; i++) {
            ParticleArea area = areas[i];
            Component label = Component.translatable(this.areaLabelKey(area, shortLabels));
            Button button = Button.builder(label, pressed -> this.setSelectedArea(area))
                    .tooltip(Tooltip.create(Component.translatable(this.areaTitleKey(area))))
                    .bounds(this.areaInnerX + i * (this.areaTabW + this.areaTabsGap),
                            this.areaTabsY, this.areaTabW, this.areaTabH)
                    .build();
            this.areaTabButtons.put(area, button);
            this.addRenderableWidget(button);
        }
    }

    private String areaTitleKey(ParticleArea area) {
        return "screen.smartlootsort.section." + area.key();
    }

    private String areaLabelKey(ParticleArea area, boolean shortLabel) {
        if (shortLabel && area == ParticleArea.INVENTORY) {
            return "screen.smartlootsort.section.inventory_short";
        }
        return this.areaTitleKey(area);
    }

    private void setSelectedArea(ParticleArea area) {
        if (this.selectedArea == area) {
            return;
        }
        this.selectedArea = area;
        this.feedback = Component.empty();
        this.feedbackDetail = "";
        this.feedbackUntil = 0L;
        this.rebuildWidgets();
    }

    private void initAreaWidgets() {
        ParticleArea area = this.selectedArea;
        int rowStep = this.areaRowH + this.areaRowGap;
        int y = this.areaRowsY;
        int buttonW = this.areaInnerW;
        int buttonX = this.areaInnerX;
        int rows = 0;

        if (area.hasSlotHighlight()) {
            this.areaHighlightButton = Button.builder(Component.empty(), button -> {
                        HighlightSettings.toggleAreaHighlight(area);
                        this.updateAreaWidgets();
                    })
                    .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.area_highlight")))
                    .bounds(buttonX, y, buttonW, this.areaRowH)
                    .build();
            this.addRenderableWidget(this.areaHighlightButton);
            y += rowStep;
            rows++;
        }

        this.areaParticlesButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleAreaParticles(area);
                    this.updateAreaWidgets();
                    this.updateGlobalButtons();
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.area_particles")))
                .bounds(buttonX, y, buttonW, this.areaRowH)
                .build();
        this.addRenderableWidget(this.areaParticlesButton);
        y += rowStep;
        rows++;

        this.areaCountSlider = new OptionSlider(this.areaInnerX, y, this.areaInnerW, this.areaRowH,
                0, HighlightSettings.MAX_AREA_PARTICLE_COUNT,
                HighlightSettings.getAreaParticleCount(area),
                value -> value == 0
                        ? Component.translatable("screen.smartlootsort.area_count_auto")
                        : Component.translatable("screen.smartlootsort.area_count", value),
                value -> HighlightSettings.setAreaParticleCount(area, value));
        this.areaCountSlider.setTooltip(Tooltip.create(
                Component.translatable("tooltip.smartlootsort.area_count")));
        this.addRenderableWidget(this.areaCountSlider);
        this.updateAreaWidgets();
    }

    private void updateAreaWidgets() {
        ParticleArea area = this.selectedArea;
        if (this.areaHighlightButton != null) {
            this.areaHighlightButton.setMessage(Component.translatable(
                    HighlightSettings.isAreaHighlightEnabled(area)
                            ? "screen.smartlootsort.highlight_enabled"
                            : "screen.smartlootsort.highlight_disabled"));
        }
        if (this.areaParticlesButton != null) {
            String key;
            if (area == ParticleArea.CURSOR) {
                key = HighlightSettings.isAreaParticlesEnabled(area)
                        ? "screen.smartlootsort.cursor_particles_on"
                        : "screen.smartlootsort.cursor_particles_off";
            } else {
                key = HighlightSettings.isAreaParticlesEnabled(area)
                        ? "screen.smartlootsort.global_particles_on"
                        : "screen.smartlootsort.global_particles_off";
            }
            this.areaParticlesButton.setMessage(Component.translatable(key));
        }
    }

    // ------------------------------------------------------------------
    // General page widgets
    // ------------------------------------------------------------------

    private void initGeneralWidgets() {
        int x = this.areaInnerX;
        int w = this.areaInnerW;

        this.masterModButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleModEnabled();
                    this.updateGeneralWidgets();
                    this.setFeedback(Component.translatable(HighlightSettings.isModEnabled()
                            ? "message.smartlootsort.mod_on"
                            : "message.smartlootsort.mod_off"), TEXT_OK);
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.master")))
                .bounds(x, this.generalMasterY, w, this.generalMasterH)
                .build();
        this.addRenderableWidget(this.masterModButton);

        this.initGlobalButtons();

        this.maxDistanceSlider = new OptionSlider(x, this.generalSlidersY, w, this.generalSliderH,
                HighlightSettings.MIN_EFFECT_DISTANCE, HighlightSettings.MAX_EFFECT_DISTANCE,
                HighlightSettings.getMaxEffectDistance(),
                value -> Component.translatable("screen.smartlootsort.max_distance", value),
                HighlightSettings::setMaxEffectDistance);
        this.maxDistanceSlider.setTooltip(Tooltip.create(
                Component.translatable("tooltip.smartlootsort.max_distance")));
        this.maxItemsSlider = new OptionSlider(x, this.generalSlidersY + this.generalSliderStep, w,
                this.generalSliderH,
                HighlightSettings.MIN_ACTIVE_ITEMS, HighlightSettings.MAX_ACTIVE_ITEMS,
                HighlightSettings.getMaxActiveItems(),
                value -> Component.translatable("screen.smartlootsort.max_items", value),
                HighlightSettings::setMaxActiveItems);
        this.maxItemsSlider.setTooltip(Tooltip.create(
                Component.translatable("tooltip.smartlootsort.max_items")));
        this.maxBlocksSlider = new OptionSlider(x, this.generalSlidersY + this.generalSliderStep * 2, w,
                this.generalSliderH,
                HighlightSettings.MIN_ACTIVE_BLOCKS, HighlightSettings.MAX_ACTIVE_BLOCKS,
                HighlightSettings.getMaxActiveBlocks(),
                value -> Component.translatable("screen.smartlootsort.max_blocks", value),
                HighlightSettings::setMaxActiveBlocks);
        this.maxBlocksSlider.setTooltip(Tooltip.create(
                Component.translatable("tooltip.smartlootsort.max_blocks")));
        this.addRenderableWidget(this.maxDistanceSlider);
        this.addRenderableWidget(this.maxItemsSlider);
        this.addRenderableWidget(this.maxBlocksSlider);

        String itemsLabel = Component.translatable("screen.smartlootsort.mass_items_label").getString();
        String blocksLabel = Component.translatable("screen.smartlootsort.mass_blocks_label").getString();
        this.generalMassLabelW = Math.max(this.font.width(itemsLabel), this.font.width(blocksLabel)) + 6;
        int buttonsX = x + this.generalMassLabelW;
        int buttonsW = Math.max(40, w - this.generalMassLabelW);
        int halfW = Math.max(30, (buttonsW - 4) / 2);
        this.massItemsOnButton = Button.builder(
                        Component.translatable("screen.smartlootsort.enable_all"),
                        button -> this.applyMassToggle(true, true))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.mass_items_on")))
                .bounds(buttonsX, this.generalMassRow1Y, halfW, this.generalMassH)
                .build();
        this.massItemsOffButton = Button.builder(
                        Component.translatable("screen.smartlootsort.disable_all"),
                        button -> this.applyMassToggle(false, true))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.mass_items_off")))
                .bounds(buttonsX + buttonsW - halfW, this.generalMassRow1Y, halfW, this.generalMassH)
                .build();
        this.massBlocksOnButton = Button.builder(
                        Component.translatable("screen.smartlootsort.enable_all"),
                        button -> this.applyMassToggle(true, false))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.mass_blocks_on")))
                .bounds(buttonsX, this.generalMassRow2Y, halfW, this.generalMassH)
                .build();
        this.massBlocksOffButton = Button.builder(
                        Component.translatable("screen.smartlootsort.disable_all"),
                        button -> this.applyMassToggle(false, false))
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.mass_blocks_off")))
                .bounds(buttonsX + buttonsW - halfW, this.generalMassRow2Y, halfW, this.generalMassH)
                .build();
        this.addRenderableWidget(this.massItemsOnButton);
        this.addRenderableWidget(this.massItemsOffButton);
        this.addRenderableWidget(this.massBlocksOnButton);
        this.addRenderableWidget(this.massBlocksOffButton);
        this.updateGeneralWidgets();
    }

    private void applyMassToggle(boolean enabled, boolean items) {
        if (items) {
            HighlightSettings.setAllItemsEffectsEnabled(enabled);
        } else {
            HighlightSettings.setAllBlocksEffectsEnabled(enabled);
        }
        this.setFeedback(Component.translatable(items
                ? (enabled ? "screen.smartlootsort.mass_items_on_done" : "screen.smartlootsort.mass_items_off_done")
                : (enabled ? "screen.smartlootsort.mass_blocks_on_done" : "screen.smartlootsort.mass_blocks_off_done")), TEXT_OK);
    }

    private void updateGeneralWidgets() {
        if (this.masterModButton != null) {
            this.masterModButton.setMessage(Component.translatable(HighlightSettings.isModEnabled()
                    ? "screen.smartlootsort.mod_on"
                    : "screen.smartlootsort.mod_off"));
        }
    }

    // ------------------------------------------------------------------
    // Sort page widgets
    // ------------------------------------------------------------------

    private void initSortWidgets() {
        int x = this.areaInnerX;
        int w = this.areaInnerW;
        this.sortModeButton = Button.builder(Component.empty(), button -> {
                    HighlightSettings.toggleSortMode();
                    this.updateSortWidgets();
                    this.setFeedback(Component.translatable("message.smartlootsort.sort_mode",
                            Component.translatable(SortRequestSender.modeKey(HighlightSettings.getSortMode()))), TEXT_OK);
                })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.sort_mode")))
                .bounds(x, this.sortModeY, w, this.sortModeH)
                .build();
        int clearW = Math.min(230, w);
        this.clearLocksButton = Button.builder(
                        Component.translatable("screen.smartlootsort.clear_locks"),
                        button -> {
                            HighlightSettings.clearLockedSlots();
                            this.updateSortWidgets();
                            this.setFeedback(Component.translatable("screen.smartlootsort.locks_cleared"), TEXT_OK);
                        })
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.clear_locks")))
                .bounds(x + (w - clearW) / 2, this.sortClearY, clearW, this.sortClearH)
                .build();
        this.addRenderableWidget(this.sortModeButton);
        this.addRenderableWidget(this.clearLocksButton);
        this.updateSortWidgets();
    }

    private void updateSortWidgets() {
        if (this.sortModeButton != null) {
            this.sortModeButton.setMessage(Component.translatable("screen.smartlootsort.sort_mode_value",
                    Component.translatable(SortRequestSender.modeKey(HighlightSettings.getSortMode()))));
        }
        if (this.clearLocksButton != null) {
            this.clearLocksButton.active = !HighlightSettings.getLockedSlots().isEmpty();
        }
    }

    // ------------------------------------------------------------------
    // Preset page widgets
    // ------------------------------------------------------------------

    private void refreshPresetList() {
        this.presets.clear();
        this.presets.addAll(PresetManager.listPresets());
    }

    private void initPresetWidgets() {
        this.refreshPresetList();
        int x = this.areaInnerX;
        int w = this.areaInnerW;
        int saveW = this.pageDense ? 84 : 96;
        int nameW = Math.max(50, w - saveW - 4);
        this.presetNameBox = new EditBox(this.font, x, this.presetInputY, nameW, this.presetInputH,
                Component.translatable("screen.smartlootsort.preset_name"));
        this.presetNameBox.setMaxLength(PresetManager.MAX_NAME_LENGTH);
        this.presetNameBox.setHint(Component.translatable("screen.smartlootsort.preset_name"));
        this.presetNameBox.setValue(this.presetName);
        this.presetNameBox.setResponder(text -> {
            if (!this.updatingWidgets) {
                this.presetName = text;
            }
        });
        this.addRenderableWidget(this.presetNameBox);
        this.presetSaveButton = Button.builder(
                        Component.translatable("screen.smartlootsort.preset_save"),
                        button -> this.saveCurrentPreset())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.preset_save")))
                .bounds(x + w - saveW, this.presetInputY, saveW, this.presetInputH)
                .build();
        this.addRenderableWidget(this.presetSaveButton);

        int footerW = Math.max(50, (w - 4) / 2);
        this.presetExportButton = Button.builder(
                        Component.translatable("screen.smartlootsort.preset_export"),
                        button -> this.exportPresetToFile())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.preset_export")))
                .bounds(x, this.presetFooterY, footerW, this.presetFooterH)
                .build();
        this.presetImportButton = Button.builder(
                        Component.translatable("screen.smartlootsort.preset_import"),
                        button -> this.importPresetFromFile())
                .tooltip(Tooltip.create(Component.translatable("tooltip.smartlootsort.preset_import")))
                .bounds(x + w - footerW, this.presetFooterY, footerW, this.presetFooterH)
                .build();
        this.addRenderableWidget(this.presetExportButton);
        this.addRenderableWidget(this.presetImportButton);

        this.presetListX = x;
        this.presetListW = w;
        this.clampPresetScroll();

        boolean scrollable = this.presets.size() > this.presetVisibleRows;
        int contentRight = x + w - (scrollable ? 5 : 0);
        int loadW = this.pageDense ? 58 : 64;
        int deleteW = this.pageDense ? 50 : 56;
        int buttonsW = loadW + deleteW + 2;
        int buttonH = this.pageDense ? 16 : 18;
        for (int row = 0; row < this.presetVisibleRows; row++) {
            int index = this.presetScrollRow + row;
            if (index >= this.presets.size()) {
                break;
            }
            PresetManager.PresetDescriptor descriptor = this.presets.get(index);
            int buttonY = this.presetListY + row * this.presetRowH + (this.presetRowH - buttonH) / 2;
            Component displayName = presetDisplayName(descriptor);
            Component loadTooltip = descriptor.builtIn()
                    ? Component.translatable("tooltip.smartlootsort.preset_load_builtin", displayName,
                            Component.translatable("preset.smartlootsort." + descriptor.name() + ".desc"))
                    : Component.translatable("tooltip.smartlootsort.preset_load", displayName);
            Component deleteTooltip = descriptor.builtIn()
                    ? Component.translatable("tooltip.smartlootsort.preset_builtin_delete")
                    : Component.translatable("tooltip.smartlootsort.preset_delete", displayName);
            Button load = Button.builder(Component.translatable("screen.smartlootsort.preset_load"),
                            button -> this.loadPreset(descriptor))
                    .tooltip(Tooltip.create(loadTooltip))
                    .bounds(contentRight - buttonsW, buttonY, loadW, buttonH)
                    .build();
            Button delete = Button.builder(Component.translatable("screen.smartlootsort.preset_delete"),
                            button -> this.deletePreset(descriptor))
                    .tooltip(Tooltip.create(deleteTooltip))
                    .bounds(contentRight - deleteW, buttonY, deleteW, buttonH)
                    .build();
            if (descriptor.builtIn()) {
                delete.active = false;
            }
            this.addRenderableWidget(load);
            this.addRenderableWidget(delete);
        }
    }

    private static Component presetDisplayName(PresetManager.PresetDescriptor descriptor) {
        return descriptor.builtIn()
                ? Component.translatable("preset.smartlootsort." + descriptor.name())
                : Component.literal(descriptor.name());
    }

    private void clampPresetScroll() {
        int maxScroll = Math.max(0, this.presets.size() - Math.max(1, this.presetVisibleRows));
        if (this.presetScrollRow > maxScroll) {
            this.presetScrollRow = maxScroll;
        }
        if (this.presetScrollRow < 0) {
            this.presetScrollRow = 0;
        }
    }

    private void saveCurrentPreset() {
        String rawName = this.presetNameBox != null ? this.presetNameBox.getValue() : this.presetName;
        try {
            java.nio.file.Path saved = PresetManager.savePreset(rawName,
                    HighlightSettings.createSnapshot());
            String savedName = saved.getFileName().toString();
            if (savedName.toLowerCase(Locale.ROOT).endsWith(".json")) {
                savedName = savedName.substring(0, savedName.length() - 5);
            }
            this.presetName = savedName;
            if (this.presetNameBox != null) {
                this.updatingWidgets = true;
                this.presetNameBox.setValue(savedName);
                this.updatingWidgets = false;
            }
            this.refreshPresetList();
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_saved"), TEXT_OK);
            this.rebuildWidgets();
        } catch (PresetManager.PresetFormatException e) {
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_name_required"), TEXT_ERROR);
        } catch (IOException | RuntimeException e) {
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_save_error"), TEXT_ERROR);
        }
    }

    private void loadPreset(PresetManager.PresetDescriptor descriptor) {
        try {
            HighlightSettings.Snapshot snapshot = PresetManager.loadPreset(descriptor);
            HighlightSettings.applySnapshot(snapshot);
            String loadedName = presetDisplayName(descriptor).getString();
            this.presetName = loadedName;
            if (this.presetNameBox != null) {
                this.updatingWidgets = true;
                this.presetNameBox.setValue(loadedName);
                this.updatingWidgets = false;
            }
            this.updateGlobalButtons();
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_loaded"), TEXT_OK);
        } catch (IOException | PresetManager.PresetFormatException | RuntimeException e) {
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_format_error"), TEXT_ERROR);
        }
    }

    private void deletePreset(PresetManager.PresetDescriptor descriptor) {
        if (descriptor.builtIn()) {
            return;
        }
        try {
            PresetManager.deletePreset(descriptor);
            this.refreshPresetList();
            this.clampPresetScroll();
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_deleted"), TEXT_OK);
            this.rebuildWidgets();
        } catch (IOException | RuntimeException e) {
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_delete_error"), TEXT_ERROR);
        }
    }

    private void exportPresetToFile() {
        String rawName = this.presetNameBox != null ? this.presetNameBox.getValue() : this.presetName;
        try {
            Path saved = PresetManager.exportToFile(HighlightSettings.createSnapshot(), rawName);
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_exported"),
                    TEXT_OK, PRESET_EXPORT_FEEDBACK_MS, saved.toAbsolutePath().toString());
        } catch (IOException | PresetManager.PresetFormatException | RuntimeException e) {
            SmartLootSortMod.LOGGER.warn("Could not export Smart Loot Sort settings", e);
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_export_error"),
                    TEXT_ERROR, 6000L, "");
        }
    }

    private void importPresetFromFile() {
        Minecraft.getInstance().setScreen(new PresetFilePickerScreen(this));
    }

    /**
     * Called by {@link PresetFilePickerScreen} after it returns control to this screen.
     * A {@code null} file means the player cancelled the picker.
     */
    void finishImportFromFile(@Nullable Path file) {
        if (Minecraft.getInstance().screen != this) {
            return;
        }
        if (file == null) {
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_import_cancelled"),
                    TEXT_MUTED, 4000L, "");
            return;
        }
        try {
            HighlightSettings.Snapshot snapshot = PresetManager.loadPreset(file);
            HighlightSettings.applySnapshot(snapshot);
            this.updateGlobalButtons();
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_loaded"), TEXT_OK);
        } catch (IOException | PresetManager.PresetFormatException | RuntimeException e) {
            this.setFeedback(Component.translatable("screen.smartlootsort.preset_format_error"), TEXT_ERROR);
        }
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private void setSection(Section newSection) {
        if (this.section == newSection) {
            return;
        }
        this.section = newSection;
        this.feedback = Component.empty();
        this.feedbackDetail = "";
        this.feedbackUntil = 0L;
        this.scrollRow = 0;
        if (newSection.editor()) {
            this.selectInitialTarget();
        }
        this.rebuildWidgets();
    }

    private void computeLayout() {
        int margin = 8;
        this.topTabX = margin;
        this.topTabY = 18;
        this.topTabH = 18;
        this.topTabGap = 3;
        this.leftY = this.topTabY + this.topTabH + 4;
        this.contentBottom = this.height - 8;
        if (this.section.editor()) {
            this.computeEditorLayout();
        } else {
            this.computePageLayout();
        }
    }

    private void computePageLayout() {
        int margin = 8;
        int availH = Math.max(80, this.contentBottom - this.leftY);
        int contentW = Math.max(160, this.width - margin * 2);
        int desiredW = this.section == Section.AREAS ? 420 : 440;
        this.areaW = Math.min(desiredW, contentW);
        this.areaX = (this.width - this.areaW) / 2;
        int pad = this.areaW >= 420 ? 12 : 10;
        this.areaInnerX = this.areaX + pad;
        this.areaInnerW = Math.max(80, this.areaW - pad * 2);
        this.pageDense = availH < 232 || this.areaInnerW < 360;
        int natural = this.layoutPage(0);
        this.areaH = Math.min(availH, natural);
        this.areaY = this.leftY + Math.max(0, (availH - this.areaH) / 2);
        this.layoutPage(this.areaY);
    }

    private int layoutPage(int originY) {
        return switch (this.section) {
            case AREAS -> this.layoutAreas(originY);
            case GENERAL -> this.layoutGeneral(originY);
            case SORT -> this.layoutSort(originY);
            case PRESETS -> this.layoutPresets(originY);
            default -> 0;
        };
    }

    private int layoutAreas(int originY) {
        boolean dense = this.pageDense;
        this.areaHeaderY = originY + (dense ? 8 : 12);
        this.areaPageDescY = this.areaHeaderY + 13;
        this.areaTabsY = this.areaPageDescY + 13;
        this.areaTabH = dense ? 16 : 18;
        this.areaTabsGap = 2;
        int count = 5;
        this.areaTabW = Math.max(20, (this.areaInnerW - this.areaTabsGap * (count - 1)) / count);
        this.areaDescriptionY = this.areaTabsY + this.areaTabH + (dense ? 7 : 9);
        this.areaRowsY = this.areaDescriptionY + (dense ? 17 : 20);
        this.areaRowH = dense ? 16 : 18;
        this.areaRowGap = dense ? 3 : 4;
        int bottom = this.areaRowsY + 3 * this.areaRowH + 2 * this.areaRowGap + (dense ? 10 : 12);
        return bottom - originY;
    }

    private int layoutGeneral(int originY) {
        boolean dense = this.pageDense;
        this.areaHeaderY = originY + (dense ? 6 : 12);
        int y = this.areaHeaderY + 9 + (dense ? 3 : 7);
        this.generalMasterY = y;
        this.generalMasterH = dense ? 17 : 20;
        y += this.generalMasterH + (dense ? 4 : 8);
        this.generalGlobalLabelY = y;
        y += 9 + (dense ? 1 : 3);
        this.generalGlobalY = y;
        this.generalGlobalH = dense ? 14 : 18;
        this.generalGlobalGap = dense ? 2 : 4;
        y += this.generalGlobalH * 2 + this.generalGlobalGap + (dense ? 4 : 10);
        this.generalPerfLabelY = y;
        y += 9 + (dense ? 1 : 3);
        this.generalSlidersY = y;
        this.generalSliderH = dense ? 13 : 17;
        this.generalSliderStep = dense ? 14 : 20;
        y += this.generalSliderStep * 2 + this.generalSliderH + (dense ? 4 : 10);
        this.generalMassLabelY = y;
        y += 9 + (dense ? 1 : 3);
        this.generalMassH = dense ? 14 : 18;
        this.generalMassRow1Y = y;
        y += this.generalMassH + (dense ? 2 : 4);
        this.generalMassRow2Y = y;
        y += this.generalMassH + (dense ? 3 : 8);
        this.generalNoteY = y;
        y += 9 + (dense ? 10 : 12);
        return y - originY;
    }

    private int layoutSort(int originY) {
        boolean dense = this.pageDense;
        this.areaHeaderY = originY + (dense ? 7 : 12);
        int y = this.areaHeaderY + 9 + (dense ? 4 : 7);
        this.sortModeLabelY = y;
        y += 9 + (dense ? 2 : 3);
        this.sortModeY = y;
        this.sortModeH = dense ? 18 : 20;
        y += this.sortModeH + (dense ? 3 : 5);
        this.sortModeDescY = y;
        y += 18 + (dense ? 2 : 4);
        this.sortRightClickY = y;
        y += 9 + (dense ? 5 : 9);
        this.sortLocksLabelY = y;
        y += 9 + (dense ? 2 : 3);
        this.sortLocksValueY = y;
        y += 18 + (dense ? 2 : 4);
        this.sortLockHintY = y;
        y += 9 + (dense ? 5 : 8);
        this.sortClearY = y;
        this.sortClearH = dense ? 17 : 18;
        y += this.sortClearH + (dense ? 4 : 6);
        this.sortFeedbackY = y;
        y += 9 + (dense ? 7 : 11);
        return y - originY;
    }

    private int layoutPresets(int originY) {
        boolean dense = this.pageDense;
        this.areaHeaderY = originY + (dense ? 8 : 12);
        int y = this.areaHeaderY + 9 + (dense ? 4 : 7);
        this.presetSaveLabelY = y;
        y += 9 + (dense ? 2 : 3);
        this.presetInputY = y;
        this.presetInputH = dense ? 18 : 20;
        y += this.presetInputH + (dense ? 7 : 9);
        this.presetListLabelY = y;
        y += 9 + (dense ? 2 : 3);
        this.presetListY = y;
        this.presetRowH = dense ? 18 : 20;
        this.presetVisibleRows = 4;
        this.presetListH = this.presetVisibleRows * this.presetRowH;
        y += this.presetListH + (dense ? 6 : 8);
        this.presetFooterY = y;
        this.presetFooterH = dense ? 18 : 20;
        y += this.presetFooterH + (dense ? 5 : 6);
        this.presetHintY = y;
        // Reserve room for the status line plus up to two wrapped lines of the export path.
        y += 9 + (PRESET_STATUS_LINES - 1) * 9 + (dense ? 5 : 12);
        return y - originY;
    }

    private void computeEditorLayout() {
        int margin = 8;
        int gap = 6;

        this.leftX = margin;
        int contentW = Math.max(240, this.width - margin * 2);
        this.leftW = Math.max(132, Math.min(210, Math.round(contentW * 0.42F)));
        int rw = contentW - gap - this.leftW;
        if (rw < 196) {
            int candidateLeft = contentW - gap - 196;
            if (candidateLeft >= 132) {
                this.leftW = candidateLeft;
                rw = 196;
            }
        }
        this.rightW = Math.max(140, rw);
        this.rightX = this.leftX + this.leftW + gap;

        this.leftH = Math.max(100, this.contentBottom - this.leftY);
        this.rightY = this.leftY;
        this.rightH = this.leftH;

        int leftPad = 5;
        int innerLeftX = this.leftX + leftPad;
        int innerLeftW = Math.max(60, this.leftW - leftPad * 2);
        this.tabsY = this.leftY + leftPad;
        this.tabH = 16;
        this.searchY = this.tabsY + this.tabH + 3;
        this.searchH = 14;
        this.gridX = innerLeftX;
        this.gridY = this.searchY + this.searchH + 4;
        this.gridCols = Math.max(1, (innerLeftW - 6) / SLOT);
        this.gridW = this.gridCols * SLOT;
        int availableGridH = Math.max(SLOT, (this.contentBottom - leftPad) - this.gridY);
        this.gridRows = Math.max(1, availableGridH / SLOT);
        this.gridH = this.gridRows * SLOT;
        this.scrollX = this.gridX + this.gridW + 2;
        this.scrollY = this.gridY;
        this.scrollW = 4;
        this.scrollH = this.gridH;

        int pad = 6;
        int innerWidth = Math.max(60, this.rightW - pad * 2);
        boolean compact = innerWidth < 250 || (this.rightH - pad * 2) < 300;
        this.compactLayout = compact;
        if (!compact) {
            pad = 8;
            innerWidth = Math.max(60, this.rightW - pad * 2);
        }
        this.editorInnerX = this.rightX + pad;
        this.editorInnerW = innerWidth;
        if (compact) {
            this.computeCompactEditorLayout();
        } else {
            this.computeRoomyEditorLayout();
        }
    }

    private void computeCompactEditorLayout() {
        int vGap = 1;
        int headerH = 20;
        int rarityH = 13;
        int colorRowH = 10;
        int paletteH = 8;
        int rgbH = 6;
        int partH = 13;
        int actH = 13;
        int buttonGap = 4;
        this.rarityCols = Math.max(1, this.editorInnerW < 120 ? 1 : 2);
        int rarityRows = (HighlightRarity.values().length + this.rarityCols - 1) / this.rarityCols;
        int stackHeight = (headerH + 2)
                + (rarityRows * rarityH + (rarityRows - 1) * RARITY_GAP + vGap)
                + (colorRowH + vGap) + (paletteH + vGap)
                + ((rgbH + 1) * 3 - 1 + vGap)
                + 4 * (partH + vGap)
                + (partH + vGap) + actH;
        int topOffset = Math.max(4, (this.rightH - stackHeight) / 2);
        int y = this.rightY + topOffset;
        this.headerY = y;
        this.headerSize = 20;
        y += headerH + 2;

        this.rarityLabelY = y;
        this.rarityButtonsX = this.editorInnerX;
        this.rarityButtonsY = y;
        this.rarityButtonH = rarityH;
        this.rarityButtonW = Math.max(24,
                (this.editorInnerW - (this.rarityCols - 1) * RARITY_GAP) / this.rarityCols);
        y += rarityRows * rarityH + (rarityRows - 1) * RARITY_GAP + vGap;

        this.colorSectionY = y;
        this.colorRowY = y;
        this.hexH = colorRowH;
        this.hexY = y;
        String priorityLabel = Component.translatable("screen.smartlootsort.priority_short").getString();
        int priorityLabelW = this.font.width(priorityLabel);
        this.priorityBoxW = 28;
        this.priorityBoxX = this.editorInnerX + this.editorInnerW - this.priorityBoxW;
        this.priorityLabelX = this.priorityBoxX - 2 - priorityLabelW;
        int desiredHex = Math.min(76, Math.max(54, this.editorInnerW / 3));
        int colorLabelW = this.font.width(Component.translatable("screen.smartlootsort.color"));
        int maxHex = this.priorityLabelX - 4 - (this.editorInnerX + colorLabelW + 18);
        this.hexW = Math.max(42, Math.min(desiredHex, maxHex));
        this.hexX = this.priorityLabelX - 4 - this.hexW;
        this.previewX = this.hexX - 14;
        this.previewY = this.colorRowY + Math.max(0, (this.hexH - 10) / 2);
        y += colorRowH + vGap;

        this.paletteX = this.editorInnerX;
        this.paletteY = y;
        this.swatchGap = 1;
        int naturalSwatch = (this.editorInnerW - (PALETTE.length - 1) * this.swatchGap) / PALETTE.length;
        this.swatchSize = Math.max(5, Math.min(paletteH, naturalSwatch));
        y += paletteH + vGap;

        this.sliderX = this.editorInnerX;
        this.sliderY = y;
        this.sliderW = this.editorInnerW;
        this.sliderH = rgbH;
        y += (rgbH + 1) * 3 - 1 + vGap;

        this.effectsLabelY = y;
        this.particleRowY = y;
        this.particleButtonW = Math.max(30, (this.editorInnerW - buttonGap) / 2);
        this.particleButtonH = partH;
        this.effectsGap = buttonGap;
        y += partH + vGap;
        this.patternRowY = y;
        y += partH + vGap;
        this.beamHeightY = y;
        this.beamSliderH = partH;
        y += partH + vGap;
        this.soundRowY = y;
        this.soundPitchY = y;
        y += partH + vGap;

        this.actionsLabelY = y;
        this.toggleAllRowY = y;
        this.actionButtonW = Math.max(30, (this.editorInnerW - buttonGap) / 2);
        this.actionButtonH = actH;
        y += actH + vGap;
        this.actionRowY = y;
    }

    private void computeRoomyEditorLayout() {
        int inner = this.editorInnerW;
        int sectionGap = 10;
        int buttonH = 18;
        int colGap = 4;
        int colW = Math.max(40, (inner - colGap * 2) / 3);
        this.effectsGap = colGap;
        this.particleButtonW = colW;
        this.particleButtonH = buttonH;
        this.actionButtonW = Math.max(40, (inner - colGap) / 2);
        this.actionButtonH = buttonH;
        this.rarityCols = inner >= 300 ? 3 : 2;
        int rarityRows = (HighlightRarity.values().length + this.rarityCols - 1) / this.rarityCols;
        this.rarityButtonW = Math.max(24, (inner - (this.rarityCols - 1) * RARITY_GAP) / this.rarityCols);
        this.rarityButtonH = buttonH;
        this.hexH = 16;
        this.priorityBoxW = 42;
        this.swatchGap = 2;
        this.swatchSize = 12;
        this.sliderH = 11;
        this.beamSliderH = buttonH;
        int rgbH = 11;
        int colorLabelH = 9;
        int contentH = 20 + 8
                + (colorLabelH + 2 + rarityRows * buttonH + (rarityRows - 1) * RARITY_GAP) + sectionGap
                + (colorLabelH + 2 + 18 + 4 + 12 + 4 + ((rgbH + 1) * 3 - 1)) + sectionGap
                + (colorLabelH + 2 + buttonH * 3 + colGap * 2) + sectionGap
                + (colorLabelH + 2 + buttonH * 2 + colGap);
        int topOffset = Math.max(8, (this.rightH - contentH) / 2);
        int y = this.rightY + topOffset;
        this.headerY = y;
        this.headerSize = 20;
        y += 20 + 8;

        this.rarityLabelY = y;
        y += colorLabelH + 2;
        this.rarityButtonsX = this.editorInnerX;
        this.rarityButtonsY = y;
        y += rarityRows * buttonH + (rarityRows - 1) * RARITY_GAP + sectionGap;

        this.colorSectionY = y;
        y += colorLabelH + 2;
        this.colorRowY = y;
        this.hexY = y + 1;
        this.priorityBoxX = this.editorInnerX + inner - this.priorityBoxW;
        this.priorityLabelX = this.priorityBoxX - 4
                - this.font.width(Component.translatable("screen.smartlootsort.priority"));
        this.hexX = this.editorInnerX + 16;
        this.hexW = Math.max(48, Math.min(78, this.priorityLabelX - 10 - this.hexX));
        this.previewX = this.editorInnerX;
        this.previewY = this.colorRowY + 3;
        y += 18 + 4;
        this.paletteX = this.editorInnerX;
        this.paletteY = y;
        y += 12 + 4;
        this.sliderX = this.editorInnerX;
        this.sliderY = y;
        this.sliderW = this.editorInnerW;
        y += (rgbH + 1) * 3 - 1 + sectionGap;

        this.effectsLabelY = y;
        y += colorLabelH + 2;
        this.particleRowY = y;
        this.patternRowY = y;
        y += buttonH + colGap;
        this.beamHeightY = y;
        y += buttonH + colGap;
        this.soundRowY = y;
        this.soundPitchY = y;
        y += buttonH + sectionGap;

        this.actionsLabelY = y;
        y += colorLabelH + 2;
        this.toggleAllRowY = y;
        y += buttonH + colGap;
        this.actionRowY = y;
    }

    // ------------------------------------------------------------------
    // Editor state and actions
    // ------------------------------------------------------------------

    private void rebuildVisibleTargets() {
        this.visibleTargets.clear();
        Set<ResourceLocation> configured = this.tab == Tab.CONFIGURED
                ? (this.section == Section.ITEMS
                        ? HighlightSettings.getConfiguredItemIds()
                        : HighlightSettings.getConfiguredBlockIds())
                : null;
        String query = this.searchText.trim().toLowerCase(Locale.ROOT);
        for (Target target : this.allFor(this.section)) {
            if (configured != null && !configured.contains(target.id())) {
                continue;
            }
            if (!query.isEmpty() && !target.searchName().contains(query)
                    && !target.searchId().contains(query)) {
                continue;
            }
            this.visibleTargets.add(target);
        }
        this.clampScroll();
    }

    private void clampScroll() {
        int cols = Math.max(1, this.gridCols);
        int rows = Math.max(1, this.gridRows);
        int totalRows = (this.visibleTargets.size() + cols - 1) / cols;
        int maxScroll = Math.max(0, totalRows - rows);
        if (this.scrollRow > maxScroll) {
            this.scrollRow = maxScroll;
        }
        if (this.scrollRow < 0) {
            this.scrollRow = 0;
        }
    }

    private Component tabLabel(Tab which) {
        if (which == Tab.ALL) {
            return Component.translatable("screen.smartlootsort.tab_all");
        }
        int count = this.section == Section.ITEMS
                ? HighlightSettings.getConfiguredCount()
                : HighlightSettings.getConfiguredBlockCount();
        return Component.translatable("screen.smartlootsort.tab_configured", count);
    }

    private void setTab(Tab newTab) {
        if (this.tab == newTab) {
            return;
        }
        this.tab = newTab;
        this.scrollRow = 0;
        this.rebuildVisibleTargets();
        this.updateTabButtons();
    }

    private void updateTabButtons() {
        if (this.tabAllButton != null) {
            this.tabAllButton.setMessage(this.tabLabel(Tab.ALL));
        }
        if (this.tabConfiguredButton != null) {
            this.tabConfiguredButton.setMessage(this.tabLabel(Tab.CONFIGURED));
        }
    }

    private void selectTarget(Target target) {
        if (target == null || target == this.selectedTarget) {
            return;
        }
        this.selectedTarget = target;
        this.draft = this.effectiveEntry(target);
        this.feedback = Component.empty();
        this.feedbackDetail = "";
        this.feedbackUntil = 0L;
        this.refreshAllEditorWidgets();
    }

    private void refreshAllEditorWidgets() {
        if (this.redSlider == null) {
            return;
        }
        this.updatingWidgets = true;
        this.redSlider.setRgbValue((this.draft.getColor() >> 16) & 0xFF);
        this.greenSlider.setRgbValue((this.draft.getColor() >> 8) & 0xFF);
        this.blueSlider.setRgbValue(this.draft.getColor() & 0xFF);
        this.beamHeightSlider.setIntValue(Math.round(this.draft.getBeamHeight() * 10.0F));
        this.soundPitchSlider.setIntValue(Math.round(this.draft.getLootSoundPitch() * 100.0F));
        this.hexBox.setValue(formatHex(this.draft.getColor()));
        this.priorityBox.setValue(Integer.toString(this.draft.getSortPriority()));
        this.updatingWidgets = false;

        this.updateTabButtons();
        this.updateParticleButtons();
        this.updateGlobalButtons();
        this.updateActionButtons();
    }

    private void updateParticleButtons() {
        if (this.particleButton == null || this.styleButton == null) {
            return;
        }
        this.particleButton.setMessage(Component.translatable("screen.smartlootsort.particles",
                this.draft.getParticleOverride().displayName()));
        this.styleButton.setMessage(Component.translatable("screen.smartlootsort.style",
                this.draft.getParticleStyle().displayName()));
        this.patternButton.setMessage(Component.translatable("screen.smartlootsort.pattern",
                this.draft.getParticlePattern().displayName()));
        this.beamButton.setMessage(Component.translatable(this.draft.isLootBeam()
                ? (this.compactLayout ? "screen.smartlootsort.beam_on_short" : "screen.smartlootsort.beam_on")
                : (this.compactLayout ? "screen.smartlootsort.beam_off_short" : "screen.smartlootsort.beam_off")));
        this.soundButton.setMessage(Component.translatable(this.draft.isLootSound()
                ? "screen.smartlootsort.sound_on"
                : "screen.smartlootsort.sound_off"));
        this.soundTypeButton.setMessage(Component.translatable("screen.smartlootsort.sound_type",
                this.draft.getLootSoundType().displayName()));
    }

    private void updateGlobalButtons() {
        if (this.globalHighlightButton == null) {
            return;
        }
        this.globalHighlightButton.setMessage(Component.translatable(
                HighlightSettings.isHighlightEnabled()
                        ? "screen.smartlootsort.highlight_enabled"
                        : "screen.smartlootsort.highlight_disabled"));
        this.globalParticlesButton.setMessage(Component.translatable(
                HighlightSettings.isParticlesEnabled()
                        ? "screen.smartlootsort.global_particles_on"
                        : "screen.smartlootsort.global_particles_off"));
        this.globalCursorButton.setMessage(Component.translatable(
                HighlightSettings.isCursorTrailEnabled()
                        ? "screen.smartlootsort.cursor_trail_on"
                        : "screen.smartlootsort.cursor_trail_off"));
        this.globalSoundButton.setMessage(Component.translatable(
                HighlightSettings.isSoundEnabled()
                        ? "screen.smartlootsort.sounds_on"
                        : "screen.smartlootsort.sounds_off"));
    }

    private void updateActionButtons() {
        if (this.saveButton == null || this.deleteButton == null) {
            return;
        }
        this.saveButton.active = this.selectedTarget != null && this.isDraftDirty();
        this.deleteButton.active = this.selectedTarget != null && this.hasDeletableHighlight();
    }

    private boolean isDraftDirty() {
        Target target = this.selectedTarget;
        if (target == null) {
            return false;
        }
        HighlightEntry explicit = this.explicitEntry(target);
        if (explicit != null) {
            return !explicit.equals(this.draft);
        }
        HighlightEntry automatic = this.automaticEntry(target);
        if (automatic != null) {
            return !automatic.equals(this.draft);
        }
        return !this.draft.isRemoved();
    }

    private boolean hasDeletableHighlight() {
        Target target = this.selectedTarget;
        if (target == null) {
            return false;
        }
        HighlightEntry explicit = this.explicitEntry(target);
        HighlightEntry automatic = this.automaticEntry(target);
        boolean explicitActive = explicit != null && !explicit.isRemoved();
        boolean automaticActive = automatic != null && (explicit == null || !explicit.isRemoved());
        return explicitActive || automaticActive;
    }

    private void chooseRarity(HighlightRarity rarity) {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setRarity(rarity);
        this.draft.setColor(rarity.defaultColor());
        this.draft.setParticleOverride(ParticleOverride.DEFAULT);
        this.draft.setParticleStyle(rarity.defaultParticleStyle());
        this.draft.setParticlePattern(rarity.defaultParticlePattern());
        this.draft.setLootBeam(rarity.defaultLootBeam());
        this.draft.setBeamHeight(rarity.defaultBeamHeight());
        this.draft.setLootSound(rarity.defaultLootSound());
        this.draft.setLootSoundType(rarity.defaultLootSoundType());
        this.draft.setLootSoundPitch(rarity.defaultLootSoundPitch());
        this.draft.setRemoved(false);
        this.refreshAllEditorWidgets();
    }

    private void onSliderChanged(int channel, int value) {
        if (this.updatingWidgets || this.selectedTarget == null) {
            return;
        }
        int color = this.draft.getColor();
        int channelValue = Math.max(0, Math.min(255, value)) & 0xFF;
        if (channel == 0) {
            color = (color & 0x00FFFF) | (channelValue << 16);
        } else if (channel == 1) {
            color = (color & 0xFF00FF) | (channelValue << 8);
        } else {
            color = (color & 0xFFFF00) | channelValue;
        }
        this.draft.setColor(color);
        this.draft.setRemoved(false);
        this.syncHexFromDraft();
        this.updateActionButtons();
    }

    private void onHexChanged(String text) {
        if (this.updatingWidgets || this.selectedTarget == null) {
            return;
        }
        String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() != 6) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(digits, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return;
        }
        this.draft.setColor(value);
        this.draft.setRemoved(false);
        this.syncSlidersFromDraft();
        this.updateActionButtons();
    }

    private void onPriorityChanged(String text) {
        if (this.updatingWidgets || this.selectedTarget == null) {
            return;
        }
        int value = 0;
        if (!text.isEmpty()) {
            try {
                value = Integer.parseInt(text);
            } catch (NumberFormatException e) {
                value = 0;
            }
        }
        this.draft.setSortPriority(value);
        this.updateActionButtons();
    }

    private void syncHexFromDraft() {
        this.updatingWidgets = true;
        this.hexBox.setValue(formatHex(this.draft.getColor()));
        this.updatingWidgets = false;
    }

    private void syncSlidersFromDraft() {
        this.updatingWidgets = true;
        this.redSlider.setRgbValue((this.draft.getColor() >> 16) & 0xFF);
        this.greenSlider.setRgbValue((this.draft.getColor() >> 8) & 0xFF);
        this.blueSlider.setRgbValue(this.draft.getColor() & 0xFF);
        this.updatingWidgets = false;
    }

    private void applyPaletteColor(int color) {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setColor(color & 0xFFFFFF);
        this.draft.setRemoved(false);
        this.syncSlidersFromDraft();
        this.syncHexFromDraft();
        this.updateActionButtons();
    }

    private void cycleParticleOverride() {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setParticleOverride(this.draft.getParticleOverride().next());
        this.draft.setRemoved(false);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void cycleParticleStyle() {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setParticleStyle(this.draft.getParticleStyle().next());
        this.draft.setRemoved(false);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void cycleParticlePattern() {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setParticlePattern(this.draft.getParticlePattern().next());
        this.draft.setRemoved(false);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void toggleLootBeam() {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setLootBeam(!this.draft.isLootBeam());
        this.draft.setRemoved(false);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void onBeamHeightChanged(int value) {
        if (this.updatingWidgets || this.selectedTarget == null) {
            return;
        }
        this.draft.setBeamHeight(value / 10.0F);
        this.draft.setRemoved(false);
        this.updateActionButtons();
    }

    private void toggleLootSound() {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setLootSound(!this.draft.isLootSound());
        this.draft.setRemoved(false);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void cycleLootSoundType() {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setLootSoundType(this.draft.getLootSoundType().next());
        this.draft.setRemoved(false);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void onSoundPitchChanged(int value) {
        if (this.updatingWidgets || this.selectedTarget == null) {
            return;
        }
        this.draft.setLootSoundPitch(value / 100.0F);
        this.draft.setRemoved(false);
        this.updateActionButtons();
    }

    private void setDraftAllEffects(boolean enabled) {
        if (this.selectedTarget == null) {
            return;
        }
        this.draft.setAllEffectsEnabled(enabled);
        this.updateParticleButtons();
        this.updateActionButtons();
    }

    private void saveDraft() {
        Target target = this.selectedTarget;
        if (target == null) {
            return;
        }
        if (target.section() == Section.ITEMS) {
            HighlightSettings.putEntry(this.draft.copy());
        } else {
            HighlightSettings.putBlockEntry(this.draft.copy());
        }
        this.setFeedback(Component.translatable("screen.smartlootsort.saved"), TEXT_OK);
        this.updateTabButtons();
        if (this.tab == Tab.CONFIGURED) {
            this.rebuildVisibleTargets();
        }
        this.updateActionButtons();
    }

    private void deleteDraft() {
        Target target = this.selectedTarget;
        if (target == null) {
            return;
        }
        if (target.section() == Section.ITEMS) {
            boolean suppressAutomatic = this.automaticEntry(target) != null;
            HighlightSettings.deleteHighlight(target.id(), suppressAutomatic);
        } else {
            HighlightSettings.deleteBlockHighlight(target.id());
        }
        this.draft = this.effectiveEntry(target);
        this.setFeedback(Component.translatable("screen.smartlootsort.deleted"), TEXT_OK);
        if (this.tab == Tab.CONFIGURED) {
            this.rebuildVisibleTargets();
        }
        this.refreshAllEditorWidgets();
    }

    private void setFeedback(Component message, int color) {
        this.setFeedback(message, color, 2600L, "");
    }

    private void setFeedback(Component message, int color, long durationMs, String detail) {
        this.feedback = message;
        this.feedbackDetail = detail == null ? "" : detail;
        this.feedbackColor = color;
        this.feedbackUntil = Util.getMillis() + durationMs;
    }

    // ------------------------------------------------------------------
    // Input handling
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && this.section.editor()) {
            int color = this.swatchColorAt(mouseX, mouseY);
            if (color >= 0) {
                this.setFocused(null);
                this.applyPaletteColor(color);
                return true;
            }
            Target clicked = this.targetAt(mouseX, mouseY);
            if (clicked != null) {
                this.setFocused(null);
                this.selectTarget(clicked);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.section.editor() && this.isOverGrid(mouseX, mouseY)) {
            if (scrollY != 0.0) {
                this.scrollRow -= (int) Math.signum(scrollY);
                this.clampScroll();
            }
            return true;
        }
        if (this.section == Section.PRESETS && this.isOverPresetList(mouseX, mouseY)) {
            if (scrollY != 0.0 && this.presets.size() > this.presetVisibleRows) {
                this.presetScrollRow -= (int) Math.signum(scrollY);
                this.clampPresetScroll();
                this.rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean isOverGrid(double mouseX, double mouseY) {
        return this.section.editor()
                && mouseX >= this.gridX && mouseX < this.gridX + this.gridW
                && mouseY >= this.gridY && mouseY < this.gridY + this.gridH;
    }

    private boolean isOverPresetList(double mouseX, double mouseY) {
        return this.section == Section.PRESETS
                && mouseX >= this.presetListX && mouseX < this.presetListX + this.presetListW
                && mouseY >= this.presetListY && mouseY < this.presetListY + this.presetListH;
    }

    @Nullable
    private Target targetAt(double mouseX, double mouseY) {
        if (!this.section.editor() || !this.isOverGrid(mouseX, mouseY)) {
            return null;
        }
        int col = (int) ((mouseX - this.gridX) / SLOT);
        int row = (int) ((mouseY - this.gridY) / SLOT);
        if (col < 0 || col >= this.gridCols || row < 0 || row >= this.gridRows) {
            return null;
        }
        int index = (this.scrollRow + row) * this.gridCols + col;
        return index >= 0 && index < this.visibleTargets.size() ? this.visibleTargets.get(index) : null;
    }

    private int swatchColorAt(double mouseX, double mouseY) {
        if (!this.section.editor()
                || mouseY < this.paletteY || mouseY >= this.paletteY + this.swatchSize) {
            return -1;
        }
        int step = this.swatchSize + this.swatchGap;
        for (int i = 0; i < PALETTE.length; i++) {
            int x = this.paletteX + i * step;
            if (mouseX >= x && mouseX < x + this.swatchSize) {
                return PALETTE[i];
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.fill(0, 0, this.width, this.height, 0x99000000);
        if (this.section.editor()) {
            drawPanel(guiGraphics, this.leftX, this.leftY, this.leftW, this.leftH);
            drawPanel(guiGraphics, this.rightX, this.rightY, this.rightW, this.rightH);
        } else {
            drawPanel(guiGraphics, this.areaX, this.areaY, this.areaW, this.areaH);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 5, 0xFFFFFFFF);
        switch (this.section) {
            case ITEMS, BLOCKS -> {
                this.renderTargetGrid(guiGraphics, mouseX, mouseY);
                this.renderEditor(guiGraphics, mouseX, mouseY);
                this.updateHoverTooltip(mouseX, mouseY);
            }
            case AREAS -> this.renderAreaPage(guiGraphics);
            case GENERAL -> this.renderGeneralPage(guiGraphics);
            case SORT -> this.renderSortPage(guiGraphics);
            case PRESETS -> this.renderPresetsPage(guiGraphics);
        }
        this.renderSelectionOutlines(guiGraphics);
    }

    private void drawSectionLabel(GuiGraphics guiGraphics, Component text, int x, int y, int width) {
        guiGraphics.fill(x, y, x + 2, y + 8, ACCENT);
        guiGraphics.drawString(this.font, text, x + 7, y, TEXT_SECTION, false);
        int lineX = x + 7 + this.font.width(text) + 6;
        if (lineX < x + width) {
            guiGraphics.fill(lineX, y + 4, x + width, y + 5, 0x22FFFFFF);
        }
    }

    private void renderAreaPage(GuiGraphics guiGraphics) {
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("screen.smartlootsort.page_areas"),
                this.width / 2, this.areaHeaderY, 0xFFFFFFFF);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("screen.smartlootsort.page_areas_desc"),
                this.width / 2, this.areaPageDescY, TEXT_MUTED);
        guiGraphics.drawWordWrap(this.font,
                Component.translatable("screen.smartlootsort.section." + this.selectedArea.key() + ".desc"),
                this.areaInnerX, this.areaDescriptionY, this.areaInnerW, TEXT_MUTED);
    }

    private void renderGeneralPage(GuiGraphics guiGraphics) {
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("screen.smartlootsort.page_general"),
                this.width / 2, this.areaHeaderY, 0xFFFFFFFF);
        this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.global_effects_label"),
                this.areaInnerX, this.generalGlobalLabelY, this.areaInnerW);
        this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.performance"),
                this.areaInnerX, this.generalPerfLabelY, this.areaInnerW);
        this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.mass_controls"),
                this.areaInnerX, this.generalMassLabelY, this.areaInnerW);
        int textOffset = Math.max(1, (this.generalMassH - 8) / 2);
        guiGraphics.drawString(this.font, Component.translatable("screen.smartlootsort.mass_items_label"),
                this.areaInnerX, this.generalMassRow1Y + textOffset, 0xFFDCE3EE, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.smartlootsort.mass_blocks_label"),
                this.areaInnerX, this.generalMassRow2Y + textOffset, 0xFFDCE3EE, false);
        if (Util.getMillis() < this.feedbackUntil) {
            guiGraphics.drawCenteredString(this.font, this.feedback, this.width / 2,
                    this.generalNoteY, this.feedbackColor);
        } else {
            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("screen.smartlootsort.general_note",
                            ClientEvents.TOGGLE_MOD.getTranslatedKeyMessage()),
                    this.width / 2, this.generalNoteY, TEXT_DIM);
        }
    }

    private void renderSortPage(GuiGraphics guiGraphics) {
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("screen.smartlootsort.page_sort"),
                this.width / 2, this.areaHeaderY, 0xFFFFFFFF);
        this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.sort_mode_label"),
                this.areaInnerX, this.sortModeLabelY, this.areaInnerW);
        String descKey = HighlightSettings.getSortMode() == SortMode.RARITY
                ? "screen.smartlootsort.sort_mode_desc_rarity"
                : "screen.smartlootsort.sort_mode_desc_standard";
        guiGraphics.drawWordWrap(this.font, Component.translatable(descKey),
                this.areaInnerX, this.sortModeDescY, this.areaInnerW, TEXT_MUTED);
        guiGraphics.drawWordWrap(this.font,
                Component.translatable("screen.smartlootsort.sort_right_click"),
                this.areaInnerX, this.sortRightClickY, this.areaInnerW, TEXT_DIM);
        this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.sort_locks_label"),
                this.areaInnerX, this.sortLocksLabelY, this.areaInnerW);
        Set<Integer> locked = HighlightSettings.getLockedSlots();
        Component lockText;
        if (locked.isEmpty()) {
            lockText = Component.translatable("screen.smartlootsort.locked_slots_none");
        } else {
            StringBuilder builder = new StringBuilder();
            for (Integer slot : locked) {
                if (builder.length() > 0) {
                    builder.append(", ");
                }
                builder.append(slot);
            }
            lockText = Component.translatable("screen.smartlootsort.locked_slots", builder.toString());
        }
        guiGraphics.drawWordWrap(this.font, lockText, this.areaInnerX, this.sortLocksValueY,
                this.areaInnerW, locked.isEmpty() ? TEXT_MUTED : 0xFFE8ECF2);
        guiGraphics.drawWordWrap(this.font,
                Component.translatable("screen.smartlootsort.sort_lock_hint",
                        ClientEvents.LOCK_SLOT.getTranslatedKeyMessage()),
                this.areaInnerX, this.sortLockHintY, this.areaInnerW, TEXT_DIM);
        if (Util.getMillis() < this.feedbackUntil) {
            guiGraphics.drawCenteredString(this.font, this.feedback, this.width / 2,
                    this.sortFeedbackY, this.feedbackColor);
        }
    }

    private void renderPresetsPage(GuiGraphics guiGraphics) {
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("screen.smartlootsort.page_presets"),
                this.width / 2, this.areaHeaderY, 0xFFFFFFFF);
        this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.preset_save_caption"),
                this.areaInnerX, this.presetSaveLabelY, this.areaInnerW);
        this.drawSectionLabel(guiGraphics,
                Component.translatable("screen.smartlootsort.preset_list_header", this.presets.size()),
                this.areaInnerX, this.presetListLabelY, this.areaInnerW);
        if (this.presets.isEmpty()) {
            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("screen.smartlootsort.preset_empty"),
                    this.areaInnerX + this.areaInnerW / 2,
                    this.presetListY + (this.presetListH - 9) / 2, TEXT_DIM);
        } else {
            boolean scrollable = this.presets.size() > this.presetVisibleRows;
            int contentRight = this.presetListX + this.presetListW - (scrollable ? 5 : 0);
            int loadW = this.pageDense ? 58 : 64;
            int deleteW = this.pageDense ? 50 : 56;
            int buttonsW = loadW + deleteW + 2;
            int nameW = Math.max(20, contentRight - buttonsW - 6 - this.presetListX);
            for (int row = 0; row < this.presetVisibleRows; row++) {
                int index = this.presetScrollRow + row;
                if (index >= this.presets.size()) {
                    break;
                }
                int rowY = this.presetListY + row * this.presetRowH;
                if ((row & 1) == 0) {
                    guiGraphics.fill(this.presetListX, rowY, this.presetListX + this.presetListW,
                            rowY + this.presetRowH, 0x2210141C);
                }
                PresetManager.PresetDescriptor descriptor = this.presets.get(index);
                String name = this.font.plainSubstrByWidth(
                        presetDisplayName(descriptor).getString(), nameW);
                guiGraphics.drawString(this.font, name, this.presetListX + 4,
                        rowY + Math.max(1, (this.presetRowH - 8) / 2),
                        descriptor.builtIn() ? ACCENT : 0xFFFFFFFF, false);
            }
            if (scrollable) {
                int barX = this.presetListX + this.presetListW - 3;
                guiGraphics.fill(barX, this.presetListY, barX + 2, this.presetListY + this.presetListH,
                        0x55000000);
                int thumbH = Math.max(10, this.presetListH * this.presetVisibleRows / this.presets.size());
                int maxScroll = this.presets.size() - this.presetVisibleRows;
                int thumbY = this.presetListY + (maxScroll <= 0 ? 0
                        : (this.presetListH - thumbH) * this.presetScrollRow / maxScroll);
                guiGraphics.fill(barX, thumbY, barX + 2, thumbY + thumbH, 0xFF5A6A82);
            }
        }
        if (Util.getMillis() < this.feedbackUntil) {
            guiGraphics.drawCenteredString(this.font, this.feedback, this.width / 2,
                    this.presetHintY, this.feedbackColor);
            this.drawPresetFeedbackDetail(guiGraphics, this.presetHintY + 10);
        } else {
            guiGraphics.drawCenteredString(this.font,
                    Component.translatable("screen.smartlootsort.preset_hint"),
                    this.width / 2, this.presetHintY, TEXT_DIM);
        }
    }

    /**
     * Draws the export path under the status line, wrapping it at a folder separator when it
     * does not fit in one line. Up to two lines are shown and overly long parts are ellipsized.
     */
    private void drawPresetFeedbackDetail(GuiGraphics guiGraphics, int firstLineY) {
        String detail = this.feedbackDetail;
        int maxLines = PRESET_STATUS_LINES - 1;
        if (detail.isEmpty() || maxLines <= 0) {
            return;
        }
        int centerX = this.width / 2;
        if (this.font.width(detail) <= this.areaInnerW) {
            this.drawCenteredPlain(guiGraphics, detail, centerX, firstLineY, TEXT_MUTED);
            return;
        }
        String first = detail;
        String second = "";
        int split = Math.max(detail.lastIndexOf('\\'), detail.lastIndexOf('/'));
        if (split > 0 && split < detail.length() - 1) {
            first = detail.substring(0, split + 1);
            second = detail.substring(split + 1);
        }
        this.drawCenteredPlain(guiGraphics, this.fitDetailLine(first), centerX, firstLineY, TEXT_MUTED);
        if (maxLines >= 2 && !second.isEmpty()) {
            this.drawCenteredPlain(guiGraphics, this.fitDetailLine(second), centerX, firstLineY + 9,
                    TEXT_MUTED);
        }
    }

    private String fitDetailLine(String text) {
        if (this.font.width(text) <= this.areaInnerW) {
            return text;
        }
        String ellipsis = "...";
        int available = Math.max(0, this.areaInnerW - this.font.width(ellipsis));
        return this.font.plainSubstrByWidth(text, available) + ellipsis;
    }

    private void drawCenteredPlain(GuiGraphics guiGraphics, String text, int centerX, int y, int color) {
        guiGraphics.drawString(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
    }

    private void renderTargetGrid(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        for (int row = 0; row < this.gridRows; row++) {
            for (int col = 0; col < this.gridCols; col++) {
                int index = (this.scrollRow + row) * this.gridCols + col;
                if (index >= this.visibleTargets.size()) {
                    break;
                }
                Target target = this.visibleTargets.get(index);
                int cellX = this.gridX + col * SLOT;
                int cellY = this.gridY + row * SLOT;
                boolean selected = target == this.selectedTarget;
                boolean hovered = mouseX >= cellX && mouseX < cellX + SLOT
                        && mouseY >= cellY && mouseY < cellY + SLOT;

                if (hovered) {
                    guiGraphics.fill(cellX, cellY, cellX + SLOT, cellY + SLOT, 0x33FFFFFF);
                } else if (selected) {
                    guiGraphics.fill(cellX, cellY, cellX + SLOT, cellY + SLOT, 0x553A4A66);
                }
                if (selected) {
                    drawBorder(guiGraphics, cellX, cellY, cellX + SLOT, cellY + SLOT, ACCENT);
                } else if (hovered) {
                    drawBorder(guiGraphics, cellX, cellY, cellX + SLOT, cellY + SLOT, 0xAAFFFFFF);
                }

                guiGraphics.renderItem(target.icon(), cellX + 1, cellY + 1);

                int marker = this.markerColor(target);
                if (marker >= 0) {
                    int markerX = cellX + SLOT - 5;
                    int markerY = cellY + SLOT - 5;
                    guiGraphics.fill(markerX - 1, markerY - 1, markerX + 4, markerY + 4, 0xDD000000);
                    guiGraphics.fill(markerX, markerY, markerX + 3, markerY + 3, 0xFF000000 | marker);
                }
            }
        }

        if (this.visibleTargets.isEmpty()) {
            Component empty;
            if (this.tab == Tab.ALL) {
                empty = Component.translatable("screen.smartlootsort.empty_all");
            } else {
                empty = Component.translatable(this.section == Section.ITEMS
                        ? "screen.smartlootsort.empty_configured"
                        : "screen.smartlootsort.empty_configured_blocks");
            }
            guiGraphics.drawCenteredString(this.font, empty, this.gridX + this.gridW / 2,
                    this.gridY + Math.max(4, this.gridH / 2 - 4), TEXT_DIM);
        }

        int totalRows = (this.visibleTargets.size() + this.gridCols - 1) / this.gridCols;
        if (totalRows > this.gridRows) {
            guiGraphics.fill(this.scrollX, this.scrollY, this.scrollX + this.scrollW,
                    this.scrollY + this.scrollH, 0x66000000);
            int thumbH = Math.max(12, (int) (this.scrollH * (this.gridRows / (float) totalRows)));
            int maxScroll = totalRows - this.gridRows;
            int thumbY = this.scrollY + (maxScroll <= 0 ? 0
                    : (int) ((this.scrollH - thumbH) * (this.scrollRow / (float) maxScroll)));
            guiGraphics.fill(this.scrollX, thumbY, this.scrollX + this.scrollW,
                    thumbY + thumbH, 0xFF5A6A82);
        }
    }

    private int markerColor(Target target) {
        if (target.section() == Section.ITEMS && target.item() != null) {
            return HighlightSettings.getMarkerColor(target.item());
        }
        HighlightEntry entry = HighlightSettings.getBlockEntry(target.id());
        if (entry != null) {
            return entry.isRemoved() ? -1 : entry.getColor();
        }
        return -1;
    }

    private void renderEditor(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Target target = this.selectedTarget;
        if (target == null) {
            return;
        }
        long now = Util.getMillis();
        boolean active = !this.draft.isRemoved();

        int headerSize = this.headerSize;
        int hx = this.editorInnerX;
        int hy = this.headerY;
        if (active) {
            float pulse = HighlightRenderer.pulseFactor(this.draft.getRarity(), now);
            int fill = ParticlePainter.argb(Math.round(0x66 * pulse), this.draft.getColor());
            int border = ParticlePainter.argb(Math.round(0xEE * pulse), this.draft.getColor());
            guiGraphics.fill(hx, hy, hx + headerSize, hy + headerSize, fill);
            drawBorder(guiGraphics, hx, hy, hx + headerSize, hy + headerSize, border);
        } else {
            guiGraphics.fill(hx, hy, hx + headerSize, hy + headerSize, 0x66000000);
            drawBorder(guiGraphics, hx, hy, hx + headerSize, hy + headerSize, 0xFF4A5568);
        }
        guiGraphics.renderItem(target.icon(), hx + 2, hy + 2);

        if (active && this.draft.getParticleOverride().shouldShowParticles(this.draft.getRarity())) {
            long seed = 0x5A17L + target.id().hashCode();
            ParticlePainter.drawSlotParticles(guiGraphics, hx + 2, hy + 2,
                    this.draft.getRarity().particleCount(), this.draft.getParticleStyle(),
                    this.draft.getColor(), seed, now);
        }

        int textX = hx + 24;
        int maxTextW = Math.max(12, this.editorInnerX + this.editorInnerW - textX);
        String targetName = target.icon().getHoverName().getString();
        guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(targetName, maxTextW),
                textX, hy + 1, 0xFFFFFFFF, false);

        if (now < this.feedbackUntil) {
            String line = this.font.plainSubstrByWidth(this.feedback.getString(), maxTextW);
            guiGraphics.drawString(this.font, line, textX, hy + 11, this.feedbackColor, false);
        } else if (!active) {
            Component line = Component.translatable("screen.smartlootsort.highlight_inactive");
            guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(line.getString(), maxTextW),
                    textX, hy + 11, TEXT_MUTED, false);
        } else {
            Component status = Component.translatable("screen.smartlootsort.item_active",
                    this.draft.getRarity().displayName(), formatHex(this.draft.getColor()));
            guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(status.getString(), maxTextW),
                    textX, hy + 11, 0xFF000000 | this.draft.getColor(), false);
        }

        if (!this.compactLayout) {
            this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.section_rarity"),
                    this.editorInnerX, this.rarityLabelY, this.editorInnerW);
            this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.section_color"),
                    this.editorInnerX, this.colorSectionY, this.editorInnerW);
            this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.section_effects"),
                    this.editorInnerX, this.effectsLabelY, this.editorInnerW);
            this.drawSectionLabel(guiGraphics, Component.translatable("screen.smartlootsort.section_actions"),
                    this.editorInnerX, this.actionsLabelY, this.editorInnerW);
        } else {
            guiGraphics.fill(this.editorInnerX, this.particleRowY - 1,
                    this.editorInnerX + this.editorInnerW, this.particleRowY, 0x22FFFFFF);
            guiGraphics.fill(this.editorInnerX, this.toggleAllRowY - 1,
                    this.editorInnerX + this.editorInnerW, this.toggleAllRowY, 0x22FFFFFF);
        }

        int colorLabelY = this.colorRowY + Math.max(0, (this.hexH - 8) / 2);
        if (this.compactLayout) {
            guiGraphics.drawString(this.font, Component.translatable("screen.smartlootsort.color"),
                    this.editorInnerX, colorLabelY, TEXT_MUTED, false);
        }
        guiGraphics.drawString(this.font, Component.translatable(this.compactLayout
                        ? "screen.smartlootsort.priority_short"
                        : "screen.smartlootsort.priority"),
                this.priorityLabelX, colorLabelY, TEXT_MUTED, false);
        int previewSize = this.compactLayout ? 10 : 12;
        guiGraphics.fill(this.previewX - 1, this.previewY - 1,
                this.previewX + previewSize + 1, this.previewY + previewSize + 1, 0xFF000000);
        guiGraphics.fill(this.previewX, this.previewY,
                this.previewX + previewSize, this.previewY + previewSize,
                0xFF000000 | this.draft.getColor());

        int step = this.swatchSize + this.swatchGap;
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = this.paletteX + i * step;
            int sy = this.paletteY;
            guiGraphics.fill(sx, sy, sx + this.swatchSize, sy + this.swatchSize,
                    0xFF000000 | PALETTE[i]);
            boolean current = (PALETTE[i] & 0xFFFFFF) == this.draft.getColor();
            boolean hovered = mouseX >= sx && mouseX < sx + this.swatchSize
                    && mouseY >= sy && mouseY < sy + this.swatchSize;
            if (current || hovered) {
                drawBorder(guiGraphics, sx, sy, sx + this.swatchSize, sy + this.swatchSize,
                        current ? ACCENT : 0xCCFFFFFF);
            }
        }
    }

    private void renderSelectionOutlines(GuiGraphics guiGraphics) {
        Button sectionButton = this.sectionButtons.get(this.section);
        if (sectionButton != null) {
            int right = sectionButton.getX() + sectionButton.getWidth();
            int bottom = sectionButton.getY() + sectionButton.getHeight();
            drawBorder(guiGraphics, sectionButton.getX(), sectionButton.getY(), right, bottom, ACCENT);
            guiGraphics.fill(sectionButton.getX() + 1, bottom - 2, right - 1, bottom, ACCENT);
        }
        drawToggleLed(guiGraphics, this.masterModButton, HighlightSettings.isModEnabled());
        drawToggleLed(guiGraphics, this.globalHighlightButton, HighlightSettings.isHighlightEnabled());
        drawToggleLed(guiGraphics, this.globalParticlesButton, HighlightSettings.isParticlesEnabled());
        drawToggleLed(guiGraphics, this.globalCursorButton, HighlightSettings.isCursorTrailEnabled());
        drawToggleLed(guiGraphics, this.globalSoundButton, HighlightSettings.isSoundEnabled());
        if (this.section == Section.AREAS) {
            Button areaButton = this.areaTabButtons.get(this.selectedArea);
            if (areaButton != null) {
                int right = areaButton.getX() + areaButton.getWidth();
                int bottom = areaButton.getY() + areaButton.getHeight();
                drawBorder(guiGraphics, areaButton.getX(), areaButton.getY(), right, bottom, ACCENT);
                guiGraphics.fill(areaButton.getX() + 1, bottom - 2, right - 1, bottom, ACCENT);
            }
            drawToggleLed(guiGraphics, this.areaHighlightButton,
                    HighlightSettings.isAreaHighlightEnabled(this.selectedArea));
            drawToggleLed(guiGraphics, this.areaParticlesButton,
                    HighlightSettings.isAreaParticlesEnabled(this.selectedArea));
            return;
        }
        if (!this.section.editor()) {
            return;
        }
        Button tabButton = this.tab == Tab.ALL ? this.tabAllButton : this.tabConfiguredButton;
        if (tabButton != null) {
            drawBorder(guiGraphics, tabButton.getX(), tabButton.getY(),
                    tabButton.getX() + tabButton.getWidth(),
                    tabButton.getY() + tabButton.getHeight(), ACCENT);
        }
        if (!this.draft.isRemoved()) {
            Button rarityButton = this.rarityButtons.get(this.draft.getRarity());
            if (rarityButton != null) {
                int color = 0xFF000000 | this.draft.getRarity().defaultColor();
                drawBorder(guiGraphics, rarityButton.getX(), rarityButton.getY(),
                        rarityButton.getX() + rarityButton.getWidth(),
                        rarityButton.getY() + rarityButton.getHeight(), color);
            }
            drawToggleLed(guiGraphics, this.beamButton, this.draft.isLootBeam());
            drawToggleLed(guiGraphics, this.soundButton, this.draft.isLootSound());
        }
        if (this.saveButton != null && this.saveButton.active) {
            drawBorder(guiGraphics, this.saveButton.getX(), this.saveButton.getY(),
                    this.saveButton.getX() + this.saveButton.getWidth(),
                    this.saveButton.getY() + this.saveButton.getHeight(), ACCENT);
        }
    }

    private static void drawToggleLed(GuiGraphics guiGraphics, @Nullable Button button, boolean on) {
        if (button == null) {
            return;
        }
        int x = button.getX() + 5;
        int y = button.getY() + button.getHeight() / 2 - 2;
        guiGraphics.fill(x - 1, y - 1, x + 4, y + 4, 0xCC000000);
        guiGraphics.fill(x, y, x + 3, y + 3, on ? 0xFF63D47A : 0xFF8A5A66);
    }

    private void updateHoverTooltip(int mouseX, int mouseY) {
        Target hovered = this.targetAt(mouseX, mouseY);
        if (hovered != null) {
            this.setTooltipForNextRenderPass(Component.translatable("screen.smartlootsort.item_tooltip",
                    hovered.icon().getHoverName(), hovered.id().toString()));
            return;
        }
        int color = this.swatchColorAt(mouseX, mouseY);
        if (color >= 0) {
            this.setTooltipForNextRenderPass(Component.literal(formatHex(color)));
        }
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

    private static void drawBorder(GuiGraphics guiGraphics, int left, int top, int right, int bottom, int color) {
        guiGraphics.fill(left, top, right, top + 1, color);
        guiGraphics.fill(left, bottom - 1, right, bottom, color);
        guiGraphics.fill(left, top, left + 1, bottom, color);
        guiGraphics.fill(right - 1, top, right, bottom, color);
    }

    private static String formatHex(int color) {
        return String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
    }

    private record Target(Section section, ResourceLocation id, @Nullable Item item,
            @Nullable Block block, ItemStack icon, String searchName, String searchId) {
    }

    private enum Tab {
        ALL,
        CONFIGURED
    }

    private enum Section {
        ITEMS("screen.smartlootsort.tab_items"),
        BLOCKS("screen.smartlootsort.tab_blocks"),
        AREAS("screen.smartlootsort.tab_areas"),
        SORT("screen.smartlootsort.tab_sort"),
        PRESETS("screen.smartlootsort.tab_presets"),
        GENERAL("screen.smartlootsort.tab_general");

        private final String translationKey;

        Section(String translationKey) {
            this.translationKey = translationKey;
        }

        private boolean editor() {
            return this == ITEMS || this == BLOCKS;
        }

        private Component displayName() {
            return Component.translatable(this.translationKey);
        }
    }
}
