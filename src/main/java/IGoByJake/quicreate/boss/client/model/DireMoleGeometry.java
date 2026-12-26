package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class DireMoleGeometry {
    private DireMoleGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_base = root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-26.0F, -23.0F, -30.0F, 52.0F, 46.0F, 33.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_base.addOrReplaceChild("bs_t", CubeListBuilder.create()
                .texOffs(170, 0).addBox(-22.0F, -22.0F, -29.0F, 44.0F, 44.0F, 31.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_belly = root.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(320, 0).addBox(-24.0F, -21.0F, -23.0F, 48.0F, 41.0F, 27.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_belly.addOrReplaceChild("by_t", CubeListBuilder.create()
                .texOffs(0, 79).addBox(-20.0F, -20.0F, -22.0F, 40.0F, 40.0F, 25.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(130, 79).addBox(-21.0F, -17.0F, -16.0F, 42.0F, 32.0F, 21.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_hump", CubeListBuilder.create()
                .texOffs(256, 79).addBox(-18.0F, -9.0F, -10.0F, 36.0F, 22.0F, 20.0F), PartPose.offsetAndRotation(0.0F, -8.0F, -12.0F, -0.384F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_sl", CubeListBuilder.create()
                .texOffs(450, 79).addBox(-7.0F, -11.0F, -8.0F, 14.0F, 22.0F, 17.0F), PartPose.offsetAndRotation(19.0F, -2.0F, -11.0F, 0.0F, 0.4189F, 0.1745F));
        p_chest.addOrReplaceChild("ch_rl0", CubeListBuilder.create()
                .texOffs(412, 183).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(8.0F, 11.0F, -15.0F, -0.4887F, 0.1396F, 0.0F));
        p_chest.addOrReplaceChild("ch_rl1", CubeListBuilder.create()
                .texOffs(450, 183).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(16.0F, 6.0F, -16.0F, -0.3142F, 0.4189F, 0.0F));
        p_chest.addOrReplaceChild("ch_sr", CubeListBuilder.create()
                .texOffs(0, 144).addBox(-7.0F, -11.0F, -8.0F, 14.0F, 22.0F, 17.0F), PartPose.offsetAndRotation(-19.0F, -2.0F, -11.0F, 0.0F, -0.4189F, -0.1745F));
        p_chest.addOrReplaceChild("ch_rr0", CubeListBuilder.create()
                .texOffs(0, 210).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(-8.0F, 11.0F, -15.0F, -0.4887F, -0.1396F, 0.0F));
        p_chest.addOrReplaceChild("ch_rr1", CubeListBuilder.create()
                .texOffs(38, 210).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(-16.0F, 6.0F, -16.0F, -0.3142F, -0.4189F, 0.0F));
        p_chest.addOrReplaceChild("ch_rb", CubeListBuilder.create()
                .texOffs(350, 183).addBox(-10.0F, -3.0F, -9.0F, 20.0F, 6.0F, 11.0F), PartPose.offsetAndRotation(0.0F, -12.0F, -21.0F, 0.4189F, 0.0F, 0.0F));
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(164, 144).addBox(-14.0F, -9.0F, -10.0F, 28.0F, 17.0F, 20.0F)
                .texOffs(62, 144).addBox(-17.0F, -12.0F, -5.0F, 34.0F, 20.0F, 17.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_br", CubeListBuilder.create()
                .texOffs(172, 183).addBox(-13.0F, -4.0F, -5.0F, 26.0F, 7.0F, 12.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -8.0F, 0.3142F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_pk", CubeListBuilder.create()
                .texOffs(44, 183).addBox(-9.0F, -6.0F, -5.0F, 18.0F, 10.0F, 14.0F), PartPose.offsetAndRotation(0.0F, -11.0F, 8.0F, -0.4538F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_cl", CubeListBuilder.create()
                .texOffs(452, 144).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 13.0F, 14.0F), PartPose.offsetAndRotation(14.0F, 2.0F, -4.0F, 0.0F, -0.3142F, 0.1396F));
        p_head.addOrReplaceChild("hd_tl0", CubeListBuilder.create()
                .texOffs(496, 144).addBox(-1.8F, 0.0F, -1.0F, 4.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(3.0F, 6.0F, -9.5F, -0.1047F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_tl1", CubeListBuilder.create()
                .texOffs(404, 210).addBox(-1.8F, 0.0F, -1.0F, 3.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(8.0F, 6.0F, -8.5F, -0.1047F, 0.0F, -0.1047F));
        p_head.addOrReplaceChild("hd_cr", CubeListBuilder.create()
                .texOffs(0, 183).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 13.0F, 14.0F), PartPose.offsetAndRotation(-14.0F, 2.0F, -4.0F, 0.0F, 0.3142F, -0.1396F));
        p_head.addOrReplaceChild("hd_tr0", CubeListBuilder.create()
                .texOffs(334, 210).addBox(-1.8F, 0.0F, -1.0F, 4.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(-3.0F, 6.0F, -9.5F, -0.1047F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd_tr1", CubeListBuilder.create()
                .texOffs(414, 210).addBox(-1.8F, 0.0F, -1.0F, 3.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(-8.0F, 6.0F, -8.5F, -0.1047F, 0.0F, 0.1047F));
        PartDefinition p_jaw = root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(248, 183).addBox(-11.0F, 0.0F, -9.0F, 22.0F, 5.0F, 13.0F)
                .texOffs(244, 210).addBox(-8.0F, -1.5F, -8.6F, 16.0F, 2.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_jaw.addOrReplaceChild("jw_l", CubeListBuilder.create()
                .texOffs(368, 210).addBox(-1.5F, -6.0F, -1.0F, 3.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(7.0F, 0.0F, -8.0F, 0.1396F, 0.0F, 0.1396F));
        p_jaw.addOrReplaceChild("jw_r", CubeListBuilder.create()
                .texOffs(378, 210).addBox(-1.5F, -6.0F, -1.0F, 3.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(-7.0F, 0.0F, -8.0F, 0.1396F, 0.0F, -0.1396F));
        PartDefinition p_nose = root.addOrReplaceChild("nose", CubeListBuilder.create()
                .texOffs(138, 210).addBox(-5.0F, -5.0F, -2.0F, 10.0F, 10.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_nose.addOrReplaceChild("ns_t", CubeListBuilder.create()
                .texOffs(168, 210).addBox(-4.5F, -4.5F, -2.6F, 9.0F, 9.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(314, 210).addBox(-3.5F, -3.5F, -2.0F, 7.0F, 7.0F, 3.0F)
                .texOffs(424, 210).addBox(-1.0F, -3.0F, -2.6F, 2.0F, 6.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler", CubeListBuilder.create()
                .texOffs(106, 210).addBox(-2.0F, -2.0F, -11.0F, 4.0F, 4.0F, 12.0F)
                .texOffs(346, 210).addBox(-1.4F, 1.4F, -9.0F, 3.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler_tip", CubeListBuilder.create()
                .texOffs(488, 183).addBox(-1.5F, -1.5F, -7.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(388, 210).addBox(-1.0F, -1.0F, -12.0F, 2.0F, 2.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_upper = root.addOrReplaceChild("upper", CubeListBuilder.create()
                .texOffs(368, 79).addBox(-8.0F, -8.0F, -21.0F, 16.0F, 16.0F, 25.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_upper.addOrReplaceChild("up_t", CubeListBuilder.create()
                .texOffs(330, 144).addBox(-7.0F, -7.0F, -9.0F, 14.0F, 14.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("fore", CubeListBuilder.create()
                .texOffs(260, 144).addBox(-7.0F, -7.0F, -18.0F, 14.0F, 14.0F, 21.0F)
                .texOffs(394, 144).addBox(-9.0F, -8.5F, -10.0F, 18.0F, 17.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hand", CubeListBuilder.create()
                .texOffs(108, 183).addBox(-10.0F, -6.0F, -8.0F, 20.0F, 11.0F, 12.0F)
                .texOffs(194, 210).addBox(-8.0F, -8.0F, -5.0F, 16.0F, 3.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_finger = root.addOrReplaceChild("finger", CubeListBuilder.create()
                .texOffs(318, 183).addBox(-2.5F, -3.5F, -9.0F, 5.0F, 7.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_fg_g = p_finger.addOrReplaceChild("fg_g", CubeListBuilder.create()
                .texOffs(470, 0).addBox(-2.2F, -3.0F, -16.0F, 4.0F, 6.0F, 16.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -8.0F, 0.4189F, 0.0F, 0.0F));
        PartDefinition p_fg_h = p_fg_g.addOrReplaceChild("fg_h", CubeListBuilder.create()
                .texOffs(76, 210).addBox(-1.7F, -2.5F, -11.0F, 3.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -16.0F, 0.5934F, 0.0F, 0.0F));
        p_fg_h.addOrReplaceChild("fg_i", CubeListBuilder.create()
                .texOffs(294, 210).addBox(-1.0F, -1.5F, -7.0F, 2.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -10.0F, 0.4189F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 256);
    }
}
