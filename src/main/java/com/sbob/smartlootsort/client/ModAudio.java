package com.sbob.smartlootsort.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Client-only playback for the mod's UI and rare loot drop sounds.
 */
final class ModAudio {
    private static final float SORT_CLICK_PITCH = 1.20F;
    private static final float SORT_CLICK_VOLUME = 0.35F;
    private static final float LOOT_DROP_VOLUME = 1.00F;
    // Minecraft clamps a single sound instance to volume 1.0, and the amethyst chime sample is
    // much quieter than the experience orb pickup. Layering a few slightly detuned copies plus
    // the short hit sound (the same pair vanilla plays for projectiles hitting amethyst) makes
    // the amethyst chime clearly audible at the default volume.
    private static final int AMETHYST_CHIME_LAYERS = 3;
    private static final float AMETHYST_CHIME_DETUNE = 0.015F;
    private static final float AMETHYST_CHIME_HIT_VOLUME = 0.70F;

    private ModAudio() {
    }

    static void playSortClick() {
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isSoundEnabled()) {
            return;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                SoundEvents.UI_BUTTON_CLICK.value(), SORT_CLICK_PITCH, SORT_CLICK_VOLUME));
    }

    static void playLootDrop(ItemEntity item, VisualConfig config) {
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isSoundEnabled()) {
            return;
        }
        playDropSound(config.lootSoundType(), config.lootSoundPitch(),
                item.getX(), item.getY() + item.getBbHeight() * 0.5, item.getZ(), item.getRandom());
    }

    static void playDropSound(LootSoundType type, float pitch, double x, double y, double z,
            RandomSource random) {
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isSoundEnabled()) {
            return;
        }
        if (type == LootSoundType.AMETHYST_CHIME) {
            for (int i = 0; i < AMETHYST_CHIME_LAYERS; i++) {
                float offset = (i - (AMETHYST_CHIME_LAYERS - 1) * 0.5F) * AMETHYST_CHIME_DETUNE;
                playInstance(SoundEvents.AMETHYST_BLOCK_CHIME, LOOT_DROP_VOLUME,
                        pitch * (1.0F + offset), x, y, z, random);
            }
            playInstance(SoundEvents.AMETHYST_BLOCK_HIT, AMETHYST_CHIME_HIT_VOLUME,
                    pitch, x, y, z, random);
            return;
        }
        playInstance(type.soundEvent(), LOOT_DROP_VOLUME, pitch, x, y, z, random);
    }

    private static void playInstance(SoundEvent sound, float volume, float pitch,
            double x, double y, double z, RandomSource random) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
                sound, SoundSource.PLAYERS, volume, pitch, random, x, y, z));
    }
}
