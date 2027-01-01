package com.sbob.smartlootsort.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sbob.smartlootsort.SmartLootSortMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Draws loot beams above the nearest configured blocks from the scanner cache.
 */
@EventBusSubscriber(modid = SmartLootSortMod.MOD_ID, value = Dist.CLIENT)
public final class BlockBeamRenderer {
    private BlockBeamRenderer() {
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
        if (BlockEffectScanner.targets().isEmpty()) {
            return;
        }

        Vec3 cameraPos = event.getCamera().getPosition();
        double maxDistance = HighlightSettings.getMaxEffectDistance();
        double maxDistanceSqr = maxDistance * maxDistance;
        long timeMs = Util.getMillis();
        Matrix4f matrix = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        VertexConsumer consumer = null;
        int limit = HighlightSettings.getMaxActiveBlocks();
        int rendered = 0;
        for (BlockEffectScanner.Target target : BlockEffectScanner.targets()) {
            if (rendered >= limit) {
                break;
            }
            VisualConfig config = target.config();
            if (!config.highlightActive() || !config.lootBeam()) {
                continue;
            }
            double dx = target.pos().getX() + 0.5 - cameraPos.x;
            double dy = target.pos().getY() + 0.5 - cameraPos.y;
            double dz = target.pos().getZ() + 0.5 - cameraPos.z;
            if (dx * dx + dy * dy + dz * dz > maxDistanceSqr) {
                continue;
            }
            if (!event.getFrustum().isVisible(target.beamBounds())) {
                continue;
            }
            if (consumer == null) {
                consumer = bufferSource.getBuffer(LootBeamRenderer.BEAM_RENDER_TYPE);
            }
            float pulse = HighlightRenderer.pulseFactor(config.rarity(), timeMs);
            float baseY = (float) (target.pos().getY() + 1.0 - cameraPos.y);
            LootBeamRenderer.drawBeam(consumer, matrix, (float) dx, baseY, (float) dz,
                    config.beamHeight(), config.color(), pulse);
            rendered++;
        }
        if (consumer != null) {
            bufferSource.endBatch(LootBeamRenderer.BEAM_RENDER_TYPE);
        }
    }
}
