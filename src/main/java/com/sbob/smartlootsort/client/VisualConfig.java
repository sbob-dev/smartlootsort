package com.sbob.smartlootsort.client;

/**
 * Immutable, resolved settings for one item or block. Instances live in the lookup caches
 * in {@link HighlightSettings}, so renderers and tick handlers never touch the config maps.
 *
 * @param highlightActive whether the configured highlight (and overlay/pulse) is enabled
 * @param particlesActive whether particles may be emitted when global particles are enabled
 * @param configured      whether this item/block has a configured or automatic rarity
 * @param sortPriority    configured sorting priority (higher sorts first)
 */
public record VisualConfig(
        boolean highlightActive,
        boolean particlesActive,
        boolean configured,
        int sortPriority,
        HighlightRarity rarity,
        int color,
        ParticleStyle particleStyle,
        ParticlePattern particlePattern,
        boolean lootBeam,
        float beamHeight,
        boolean lootSound,
        LootSoundType lootSoundType,
        float lootSoundPitch) {

    /** Sentinel stored in the block cache for blocks without an active configuration. */
    static final VisualConfig NONE = new VisualConfig(false, false, false, 0,
            HighlightRarity.COMMON, HighlightRarity.COMMON.defaultColor(), ParticleStyle.SPARKS,
            ParticlePattern.SPARKS, false, 2.0F, false, LootSoundType.EXPERIENCE_ORB, 1.0F);

    /** Conversion kept for legacy callers of {@link HighlightSettings#resolve}. */
    ResolvedHighlight toResolved() {
        return new ResolvedHighlight(this.rarity, this.color, this.particleStyle,
                this.rarity.hasDefaultPulse(), this.particlesActive, this.particlePattern,
                this.lootBeam, this.beamHeight, this.lootSound, this.lootSoundType,
                this.lootSoundPitch);
    }
}
