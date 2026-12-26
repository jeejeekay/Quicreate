package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class SculkSpurGeometry {
    private SculkSpurGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_blade = root.addOrReplaceChild("blade", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -11.0F, -3.0F, 6.0F, 13.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p_sp_mid = p_blade.addOrReplaceChild("sp_mid", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-2.0F, -9.0F, -2.0F, 4.0F, 10.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -10.0F, 0.0F, 0.1396F, 0.7854F, 0.0F));
        p_sp_mid.addOrReplaceChild("sp_tip", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.1047F, 0.0F, 0.0F));
        p_blade.addOrReplaceChild("sp_side0", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(-4.0F, 0.0F, 1.0F, 0.1396F, 0.0F, -0.4538F));
        p_blade.addOrReplaceChild("sp_side1", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(4.0F, 0.0F, 1.0F, 0.1396F, 0.0F, 0.5236F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
