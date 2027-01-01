package com.sbob.smartlootsort.client;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Selectable vanilla sounds for the rare loot drop notification.
 */
public enum LootSoundType {
    EXPERIENCE_ORB,
    AMETHYST_CHIME;

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "loot_sound.smartlootsort." + this.key();
    }

    public Component displayName() {
        return Component.translatable(this.translationKey());
    }

    public LootSoundType next() {
        LootSoundType[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public SoundEvent soundEvent() {
        return switch (this) {
            case EXPERIENCE_ORB -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case AMETHYST_CHIME -> SoundEvents.AMETHYST_BLOCK_CHIME;
        };
    }

    public static LootSoundType byName(String name, LootSoundType fallback) {
        if (name == null) {
            return fallback;
        }
        for (LootSoundType type : values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return fallback;
    }
}
