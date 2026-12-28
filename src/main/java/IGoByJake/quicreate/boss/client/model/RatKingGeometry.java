package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class RatKingGeometry {
    private RatKingGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-11.0F, -8.0F, -13.0F, 22.0F, 17.0F, 25.0F)
                .texOffs(122, 44).addBox(-7.0F, 8.0F, -11.0F, 14.0F, 3.0F, 22.0F)
                .texOffs(66, 152).addBox(-4.0F, -1.0F, -15.0F, 8.0F, 7.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_moss", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-6.0F, -2.0F, -10.0F, 12.0F, 4.0F, 20.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_spine0", CubeListBuilder.create()
                .texOffs(184, 137).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -7.0F, -0.4887F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_spine1", CubeListBuilder.create()
                .texOffs(196, 137).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 1.0F, -0.4887F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_spine2", CubeListBuilder.create()
                .texOffs(208, 137).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 9.0F, -0.4887F, 0.0F, 0.0F));
        PartDefinition p_vertebra = root.addOrReplaceChild("vertebra", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-12.0F, -7.0F, -5.0F, 24.0F, 18.0F, 11.0F)
                .texOffs(130, 119).addBox(-7.0F, 10.0F, -6.5F, 14.0F, 2.0F, 14.0F)
                .texOffs(132, 152).addBox(-4.0F, -9.0F, -3.0F, 8.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_vertebra.addOrReplaceChild("vt_spine", CubeListBuilder.create()
                .texOffs(248, 44).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.4189F, 0.0F, 0.0F));
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-13.0F, -9.0F, -11.0F, 26.0F, 20.0F, 24.0F)
                .texOffs(108, 73).addBox(-7.0F, 10.0F, -10.0F, 14.0F, 2.0F, 21.0F)
                .texOffs(178, 97).addBox(-6.0F, -12.0F, -8.0F, 12.0F, 4.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hips.addOrReplaceChild("hp_bloom_l", CubeListBuilder.create()
                .texOffs(10, 152).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 3.0F, 8.0F)
                .texOffs(0, 172).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(11.0F, -8.0F, 3.0F, 0.0F, 0.0F, 0.6632F));
        p_hips.addOrReplaceChild("hp_bloom_r", CubeListBuilder.create()
                .texOffs(38, 152).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 3.0F, 8.0F)
                .texOffs(16, 172).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(-11.0F, -8.0F, 3.0F, 0.0F, 0.0F, -0.6632F));
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(70, 44).addBox(-5.5F, -5.5F, -13.0F, 11.0F, 11.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_ruff = root.addOrReplaceChild("ruff", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_ruff.addOrReplaceChild("rf", CubeListBuilder.create()
                .texOffs(0, 97).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_ruff.addOrReplaceChild("rf_b", CubeListBuilder.create()
                .texOffs(94, 97).addBox(-7.5F, -7.5F, -5.0F, 15.0F, 15.0F, 6.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(194, 44).addBox(-7.0F, -7.0F, -10.0F, 14.0F, 12.0F, 13.0F)
                .texOffs(0, 119).addBox(-9.0F, -2.0F, -9.0F, 18.0F, 8.0F, 10.0F)
                .texOffs(56, 119).addBox(-5.0F, -4.0F, -19.0F, 10.0F, 8.0F, 10.0F)
                .texOffs(76, 137).addBox(-5.0F, -8.5F, -8.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(32, 172).addBox(4.0F, -4.0F, -11.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.06F))
                .texOffs(70, 172).addBox(5.0F, -3.4F, -11.6F, 3.0F, 2.0F, 2.0F)
                .texOffs(46, 172).addBox(-7.6F, -4.0F, -11.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.06F))
                .texOffs(80, 172).addBox(-7.9F, -3.4F, -11.6F, 3.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_hd_snout = p_head.addOrReplaceChild("hd_snout", CubeListBuilder.create()
                .texOffs(186, 119).addBox(-4.5F, -3.5F, -4.5F, 9.0F, 7.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -19.0F, 0.0F, 0.7854F, 0.0F));
        p_hd_snout.addOrReplaceChild("hd_nose", CubeListBuilder.create()
                .texOffs(0, 164).addBox(-1.5F, -1.5F, -1.5F, 4.0F, 4.0F, 4.0F), PartPose.offset(-4.5F, -1.0F, -4.5F));
        p_head.addOrReplaceChild("hd_ear_l", CubeListBuilder.create()
                .texOffs(234, 119).addBox(-4.0F, -9.0F, -1.0F, 8.0F, 10.0F, 2.0F)
                .texOffs(200, 152).addBox(-3.0F, -8.0F, -1.5F, 6.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(6.0F, -6.0F, 0.0F, -0.2443F, -0.4189F, 0.5934F));
        p_head.addOrReplaceChild("hd_whisk_l0", CubeListBuilder.create()
                .texOffs(146, 172).addBox(0.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, -20.0F, 0.0F, 0.2793F, -0.2094F));
        p_head.addOrReplaceChild("hd_whisk_l1", CubeListBuilder.create()
                .texOffs(170, 172).addBox(0.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.8F, -20.0F, 0.0F, 0.5236F, 0.0F));
        p_head.addOrReplaceChild("hd_whisk_l2", CubeListBuilder.create()
                .texOffs(194, 172).addBox(0.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 2.6F, -20.0F, 0.0F, 0.7679F, 0.2094F));
        p_head.addOrReplaceChild("hd_ear_r", CubeListBuilder.create()
                .texOffs(164, 137).addBox(-4.0F, -9.0F, -1.0F, 8.0F, 10.0F, 2.0F)
                .texOffs(214, 152).addBox(-3.0F, -8.0F, -1.5F, 6.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-6.0F, -6.0F, 0.0F, -0.2443F, 0.4189F, -0.5934F));
        p_head.addOrReplaceChild("hd_whisk_r0", CubeListBuilder.create()
                .texOffs(218, 172).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, -20.0F, 0.0F, -0.2793F, 0.2094F));
        p_head.addOrReplaceChild("hd_whisk_r1", CubeListBuilder.create()
                .texOffs(0, 178).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.8F, -20.0F, 0.0F, -0.5236F, 0.0F));
        p_head.addOrReplaceChild("hd_whisk_r2", CubeListBuilder.create()
                .texOffs(24, 178).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 2.6F, -20.0F, 0.0F, -0.7679F, -0.2094F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(44, 97).addBox(-3.5F, -1.0F, -17.0F, 7.0F, 3.0F, 18.0F)
                .texOffs(228, 152).addBox(-3.0F, -6.0F, -18.4F, 2.0F, 7.0F, 2.0F)
                .texOffs(236, 152).addBox(0.4F, -6.0F, -18.4F, 2.0F, 7.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_incisor = root.addOrReplaceChild("incisor", CubeListBuilder.create()
                .texOffs(90, 152).addBox(-2.2F, -1.7F, -6.0F, 4.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_in_a = p_incisor.addOrReplaceChild("in_a", CubeListBuilder.create()
                .texOffs(182, 152).addBox(-1.9F, -1.5F, -5.0F, 3.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.2793F, 0.0F, 0.0F));
        PartDefinition p_in_b = p_in_a.addOrReplaceChild("in_b", CubeListBuilder.create()
                .texOffs(36, 164).addBox(-1.5F, -1.2F, -4.5F, 3.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.3491F, 0.0F, 0.0F));
        p_in_b.addOrReplaceChild("in_c", CubeListBuilder.create()
                .texOffs(60, 172).addBox(-0.85F, -0.75F, -2.8F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.5F, 0.3491F, 0.0F, 0.0F));
        PartDefinition p_crown = root.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(36, 137).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 3.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_cr_0 = p_crown.addOrReplaceChild("cr_0", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_cr_0.addOrReplaceChild("cr_rib0", CubeListBuilder.create()
                .texOffs(220, 137).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_1 = p_crown.addOrReplaceChild("cr_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.8976F, 0.0F));
        p_cr_1.addOrReplaceChild("cr_rib1", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-1.5F, -12.0F, -1.0F, 3.0F, 13.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_2 = p_crown.addOrReplaceChild("cr_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.795F, 0.0F));
        p_cr_2.addOrReplaceChild("cr_rib2", CubeListBuilder.create()
                .texOffs(230, 137).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_3 = p_crown.addOrReplaceChild("cr_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.693F, 0.0F));
        p_cr_3.addOrReplaceChild("cr_rib3", CubeListBuilder.create()
                .texOffs(232, 97).addBox(-1.5F, -12.0F, -1.0F, 3.0F, 13.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_4 = p_crown.addOrReplaceChild("cr_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.59F, 0.0F));
        p_cr_4.addOrReplaceChild("cr_rib4", CubeListBuilder.create()
                .texOffs(240, 137).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_5 = p_crown.addOrReplaceChild("cr_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 4.488F, 0.0F));
        p_cr_5.addOrReplaceChild("cr_rib5", CubeListBuilder.create()
                .texOffs(242, 97).addBox(-1.5F, -12.0F, -1.0F, 3.0F, 13.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_6 = p_crown.addOrReplaceChild("cr_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 5.386F, 0.0F));
        p_cr_6.addOrReplaceChild("cr_rib6", CubeListBuilder.create()
                .texOffs(0, 152).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        p_crown.addOrReplaceChild("cr_shard", CubeListBuilder.create()
                .texOffs(222, 119).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.7854F, 0.3491F));
        root.addOrReplaceChild("humerus", CubeListBuilder.create()
                .texOffs(64, 73).addBox(-3.0F, -4.0F, -15.0F, 6.0F, 8.0F, 16.0F)
                .texOffs(222, 73).addBox(-4.0F, -5.0F, -5.0F, 8.0F, 10.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("ulna", CubeListBuilder.create()
                .texOffs(136, 97).addBox(-2.5F, -2.5F, -15.0F, 5.0F, 5.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("thigh", CubeListBuilder.create()
                .texOffs(194, 0).addBox(-4.0F, -6.0F, -16.0F, 8.0F, 12.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("shin", CubeListBuilder.create()
                .texOffs(178, 73).addBox(-2.5F, -3.0F, -16.0F, 5.0F, 6.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hock", CubeListBuilder.create()
                .texOffs(96, 119).addBox(-2.0F, -2.0F, -11.0F, 4.0F, 4.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_hand = root.addOrReplaceChild("hand", CubeListBuilder.create()
                .texOffs(160, 152).addBox(-2.5F, -3.0F, -3.0F, 5.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe0", CubeListBuilder.create()
                .texOffs(244, 152).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F)
                .texOffs(52, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(248, 164).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.55F, -1.0F, -3.0F, 0.0F, 0.3403F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe1", CubeListBuilder.create()
                .texOffs(164, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(66, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(90, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-0.85F, -1.0F, -3.0F, 0.0F, 0.1134F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe2", CubeListBuilder.create()
                .texOffs(176, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(80, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(98, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.85F, -1.0F, -3.0F, 0.0F, -0.1134F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe3", CubeListBuilder.create()
                .texOffs(188, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F)
                .texOffs(94, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(106, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.55F, -1.0F, -3.0F, 0.0F, -0.3403F, 0.0F));
        PartDefinition p_foot = root.addOrReplaceChild("foot", CubeListBuilder.create()
                .texOffs(0, 137).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 3.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe0", CubeListBuilder.create()
                .texOffs(200, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(108, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(114, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.55F, -1.0F, -6.0F, 0.0F, 0.3403F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe1", CubeListBuilder.create()
                .texOffs(212, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(122, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(122, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-0.85F, -1.0F, -6.0F, 0.0F, 0.1134F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe2", CubeListBuilder.create()
                .texOffs(224, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(136, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(130, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.85F, -1.0F, -6.0F, 0.0F, -0.1134F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe3", CubeListBuilder.create()
                .texOffs(236, 164).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(150, 164).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(138, 172).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.55F, -1.0F, -6.0F, 0.0F, -0.3403F, 0.0F));
        root.addOrReplaceChild("tailbone", CubeListBuilder.create()
                .texOffs(116, 137).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 4.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tailmoss", CubeListBuilder.create()
                .texOffs(140, 137).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 4.0F, 8.0F)
                .texOffs(16, 164).addBox(-2.5F, -3.0F, -6.0F, 5.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tailtip", CubeListBuilder.create()
                .texOffs(112, 152).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
