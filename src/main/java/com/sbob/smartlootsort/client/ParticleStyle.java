package com.sbob.smartlootsort.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Visual styles for slot and cursor particles.
 */
public enum ParticleStyle {
    SPARKS,
    STARS,
    ORBS,
    RUNES;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "particle_style.smartlootsort." + this.key();
    }

    public Component displayName() {
        return Component.translatable(this.translationKey());
    }

    public ParticleStyle next() {
        ParticleStyle[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static ParticleStyle byName(String name, ParticleStyle fallback) {
        if (name == null) {
            return fallback;
        }
        for (ParticleStyle style : values()) {
            if (style.name().equalsIgnoreCase(name)) {
                return style;
            }
        }
        return fallback;
    }
}
