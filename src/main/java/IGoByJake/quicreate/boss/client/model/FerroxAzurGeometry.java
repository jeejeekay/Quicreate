package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class FerroxAzurGeometry {
    private FerroxAzurGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_core = root.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(106, 38).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_core.addOrReplaceChild("co_t", CubeListBuilder.create()
                .texOffs(186, 38).addBox(-4.5F, -4.5F, -4.5F, 9.0F, 9.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.0F, 0.7854F));
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(122, 0).addBox(-11.0F, -5.0F, -11.0F, 22.0F, 8.0F, 21.0F)
                .texOffs(42, 38).addBox(-8.0F, -8.0F, -8.0F, 16.0F, 4.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_f", CubeListBuilder.create()
                .texOffs(342, 0).addBox(-9.0F, -8.0F, -3.0F, 18.0F, 17.0F, 6.0F)
                .texOffs(470, 59).addBox(-4.0F, -5.0F, -4.0F, 8.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 6.0F, -12.0F, 0.2094F, 0.0F, 0.0F));
        root.addOrReplaceChild("plate", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -10.0F, -9.0F, 5.0F, 20.0F, 18.0F)
                .texOffs(264, 0).addBox(1.0F, -7.0F, -6.0F, 2.0F, 14.0F, 12.0F)
                .texOffs(316, 59).addBox(2.4F, -2.0F, -4.0F, 1.0F, 4.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-10.0F, -6.0F, -9.0F, 20.0F, 12.0F, 18.0F)
                .texOffs(290, 38).addBox(-7.0F, -9.0F, -7.0F, 14.0F, 4.0F, 13.0F)
                .texOffs(490, 59).addBox(-3.0F, -1.0F, 8.0F, 6.0F, 6.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("spine", CubeListBuilder.create()
                .texOffs(166, 59).addBox(-5.0F, -3.0F, -3.5F, 10.0F, 6.0F, 7.0F)
                .texOffs(0, 75).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(390, 0).addBox(-6.0F, -6.0F, -5.0F, 12.0F, 12.0F, 9.0F)
                .texOffs(334, 59).addBox(-7.0F, -3.0F, -3.0F, 14.0F, 6.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(208, 0).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 13.0F, 14.0F)
                .texOffs(416, 38).addBox(-8.0F, -9.0F, -8.0F, 16.0F, 5.0F, 11.0F)
                .texOffs(344, 38).addBox(-5.0F, -3.0F, -16.0F, 10.0F, 8.0F, 9.0F)
                .texOffs(372, 59).addBox(-4.0F, -5.0F, -14.0F, 8.0F, 3.0F, 8.0F)
                .texOffs(16, 75).addBox(5.4F, -3.6F, -6.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(506, 59).addBox(1.4F, -1.2F, -16.6F, 2.0F, 2.0F, 1.0F)
                .texOffs(30, 75).addBox(-8.4F, -3.6F, -6.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(44, 75).addBox(-3.4F, -1.2F, -16.6F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(470, 38).addBox(-4.0F, -1.5F, -11.0F, 8.0F, 4.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("horn0", CubeListBuilder.create()
                .texOffs(432, 0).addBox(-4.5F, -4.5F, -6.0F, 9.0F, 9.0F, 12.0F)
                .texOffs(72, 59).addBox(-5.5F, -5.5F, -1.5F, 11.0F, 11.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("horn1", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-4.5F, -4.5F, -6.0F, 9.0F, 9.0F, 12.0F)
                .texOffs(100, 59).addBox(-5.5F, -5.5F, -1.5F, 11.0F, 11.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("horn2", CubeListBuilder.create()
                .texOffs(474, 0).addBox(-4.0F, -4.0F, -5.5F, 8.0F, 8.0F, 11.0F)
                .texOffs(200, 59).addBox(-5.0F, -5.0F, -1.5F, 10.0F, 10.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("horn3", CubeListBuilder.create()
                .texOffs(382, 38).addBox(-3.5F, -3.5F, -5.0F, 7.0F, 7.0F, 10.0F)
                .texOffs(252, 59).addBox(-4.5F, -4.5F, -1.5F, 9.0F, 9.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("horn4", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-2.5F, -2.5F, -5.5F, 5.0F, 5.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("thigh", CubeListBuilder.create()
                .texOffs(292, 0).addBox(-5.5F, -5.5F, -7.0F, 11.0F, 11.0F, 14.0F)
                .texOffs(32, 59).addBox(-6.5F, -4.0F, -4.0F, 13.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("shin", CubeListBuilder.create()
                .texOffs(146, 38).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 8.0F, 12.0F)
                .texOffs(446, 59).addBox(-2.0F, -5.0F, -4.0F, 4.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hoof", CubeListBuilder.create()
                .texOffs(222, 38).addBox(-6.0F, -6.0F, -7.0F, 5.0F, 6.0F, 12.0F)
                .texOffs(256, 38).addBox(1.0F, -6.0F, -7.0F, 5.0F, 6.0F, 12.0F)
                .texOffs(128, 59).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 4.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(226, 59).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 6.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("charm", CubeListBuilder.create()
                .texOffs(404, 59).addBox(-8.0F, -2.0F, -2.0F, 16.0F, 5.0F, 5.0F)
                .texOffs(276, 59).addBox(-8.0F, -9.0F, -2.0F, 5.0F, 7.0F, 5.0F)
                .texOffs(296, 59).addBox(3.0F, -9.0F, -2.0F, 5.0F, 7.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 128);
    }
}
