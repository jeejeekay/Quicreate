package IGoByJake.quicreate.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import me.duquee.createutilities.voidlink.VoidLinkRenderer;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * Draws the node's void pad (the End-portal starfield Create Utilities uses for its void blocks) in the top
 * recess, and the frequency items and owner head on its link slots (Create Utilities' own renderer).
 */
public class TeleporterNodeRenderer extends SafeBlockEntityRenderer<TeleporterNodeBlockEntity> {

    /** The recess in the model: x/z 3..13, floor at y 13 (sixteenths). */
    private static final float MIN = 3 / 16F, MAX = 13 / 16F, Y = 13.02F / 16F;

    private final SkullModelBase skull;

    public TeleporterNodeRenderer(BlockEntityRendererProvider.Context context) {
        skull = new SkullModel(context.bakeLayer(ModelLayers.PLAYER_HEAD));
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TeleportContent.NODE_BE.get(), TeleporterNodeRenderer::new);
    }

    @Override
    protected void renderSafe(TeleporterNodeBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        VoidLinkRenderer.renderOnTileEntity(be, partialTicks, ms, buffer, light, overlay, skull);
        Matrix4f m = ms.last().pose();
        VertexConsumer vc = buffer.getBuffer(RenderType.endPortal());
        vc.vertex(m, MIN, Y, MAX).endVertex();
        vc.vertex(m, MAX, Y, MAX).endVertex();
        vc.vertex(m, MAX, Y, MIN).endVertex();
        vc.vertex(m, MIN, Y, MIN).endVertex();
    }
}
