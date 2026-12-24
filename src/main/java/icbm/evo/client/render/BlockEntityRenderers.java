package icbm.evo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import icbm.evo.ICBMEvo;
import icbm.evo.item.ExplosiveMissileItem;
import icbm.evo.machine.EmpExtenderBlockEntity;
import icbm.evo.machine.EmpTowerBlockEntity;
import icbm.evo.machine.launcher.CruiseLauncherBlockEntity;
import icbm.evo.machine.launcher.LauncherBaseBlockEntity;
import icbm.evo.reg.ICBMItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Moving parts of the machines, and the missiles in them. */
public final class BlockEntityRenderers {
    /** A missile standing on its pad. */
    public static class LauncherBase implements BlockEntityRenderer<LauncherBaseBlockEntity> {
        private static final double OFFSET = 2;

        public LauncherBase(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(LauncherBaseBlockEntity base, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
            if (base.getMissile().isEmpty()) {
                return;
            }
            Direction direction = base.getDirection();
            pose.pushPose();
            pose.translate(0.5 + direction.getStepX() * OFFSET, 0.5 + direction.getStepY() * OFFSET, 0.5 + direction.getStepZ() * OFFSET);
            // The nose points away from the pad. Upright missiles turn with the seat
            float yaw = direction.getAxis().isVertical() ? 180 - base.getSeatSide().toYRot() : -direction.toYRot();
            float pitch = direction == Direction.UP ? 90 : direction == Direction.DOWN ? -90 : 0;
            MissileRenderer.drawStack(base.getMissile(), yaw, pitch, pose, buffer, light);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(LauncherBaseBlockEntity base) {
            return new AABB(base.getBlockPos()).inflate(5);
        }

        @Override
        public boolean shouldRenderOffScreen(LauncherBaseBlockEntity base) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 256;
        }
    }

    /** The turning arm of the cruise launcher. */
    public static class CruiseLauncher implements BlockEntityRenderer<CruiseLauncherBlockEntity> {
        public static final ModelLayerLocation LAYER = new ModelLayerLocation(ICBMEvo.id("cruise_launcher"), "main");
        private static final ResourceLocation TEXTURE = ICBMEvo.id("textures/models/cruise_launcher_top.png");

        private final ModelPart root, turret, arm;

        public CruiseLauncher(BlockEntityRendererProvider.Context context) {
            root = context.bakeLayer(LAYER);
            turret = root.getChild("turret");
            arm = turret.getChild("arm");
        }

        public static LayerDefinition createLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition turret = mesh.getRoot().addOrReplaceChild("turret", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12, -2, -3, 24, 2, 6), PartPose.offset(0, 24, 0));
            CubeListBuilder post = CubeListBuilder.create()
                .texOffs(64, 0).addBox(10, -31, -3, 2, 6, 6)
                .texOffs(82, 0).addBox(10, -25, -3, 2, 23, 2)
                .texOffs(82, 0).addBox(10, -25, 1, 2, 23, 2)
                .texOffs(92, 0).addBox(9.5F, -12, -3.5F, 3, 10, 7)
                .texOffs(112, 0).addBox(12, -30, -2, 1, 4, 4);
            turret.addOrReplaceChild("left_post", post, PartPose.ZERO);
            turret.addOrReplaceChild("right_post", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-12, -31, -3, 2, 6, 6)
                .texOffs(82, 0).addBox(-12, -25, -3, 2, 23, 2)
                .texOffs(82, 0).addBox(-12, -25, 1, 2, 23, 2)
                .texOffs(92, 0).addBox(-12.5F, -12, -3.5F, 3, 10, 7)
                .texOffs(112, 0).addBox(-13, -30, -2, 1, 4, 4), PartPose.ZERO);
            float rise = (float) ((CruiseLauncherBlockEntity.HOLDER_HEIGHT - 1) * 16);
            PartDefinition arm = turret.addOrReplaceChild("arm", CubeListBuilder.create()
                .texOffs(0, 10).addBox(8, -2, -7, 2, 5, 14)
                .texOffs(0, 10).addBox(-10, -2, -7, 2, 5, 14)
                .texOffs(34, 14).addBox(-10, 8, -6, 20, 2, 4)
                .texOffs(34, 21).addBox(-10, 3, -6, 2, 5, 4)
                .texOffs(34, 21).addBox(8, 3, -6, 2, 5, 4)
                .texOffs(34, 14).addBox(-10, 8, 2, 20, 2, 4)
                .texOffs(34, 21).addBox(-10, 3, 2, 2, 5, 4)
                .texOffs(34, 21).addBox(8, 3, 2, 2, 5, 4), PartPose.offset(0, -rise, 0));
            CubeListBuilder shoe = CubeListBuilder.create()
                .texOffs(50, 22).addBox(-4, -1, -2, 8, 1, 4);
            arm.addOrReplaceChild("rear", shoe, PartPose.offset(0, 8, -4));
            arm.addOrReplaceChild("front", shoe, PartPose.offset(0, 8, 4));
            return LayerDefinition.create(mesh, 128, 128);
        }

        @Override
        public void render(CruiseLauncherBlockEntity launcher, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
            float yaw = launcher.getYaw(partialTick), pitch = launcher.getPitch(partialTick);
            pose.pushPose();
            pose.translate(0.5, 2.5, 0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            turret.yRot = -yaw * Mth.DEG_TO_RAD;
            arm.xRot = -pitch * Mth.DEG_TO_RAD;
            // Extend from the crossbars to the underside of each hull. Retract for other payloads.
            ModelPart rear = arm.getChild("rear"), front = arm.getChild("front");
            rear.yScale = front.yScale = 0.25F;
            if (launcher.getMissile().getItem() instanceof ExplosiveMissileItem missile) {
                switch (missile.getExplosive().getTier()) {
                    case ONE -> rear.yScale = front.yScale = 6.0F;
                    case TWO -> rear.yScale = front.yScale = 4.55F;
                    case THREE -> {
                        rear.yScale = 2.68F;
                        front.yScale = 4.9F;
                    }
                    case FOUR -> {
                        rear.yScale = 1.02F;
                        front.yScale = 5.67F;
                    }
                }
            } else if (launcher.getMissile().is(ICBMItems.SAM_MISSILE)) {
                rear.yScale = 4.87F;
                front.yScale = 5.87F;
            }
            root.render(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, overlay);
            pose.popPose();
            if (!launcher.getMissile().isEmpty()) {
                pose.pushPose();
                pose.translate(0.5, CruiseLauncherBlockEntity.HOLDER_HEIGHT, 0.5);
                MissileRenderer.drawStack(launcher.getMissile(), yaw, pitch, pose, buffer, light);
                pose.popPose();
            }
        }

        @Override
        public AABB getRenderBoundingBox(CruiseLauncherBlockEntity launcher) {
            return new AABB(launcher.getBlockPos()).inflate(4);
        }

        @Override
        public int getViewDistance() {
            return 256;
        }
    }

    /** Turning coils of the EMP tower and its extenders. */
    public static class Coil<T extends BlockEntity> implements BlockEntityRenderer<T> {
        private static final float SHOW_ELECTRIC = 0.2F;

        private final RandomSource random = RandomSource.create();

        public Coil(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(T tile, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
            EmpTowerBlockEntity tower = tile instanceof EmpTowerBlockEntity own ? own
                : tile instanceof EmpExtenderBlockEntity && tile.getLevel() != null ? EmpTowerBlockEntity.findBelow(tile.getLevel(), tile.getBlockPos()) : null;
            int height = tower == null ? 0 : tile.getBlockPos().getY() - tower.getBlockPos().getY();
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees((tower == null ? 0 : tower.getRotation(partialTick)) + height % 2 * 45));
            pose.translate(-0.5, 0, -0.5);
            draw(ExtraModels.COIL, 1, pose, buffer.getBuffer(RenderType.cutout()), light);
            if (tower != null && tower.getCharge() > SHOW_ELECTRIC) {
                draw(ExtraModels.ELECTRIC, 0.5F, pose, buffer.getBuffer(RenderType.entityTranslucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS)), 0xF000F0);
            }
            pose.popPose();
        }

        private void draw(ModelResourceLocation id, float alpha, PoseStack pose, VertexConsumer consumer, int light) {
            var model = Minecraft.getInstance().getModelManager().getModel(id);
            List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, random));
            for (Direction side : Direction.values()) {
                quads.addAll(model.getQuads(null, side, random));
            }
            for (BakedQuad quad : quads) {
                consumer.putBulkData(pose.last(), quad, 1, 1, 1, alpha, light, OverlayTexture.NO_OVERLAY);
            }
        }

        @Override
        public AABB getRenderBoundingBox(T tile) {
            return new AABB(tile.getBlockPos()).inflate(1);
        }
    }

    private BlockEntityRenderers() {
    }
}
