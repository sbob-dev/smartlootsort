package com.sbob.smartlootsort.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.sbob.smartlootsort.SmartLootSortMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Draws translucent, alpha-fading loot beams above highlighted dropped items.
 * The beam is rendered entirely on the client during the particle stage.
 *
 * <p>Per-frame work is allocation-free: resolved settings come from the item cache,
 * entities are selected into preallocated arrays, and the nearest N items are kept
 * according to the max active item setting.
 */
@EventBusSubscriber(modid = SmartLootSortMod.MOD_ID, value = Dist.CLIENT)
public final class LootBeamRenderer {
    static final RenderType BEAM_RENDER_TYPE = RenderType.create(
            "smartlootsort_loot_beam",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    private static final float HALF_WIDTH = 0.075F;
    private static final float[] HEIGHT_STOPS = {0.0F, 0.35F, 0.72F, 1.0F};
    private static final float[] ALPHA_STOPS = {0.82F, 0.52F, 0.22F, 0.0F};

    private static final ItemEntity[] NEAREST_ITEMS =
            new ItemEntity[HighlightSettings.MAX_ACTIVE_ITEMS];
    private static final double[] NEAREST_DISTANCES =
            new double[HighlightSettings.MAX_ACTIVE_ITEMS];

    private LootBeamRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null
                || !HighlightSettings.areEffectsActive()
                || !HighlightSettings.isHighlightEnabled()) {
            return;
        }

        Vec3 cameraPos = event.getCamera().getPosition();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long timeMs = Util.getMillis();
        int limit = Math.min(HighlightSettings.getMaxActiveItems(), NEAREST_ITEMS.length);
        double maxDistance = HighlightSettings.getMaxEffectDistance();
        double maxDistanceSqr = maxDistance * maxDistance;
        int found = 0;

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || item.isRemoved() || !item.isAlive()) {
                continue;
            }
            if (item.getItem().isEmpty()) {
                continue;
            }
            double x = Mth.lerp(partialTick, item.xo, item.getX());
            double y = Mth.lerp(partialTick, item.yo, item.getY());
            double z = Mth.lerp(partialTick, item.zo, item.getZ());
            double dx = x - cameraPos.x;
            double dy = y - cameraPos.y;
            double dz = z - cameraPos.z;
            double distanceSqr = dx * dx + dy * dy + dz * dz;
            if (distanceSqr > maxDistanceSqr) {
                continue;
            }
            VisualConfig config = HighlightSettings.getItemConfig(item.getItem());
            if (!config.highlightActive() || !config.lootBeam()) {
                continue;
            }
            if (!event.getFrustum().isVisible(item.getBoundingBox())) {
                continue;
            }

            if (found < limit) {
                found++;
            } else if (distanceSqr >= NEAREST_DISTANCES[limit - 1]) {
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

        if (found == 0) {
            return;
        }

        Matrix4f matrix = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = bufferSource.getBuffer(BEAM_RENDER_TYPE);
        for (int i = 0; i < found; i++) {
            ItemEntity item = NEAREST_ITEMS[i];
            NEAREST_ITEMS[i] = null;
            VisualConfig config = HighlightSettings.getItemConfig(item.getItem());
            if (!config.highlightActive() || !config.lootBeam()) {
                continue;
            }
            float x = (float) (Mth.lerp(partialTick, item.xo, item.getX()) - cameraPos.x);
            float z = (float) (Mth.lerp(partialTick, item.zo, item.getZ()) - cameraPos.z);
            float baseY = (float) (Mth.lerp(partialTick, item.yo, item.getY()) - cameraPos.y)
                    + item.getBbHeight() * 0.35F;
            float pulse = HighlightRenderer.pulseFactor(config.rarity(), timeMs);
            drawBeam(consumer, matrix, x, baseY, z, config.beamHeight(), config.color(), pulse);
        }
        bufferSource.endBatch(BEAM_RENDER_TYPE);
    }

    static void drawBeam(VertexConsumer consumer, Matrix4f matrix, float x, float baseY,
            float z, float height, int rgb, float pulse) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;

        // Two crossed planes make the beam visible from every horizontal direction.
        drawPlane(consumer, matrix, x - HALF_WIDTH, z, x + HALF_WIDTH, z,
                baseY, height, red, green, blue, pulse);
        drawPlane(consumer, matrix, x, z - HALF_WIDTH, x, z + HALF_WIDTH,
                baseY, height, red, green, blue, pulse);
    }

    private static void drawPlane(VertexConsumer consumer, Matrix4f matrix,
            float x1, float z1, float x2, float z2, float baseY, float height,
            int red, int green, int blue, float pulse) {
        for (int i = 0; i < HEIGHT_STOPS.length - 1; i++) {
            float y0 = baseY + height * HEIGHT_STOPS[i];
            float y1 = baseY + height * HEIGHT_STOPS[i + 1];
            int alpha0 = clampAlpha(Math.round(ALPHA_STOPS[i] * pulse * 255.0F));
            int alpha1 = clampAlpha(Math.round(ALPHA_STOPS[i + 1] * pulse * 255.0F));
            vertex(consumer, matrix, x1, y0, z1, red, green, blue, alpha0);
            vertex(consumer, matrix, x2, y0, z2, red, green, blue, alpha0);
            vertex(consumer, matrix, x2, y1, z2, red, green, blue, alpha1);
            vertex(consumer, matrix, x1, y1, z1, red, green, blue, alpha1);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z,
            int red, int green, int blue, int alpha) {
        consumer.addVertex(matrix, x, y, z).setColor(red, green, blue, alpha);
    }

    private static int clampAlpha(int alpha) {
        return Math.max(0, Math.min(255, alpha));
    }
}
