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
                .texOffs(52, 210).addBox(-10.0F, -2.0F, -16.0F, 20.0F, 4.0F, 4.0F, new CubeDeformation(0.06F))
                .texOffs(0, 218).addBox(-6.0F, -2.0F, 8.0F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("harpoon", CubeListBuilder.create()
                .texOffs(168, 0).addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 34.0F)
                .texOffs(160, 210).addBox(-3.0F, -1.0F, -20.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("claw", CubeListBuilder.create()
                .texOffs(54, 98).addBox(-4.0F, -3.0F, -9.0F, 8.0F, 7.0F, 18.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_froth = root.addOrReplaceChild("froth", CubeListBuilder.create()
                .texOffs(106, 98).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_froth.addOrReplaceChild("fr_a", CubeListBuilder.create()
                .texOffs(154, 98).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F)
                .texOffs(228, 147).addBox(2.0F, -9.0F, 0.0F, 7.0F, 7.0F, 7.0F)
                .texOffs(132, 163).addBox(-9.0F, 1.0F, -3.0F, 7.0F, 7.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.6632F, 0.4189F, 0.3491F));
        PartDefinition p_reef = root.addOrReplaceChild("reef", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-11.0F, -9.0F, -11.0F, 22.0F, 18.0F, 22.0F)
                .texOffs(60, 163).addBox(-6.0F, -13.0F, -6.0F, 9.0F, 5.0F, 9.0F)
                .texOffs(202, 147).addBox(7.0F, -3.0F, -13.0F, 6.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_reef.addOrReplaceChild("rf_a", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-10.0F, -10.0F, -10.0F, 20.0F, 20.0F, 20.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5236F, 0.6981F, 0.2094F));
        root.addOrReplaceChild("mote", CubeListBuilder.create()
                .texOffs(224, 70).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_earth = root.addOrReplaceChild("earth", CubeListBuilder.create()
                .texOffs(120, 40).addBox(-8.0F, -6.0F, -8.0F, 16.0F, 12.0F, 16.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_earth.addOrReplaceChild("er_turn", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F)
                .texOffs(224, 163).addBox(4.0F, -9.0F, -4.0F, 6.0F, 6.0F, 7.0F), PartPose.offsetAndRotation(1.0F, -1.0F, 1.0F, 0.4189F, 0.6632F, 0.2793F));
        root.addOrReplaceChild("acid", CubeListBuilder.create()
                .texOffs(0, 147).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_shade = root.addOrReplaceChild("shade", CubeListBuilder.create()
                .texOffs(202, 125).addBox(-5.0F, -3.0F, -4.0F, 10.0F, 8.0F, 11.0F)
                .texOffs(214, 177).addBox(-3.5F, -2.0F, 7.0F, 7.0F, 6.0F, 6.0F)
                .texOffs(196, 201).addBox(-2.0F, -1.0F, 13.0F, 4.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_shade.addOrReplaceChild("sh_up", CubeListBuilder.create()
                .texOffs(160, 147).addBox(-5.5F, -1.0F, -9.0F, 11.0F, 5.0F, 10.0F)
                .texOffs(40, 201).addBox(-4.5F, -1.6F, -8.4F, 9.0F, 1.0F, 8.0F)
                .texOffs(252, 125).addBox(-4.6F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(250, 163).addBox(-1.9F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(250, 201).addBox(0.8F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(250, 218).addBox(3.5F, -4.0F, -9.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.06F))
                .texOffs(144, 225).addBox(3.8F, 0.4F, -5.4F, 2.0F, 2.0F, 3.0F)
                .texOffs(154, 225).addBox(-6.2F, 0.4F, -5.4F, 2.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 2.0F, -3.0F, -0.2793F, 0.0F, 0.0F));
        p_shade.addOrReplaceChild("sh_lo", CubeListBuilder.create()
                .texOffs(0, 177).addBox(-5.0F, -2.6F, -9.0F, 10.0F, 3.0F, 10.0F, new CubeDeformation(0.06F))
                .texOffs(108, 201).addBox(-4.0F, 0.2F, -8.4F, 8.0F, 1.0F, 8.0F)
                .texOffs(74, 231).addBox(-3.6F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(78, 231).addBox(-1.5F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(82, 231).addBox(0.6F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F)
                .texOffs(86, 231).addBox(2.7F, 0.0F, -8.8F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.0F, -3.0F, 0.4189F, 0.0F, 0.0F));
        p_shade.addOrReplaceChild("sh_fl", CubeListBuilder.create()
                .texOffs(30, 218).addBox(0.0F, -0.6F, -2.0F, 9.0F, 1.0F, 6.0F)
                .texOffs(228, 218).addBox(5.0F, -0.6F, 2.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(4.0F, 0.0F, 1.0F, 0.0F, -0.6632F, 0.2443F));
        p_shade.addOrReplaceChild("sh_fr", CubeListBuilder.create()
                .texOffs(60, 218).addBox(-9.0F, -0.6F, -2.0F, 9.0F, 1.0F, 6.0F)
                .texOffs(0, 225).addBox(-11.0F, -0.6F, 2.0F, 6.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-4.0F, 0.0F, 1.0F, 0.0F, 0.6632F, -0.2443F));
        p_shade.addOrReplaceChild("sh_top", CubeListBuilder.create()
                .texOffs(140, 177).addBox(-0.6F, 0.0F, -3.0F, 1.0F, 6.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 2.0F, 0.5236F, 0.0F, 0.0F));
        PartDefinition p_moonorb = root.addOrReplaceChild("moonorb", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_moonorb.addOrReplaceChild("mo_0", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_moonorb.addOrReplaceChild("mo_1", CubeListBuilder.create()
                .texOffs(112, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.3491F, 0.0F));
        p_moonorb.addOrReplaceChild("mo_2", CubeListBuilder.create()
                .texOffs(168, 70).addBox(-7.0F, -7.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3491F, 0.7854F, 0.5236F));
        PartDefinition p_slice = root.addOrReplaceChild("slice", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_slice.addOrReplaceChild("sl_0", CubeListBuilder.create()
                .texOffs(226, 225).addBox(-6.5F, -1.0F, -0.9F, 13.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-40.98F, 0.0F, 7.986F, 0.0F, 0.9076F, 0.0F));
        p_slice.addOrReplaceChild("sl_1", CubeListBuilder.create()
                .texOffs(32, 225).addBox(-6.5F, -1.0F, -1.8F, 13.0F, 2.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-32.72F, 0.0F, -0.4116F, 0.0F, 0.6807F, 0.0F));
        p_slice.addOrReplaceChild("sl_2", CubeListBuilder.create()
                .texOffs(184, 210).addBox(-6.5F, -1.0F, -2.7F, 13.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(-22.8F, 0.0F, -6.737F, 0.0F, 0.4538F, 0.0F));
        p_slice.addOrReplaceChild("sl_3", CubeListBuilder.create()
                .texOffs(204, 190).addBox(-6.5F, -1.0F, -3.6F, 13.0F, 2.0F, 7.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-11.7F, 0.0F, -10.67F, 0.0F, 0.2269F, 0.0F));
        p_slice.addOrReplaceChild("sl_4", CubeListBuilder.create()
                .texOffs(0, 190).addBox(-6.5F, -1.0F, -4.5F, 13.0F, 2.0F, 9.0F), PartPose.offset(0.0F, 0.0F, -12.0F));
        p_slice.addOrReplaceChild("sl_5", CubeListBuilder.create()
                .texOffs(0, 201).addBox(-6.5F, -1.0F, -3.6F, 13.0F, 2.0F, 7.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(11.7F, 0.0F, -10.67F, 0.0F, -0.2269F, 0.0F));
        p_slice.addOrReplaceChild("sl_6", CubeListBuilder.create()
                .texOffs(220, 210).addBox(-6.5F, -1.0F, -2.7F, 13.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(22.8F, 0.0F, -6.737F, 0.0F, -0.4538F, 0.0F));
        p_slice.addOrReplaceChild("sl_7", CubeListBuilder.create()
                .texOffs(64, 225).addBox(-6.5F, -1.0F, -1.8F, 13.0F, 2.0F, 3.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(32.72F, 0.0F, -0.4116F, 0.0F, -0.6807F, 0.0F));
        p_slice.addOrReplaceChild("sl_8", CubeListBuilder.create()
                .texOffs(44, 231).addBox(-6.5F, -1.0F, -0.9F, 13.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(40.98F, 0.0F, 7.986F, 0.0F, -0.9076F, 0.0F));
        PartDefinition p_crystal = root.addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(202, 98).addBox(-3.0F, -3.0F, -9.0F, 6.0F, 6.0F, 18.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_crystal.addOrReplaceChild("ct_b", CubeListBuilder.create()
                .texOffs(32, 147).addBox(-2.0F, -2.0F, -6.0F, 5.0F, 5.0F, 11.0F), PartPose.offsetAndRotation(2.0F, 1.0F, 0.0F, 0.0F, 0.2443F, 0.3491F));
        PartDefinition p_glaive = root.addOrReplaceChild("glaive", CubeListBuilder.create()
                .texOffs(136, 190).addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_glaive.addOrReplaceChild("gl_00", CubeListBuilder.create()
                .texOffs(96, 225).addBox(-4.6F, -1.2F, -1.6F, 9.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(4.017F, 0.0F, 12.36F, 0.0F, 0.3142F, 0.0F));
        p_glaive.addOrReplaceChild("gl_01", CubeListBuilder.create()
                .texOffs(90, 218).addBox(-4.6F, -1.2F, -2.5F, 9.0F, 2.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(10.24F, 0.0F, 8.004F, 0.0F, 0.9076F, 0.0F));
        p_glaive.addOrReplaceChild("gl_02", CubeListBuilder.create()
                .texOffs(100, 210).addBox(-4.6F, -1.2F, -3.4F, 9.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(12.97F, 0.0F, 0.9068F, 0.0F, 1.501F, 0.0F));
        p_glaive.addOrReplaceChild("gl_03", CubeListBuilder.create()
                .texOffs(68, 190).addBox(-4.6F, -1.2F, -4.3F, 9.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(11.26F, 0.0F, -6.5F, 0.0F, 2.094F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1800", CubeListBuilder.create()
                .texOffs(120, 225).addBox(-4.6F, -1.2F, -1.6F, 9.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(-4.017F, 0.0F, -12.36F, 0.0F, 3.456F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1801", CubeListBuilder.create()
                .texOffs(118, 218).addBox(-4.6F, -1.2F, -2.5F, 9.0F, 2.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-10.24F, 0.0F, -8.004F, 0.0F, 4.049F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1802", CubeListBuilder.create()
                .texOffs(130, 210).addBox(-4.6F, -1.2F, -3.4F, 9.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-12.97F, 0.0F, -0.9068F, 0.0F, 4.643F, 0.0F));
        p_glaive.addOrReplaceChild("gl_1803", CubeListBuilder.create()
                .texOffs(102, 190).addBox(-4.6F, -1.2F, -4.3F, 9.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(-11.26F, 0.0F, 6.5F, 0.0F, 5.236F, 0.0F));
        PartDefinition p_star = root.addOrReplaceChild("star", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_star.addOrReplaceChild("st_0", CubeListBuilder.create()
                .texOffs(240, 0).addBox(-1.8F, -10.0F, -1.4F, 3.0F, 20.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_star.addOrReplaceChild("st_1", CubeListBuilder.create()
                .texOffs(244, 125).addBox(-1.4F, -6.0F, -1.4F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_star.addOrReplaceChild("st_2", CubeListBuilder.create()
                .texOffs(244, 40).addBox(-1.8F, -10.0F, -1.4F, 3.0F, 20.0F, 2.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.571F));
        p_star.addOrReplaceChild("st_3", CubeListBuilder.create()
                .texOffs(216, 163).addBox(-1.4F, -6.0F, -1.4F, 2.0F, 12.0F, 2.0F, new CubeDeformation(0.18F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.356F));
        root.addOrReplaceChild("filing", CubeListBuilder.create()
                .texOffs(0, 98).addBox(-1.5F, -1.5F, -12.0F, 3.0F, 3.0F, 24.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("swell", CubeListBuilder.create()
                .texOffs(92, 125).addBox(-10.0F, -5.0F, -6.0F, 20.0F, 5.0F, 15.0F)
                .texOffs(0, 163).addBox(-10.0F, -9.0F, -6.0F, 20.0F, 4.0F, 10.0F)
                .texOffs(156, 177).addBox(-10.0F, -12.0F, -9.0F, 20.0F, 3.0F, 9.0F)
                .texOffs(0, 210).addBox(-10.0F, -13.6F, -9.6F, 20.0F, 2.0F, 6.0F, new CubeDeformation(0.06F))
                .texOffs(0, 231).addBox(-10.0F, -11.0F, -11.0F, 20.0F, 2.0F, 2.0F)
                .texOffs(180, 225).addBox(-10.0F, -1.6F, -9.0F, 20.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("egg", CubeListBuilder.create()
                .texOffs(184, 40).addBox(-7.0F, -6.0F, -16.0F, 14.0F, 12.0F, 16.0F)
                .texOffs(160, 190).addBox(-5.0F, -4.0F, -18.0F, 10.0F, 8.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_prism = root.addOrReplaceChild("prism", CubeListBuilder.create()
                .texOffs(60, 40).addBox(-4.0F, -4.0F, -22.0F, 8.0F, 8.0F, 22.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_prism.addOrReplaceChild("pr_a", CubeListBuilder.create()
                .texOffs(114, 177).addBox(-2.8F, -2.8F, -8.0F, 5.0F, 5.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -22.0F, 0.0F, 0.0F, 0.7854F));
        p_prism.addOrReplaceChild("pr_0", CubeListBuilder.create()
                .texOffs(64, 147).addBox(-2.4F, -2.4F, -11.0F, 4.0F, 4.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 1.0F, -0.4887F, 0.0F, 0.0F));
        p_prism.addOrReplaceChild("pr_1", CubeListBuilder.create()
                .texOffs(96, 147).addBox(-2.4F, -2.4F, -11.0F, 4.0F, 4.0F, 12.0F), PartPose.offsetAndRotation(3.464F, -2.0F, 1.0F, 0.2443F, 0.4232F, 2.094F));
        p_prism.addOrReplaceChild("pr_2", CubeListBuilder.create()
                .texOffs(128, 147).addBox(-2.4F, -2.4F, -11.0F, 4.0F, 4.0F, 12.0F), PartPose.offsetAndRotation(-3.464F, -2.0F, 1.0F, 0.2443F, -0.4232F, 4.189F));
        PartDefinition p_fallen = root.addOrReplaceChild("fallen", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_fallen.addOrReplaceChild("fs_0", CubeListBuilder.create()
                .texOffs(0, 125).addBox(-1.8F, -1.4F, -10.0F, 3.0F, 2.0F, 20.0F), PartPose.offset(0.0F, 0.0F, -9.0F));
        p_fallen.addOrReplaceChild("fs_1", CubeListBuilder.create()
                .texOffs(160, 163).addBox(-1.4F, -1.4F, -6.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(0.06F)), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 0.7854F, 0.0F));
        p_fallen.addOrReplaceChild("fs_2", CubeListBuilder.create()
                .texOffs(46, 125).addBox(-1.8F, -1.4F, -10.0F, 3.0F, 2.0F, 20.0F, new CubeDeformation(0.12F)), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 1.571F, 0.0F));
        p_fallen.addOrReplaceChild("fs_3", CubeListBuilder.create()
                .texOffs(188, 163).addBox(-1.4F, -1.4F, -6.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(0.18F)), PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.0F, 2.356F, 0.0F));
        root.addOrReplaceChild("crablet", CubeListBuilder.create()
                .texOffs(78, 177).addBox(-5.0F, -7.0F, -4.0F, 10.0F, 5.0F, 8.0F)
                .texOffs(164, 225).addBox(-3.0F, -9.0F, -4.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.06F))
                .texOffs(172, 225).addBox(1.0F, -9.0F, -4.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.06F))
                .texOffs(214, 201).addBox(-8.0F, -6.0F, -8.0F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.06F))
                .texOffs(232, 201).addBox(4.0F, -6.0F, -8.0F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("crablet_limb", CubeListBuilder.create()
                .texOffs(200, 218).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("newt", CubeListBuilder.create()
                .texOffs(96, 163).addBox(-4.0F, -5.0F, -4.0F, 8.0F, 4.0F, 10.0F)
                .texOffs(140, 201).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 1.0F, 8.0F)
                .texOffs(44, 190).addBox(-1.0F, -6.6F, -4.0F, 2.0F, 1.0F, 10.0F)
                .texOffs(168, 201).addBox(-3.0F, -1.4F, -3.0F, 6.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_newt_head = root.addOrReplaceChild("newt_head", CubeListBuilder.create()
                .texOffs(40, 177).addBox(-5.0F, -4.0F, -8.0F, 10.0F, 4.0F, 9.0F)
                .texOffs(146, 218).addBox(-4.0F, -5.0F, -6.0F, 8.0F, 1.0F, 6.0F)
                .texOffs(198, 231).addBox(-4.0F, -0.2F, -7.6F, 8.0F, 1.0F, 1.0F)
                .texOffs(244, 190).addBox(4.2F, -6.0F, -5.0F, 2.0F, 3.0F, 3.0F)
                .texOffs(250, 0).addBox(4.6F, -6.6F, -5.4F, 1.0F, 2.0F, 2.0F)
                .texOffs(22, 225).addBox(-6.2F, -6.0F, -5.0F, 2.0F, 3.0F, 3.0F)
                .texOffs(250, 98).addBox(-5.6F, -6.6F, -5.4F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_newt_head.addOrReplaceChild("ng_l0", CubeListBuilder.create()
                .texOffs(90, 231).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -3.0F, 0.0F, 0.0F, -0.4887F, -0.5934F));
        p_newt_head.addOrReplaceChild("ng_l1", CubeListBuilder.create()
                .texOffs(106, 231).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -2.0F, 0.0F, 0.0F, -0.4887F, -0.06981F));
        p_newt_head.addOrReplaceChild("ng_l2", CubeListBuilder.create()
                .texOffs(122, 231).addBox(0.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(5.0F, -1.0F, 0.0F, 0.0F, -0.4887F, 0.4538F));
        p_newt_head.addOrReplaceChild("ng_r0", CubeListBuilder.create()
                .texOffs(138, 231).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -3.0F, 0.0F, 0.0F, 0.4887F, 0.5934F));
        p_newt_head.addOrReplaceChild("ng_r1", CubeListBuilder.create()
                .texOffs(154, 231).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -2.0F, 0.0F, 0.0F, 0.4887F, 0.06981F));
        p_newt_head.addOrReplaceChild("ng_r2", CubeListBuilder.create()
                .texOffs(170, 231).addBox(-6.0F, -0.5F, -0.5F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-5.0F, -1.0F, 0.0F, 0.0F, 0.4887F, -0.4538F));
        root.addOrReplaceChild("newt_jaw", CubeListBuilder.create()
                .texOffs(74, 201).addBox(-4.4F, 0.0F, -7.4F, 9.0F, 1.0F, 8.0F)
                .texOffs(174, 218).addBox(-3.4F, -0.6F, -6.6F, 7.0F, 1.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("newt_tail", CubeListBuilder.create()
                .texOffs(184, 190).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 6.0F)
                .texOffs(240, 177).addBox(-0.5F, -4.0F, -5.0F, 1.0F, 3.0F, 6.0F, new CubeDeformation(0.06F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("newt_limb", CubeListBuilder.create()
                .texOffs(214, 218).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(186, 231).addBox(-2.0F, -1.5F, -5.4F, 4.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
