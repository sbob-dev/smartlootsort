package com.sbob.smartlootsort.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Per-item particle override. {@link #DEFAULT} follows the rarity preset while
 * {@link #ON} and {@link #OFF} enable or disable particles for the item regardless of rarity.
 */
public enum ParticleOverride {
    DEFAULT,
    ON,
    OFF;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "particle_override.smartlootsort." + this.key();
    }

    public Component displayName() {
        return Component.translatable(this.translationKey());
    }

    public ParticleOverride next() {
        ParticleOverride[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public boolean shouldShowParticles(HighlightRarity rarity) {
        return switch (this) {
            case ON -> true;
            case OFF -> false;
            case DEFAULT -> rarity != null && rarity.hasDefaultParticles();
        };
    }

    public static ParticleOverride byName(String name, ParticleOverride fallback) {
        if (name == null) {
            return fallback;
        }
        for (ParticleOverride override : values()) {
            if (override.name().equalsIgnoreCase(name)) {
                return override;
            }
        }
        return fallback;
    }
}
