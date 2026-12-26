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
                .texOffs(0, 44).addBox(-11.0F, -8.0F, -13.0F, 22.0F, 17.0F, 25.0F)
                .texOffs(102, 86).addBox(-8.0F, 8.0F, -10.0F, 16.0F, 5.0F, 20.0F)
                .texOffs(96, 196).addBox(-4.0F, -1.0F, -15.0F, 8.0F, 7.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_round", CubeListBuilder.create()
                .texOffs(94, 44).addBox(-10.0F, -10.0F, -11.0F, 20.0F, 20.0F, 21.0F), PartPose.offsetAndRotation(0.0F, 1.0F, -1.0F, 0.0F, 0.0F, 0.7854F));
        p_chest.addOrReplaceChild("ch_moss", CubeListBuilder.create()
                .texOffs(74, 115).addBox(-6.0F, -2.0F, -10.0F, 12.0F, 4.0F, 20.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_spine0", CubeListBuilder.create()
                .texOffs(238, 115).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, -7.0F, -0.4887F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_spine1", CubeListBuilder.create()
                .texOffs(226, 179).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 1.0F, -0.4887F, 0.0F, 0.0F));
        p_chest.addOrReplaceChild("ch_spine2", CubeListBuilder.create()
                .texOffs(238, 179).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 9.0F, -0.4887F, 0.0F, 0.0F));
        PartDefinition p_vertebra = root.addOrReplaceChild("vertebra", CubeListBuilder.create()
                .texOffs(176, 44).addBox(-12.0F, -7.0F, -5.0F, 24.0F, 18.0F, 11.0F)
                .texOffs(166, 161).addBox(-9.0F, 10.0F, -5.0F, 18.0F, 6.0F, 11.0F, new CubeDeformation(0.06F))
                .texOffs(140, 196).addBox(-4.0F, -9.0F, -3.0F, 8.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_vertebra.addOrReplaceChild("vt_round", CubeListBuilder.create()
                .texOffs(186, 0).addBox(-11.0F, -11.0F, -4.6F, 22.0F, 22.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_vertebra.addOrReplaceChild("vt_spine", CubeListBuilder.create()
                .texOffs(248, 86).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.4189F, 0.0F, 0.0F));
        PartDefinition p_hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-13.0F, -9.0F, -11.0F, 26.0F, 20.0F, 24.0F)
                .texOffs(0, 115).addBox(-9.0F, 9.0F, -10.0F, 18.0F, 5.0F, 19.0F)
                .texOffs(178, 139).addBox(-6.0F, -12.0F, -8.0F, 12.0F, 4.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hips.addOrReplaceChild("hp_round", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-11.5F, -11.5F, -9.0F, 23.0F, 23.0F, 20.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.7854F));
        p_hips.addOrReplaceChild("hp_bloom_l", CubeListBuilder.create()
                .texOffs(40, 196).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 3.0F, 8.0F)
                .texOffs(214, 208).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(11.0F, -8.0F, 3.0F, 0.0F, 0.0F, 0.6632F));
        p_hips.addOrReplaceChild("hp_bloom_r", CubeListBuilder.create()
                .texOffs(68, 196).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 3.0F, 8.0F)
                .texOffs(230, 208).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(-11.0F, -8.0F, 3.0F, 0.0F, 0.0F, -0.6632F));
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(50, 86).addBox(-5.5F, -5.5F, -13.0F, 11.0F, 11.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_ruff = root.addOrReplaceChild("ruff", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_ruff.addOrReplaceChild("rf", CubeListBuilder.create()
                .texOffs(0, 139).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_ruff.addOrReplaceChild("rf_b", CubeListBuilder.create()
                .texOffs(94, 139).addBox(-7.5F, -7.5F, -5.0F, 15.0F, 15.0F, 6.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(174, 86).addBox(-7.0F, -7.0F, -10.0F, 14.0F, 12.0F, 13.0F)
                .texOffs(0, 161).addBox(-9.0F, -2.0F, -9.0F, 18.0F, 8.0F, 10.0F)
                .texOffs(56, 161).addBox(-5.0F, -4.0F, -19.0F, 10.0F, 8.0F, 10.0F)
                .texOffs(146, 179).addBox(-5.0F, -8.5F, -8.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 215).addBox(4.0F, -4.0F, -11.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.06F))
                .texOffs(246, 208).addBox(5.0F, -3.4F, -11.6F, 3.0F, 2.0F, 2.0F)
                .texOffs(14, 215).addBox(-7.6F, -4.0F, -11.0F, 4.0F, 3.0F, 3.0F, new CubeDeformation(0.06F))
                .texOffs(40, 215).addBox(-7.9F, -3.4F, -11.6F, 3.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_hd_snout = p_head.addOrReplaceChild("hd_snout", CubeListBuilder.create()
                .texOffs(34, 179).addBox(-4.5F, -3.5F, -4.5F, 9.0F, 7.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -19.0F, 0.0F, 0.7854F, 0.0F));
        p_hd_snout.addOrReplaceChild("hd_nose", CubeListBuilder.create()
                .texOffs(226, 196).addBox(-1.5F, -1.5F, -1.5F, 4.0F, 4.0F, 4.0F), PartPose.offset(-4.5F, -1.0F, -4.5F));
        p_head.addOrReplaceChild("hd_ear_l", CubeListBuilder.create()
                .texOffs(186, 179).addBox(-4.0F, -9.0F, -1.0F, 8.0F, 10.0F, 2.0F)
                .texOffs(190, 196).addBox(-3.0F, -8.0F, -1.5F, 6.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(6.0F, -6.0F, 0.0F, -0.2443F, -0.4189F, 0.5934F));
        p_head.addOrReplaceChild("hd_whisk_l0", CubeListBuilder.create()
                .texOffs(114, 215).addBox(0.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.0F, -20.0F, 0.0F, 0.2793F, -0.2094F));
        p_head.addOrReplaceChild("hd_whisk_l1", CubeListBuilder.create()
                .texOffs(138, 215).addBox(0.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.8F, -20.0F, 0.0F, 0.5236F, 0.0F));
        p_head.addOrReplaceChild("hd_whisk_l2", CubeListBuilder.create()
                .texOffs(162, 215).addBox(0.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 2.6F, -20.0F, 0.0F, 0.7679F, 0.2094F));
        p_head.addOrReplaceChild("hd_ear_r", CubeListBuilder.create()
                .texOffs(206, 179).addBox(-4.0F, -9.0F, -1.0F, 8.0F, 10.0F, 2.0F)
                .texOffs(204, 196).addBox(-3.0F, -8.0F, -1.5F, 6.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-6.0F, -6.0F, 0.0F, -0.2443F, 0.4189F, -0.5934F));
        p_head.addOrReplaceChild("hd_whisk_r0", CubeListBuilder.create()
                .texOffs(186, 215).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.0F, -20.0F, 0.0F, -0.2793F, 0.2094F));
        p_head.addOrReplaceChild("hd_whisk_r1", CubeListBuilder.create()
                .texOffs(210, 215).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.8F, -20.0F, 0.0F, -0.5236F, 0.0F));
        p_head.addOrReplaceChild("hd_whisk_r2", CubeListBuilder.create()
                .texOffs(0, 221).addBox(-11.0F, 0.0F, 0.0F, 11.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 2.6F, -20.0F, 0.0F, -0.7679F, -0.2094F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(44, 139).addBox(-3.5F, -1.0F, -17.0F, 7.0F, 3.0F, 18.0F)
                .texOffs(248, 161).addBox(-3.0F, -6.0F, -18.4F, 2.0F, 7.0F, 2.0F)
                .texOffs(218, 196).addBox(0.4F, -6.0F, -18.4F, 2.0F, 7.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_incisor = root.addOrReplaceChild("incisor", CubeListBuilder.create()
                .texOffs(96, 161).addBox(-2.3F, -1.7F, -14.0F, 4.0F, 3.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_incisor.addOrReplaceChild("in_edge", CubeListBuilder.create()
                .texOffs(28, 215).addBox(-1.6F, -1.2F, -1.6F, 3.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, 0.0F, 0.7854F, 0.0F));
        PartDefinition p_crown = root.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(106, 179).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 3.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_cr_0 = p_crown.addOrReplaceChild("cr_0", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_cr_0.addOrReplaceChild("cr_rib0", CubeListBuilder.create()
                .texOffs(0, 196).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_1 = p_crown.addOrReplaceChild("cr_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.8976F, 0.0F));
        p_cr_1.addOrReplaceChild("cr_rib1", CubeListBuilder.create()
                .texOffs(246, 44).addBox(-1.5F, -12.0F, -1.0F, 3.0F, 13.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_2 = p_crown.addOrReplaceChild("cr_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.795F, 0.0F));
        p_cr_2.addOrReplaceChild("cr_rib2", CubeListBuilder.create()
                .texOffs(10, 196).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_3 = p_crown.addOrReplaceChild("cr_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.693F, 0.0F));
        p_cr_3.addOrReplaceChild("cr_rib3", CubeListBuilder.create()
                .texOffs(228, 86).addBox(-1.5F, -12.0F, -1.0F, 3.0F, 13.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_4 = p_crown.addOrReplaceChild("cr_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.59F, 0.0F));
        p_cr_4.addOrReplaceChild("cr_rib4", CubeListBuilder.create()
                .texOffs(20, 196).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_5 = p_crown.addOrReplaceChild("cr_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 4.488F, 0.0F));
        p_cr_5.addOrReplaceChild("cr_rib5", CubeListBuilder.create()
                .texOffs(238, 86).addBox(-1.5F, -12.0F, -1.0F, 3.0F, 13.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p_cr_6 = p_crown.addOrReplaceChild("cr_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 5.386F, 0.0F));
        p_cr_6.addOrReplaceChild("cr_rib6", CubeListBuilder.create()
                .texOffs(30, 196).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.3142F, 0.0F, 0.0F));
        p_crown.addOrReplaceChild("cr_shard", CubeListBuilder.create()
                .texOffs(226, 115).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.7854F, 0.3491F));
        root.addOrReplaceChild("humerus", CubeListBuilder.create()
                .texOffs(138, 115).addBox(-3.0F, -4.0F, -15.0F, 6.0F, 8.0F, 16.0F)
                .texOffs(134, 161).addBox(-4.0F, -5.0F, -5.0F, 8.0F, 10.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("ulna", CubeListBuilder.create()
                .texOffs(136, 139).addBox(-2.5F, -2.5F, -15.0F, 5.0F, 5.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("thigh", CubeListBuilder.create()
                .texOffs(0, 86).addBox(-4.0F, -6.0F, -16.0F, 8.0F, 12.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("shin", CubeListBuilder.create()
                .texOffs(182, 115).addBox(-2.5F, -3.0F, -16.0F, 5.0F, 6.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("hock", CubeListBuilder.create()
                .texOffs(0, 179).addBox(-2.0F, -2.0F, -11.0F, 4.0F, 4.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_hand = root.addOrReplaceChild("hand", CubeListBuilder.create()
                .texOffs(168, 196).addBox(-2.5F, -3.0F, -3.0F, 5.0F, 3.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe0", CubeListBuilder.create()
                .texOffs(118, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F)
                .texOffs(242, 196).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(50, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.55F, -1.0F, -3.0F, 0.0F, 0.3403F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe1", CubeListBuilder.create()
                .texOffs(130, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(20, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(58, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-0.85F, -1.0F, -3.0F, 0.0F, 0.1134F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe2", CubeListBuilder.create()
                .texOffs(142, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(34, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(66, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.85F, -1.0F, -3.0F, 0.0F, -0.1134F, 0.0F));
        p_hand.addOrReplaceChild("hand_toe3", CubeListBuilder.create()
                .texOffs(154, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F)
                .texOffs(48, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(74, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.55F, -1.0F, -3.0F, 0.0F, -0.3403F, 0.0F));
        PartDefinition p_foot = root.addOrReplaceChild("foot", CubeListBuilder.create()
                .texOffs(70, 179).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 3.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe0", CubeListBuilder.create()
                .texOffs(166, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(62, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(82, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.55F, -1.0F, -6.0F, 0.0F, 0.3403F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe1", CubeListBuilder.create()
                .texOffs(178, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(76, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(90, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-0.85F, -1.0F, -6.0F, 0.0F, 0.1134F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe2", CubeListBuilder.create()
                .texOffs(190, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(90, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(98, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.85F, -1.0F, -6.0F, 0.0F, -0.1134F, 0.0F));
        p_foot.addOrReplaceChild("foot_toe3", CubeListBuilder.create()
                .texOffs(202, 208).addBox(-0.7F, -1.0F, -5.0F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(104, 208).addBox(-1.0F, -1.4F, -9.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(106, 215).addBox(-0.6F, -0.6F, -11.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.55F, -1.0F, -6.0F, 0.0F, -0.3403F, 0.0F));
        root.addOrReplaceChild("tailbone", CubeListBuilder.create()
                .texOffs(232, 139).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 4.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tailmoss", CubeListBuilder.create()
                .texOffs(224, 161).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 4.0F, 8.0F)
                .texOffs(0, 208).addBox(-2.5F, -3.0F, -6.0F, 5.0F, 2.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tailtip", CubeListBuilder.create()
                .texOffs(120, 196).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
