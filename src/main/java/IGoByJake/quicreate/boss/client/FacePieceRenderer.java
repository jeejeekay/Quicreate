package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.fossil.FacePiece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A shard of the great face: turning over in the air. */
public class FacePieceRenderer extends EntityRenderer<FacePiece> {
    private static final ResourceLocation SKIN = LooseRenderer.texture("face_pieces");
    private final ModelPart root;

    public FacePieceRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = context.bakeLayer(ClientSetup.FACE_PIECE);
        shadowRadius = 0.7F;
    }

    @Override
    public ResourceLocation getTextureLocation(FacePiece e) {
        return SKIN;
    }

    @Override
    public void render(FacePiece e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - e.getYRot()));
        pose.translate(0, 1, 0);
        pose.mulPose(Axis.XP.rotation(Mth.lerp(partial, e.spinO, e.spin)));
        pose.translate(0, -1, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(e.kind() * 37 % 16 - 8));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5F, 0);
        root.getChild("piece" + e.kind()).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
