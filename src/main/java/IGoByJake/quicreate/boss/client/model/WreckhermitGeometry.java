package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class WreckhermitGeometry {
    private WreckhermitGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_carapace = root.addOrReplaceChild("carapace", CubeListBuilder.create()
                .texOffs(124, 0).addBox(-23.0F, -9.0F, -24.0F, 46.0F, 15.0F, 40.0F)
                .texOffs(268, 100).addBox(-18.0F, -13.0F, -20.0F, 36.0F, 6.0F, 30.0F)
                .texOffs(78, 56).addBox(-19.0F, 5.0F, -22.0F, 38.0F, 6.0F, 36.0F)
                .texOffs(0, 176).addBox(-16.0F, -8.0F, 14.0F, 32.0F, 18.0F, 12.0F)
                .texOffs(126, 245).addBox(-14.0F, -14.6F, -8.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(150, 245).addBox(9.0F, -15.0F, -12.0F, 6.0F, 3.0F, 6.0F)
                .texOffs(174, 245).addBox(2.0F, -14.4F, 2.0F, 6.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_carapace.addOrReplaceChild("cp_f", CubeListBuilder.create()
                .texOffs(0, 100).addBox(-14.0F, -6.0F, -14.0F, 28.0F, 12.0F, 28.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, -2.0F, -21.0F, 0.0F, 0.7854F, 0.0F));
        p_carapace.addOrReplaceChild("cp_s0", CubeListBuilder.create()
                .texOffs(488, 0).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                .texOffs(320, 245).addBox(-1.5F, -12.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(-18.0F, -8.0F, -17.0F, -0.5236F, -0.5027F, 0.0F));
        p_carapace.addOrReplaceChild("cp_s1", CubeListBuilder.create()
                .texOffs(430, 206).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                .texOffs(332, 245).addBox(-1.5F, -12.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(-7.0F, -8.0F, -29.0F, -0.5236F, -0.1955F, 0.0F));
        p_carapace.addOrReplaceChild("cp_s2", CubeListBuilder.create()
                .texOffs(454, 206).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                .texOffs(344, 245).addBox(-1.5F, -12.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(7.0F, -8.0F, -29.0F, -0.5236F, 0.1955F, 0.0F));
        p_carapace.addOrReplaceChild("cp_s3", CubeListBuilder.create()
                .texOffs(478, 206).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                .texOffs(356, 245).addBox(-1.5F, -12.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(18.0F, -8.0F, -17.0F, -0.5236F, 0.5027F, 0.0F));
        p_carapace.addOrReplaceChild("cp_wl", CubeListBuilder.create()
                .texOffs(296, 56).addBox(-5.0F, -5.0F, -16.0F, 10.0F, 9.0F, 32.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(22.0F, -4.0F, -4.0F, 0.0F, 0.0F, 0.4189F));
        p_carapace.addOrReplaceChild("cp_tl0", CubeListBuilder.create()
                .texOffs(490, 140).addBox(-2.0F, -7.0F, -2.5F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(27.0F, -3.0F, -14.0F, 0.0F, 0.0F, 1.222F));
        p_carapace.addOrReplaceChild("cp_tl1", CubeListBuilder.create()
                .texOffs(82, 230).addBox(-2.0F, -7.0F, -2.5F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(27.0F, -3.0F, -4.0F, 0.0F, 0.0F, 1.222F));
        p_carapace.addOrReplaceChild("cp_tl2", CubeListBuilder.create()
                .texOffs(100, 230).addBox(-2.0F, -7.0F, -2.5F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(27.0F, -3.0F, 6.0F, 0.0F, 0.0F, 1.222F));
        p_carapace.addOrReplaceChild("cp_wr", CubeListBuilder.create()
                .texOffs(380, 56).addBox(-5.0F, -5.0F, -16.0F, 10.0F, 9.0F, 32.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-22.0F, -4.0F, -4.0F, 0.0F, 0.0F, -0.4189F));
        p_carapace.addOrReplaceChild("cp_tr0", CubeListBuilder.create()
                .texOffs(118, 230).addBox(-2.0F, -7.0F, -2.5F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(-27.0F, -3.0F, -14.0F, 0.0F, 0.0F, -1.222F));
        p_carapace.addOrReplaceChild("cp_tr1", CubeListBuilder.create()
                .texOffs(136, 230).addBox(-2.0F, -7.0F, -2.5F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(-27.0F, -3.0F, -4.0F, 0.0F, 0.0F, -1.222F));
        p_carapace.addOrReplaceChild("cp_tr2", CubeListBuilder.create()
                .texOffs(154, 230).addBox(-2.0F, -7.0F, -2.5F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(-27.0F, -3.0F, 6.0F, 0.0F, 0.0F, -1.222F));
        PartDefinition p_coil = root.addOrReplaceChild("coil", CubeListBuilder.create()
                .texOffs(132, 140).addBox(-9.0F, -9.0F, -13.0F, 18.0F, 18.0F, 15.0F)
                .texOffs(362, 230).addBox(-9.0F, -11.0F, -9.0F, 18.0F, 3.0F, 7.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_coil.addOrReplaceChild("cl", CubeListBuilder.create()
                .texOffs(198, 140).addBox(-9.0F, -9.0F, -12.85F, 18.0F, 18.0F, 15.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_coil_tip = root.addOrReplaceChild("coil_tip", CubeListBuilder.create()
                .texOffs(374, 176).addBox(-7.0F, -7.0F, -9.0F, 14.0F, 14.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_coil_tip.addOrReplaceChild("ct", CubeListBuilder.create()
                .texOffs(424, 176).addBox(-7.0F, -7.0F, -8.85F, 14.0F, 14.0F, 11.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_coil_tip.addOrReplaceChild("ct_h", CubeListBuilder.create()
                .texOffs(472, 100).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, 0.7854F, 0.0F));
        PartDefinition p_face = root.addOrReplaceChild("face", CubeListBuilder.create()
                .texOffs(310, 176).addBox(-10.0F, -7.0F, -8.0F, 20.0F, 13.0F, 12.0F)
                .texOffs(412, 230).addBox(-7.0F, 2.0F, -11.0F, 14.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_face.addOrReplaceChild("fc_p", CubeListBuilder.create()
                .texOffs(304, 206).addBox(-7.0F, -3.0F, -9.0F, 14.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(0.0F, -6.0F, -7.0F, 0.3491F, 0.0F, 0.0F));
        root.addOrReplaceChild("stalk", CubeListBuilder.create()
                .texOffs(234, 206).addBox(-2.0F, -2.0F, -13.0F, 4.0F, 4.0F, 14.0F)
                .texOffs(0, 230).addBox(-4.0F, -4.0F, -19.0F, 8.0F, 8.0F, 7.0F)
                .texOffs(450, 230).addBox(-4.4F, -4.6F, -17.0F, 9.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler", CubeListBuilder.create()
                .texOffs(326, 140).addBox(-0.5F, -0.5F, -30.0F, 1.0F, 1.0F, 31.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("palp", CubeListBuilder.create()
                .texOffs(400, 206).addBox(-2.0F, -2.0F, -10.0F, 4.0F, 5.0F, 11.0F)
                .texOffs(304, 245).addBox(-1.5F, -1.0F, -14.0F, 3.0F, 3.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_femur = root.addOrReplaceChild("femur", CubeListBuilder.create()
                .texOffs(400, 0).addBox(-4.0F, -4.0F, -35.0F, 8.0F, 8.0F, 36.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_femur.addOrReplaceChild("fe_s", CubeListBuilder.create()
                .texOffs(226, 230).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -4.0F, -16.0F, -0.5934F, 0.0F, 0.0F));
        PartDefinition p_tibia = root.addOrReplaceChild("tibia", CubeListBuilder.create()
                .texOffs(432, 140).addBox(-3.5F, -4.0F, -20.0F, 7.0F, 8.0F, 22.0F)
                .texOffs(198, 206).addBox(-2.5F, -3.0F, -32.0F, 5.0F, 6.0F, 13.0F)
                .texOffs(30, 230).addBox(-1.5F, -1.5F, -42.0F, 3.0F, 3.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_tibia.addOrReplaceChild("tb_s0", CubeListBuilder.create()
                .texOffs(498, 230).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 6.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -3.0F, -8.0F, -0.6981F, 0.0F, 0.0F));
        p_tibia.addOrReplaceChild("tb_s1", CubeListBuilder.create()
                .texOffs(292, 245).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 6.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -3.0F, -18.0F, -0.6981F, 0.0F, 0.0F));
        root.addOrReplaceChild("arm", CubeListBuilder.create()
                .texOffs(192, 100).addBox(-4.5F, -4.5F, -28.0F, 9.0F, 9.0F, 29.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_wrist = root.addOrReplaceChild("wrist", CubeListBuilder.create()
                .texOffs(400, 100).addBox(-5.0F, -5.0F, -25.0F, 10.0F, 10.0F, 26.0F)
                .texOffs(142, 176).addBox(-6.5F, -6.5F, -14.0F, 13.0F, 13.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_wrist.addOrReplaceChild("wr_s", CubeListBuilder.create()
                .texOffs(58, 230).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 8.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -6.0F, -12.0F, -0.4189F, 0.0F, 0.0F));
        PartDefinition p_claw_l = root.addOrReplaceChild("claw_l", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-17.0F, -14.0F, -24.0F, 34.0F, 28.0F, 28.0F)
                .texOffs(0, 206).addBox(-13.0F, -17.0F, -20.0F, 26.0F, 4.0F, 20.0F)
                .texOffs(226, 56).addBox(2.0F, -11.0F, -42.0F, 15.0F, 22.0F, 20.0F, new CubeDeformation(0.06F))
                .texOffs(464, 56).addBox(0.0F, -8.0F, -40.0F, 4.0F, 16.0F, 17.0F)
                .texOffs(242, 230).addBox(-13.0F, -20.0F, -18.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.06F))
                .texOffs(266, 230).addBox(-3.0F, -20.0F, -20.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.06F))
                .texOffs(290, 230).addBox(7.0F, -20.0F, -18.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.06F))
                .texOffs(314, 230).addBox(-9.0F, -20.0F, -7.0F, 6.0F, 5.0F, 6.0F)
                .texOffs(338, 230).addBox(3.0F, -20.0F, -7.0F, 6.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_claw_l.addOrReplaceChild("cw_o", CubeListBuilder.create()
                .texOffs(296, 0).addBox(-15.0F, -15.0F, -12.0F, 30.0F, 30.0F, 22.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, 0.0F, 0.7854F));
        p_claw_l.addOrReplaceChild("cw_k0", CubeListBuilder.create()
                .texOffs(172, 230).addBox(-2.0F, -5.0F, -2.5F, 4.0F, 7.0F, 5.0F), PartPose.offsetAndRotation(17.0F, -7.0F, -28.0F, 0.0F, 0.0F, 1.571F));
        p_claw_l.addOrReplaceChild("cw_k1", CubeListBuilder.create()
                .texOffs(190, 230).addBox(-2.0F, -5.0F, -2.5F, 4.0F, 7.0F, 5.0F), PartPose.offsetAndRotation(17.0F, 0.0F, -26.0F, 0.0F, 0.0F, 1.571F));
        p_claw_l.addOrReplaceChild("cw_k2", CubeListBuilder.create()
                .texOffs(208, 230).addBox(-2.0F, -5.0F, -2.5F, 4.0F, 7.0F, 5.0F), PartPose.offsetAndRotation(17.0F, 7.0F, -24.0F, 0.0F, 0.0F, 1.571F));
        root.addOrReplaceChild("finger_l", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-9.0F, -9.0F, -23.0F, 13.0F, 18.0F, 26.0F)
                .texOffs(390, 140).addBox(2.0F, -7.0F, -21.0F, 4.0F, 14.0F, 17.0F)
                .texOffs(148, 206).addBox(-7.0F, -12.0F, -18.0F, 9.0F, 4.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_claw_r = root.addOrReplaceChild("claw_r", CubeListBuilder.create()
                .texOffs(112, 100).addBox(-7.0F, -6.0F, -22.0F, 14.0F, 12.0F, 26.0F)
                .texOffs(92, 206).addBox(-5.0F, -9.0F, -17.0F, 10.0F, 4.0F, 18.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_cr_a = p_claw_r.addOrReplaceChild("cr_a", CubeListBuilder.create()
                .texOffs(0, 140).addBox(-3.0F, -5.0F, -24.0F, 6.0F, 10.0F, 26.0F), PartPose.offsetAndRotation(-5.0F, 0.0F, -20.0F, 0.0F, 0.08727F, 0.0F));
        PartDefinition p_cr_b = p_cr_a.addOrReplaceChild("cr_b", CubeListBuilder.create()
                .texOffs(88, 176).addBox(-2.5F, -4.0F, -20.0F, 5.0F, 8.0F, 22.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -23.0F, 0.0F, -0.1571F, 0.0F));
        p_cr_b.addOrReplaceChild("cr_c", CubeListBuilder.create()
                .texOffs(474, 176).addBox(-1.5F, -2.5F, -13.0F, 3.0F, 5.0F, 15.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -19.0F, 0.0F, -0.2443F, 0.0F));
        p_claw_r.addOrReplaceChild("cr_t0", CubeListBuilder.create()
                .texOffs(480, 230).addBox(-1.5F, -2.0F, -4.5F, 3.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(-2.6F, 0.0F, -25.0F, 0.0F, 0.7854F, 0.0F));
        p_claw_r.addOrReplaceChild("cr_t1", CubeListBuilder.create()
                .texOffs(0, 245).addBox(-1.5F, -2.0F, -5.5F, 3.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(-2.6F, 0.0F, -33.0F, 0.0F, 0.7854F, 0.0F));
        p_claw_r.addOrReplaceChild("cr_t2", CubeListBuilder.create()
                .texOffs(18, 245).addBox(-1.5F, -2.0F, -4.5F, 3.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(-2.6F, 0.0F, -41.0F, 0.0F, 0.7854F, 0.0F));
        p_claw_r.addOrReplaceChild("cr_t3", CubeListBuilder.create()
                .texOffs(36, 245).addBox(-1.5F, -2.0F, -5.5F, 3.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, -49.0F, 0.0F, 0.7854F, 0.0F));
        p_claw_r.addOrReplaceChild("cr_t4", CubeListBuilder.create()
                .texOffs(54, 245).addBox(-1.5F, -2.0F, -4.5F, 3.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, -57.0F, 0.0F, 0.7854F, 0.0F));
        PartDefinition p_finger_r = root.addOrReplaceChild("finger_r", CubeListBuilder.create()
                .texOffs(264, 140).addBox(-3.0F, -4.0F, -22.0F, 6.0F, 8.0F, 25.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_fr_b = p_finger_r.addOrReplaceChild("fr_b", CubeListBuilder.create()
                .texOffs(256, 176).addBox(-2.5F, -3.0F, -20.0F, 5.0F, 6.0F, 22.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -21.0F, 0.0F, 0.1396F, 0.0F));
        p_fr_b.addOrReplaceChild("fr_c", CubeListBuilder.create()
                .texOffs(270, 206).addBox(-1.5F, -2.0F, -12.0F, 3.0F, 4.0F, 14.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -19.0F, 0.0F, 0.2443F, 0.0F));
        p_finger_r.addOrReplaceChild("fr_t0", CubeListBuilder.create()
                .texOffs(220, 245).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(-2.4F, 0.0F, -10.0F, 0.0F, -0.7854F, 0.0F));
        p_finger_r.addOrReplaceChild("fr_t1", CubeListBuilder.create()
                .texOffs(238, 245).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(-2.4F, 0.0F, -18.0F, 0.0F, -0.7854F, 0.0F));
        p_finger_r.addOrReplaceChild("fr_t2", CubeListBuilder.create()
                .texOffs(256, 245).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(-2.4F, 0.0F, -26.0F, 0.0F, -0.7854F, 0.0F));
        p_finger_r.addOrReplaceChild("fr_t3", CubeListBuilder.create()
                .texOffs(274, 245).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(-2.4F, 0.0F, -34.0F, 0.0F, -0.7854F, 0.0F));
        root.addOrReplaceChild("link", CubeListBuilder.create()
                .texOffs(198, 245).addBox(-1.5F, -0.5F, -7.0F, 3.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("anchor", CubeListBuilder.create()
                .texOffs(64, 140).addBox(-2.0F, -2.0F, -16.0F, 4.0F, 4.0F, 30.0F)
                .texOffs(72, 245).addBox(-11.0F, -2.0F, -18.0F, 22.0F, 4.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(368, 245).addBox(-9.0F, -2.0F, 8.0F, 18.0F, 4.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("charm", CubeListBuilder.create()
                .texOffs(200, 176).addBox(-4.0F, -4.0F, -14.0F, 8.0F, 8.0F, 20.0F)
                .texOffs(356, 206).addBox(-6.0F, 0.0F, -6.0F, 12.0F, 6.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 256);
    }
}
