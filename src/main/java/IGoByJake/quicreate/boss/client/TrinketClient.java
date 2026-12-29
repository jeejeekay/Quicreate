package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.item.ChakramItem;
import IGoByJake.quicreate.boss.trinket.Glide;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The wearer's own side of the trinkets, and how the chakram looks in the hand. */
public final class TrinketClient {
    private TrinketClient() {
    }

    @Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            for (var blade : ChakramRenderer.BLADES) event.register(blade);
            event.register(ChakramInHand.HELD);
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(Bosses.MOON_CHAKRAM.get(), Bosses.id("out"), (stack, level, who, seed) -> ChakramItem.out(stack) ? 1 : 0);
                ItemProperties.register(Bosses.ECHO_BOW.get(), new net.minecraft.resources.ResourceLocation("pull"), (stack, level, who, seed) -> who == null || who.getUseItem() != stack ? 0 : (stack.getUseDuration() - who.getUseItemRemainingTicks()) / 20F);
                ItemProperties.register(Bosses.ECHO_BOW.get(), new net.minecraft.resources.ResourceLocation("pulling"), (stack, level, who, seed) -> who != null && who.isUsingItem() && who.getUseItem() == stack ? 1 : 0);
                if (ModList.get().isLoaded("curios")) CrescentFin.register();
            });
        }
    }

    @Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
    public static final class Wings {
        private static boolean jumped, stood = true;

        private Wings() {
        }

        /** A jump in the air, not the one off the ground, opens the wings: the same moment at which an elytra opens. */
        /** For the chakram: in whose hand it is being drawn, and since when. */
        @SubscribeEvent
        public static void hand(net.minecraftforge.client.event.RenderHandEvent event) {
            ChakramInHand.hand(event);
        }

        @SubscribeEvent
        public static void before(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> event) {
            ChakramInHand.body(event.getEntity());
        }

        @SubscribeEvent
        public static void after(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> event) {
            ChakramInHand.body(null);
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) ChakramInHand.tick(Minecraft.getInstance());
            LocalPlayer p = Minecraft.getInstance().player;
            if (event.phase != TickEvent.Phase.END || p == null) return;
            boolean jumps = p.input != null && p.input.jumping;
            if (jumps && !jumped && !stood && Glide.opens(p)) Glide.ask(p);
            jumped = jumps;
            stood = p.onGround();
        }
    }
}
