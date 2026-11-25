package IGoByJake.quicreate.teleport;

import IGoByJake.quicreate.Quicreate;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client registration for the Teleporter Node (only when it exists, i.e. Create Utilities is installed). */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TeleportClient {

    private TeleportClient() {
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (TeleportContent.NODE_BE != null) TeleporterNodeRenderer.register(event);
    }
}
