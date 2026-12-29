package IGoByJake.quicreate.client;

import IGoByJake.quicreate.ModRegistry;
import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.QuicreateContent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class QuicreateClient {

    private QuicreateClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(QuicreateContent.SWORD_BEAM.get(), SwordBeamRenderer::new);
        // The lava bobber is a FishingHook, so vanilla's bobber-and-line renderer draws it.
        // Field Guide build previews: draws blocks Create animates (e.g. the generator coil) from their item model.
        event.registerBlockEntityRenderer(QuicreateContent.PREVIEW_ITEM_BE.get(), PreviewItemRenderer::new);
    }


    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(IGoByJake.quicreate.satchel.SatchelContent.HIDE_SATCHEL_MENU.get(), HideSatchelScreen::new);
            // Void Satchel: frequency row + the Void Chest network's 27 slots.
            net.minecraft.client.gui.screens.MenuScreens.register(IGoByJake.quicreate.satchel.SatchelContent.VOID_SATCHEL_MENU.get(), VoidSatchelScreen::new);
            // Old-combat sword block: while the gilded sword is raised, its model turns the blade sideways.
            ItemProperties.register(ModRegistry.ANCIENT_GILDED_SWORD.get(), new ResourceLocation(Quicreate.MODID, "blocking"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }
}
