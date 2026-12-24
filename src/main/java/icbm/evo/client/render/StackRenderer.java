package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import icbm.evo.entity.BalloonEntity;
import icbm.evo.entity.BombletEntity;
import icbm.evo.entity.GrenadeEntity;
import icbm.evo.entity.ParachuteEntity;
import icbm.evo.reg.ICBMItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Small things that are drawn as an item. */
public abstract class StackRenderer<T extends Entity> extends EntityRenderer<T> {
    protected StackRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.15F;
        shadowStrength = 0.75F;
    }

    protected abstract void draw(T entity, float partialTick, PoseStack pose, MultiBufferSource buffer, int light);

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        draw(entity, partialTick, pose, buffer, light);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    /** Turns flat things towards the viewer, but keeps them upright. */
    protected void faceViewer(PoseStack pose) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    public static class Grenade extends StackRenderer<GrenadeEntity> {
        public Grenade(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(GrenadeEntity grenade, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
            pose.translate(0, 0.2, 0);
            faceViewer(pose);
            pose.scale(0.6F, 0.6F, 0.6F);
            MissileRenderer.drawItem(grenade.getStack(), ItemDisplayContext.NONE, pose, buffer, light);
        }
    }

    public static class Bomblet extends StackRenderer<BombletEntity> {
        public Bomblet(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(BombletEntity bomblet, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
            pose.translate(0, 0.15, 0);
            pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, bomblet.yRotO, bomblet.getYRot()) - 180));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, bomblet.xRotO, bomblet.getXRot()) + 90));
            pose.translate(0, 0.2, 0);
            MissileRenderer.drawItem(bomblet.getStack(), ItemDisplayContext.NONE, pose, buffer, light);
        }
    }

    public static class Parachute extends StackRenderer<ParachuteEntity> {
        private final ItemStack stack = ICBMItems.PARACHUTE.toStack();

        public Parachute(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(ParachuteEntity parachute, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
            pose.translate(0, 0.125, 0);
            faceViewer(pose);
            float scale = parachute.getRenderScale();
            pose.scale(scale, scale, scale);
            MissileRenderer.drawItem(stack, ItemDisplayContext.NONE, pose, buffer, light);
        }
    }

    public static class Balloon extends StackRenderer<BalloonEntity> {
        private final ItemStack stack = ICBMItems.BALLOON.toStack();

        public Balloon(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(BalloonEntity balloon, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
            // A passenger hangs with its head at the holder, so the nozzle has to clear it
            pose.translate(0, balloon.getFirstPassenger() instanceof LivingEntity ? 0.6 : 0.25, 0);
            pose.mulPose(Axis.YP.rotationDegrees(balloon.getViewYRot(partialTick)));
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffer, light, OverlayTexture.NO_OVERLAY, minecraft.getModelManager().getModel(ExtraModels.BALLOON));
        }
    }
}
