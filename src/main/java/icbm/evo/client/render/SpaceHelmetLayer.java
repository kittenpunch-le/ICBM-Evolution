package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import icbm.evo.ICBMEvo;
import icbm.evo.entity.MissileEntity;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Chicken;

/** Chickens that ride a missile dress for the occasion. */
public class SpaceHelmetLayer extends RenderLayer<Chicken, ChickenModel<Chicken>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ICBMEvo.id("space_chicken"), "helmet");
    private static final ResourceLocation TEXTURE = ICBMEvo.id("textures/entity/space_chicken.png");

    private final ModelPart helmet;

    public SpaceHelmetLayer(RenderLayerParent<Chicken, ChickenModel<Chicken>> parent, EntityModelSet models) {
        super(parent);
        helmet = models.bakeLayer(LAYER).getChild("helmet");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("helmet", CubeListBuilder.create()
            .texOffs(40, 12).addBox(-3, -6.5F, -4.5F, 6, 7, 6)
            .texOffs(0, 0).addBox(-3.5F, -7.25F, -5, 7, 1, 7)
            .texOffs(0, 9).addBox(-3.5F, 0.5F, -5, 7, 1, 7)
            .texOffs(0, 18).addBox(-4, -5, -3, 1, 4, 4)
            .texOffs(0, 18).addBox(3, -5, -3, 1, 4, 4)
            .texOffs(19, 19).addBox(1, -8.25F, -2, 2, 1, 2)
            .texOffs(30, 0).addBox(-2, -5, 1.5F, 4, 4, 1), PartPose.offset(0, 15, -4));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, Chicken chicken, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (!(chicken.getVehicle() instanceof MissileEntity)) {
            return;
        }
        pose.pushPose();
        if (chicken.isBaby()) {
            pose.translate(0, 5 / 16F, 2 / 16F);
        }
        helmet.xRot = headPitch * Mth.DEG_TO_RAD;
        helmet.yRot = headYaw * Mth.DEG_TO_RAD;
        helmet.render(pose, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
