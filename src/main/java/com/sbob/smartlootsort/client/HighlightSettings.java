package com.sbob.smartlootsort.client;

import com.sbob.smartlootsort.LootHighlighter;
import com.sbob.smartlootsort.SmartLootSortMod;
import com.sbob.smartlootsort.SortMode;
import com.sbob.smartlootsort.SortRule;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Client-only persistence and lookup for highlight configuration, global toggles,
 * per-item and per-block presets, particle settings, sorting mode, slot locks and limits.
 *
 * <p>Resolved visual settings are kept in {@link #ITEM_CACHE} / {@link #BLOCK_CACHE}
 * and only recomputed after a configuration change or preset load.
 */
public final class HighlightSettings {
    private static final String FILE_NAME = "smartlootsort-client.properties";
    private static final String KEY_HIGHLIGHT = "highlight_enabled";
    private static final String KEY_PARTICLES = "particles_enabled";
    private static final String KEY_CURSOR_TRAIL = "cursor_trail_enabled";
    private static final String KEY_SOUNDS = "sounds_enabled";
    private static final String KEY_MOD_ENABLED = "mod_enabled";
    private static final String KEY_MAX_DISTANCE = "max_effect_distance";
    private static final String KEY_MAX_ITEMS = "max_active_items";
    private static final String KEY_MAX_BLOCKS = "max_active_blocks";
    private static final String KEY_SORT_MODE = "sort_mode";
    private static final String KEY_LOCKED_SLOTS = "locked_slots";
    private static final String AREA_PARTICLES_PREFIX = "particles_";
    private static final String AREA_COUNT_PREFIX = "particles_count_";
    private static final String AREA_HIGHLIGHT_PREFIX = "highlight_";
    private static final String ITEM_PREFIX = "item.";
    private static final String BLOCK_PREFIX = "block.";
    private static final int AUTO_AREA_PARTICLE_COUNT = 0;
    public static final int MAX_AREA_PARTICLE_COUNT = 15;
    private static final int CURSOR_AUTO_PARTICLE_COUNT = 6;

    public static final int MIN_EFFECT_DISTANCE = 8;
    public static final int MAX_EFFECT_DISTANCE = 64;
    public static final int DEFAULT_EFFECT_DISTANCE = 24;
    public static final int MIN_ACTIVE_ITEMS = 10;
    public static final int MAX_ACTIVE_ITEMS = 150;
    public static final int DEFAULT_ACTIVE_ITEMS = 40;
    public static final int MIN_ACTIVE_BLOCKS = 10;
    public static final int MAX_ACTIVE_BLOCKS = 200;
    public static final int DEFAULT_ACTIVE_BLOCKS = 60;
    public static final int MAIN_INVENTORY_MIN_SLOT = 9;
    public static final int MAIN_INVENTORY_MAX_SLOT = 35;

    private static final Map<ResourceLocation, HighlightEntry> ENTRIES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, HighlightEntry> BLOCK_ENTRIES = new LinkedHashMap<>();
    private static final EnumMap<ParticleArea, Boolean> AREA_PARTICLES = new EnumMap<>(ParticleArea.class);
    private static final EnumMap<ParticleArea, Boolean> AREA_HIGHLIGHTS = new EnumMap<>(ParticleArea.class);
    private static final EnumMap<ParticleArea, Integer> AREA_PARTICLE_COUNTS = new EnumMap<>(ParticleArea.class);
    private static final Set<Integer> LOCKED_SLOTS = new TreeSet<>();

    /** Fast render/tick lookup caches. Cleared only when settings or presets change. */
    private static final Map<Item, VisualConfig> ITEM_CACHE = new IdentityHashMap<>();
    private static final Map<Block, VisualConfig> BLOCK_CACHE = new HashMap<>();
    private static long cacheRevision;

    static {
        for (ParticleArea area : ParticleArea.values()) {
            AREA_PARTICLES.put(area, Boolean.TRUE);
            AREA_HIGHLIGHTS.put(area, Boolean.TRUE);
            AREA_PARTICLE_COUNTS.put(area, AUTO_AREA_PARTICLE_COUNT);
        }
    }

    private static boolean loaded;
    private static boolean modEnabled = true;
    private static boolean highlightEnabled = true;
    private static boolean particlesEnabled = true;
    private static boolean cursorTrailEnabled = true;
    private static boolean soundEnabled = true;
    private static int maxEffectDistance = DEFAULT_EFFECT_DISTANCE;
    private static int maxActiveItems = DEFAULT_ACTIVE_ITEMS;
    private static int maxActiveBlocks = DEFAULT_ACTIVE_BLOCKS;
    private static SortMode sortMode = SortMode.STANDARD;

    private HighlightSettings() {
    }

    public static boolean isModEnabled() {
        ensureLoaded();
        return modEnabled;
    }

    /** Whether visual effects may be shown for items and blocks right now. */
    public static boolean areEffectsActive() {
        ensureLoaded();
        return modEnabled;
    }

    public static boolean toggleModEnabled() {
        ensureLoaded();
        modEnabled = !modEnabled;
        invalidateLookupCaches();
        save();
        return modEnabled;
    }

    public static void setModEnabled(boolean enabled) {
        ensureLoaded();
        if (modEnabled != enabled) {
            modEnabled = enabled;
            invalidateLookupCaches();
            save();
        }
    }

    public static boolean isHighlightEnabled() {
        ensureLoaded();
        return highlightEnabled;
    }

    public static boolean toggleHighlight() {
        ensureLoaded();
        highlightEnabled = !highlightEnabled;
        save();
        return highlightEnabled;
    }

    public static void setHighlightEnabled(boolean enabled) {
        ensureLoaded();
        if (highlightEnabled != enabled) {
            highlightEnabled = enabled;
            save();
        }
    }

    public static boolean isParticlesEnabled() {
        ensureLoaded();
        return particlesEnabled;
    }

    public static boolean toggleParticles() {
        ensureLoaded();
        particlesEnabled = !particlesEnabled;
        save();
        return particlesEnabled;
    }

    public static void setParticlesEnabled(boolean enabled) {
        ensureLoaded();
        if (particlesEnabled != enabled) {
            particlesEnabled = enabled;
            save();
        }
    }

    public static boolean isCursorTrailEnabled() {
        ensureLoaded();
        return cursorTrailEnabled;
    }

    public static boolean toggleCursorTrail() {
        ensureLoaded();
        cursorTrailEnabled = !cursorTrailEnabled;
        save();
        return cursorTrailEnabled;
    }

    public static void setCursorTrailEnabled(boolean enabled) {
        ensureLoaded();
        if (cursorTrailEnabled != enabled) {
            cursorTrailEnabled = enabled;
            save();
        }
    }

    public static boolean isSoundEnabled() {
        ensureLoaded();
        return soundEnabled;
    }

    public static boolean toggleSound() {
        ensureLoaded();
        soundEnabled = !soundEnabled;
        save();
        return soundEnabled;
    }

    public static void setSoundEnabled(boolean enabled) {
        ensureLoaded();
        if (soundEnabled != enabled) {
            soundEnabled = enabled;
            save();
        }
    }

    public static int getMaxEffectDistance() {
        ensureLoaded();
        return maxEffectDistance;
    }

    public static void setMaxEffectDistance(int distance) {
        ensureLoaded();
        int clamped = clampEffectDistance(distance);
        if (maxEffectDistance != clamped) {
            maxEffectDistance = clamped;
            invalidateLookupCaches();
            save();
        }
    }

    public static int getMaxActiveItems() {
        ensureLoaded();
        return maxActiveItems;
    }

    public static void setMaxActiveItems(int limit) {
        ensureLoaded();
        int clamped = clampMaxActiveItems(limit);
        if (maxActiveItems != clamped) {
            maxActiveItems = clamped;
            save();
        }
    }

    public static int getMaxActiveBlocks() {
        ensureLoaded();
        return maxActiveBlocks;
    }

    public static void setMaxActiveBlocks(int limit) {
        ensureLoaded();
        int clamped = clampMaxActiveBlocks(limit);
        if (maxActiveBlocks != clamped) {
            maxActiveBlocks = clamped;
            invalidateLookupCaches();
            save();
        }
    }

    public static SortMode getSortMode() {
        ensureLoaded();
        return sortMode;
    }

    public static SortMode toggleSortMode() {
        ensureLoaded();
        sortMode = sortMode.next();
        save();
        return sortMode;
    }

    public static void setSortMode(SortMode mode) {
        ensureLoaded();
        SortMode next = mode == null ? SortMode.STANDARD : mode;
        if (sortMode != next) {
            sortMode = next;
            save();
        }
    }

    public static boolean isMainInventorySlot(int containerSlot) {
        return containerSlot >= MAIN_INVENTORY_MIN_SLOT && containerSlot <= MAIN_INVENTORY_MAX_SLOT;
    }

    public static boolean isSlotLocked(int containerSlot) {
        ensureLoaded();
        return isMainInventorySlot(containerSlot) && LOCKED_SLOTS.contains(containerSlot);
    }

    public static boolean toggleSlotLocked(int containerSlot) {
        if (!isMainInventorySlot(containerSlot)) {
            return false;
        }
        ensureLoaded();
        boolean locked;
        if (LOCKED_SLOTS.contains(containerSlot)) {
            LOCKED_SLOTS.remove(containerSlot);
            locked = false;
        } else {
            LOCKED_SLOTS.add(containerSlot);
            locked = true;
        }
        save();
        return locked;
    }

    public static void setSlotLocked(int containerSlot, boolean locked) {
        if (!isMainInventorySlot(containerSlot)) {
            return;
        }
        ensureLoaded();
        boolean changed = locked ? LOCKED_SLOTS.add(containerSlot) : LOCKED_SLOTS.remove(containerSlot);
        if (changed) {
            save();
        }
    }

    public static Set<Integer> getLockedSlots() {
        ensureLoaded();
        return Collections.unmodifiableSet(new TreeSet<>(LOCKED_SLOTS));
    }

    public static void clearLockedSlots() {
        ensureLoaded();
        if (!LOCKED_SLOTS.isEmpty()) {
            LOCKED_SLOTS.clear();
            save();
        }
    }

    /** Client-side sorting rules sent with a sort request. */
    public static Map<ResourceLocation, SortRule> getSortRules() {
        ensureLoaded();
        Map<ResourceLocation, SortRule> rules = new LinkedHashMap<>();
        for (HighlightEntry entry : ENTRIES.values()) {
            rules.put(entry.getItemId(), new SortRule(entry.getItemId(), !entry.isRemoved(),
                    entry.getSortPriority(), entry.getRarity().ordinal()));
        }
        return rules;
    }

    public static boolean isAreaHighlightEnabled(ParticleArea area) {
        if (area == null || !area.hasSlotHighlight()) {
            return true;
        }
        ensureLoaded();
        return AREA_HIGHLIGHTS.get(area);
    }

    public static boolean toggleAreaHighlight(ParticleArea area) {
        if (area == null || !area.hasSlotHighlight()) {
            return true;
        }
        ensureLoaded();
        boolean next = !AREA_HIGHLIGHTS.get(area);
        AREA_HIGHLIGHTS.put(area, next);
        save();
        return next;
    }

    public static void setAreaHighlightEnabled(ParticleArea area, boolean enabled) {
        if (area == null || !area.hasSlotHighlight()) {
            return;
        }
        ensureLoaded();
        if (AREA_HIGHLIGHTS.get(area) != enabled) {
            AREA_HIGHLIGHTS.put(area, enabled);
            save();
        }
    }

    public static boolean isAreaParticlesEnabled(ParticleArea area) {
        if (area == null) {
            return false;
        }
        if (area == ParticleArea.CURSOR) {
            return isCursorTrailEnabled();
        }
        ensureLoaded();
        return AREA_PARTICLES.get(area);
    }

    public static boolean toggleAreaParticles(ParticleArea area) {
        if (area == null) {
            return false;
        }
        if (area == ParticleArea.CURSOR) {
            return toggleCursorTrail();
        }
        ensureLoaded();
        boolean next = !AREA_PARTICLES.get(area);
        AREA_PARTICLES.put(area, next);
        save();
        return next;
    }

    public static void setAreaParticlesEnabled(ParticleArea area, boolean enabled) {
        if (area == null) {
            return;
        }
        if (area == ParticleArea.CURSOR) {
            setCursorTrailEnabled(enabled);
            return;
        }
        ensureLoaded();
        if (AREA_PARTICLES.get(area) != enabled) {
            AREA_PARTICLES.put(area, enabled);
            save();
        }
    }

    /** Returns the per-area particle count override, or {@code 0} for automatic (rarity-based). */
    public static int getAreaParticleCount(ParticleArea area) {
        if (area == null) {
            return AUTO_AREA_PARTICLE_COUNT;
        }
        ensureLoaded();
        return clampAreaParticleCount(AREA_PARTICLE_COUNTS.get(area));
    }

    public static void setAreaParticleCount(ParticleArea area, int count) {
        if (area == null) {
            return;
        }
        ensureLoaded();
        int clamped = clampAreaParticleCount(count);
        if (AREA_PARTICLE_COUNTS.get(area) != clamped) {
            AREA_PARTICLE_COUNTS.put(area, clamped);
            save();
        }
    }

    private static int clampAreaParticleCount(int count) {
        return Math.max(AUTO_AREA_PARTICLE_COUNT, Math.min(MAX_AREA_PARTICLE_COUNT, count));
    }

    /**
     * Resolves how many particles are drawn for an item in the given area. A custom count
     * of 1..{@value #MAX_AREA_PARTICLE_COUNT} overrides the rarity preset; 0 keeps the
     * automatic rarity-based count.
     */
    public static int resolveAreaParticleCount(ParticleArea area, @Nullable HighlightRarity rarity) {
        int custom = getAreaParticleCount(area);
        if (custom > 0) {
            return custom;
        }
        if (area == ParticleArea.CURSOR) {
            return CURSOR_AUTO_PARTICLE_COUNT;
        }
        return rarity == null ? HighlightRarity.COMMON.particleCount() : rarity.particleCount();
    }

    public static ResourceLocation itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    public static ResourceLocation blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    // ------------------------------------------------------------------
    // Item entries
    // ------------------------------------------------------------------

    /** Returns a copy of the explicitly saved entry (including a removal marker), or {@code null}. */
    @Nullable
    public static HighlightEntry getEntry(ResourceLocation itemId) {
        ensureLoaded();
        HighlightEntry entry = ENTRIES.get(itemId);
        return entry == null ? null : entry.copy();
    }

    @Nullable
    public static HighlightEntry getEntry(Item item) {
        return getEntry(itemId(item));
    }

    public static void putEntry(HighlightEntry entry) {
        ensureLoaded();
        ENTRIES.put(entry.getItemId(), entry.copy());
        invalidateLookupCaches();
        save();
    }

    /**
     * Removes the highlight from an item. If the item also has an automatic rarity highlight,
     * a removal marker is stored so that the automatic highlight is suppressed as well.
     */
    public static void deleteHighlight(ResourceLocation itemId, boolean suppressAutomatic) {
        ensureLoaded();
        if (suppressAutomatic) {
            ENTRIES.put(itemId, HighlightEntry.inactive(itemId));
        } else {
            ENTRIES.remove(itemId);
        }
        invalidateLookupCaches();
        save();
    }

    public static Set<ResourceLocation> getConfiguredItemIds() {
        ensureLoaded();
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (HighlightEntry entry : ENTRIES.values()) {
            if (!entry.isRemoved()) {
                ids.add(entry.getItemId());
            }
        }
        return ids;
    }

    public static int getConfiguredCount() {
        ensureLoaded();
        int count = 0;
        for (HighlightEntry entry : ENTRIES.values()) {
            if (!entry.isRemoved()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Enables or disables highlight, particles, loot beam and loot sound for every saved
     * item entry, then saves and resets the visual caches.
     */
    public static void setAllItemsEffectsEnabled(boolean enabled) {
        ensureLoaded();
        for (HighlightEntry entry : ENTRIES.values()) {
            entry.setAllEffectsEnabled(enabled);
        }
        invalidateLookupCaches();
        save();
    }

    // ------------------------------------------------------------------
    // Block entries
    // ------------------------------------------------------------------

    @Nullable
    public static HighlightEntry getBlockEntry(ResourceLocation blockId) {
        ensureLoaded();
        HighlightEntry entry = BLOCK_ENTRIES.get(blockId);
        return entry == null ? null : entry.copy();
    }

    @Nullable
    public static HighlightEntry getBlockEntry(Block block) {
        return block == null ? null : getBlockEntry(blockId(block));
    }

    public static void putBlockEntry(HighlightEntry entry) {
        ensureLoaded();
        BLOCK_ENTRIES.put(entry.getItemId(), entry.copy());
        invalidateLookupCaches();
        save();
    }

    public static void deleteBlockHighlight(ResourceLocation blockId) {
        ensureLoaded();
        BLOCK_ENTRIES.remove(blockId);
        invalidateLookupCaches();
        save();
    }

    public static Set<ResourceLocation> getConfiguredBlockIds() {
        ensureLoaded();
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (HighlightEntry entry : BLOCK_ENTRIES.values()) {
            if (!entry.isRemoved()) {
                ids.add(entry.getItemId());
            }
        }
        return ids;
    }

    public static int getConfiguredBlockCount() {
        ensureLoaded();
        int count = 0;
        for (HighlightEntry entry : BLOCK_ENTRIES.values()) {
            if (!entry.isRemoved()) {
                count++;
            }
        }
        return count;
    }

    public static HighlightEntry getEffectiveBlockEntry(Block block) {
        ensureLoaded();
        ResourceLocation id = blockId(block);
        HighlightEntry explicit = BLOCK_ENTRIES.get(id);
        if (explicit != null) {
            return explicit.copy();
        }
        HighlightEntry entry = HighlightEntry.inactive(id);
        entry.setRarity(HighlightRarity.COMMON);
        entry.setParticleStyle(ParticleStyle.SPARKS);
        entry.setParticlePattern(ParticlePattern.SPARKS);
        return entry;
    }

    public static void setAllBlocksEffectsEnabled(boolean enabled) {
        ensureLoaded();
        for (HighlightEntry entry : BLOCK_ENTRIES.values()) {
            entry.setAllEffectsEnabled(enabled);
        }
        invalidateLookupCaches();
        save();
    }

    // ------------------------------------------------------------------
    // Resolved configuration and caches
    // ------------------------------------------------------------------

    @Nullable
    public static HighlightRarity getAutomaticRarity(Item item) {
        if (item == null || item == Items.AIR) {
            return null;
        }
        return HighlightRarity.fromAutoTier(LootHighlighter.getItemTier(new ItemStack(item)));
    }

    @Nullable
    public static HighlightEntry getAutomaticEntry(Item item) {
        HighlightRarity rarity = getAutomaticRarity(item);
        if (rarity == null) {
            return null;
        }
        return HighlightEntry.active(itemId(item), rarity);
    }

    /**
     * Returns the entry shown in the editor for an item: the explicit saved config if present,
     * otherwise the automatic rarity preset, otherwise an inactive entry.
     */
    public static HighlightEntry getEffectiveEntry(Item item) {
        ensureLoaded();
        ResourceLocation id = itemId(item);
        HighlightEntry explicit = ENTRIES.get(id);
        if (explicit != null) {
            return explicit.copy();
        }
        HighlightEntry automatic = getAutomaticEntry(item);
        if (automatic != null) {
            return automatic;
        }
        return HighlightEntry.inactive(id);
    }

    /** Fast cached lookup used by all renderers and tick handlers. Never returns {@code null}. */
    public static VisualConfig getItemConfig(Item item) {
        ensureLoaded();
        if (item == null || item == Items.AIR) {
            return VisualConfig.NONE;
        }
        VisualConfig cached = ITEM_CACHE.get(item);
        if (cached != null) {
            return cached;
        }
        VisualConfig computed = computeItemConfig(item);
        ITEM_CACHE.put(item, computed);
        return computed;
    }

    public static VisualConfig getItemConfig(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return VisualConfig.NONE;
        }
        return getItemConfig(stack.getItem());
    }

    private static VisualConfig computeItemConfig(Item item) {
        ResourceLocation id = itemId(item);
        HighlightEntry entry = ENTRIES.get(id);
        if (entry != null) {
            if (entry.isRemoved()) {
                return VisualConfig.NONE;
            }
            HighlightRarity rarity = entry.getRarity();
            return new VisualConfig(true,
                    entry.getParticleOverride().shouldShowParticles(rarity), true,
                    entry.getSortPriority(), rarity, entry.getColor(), entry.getParticleStyle(),
                    entry.getParticlePattern(), entry.isLootBeam(), entry.getBeamHeight(),
                    entry.isLootSound(), entry.getLootSoundType(), entry.getLootSoundPitch());
        }

        HighlightRarity automatic = HighlightRarity.fromAutoTier(
                LootHighlighter.getItemTier(new ItemStack(item)));
        if (automatic != null) {
            return new VisualConfig(true, true, true, 0, automatic, automatic.defaultColor(),
                    automatic.defaultParticleStyle(), automatic.defaultParticlePattern(),
                    automatic.defaultLootBeam(), automatic.defaultBeamHeight(),
                    automatic.defaultLootSound(), automatic.defaultLootSoundType(),
                    automatic.defaultLootSoundPitch());
        }

        HighlightRarity common = HighlightRarity.COMMON;
        return new VisualConfig(false, true, false, 0, common, common.defaultColor(),
                common.defaultParticleStyle(), common.defaultParticlePattern(), false,
                common.defaultBeamHeight(), false, common.defaultLootSoundType(),
                common.defaultLootSoundPitch());
    }

    /**
     * Fast cached lookup for blocks. Returns {@code null} when the block has no active
     * configuration (or its highlight was disabled).
     */
    @Nullable
    public static VisualConfig getBlockConfig(Block block) {
        if (block == null || block == Blocks.AIR) {
            return null;
        }
        ensureLoaded();
        VisualConfig cached = BLOCK_CACHE.get(block);
        if (cached != null) {
            return cached == VisualConfig.NONE ? null : cached;
        }
        VisualConfig computed = computeBlockConfig(block);
        BLOCK_CACHE.put(block, computed);
        return computed == VisualConfig.NONE ? null : computed;
    }

    private static VisualConfig computeBlockConfig(Block block) {
        HighlightEntry entry = BLOCK_ENTRIES.get(blockId(block));
        if (entry == null || entry.isRemoved()) {
            return VisualConfig.NONE;
        }
        HighlightRarity rarity = entry.getRarity();
        return new VisualConfig(true, entry.getParticleOverride().shouldShowParticles(rarity),
                true, entry.getSortPriority(), rarity, entry.getColor(), entry.getParticleStyle(),
                entry.getParticlePattern(), entry.isLootBeam(), entry.getBeamHeight(),
                entry.isLootSound(), entry.getLootSoundType(), entry.getLootSoundPitch());
    }

    /** Clears the lookup caches and advances the revision used by the block scanner. */
    public static void invalidateLookupCaches() {
        ITEM_CACHE.clear();
        BLOCK_CACHE.clear();
        cacheRevision++;
    }

    /** Public alias used after loading a preset or editing settings. */
    public static void resetVisualCache() {
        invalidateLookupCaches();
    }

    public static long getCacheRevision() {
        return cacheRevision;
    }

    /**
     * Resolves the effective highlight for a stack. Returns {@code null} when neither an explicit
     * active highlight nor an automatic rarity applies, or when the highlight was removed.
     */
    @Nullable
    public static ResolvedHighlight resolve(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        VisualConfig config = getItemConfig(stack.getItem());
        return config.highlightActive() ? config.toResolved() : null;
    }

    /**
     * Resolves the particle effect for a stack independently of the highlight overlay toggle.
     * Configured and automatically ranked items use their rarity; every other item falls back
     * to Common sparks, so all items emit particles even at the lowest rarity. Removed entries
     * and items with the per-item particle override set to OFF return {@code null}.
     */
    @Nullable
    public static ResolvedHighlight resolveParticles(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        VisualConfig config = getItemConfig(stack.getItem());
        return config.particlesActive() ? config.toResolved() : null;
    }

    /**
     * Returns the marker color for an item in the picker, or {@code -1} when it has no active highlight.
     */
    public static int getMarkerColor(Item item) {
        ensureLoaded();
        ResourceLocation id = itemId(item);
        HighlightEntry explicit = ENTRIES.get(id);
        if (explicit != null) {
            return explicit.isRemoved() ? -1 : explicit.getColor();
        }
        HighlightRarity automatic = getAutomaticRarity(item);
        return automatic == null ? -1 : automatic.defaultColor();
    }

    // ------------------------------------------------------------------
    // Snapshots for presets
    // ------------------------------------------------------------------

    public record Snapshot(
            boolean modEnabled,
            boolean highlightEnabled,
            boolean particlesEnabled,
            boolean cursorTrailEnabled,
            boolean soundEnabled,
            int maxEffectDistance,
            int maxActiveItems,
            int maxActiveBlocks,
            SortMode sortMode,
            Set<Integer> lockedSlots,
            Map<ParticleArea, Boolean> areaParticles,
            Map<ParticleArea, Boolean> areaHighlights,
            Map<ParticleArea, Integer> areaParticleCounts,
            Map<ResourceLocation, HighlightEntry> items,
            Map<ResourceLocation, HighlightEntry> blocks) {
    }

    /** Snapshot with all defaults and no configured entries, used for optional preset fields. */
    public static Snapshot defaultSnapshot() {
        EnumMap<ParticleArea, Boolean> areaParticles = new EnumMap<>(ParticleArea.class);
        EnumMap<ParticleArea, Boolean> areaHighlights = new EnumMap<>(ParticleArea.class);
        EnumMap<ParticleArea, Integer> areaCounts = new EnumMap<>(ParticleArea.class);
        for (ParticleArea area : ParticleArea.values()) {
            areaParticles.put(area, Boolean.TRUE);
            areaHighlights.put(area, Boolean.TRUE);
            areaCounts.put(area, AUTO_AREA_PARTICLE_COUNT);
        }
        return new Snapshot(true, true, true, true, true, DEFAULT_EFFECT_DISTANCE,
                DEFAULT_ACTIVE_ITEMS, DEFAULT_ACTIVE_BLOCKS, SortMode.STANDARD, new TreeSet<>(),
                areaParticles, areaHighlights, areaCounts, new LinkedHashMap<>(), new LinkedHashMap<>());
    }

    public static Snapshot createSnapshot() {
        ensureLoaded();
        EnumMap<ParticleArea, Boolean> areaParticles = new EnumMap<>(ParticleArea.class);
        EnumMap<ParticleArea, Boolean> areaHighlights = new EnumMap<>(ParticleArea.class);
        EnumMap<ParticleArea, Integer> areaCounts = new EnumMap<>(ParticleArea.class);
        for (ParticleArea area : ParticleArea.values()) {
            areaParticles.put(area, AREA_PARTICLES.get(area));
            areaHighlights.put(area, AREA_HIGHLIGHTS.get(area));
            areaCounts.put(area, AREA_PARTICLE_COUNTS.get(area));
        }
        Map<ResourceLocation, HighlightEntry> items = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, HighlightEntry> entry : ENTRIES.entrySet()) {
            items.put(entry.getKey(), entry.getValue().copy());
        }
        Map<ResourceLocation, HighlightEntry> blocks = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, HighlightEntry> entry : BLOCK_ENTRIES.entrySet()) {
            blocks.put(entry.getKey(), entry.getValue().copy());
        }
        return new Snapshot(modEnabled, highlightEnabled, particlesEnabled, cursorTrailEnabled,
                soundEnabled, maxEffectDistance, maxActiveItems, maxActiveBlocks, sortMode,
                new TreeSet<>(LOCKED_SLOTS), areaParticles, areaHighlights, areaCounts, items, blocks);
    }

    /** Applies a validated snapshot atomically, saves the config and resets all caches. */
    public static void applySnapshot(Snapshot snapshot) {
        ensureLoaded();
        modEnabled = snapshot.modEnabled();
        highlightEnabled = snapshot.highlightEnabled();
        particlesEnabled = snapshot.particlesEnabled();
        cursorTrailEnabled = snapshot.cursorTrailEnabled();
        soundEnabled = snapshot.soundEnabled();
        maxEffectDistance = clampEffectDistance(snapshot.maxEffectDistance());
        maxActiveItems = clampMaxActiveItems(snapshot.maxActiveItems());
        maxActiveBlocks = clampMaxActiveBlocks(snapshot.maxActiveBlocks());
        sortMode = snapshot.sortMode() == null ? SortMode.STANDARD : snapshot.sortMode();
        LOCKED_SLOTS.clear();
        for (Integer slot : snapshot.lockedSlots()) {
            if (slot != null && isMainInventorySlot(slot)) {
                LOCKED_SLOTS.add(slot);
            }
        }
        for (ParticleArea area : ParticleArea.values()) {
            AREA_PARTICLES.put(area, snapshot.areaParticles().getOrDefault(area, Boolean.TRUE));
            AREA_HIGHLIGHTS.put(area, snapshot.areaHighlights().getOrDefault(area, Boolean.TRUE));
            AREA_PARTICLE_COUNTS.put(area, clampAreaParticleCount(
                    snapshot.areaParticleCounts().getOrDefault(area, AUTO_AREA_PARTICLE_COUNT)));
        }
        ENTRIES.clear();
        for (Map.Entry<ResourceLocation, HighlightEntry> entry : snapshot.items().entrySet()) {
            HighlightEntry copy = entry.getValue().copy();
            // Keep the key and the entry id consistent even for hand-edited presets.
            if (copy.getItemId().equals(entry.getKey())) {
                ENTRIES.put(entry.getKey(), copy);
            }
        }
        BLOCK_ENTRIES.clear();
        for (Map.Entry<ResourceLocation, HighlightEntry> entry : snapshot.blocks().entrySet()) {
            HighlightEntry copy = entry.getValue().copy();
            if (copy.getItemId().equals(entry.getKey())) {
                BLOCK_ENTRIES.put(entry.getKey(), copy);
            }
        }
        invalidateLookupCaches();
        save();
    }

    public static int clampEffectDistance(int value) {
        return Math.max(MIN_EFFECT_DISTANCE, Math.min(MAX_EFFECT_DISTANCE, value));
    }

    public static int clampMaxActiveItems(int value) {
        return Math.max(MIN_ACTIVE_ITEMS, Math.min(MAX_ACTIVE_ITEMS, value));
    }

    public static int clampMaxActiveBlocks(int value) {
        return Math.max(MIN_ACTIVE_BLOCKS, Math.min(MAX_ACTIVE_BLOCKS, value));
    }

    public static int clampAreaParticleCountPublic(int count) {
        return clampAreaParticleCount(count);
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    private static Path configPath() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;

        Path path = configPath();
        if (!Files.isRegularFile(path)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            properties.load(in);
        } catch (IOException | IllegalArgumentException e) {
            SmartLootSortMod.LOGGER.warn("Could not read client settings from {}", path, e);
            return;
        }

        modEnabled = readBoolean(properties, KEY_MOD_ENABLED, modEnabled);
        highlightEnabled = readBoolean(properties, KEY_HIGHLIGHT, highlightEnabled);
        particlesEnabled = readBoolean(properties, KEY_PARTICLES, particlesEnabled);
        cursorTrailEnabled = readBoolean(properties, KEY_CURSOR_TRAIL, cursorTrailEnabled);
        soundEnabled = readBoolean(properties, KEY_SOUNDS, soundEnabled);
        maxEffectDistance = clampEffectDistance(readInt(properties, KEY_MAX_DISTANCE, maxEffectDistance));
        maxActiveItems = clampMaxActiveItems(readInt(properties, KEY_MAX_ITEMS, maxActiveItems));
        maxActiveBlocks = clampMaxActiveBlocks(readInt(properties, KEY_MAX_BLOCKS, maxActiveBlocks));
        sortMode = SortMode.byName(properties.getProperty(KEY_SORT_MODE), sortMode);
        for (ParticleArea area : ParticleArea.values()) {
            if (area != ParticleArea.CURSOR) {
                AREA_PARTICLES.put(area, readBoolean(properties,
                        AREA_PARTICLES_PREFIX + area.key(), AREA_PARTICLES.get(area)));
            }
            if (area.hasSlotHighlight()) {
                AREA_HIGHLIGHTS.put(area, readBoolean(properties,
                        AREA_HIGHLIGHT_PREFIX + area.key(), AREA_HIGHLIGHTS.get(area)));
            }
            AREA_PARTICLE_COUNTS.put(area, clampAreaParticleCount(readInt(properties,
                    AREA_COUNT_PREFIX + area.key(), AREA_PARTICLE_COUNTS.get(area))));
        }

        LOCKED_SLOTS.clear();
        String lockedText = properties.getProperty(KEY_LOCKED_SLOTS, "");
        for (String token : lockedText.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                int slot = Integer.parseInt(trimmed);
                if (isMainInventorySlot(slot)) {
                    LOCKED_SLOTS.add(slot);
                }
            } catch (NumberFormatException ignored) {
                SmartLootSortMod.LOGGER.warn("Ignoring invalid locked slot '{}'", trimmed);
            }
        }

        ENTRIES.clear();
        BLOCK_ENTRIES.clear();
        for (String key : properties.stringPropertyNames()) {
            if (key.startsWith(ITEM_PREFIX)) {
                loadEntry(properties, key, ITEM_PREFIX, ENTRIES);
            } else if (key.startsWith(BLOCK_PREFIX)) {
                loadEntry(properties, key, BLOCK_PREFIX, BLOCK_ENTRIES);
            }
        }
        invalidateLookupCaches();
    }

    private static void loadEntry(Properties properties, String key, String prefix,
            Map<ResourceLocation, HighlightEntry> target) {
        String idText = key.substring(prefix.length());
        ResourceLocation id = ResourceLocation.tryParse(idText);
        if (id == null) {
            SmartLootSortMod.LOGGER.warn("Ignoring highlight entry with invalid id: {}", idText);
            return;
        }
        HighlightEntry entry = parseEntry(id, properties.getProperty(key));
        if (entry != null) {
            target.put(id, entry);
        }
    }

    private static boolean readBoolean(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        return Boolean.parseBoolean(value.trim());
    }

    private static int readInt(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Nullable
    private static HighlightEntry parseEntry(ResourceLocation id, String value) {
        if (value == null) {
            return null;
        }
        String[] parts = value.split("\\|", -1);
        if (parts.length < 5) {
            SmartLootSortMod.LOGGER.warn("Ignoring malformed highlight entry for {}: {}", id, value);
            return null;
        }

        HighlightRarity rarity = HighlightRarity.byName(parts[0].trim(), HighlightRarity.COMMON);
        int color = parseColor(parts[1].trim(), rarity.defaultColor());
        ParticleOverride particleOverride = ParticleOverride.byName(parts[2].trim(), ParticleOverride.DEFAULT);
        ParticleStyle particleStyle = ParticleStyle.byName(parts[3].trim(), rarity.defaultParticleStyle());
        boolean removed = parseBoolean(parts[4].trim(), false);
        ParticlePattern pattern = parts.length > 5
                ? ParticlePattern.byName(parts[5].trim(), rarity.defaultParticlePattern())
                : rarity.defaultParticlePattern();
        boolean lootBeam = parts.length > 6
                ? parseBoolean(parts[6].trim(), rarity.defaultLootBeam())
                : rarity.defaultLootBeam();
        float beamHeight = parts.length > 7
                ? parseFloat(parts[7].trim(), rarity.defaultBeamHeight())
                : rarity.defaultBeamHeight();
        boolean lootSound = parts.length > 8
                ? parseBoolean(parts[8].trim(), rarity.defaultLootSound())
                : rarity.defaultLootSound();
        LootSoundType lootSoundType = parts.length > 9
                ? LootSoundType.byName(parts[9].trim(), rarity.defaultLootSoundType())
                : rarity.defaultLootSoundType();
        float lootSoundPitch = parts.length > 10
                ? parseFloat(parts[10].trim(), rarity.defaultLootSoundPitch())
                : rarity.defaultLootSoundPitch();
        int sortPriority = parts.length > 11
                ? parseInt(parts[11].trim(), 0)
                : 0;
        // Entries written before newer options keep their existing values and receive defaults.
        return new HighlightEntry(id, rarity, color, particleOverride, particleStyle, removed,
                pattern, lootBeam, beamHeight, lootSound, lootSoundType, lootSoundPitch, sortPriority);
    }

    private static boolean parseBoolean(String text, boolean fallback) {
        if ("1".equals(text) || "true".equalsIgnoreCase(text)) {
            return true;
        }
        if ("0".equals(text) || "false".equalsIgnoreCase(text)) {
            return false;
        }
        return fallback;
    }

    private static int parseInt(String text, int fallback) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static float parseFloat(String text, float fallback) {
        try {
            float value = Float.parseFloat(text);
            return Float.isFinite(value) ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseColor(String text, int fallback) {
        try {
            String hex = text.startsWith("#") ? text.substring(1) : text;
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String encodeEntry(HighlightEntry entry) {
        return entry.getRarity().name()
                + "|" + String.format(Locale.ROOT, "%06X", entry.getColor())
                + "|" + entry.getParticleOverride().name()
                + "|" + entry.getParticleStyle().name()
                + "|" + (entry.isRemoved() ? "1" : "0")
                + "|" + entry.getParticlePattern().name()
                + "|" + (entry.isLootBeam() ? "1" : "0")
                + "|" + String.format(Locale.ROOT, "%.1f", entry.getBeamHeight())
                + "|" + (entry.isLootSound() ? "1" : "0")
                + "|" + entry.getLootSoundType().name()
                + "|" + String.format(Locale.ROOT, "%.2f", entry.getLootSoundPitch())
                + "|" + entry.getSortPriority();
    }

    private static void save() {
        Path path = configPath();
        Properties properties = new Properties();
        properties.setProperty(KEY_MOD_ENABLED, Boolean.toString(modEnabled));
        properties.setProperty(KEY_HIGHLIGHT, Boolean.toString(highlightEnabled));
        properties.setProperty(KEY_PARTICLES, Boolean.toString(particlesEnabled));
        properties.setProperty(KEY_CURSOR_TRAIL, Boolean.toString(cursorTrailEnabled));
        properties.setProperty(KEY_SOUNDS, Boolean.toString(soundEnabled));
        properties.setProperty(KEY_MAX_DISTANCE, Integer.toString(maxEffectDistance));
        properties.setProperty(KEY_MAX_ITEMS, Integer.toString(maxActiveItems));
        properties.setProperty(KEY_MAX_BLOCKS, Integer.toString(maxActiveBlocks));
        properties.setProperty(KEY_SORT_MODE, sortMode.name());
        StringBuilder locked = new StringBuilder();
        for (Integer slot : LOCKED_SLOTS) {
            if (locked.length() > 0) {
                locked.append(',');
            }
            locked.append(slot);
        }
        properties.setProperty(KEY_LOCKED_SLOTS, locked.toString());
        for (ParticleArea area : ParticleArea.values()) {
            if (area != ParticleArea.CURSOR) {
                properties.setProperty(AREA_PARTICLES_PREFIX + area.key(),
                        Boolean.toString(AREA_PARTICLES.get(area)));
            }
            if (area.hasSlotHighlight()) {
                properties.setProperty(AREA_HIGHLIGHT_PREFIX + area.key(),
                        Boolean.toString(AREA_HIGHLIGHTS.get(area)));
            }
            properties.setProperty(AREA_COUNT_PREFIX + area.key(),
                    Integer.toString(AREA_PARTICLE_COUNTS.get(area)));
        }

        writeEntries(properties, ITEM_PREFIX, ENTRIES);
        writeEntries(properties, BLOCK_PREFIX, BLOCK_ENTRIES);

        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(path)) {
                properties.store(out, "Smart Loot Sort client settings");
            }
        } catch (IOException e) {
            SmartLootSortMod.LOGGER.warn("Could not save client settings to {}", path, e);
        }
    }

    private static void writeEntries(Properties properties, String prefix,
            Map<ResourceLocation, HighlightEntry> entries) {
        List<ResourceLocation> ids = new ArrayList<>(entries.keySet());
        ids.sort(Comparator.comparing(ResourceLocation::toString));
        for (ResourceLocation id : ids) {
            properties.setProperty(prefix + id, encodeEntry(entries.get(id)));
        }
    }
}
