package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import icbm.evo.entity.LightBeamEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Pillar of light, from a bit below the ground to the top of the world. */
public class LightBeamRenderer extends EntityRenderer<LightBeamEntity> {
    private static final int DEPTH = 5;

    public LightBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LightBeamEntity beam, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float progress = beam.getProgress(partialTick);
        if (progress <= 0) {
            return;
        }
        pose.pushPose();
        pose.translate(-0.5, -DEPTH, -0.5);
        int height = Math.max(64, beam.level().getMaxBuildHeight() - beam.getBlockY() + DEPTH);
        BeaconRenderer.renderBeaconBeam(pose, buffer, BeaconRenderer.BEAM_LOCATION, partialTick, 1, beam.tickCount, 0, height,
            0xFF000000 | beam.getColor(), progress * beam.getSize(), progress * beam.getGlow());
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(LightBeamEntity beam) {
        return BeaconRenderer.BEAM_LOCATION;
    }
}
