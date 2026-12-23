package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import icbm.evo.ICBMConfig;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.RedmatterEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A black hole: a dark sphere in a glowing pulsing shell, a red disk around it and rays of light. */
public class RedmatterRenderer extends EntityRenderer<RedmatterEntity> {
    private static final ResourceLocation DISK = ICBMEvo.id("textures/entity/redmatter/blackhole.png");
    private static final int SEGMENTS = 24;
    private static final int BEAM_CYCLE = 4000, BEAM_TURN = 200, MAX_BEAMS = 30, BEAM_SEED = 432;
    private static final int CORE = 0xFF000000, SHELL = 0xCC000033, DISK_COLOR = 0xFFFF0000;

    public RedmatterRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RedmatterEntity redmatter, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float size = redmatter.getShownSize(partialTick), time = redmatter.tickCount + partialTick;
        float scaled = ICBMConfig.REDMATTER_RENDER_SCALE.get().floatValue() * size;
        drawDisk(Math.max(0.2F, scaled * 3), time, pose, buffer.getBuffer(RenderType.entityTranslucent(DISK)));

        float radius = Math.max(scaled, 0.1F);
        float pulse = time % 40;
        pulse = (pulse > 20 ? 40 - pulse : pulse) * 0.0005F;
        VertexConsumer consumer = buffer.getBuffer(RenderType.debugQuads());
        drawSphere(radius * 0.8F, CORE, pose, consumer);
        drawSphere(radius * (1 + pulse), SHELL, pose, consumer);

        drawBeams(size, time, pose, buffer.getBuffer(RenderType.dragonRays()));
        super.render(redmatter, yaw, partialTick, pose, buffer, light);
    }

    private static void drawDisk(float size, float time, PoseStack pose, VertexConsumer consumer) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-time));
        float[][] corners = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
        for (float[] corner : corners) {
            consumer.addVertex(pose.last(), corner[0] * size, 0, corner[1] * size).setColor(DISK_COLOR).setUv(corner[0] / 2 + 0.5F, corner[1] / 2 + 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        }
        pose.popPose();
    }

    private static void drawSphere(float radius, int color, PoseStack pose, VertexConsumer consumer) {
        for (int row = 0; row < SEGMENTS / 2; row++) {
            for (int column = 0; column < SEGMENTS; column++) {
                corner(row, column, radius, color, pose, consumer);
                corner(row + 1, column, radius, color, pose, consumer);
                corner(row + 1, column + 1, radius, color, pose, consumer);
                corner(row, column + 1, radius, color, pose, consumer);
            }
        }
    }

    private static void corner(int row, int column, float radius, int color, PoseStack pose, VertexConsumer consumer) {
        float down = Mth.PI * row / (SEGMENTS / 2F), around = Mth.TWO_PI * column / SEGMENTS;
        consumer.addVertex(pose.last(), Mth.sin(down) * Mth.cos(around) * radius, Mth.cos(down) * radius, Mth.sin(down) * Mth.sin(around) * radius).setColor(color);
    }

    /** Like those of a dying ender dragon. Their number slowly rises and falls. */
    private static void drawBeams(float size, float time, PoseStack pose, VertexConsumer consumer) {
        float phase = time % BEAM_CYCLE / (BEAM_CYCLE / 2F);
        phase = phase > 1 ? 2 - phase : phase;
        int count = (int) ((phase + phase * phase) / 2 * MAX_BEAMS);
        float turn = time % BEAM_TURN / BEAM_TURN * 360;
        RandomSource random = RandomSource.create(BEAM_SEED);
        for (int i = 0; i < count; i++) {
            float length = (random.nextFloat() + 1) * size, width = Math.max(0.1F, random.nextFloat()) * size / 10;
            pose.pushPose();
            pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
            pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat() * 360 + turn));
            // Taken either way, or the beams would jump when the option changes
            int color = Mth.hsvToRgb(random.nextFloat(), 0.9F, 0.9F);
            int outer = ICBMConfig.COLORED_BEAMS.get() ? color & 0xFFFFFF : 0;
            float side = 0.866F * width;
            float[][] rim = {{-side, -0.5F * width}, {side, -0.5F * width}, {0, width}};
            for (int j = 0; j < 3; j++) {
                float[] a = rim[j], b = rim[(j + 1) % 3];
                consumer.addVertex(pose.last(), 0, 0, 0).setColor(0xFFFFFFFF);
                consumer.addVertex(pose.last(), a[0], length, a[1]).setColor(outer);
                consumer.addVertex(pose.last(), b[0], length, b[1]).setColor(outer);
            }
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(RedmatterEntity redmatter) {
        return DISK;
    }
}
