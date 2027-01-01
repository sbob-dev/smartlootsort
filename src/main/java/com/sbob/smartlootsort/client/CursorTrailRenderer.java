package com.sbob.smartlootsort.client;

import java.util.ArrayDeque;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a particle trail and a small particle orbit around the cursor while an item is
 * carried on the cursor in a container screen. Works for items of any rarity.
 */
final class CursorTrailRenderer {
    private static final long TRAIL_LIFETIME_MS = 420L;
    private static final long SAMPLE_INTERVAL_MS = 30L;
    private static final int MAX_POINTS = 14;
    private static final int FALLBACK_COLOR = 0xFFD166;

    private static final ArrayDeque<TrailPoint> TRAIL = new ArrayDeque<>();
    private static long lastSampleTime;
    private static int lastSampleX;
    private static int lastSampleY;
    private static boolean hasLastSample;

    private CursorTrailRenderer() {
    }

    static void render(AbstractContainerScreen<?> screen, GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack carried = screen.getMenu().getCarried();
        if (carried.isEmpty() || !HighlightSettings.areEffectsActive()
                || !HighlightSettings.isParticlesEnabled()
                || !HighlightSettings.isCursorTrailEnabled()) {
            reset();
            return;
        }

        // Foreground is posted while the pose is translated to the GUI origin, so convert the
        // raw screen-space mouse coordinates into GUI-local coordinates before drawing.
        int localMouseX = mouseX - screen.getGuiLeft();
        int localMouseY = mouseY - screen.getGuiTop();

        long now = Util.getMillis();
        int dx = localMouseX - lastSampleX;
        int dy = localMouseY - lastSampleY;
        if (!hasLastSample || now - lastSampleTime >= SAMPLE_INTERVAL_MS || dx * dx + dy * dy >= 9) {
            TRAIL.addLast(new TrailPoint(localMouseX, localMouseY, now));
            while (TRAIL.size() > MAX_POINTS) {
                TRAIL.removeFirst();
            }
            lastSampleTime = now;
            lastSampleX = localMouseX;
            lastSampleY = localMouseY;
            hasLastSample = true;
        }

        while (!TRAIL.isEmpty() && now - TRAIL.peekFirst().time > TRAIL_LIFETIME_MS) {
            TRAIL.removeFirst();
        }

        VisualConfig config = HighlightSettings.getItemConfig(carried);
        if (!config.particlesActive()) {
            return;
        }
        boolean highlighted = config.highlightActive();
        int rgb = highlighted ? config.color() : FALLBACK_COLOR;
        ParticleStyle style = highlighted ? config.particleStyle() : ParticleStyle.SPARKS;
        int count = HighlightSettings.resolveAreaParticleCount(ParticleArea.CURSOR,
                highlighted ? config.rarity() : null);
        if (count <= 0) {
            return;
        }
        int trailPerPoint = Math.max(1, (count + 1) / 3);
        double time = now / 1000.0;

        int index = 0;
        for (TrailPoint point : TRAIL) {
            double age = (now - point.time) / (double) TRAIL_LIFETIME_MS;
            if (age < 1.0) {
                double fade = 1.0 - age;
                for (int j = 0; j < trailPerPoint; j++) {
                    double angle = index * 1.7 + j * 2.4 + time * 0.8;
                    double radius = 3.0 + 4.0 * (1.0 - fade) + j * 1.5;
                    int px = (int) Math.round(point.x + Math.cos(angle) * radius);
                    int py = (int) Math.round(point.y + Math.sin(angle) * radius);
                    drawStyled(graphics, style, px, py, rgb,
                            ParticlePainter.alpha(0.15 + 0.65 * fade), (index + j) & 3);
                }
            }
            index++;
        }

        for (int i = 0; i < count; i++) {
            double angle = time * (1.8 + i * 0.17) + i * (Math.PI * 2.0 / count);
            double radius = 11.0 + Math.sin(time * 2.6 + i) * 2.0;
            int px = (int) Math.round(localMouseX + Math.cos(angle) * radius);
            int py = (int) Math.round(localMouseY + Math.sin(angle) * radius * 0.85);
            double twinkle = 0.5 + 0.5 * Math.sin(time * 4.2 + i * 1.3);
            drawStyled(graphics, style, px, py, rgb, ParticlePainter.alpha(0.35 + 0.65 * twinkle), i & 3);
        }
    }

    private static void drawStyled(GuiGraphics graphics, ParticleStyle style, int x, int y,
            int rgb, int alpha, int variant) {
        switch (style) {
            case SPARKS -> ParticlePainter.drawSpark(graphics, x, y, rgb, alpha, (variant & 1) == 0);
            case STARS -> ParticlePainter.drawStar(graphics, x, y, rgb, alpha);
            case ORBS -> ParticlePainter.drawOrb(graphics, x, y, rgb, alpha);
            case RUNES -> ParticlePainter.drawRune(graphics, x - 1, y - 1, rgb, alpha, variant);
        }
    }

    static void reset() {
        TRAIL.clear();
        hasLastSample = false;
    }

    private record TrailPoint(int x, int y, long time) {
    }
}
