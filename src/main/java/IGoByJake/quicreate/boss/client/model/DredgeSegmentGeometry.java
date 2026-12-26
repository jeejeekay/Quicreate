package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class DredgeSegmentGeometry {
    private DredgeSegmentGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_segment = root.addOrReplaceChild("segment", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.5F, -7.5F, -10.0F, 15.0F, 15.0F, 20.0F)
                .texOffs(70, 0).addBox(-9.0F, -9.0F, -3.0F, 18.0F, 18.0F, 6.0F)
                .texOffs(22, 70).addBox(-6.5F, -6.5F, -12.0F, 13.0F, 13.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_segment.addOrReplaceChild("barrel", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-7.5F, -7.5F, -9.85F, 15.0F, 15.0F, 20.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_segment.addOrReplaceChild("band", CubeListBuilder.create()
                .texOffs(70, 35).addBox(-9.0F, -9.0F, -2.85F, 18.0F, 18.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_segment.addOrReplaceChild("seam", CubeListBuilder.create()
                .texOffs(54, 70).addBox(-6.5F, -6.5F, -11.85F, 13.0F, 13.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_segment.addOrReplaceChild("stack", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-2.0F, -9.0F, -3.0F, 4.0F, 10.0F, 7.0F)
                .texOffs(32, 87).addBox(-1.0F, -9.6F, -2.0F, 2.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 2.0F, -0.4538F, 0.0F, 0.0F));
        p_segment.addOrReplaceChild("vane_l", CubeListBuilder.create()
                .texOffs(86, 70).addBox(0.0F, -1.0F, -4.0F, 7.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(8.5F, 3.0F, 1.0F, 0.0F, 0.4189F, 0.3491F));
        p_segment.addOrReplaceChild("vane_r", CubeListBuilder.create()
                .texOffs(0, 87).addBox(-7.0F, -1.0F, -4.0F, 7.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(-8.5F, 3.0F, 1.0F, 0.0F, -0.4189F, -0.3491F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
