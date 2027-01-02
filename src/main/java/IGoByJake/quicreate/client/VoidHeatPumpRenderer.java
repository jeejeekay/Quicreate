package IGoByJake.quicreate.client;

import IGoByJake.quicreate.heat.HeatContent;
import IGoByJake.quicreate.heat.VoidHeatPumpBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import me.duquee.createutilities.voidlink.VoidLinkRenderer;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** The two frequency items and the owner's head on a Void Heat Pump, drawn by Create Utilities. */
public class VoidHeatPumpRenderer extends SafeBlockEntityRenderer<VoidHeatPumpBlockEntity> {
    private final SkullModelBase skull;

    public VoidHeatPumpRenderer(BlockEntityRendererProvider.Context context) {
        skull = new SkullModel(context.bakeLayer(ModelLayers.PLAYER_HEAD));
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(HeatContent.PUMP_BE.get(), VoidHeatPumpRenderer::new));
    }

    @Override
    protected void renderSafe(VoidHeatPumpBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        VoidLinkRenderer.renderOnTileEntity(be, partial, pose, buffers, light, overlay, skull);
    }
}
