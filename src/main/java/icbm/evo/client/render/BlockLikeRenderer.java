package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import icbm.evo.block.ExplosiveBlock;
import icbm.evo.entity.BombCartEntity;
import icbm.evo.entity.FlyingBlockEntity;
import icbm.evo.entity.PrimedExplosiveEntity;
import icbm.evo.reg.ICBMBlocks;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Entities that look like a block. */
public final class BlockLikeRenderer {
    /** Swells right before it goes off. */
    private static void swell(float fuse, PoseStack pose) {
        if (fuse < 10) {
            float progress = Mth.clamp(1 - fuse / 10, 0, 1);
            float scale = 1 + progress * progress * progress * 0.3F;
            pose.scale(scale, scale, scale);
        }
    }

    public static class Primed extends EntityRenderer<PrimedExplosiveEntity> {
        private final BlockRenderDispatcher blocks;

        public Primed(EntityRendererProvider.Context context) {
            super(context);
            blocks = context.getBlockRenderDispatcher();
            shadowRadius = 0.5F;
        }

        @Override
        public void render(PrimedExplosiveEntity primed, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
            BlockState state = ICBMBlocks.EXPLOSIVES.get(primed.getExplosive()).get().defaultBlockState().setValue(ExplosiveBlock.FACING, primed.getFacing());
            pose.pushPose();
            pose.translate(0, 0.5, 0);
            swell(primed.getFuse() - partialTick + 1, pose);
            pose.translate(-0.5, -0.5, -0.5);
            TntMinecartRenderer.renderWhiteSolidBlock(blocks, state, pose, buffer, light, primed.getFuse() / 5 % 2 == 0);
            pose.popPose();
            super.render(primed, yaw, partialTick, pose, buffer, light);
        }

        @Override
        public ResourceLocation getTextureLocation(PrimedExplosiveEntity primed) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }

    public static class BombCart extends MinecartRenderer<BombCartEntity> {
        private final BlockRenderDispatcher blocks;

        public BombCart(EntityRendererProvider.Context context) {
            super(context, ModelLayers.TNT_MINECART);
            blocks = context.getBlockRenderDispatcher();
        }

        @Override
        protected void renderMinecartContents(BombCartEntity cart, float partialTick, BlockState state, PoseStack pose, MultiBufferSource buffer, int light) {
            int fuse = cart.getFuse();
            if (cart.isPrimed()) {
                swell(fuse - partialTick + 1, pose);
            }
            TntMinecartRenderer.renderWhiteSolidBlock(blocks, state, pose, buffer, light, cart.isPrimed() && fuse / 5 % 2 == 0);
        }
    }

    public static class FlyingBlock extends EntityRenderer<FlyingBlockEntity> {
        private static final double MIDDLE = 0.49;

        private final BlockRenderDispatcher blocks;

        public FlyingBlock(EntityRendererProvider.Context context) {
            super(context);
            blocks = context.getBlockRenderDispatcher();
            shadowRadius = 0.5F;
        }

        @Override
        public void render(FlyingBlockEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
            BlockState state = entity.getBlockState();
            if (state.getRenderShape() != RenderShape.INVISIBLE) {
                pose.pushPose();
                pose.translate(0, MIDDLE, 0);
                pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(partialTick, entity.xRotO, entity.getXRot())));
                pose.translate(-0.5, -0.5, -0.5);
                blocks.renderSingleBlock(state, pose, buffer, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            super.render(entity, yaw, partialTick, pose, buffer, light);
        }

        @Override
        public ResourceLocation getTextureLocation(FlyingBlockEntity entity) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }

    private BlockLikeRenderer() {
    }
}
