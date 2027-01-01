package com.sbob.smartlootsort.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

/**
 * Refreshes the cached list of nearest configured blocks every 10 ticks (0.5 s) instead
 * of scanning the world every tick. Rendering and particle emission only iterate the
 * cached targets.
 */
final class BlockEffectScanner {
    static final int SCAN_INTERVAL_TICKS = 10;

    record Target(BlockPos pos, VisualConfig config, AABB beamBounds) {
    }

    private static final List<Target> TARGETS = new ArrayList<>();
    private static final Predicate<BlockState> CONFIGURED_STATE =
            state -> HighlightSettings.getBlockConfig(state.getBlock()) != null;

    private static int tickCounter;
    private static ClientLevel lastLevel;
    private static long lastRevision = -1L;
    private static final Set<Long> SEEN_SOUND_POSITIONS = new HashSet<>();
    private static boolean soundSeeded;

    private BlockEffectScanner() {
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
            TARGETS.clear();
            SEEN_SOUND_POSITIONS.clear();
            soundSeeded = false;
            tickCounter = SCAN_INTERVAL_TICKS;
            lastRevision = -1L;
        }
        if (minecraft.isPaused()) {
            return;
        }

        long revision = HighlightSettings.getCacheRevision();
        if (revision != lastRevision) {
            lastRevision = revision;
            tickCounter = SCAN_INTERVAL_TICKS;
        }
        if (++tickCounter < SCAN_INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;
        scan(level, player);
    }

    private static void scan(ClientLevel level, LocalPlayer player) {
        int distance = HighlightSettings.getMaxEffectDistance();
        int limit = HighlightSettings.getMaxActiveBlocks();
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();
        double distanceSqr = (double) distance * distance;
        int minY = Math.max(level.getMinBuildHeight(), (int) Math.floor(py - distance));
        int maxY = Math.min(level.getMaxBuildHeight() - 1, (int) Math.ceil(py + distance));
        int minChunkX = (int) Math.floor((px - distance) / 16.0);
        int maxChunkX = (int) Math.floor((px + distance) / 16.0);
        int minChunkZ = (int) Math.floor((pz - distance) / 16.0);
        int maxChunkZ = (int) Math.floor((pz + distance) / 16.0);
        int minSection = level.getMinSection();
        int maxSection = level.getMaxSection();

        List<Target> found = new ArrayList<>();
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                int baseWorldX = chunkX << 4;
                int baseWorldZ = chunkZ << 4;
                for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
                    int sectionY = minSection + sectionIndex;
                    if (sectionY < minSection || sectionY >= maxSection) {
                        continue;
                    }
                    int baseY = sectionY << 4;
                    if (baseY + 15 < minY || baseY > maxY) {
                        continue;
                    }
                    LevelChunkSection section = sections[sectionIndex];
                    if (section == null || section.hasOnlyAir()
                            || !section.maybeHas(CONFIGURED_STATE)) {
                        continue;
                    }
                    scanSection(level, section, baseWorldX, baseY, baseWorldZ, px, py, pz,
                            distance, distanceSqr, minY, maxY, found, limit);
                }
            }
        }

        if (found.size() > limit) {
            found.sort(Comparator.comparingDouble(target -> squaredDistanceToCenter(
                    target.pos(), px, py, pz)));
            found = new ArrayList<>(found.subList(0, limit));
        } else if (found.size() > 1) {
            found.sort(Comparator.comparingDouble(target -> squaredDistanceToCenter(
                    target.pos(), px, py, pz)));
        }

        TARGETS.clear();
        TARGETS.addAll(found);
        updateBlockSounds(level, player, found, distance);
    }

    private static void scanSection(ClientLevel level, LevelChunkSection section,
            int baseWorldX, int baseY, int baseWorldZ, double px, double py, double pz,
            int distance, double distanceSqr, int minY, int maxY, List<Target> found, int limit) {
        int yStart = Math.max(0, minY - baseY);
        int yEnd = Math.min(15, maxY - baseY);
        for (int ly = yStart; ly <= yEnd; ly++) {
            int worldY = baseY + ly;
            double dy = worldY + 0.5 - py;
            if (Math.abs(dy) > distance) {
                continue;
            }
            for (int lz = 0; lz < 16; lz++) {
                int worldZ = baseWorldZ + lz;
                double dz = worldZ + 0.5 - pz;
                if (dz * dz > distanceSqr) {
                    continue;
                }
                for (int lx = 0; lx < 16; lx++) {
                    int worldX = baseWorldX + lx;
                    double dx = worldX + 0.5 - px;
                    if (dx * dx + dz * dz + dy * dy > distanceSqr) {
                        continue;
                    }
                    BlockState state = section.getBlockState(lx, ly, lz);
                    if (state.isAir()) {
                        continue;
                    }
                    VisualConfig config = HighlightSettings.getBlockConfig(state.getBlock());
                    if (config == null) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(worldX, worldY, worldZ);
                    AABB beamBounds = new AABB(pos).expandTowards(0.0, config.beamHeight(), 0.0)
                            .inflate(0.35, 0.05, 0.35);
                    found.add(new Target(pos, config, beamBounds));
                    // A hard cap on collected candidates avoids large temporary lists in
                    // densely built areas; the nearest targets are still selected below.
                    if (found.size() >= limit * 8) {
                        found.sort(Comparator.comparingDouble(target -> squaredDistanceToCenter(
                                target.pos(), px, py, pz)));
                        while (found.size() > limit) {
                            found.remove(found.size() - 1);
                        }
                    }
                }
            }
        }
    }

    private static double squaredDistanceToCenter(BlockPos pos, double px, double py, double pz) {
        double dx = pos.getX() + 0.5 - px;
        double dy = pos.getY() + 0.5 - py;
        double dz = pos.getZ() + 0.5 - pz;
        return dx * dx + dy * dy + dz * dz;
    }

    private static void updateBlockSounds(ClientLevel level, LocalPlayer player,
            List<Target> targets, int effectDistance) {
        double soundRadius = Math.min(16, effectDistance);
        double soundRadiusSqr = soundRadius * soundRadius;
        double px = player.getX();
        double py = player.getY() + player.getEyeHeight();
        double pz = player.getZ();
        Set<Long> current = new HashSet<>();
        for (Target target : targets) {
            VisualConfig config = target.config();
            if (!config.highlightActive() || !config.lootSound()) {
                continue;
            }
            double dx = target.pos().getX() + 0.5 - px;
            double dy = target.pos().getY() + 0.5 - py;
            double dz = target.pos().getZ() + 0.5 - pz;
            if (dx * dx + dy * dy + dz * dz > soundRadiusSqr) {
                continue;
            }
            long key = target.pos().asLong();
            current.add(key);
            if (soundSeeded && !SEEN_SOUND_POSITIONS.contains(key)) {
                ModAudio.playDropSound(config.lootSoundType(), config.lootSoundPitch(),
                        dx + px, dy + py, dz + pz, level.getRandom());
            }
        }
        soundSeeded = true;
        SEEN_SOUND_POSITIONS.clear();
        SEEN_SOUND_POSITIONS.addAll(current);
    }

    static List<Target> targets() {
        return TARGETS;
    }

    private static void reset() {
        lastLevel = null;
        lastRevision = -1L;
        tickCounter = 0;
        TARGETS.clear();
        SEEN_SOUND_POSITIONS.clear();
        soundSeeded = false;
    }
}
