package com.sbob.smartlootsort.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Spawn patterns for particles around dropped items. The particle type itself is still
 * controlled by {@link ParticleStyle}; the pattern only changes where particles appear.
 */
public enum ParticlePattern {
    SPARKS,
    SPIRAL,
    RING,
    AURA;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "particle_pattern.smartlootsort." + this.key();
    }

    public Component displayName() {
        return Component.translatable(this.translationKey());
    }

    public ParticlePattern next() {
        ParticlePattern[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static ParticlePattern byName(String name, ParticlePattern fallback) {
        if (name == null) {
            return fallback;
        }
        for (ParticlePattern pattern : values()) {
            if (pattern.name().equalsIgnoreCase(name)) {
                return pattern;
            }
        }
        return fallback;
    }
}
