package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.entity.GroundSpike;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Whatever breaks out of the ground, one model for each kind. */
public class SpikeRenderer extends EntityRenderer<GroundSpike> {
    private static final ResourceLocation[] SKIN = {LooseRenderer.texture("sculk_spur"), LooseRenderer.texture("rib_spike")};
    private static final ResourceLocation[] GLOW = {LooseRenderer.texture("sculk_spur_glow"), null};
    private final ModelPart[] root;

    public SpikeRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = new ModelPart[]{context.bakeLayer(ClientSetup.SCULK_SPUR), context.bakeLayer(ClientSetup.RIB_SPIKE)};
    }

    @Override
    public ResourceLocation getTextureLocation(GroundSpike e) {
        return SKIN[e.kind()];
    }

    @Override
    public void render(GroundSpike e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float out = e.out(partial), size = e.size();
        if (e.warns(partial) < 1) Warning.draw(e, e.getPosition(partial), net.minecraft.core.Direction.UP, 0.5 * Math.max(1, size), e.warns(partial), e.tickCount, pose, buffers);
        if (out <= 0) return;
        pose.pushPose();
        pose.translate(0, (out - 1) * 1.75F * size, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot() + (e.getId() * 37 % 40 - 20)));
        pose.scale(-size, -size, size);
        pose.translate(0, -1.5F, 0);
        root[e.kind()].render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN[e.kind()])), light, OverlayTexture.NO_OVERLAY);
        if (GLOW[e.kind()] != null) root[e.kind()].render(pose, buffers.getBuffer(RenderType.eyes(GLOW[e.kind()])), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
