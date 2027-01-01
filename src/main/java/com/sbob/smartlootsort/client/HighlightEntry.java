package com.sbob.smartlootsort.client;

import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/**
 * Saved highlight configuration for a single item.
 */
public final class HighlightEntry {
    public static final float MIN_BEAM_HEIGHT = 1.0F;
    public static final float MAX_BEAM_HEIGHT = 5.0F;
    public static final float MIN_SOUND_PITCH = 0.5F;
    public static final float MAX_SOUND_PITCH = 2.0F;
    public static final int MIN_SORT_PRIORITY = 0;
    public static final int MAX_SORT_PRIORITY = 999;

    private final ResourceLocation itemId;
    private HighlightRarity rarity;
    private int color;
    private ParticleOverride particleOverride;
    private ParticleStyle particleStyle;
    private boolean removed;
    private ParticlePattern particlePattern;
    private boolean lootBeam;
    private float beamHeight;
    private boolean lootSound;
    private LootSoundType lootSoundType;
    private float lootSoundPitch;
    private int sortPriority;

    public HighlightEntry(ResourceLocation itemId, HighlightRarity rarity, int color,
            ParticleOverride particleOverride, ParticleStyle particleStyle, boolean removed,
            ParticlePattern particlePattern, boolean lootBeam, float beamHeight,
            boolean lootSound, LootSoundType lootSoundType, float lootSoundPitch) {
        this(itemId, rarity, color, particleOverride, particleStyle, removed, particlePattern,
                lootBeam, beamHeight, lootSound, lootSoundType, lootSoundPitch, 0);
    }

    public HighlightEntry(ResourceLocation itemId, HighlightRarity rarity, int color,
            ParticleOverride particleOverride, ParticleStyle particleStyle, boolean removed,
            ParticlePattern particlePattern, boolean lootBeam, float beamHeight,
            boolean lootSound, LootSoundType lootSoundType, float lootSoundPitch, int sortPriority) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.rarity = rarity == null ? HighlightRarity.COMMON : rarity;
        this.color = color & 0xFFFFFF;
        this.particleOverride = particleOverride == null ? ParticleOverride.DEFAULT : particleOverride;
        this.particleStyle = particleStyle == null ? ParticleStyle.SPARKS : particleStyle;
        this.removed = removed;
        this.particlePattern = particlePattern == null ? ParticlePattern.SPARKS : particlePattern;
        this.lootBeam = lootBeam;
        this.beamHeight = clamp(beamHeight, MIN_BEAM_HEIGHT, MAX_BEAM_HEIGHT, 2.0F);
        this.lootSound = lootSound;
        this.lootSoundType = lootSoundType == null ? LootSoundType.EXPERIENCE_ORB : lootSoundType;
        this.lootSoundPitch = clamp(lootSoundPitch, MIN_SOUND_PITCH, MAX_SOUND_PITCH, 1.0F);
        this.sortPriority = Math.max(MIN_SORT_PRIORITY, Math.min(MAX_SORT_PRIORITY, sortPriority));
    }

    public static HighlightEntry active(ResourceLocation itemId, HighlightRarity rarity) {
        HighlightRarity resolved = rarity == null ? HighlightRarity.COMMON : rarity;
        return new HighlightEntry(itemId, resolved, resolved.defaultColor(), ParticleOverride.DEFAULT,
                resolved.defaultParticleStyle(), false, resolved.defaultParticlePattern(),
                resolved.defaultLootBeam(), resolved.defaultBeamHeight(),
                resolved.defaultLootSound(), resolved.defaultLootSoundType(),
                resolved.defaultLootSoundPitch(), 0);
    }

    public static HighlightEntry inactive(ResourceLocation itemId) {
        return new HighlightEntry(itemId, HighlightRarity.COMMON, HighlightRarity.COMMON.defaultColor(),
                ParticleOverride.DEFAULT, HighlightRarity.COMMON.defaultParticleStyle(), true,
                ParticlePattern.SPARKS, false, 2.0F, false, LootSoundType.EXPERIENCE_ORB, 1.0F);
    }

    public HighlightEntry copy() {
        return new HighlightEntry(this.itemId, this.rarity, this.color, this.particleOverride,
                this.particleStyle, this.removed, this.particlePattern, this.lootBeam,
                this.beamHeight, this.lootSound, this.lootSoundType, this.lootSoundPitch,
                this.sortPriority);
    }

    public ResourceLocation getItemId() {
        return this.itemId;
    }

    public HighlightRarity getRarity() {
        return this.rarity;
    }

    public void setRarity(HighlightRarity rarity) {
        this.rarity = rarity == null ? HighlightRarity.COMMON : rarity;
    }

    /** RGB value without alpha, in the range 0x000000..0xFFFFFF. */
    public int getColor() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = color & 0xFFFFFF;
    }

    public ParticleOverride getParticleOverride() {
        return this.particleOverride;
    }

    public void setParticleOverride(ParticleOverride particleOverride) {
        this.particleOverride = particleOverride == null ? ParticleOverride.DEFAULT : particleOverride;
    }

    public ParticleStyle getParticleStyle() {
        return this.particleStyle;
    }

    public void setParticleStyle(ParticleStyle particleStyle) {
        this.particleStyle = particleStyle == null ? ParticleStyle.SPARKS : particleStyle;
    }

    public ParticlePattern getParticlePattern() {
        return this.particlePattern;
    }

    public void setParticlePattern(ParticlePattern particlePattern) {
        this.particlePattern = particlePattern == null ? ParticlePattern.SPARKS : particlePattern;
    }

    public boolean isLootBeam() {
        return this.lootBeam;
    }

    public void setLootBeam(boolean lootBeam) {
        this.lootBeam = lootBeam;
    }

    public float getBeamHeight() {
        return this.beamHeight;
    }

    public void setBeamHeight(float beamHeight) {
        this.beamHeight = clamp(beamHeight, MIN_BEAM_HEIGHT, MAX_BEAM_HEIGHT, this.beamHeight);
    }

    public boolean isLootSound() {
        return this.lootSound;
    }

    public void setLootSound(boolean lootSound) {
        this.lootSound = lootSound;
    }

    public LootSoundType getLootSoundType() {
        return this.lootSoundType;
    }

    public void setLootSoundType(LootSoundType lootSoundType) {
        this.lootSoundType = lootSoundType == null ? LootSoundType.EXPERIENCE_ORB : lootSoundType;
    }

    public float getLootSoundPitch() {
        return this.lootSoundPitch;
    }

    public void setLootSoundPitch(float lootSoundPitch) {
        this.lootSoundPitch = clamp(lootSoundPitch, MIN_SOUND_PITCH, MAX_SOUND_PITCH,
                this.lootSoundPitch);
    }

    public boolean isRemoved() {
        return this.removed;
    }

    public void setRemoved(boolean removed) {
        this.removed = removed;
    }

    public int getSortPriority() {
        return this.sortPriority;
    }

    public void setSortPriority(int sortPriority) {
        this.sortPriority = Math.max(MIN_SORT_PRIORITY, Math.min(MAX_SORT_PRIORITY, sortPriority));
    }

    /** Enables or disables highlight, particles, loot beam and loot sound in one call. */
    public void setAllEffectsEnabled(boolean enabled) {
        this.removed = !enabled;
        this.particleOverride = enabled ? ParticleOverride.ON : ParticleOverride.OFF;
        this.lootBeam = enabled;
        this.lootSound = enabled;
    }

    public boolean areAllEffectsEnabled() {
        return !this.removed
                && this.particleOverride == ParticleOverride.ON
                && this.lootBeam
                && this.lootSound;
    }

    public boolean areAllEffectsDisabled() {
        return this.removed
                && this.particleOverride == ParticleOverride.OFF
                && !this.lootBeam
                && !this.lootSound;
    }

    private static float clamp(float value, float min, float max, float fallback) {
        if (!Float.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof HighlightEntry other)) {
            return false;
        }
        return this.color == other.color
                && this.removed == other.removed
                && this.rarity == other.rarity
                && this.particleOverride == other.particleOverride
                && this.particleStyle == other.particleStyle
                && this.particlePattern == other.particlePattern
                && this.lootBeam == other.lootBeam
                && Float.compare(this.beamHeight, other.beamHeight) == 0
                && this.lootSound == other.lootSound
                && this.lootSoundType == other.lootSoundType
                && Float.compare(this.lootSoundPitch, other.lootSoundPitch) == 0
                && this.sortPriority == other.sortPriority
                && this.itemId.equals(other.itemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.itemId, this.rarity, this.color, this.particleOverride,
                this.particleStyle, this.removed, this.particlePattern, this.lootBeam,
                this.beamHeight, this.lootSound, this.lootSoundType, this.lootSoundPitch,
                this.sortPriority);
    }

    @Override
    public String toString() {
        return "HighlightEntry[" + this.itemId + ", rarity=" + this.rarity
                + ", color=#" + String.format("%06X", this.color)
                + ", particles=" + this.particleOverride
                + ", style=" + this.particleStyle
                + ", pattern=" + this.particlePattern
                + ", lootBeam=" + this.lootBeam
                + ", beamHeight=" + this.beamHeight
                + ", lootSound=" + this.lootSound
                + ", soundType=" + this.lootSoundType
                + ", soundPitch=" + this.lootSoundPitch
                + ", sortPriority=" + this.sortPriority
                + ", removed=" + this.removed + "]";
    }
}
