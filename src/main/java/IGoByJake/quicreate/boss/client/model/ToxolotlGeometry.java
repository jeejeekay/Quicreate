package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class ToxolotlGeometry {
    private ToxolotlGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -7.0F, -12.0F, 16.0F, 13.0F, 25.0F)
                .texOffs(208, 0).addBox(-6.0F, -8.4F, -11.0F, 12.0F, 3.0F, 23.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(82, 0).addBox(-7.5F, -6.6F, -13.0F, 15.0F, 12.0F, 25.0F)
                .texOffs(278, 0).addBox(-5.0F, -8.0F, -12.0F, 10.0F, 3.0F, 23.0F)
                .texOffs(162, 0).addBox(-0.5F, -13.0F, -10.0F, 1.0F, 6.0F, 22.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("spine", CubeListBuilder.create()
                .texOffs(40, 38).addBox(-8.0F, -6.8F, -5.0F, 16.0F, 13.0F, 10.0F)
                .texOffs(302, 62).addBox(-5.5F, -8.2F, -5.0F, 11.0F, 3.0F, 10.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(458, 0).addBox(-6.5F, -5.5F, -11.0F, 13.0F, 11.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(344, 0).addBox(-9.5F, -5.0F, -11.0F, 19.0F, 7.0F, 18.0F)
                .texOffs(256, 62).addBox(-8.0F, -4.0F, -17.0F, 16.0F, 6.0F, 7.0F, new CubeDeformation(0.06F))
                .texOffs(162, 62).addBox(-6.0F, -6.6F, -9.0F, 12.0F, 3.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_el", CubeListBuilder.create()
                .texOffs(204, 79).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 4.0F, 4.0F)
                .texOffs(282, 79).addBox(0.5F, -2.8F, -2.4F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(8.6F, -4.6F, -7.0F, 0.0F, -0.1745F, 0.1745F));
        p_head.addOrReplaceChild("hd_er", CubeListBuilder.create()
                .texOffs(218, 79).addBox(-1.5F, -2.5F, -2.0F, 3.0F, 4.0F, 4.0F)
                .texOffs(288, 79).addBox(-1.5F, -2.8F, -2.4F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-8.6F, -4.6F, -7.0F, 0.0F, 0.1745F, -0.1745F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(128, 38).addBox(-9.0F, -1.0F, -15.0F, 18.0F, 4.0F, 17.0F)
                .texOffs(150, 79).addBox(-7.0F, -1.0F, -20.0F, 14.0F, 3.0F, 6.0F, new CubeDeformation(0.06F))
                .texOffs(0, 62).addBox(-7.0F, -2.0F, -17.0F, 14.0F, 1.0F, 16.0F)
                .texOffs(508, 62).addBox(5.9F, -3.0F, -13.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.18F))
                .texOffs(300, 79).addBox(4.1F, -3.0F, -18.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(304, 79).addBox(2.3F, -3.0F, -18.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(308, 79).addBox(-6.9F, -3.0F, -13.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.18F))
                .texOffs(312, 79).addBox(-5.1F, -3.0F, -18.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(316, 79).addBox(-3.3F, -3.0F, -18.5F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("vert", CubeListBuilder.create()
                .texOffs(268, 79).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(294, 79).addBox(-0.5F, -3.0F, -1.0F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("ribs", CubeListBuilder.create()
                .texOffs(320, 79).addBox(0.5F, -3.2F, -0.5F, 5.0F, 1.0F, 1.0F)
                .texOffs(502, 38).addBox(5.1F, -3.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.06F))
                .texOffs(332, 79).addBox(-5.5F, -3.2F, -0.5F, 5.0F, 1.0F, 1.0F)
                .texOffs(506, 38).addBox(-6.1F, -3.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(60, 62).addBox(-5.5F, -3.8F, -11.0F, 11.0F, 3.0F, 14.0F)
                .texOffs(246, 79).addBox(-3.0F, -2.6F, -15.0F, 6.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("gut", CubeListBuilder.create()
                .texOffs(344, 62).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("lamp", CubeListBuilder.create()
                .texOffs(500, 62).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rib0", CubeListBuilder.create()
                .texOffs(44, 79).addBox(-0.5F, -2.5F, -6.0F, 1.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rib1", CubeListBuilder.create()
                .texOffs(136, 79).addBox(-0.5F, -2.0F, -6.0F, 1.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rib2", CubeListBuilder.create()
                .texOffs(190, 79).addBox(-0.5F, -1.5F, -6.0F, 1.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rib3", CubeListBuilder.create()
                .texOffs(232, 79).addBox(-0.5F, -1.0F, -6.0F, 1.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tongue", CubeListBuilder.create()
                .texOffs(308, 38).addBox(-1.5F, -1.0F, -16.0F, 3.0F, 2.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tongue_tip", CubeListBuilder.create()
                .texOffs(348, 38).addBox(-1.5F, -1.0F, -16.0F, 3.0F, 2.0F, 17.0F)
                .texOffs(58, 79).addBox(-3.5F, -2.0F, -19.0F, 7.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("arm", CubeListBuilder.create()
                .texOffs(388, 38).addBox(-2.5F, -2.5F, -13.0F, 5.0F, 5.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("forearm", CubeListBuilder.create()
                .texOffs(426, 38).addBox(-2.5F, -2.5F, -13.0F, 5.0F, 5.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("thigh", CubeListBuilder.create()
                .texOffs(198, 38).addBox(-3.0F, -3.0F, -14.0F, 6.0F, 6.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("shin", CubeListBuilder.create()
                .texOffs(464, 38).addBox(-2.5F, -2.5F, -13.0F, 5.0F, 5.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_hoof = root.addOrReplaceChild("hoof", CubeListBuilder.create()
                .texOffs(84, 79).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hoof.addOrReplaceChild("hoof_t0", CubeListBuilder.create()
                .texOffs(368, 62).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(-3.0F, -1.0F, -3.0F, 0.0F, 0.6283F, 0.0F));
        p_hoof.addOrReplaceChild("hoof_t1", CubeListBuilder.create()
                .texOffs(390, 62).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-1.0F, -1.0F, -3.0F, 0.0F, 0.2094F, 0.0F));
        p_hoof.addOrReplaceChild("hoof_t2", CubeListBuilder.create()
                .texOffs(412, 62).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(1.0F, -1.0F, -3.0F, 0.0F, -0.2094F, 0.0F));
        p_hoof.addOrReplaceChild("hoof_t3", CubeListBuilder.create()
                .texOffs(434, 62).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(3.0F, -1.0F, -3.0F, 0.0F, -0.6283F, 0.0F));
        PartDefinition p_hind_hoof = root.addOrReplaceChild("hind_hoof", CubeListBuilder.create()
                .texOffs(110, 79).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hind_hoof.addOrReplaceChild("hind_hoof_t0", CubeListBuilder.create()
                .texOffs(456, 62).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(-3.0F, -1.0F, -3.0F, 0.0F, 0.6283F, 0.0F));
        p_hind_hoof.addOrReplaceChild("hind_hoof_t1", CubeListBuilder.create()
                .texOffs(478, 62).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-1.0F, -1.0F, -3.0F, 0.0F, 0.2094F, 0.0F));
        p_hind_hoof.addOrReplaceChild("hind_hoof_t2", CubeListBuilder.create()
                .texOffs(0, 79).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F), PartPose.offsetAndRotation(1.0F, -1.0F, -3.0F, 0.0F, -0.2094F, 0.0F));
        p_hind_hoof.addOrReplaceChild("hind_hoof_t3", CubeListBuilder.create()
                .texOffs(22, 79).addBox(-1.0F, -0.8F, -8.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(3.0F, -1.0F, -3.0F, 0.0F, -0.6283F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(240, 38).addBox(-4.0F, -5.0F, -9.0F, 8.0F, 10.0F, 10.0F)
                .texOffs(212, 62).addBox(-0.5F, -10.0F, -9.0F, 1.0F, 6.0F, 10.0F, new CubeDeformation(0.06F))
                .texOffs(234, 62).addBox(-0.5F, 4.0F, -9.0F, 1.0F, 5.0F, 10.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-2.5F, -5.0F, -14.0F, 5.0F, 9.0F, 15.0F)
                .texOffs(418, 0).addBox(-0.5F, -9.0F, -20.0F, 1.0F, 6.0F, 19.0F)
                .texOffs(92, 38).addBox(-0.5F, 3.0F, -18.0F, 1.0F, 5.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("charm", CubeListBuilder.create()
                .texOffs(276, 38).addBox(-4.0F, -6.0F, -4.0F, 8.0F, 12.0F, 8.0F)
                .texOffs(110, 62).addBox(-7.0F, 4.0F, -6.0F, 14.0F, 4.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 128);
    }
}
