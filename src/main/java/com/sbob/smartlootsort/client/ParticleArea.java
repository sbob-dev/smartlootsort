package com.sbob.smartlootsort.client;

import java.util.Locale;

/**
 * Areas that have their own particle and highlight switches: hotbar, player inventory,
 * containers (chests, furnaces, etc.), the item held in hand and the item carried on
 * the cursor.
 */
public enum ParticleArea {
    HOTBAR,
    INVENTORY,
    CHEST,
    HAND,
    CURSOR;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "area.smartlootsort." + this.key();
    }

    public boolean hasSlotHighlight() {
        return this == HOTBAR || this == INVENTORY || this == CHEST;
    }
}
