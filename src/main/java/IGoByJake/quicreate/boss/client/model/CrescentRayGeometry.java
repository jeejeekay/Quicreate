package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class CrescentRayGeometry {
    private CrescentRayGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.0F, -8.0F, -12.0F, 18.0F, 14.0F, 26.0F)
                .texOffs(290, 40).addBox(-7.0F, -10.0F, -8.0F, 14.0F, 4.0F, 20.0F)
                .texOffs(390, 65).addBox(-5.0F, -11.0F, 2.0F, 10.0F, 4.0F, 12.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(78, 40).addBox(-7.0F, 5.0F, -10.0F, 14.0F, 3.0F, 22.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(434, 65).addBox(-6.0F, -5.0F, -8.0F, 12.0F, 7.0F, 9.0F)
                .texOffs(36, 100).addBox(-4.6F, -6.4F, -6.0F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 100).addBox(-5.0F, 0.0F, -8.0F, 10.0F, 2.0F, 8.0F)
                .texOffs(354, 100).addBox(-4.0F, -0.8F, -7.4F, 8.0F, 1.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(76, 110).addBox(-1.0F, -1.3F, -2.4F, 2.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("dot", CubeListBuilder.create()
                .texOffs(502, 40).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_lobe_l = root.addOrReplaceChild("lobe_l", CubeListBuilder.create()
                .texOffs(476, 65).addBox(-1.6F, -3.0F, -9.0F, 3.0F, 6.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_lobe_l.addOrReplaceChild("lb_l", CubeListBuilder.create()
                .texOffs(490, 0).addBox(-1.2F, -2.2F, -8.0F, 2.0F, 4.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -8.4F, 0.0F, 0.384F, 0.0F));
        root.addOrReplaceChild("wing0_l", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-1.0F, -3.5F, -13.0F, 16.0F, 7.0F, 26.0F)
                .texOffs(282, 65).addBox(0.0F, -4.7F, -12.0F, 14.0F, 5.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim0_l", CubeListBuilder.create()
                .texOffs(160, 100).addBox(0.0F, -3.1F, -15.4F, 14.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night0_l", CubeListBuilder.create()
                .texOffs(412, 0).addBox(-0.5F, 3.1F, -12.4F, 15.0F, 1.0F, 24.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars0_l", CubeListBuilder.create()
                .texOffs(502, 65).addBox(10.49F, 4.2F, -3.782F, 2.0F, 0.0F, 2.0F)
                .texOffs(344, 110).addBox(10.79F, 4.2F, 2.141F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing1_l", CubeListBuilder.create()
                .texOffs(256, 0).addBox(-1.0F, -3.0F, -11.0F, 16.0F, 6.0F, 23.0F)
                .texOffs(26, 84).addBox(0.0F, -4.2F, -10.0F, 14.0F, 4.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim1_l", CubeListBuilder.create()
                .texOffs(286, 100).addBox(0.0F, -2.6F, -13.4F, 14.0F, 4.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night1_l", CubeListBuilder.create()
                .texOffs(358, 40).addBox(-0.5F, 2.6F, -10.4F, 15.0F, 1.0F, 21.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars1_l", CubeListBuilder.create()
                .texOffs(272, 110).addBox(6.843F, 3.7F, -4.542F, 2.0F, 0.0F, 2.0F)
                .texOffs(348, 110).addBox(5.322F, 3.7F, 4.945F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing2_l", CubeListBuilder.create()
                .texOffs(150, 40).addBox(-1.0F, -2.5F, -9.0F, 16.0F, 5.0F, 19.0F)
                .texOffs(230, 84).addBox(0.0F, -3.7F, -8.0F, 14.0F, 4.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim2_l", CubeListBuilder.create()
                .texOffs(382, 100).addBox(0.0F, -2.1F, -11.4F, 14.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night2_l", CubeListBuilder.create()
                .texOffs(38, 65).addBox(-0.5F, 2.1F, -8.4F, 15.0F, 1.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars2_l", CubeListBuilder.create()
                .texOffs(280, 110).addBox(4.943F, 3.2F, 1.203F, 2.0F, 0.0F, 2.0F)
                .texOffs(352, 110).addBox(4.868F, 3.2F, 7.293F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing3_l", CubeListBuilder.create()
                .texOffs(166, 65).addBox(-1.0F, -2.0F, -6.0F, 15.0F, 4.0F, 14.0F)
                .texOffs(432, 84).addBox(0.0F, -3.2F, -5.0F, 13.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim3_l", CubeListBuilder.create()
                .texOffs(88, 110).addBox(0.0F, -1.6F, -8.4F, 13.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night3_l", CubeListBuilder.create()
                .texOffs(126, 84).addBox(-0.5F, 1.6F, -5.4F, 14.0F, 1.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars3_l", CubeListBuilder.create()
                .texOffs(288, 110).addBox(9.648F, 2.7F, -3.037F, 2.0F, 0.0F, 2.0F)
                .texOffs(356, 110).addBox(8.628F, 2.7F, 2.236F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing4_l", CubeListBuilder.create()
                .texOffs(344, 84).addBox(-1.0F, -1.5F, -4.0F, 13.0F, 3.0F, 9.0F)
                .texOffs(450, 100).addBox(0.0F, -2.7F, -3.0F, 11.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim4_l", CubeListBuilder.create()
                .texOffs(152, 110).addBox(0.0F, -1.1F, -6.4F, 11.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night4_l", CubeListBuilder.create()
                .texOffs(84, 100).addBox(-0.5F, 1.1F, -3.4F, 12.0F, 1.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars4_l", CubeListBuilder.create()
                .texOffs(296, 110).addBox(3.505F, 2.2F, 0.6083F, 2.0F, 0.0F, 2.0F)
                .texOffs(360, 110).addBox(3.136F, 2.2F, 1.445F, 1.0F, 0.0F, 1.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_lobe_r = root.addOrReplaceChild("lobe_r", CubeListBuilder.create()
                .texOffs(0, 84).addBox(-1.6F, -3.0F, -9.0F, 3.0F, 6.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_lobe_r.addOrReplaceChild("lb_r", CubeListBuilder.create()
                .texOffs(322, 84).addBox(-1.2F, -2.2F, -8.0F, 2.0F, 4.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -8.4F, 0.0F, -0.384F, 0.0F));
        root.addOrReplaceChild("wing0_r", CubeListBuilder.create()
                .texOffs(172, 0).addBox(-15.0F, -3.5F, -13.0F, 16.0F, 7.0F, 26.0F)
                .texOffs(336, 65).addBox(-14.0F, -4.7F, -12.0F, 14.0F, 5.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim0_r", CubeListBuilder.create()
                .texOffs(194, 100).addBox(-14.0F, -3.1F, -15.4F, 14.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night0_r", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-14.5F, 3.1F, -12.4F, 15.0F, 1.0F, 24.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars0_r", CubeListBuilder.create()
                .texOffs(304, 110).addBox(-11.23F, 4.2F, -6.637F, 2.0F, 0.0F, 2.0F)
                .texOffs(364, 110).addBox(-4.789F, 4.2F, 7.354F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing1_r", CubeListBuilder.create()
                .texOffs(334, 0).addBox(-15.0F, -3.0F, -11.0F, 16.0F, 6.0F, 23.0F)
                .texOffs(76, 84).addBox(-14.0F, -4.2F, -10.0F, 14.0F, 4.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim1_r", CubeListBuilder.create()
                .texOffs(320, 100).addBox(-14.0F, -2.6F, -13.4F, 14.0F, 4.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night1_r", CubeListBuilder.create()
                .texOffs(430, 40).addBox(-14.5F, 2.6F, -10.4F, 15.0F, 1.0F, 21.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars1_r", CubeListBuilder.create()
                .texOffs(312, 110).addBox(-4.755F, 3.7F, -0.2669F, 2.0F, 0.0F, 2.0F)
                .texOffs(368, 110).addBox(-7.362F, 3.7F, 4.129F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing2_r", CubeListBuilder.create()
                .texOffs(220, 40).addBox(-15.0F, -2.5F, -9.0F, 16.0F, 5.0F, 19.0F)
                .texOffs(276, 84).addBox(-14.0F, -3.7F, -8.0F, 14.0F, 4.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim2_r", CubeListBuilder.create()
                .texOffs(416, 100).addBox(-14.0F, -2.1F, -11.4F, 14.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night2_r", CubeListBuilder.create()
                .texOffs(102, 65).addBox(-14.5F, 2.1F, -8.4F, 15.0F, 1.0F, 17.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars2_r", CubeListBuilder.create()
                .texOffs(320, 110).addBox(-6.374F, 3.2F, 0.5188F, 2.0F, 0.0F, 2.0F)
                .texOffs(372, 110).addBox(-5.019F, 3.2F, 3.012F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing3_r", CubeListBuilder.create()
                .texOffs(224, 65).addBox(-14.0F, -2.0F, -6.0F, 15.0F, 4.0F, 14.0F)
                .texOffs(472, 84).addBox(-13.0F, -3.2F, -5.0F, 13.0F, 3.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim3_r", CubeListBuilder.create()
                .texOffs(120, 110).addBox(-13.0F, -1.6F, -8.4F, 13.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night3_r", CubeListBuilder.create()
                .texOffs(178, 84).addBox(-13.5F, 1.6F, -5.4F, 14.0F, 1.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars3_r", CubeListBuilder.create()
                .texOffs(328, 110).addBox(-4.038F, 2.7F, -2.594F, 2.0F, 0.0F, 2.0F)
                .texOffs(376, 110).addBox(-6.175F, 2.7F, 5.754F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("wing4_r", CubeListBuilder.create()
                .texOffs(388, 84).addBox(-12.0F, -1.5F, -4.0F, 13.0F, 3.0F, 9.0F)
                .texOffs(480, 100).addBox(-11.0F, -2.7F, -3.0F, 11.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("rim4_r", CubeListBuilder.create()
                .texOffs(180, 110).addBox(-11.0F, -1.1F, -6.4F, 11.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("night4_r", CubeListBuilder.create()
                .texOffs(122, 100).addBox(-11.5F, 1.1F, -3.4F, 12.0F, 1.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("stars4_r", CubeListBuilder.create()
                .texOffs(336, 110).addBox(-8.229F, 2.2F, -1.003F, 2.0F, 0.0F, 2.0F)
                .texOffs(380, 110).addBox(-5.391F, 2.2F, 0.9033F, 1.0F, 0.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 65).addBox(-2.0F, -2.0F, -14.0F, 4.0F, 4.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_tail_blade = root.addOrReplaceChild("tail_blade", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_tail_blade.addOrReplaceChild("tb_0", CubeListBuilder.create()
                .texOffs(240, 110).addBox(-3.4F, -0.8F, -1.3F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-9.456F, 0.0F, -6.612F, 0.0F, -0.9076F, 0.0F));
        p_tail_blade.addOrReplaceChild("tb_1", CubeListBuilder.create()
                .texOffs(0, 110).addBox(-3.4F, -0.8F, -2.6F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-5.26F, 0.0F, -3.214F, 0.0F, -0.4538F, 0.0F));
        p_tail_blade.addOrReplaceChild("tb_2", CubeListBuilder.create()
                .texOffs(228, 100).addBox(-3.4F, -0.8F, -3.9F, 6.0F, 1.0F, 7.0F), PartPose.offset(0.0F, 0.0F, -2.0F));
        p_tail_blade.addOrReplaceChild("tb_3", CubeListBuilder.create()
                .texOffs(22, 110).addBox(-3.4F, -0.8F, -2.6F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(5.26F, 0.0F, -3.214F, 0.0F, 0.4538F, 0.0F));
        p_tail_blade.addOrReplaceChild("tb_4", CubeListBuilder.create()
                .texOffs(256, 110).addBox(-3.4F, -0.8F, -1.3F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(9.456F, 0.0F, -6.612F, 0.0F, 0.9076F, 0.0F));
        PartDefinition p_charm = root.addOrReplaceChild("charm", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_charm.addOrReplaceChild("ch_0", CubeListBuilder.create()
                .texOffs(208, 110).addBox(-2.4F, -0.9F, -1.5F, 5.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-8.56F, 0.2188F, 0.0F, 0.0F, 0.0F, -1.257F));
        p_charm.addOrReplaceChild("ch_1", CubeListBuilder.create()
                .texOffs(44, 110).addBox(-2.4F, -1.8F, -1.5F, 5.0F, 3.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-6.688F, -3.022F, 0.0F, 0.0F, 0.0F, -0.8378F));
        p_charm.addOrReplaceChild("ch_2", CubeListBuilder.create()
                .texOffs(254, 100).addBox(-2.4F, -2.7F, -1.5F, 5.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(-3.661F, -5.222F, 0.0F, 0.0F, 0.0F, -0.4189F));
        p_charm.addOrReplaceChild("ch_3", CubeListBuilder.create()
                .texOffs(68, 100).addBox(-2.4F, -3.6F, -1.5F, 5.0F, 7.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, -6.0F, 0.0F));
        p_charm.addOrReplaceChild("ch_4", CubeListBuilder.create()
                .texOffs(270, 100).addBox(-2.4F, -2.7F, -1.5F, 5.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(3.661F, -5.222F, 0.0F, 0.0F, 0.0F, 0.4189F));
        p_charm.addOrReplaceChild("ch_5", CubeListBuilder.create()
                .texOffs(60, 110).addBox(-2.4F, -1.8F, -1.5F, 5.0F, 3.0F, 3.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(6.688F, -3.022F, 0.0F, 0.0F, 0.0F, 0.8378F));
        p_charm.addOrReplaceChild("ch_6", CubeListBuilder.create()
                .texOffs(224, 110).addBox(-2.4F, -0.9F, -1.5F, 5.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(8.56F, 0.2188F, 0.0F, 0.0F, 0.0F, 1.257F));
        return LayerDefinition.create(mesh, 512, 128);
    }
}
