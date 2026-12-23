package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import icbm.evo.ICBMEvo;
import icbm.evo.blast.BlastShrapnel;
import icbm.evo.entity.FragmentEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Shrapnel looks like a short arrow, anvils like anvils. */
public class FragmentRenderer extends EntityRenderer<FragmentEntity> {
    private static final ResourceLocation TEXTURE = ICBMEvo.id("textures/entity/fragments/fragment.png");
    private static final float SCALE = 0.05625F, STEP = 0.15625F;
    private static final BlockState[] ANVILS = {Blocks.ANVIL.defaultBlockState(), Blocks.CHIPPED_ANVIL.defaultBlockState(), Blocks.DAMAGED_ANVIL.defaultBlockState()};

    private final EntityRendererProvider.Context context;

    public FragmentRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.context = context;
    }

    @Override
    public void render(FragmentEntity fragment, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        if (fragment.getKind() == BlastShrapnel.Kind.ANVIL) {
            // Picked by id, so that it stays the same from frame to frame
            BlockState state = ANVILS[Math.floorMod(fragment.getId(), ANVILS.length)].setValue(AnvilBlock.FACING, Direction.from2DDataValue(fragment.getId() / 3));
            pose.translate(-0.5, 0, -0.5);
            context.getBlockRenderDispatcher().renderSingleBlock(state, pose, buffer, light, OverlayTexture.NO_OVERLAY);
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, fragment.yRotO, fragment.getYRot()) - 90));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, fragment.xRotO, fragment.getXRot())));
            pose.mulPose(Axis.XP.rotationDegrees(45));
            pose.scale(SCALE, SCALE, SCALE);
            pose.translate(-4, 0, 0);
            VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            vertex(pose, consumer, -7, -2, -2, 0, STEP, light);
            vertex(pose, consumer, -7, -2, 2, STEP, STEP, light);
            vertex(pose, consumer, -7, 2, 2, STEP, STEP * 2, light);
            vertex(pose, consumer, -7, 2, -2, 0, STEP * 2, light);
            for (int i = 0; i < 2; i++) {
                pose.mulPose(Axis.XP.rotationDegrees(90));
                vertex(pose, consumer, -8, -2, 0, 0, 0, light);
                vertex(pose, consumer, 8, -2, 0, 0.5F, 0, light);
                vertex(pose, consumer, 8, 2, 0, 0.5F, STEP, light);
                vertex(pose, consumer, -8, 2, 0, 0, STEP, light);
            }
        }
        pose.popPose();
        super.render(fragment, yaw, partialTick, pose, buffer, light);
    }

    private static void vertex(PoseStack pose, VertexConsumer consumer, float x, float y, float z, float u, float v, int light) {
        consumer.addVertex(pose.last(), x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(FragmentEntity fragment) {
        return TEXTURE;
    }
}
