package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class RibSpikeGeometry {
    private RibSpikeGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("rib", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -11.0F, -4.0F, 8.0F, 12.0F, 8.0F)
                .texOffs(32, 0).addBox(-3.0F, -20.0F, -3.0F, 6.0F, 9.0F, 6.0F)
                .texOffs(0, 20).addBox(-1.5F, -28.0F, -1.5F, 3.0F, 8.0F, 3.0F), PartPose.offset(0.0F, 25.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
