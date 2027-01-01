package com.sbob.smartlootsort.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Spawns client-side particles around the item held in the main or off hand.
 */
final class HandParticleEmitter {
    private static final int EMIT_INTERVAL_TICKS = 4;
    private static final Vector3f STAR_WHITE = new Vector3f(1.0F, 1.0F, 1.0F);
    private static final Vector3f RUNE_DARK = Vec3.fromRGB24(0x101018).toVector3f();

    private static int tickCounter;

    private HandParticleEmitter() {
    }

    static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null || minecraft.gameMode == null
                || minecraft.screen != null || minecraft.options.hideGui) {
            return;
        }
        if (minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }
        if (!HighlightSettings.areEffectsActive() || !HighlightSettings.isParticlesEnabled()
                || !HighlightSettings.isAreaParticlesEnabled(ParticleArea.HAND)) {
            return;
        }
        if (++tickCounter < EMIT_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        emitHand(minecraft, InteractionHand.MAIN_HAND, 1.0);
        emitHand(minecraft, InteractionHand.OFF_HAND, -1.0);
    }

    private static void emitHand(Minecraft minecraft, InteractionHand hand, double side) {
        Player player = minecraft.player;
        ClientLevel level = minecraft.level;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            return;
        }
        VisualConfig config = HighlightSettings.getItemConfig(stack);
        if (!config.particlesActive()) {
            return;
        }
        int count = HighlightSettings.resolveAreaParticleCount(ParticleArea.HAND, config.rarity());
        if (count <= 0) {
            return;
        }

        double yaw = Math.toRadians(player.getYRot());
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);
        Vec3 look = player.getViewVector(1.0F);
        Vec3 handPos = player.getEyePosition()
                .add(look.scale(0.55))
                .add(rightX * 0.32 * side, -0.30, rightZ * 0.32 * side);

        ParticleOptions particle = particleFor(config);
        RandomSource random = player.getRandom();
        for (int i = 0; i < count; i++) {
            double ox = (random.nextDouble() - 0.5) * 0.16;
            double oy = (random.nextDouble() - 0.5) * 0.16;
            double oz = (random.nextDouble() - 0.5) * 0.16;
            double vx = (random.nextDouble() - 0.5) * 0.04 + rightX * side * 0.015;
            double vy = 0.015 + random.nextDouble() * 0.03;
            double vz = (random.nextDouble() - 0.5) * 0.04 + rightZ * side * 0.015;
            level.addParticle(particle, handPos.x + ox, handPos.y + oy, handPos.z + oz, vx, vy, vz);
        }
    }

    private static ParticleOptions particleFor(VisualConfig config) {
        Vector3f color = Vec3.fromRGB24(config.color()).toVector3f();
        return switch (config.particleStyle()) {
            case SPARKS -> new DustParticleOptions(color, 0.35F);
            case STARS -> new DustColorTransitionOptions(color, STAR_WHITE, 0.6F);
            case ORBS -> new DustParticleOptions(color, 0.75F);
            case RUNES -> new DustColorTransitionOptions(color, RUNE_DARK, 0.5F);
        };
    }
}
