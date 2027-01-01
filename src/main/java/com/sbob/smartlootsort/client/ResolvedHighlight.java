package com.sbob.smartlootsort.client;

/**
 * Effective highlight settings for an item stack, after applying the per-item config
 * or the automatic rarity fallback. Global toggles are checked by the renderers.
 *
 * @param particles whether particles are enabled for this item when the global particle toggle is on
 */
public record ResolvedHighlight(HighlightRarity rarity, int color, ParticleStyle particleStyle,
        boolean pulse, boolean particles, ParticlePattern particlePattern, boolean lootBeam,
        float beamHeight, boolean lootSound, LootSoundType lootSoundType, float lootSoundPitch) {
}
