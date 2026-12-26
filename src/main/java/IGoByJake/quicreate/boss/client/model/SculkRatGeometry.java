package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class SculkRatGeometry {
    private SculkRatGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -4.0F, -6.0F, 7.0F, 7.0F, 13.0F)
                .texOffs(74, 0).addBox(-4.5F, -4.5F, -1.0F, 9.0F, 8.0F, 8.0F, new CubeDeformation(0.06F))
                .texOffs(24, 20).addBox(-3.0F, -5.5F, -3.0F, 6.0F, 2.0F, 9.0F), PartPose.offset(0.0F, 16.0F, 1.0F));
        p_body.addOrReplaceChild("back", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 6.0F, 11.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, -1.0F, 2.0F, 0.0F, 0.0F, 0.7854F));
        p_body.addOrReplaceChild("bloom", CubeListBuilder.create()
                .texOffs(28, 32).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(1.0F, -5.0F, 3.0F, 0.0F, 0.3491F, 0.2094F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(74, 20).addBox(-2.0F, -1.0F, -9.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(30, 39).addBox(1.5F, -1.5F, -5.4F, 2.0F, 1.0F, 1.0F)
                .texOffs(36, 39).addBox(-3.5F, -1.5F, -5.4F, 2.0F, 1.0F, 1.0F)
                .texOffs(24, 39).addBox(-1.0F, 1.5F, -8.8F, 2.0F, 3.0F, 1.0F), PartPose.offset(0.0F, -2.0F, -7.0F));
        p_head.addOrReplaceChild("nose", CubeListBuilder.create()
                .texOffs(16, 39).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.4F, -9.0F, 0.0F, 0.7854F, 0.0F));
        p_head.addOrReplaceChild("ear_l", CubeListBuilder.create()
                .texOffs(88, 32).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(2.4F, -2.2F, -1.0F, -0.1745F, -0.3491F, 0.384F));
        p_head.addOrReplaceChild("ear_r", CubeListBuilder.create()
                .texOffs(98, 32).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-2.4F, -2.2F, -1.0F, -0.1745F, 0.3491F, -0.384F));
        p_head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(12, 32).addBox(-1.5F, 0.0F, -4.0F, 3.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 2.0F, -4.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition p_leg_fl = p_body.addOrReplaceChild("leg_fl", CubeListBuilder.create()
                .texOffs(90, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(3.0F, 1.0F, -4.0F));
        p_leg_fl.addOrReplaceChild("low_fl", CubeListBuilder.create()
                .texOffs(108, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(40, 32).addBox(-1.0F, 2.5F, -3.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 3.5F, 0.0F));
        PartDefinition p_leg_hl = p_body.addOrReplaceChild("leg_hl", CubeListBuilder.create()
                .texOffs(102, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(3.0F, 1.0F, 5.0F));
        p_leg_hl.addOrReplaceChild("low_hl", CubeListBuilder.create()
                .texOffs(116, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(52, 32).addBox(-1.0F, 2.5F, -3.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 3.5F, 0.0F));
        PartDefinition p_leg_fr = p_body.addOrReplaceChild("leg_fr", CubeListBuilder.create()
                .texOffs(114, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(-3.0F, 1.0F, -4.0F));
        p_leg_fr.addOrReplaceChild("low_fr", CubeListBuilder.create()
                .texOffs(0, 39).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(64, 32).addBox(-1.0F, 2.5F, -3.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 3.5F, 0.0F));
        PartDefinition p_leg_hr = p_body.addOrReplaceChild("leg_hr", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(-3.0F, 1.0F, 5.0F));
        p_leg_hr.addOrReplaceChild("low_hr", CubeListBuilder.create()
                .texOffs(8, 39).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(76, 32).addBox(-1.0F, 2.5F, -3.0F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 3.5F, 0.0F));
        PartDefinition p_tail = p_body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(108, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.1396F, 0.0F, 0.0F));
        p_tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                .texOffs(54, 20).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, 0.2443F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
