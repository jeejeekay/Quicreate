package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class DriftbackGeometry {
    private DriftbackGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(256, 0).addBox(-19.0F, -19.94F, -17.5F, 38.0F, 30.0F, 35.0F)
                .texOffs(76, 83).addBox(-15.0F, -17.94F, -35.2F, 30.0F, 26.0F, 21.0F)
                .texOffs(720, 83).addBox(-10.5F, -15.65F, -49.17F, 21.0F, 28.0F, 16.0F)
                .texOffs(192, 271).addBox(4.1F, -12.2F, -50.42F, 3.0F, 2.0F, 4.0F)
                .texOffs(206, 271).addBox(-7.1F, -12.2F, -50.42F, 3.0F, 2.0F, 4.0F)
                .texOffs(148, 254).addBox(16.95F, -11.73F, -15.37F, 3.0F, 7.0F, 9.0F)
                .texOffs(172, 254).addBox(-19.95F, -11.73F, -15.37F, 3.0F, 7.0F, 9.0F)
                .texOffs(990, 254).addBox(16.45F, -12.23F, -11.87F, 4.0F, 8.0F, 2.0F)
                .texOffs(1002, 254).addBox(-20.45F, -12.23F, -11.87F, 4.0F, 8.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd1", CubeListBuilder.create()
                .texOffs(794, 83).addBox(-14.0F, -6.5F, -15.0F, 28.0F, 13.0F, 30.0F), PartPose.offsetAndRotation(0.0F, -22.07F, 9.882F, 0.32F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd4", CubeListBuilder.create()
                .texOffs(592, 132).addBox(-7.5F, -12.5F, -6.0F, 15.0F, 25.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 8.235F, -51.06F, 0.35F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd5", CubeListBuilder.create()
                .texOffs(982, 0).addBox(-4.0F, -6.5F, -4.0F, 8.0F, 13.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 21.41F, -49.41F, 0.6F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd6", CubeListBuilder.create()
                .texOffs(312, 83).addBox(-5.0F, -3.0F, -20.0F, 10.0F, 6.0F, 40.0F), PartPose.offsetAndRotation(0.0F, -19.11F, -26.35F, 0.2F, 0.0F, 0.0F));
        p_head.addOrReplaceChild("hd7", CubeListBuilder.create()
                .texOffs(906, 0).addBox(-5.0F, -10.5F, -14.0F, 10.0F, 21.0F, 28.0F), PartPose.offsetAndRotation(19.11F, 3.294F, 1.647F, 0.0F, -0.08F, 0.0F));
        p_head.addOrReplaceChild("hd8", CubeListBuilder.create()
                .texOffs(0, 83).addBox(-5.0F, -10.5F, -14.0F, 10.0F, 21.0F, 28.0F), PartPose.offsetAndRotation(-19.11F, 3.294F, 1.647F, 0.0F, 0.08F, 0.0F));
        p_head.addOrReplaceChild("hd9", CubeListBuilder.create()
                .texOffs(482, 170).addBox(-5.0F, -3.5F, -13.0F, 10.0F, 7.0F, 26.0F), PartPose.offsetAndRotation(15.81F, -15.48F, -11.53F, 0.16F, 0.2F, 0.0F));
        p_head.addOrReplaceChild("hd10", CubeListBuilder.create()
                .texOffs(554, 170).addBox(-5.0F, -3.5F, -13.0F, 10.0F, 7.0F, 26.0F), PartPose.offsetAndRotation(-15.81F, -15.48F, -11.53F, 0.16F, -0.2F, 0.0F));
        p_head.addOrReplaceChild("hd11", CubeListBuilder.create()
                .texOffs(950, 132).addBox(-5.0F, -5.0F, -12.5F, 10.0F, 10.0F, 25.0F), PartPose.offsetAndRotation(14.82F, -18.12F, 21.41F, 0.42F, -0.35F, 0.0F));
        p_head.addOrReplaceChild("hd12", CubeListBuilder.create()
                .texOffs(76, 170).addBox(-5.0F, -5.0F, -12.5F, 10.0F, 10.0F, 25.0F), PartPose.offsetAndRotation(-14.82F, -18.12F, 21.41F, 0.42F, 0.35F, 0.0F));
        PartDefinition p_jaw = root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(178, 83).addBox(-15.5F, 9.823F, -27.88F, 31.0F, 10.0F, 36.0F)
                .texOffs(738, 170).addBox(-11.5F, 8.823F, -42.94F, 23.0F, 12.0F, 20.0F)
                .texOffs(910, 83).addBox(-10.0F, 7.394F, -32.82F, 20.0F, 3.0F, 36.0F)
                .texOffs(824, 170).addBox(12.31F, 10.82F, -14.79F, 7.0F, 8.0F, 23.0F)
                .texOffs(884, 170).addBox(-19.31F, 10.82F, -14.79F, 7.0F, 8.0F, 23.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_jaw.addOrReplaceChild("jw2", CubeListBuilder.create()
                .texOffs(694, 234).addBox(-6.5F, -4.0F, -5.0F, 13.0F, 8.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 12.19F, -44.47F, -0.3F, 0.0F, 0.0F));
        root.addOrReplaceChild("worm", CubeListBuilder.create()
                .texOffs(908, 254).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 5.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(524, 83).addBox(-18.0F, -14.0F, -14.98F, 36.0F, 28.0F, 17.0F)
                .texOffs(824, 0).addBox(-13.0F, -17.5F, -13.98F, 26.0F, 35.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_neck_scute = root.addOrReplaceChild("neck_scute", CubeListBuilder.create()
                .texOffs(420, 205).addBox(-8.0F, -22.9F, -13.75F, 16.0F, 8.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_neck_scute.addOrReplaceChild("ns1", CubeListBuilder.create()
                .texOffs(54, 254).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -24.3F, -5.4F, -0.4F, 0.0F, 0.0F));
        p_neck_scute.addOrReplaceChild("ns2", CubeListBuilder.create()
                .texOffs(970, 254).addBox(-2.5F, -3.5F, -2.5F, 5.0F, 7.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -29.16F, -3.51F, -0.4F, 0.0F, 0.0F));
        root.addOrReplaceChild("arm_0", CubeListBuilder.create()
                .texOffs(402, 0).addBox(-11.5F, -10.0F, -37.5F, 23.0F, 20.0F, 41.0F)
                .texOffs(530, 0).addBox(-8.5F, -12.0F, -35.0F, 17.0F, 24.0F, 36.0F)
                .texOffs(944, 170).addBox(-7.5F, -14.0F, -28.5F, 15.0F, 4.0F, 25.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("arm_1", CubeListBuilder.create()
                .texOffs(412, 83).addBox(-14.0F, -8.5F, -24.8F, 28.0F, 17.0F, 28.0F)
                .texOffs(630, 83).addBox(-10.0F, -10.0F, -23.3F, 20.0F, 20.0F, 25.0F)
                .texOffs(480, 205).addBox(-9.0F, -12.4F, -19.5F, 18.0F, 4.0F, 17.0F)
                .texOffs(406, 254).addBox(-4.0F, -14.5F, -16.5F, 8.0F, 3.0F, 11.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("arm_2", CubeListBuilder.create()
                .texOffs(0, 132).addBox(-16.5F, -6.5F, -22.1F, 33.0F, 13.0F, 25.0F)
                .texOffs(224, 132).addBox(-12.0F, -8.0F, -20.6F, 24.0F, 16.0F, 22.0F)
                .texOffs(624, 234).addBox(-10.0F, -10.1F, -17.5F, 20.0F, 3.0F, 15.0F)
                .texOffs(934, 254).addBox(-4.5F, -12.5F, -14.5F, 9.0F, 3.0F, 9.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("arm_3", CubeListBuilder.create()
                .texOffs(626, 170).addBox(-17.0F, -5.0F, -19.4F, 34.0F, 10.0F, 22.0F)
                .texOffs(316, 170).addBox(-13.0F, -6.5F, -18.4F, 26.0F, 13.0F, 20.0F)
                .texOffs(220, 254).addBox(-9.0F, -8.5F, -14.4F, 18.0F, 3.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_arm_4 = root.addOrReplaceChild("arm_4", CubeListBuilder.create()
                .texOffs(332, 205).addBox(-15.0F, -4.0F, -12.0F, 30.0F, 8.0F, 14.0F)
                .texOffs(212, 205).addBox(-12.0F, -5.4F, -11.5F, 24.0F, 10.0F, 13.0F)
                .texOffs(0, 271).addBox(-6.5F, -7.3F, -9.0F, 13.0F, 3.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_arm_4.addOrReplaceChild("a43", CubeListBuilder.create()
                .texOffs(444, 254).addBox(-2.0F, -2.5F, -4.5F, 4.0F, 5.0F, 9.0F), PartPose.offsetAndRotation(-12.0F, 0.8F, -11.4F, 0.1F, 0.26F, 0.0F));
        p_arm_4.addOrReplaceChild("a44", CubeListBuilder.create()
                .texOffs(280, 254).addBox(-2.0F, -2.5F, -5.0F, 4.0F, 5.0F, 10.0F), PartPose.offsetAndRotation(-6.0F, 0.8F, -13.2F, 0.1F, 0.13F, 0.0F));
        p_arm_4.addOrReplaceChild("a45", CubeListBuilder.create()
                .texOffs(118, 254).addBox(-2.0F, -2.5F, -5.5F, 4.0F, 5.0F, 11.0F), PartPose.offsetAndRotation(0.0F, 0.8F, -15.0F, 0.1F, -0.0F, 0.0F));
        p_arm_4.addOrReplaceChild("a46", CubeListBuilder.create()
                .texOffs(308, 254).addBox(-2.0F, -2.5F, -5.0F, 4.0F, 5.0F, 10.0F), PartPose.offsetAndRotation(6.0F, 0.8F, -13.2F, 0.1F, -0.13F, 0.0F));
        p_arm_4.addOrReplaceChild("a47", CubeListBuilder.create()
                .texOffs(470, 254).addBox(-2.0F, -2.5F, -4.5F, 4.0F, 5.0F, 9.0F), PartPose.offsetAndRotation(12.0F, 0.8F, -11.4F, 0.1F, -0.26F, 0.0F));
        root.addOrReplaceChild("soft_1", CubeListBuilder.create()
                .texOffs(336, 234).addBox(-10.5F, -10.7F, -19.8F, 21.0F, 1.0F, 18.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("soft_2", CubeListBuilder.create()
                .texOffs(928, 234).addBox(-12.0F, -8.5F, -17.6F, 24.0F, 1.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("soft_3", CubeListBuilder.create()
                .texOffs(336, 254).addBox(-11.0F, -6.8F, -14.9F, 22.0F, 1.0F, 13.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(408, 170).addBox(-11.0F, -9.0F, -12.9F, 22.0F, 18.0F, 15.0F)
                .texOffs(258, 170).addBox(-7.5F, -10.0F, -12.4F, 15.0F, 20.0F, 14.0F)
                .texOffs(0, 254).addBox(-7.5F, -13.3F, -11.4F, 15.0F, 5.0F, 12.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_tail.addOrReplaceChild("tl3", CubeListBuilder.create()
                .texOffs(994, 205).addBox(-2.5F, -5.5F, -4.0F, 5.0F, 11.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -16.74F, -4.05F, -0.35F, 0.0F, 0.0F));
        p_tail.addOrReplaceChild("tl4", CubeListBuilder.create()
                .texOffs(1008, 234).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -22.95F, -1.89F, -0.35F, 0.0F, 0.0F));
        PartDefinition p_tail_tip = root.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                .texOffs(0, 170).addBox(-9.0F, -7.5F, -18.1F, 18.0F, 15.0F, 20.0F)
                .texOffs(0, 205).addBox(-6.0F, -5.5F, -33.3F, 12.0F, 11.0F, 18.0F)
                .texOffs(550, 205).addBox(-6.0F, -11.14F, -17.45F, 12.0F, 5.0F, 16.0F)
                .texOffs(414, 234).addBox(-3.5F, -3.5F, -42.45F, 7.0F, 7.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_tail_tip.addOrReplaceChild("tt3", CubeListBuilder.create()
                .texOffs(196, 254).addBox(-2.5F, -4.5F, -3.5F, 5.0F, 9.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -12.96F, -5.4F, -0.4F, 0.0F, 0.0F));
        p_tail_tip.addOrReplaceChild("tt4", CubeListBuilder.create()
                .texOffs(496, 254).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 8.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -9.99F, -20.25F, -0.4F, 0.0F, 0.0F));
        root.addOrReplaceChild("scute", CubeListBuilder.create()
                .texOffs(316, 132).addBox(-21.0F, 7.649F, -137.3F, 42.0F, 10.0F, 27.0F)
                .texOffs(452, 234).addBox(-13.5F, 6.135F, -130.2F, 27.0F, 2.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_scute_low = root.addOrReplaceChild("scute_low", CubeListBuilder.create()
                .texOffs(646, 132).addBox(-25.0F, 18.46F, -158.4F, 50.0F, 10.0F, 26.0F)
                .texOffs(740, 234).addBox(-16.0F, 16.95F, -151.3F, 32.0F, 2.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_scute_low.addOrReplaceChild("ro2", CubeListBuilder.create()
                .texOffs(60, 205).addBox(-13.0F, -5.0F, -9.0F, 26.0F, 10.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 24.86F, -162.2F, -0.12F, 0.0F, 0.0F));
        p_scute_low.addOrReplaceChild("ro3", CubeListBuilder.create()
                .texOffs(606, 205).addBox(-6.5F, -4.0F, -6.5F, 13.0F, 8.0F, 13.0F), PartPose.offsetAndRotation(0.0F, 22.7F, -173.0F, -0.12F, 0.0F, 0.0F));
        root.addOrReplaceChild("scute_horn", CubeListBuilder.create()
                .texOffs(454, 132).addBox(-21.0F, 7.649F, -137.3F, 42.0F, 10.0F, 27.0F)
                .texOffs(538, 234).addBox(-13.5F, 6.135F, -130.2F, 27.0F, 2.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_scute_low_horn = root.addOrReplaceChild("scute_low_horn", CubeListBuilder.create()
                .texOffs(798, 132).addBox(-25.0F, 18.46F, -158.4F, 50.0F, 10.0F, 26.0F)
                .texOffs(834, 234).addBox(-16.0F, 16.95F, -151.3F, 32.0F, 2.0F, 15.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_scute_low_horn.addOrReplaceChild("roh2", CubeListBuilder.create()
                .texOffs(116, 132).addBox(-13.0F, -5.0F, -14.0F, 26.0F, 10.0F, 28.0F), PartPose.offsetAndRotation(0.0F, 24.86F, -162.2F, -0.12F, 0.0F, 0.0F));
        p_scute_low_horn.addOrReplaceChild("roh3", CubeListBuilder.create()
                .texOffs(148, 205).addBox(-6.5F, -4.0F, -9.5F, 13.0F, 8.0F, 19.0F), PartPose.offsetAndRotation(0.0F, 22.7F, -175.7F, -0.12F, 0.0F, 0.0F));
        PartDefinition p_hump = root.addOrReplaceChild("hump", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-30.0F, -13.0F, -34.0F, 60.0F, 15.0F, 68.0F)
                .texOffs(636, 0).addBox(-22.0F, -17.5F, -25.0F, 44.0F, 5.0F, 50.0F)
                .texOffs(146, 170).addBox(-13.0F, -21.0F, -15.0F, 26.0F, 4.0F, 30.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_hump.addOrReplaceChild("hs0", CubeListBuilder.create()
                .texOffs(658, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(516, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(6.898F, -4.0F, -34.12F, -0.3491F, -0.2244F, 0.0F));
        p_hump.addOrReplaceChild("hs1", CubeListBuilder.create()
                .texOffs(706, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(544, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(19.33F, -4.0F, -27.36F, -0.3491F, -0.6732F, 0.0F));
        p_hump.addOrReplaceChild("hs2", CubeListBuilder.create()
                .texOffs(754, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(572, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(27.93F, -4.0F, -15.19F, -0.3491F, -1.122F, 0.0F));
        p_hump.addOrReplaceChild("hs3", CubeListBuilder.create()
                .texOffs(802, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(600, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(31.0F, -4.0F, -2.143e-15F, -0.3491F, -1.571F, 0.0F));
        p_hump.addOrReplaceChild("hs4", CubeListBuilder.create()
                .texOffs(850, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(628, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(27.93F, -4.0F, 15.19F, -0.3491F, -2.02F, 0.0F));
        p_hump.addOrReplaceChild("hs5", CubeListBuilder.create()
                .texOffs(898, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(656, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(19.33F, -4.0F, 27.36F, -0.3491F, -2.468F, 0.0F));
        p_hump.addOrReplaceChild("hs6", CubeListBuilder.create()
                .texOffs(946, 205).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(684, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(6.898F, -4.0F, 34.12F, -0.3491F, -2.917F, 0.0F));
        p_hump.addOrReplaceChild("hs7", CubeListBuilder.create()
                .texOffs(0, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(712, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-6.898F, -4.0F, 34.12F, -0.3491F, -3.366F, 0.0F));
        p_hump.addOrReplaceChild("hs8", CubeListBuilder.create()
                .texOffs(48, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(740, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-19.33F, -4.0F, 27.36F, -0.3491F, -3.815F, 0.0F));
        p_hump.addOrReplaceChild("hs9", CubeListBuilder.create()
                .texOffs(96, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(768, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-27.93F, -4.0F, 15.19F, -0.3491F, -4.264F, 0.0F));
        p_hump.addOrReplaceChild("hs10", CubeListBuilder.create()
                .texOffs(144, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(796, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-31.0F, -4.0F, 6.429e-15F, -0.3491F, -4.712F, 0.0F));
        p_hump.addOrReplaceChild("hs11", CubeListBuilder.create()
                .texOffs(192, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(824, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-27.93F, -4.0F, -15.19F, -0.3491F, -5.161F, 0.0F));
        p_hump.addOrReplaceChild("hs12", CubeListBuilder.create()
                .texOffs(240, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(852, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-19.33F, -4.0F, -27.36F, -0.3491F, -5.61F, 0.0F));
        p_hump.addOrReplaceChild("hs13", CubeListBuilder.create()
                .texOffs(288, 234).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(880, 254).addBox(-3.0F, -3.0F, -13.0F, 6.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(-6.898F, -4.0F, -34.12F, -0.3491F, -6.059F, 0.0F));
        PartDefinition p_charm = root.addOrReplaceChild("charm", CubeListBuilder.create()
                .texOffs(286, 205).addBox(-9.0F, -9.0F, -4.0F, 18.0F, 18.0F, 5.0F)
                .texOffs(86, 254).addBox(-6.0F, -6.0F, -7.0F, 12.0F, 12.0F, 4.0F)
                .texOffs(174, 271).addBox(-3.0F, -3.0F, -9.0F, 6.0F, 6.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_charm.addOrReplaceChild("cm_0", CubeListBuilder.create()
                .texOffs(42, 271).addBox(-4.0F, -13.0F, -2.0F, 8.0F, 6.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_charm.addOrReplaceChild("cm_1", CubeListBuilder.create()
                .texOffs(64, 271).addBox(-4.0F, -13.0F, -2.0F, 8.0F, 6.0F, 3.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.047F));
        p_charm.addOrReplaceChild("cm_2", CubeListBuilder.create()
                .texOffs(86, 271).addBox(-4.0F, -13.0F, -2.0F, 8.0F, 6.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.094F));
        p_charm.addOrReplaceChild("cm_3", CubeListBuilder.create()
                .texOffs(108, 271).addBox(-4.0F, -13.0F, -2.0F, 8.0F, 6.0F, 3.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.142F));
        p_charm.addOrReplaceChild("cm_4", CubeListBuilder.create()
                .texOffs(130, 271).addBox(-4.0F, -13.0F, -2.0F, 8.0F, 6.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.189F));
        p_charm.addOrReplaceChild("cm_5", CubeListBuilder.create()
                .texOffs(152, 271).addBox(-4.0F, -13.0F, -2.0F, 8.0F, 6.0F, 3.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 5.236F));
        return LayerDefinition.create(mesh, 1024, 512);
    }
}
