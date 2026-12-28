package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class CratershearGeometry {
    private CratershearGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("seg", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -9.0F, -28.0F, 22.0F, 18.0F, 30.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("seg_back", CubeListBuilder.create()
                .texOffs(224, 0).addBox(-7.0F, -11.0F, -27.0F, 14.0F, 4.0F, 27.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("spot", CubeListBuilder.create()
                .texOffs(22, 104).addBox(-3.8F, -3.2F, -2.6F, 7.0F, 6.0F, 4.0F)
                .texOffs(426, 104).addBox(-2.6F, -2.0F, -3.8F, 5.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(104, 0).addBox(-18.0F, -6.0F, -12.0F, 36.0F, 12.0F, 24.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_head_back = root.addOrReplaceChild("head_back", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-16.0F, -9.0F, -10.0F, 32.0F, 5.0F, 20.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_head_back.addOrReplaceChild("hb_b", CubeListBuilder.create()
                .texOffs(352, 73).addBox(-12.0F, -1.0F, -9.0F, 24.0F, 4.0F, 11.0F), PartPose.offsetAndRotation(0.0F, -7.0F, -10.0F, 0.2793F, 0.0F, 0.0F));
        root.addOrReplaceChild("mouth", CubeListBuilder.create()
                .texOffs(374, 90).addBox(-9.0F, -3.0F, -13.0F, 18.0F, 8.0F, 3.0F)
                .texOffs(308, 104).addBox(-6.5F, -1.5F, -13.6F, 13.0F, 6.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("lipup", CubeListBuilder.create()
                .texOffs(246, 90).addBox(-12.0F, -3.0F, -6.0F, 24.0F, 4.0F, 8.0F)
                .texOffs(124, 104).addBox(-8.0F, -2.6F, -10.0F, 16.0F, 4.0F, 5.0F)
                .texOffs(338, 104).addBox(-4.0F, -2.2F, -13.0F, 8.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_flap_l = root.addOrReplaceChild("flap_l", CubeListBuilder.create()
                .texOffs(268, 73).addBox(-10.0F, -1.5F, -9.0F, 10.0F, 5.0F, 11.0F)
                .texOffs(416, 90).addBox(-9.0F, -1.9F, -7.6F, 9.0F, 2.0F, 9.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_flap_l.addOrReplaceChild("fl_nl", CubeListBuilder.create()
                .texOffs(166, 104).addBox(-4.4F, -2.0F, -4.0F, 8.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(-4.6F, 0.8F, -8.6F, 0.0F, 0.2793F, 0.0F));
        p_flap_l.addOrReplaceChild("ft_l0", CubeListBuilder.create()
                .texOffs(500, 104).addBox(-1.6F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-9.3F, -0.6F, -7.5F, 0.0F, 0.0F, -0.2793F));
        p_flap_l.addOrReplaceChild("ft_l1", CubeListBuilder.create()
                .texOffs(0, 115).addBox(-1.6F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-9.3F, -0.6F, -4.1F, 0.0F, 0.0F, -0.2793F));
        p_flap_l.addOrReplaceChild("ft_l2", CubeListBuilder.create()
                .texOffs(8, 115).addBox(-1.6F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-9.3F, -0.6F, -0.7F, 0.0F, 0.0F, -0.2793F));
        PartDefinition p_flap_r = root.addOrReplaceChild("flap_r", CubeListBuilder.create()
                .texOffs(310, 73).addBox(-0.5F, -1.5F, -9.0F, 10.0F, 5.0F, 11.0F)
                .texOffs(452, 90).addBox(0.0F, -1.9F, -7.6F, 9.0F, 2.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_flap_r.addOrReplaceChild("fl_nr", CubeListBuilder.create()
                .texOffs(192, 104).addBox(-4.4F, -2.0F, -4.0F, 8.0F, 4.0F, 5.0F), PartPose.offsetAndRotation(4.6F, 0.8F, -8.6F, 0.0F, -0.2793F, 0.0F));
        p_flap_r.addOrReplaceChild("ft_r0", CubeListBuilder.create()
                .texOffs(16, 115).addBox(-0.6F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(9.3F, -0.6F, -7.5F, 0.0F, 0.0F, 0.2793F));
        p_flap_r.addOrReplaceChild("ft_r1", CubeListBuilder.create()
                .texOffs(24, 115).addBox(-0.6F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(9.3F, -0.6F, -4.1F, 0.0F, 0.0F, 0.2793F));
        p_flap_r.addOrReplaceChild("ft_r2", CubeListBuilder.create()
                .texOffs(32, 115).addBox(-0.6F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(9.3F, -0.6F, -0.7F, 0.0F, 0.0F, 0.2793F));
        root.addOrReplaceChild("palp_a", CubeListBuilder.create()
                .texOffs(220, 90).addBox(-1.6F, -1.6F, -9.0F, 3.0F, 3.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("palp_b", CubeListBuilder.create()
                .texOffs(492, 48).addBox(-1.2F, -1.2F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("palp_c", CubeListBuilder.create()
                .texOffs(440, 104).addBox(-0.8F, -0.8F, -4.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler_a", CubeListBuilder.create()
                .texOffs(44, 104).addBox(-1.2F, -1.2F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler_b", CubeListBuilder.create()
                .texOffs(64, 104).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("feeler_c", CubeListBuilder.create()
                .texOffs(218, 104).addBox(-0.7F, -0.7F, -7.0F, 1.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("blade0_l", CubeListBuilder.create()
                .texOffs(418, 0).addBox(-6.0F, -2.42F, -15.0F, 12.0F, 3.0F, 16.0F)
                .texOffs(172, 73).addBox(-4.8F, 0.66F, -14.4F, 9.0F, 1.0F, 15.0F)
                .texOffs(132, 90).addBox(-7.44F, -3.52F, -4.0F, 14.0F, 5.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge0_l = root.addOrReplaceChild("edge0_l", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge0_l.addOrReplaceChild("dgl0", CubeListBuilder.create()
                .texOffs(474, 0).addBox(-1.9F, -1.9F, -14.6F, 3.0F, 3.0F, 15.0F), PartPose.offsetAndRotation(-6.0F, -0.66F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btl075 = p_edge0_l.addOrReplaceChild("btl075", CubeListBuilder.create(), PartPose.offsetAndRotation(-6.0F, -0.66F, -11.25F, 0.0F, 1.082F, 0.0F));
        p_btl075.addOrReplaceChild("bul075", CubeListBuilder.create()
                .texOffs(452, 104).addBox(-0.9F, -0.9F, -4.5F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("blade1_l", CubeListBuilder.create()
                .texOffs(160, 48).addBox(-7.0F, -2.2F, -15.0F, 14.0F, 2.0F, 16.0F)
                .texOffs(68, 73).addBox(-5.6F, 0.6F, -14.4F, 11.0F, 1.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge1_l = root.addOrReplaceChild("edge1_l", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge1_l.addOrReplaceChild("dgl1", CubeListBuilder.create()
                .texOffs(280, 48).addBox(-1.9F, -1.9F, -14.6F, 3.0F, 3.0F, 15.0F), PartPose.offsetAndRotation(-7.0F, -0.6F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btl125 = p_edge1_l.addOrReplaceChild("btl125", CubeListBuilder.create(), PartPose.offsetAndRotation(-7.0F, -0.6F, -3.75F, 0.0F, 1.082F, 0.0F));
        p_btl125.addOrReplaceChild("bul125", CubeListBuilder.create()
                .texOffs(236, 104).addBox(-1.2F, -1.2F, -6.0F, 2.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btl175 = p_edge1_l.addOrReplaceChild("btl175", CubeListBuilder.create(), PartPose.offsetAndRotation(-7.0F, -0.6F, -11.25F, 0.0F, 1.082F, 0.0F));
        p_btl175.addOrReplaceChild("bul175", CubeListBuilder.create()
                .texOffs(254, 104).addBox(-1.2F, -1.2F, -6.0F, 2.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("blade2_l", CubeListBuilder.create()
                .texOffs(388, 48).addBox(-5.5F, -1.98F, -14.0F, 11.0F, 2.0F, 15.0F)
                .texOffs(422, 73).addBox(-4.4F, 0.54F, -13.4F, 8.0F, 1.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge2_l = root.addOrReplaceChild("edge2_l", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge2_l.addOrReplaceChild("dgl2", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-1.9F, -1.9F, -13.6F, 3.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(-5.5F, -0.54F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btl225 = p_edge2_l.addOrReplaceChild("btl225", CubeListBuilder.create(), PartPose.offsetAndRotation(-5.5F, -0.54F, -3.5F, 0.0F, 1.082F, 0.0F));
        p_btl225.addOrReplaceChild("bul225", CubeListBuilder.create()
                .texOffs(362, 104).addBox(-1.1F, -1.1F, -5.5F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btl275 = p_edge2_l.addOrReplaceChild("btl275", CubeListBuilder.create(), PartPose.offsetAndRotation(-5.5F, -0.54F, -10.5F, 0.0F, 1.082F, 0.0F));
        p_btl275.addOrReplaceChild("bul275", CubeListBuilder.create()
                .texOffs(378, 104).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("blade3_l", CubeListBuilder.create()
                .texOffs(0, 90).addBox(-3.5F, -1.65F, -11.0F, 7.0F, 2.0F, 12.0F)
                .texOffs(310, 90).addBox(-2.8F, 0.45F, -10.4F, 5.0F, 1.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge3_l = root.addOrReplaceChild("edge3_l", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge3_l.addOrReplaceChild("dgl3", CubeListBuilder.create()
                .texOffs(76, 90).addBox(-1.9F, -1.9F, -10.6F, 3.0F, 3.0F, 11.0F), PartPose.offsetAndRotation(-3.5F, -0.45F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btl345 = p_edge3_l.addOrReplaceChild("btl345", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.5F, -0.45F, -4.95F, 0.0F, 1.082F, 0.0F));
        p_btl345.addOrReplaceChild("bul345", CubeListBuilder.create()
                .texOffs(464, 104).addBox(-0.8F, -0.8F, -4.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_point_l = root.addOrReplaceChild("point_l", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_point_l.addOrReplaceChild("pu_l", CubeListBuilder.create()
                .texOffs(488, 90).addBox(-2.1F, -2.1F, -6.0F, 4.0F, 4.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_point_l.addOrReplaceChild("pt_l", CubeListBuilder.create()
                .texOffs(84, 104).addBox(-1.2F, -1.2F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.5F, 0.0F, 0.2443F, 0.7854F));
        root.addOrReplaceChild("blade0_r", CubeListBuilder.create()
                .texOffs(104, 48).addBox(-6.0F, -2.42F, -15.0F, 12.0F, 3.0F, 16.0F)
                .texOffs(220, 73).addBox(-4.8F, 0.66F, -14.4F, 9.0F, 1.0F, 15.0F)
                .texOffs(176, 90).addBox(-7.44F, -3.52F, -4.0F, 14.0F, 5.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge0_r = root.addOrReplaceChild("edge0_r", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge0_r.addOrReplaceChild("dgr0", CubeListBuilder.create()
                .texOffs(316, 48).addBox(-1.9F, -1.9F, -14.6F, 3.0F, 3.0F, 15.0F), PartPose.offsetAndRotation(6.0F, -0.66F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btr075 = p_edge0_r.addOrReplaceChild("btr075", CubeListBuilder.create(), PartPose.offsetAndRotation(6.0F, -0.66F, -11.25F, 0.0F, -1.082F, 0.0F));
        p_btr075.addOrReplaceChild("bur075", CubeListBuilder.create()
                .texOffs(476, 104).addBox(-0.9F, -0.9F, -4.5F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("blade1_r", CubeListBuilder.create()
                .texOffs(220, 48).addBox(-7.0F, -2.2F, -15.0F, 14.0F, 2.0F, 16.0F)
                .texOffs(120, 73).addBox(-5.6F, 0.6F, -14.4F, 11.0F, 1.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge1_r = root.addOrReplaceChild("edge1_r", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge1_r.addOrReplaceChild("dgr1", CubeListBuilder.create()
                .texOffs(352, 48).addBox(-1.9F, -1.9F, -14.6F, 3.0F, 3.0F, 15.0F), PartPose.offsetAndRotation(7.0F, -0.6F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btr125 = p_edge1_r.addOrReplaceChild("btr125", CubeListBuilder.create(), PartPose.offsetAndRotation(7.0F, -0.6F, -3.75F, 0.0F, -1.082F, 0.0F));
        p_btr125.addOrReplaceChild("bur125", CubeListBuilder.create()
                .texOffs(272, 104).addBox(-1.2F, -1.2F, -6.0F, 2.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btr175 = p_edge1_r.addOrReplaceChild("btr175", CubeListBuilder.create(), PartPose.offsetAndRotation(7.0F, -0.6F, -11.25F, 0.0F, -1.082F, 0.0F));
        p_btr175.addOrReplaceChild("bur175", CubeListBuilder.create()
                .texOffs(290, 104).addBox(-1.2F, -1.2F, -6.0F, 2.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("blade2_r", CubeListBuilder.create()
                .texOffs(440, 48).addBox(-5.5F, -1.98F, -14.0F, 11.0F, 2.0F, 15.0F)
                .texOffs(466, 73).addBox(-4.4F, 0.54F, -13.4F, 8.0F, 1.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge2_r = root.addOrReplaceChild("edge2_r", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge2_r.addOrReplaceChild("dgr2", CubeListBuilder.create()
                .texOffs(34, 73).addBox(-1.9F, -1.9F, -13.6F, 3.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(5.5F, -0.54F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btr225 = p_edge2_r.addOrReplaceChild("btr225", CubeListBuilder.create(), PartPose.offsetAndRotation(5.5F, -0.54F, -3.5F, 0.0F, -1.082F, 0.0F));
        p_btr225.addOrReplaceChild("bur225", CubeListBuilder.create()
                .texOffs(394, 104).addBox(-1.1F, -1.1F, -5.5F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btr275 = p_edge2_r.addOrReplaceChild("btr275", CubeListBuilder.create(), PartPose.offsetAndRotation(5.5F, -0.54F, -10.5F, 0.0F, -1.082F, 0.0F));
        p_btr275.addOrReplaceChild("bur275", CubeListBuilder.create()
                .texOffs(410, 104).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        root.addOrReplaceChild("blade3_r", CubeListBuilder.create()
                .texOffs(38, 90).addBox(-3.5F, -1.65F, -11.0F, 7.0F, 2.0F, 12.0F)
                .texOffs(342, 90).addBox(-2.8F, 0.45F, -10.4F, 5.0F, 1.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_edge3_r = root.addOrReplaceChild("edge3_r", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_edge3_r.addOrReplaceChild("dgr3", CubeListBuilder.create()
                .texOffs(104, 90).addBox(-1.9F, -1.9F, -10.6F, 3.0F, 3.0F, 11.0F), PartPose.offsetAndRotation(3.5F, -0.45F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_btr345 = p_edge3_r.addOrReplaceChild("btr345", CubeListBuilder.create(), PartPose.offsetAndRotation(3.5F, -0.45F, -4.95F, 0.0F, -1.082F, 0.0F));
        p_btr345.addOrReplaceChild("bur345", CubeListBuilder.create()
                .texOffs(488, 104).addBox(-0.8F, -0.8F, -4.0F, 1.0F, 1.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_point_r = root.addOrReplaceChild("point_r", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_point_r.addOrReplaceChild("pu_r", CubeListBuilder.create()
                .texOffs(0, 104).addBox(-2.1F, -2.1F, -6.0F, 4.0F, 4.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_point_r.addOrReplaceChild("pt_r", CubeListBuilder.create()
                .texOffs(104, 104).addBox(-1.2F, -1.2F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.5F, 0.0F, -0.2443F, 0.7854F));
        PartDefinition p_charm = root.addOrReplaceChild("charm", CubeListBuilder.create()
                .texOffs(306, 0).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_charm.addOrReplaceChild("ch_a", CubeListBuilder.create()
                .texOffs(362, 0).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.3491F, 0.0F));
        return LayerDefinition.create(mesh, 512, 128);
    }
}
