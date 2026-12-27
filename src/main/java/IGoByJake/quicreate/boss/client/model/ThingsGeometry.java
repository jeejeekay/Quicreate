package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class ThingsGeometry {
    private ThingsGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cannonball", CubeListBuilder.create()
                .texOffs(162, 125).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("anchor", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-2.0F, -2.0F, -14.0F, 4.0F, 4.0F, 26.0F)
                .texOffs(88, 214).addBox(-10.0F, -2.0F, -16.0F, 20.0F, 4.0F, 4.0F, new CubeDeformation(0.06F))
                .texOffs(72, 223).addBox(-6.0F, -2.0F, 8.0F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("harpoon", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 34.0F)
                .texOffs(196, 214).addBox(-3.0F, -1.0F, -20.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("claw", CubeListBuilder.create()
                .texOffs(54, 98).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 7.0F, 18.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_froth = root.addOrReplaceChild("froth", CubeListBuilder.create()
                .texOffs(106, 98).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_froth.addOrReplaceChild("fr_a", CubeListBuilder.create()
                .texOffs(154, 98).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F)
                .texOffs(132, 166).addBox(2.0F, -9.0F, 0.0F, 7.0F, 7.0F, 7.0F)
                .texOffs(160, 166).addBox(-9.0F, 1.0F, -3.0F, 7.0F, 7.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.6632F, 0.4189F, 0.3491F));
        PartDefinition p_reef = root.addOrReplaceChild("reef", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -9.0F, -11.0F, 22.0F, 18.0F, 22.0F)
                .texOffs(60, 166).addBox(-6.0F, -13.0F, -6.0F, 9.0F, 5.0F, 9.0F)
                .texOffs(214, 147).addBox(7.0F, -3.0F, -13.0F, 6.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_reef.addOrReplaceChild("rf_a", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-10.0F, -10.0F, -10.0F, 20.0F, 20.0F, 20.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5236F, 0.6981F, 0.2094F));
        root.addOrReplaceChild("mote", CubeListBuilder.create()
                .texOffs(76, 147).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_earth = root.addOrReplaceChild("earth", CubeListBuilder.create()
                .texOffs(60, 40).addBox(-8.0F, -6.0F, -8.0F, 16.0F, 12.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_earth.addOrReplaceChild("er_turn", CubeListBuilder.create()
                .texOffs(184, 40).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F)
                .texOffs(114, 180).addBox(4.0F, -9.0F, -4.0F, 6.0F, 6.0F, 7.0F), PartPose.offsetAndRotation(1.0F, -1.0F, 1.0F, 0.4189F, 0.6632F, 0.2793F));
        root.addOrReplaceChild("acid", CubeListBuilder.create()
                .texOffs(108, 147).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_shade = root.addOrReplaceChild("shade", CubeListBuilder.create()
                .texOffs(0, 147).addBox(-5.0F, -3.0F, -4.0F, 10.0F, 8.0F, 11.0F)
                .texOffs(0, 193).addBox(-3.5F, -2.0F, 7.0F, 7.0F, 6.0F, 6.0F)
                .texOffs(236, 205).addBox(-2.0F, -1.0F, 13.0F, 4.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_shade.addOrReplaceChild("sh_up", CubeListBuilder.create()
                .texOffs(172, 147).addBox(-5.5F, -1.0F, -9.0F, 11.0F, 5.0F, 10.0F)
                .texOffs(80, 205).addBox(-4.5F, -1.6F, -8.4F, 9.0F, 1.0F, 8.0F)
                .texOffs(250, 98).addBox(-4.6F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(250, 125).addBox(-1.9F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(250, 214).addBox(0.8F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(180, 237).addBox(3.5F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.06F))
                .texOffs(218, 230).addBox(3.8F, 0.4F, -5.4F, 2.0F, 2.0F, 3.0F)
                .texOffs(228, 230).addBox(-6.2F, 0.4F, -5.4F, 2.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 2.0F, -3.0F, -0.2793F, 0.0F, 0.0F));
        p_shade.addOrReplaceChild("sh_lo", CubeListBuilder.create()
                .texOffs(0, 180).addBox(-5.0F, -2.6F, -9.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.06F))
                .texOffs(148, 205).addBox(-4.0F, 0.2F, -8.4F, 8.0F, 1.0F, 8.0F)
                .texOffs(184, 237).addBox(-3.6F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(188, 237).addBox(-1.5F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(192, 237).addBox(0.6F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(196, 237).addBox(2.7F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -3.0F, 0.4189F, 0.0F, 0.0F));
        p_shade.addOrReplaceChild("sh_fl", CubeListBuilder.create()
                .texOffs(102, 223).addBox(0.0F, -0.6F, -2.0F, 9.0F, 1.0F, 6.0F)
                .texOffs(40, 230).addBox(5.0F, -0.6F, 2.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(4.0F, 0.0F, 1.0F, 0.0F, -0.6632F, 0.2443F));
        p_shade.addOrReplaceChild("sh_fr", CubeListBuilder.create()
                .texOffs(132, 223).addBox(-9.0F, -0.6F, -2.0F, 9.0F, 1.0F, 6.0F)
                .texOffs(62, 230).addBox(-11.0F, -0.6F, 2.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-4.0F, 0.0F, 1.0F, 0.0F, 0.6632F, -0.2443F));
        p_shade.addOrReplaceChild("sh_top", CubeListBuilder.create()
                .texOffs(166, 180).addBox(-0.6F, 0.0F, -3.0F, 1.0F, 6.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 2.0F, 0.5236F, 0.0F, 0.0F));
        PartDefinition p_moonorb = root.addOrReplaceChild("moonorb", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_moonorb.addOrReplaceChild("mo_0", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_moonorb.addOrReplaceChild("mo_1", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.3491F, 0.0F));
        p_moonorb.addOrReplaceChild("mo_2", CubeListBuilder.create()
                .texOffs(112, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3491F, 0.7854F, 0.5236F));
        PartDefinition p_slice = root.addOrReplaceChild("slice", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_slice.addOrReplaceChild("sl_0", CubeListBuilder.create()
                .texOffs(120, 237).addBox(-6.5F, -1.0F, -0.9F, 13.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-40.98F, 0.0F, 7.986F, 0.0F, 0.9076F, 0.0F));
        p_slice.addOrReplaceChild("sl_1", CubeListBuilder.create()
                .texOffs(106, 230).addBox(-6.5F, -1.0F, -1.8F, 13.0F, 2.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-32.72F, 0.0F, -0.4116F, 0.0F, 0.6807F, 0.0F));
        p_slice.addOrReplaceChild("sl_2", CubeListBuilder.create()
                .texOffs(0, 223).addBox(-6.5F, -1.0F, -2.7F, 13.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(-22.8F, 0.0F, -6.737F, 0.0F, 0.4538F, 0.0F));
        p_slice.addOrReplaceChild("sl_3", CubeListBuilder.create()
                .texOffs(0, 205).addBox(-6.5F, -1.0F, -3.6F, 13.0F, 2.0F, 7.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-11.7F, 0.0F, -10.67F, 0.0F, 0.2269F, 0.0F));
        p_slice.addOrReplaceChild("sl_4", CubeListBuilder.create()
                .texOffs(50, 193).addBox(-6.5F, -1.0F, -4.5F, 13.0F, 2.0F, 9.0F), PartPose.offset(0.0F, 0.0F, -12.0F));
        p_slice.addOrReplaceChild("sl_5", CubeListBuilder.create()
                .texOffs(40, 205).addBox(-6.5F, -1.0F, -3.6F, 13.0F, 2.0F, 7.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(11.7F, 0.0F, -10.67F, 0.0F, -0.2269F, 0.0F));
        p_slice.addOrReplaceChild("sl_6", CubeListBuilder.create()
                .texOffs(36, 223).addBox(-6.5F, -1.0F, -2.7F, 13.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(22.8F, 0.0F, -6.737F, 0.0F, -0.4538F, 0.0F));
        p_slice.addOrReplaceChild("sl_7", CubeListBuilder.create()
                .texOffs(138, 230).addBox(-6.5F, -1.0F, -1.8F, 13.0F, 2.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(32.72F, 0.0F, -0.4116F, 0.0F, -0.6807F, 0.0F));
        p_slice.addOrReplaceChild("sl_8", CubeListBuilder.create()
                .texOffs(150, 237).addBox(-6.5F, -1.0F, -0.9F, 13.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(40.98F, 0.0F, 7.986F, 0.0F, -0.9076F, 0.0F));
        PartDefinition p_crystal = root.addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(202, 98).addBox(-3.0F, -3.0F, -9.0F, 6.0F, 6.0F, 18.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_crystal.addOrReplaceChild("ct_b", CubeListBuilder.create()
                .texOffs(140, 147).addBox(-2.0F, -2.0F, -6.0F, 5.0F, 5.0F, 11.0F), PartPose.offsetAndRotation(2.0F, 1.0F, 0.0F, 0.0F, 0.2443F, 0.3491F));
        PartDefinition p_glaive = root.addOrReplaceChild("glaive", CubeListBuilder.create()
                .texOffs(186, 193).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_glaive.addOrReplaceChild("gl_00", CubeListBuilder.create()
                .texOffs(170, 230).addBox(-4.6F, -1.2F, -1.6F, 9.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(4.017F, 0.0F, 12.36F, 0.0F, 0.3142F, 0.0F));
        p_glaive.addOrReplaceChild("gl_01", CubeListBuilder.create()
                .texOffs(162, 223).addBox(-4.6F, -1.2F, -2.5F, 9.0F, 2.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(10.24F, 0.0F, 8.004F, 0.0F, 0.9076F, 0.0F));
        p_glaive.addOrReplaceChild("gl_02", CubeListBuilder.create()
                .texOffs(136, 214).addBox(-4.6F, -1.2F, -3.4F, 9.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(12.97F, 0.0F, 0.9068F, 0.0F, 1.501F, 0.0F));
        p_glaive.addOrReplaceChild("gl_03", CubeListBuilder.create()
                .texOffs(118, 193).addBox(-4.6F, -1.2F, -4.3F, 9.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(11.26F, 0.0F, -6.5F, 0.0F, 2.094F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1800", CubeListBuilder.create()
                .texOffs(194, 230).addBox(-4.6F, -1.2F, -1.6F, 9.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(-4.017F, 0.0F, -12.36F, 0.0F, 3.456F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1801", CubeListBuilder.create()
                .texOffs(190, 223).addBox(-4.6F, -1.2F, -2.5F, 9.0F, 2.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-10.24F, 0.0F, -8.004F, 0.0F, 4.049F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1802", CubeListBuilder.create()
                .texOffs(166, 214).addBox(-4.6F, -1.2F, -3.4F, 9.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-12.97F, 0.0F, -0.9068F, 0.0F, 4.643F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1803", CubeListBuilder.create()
                .texOffs(152, 193).addBox(-4.6F, -1.2F, -4.3F, 9.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-11.26F, 0.0F, 6.5F, 0.0F, 5.236F, 0.0F));
        PartDefinition p_star = root.addOrReplaceChild("star", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_star.addOrReplaceChild("st_0", CubeListBuilder.create()
                .texOffs(240, 0).addBox(-1.8F, -10.0F, -1.4F, 3.0F, 20.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_star.addOrReplaceChild("st_1", CubeListBuilder.create()
                .texOffs(242, 125).addBox(-1.4F, -6.0F, -1.4F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_star.addOrReplaceChild("st_2", CubeListBuilder.create()
                .texOffs(240, 40).addBox(-1.8F, -10.0F, -1.4F, 3.0F, 20.0F, 2.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.571F));
        p_star.addOrReplaceChild("st_3", CubeListBuilder.create()
                .texOffs(240, 147).addBox(-1.4F, -6.0F, -1.4F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.18F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.356F));
        root.addOrReplaceChild("filing", CubeListBuilder.create()
                .texOffs(168, 70).addBox(-1.5F, -1.5F, -12.0F, 3.0F, 3.0F, 24.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("swell", CubeListBuilder.create()
                .texOffs(92, 125).addBox(-10.0F, -5.0F, -6.0F, 20.0F, 5.0F, 15.0F)
                .texOffs(0, 166).addBox(-10.0F, -9.0F, -6.0F, 20.0F, 4.0F, 10.0F)
                .texOffs(182, 180).addBox(-10.0F, -12.0F, -9.0F, 20.0F, 3.0F, 9.0F)
                .texOffs(36, 214).addBox(-10.0F, -13.6F, -9.6F, 20.0F, 2.0F, 6.0F, new CubeDeformation(0.06F))
                .texOffs(76, 237).addBox(-10.0F, -11.0F, -11.0F, 20.0F, 2.0F, 2.0F)
                .texOffs(30, 237).addBox(-10.0F, -1.6F, -9.0F, 20.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("egg", CubeListBuilder.create()
                .texOffs(124, 40).addBox(-7.0F, -6.0F, -16.0F, 14.0F, 12.0F, 16.0F)
                .texOffs(210, 193).addBox(-5.0F, -4.0F, -18.0F, 10.0F, 8.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_prism = root.addOrReplaceChild("prism", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_pr_m = p_prism.addOrReplaceChild("pr_m", CubeListBuilder.create()
                .texOffs(0, 98).addBox(-3.0F, -3.0F, -21.0F, 6.0F, 6.0F, 21.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.05236F, 0.03491F, 0.2094F));
        p_pr_m.addOrReplaceChild("pr_mt", CubeListBuilder.create()
                .texOffs(220, 214).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(238, 230).addBox(-1.0F, -1.0F, -7.0F, 2.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -21.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_pr_0 = p_prism.addOrReplaceChild("pr_0", CubeListBuilder.create()
                .texOffs(202, 125).addBox(-2.5F, -2.5F, -15.0F, 5.0F, 5.0F, 15.0F), PartPose.offsetAndRotation(0.334F, 2.377F, 0.0F, 0.4146F, -0.06188F, 0.0F));
        p_pr_0.addOrReplaceChild("pr_0t", CubeListBuilder.create()
                .texOffs(244, 166).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -15.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_pr_1 = p_prism.addOrReplaceChild("pr_1", CubeListBuilder.create()
                .texOffs(140, 180).addBox(-2.0F, -2.0F, -9.0F, 4.0F, 4.0F, 9.0F), PartPose.offsetAndRotation(2.377F, 0.334F, 0.0F, 0.08579F, -0.6585F, 0.0F));
        p_pr_1.addOrReplaceChild("pr_1t", CubeListBuilder.create()
                .texOffs(0, 237).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_pr_2 = p_prism.addOrReplaceChild("pr_2", CubeListBuilder.create()
                .texOffs(222, 70).addBox(-2.0F, -2.0F, -13.0F, 4.0F, 4.0F, 13.0F), PartPose.offsetAndRotation(1.2F, -2.078F, 0.0F, -0.4041F, -0.2495F, 0.0F));
        p_pr_2.addOrReplaceChild("pr_2t", CubeListBuilder.create()
                .texOffs(10, 237).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_pr_3 = p_prism.addOrReplaceChild("pr_3", CubeListBuilder.create()
                .texOffs(26, 193).addBox(-2.0F, -2.0F, -8.0F, 4.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(-1.606F, -1.784F, 0.0F, -0.5204F, 0.5422F, 0.0F));
        p_pr_3.addOrReplaceChild("pr_3t", CubeListBuilder.create()
                .texOffs(20, 237).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_pr_4 = p_prism.addOrReplaceChild("pr_4", CubeListBuilder.create()
                .texOffs(42, 147).addBox(-2.5F, -2.5F, -12.0F, 5.0F, 5.0F, 12.0F), PartPose.offsetAndRotation(-2.225F, 0.8991F, 0.0F, 0.1884F, 0.4915F, 0.0F));
        p_pr_4.addOrReplaceChild("pr_4t", CubeListBuilder.create()
                .texOffs(84, 230).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -12.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_fallen = root.addOrReplaceChild("fallen", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_fallen.addOrReplaceChild("fs_0", CubeListBuilder.create()
                .texOffs(0, 125).addBox(-1.8F, -1.4F, -10.0F, 3.0F, 2.0F, 20.0F), PartPose.offset(0.0F, 0.0F, -9.0F));
        p_fallen.addOrReplaceChild("fs_1", CubeListBuilder.create()
                .texOffs(188, 166).addBox(-1.4F, -1.4F, -6.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 0.7854F, 0.0F));
        p_fallen.addOrReplaceChild("fs_2", CubeListBuilder.create()
                .texOffs(46, 125).addBox(-1.8F, -1.4F, -10.0F, 3.0F, 2.0F, 20.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 1.571F, 0.0F));
        p_fallen.addOrReplaceChild("fs_3", CubeListBuilder.create()
                .texOffs(216, 166).addBox(-1.4F, -1.4F, -6.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(0.18F)), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 2.356F, 0.0F));
        root.addOrReplaceChild("crablet", CubeListBuilder.create()
                .texOffs(78, 180).addBox(-5.0F, -7.0F, -4.0F, 10.0F, 5.0F, 8.0F)
                .texOffs(248, 147).addBox(-3.0F, -9.0F, -4.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.06F))
                .texOffs(248, 230).addBox(1.0F, -9.0F, -4.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.06F))
                .texOffs(0, 214).addBox(-8.0F, -6.0F, -8.0F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(18, 214).addBox(4.0F, -6.0F, -8.0F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("crablet_limb", CubeListBuilder.create()
                .texOffs(236, 214).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("newt", CubeListBuilder.create()
                .texOffs(96, 166).addBox(-4.0F, -5.0F, -4.0F, 8.0F, 4.0F, 10.0F)
                .texOffs(180, 205).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 1.0F, 8.0F)
                .texOffs(94, 193).addBox(-1.0F, -6.6F, -4.0F, 2.0F, 1.0F, 10.0F)
                .texOffs(208, 205).addBox(-3.0F, -1.4F, -3.0F, 6.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_newt_head = root.addOrReplaceChild("newt_head", CubeListBuilder.create()
                .texOffs(40, 180).addBox(-5.0F, -4.0F, -8.0F, 10.0F, 4.0F, 9.0F)
                .texOffs(218, 223).addBox(-4.0F, -5.0F, -6.0F, 8.0F, 1.0F, 6.0F)
                .texOffs(60, 242).addBox(-4.0F, -0.2F, -7.6F, 8.0F, 1.0F, 1.0F)
                .texOffs(246, 223).addBox(4.2F, -6.0F, -5.0F, 2.0F, 3.0F, 3.0F)
                .texOffs(250, 0).addBox(4.6F, -6.6F, -5.4F, 1.0F, 2.0F, 2.0F)
                .texOffs(96, 230).addBox(-6.2F, -6.0F, -5.0F, 2.0F, 3.0F, 3.0F)
                .texOffs(250, 40).addBox(-5.6F, -6.6F, -5.4F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_newt_head.addOrReplaceChild("ng_l0", CubeListBuilder.create()
                .texOffs(200, 237).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -3.0F, 0.0F, 0.0F, -0.4887F, -0.5934F));
        p_newt_head.addOrReplaceChild("ng_l1", CubeListBuilder.create()
                .texOffs(216, 237).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -2.0F, 0.0F, 0.0F, -0.4887F, -0.06981F));
        p_newt_head.addOrReplaceChild("ng_l2", CubeListBuilder.create()
                .texOffs(232, 237).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -1.0F, 0.0F, 0.0F, -0.4887F, 0.4538F));
        p_newt_head.addOrReplaceChild("ng_r0", CubeListBuilder.create()
                .texOffs(0, 242).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -3.0F, 0.0F, 0.0F, 0.4887F, 0.5934F));
        p_newt_head.addOrReplaceChild("ng_r1", CubeListBuilder.create()
                .texOffs(16, 242).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -2.0F, 0.0F, 0.0F, 0.4887F, 0.06981F));
        p_newt_head.addOrReplaceChild("ng_r2", CubeListBuilder.create()
                .texOffs(32, 242).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -1.0F, 0.0F, 0.0F, 0.4887F, -0.4538F));
        root.addOrReplaceChild("newt_jaw", CubeListBuilder.create()
                .texOffs(114, 205).addBox(-4.4F, 0.0F, -7.4F, 9.0F, 1.0F, 8.0F)
                .texOffs(0, 230).addBox(-3.4F, -0.6F, -6.6F, 7.0F, 1.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("newt_tail", CubeListBuilder.create()
                .texOffs(234, 193).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 6.0F)
                .texOffs(240, 180).addBox(-0.5F, -4.0F, -5.0F, 1.0F, 3.0F, 6.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("newt_limb", CubeListBuilder.create()
                .texOffs(26, 230).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(48, 242).addBox(-2.0F, -1.5F, -5.4F, 4.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
