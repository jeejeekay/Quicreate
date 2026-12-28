package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class DireMoleGeometry {
    private DireMoleGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-26.0F, -23.0F, -30.0F, 52.0F, 46.0F, 33.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(170, 0).addBox(-24.0F, -21.0F, -23.0F, 48.0F, 41.0F, 27.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(320, 0).addBox(-21.0F, -17.0F, -16.0F, 42.0F, 32.0F, 21.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_hump", CubeListBuilder.create()
                .texOffs(0, 79).addBox(-18.0F, -9.0F, -10.0F, 36.0F, 22.0F, 20.0F), PartPose.offsetAndRotation(0.0F, -8.0F, -12.0F, -0.384F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_sl", CubeListBuilder.create()
                .texOffs(446, 0).addBox(-7.0F, -11.0F, -8.0F, 14.0F, 22.0F, 17.0F), PartPose.offsetAndRotation(19.0F, -2.0F, -11.0F, 0.0F, 0.4189F, 0.1745F));
        p_chest.addOrReplaceChild("ch_rl0", CubeListBuilder.create()
                .texOffs(132, 156).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(8.0F, 11.0F, -15.0F, -0.4887F, 0.1396F, 0.0F));
        p_chest.addOrReplaceChild("ch_rl1", CubeListBuilder.create()
                .texOffs(170, 156).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(16.0F, 6.0F, -16.0F, -0.3142F, 0.4189F, 0.0F));
        p_chest.addOrReplaceChild("ch_sr", CubeListBuilder.create()
                .texOffs(194, 79).addBox(-7.0F, -11.0F, -8.0F, 14.0F, 22.0F, 17.0F), PartPose.offsetAndRotation(-19.0F, -2.0F, -11.0F, 0.0F, -0.4189F, -0.1745F));
        p_chest.addOrReplaceChild("ch_rr0", CubeListBuilder.create()
                .texOffs(208, 156).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(-8.0F, 11.0F, -15.0F, -0.4887F, -0.1396F, 0.0F));
        p_chest.addOrReplaceChild("ch_rr1", CubeListBuilder.create()
                .texOffs(246, 156).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(-16.0F, 6.0F, -16.0F, -0.3142F, -0.4189F, 0.0F));
        p_chest.addOrReplaceChild("ch_rb", CubeListBuilder.create()
                .texOffs(70, 156).addBox(-10.0F, -3.0F, -9.0F, 20.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(0.0F, -12.0F, -21.0F, 0.4189F, 0.0F, 0.0F));
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(358, 79).addBox(-14.0F, -9.0F, -10.0F, 28.0F, 17.0F, 20.0F)
                .texOffs(256, 79).addBox(-17.0F, -12.0F, -5.0F, 34.0F, 20.0F, 17.0F, new CubeDeformation(0.06F))
                .texOffs(120, 174).addBox(-11.0F, 5.0F, -10.8F, 22.0F, 3.0F, 2.0F, new CubeDeformation(0.06F))
                .texOffs(168, 174).addBox(-9.0F, 8.0F, -9.6F, 3.0F, 3.0F, 2.0F)
                .texOffs(100, 174).addBox(-5.0F, 8.0F, -9.6F, 3.0F, 4.0F, 2.0F)
                .texOffs(110, 174).addBox(2.0F, 8.0F, -9.6F, 3.0F, 4.0F, 2.0F)
                .texOffs(178, 174).addBox(6.0F, 8.0F, -9.6F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_br", CubeListBuilder.create()
                .texOffs(390, 121).addBox(-13.0F, -4.0F, -5.0F, 26.0F, 7.0F, 12.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -8.0F, 0.3142F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_pk", CubeListBuilder.create()
                .texOffs(222, 121).addBox(-9.0F, -6.0F, -5.0F, 18.0F, 10.0F, 14.0F), PartPose.offsetAndRotation(0.0F, -11.0F, 8.0F, -0.4538F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_cl", CubeListBuilder.create()
                .texOffs(134, 121).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 13.0F, 14.0F), PartPose.offsetAndRotation(14.0F, 2.0F, -4.0F, 0.0F, -0.3142F, 0.1396F));
        p_head.addOrReplaceChild("hd_cr", CubeListBuilder.create()
                .texOffs(178, 121).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 13.0F, 14.0F), PartPose.offsetAndRotation(-14.0F, 2.0F, -4.0F, 0.0F, 0.3142F, -0.1396F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 156).addBox(-11.0F, 1.0F, -9.0F, 22.0F, 5.0F, 13.0F)
                .texOffs(402, 156).addBox(-9.0F, -0.5F, -8.2F, 18.0F, 2.0F, 10.0F)
                .texOffs(188, 174).addBox(-7.0F, -2.5F, -8.6F, 3.0F, 3.0F, 2.0F)
                .texOffs(198, 174).addBox(4.0F, -2.5F, -8.6F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_nose = root.addOrReplaceChild("nose", CubeListBuilder.create()
                .texOffs(346, 156).addBox(-5.0F, -5.0F, -2.0F, 10.0F, 10.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_nose.addOrReplaceChild("ns_t", CubeListBuilder.create()
                .texOffs(376, 156).addBox(-4.5F, -4.5F, -2.6F, 9.0F, 9.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(42, 174).addBox(-3.5F, -3.5F, -2.0F, 7.0F, 7.0F, 3.0F)
                .texOffs(498, 121).addBox(-1.0F, -3.0F, -2.6F, 2.0F, 6.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler", CubeListBuilder.create()
                .texOffs(314, 156).addBox(-2.0F, -2.0F, -11.0F, 4.0F, 4.0F, 12.0F)
                .texOffs(62, 174).addBox(-1.4F, 1.4F, -9.0F, 3.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler_tip", CubeListBuilder.create()
                .texOffs(0, 174).addBox(-1.5F, -1.5F, -7.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(84, 174).addBox(-1.0F, -1.0F, -12.0F, 2.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_upper = root.addOrReplaceChild("upper", CubeListBuilder.create()
                .texOffs(112, 79).addBox(-8.0F, -8.0F, -21.0F, 16.0F, 16.0F, 25.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_upper.addOrReplaceChild("up_t", CubeListBuilder.create()
                .texOffs(70, 121).addBox(-7.0F, -7.0F, -9.0F, 14.0F, 14.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("fore", CubeListBuilder.create()
                .texOffs(0, 121).addBox(-7.0F, -7.0F, -18.0F, 14.0F, 14.0F, 21.0F)
                .texOffs(454, 79).addBox(-9.0F, -8.5F, -10.0F, 18.0F, 17.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hand", CubeListBuilder.create()
                .texOffs(286, 121).addBox(-10.0F, -6.0F, -8.0F, 20.0F, 11.0F, 12.0F)
                .texOffs(458, 156).addBox(-8.0F, -8.0F, -5.0F, 16.0F, 3.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_finger = root.addOrReplaceChild("finger", CubeListBuilder.create()
                .texOffs(466, 121).addBox(-2.5F, -3.5F, -9.0F, 5.0F, 7.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_fg_g = p_finger.addOrReplaceChild("fg_g", CubeListBuilder.create()
                .texOffs(350, 121).addBox(-2.2F, -3.0F, -16.0F, 4.0F, 6.0F, 16.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -8.0F, 0.4189F, 0.0F, 0.0F));
        PartDefinition p_fg_h = p_fg_g.addOrReplaceChild("fg_h", CubeListBuilder.create()
                .texOffs(284, 156).addBox(-1.7F, -2.5F, -11.0F, 3.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -16.0F, 0.5934F, 0.0F, 0.0F));
        p_fg_h.addOrReplaceChild("fg_i", CubeListBuilder.create()
                .texOffs(22, 174).addBox(-1.0F, -1.5F, -7.0F, 2.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -10.0F, 0.4189F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 256);
    }
}
