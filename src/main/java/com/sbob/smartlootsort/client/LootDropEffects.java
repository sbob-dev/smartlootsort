package com.sbob.smartlootsort.client;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Client-side effects for dropped items and configured blocks: spawn-pattern particles
 * and one-shot sounds. Uses cached {@link VisualConfig}s, respects the effect distance,
 * max active item/block limits and skips particles behind the player.
 */
final class LootDropEffects {
    private static final int EMIT_INTERVAL_TICKS = 3;
    private static final int MAX_PARTICLES_PER_ITEM_CYCLE = 5;
    private static final int MAX_PARTICLES_PER_CYCLE = 40;
    private static final Vector3f STAR_WHITE = new Vector3f(1.0F, 1.0F, 1.0F);
    private static final Vector3f RUNE_DARK = Vec3.fromRGB24(0x101018).toVector3f();

    private static final ItemEntity[] NEAREST_ITEMS =
            new ItemEntity[HighlightSettings.MAX_ACTIVE_ITEMS];
    private static final double[] NEAREST_DISTANCES =
            new double[HighlightSettings.MAX_ACTIVE_ITEMS];

    private static int tickCounter;
    private static ClientLevel lastLevel;
    private static final Set<Integer> SEEN_ITEM_IDS = new HashSet<>();
    private static final Set<Integer> PRESENT_ITEM_IDS = new HashSet<>();
    private static boolean dropTrackingSeeded;

    private LootDropEffects() {
    }

    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) {
            reset();
            return;
        }
        if (level != lastLevel) {
            lastLevel = level;
            SEEN_ITEM_IDS.clear();
            dropTrackingSeeded = false;
            tickCounter = 0;
        }
        if (minecraft.isPaused()) {
            return;
        }

        boolean emitCycle = ++tickCounter >= EMIT_INTERVAL_TICKS;
        if (emitCycle) {
            tickCounter = 0;
        }
        boolean effectsActive = HighlightSettings.areEffectsActive();
        boolean particlesEnabled = emitCycle && effectsActive && HighlightSettings.isParticlesEnabled();
        boolean soundsEnabled = effectsActive && HighlightSettings.isSoundEnabled();
        int maxDistance = HighlightSettings.getMaxEffectDistance();
        double maxDistanceSqr = (double) maxDistance * maxDistance;
        double soundRadius = Math.min(16, maxDistance);
        double soundRadiusSqr = soundRadius * soundRadius;
        int maxItems = Math.min(HighlightSettings.getMaxActiveItems(), NEAREST_ITEMS.length);
        long gameTime = level.getGameTime();
        double playerX = player.getX();
        double playerY = player.getY();
        double playerZ = player.getZ();
        Vec3 look = particlesEnabled ? player.getViewVector(1.0F) : null;
        int found = 0;

        PRESENT_ITEM_IDS.clear();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || item.isRemoved() || !item.isAlive()) {
                continue;
            }
            int id = item.getId();
            PRESENT_ITEM_IDS.add(id);
            boolean newlySeen = SEEN_ITEM_IDS.add(id);
            double dx = item.getX() - playerX;
            double dy = item.getY() - playerY;
            double dz = item.getZ() - playerZ;
            double distanceSqr = dx * dx + dy * dy + dz * dz;
            VisualConfig config = HighlightSettings.getItemConfig(item.getItem());

            if (newlySeen && dropTrackingSeeded && soundsEnabled
                    && distanceSqr <= soundRadiusSqr
                    && config.highlightActive() && config.lootSound()) {
                ModAudio.playLootDrop(item, config);
            }

            if (!particlesEnabled || distanceSqr > maxDistanceSqr || !config.particlesActive()) {
                continue;
            }
            // Cheap culling: ignore particles strictly behind the player's view direction.
            if (distanceSqr > 1.0 && look != null) {
                double dot = dx * look.x + dy * look.y + dz * look.z;
                if (dot < 0.0) {
                    continue;
                }
            }
            if (found < maxItems) {
                found++;
            } else if (distanceSqr >= NEAREST_DISTANCES[maxItems - 1]) {
                continue;
            }
            int pos = found - 1;
            if (pos < 0) {
                continue;
            }
            while (pos > 0 && distanceSqr < NEAREST_DISTANCES[pos - 1]) {
                NEAREST_ITEMS[pos] = NEAREST_ITEMS[pos - 1];
                NEAREST_DISTANCES[pos] = NEAREST_DISTANCES[pos - 1];
                pos--;
            }
            NEAREST_ITEMS[pos] = item;
            NEAREST_DISTANCES[pos] = distanceSqr;
        }

        if (!dropTrackingSeeded) {
            dropTrackingSeeded = true;
        }
        SEEN_ITEM_IDS.retainAll(PRESENT_ITEM_IDS);

        if (particlesEnabled) {
            int particleBudget = MAX_PARTICLES_PER_CYCLE;
            for (int i = 0; i < found && particleBudget > 0; i++) {
                ItemEntity item = NEAREST_ITEMS[i];
                NEAREST_ITEMS[i] = null;
                VisualConfig config = HighlightSettings.getItemConfig(item.getItem());
                if (!config.particlesActive()) {
                    continue;
                }
                particleBudget -= emitPattern(level, item.getX(), item.getY(), item.getZ(),
                        item.getId(), item.getRandom(), config, gameTime, particleBudget, 1.0);
            }
            for (int i = found; i < maxItems; i++) {
                NEAREST_ITEMS[i] = null;
            }
            emitBlockParticles(level, player, look, maxDistanceSqr, gameTime);
        } else if (emitCycle || !particlesEnabled) {
            for (int i = 0; i < found; i++) {
                NEAREST_ITEMS[i] = null;
            }
        }
    }

    private static void emitBlockParticles(ClientLevel level, LocalPlayer player, Vec3 look,
            double maxDistanceSqr, long gameTime) {
        int budget = MAX_PARTICLES_PER_CYCLE;
        int maxBlocks = HighlightSettings.getMaxActiveBlocks();
        int emitted = 0;
        double playerX = player.getX();
        double playerY = player.getY();
        double playerZ = player.getZ();
        for (BlockEffectScanner.Target target : BlockEffectScanner.targets()) {
            if (emitted >= maxBlocks || budget <= 0) {
                break;
            }
            VisualConfig config = target.config();
            if (!config.highlightActive() || !config.particlesActive()) {
                continue;
            }
            double bx = target.pos().getX() + 0.5;
            double by = target.pos().getY() + 1.0;
            double bz = target.pos().getZ() + 0.5;
            double dx = bx - playerX;
            double dy = by - playerY;
            double dz = bz - playerZ;
            double distanceSqr = dx * dx + dy * dy + dz * dz;
            if (distanceSqr > maxDistanceSqr) {
                continue;
            }
            if (distanceSqr > 1.0 && look != null
                    && dx * look.x + dy * look.y + dz * look.z < 0.0) {
                continue;
            }
            budget -= emitPattern(level, bx, by, bz,
                    target.pos().hashCode(), level.getRandom(), config, gameTime, budget, 1.25);
            emitted++;
        }
    }

    private static void reset() {
        lastLevel = null;
        SEEN_ITEM_IDS.clear();
        PRESENT_ITEM_IDS.clear();
        dropTrackingSeeded = false;
        tickCounter = 0;
    }

    /**
     * Spawns one emission step of the selected pattern around the source. Returns the number
     * of particles actually added so the caller can enforce a per-cycle budget.
     */
    private static int emitPattern(ClientLevel level, double x, double y, double z, int sourceId,
            RandomSource random, VisualConfig config, long gameTime, int budget, double radiusScale) {
        int rarityCount = Math.max(1, Math.min(MAX_PARTICLES_PER_ITEM_CYCLE,
                config.rarity().particleCount()));
        int count = Math.min(budget, rarityCount);
        if (count <= 0) {
            return 0;
        }

        ParticleOptions particle = particleFor(config.particleStyle(), config.color());
        double time = gameTime / 20.0;

        switch (config.particlePattern()) {
            case SPIRAL -> {
                int n = Math.min(count, 4);
                double baseAngle = time * 1.6 + sourceId * 0.73;
                double radius = (0.42 + 0.05 * Math.sin(time * 1.2 + sourceId)) * radiusScale;
                for (int i = 0; i < n; i++) {
                    double fraction = (i + 0.5) / n;
                    double angle = baseAngle + fraction * Math.PI * 2.0;
                    double px = x + Math.cos(angle) * radius;
                    double py = y + 0.10 + fraction * 0.95;
                    double pz = z + Math.sin(angle) * radius;
                    double tangent = 0.03 + 0.01 * fraction;
                    level.addParticle(particle, px, py, pz,
                            -Math.sin(angle) * tangent, 0.025 + 0.02 * fraction,
                            Math.cos(angle) * tangent);
                }
                return n;
            }
            case RING -> {
                int n = Math.min(budget, Math.min(5, Math.max(3, count)));
                double baseAngle = time * 1.8 + sourceId * 0.31;
                double radius = (0.68 + 0.04 * Math.sin(time * 2.0 + sourceId)) * radiusScale;
                for (int i = 0; i < n; i++) {
                    double angle = baseAngle + i * (Math.PI * 2.0 / n);
                    double px = x + Math.cos(angle) * radius;
                    double py = y + 0.08 + 0.03 * Math.sin(time * 3.0 + i);
                    double pz = z + Math.sin(angle) * radius;
                    double tangent = 0.025;
                    level.addParticle(particle, px, py, pz,
                            -Math.sin(angle) * tangent, 0.004, Math.cos(angle) * tangent);
                }
                return n;
            }
            case AURA -> {
                double pulse = 0.65 + 0.35 * Math.sin(time * 2.4 + sourceId * 0.9);
                double radius = (0.34 + 0.22 * pulse) * radiusScale;
                double baseAngle = time * 0.9 + sourceId * 0.57;
                for (int i = 0; i < count; i++) {
                    double angle = baseAngle + i * (Math.PI * 2.0 / count);
                    double r = radius * (0.8 + 0.35 * random.nextDouble());
                    double px = x + Math.cos(angle) * r;
                    double py = y + 0.22 + 0.36 * random.nextDouble()
                            + 0.08 * Math.sin(time * 2.2 + i);
                    double pz = z + Math.sin(angle) * r;
                    level.addParticle(particle, px, py, pz,
                            Math.cos(angle) * 0.008, 0.008 + random.nextDouble() * 0.012,
                            Math.sin(angle) * 0.008);
                }
                return count;
            }
            case SPARKS -> {
                double spread = 0.72 * radiusScale;
                for (int i = 0; i < count; i++) {
                    double ox = (random.nextDouble() - 0.5) * spread;
                    double oy = 0.10 + random.nextDouble() * 0.42;
                    double oz = (random.nextDouble() - 0.5) * spread;
                    double vx = (random.nextDouble() - 0.5) * 0.025;
                    double vy = 0.015 + random.nextDouble() * 0.025;
                    double vz = (random.nextDouble() - 0.5) * 0.025;
                    level.addParticle(particle, x + ox, y + oy, z + oz, vx, vy, vz);
                }
                return count;
            }
        }
        return 0;
    }

    private static ParticleOptions particleFor(ParticleStyle style, int color) {
        Vector3f rgb = Vec3.fromRGB24(color).toVector3f();
        return switch (style) {
            case SPARKS -> new DustParticleOptions(rgb, 0.35F);
            case STARS -> new DustColorTransitionOptions(rgb, STAR_WHITE, 0.6F);
            case ORBS -> new DustParticleOptions(rgb, 0.75F);
            case RUNES -> new DustColorTransitionOptions(rgb, RUNE_DARK, 0.5F);
        };
    }
}
