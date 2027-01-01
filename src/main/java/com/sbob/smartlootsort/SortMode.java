package com.sbob.smartlootsort;

import java.util.Locale;

/**
 * Sorting modes selectable from the sort sidebar or the mod settings screen.
 */
public enum SortMode {
    STANDARD,
    RARITY;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public SortMode next() {
        return this == STANDARD ? RARITY : STANDARD;
    }

    public static SortMode byName(String name, SortMode fallback) {
        if (name == null) {
            return fallback;
        }
        for (SortMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name.trim())) {
                return mode;
            }
        }
        return fallback;
    }
}
