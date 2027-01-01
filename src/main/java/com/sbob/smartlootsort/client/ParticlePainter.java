package com.sbob.smartlootsort.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Draws small procedural particles using plain colored rectangles, so no custom textures
 * or client particle engines are required for GUI slots and the cursor trail.
 */
final class ParticlePainter {
    private ParticlePainter() {
    }

    static void drawSlotParticles(GuiGraphics graphics, int slotX, int slotY, int count,
            ParticleStyle style, int rgb, long seed, long timeMs) {
        if (count <= 0) {
            return;
        }
        double time = timeMs / 1000.0;

        for (int i = 0; i < count; i++) {
            long particleSeed = seed + i * 0x9E3779B97F4A7C15L;
            double h1 = hash01(particleSeed + 1L);
            double h2 = hash01(particleSeed + 2L);
            double h3 = hash01(particleSeed + 3L);

            switch (style) {
                case SPARKS -> {
                    double phase = frac(h1 + time * (0.38 + 0.30 * h2));
                    int cx = clamp(slotX + 2 + (int) Math.round(h2 * 11.0), slotX + 1, slotX + 13);
                    int cy = clamp(slotY + 14 - (int) Math.round(phase * 11.0), slotY + 3, slotY + 13);
                    double fade = Math.sin(Math.PI * phase);
                    drawSpark(graphics, cx, cy, rgb, alpha(0.12 + 0.88 * fade), (i & 1) == 0);
                }
                case STARS -> {
                    double angle = Math.PI * 2.0 * (time * (0.25 + 0.18 * h1) + h2);
                    int cx = slotX + 8 + (int) Math.round(Math.cos(angle) * 5.0
                            + Math.sin(time * 1.7 + h1 * 6.0) * 1.2);
                    int cy = slotY + 8 + (int) Math.round(Math.sin(angle) * 5.0
                            + Math.cos(time * 1.3 + h2 * 6.0) * 1.2);
                    cx = clamp(cx, slotX + 2, slotX + 13);
                    cy = clamp(cy, slotY + 2, slotY + 13);
                    double twinkle = 0.5 + 0.5 * Math.sin(time * (4.5 + 2.0 * h3) + h1 * Math.PI * 2.0);
                    drawStar(graphics, cx, cy, rgb, alpha(0.35 + 0.65 * twinkle));
                }
                case ORBS -> {
                    double angle = Math.PI * 2.0 * (time * (0.30 + 0.20 * h1) + h2);
                    int cx = slotX + 8 + (int) Math.round(Math.cos(angle) * 5.0);
                    int cy = slotY + 8 + (int) Math.round(Math.sin(angle) * 5.0);
                    double fade = 0.6 + 0.4 * Math.sin(time * (2.5 + 1.5 * h3) + h1 * Math.PI * 2.0);
                    drawOrb(graphics, clamp(cx, slotX + 1, slotX + 13), clamp(cy, slotY + 1, slotY + 12),
                            rgb, alpha(0.35 + 0.65 * fade));
                }
                case RUNES -> {
                    double phase = frac(h1 + time * (0.22 + 0.16 * h2));
                    int cx = slotX + 2 + (int) Math.round(h2 * 10.0);
                    int cy = slotY + 12 - (int) Math.round(phase * 8.0);
                    double fade = 0.5 + 0.5 * Math.sin(Math.PI * phase);
                    int variant = (int) Math.floor(time * 1.4 + i) & 3;
                    drawRune(graphics, clamp(cx, slotX + 1, slotX + 12),
                            clamp(cy, slotY + 1, slotY + 12), rgb, alpha(0.30 + 0.70 * fade), variant);
                }
            }
        }
    }

    /** A small 2x2 spark with a short tail. {@code cx, cy} is the center of the spark. */
    static void drawSpark(GuiGraphics graphics, int cx, int cy, int rgb, int alpha, boolean tailDown) {
        if (alpha <= 0) {
            return;
        }
        int bright = brighten(rgb, 0.55);
        graphics.fill(cx - 1, cy - 1, cx + 1, cy + 1, argb(alpha, bright));
        int tailY = tailDown ? cy + 1 : cy - 3;
        graphics.fill(cx - 1, tailY, cx, tailY + 2, argb((int) (alpha * 0.60), rgb));
    }

    /** A 5x5 four-point star centered at {@code cx, cy}. */
    static void drawStar(GuiGraphics graphics, int cx, int cy, int rgb, int alpha) {
        if (alpha <= 0) {
            return;
        }
        int bright = brighten(rgb, 0.60);
        graphics.fill(cx - 2, cy, cx + 3, cy + 1, argb((int) (alpha * 0.75), rgb));
        graphics.fill(cx, cy - 2, cx + 1, cy + 3, argb(alpha, bright));
        graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, argb((int) (alpha * 0.45), rgb));
        graphics.fill(cx, cy, cx + 1, cy + 1, argb(alpha, brighten(rgb, 0.90)));
    }

    /** A rounded 4x4 orb; {@code cx, cy} is the upper-left area of its center. */
    static void drawOrb(GuiGraphics graphics, int cx, int cy, int rgb, int alpha) {
        if (alpha <= 0) {
            return;
        }
        int bright = brighten(rgb, 0.45);
        graphics.fill(cx, cy, cx + 2, cy + 1, argb(alpha, rgb));
        graphics.fill(cx - 1, cy + 1, cx + 3, cy + 3, argb(alpha, rgb));
        graphics.fill(cx, cy + 3, cx + 2, cy + 4, argb((int) (alpha * 0.70), rgb));
        graphics.fill(cx, cy + 1, cx + 1, cy + 2, argb(alpha, bright));
    }

    /** A 3x3 pixel glyph; {@code cx, cy} is its top-left corner. */
    static void drawRune(GuiGraphics graphics, int cx, int cy, int rgb, int alpha, int variant) {
        if (alpha <= 0) {
            return;
        }
        int[] mask = switch (Math.floorMod(variant, 4)) {
            case 0 -> RUNE_X;
            case 1 -> RUNE_T;
            case 2 -> RUNE_CROSS;
            default -> RUNE_COLUMNS;
        };
        int color = argb(alpha, brighten(rgb, 0.35));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if ((mask[row] & (1 << (2 - col))) != 0) {
                    graphics.fill(cx + col, cy + row, cx + col + 1, cy + row + 1, color);
                }
            }
        }
    }

    private static final int[] RUNE_X = {0b101, 0b010, 0b101};
    private static final int[] RUNE_T = {0b111, 0b010, 0b010};
    private static final int[] RUNE_CROSS = {0b010, 0b111, 0b010};
    private static final int[] RUNE_COLUMNS = {0b101, 0b101, 0b101};

    static int alpha(double factor) {
        return clamp((int) Math.round(factor * 255.0), 0, 255);
    }

    static int argb(int alpha, int rgb) {
        return (clamp(alpha, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    static int brighten(int rgb, double amount) {
        double clamped = Math.max(0.0, Math.min(1.0, amount));
        int r = (int) Math.round(((rgb >> 16) & 0xFF) + (255 - ((rgb >> 16) & 0xFF)) * clamped);
        int g = (int) Math.round(((rgb >> 8) & 0xFF) + (255 - ((rgb >> 8) & 0xFF)) * clamped);
        int b = (int) Math.round((rgb & 0xFF) + (255 - (rgb & 0xFF)) * clamped);
        return (r << 16) | (g << 8) | b;
    }

    static int clamp(int value, int min, int max) {
        if (value < min) {
            return min;
        }
        return Math.min(value, max);
    }

    static double frac(double value) {
        return value - Math.floor(value);
    }

    static double hash01(long value) {
        long z = value;
        z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL;
        z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L;
        z = z ^ (z >>> 33);
        return (z & 0xFFFFFFL) / (double) 0x1000000L;
    }
}
