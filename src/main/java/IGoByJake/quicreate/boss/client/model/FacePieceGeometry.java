package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class FacePieceGeometry {
    private FacePieceGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_piece0 = root.addOrReplaceChild("piece0", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        p_piece0.addOrReplaceChild("fp_horn0", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -26.0F, -5.0F, 10.0F, 28.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, -0.1745F, 0.0F, 0.2443F));
        PartDefinition p_piece2 = root.addOrReplaceChild("piece2", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        p_piece2.addOrReplaceChild("fp_frill0", CubeListBuilder.create()
                .texOffs(80, 0).addBox(-14.0F, -26.0F, -3.0F, 28.0F, 28.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, -0.1396F, 0.0F, -0.1745F));
        PartDefinition p_piece1 = root.addOrReplaceChild("piece1", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        p_piece1.addOrReplaceChild("fp_horn1", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-5.0F, -26.0F, -5.0F, 10.0F, 28.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, -0.1745F, 0.0F, -0.2443F));
        PartDefinition p_piece3 = root.addOrReplaceChild("piece3", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        p_piece3.addOrReplaceChild("fp_frill1", CubeListBuilder.create()
                .texOffs(148, 0).addBox(-14.0F, -26.0F, -3.0F, 28.0F, 28.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, -0.1396F, 0.0F, 0.1745F));
        PartDefinition p_piece4 = root.addOrReplaceChild("piece4", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        p_piece4.addOrReplaceChild("fp_beak", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-11.0F, -22.0F, -4.0F, 22.0F, 24.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2443F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}
