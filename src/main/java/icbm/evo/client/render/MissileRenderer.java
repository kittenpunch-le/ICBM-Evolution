package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import icbm.evo.entity.HeldItemMissileEntity;
import icbm.evo.entity.MissileEntity;
import icbm.evo.item.HeldContents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.neoforged.neoforge.common.Tags;

/** Missiles look like their item, turned the way they fly. */
public class MissileRenderer extends EntityRenderer<MissileEntity> {
    public MissileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MissileEntity missile, float unused, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        float yaw = Mth.rotLerp(partialTick, missile.yRotO, missile.getYRot()), pitch = Mth.lerp(partialTick, missile.xRotO, missile.getXRot());
        ItemStack held = missile instanceof HeldItemMissileEntity holder ? holder.getHeldItem() : ItemStack.EMPTY;
        pose.pushPose();
        pose.translate(0, 0.2, 0);
        draw(missile.getStack(), held, yaw, pitch, -0.8, pose, buffer, light);
        pose.popPose();
        super.render(missile, unused, partialTick, pose, buffer, light);
    }

    /** For missiles that wait in a launcher. */
    static void drawStack(ItemStack stack, float yaw, float pitch, PoseStack pose, MultiBufferSource buffer, int light) {
        draw(stack, HeldContents.get(stack), yaw, pitch, 0, pose, buffer, light);
    }

    /** The offset moves the missile along its length. The held item sits right behind the tip. */
    private static void draw(ItemStack stack, ItemStack held, float yaw, float pitch, double offset, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw - 180));
        pose.mulPose(Axis.XP.rotationDegrees(pitch - 90));
        pose.translate(0, offset, 0);
        drawItem(stack, ItemDisplayContext.NONE, pose, buffer, light);
        pose.popPose();
        if (!held.isEmpty()) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(yaw - 180));
            pose.mulPose(Axis.XP.rotationDegrees(pitch - 80));
            pose.translate(0, 1.1 + (offset == 0 ? 0 : -0.83), offset == 0 ? -0.27 : -0.12);
            if (!(held.getItem() instanceof TieredItem) && !held.is(Tags.Items.TOOLS)) {
                pose.scale(0.5F, 0.5F, 0.5F);
            }
            drawItem(held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, pose, buffer, light);
            pose.popPose();
        }
    }

    static void drawItem(ItemStack stack, ItemDisplayContext mode, PoseStack pose, MultiBufferSource buffer, int light) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, mode, light, OverlayTexture.NO_OVERLAY, pose, buffer, null, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(MissileEntity missile) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
