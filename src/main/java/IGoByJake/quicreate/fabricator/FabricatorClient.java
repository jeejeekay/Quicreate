package IGoByJake.quicreate.fabricator;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client side of the Circuit Fabricator: its screen, renderer, and new recipes from a server. */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FabricatorClient {

    private FabricatorClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(FabricatorContent.FABRICATOR_MENU.get(), CircuitFabricatorScreen::new));
        MinecraftForge.EVENT_BUS.addListener((RecipesUpdatedEvent e) -> FabricatorPlan.invalidate());
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(FabricatorContent.FABRICATOR_BE.get(), CircuitFabricatorRenderer::new);
    }
}
