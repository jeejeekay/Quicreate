package IGoByJake.quicreate.boss.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Written by tools/make_models.py; change the model there, not here. */
public final class DredgeTailGeometry {
    private DredgeTailGeometry() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -6.0F, -10.0F, 12.0F, 12.0F, 10.0F)
                .texOffs(88, 0).addBox(-4.5F, -4.5F, 0.0F, 9.0F, 9.0F, 9.0F)
                .texOffs(34, 40).addBox(-5.0F, -5.0F, -12.0F, 10.0F, 10.0F, 3.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p_tail.addOrReplaceChild("barrel", CubeListBuilder.create()
                .texOffs(44, 0).addBox(-6.0F, -6.0F, -9.85F, 12.0F, 12.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_tail.addOrReplaceChild("mid", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-4.5F, -4.5F, 0.15F, 9.0F, 9.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        p_tail.addOrReplaceChild("seam", CubeListBuilder.create()
                .texOffs(60, 40).addBox(-5.0F, -5.0F, -11.85F, 10.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p_hook_arm0 = p_tail.addOrReplaceChild("hook_arm0", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p_hook0 = p_hook_arm0.addOrReplaceChild("hook0", CubeListBuilder.create()
                .texOffs(36, 22).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 13.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 7.0F, -0.5934F, 0.0F, 0.0F));
        p_hook0.addOrReplaceChild("hook_tip0", CubeListBuilder.create()
                .texOffs(104, 22).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, -1.082F, 0.0F, 0.0F));
        PartDefinition p_hook_arm1 = p_tail.addOrReplaceChild("hook_arm1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 2.094F));
        PartDefinition p_hook1 = p_hook_arm1.addOrReplaceChild("hook1", CubeListBuilder.create()
                .texOffs(70, 22).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 13.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 7.0F, -0.5934F, 0.0F, 0.0F));
        p_hook1.addOrReplaceChild("hook_tip1", CubeListBuilder.create()
                .texOffs(86, 40).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, -1.082F, 0.0F, 0.0F));
        PartDefinition p_hook_arm2 = p_tail.addOrReplaceChild("hook_arm2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 4.189F));
        PartDefinition p_hook2 = p_hook_arm2.addOrReplaceChild("hook2", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 13.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 7.0F, -0.5934F, 0.0F, 0.0F));
        p_hook2.addOrReplaceChild("hook_tip2", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, -1.082F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
