package com.sbob.smartlootsort.client;

import com.sbob.smartlootsort.LootHighlighter;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

/**
 * Rarity presets. Each preset defines a default RGB color and effect parameters.
 * Colors are stored as opaque RGB values without the alpha channel.
 */
public enum HighlightRarity {
    COMMON(0xC8C8C8, false, true, 2, ParticleStyle.SPARKS, 0L,
            ParticlePattern.SPARKS, false, 2.0F, false, LootSoundType.EXPERIENCE_ORB, 1.00F),
    UNCOMMON(0x55FF55, false, true, 2, ParticleStyle.SPARKS, 0L,
            ParticlePattern.SPARKS, false, 2.0F, false, LootSoundType.EXPERIENCE_ORB, 1.00F),
    RARE(0x00AAFF, false, true, 2, ParticleStyle.ORBS, 0L,
            ParticlePattern.SPARKS, true, 2.0F, true, LootSoundType.AMETHYST_CHIME, 1.10F),
    EPIC(0xAA00FF, false, true, 3, ParticleStyle.RUNES, 0L,
            ParticlePattern.SPARKS, true, 2.5F, true, LootSoundType.AMETHYST_CHIME, 0.90F),
    LEGENDARY(0xFFAA00, true, true, 3, ParticleStyle.SPARKS, 1400L,
            ParticlePattern.SPARKS, true, 3.0F, true, LootSoundType.EXPERIENCE_ORB, 1.00F),
    MYTHICAL(0xFF3366, true, true, 5, ParticleStyle.STARS, 1000L,
            ParticlePattern.SPARKS, true, 3.5F, true, LootSoundType.EXPERIENCE_ORB, 1.20F);

    private final int defaultColor;
    private final boolean defaultPulse;
    private final boolean defaultParticles;
    private final int particleCount;
    private final ParticleStyle defaultParticleStyle;
    private final long pulsePeriodMs;
    private final ParticlePattern defaultParticlePattern;
    private final boolean defaultLootBeam;
    private final float defaultBeamHeight;
    private final boolean defaultLootSound;
    private final LootSoundType defaultLootSoundType;
    private final float defaultLootSoundPitch;

    HighlightRarity(int defaultColor, boolean defaultPulse, boolean defaultParticles, int particleCount,
            ParticleStyle defaultParticleStyle, long pulsePeriodMs,
            ParticlePattern defaultParticlePattern, boolean defaultLootBeam, float defaultBeamHeight,
            boolean defaultLootSound, LootSoundType defaultLootSoundType, float defaultLootSoundPitch) {
        this.defaultColor = defaultColor;
        this.defaultPulse = defaultPulse;
        this.defaultParticles = defaultParticles;
        this.particleCount = particleCount;
        this.defaultParticleStyle = defaultParticleStyle;
        this.pulsePeriodMs = pulsePeriodMs;
        this.defaultParticlePattern = defaultParticlePattern;
        this.defaultLootBeam = defaultLootBeam;
        this.defaultBeamHeight = defaultBeamHeight;
        this.defaultLootSound = defaultLootSound;
        this.defaultLootSoundType = defaultLootSoundType;
        this.defaultLootSoundPitch = defaultLootSoundPitch;
    }

    public int defaultColor() {
        return this.defaultColor;
    }

    public boolean hasDefaultPulse() {
        return this.defaultPulse;
    }

    public boolean hasDefaultParticles() {
        return this.defaultParticles;
    }

    public int particleCount() {
        return this.particleCount;
    }

    public ParticleStyle defaultParticleStyle() {
        return this.defaultParticleStyle;
    }

    public long pulsePeriodMs() {
        return this.pulsePeriodMs;
    }

    public ParticlePattern defaultParticlePattern() {
        return this.defaultParticlePattern;
    }

    public boolean defaultLootBeam() {
        return this.defaultLootBeam;
    }

    public float defaultBeamHeight() {
        return this.defaultBeamHeight;
    }

    public boolean defaultLootSound() {
        return this.defaultLootSound;
    }

    public LootSoundType defaultLootSoundType() {
        return this.defaultLootSoundType;
    }

    public float defaultLootSoundPitch() {
        return this.defaultLootSoundPitch;
    }

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "rarity.smartlootsort." + this.key();
    }

    public Component displayName() {
        return Component.translatable(this.translationKey());
    }

    /**
     * Maps the legacy automatic rarity tiers to the new presets. Only tiers that were
     * highlighted before are mapped, so common items stay unhighlighted automatically.
     */
    @Nullable
    public static HighlightRarity fromAutoTier(int tier) {
        return switch (tier) {
            case LootHighlighter.TIER_UNCOMMON -> RARE;
            case LootHighlighter.TIER_RARE -> EPIC;
            case LootHighlighter.TIER_EPIC -> LEGENDARY;
            default -> null;
        };
    }

    public static HighlightRarity byName(String name, HighlightRarity fallback) {
        if (name == null) {
            return fallback;
        }
        for (HighlightRarity rarity : values()) {
            if (rarity.name().equalsIgnoreCase(name)) {
                return rarity;
            }
        }
        return fallback;
    }
}
