package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class DredgeHeadGeometry {
    private DredgeHeadGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -10.0F, -8.0F, 20.0F, 20.0F, 20.0F)
                .texOffs(160, 0).addBox(-11.5F, -11.5F, 8.0F, 23.0F, 23.0F, 5.0F)
                .texOffs(56, 40).addBox(-11.0F, -11.0F, -11.0F, 22.0F, 22.0F, 4.0F)
                .texOffs(210, 68).addBox(-6.0F, -6.0F, -13.0F, 12.0F, 12.0F, 4.0F)
                .texOffs(238, 0).addBox(10.1F, -6.0F, -6.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(230, 40).addBox(10.1F, -2.0F, -3.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(242, 68).addBox(10.1F, 2.0F, 0.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(166, 102).addBox(-11.1F, -6.0F, -6.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(180, 102).addBox(-11.1F, -2.0F, -3.0F, 1.0F, 2.0F, 6.0F)
                .texOffs(194, 102).addBox(-11.1F, 2.0F, 0.0F, 1.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(80, 0).addBox(-10.0F, -10.0F, -7.85F, 20.0F, 20.0F, 20.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_head.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-11.5F, -11.5F, 8.15F, 23.0F, 23.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_head.addOrReplaceChild("brow", CubeListBuilder.create()
                .texOffs(108, 40).addBox(-11.0F, -11.0F, -10.85F, 22.0F, 22.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_head.addOrReplaceChild("throat", CubeListBuilder.create()
                .texOffs(96, 85).addBox(-6.0F, -6.0F, -12.6F, 12.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_arm0 = p_head.addOrReplaceChild("arm0", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_petal0 = p_arm0.addOrReplaceChild("petal0", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-8.0F, -3.0F, -10.0F, 16.0F, 6.0F, 11.0F)
                .texOffs(128, 85).addBox(-1.5F, -5.0F, -13.0F, 3.0F, 3.0F, 13.0F)
                .texOffs(64, 102).addBox(-5.0F, 3.0F, -8.0F, 10.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -11.0F, 0.2967F, 0.0F, 0.0F));
        p_petal0.addOrReplaceChild("blade0", CubeListBuilder.create()
                .texOffs(162, 68).addBox(-6.0F, -3.0F, -6.0F, 12.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 0.5F, -10.0F, 0.0F, 0.7854F, 0.0F));
        p_petal0.addOrReplaceChild("point0", CubeListBuilder.create()
                .texOffs(224, 85).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -18.0F, 0.4189F, 0.7854F, 0.0F));
        PartDefinition p_arm1 = p_head.addOrReplaceChild("arm1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.094F));
        PartDefinition p_petal1 = p_arm1.addOrReplaceChild("petal1", CubeListBuilder.create()
                .texOffs(54, 68).addBox(-8.0F, -3.0F, -10.0F, 16.0F, 6.0F, 11.0F)
                .texOffs(160, 85).addBox(-1.5F, -5.0F, -13.0F, 3.0F, 3.0F, 13.0F)
                .texOffs(98, 102).addBox(-5.0F, 3.0F, -8.0F, 10.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -11.0F, 0.2967F, 0.0F, 0.0F));
        p_petal1.addOrReplaceChild("blade1", CubeListBuilder.create()
                .texOffs(0, 85).addBox(-6.0F, -3.0F, -6.0F, 12.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 0.5F, -10.0F, 0.0F, 0.7854F, 0.0F));
        p_petal1.addOrReplaceChild("point1", CubeListBuilder.create()
                .texOffs(0, 102).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -18.0F, 0.4189F, 0.7854F, 0.0F));
        PartDefinition p_arm2 = p_head.addOrReplaceChild("arm2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.189F));
        PartDefinition p_petal2 = p_arm2.addOrReplaceChild("petal2", CubeListBuilder.create()
                .texOffs(108, 68).addBox(-8.0F, -3.0F, -10.0F, 16.0F, 6.0F, 11.0F)
                .texOffs(192, 85).addBox(-1.5F, -5.0F, -13.0F, 3.0F, 3.0F, 13.0F)
                .texOffs(132, 102).addBox(-5.0F, 3.0F, -8.0F, 10.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -11.0F, 0.2967F, 0.0F, 0.0F));
        p_petal2.addOrReplaceChild("blade2", CubeListBuilder.create()
                .texOffs(48, 85).addBox(-6.0F, -3.0F, -6.0F, 12.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 0.5F, -10.0F, 0.0F, 0.7854F, 0.0F));
        p_petal2.addOrReplaceChild("point2", CubeListBuilder.create()
                .texOffs(32, 102).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -18.0F, 0.4189F, 0.7854F, 0.0F));
        PartDefinition p_fin_l = p_head.addOrReplaceChild("fin_l", CubeListBuilder.create()
                .texOffs(216, 0).addBox(-1.5F, -16.0F, -1.0F, 3.0F, 18.0F, 8.0F), PartPose.offsetAndRotation(8.0F, -9.0F, 4.0F, 0.4887F, 0.384F, 0.6632F));
        p_fin_l.addOrReplaceChild("fin_tip_l", CubeListBuilder.create()
                .texOffs(182, 40).addBox(-1.0F, -5.0F, -5.0F, 2.0F, 10.0F, 10.0F), PartPose.offsetAndRotation(0.0F, -15.0F, 3.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p_fin_r = p_head.addOrReplaceChild("fin_r", CubeListBuilder.create()
                .texOffs(160, 40).addBox(-1.5F, -16.0F, -1.0F, 3.0F, 18.0F, 8.0F), PartPose.offsetAndRotation(-8.0F, -9.0F, 4.0F, 0.4887F, -0.384F, -0.6632F));
        p_fin_r.addOrReplaceChild("fin_tip_r", CubeListBuilder.create()
                .texOffs(206, 40).addBox(-1.0F, -5.0F, -5.0F, 2.0F, 10.0F, 10.0F), PartPose.offsetAndRotation(0.0F, -15.0F, 3.0F, 0.7854F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}
