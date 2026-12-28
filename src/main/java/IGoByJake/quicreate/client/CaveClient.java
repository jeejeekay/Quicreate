package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.CaveContent;
import IGoByJake.quicreate.caves.NeodymiumContent;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client side of the Alex's Caves planet tech: the Echo Relay's frequency slots (Create's smart block
 * entity renderer draws them) and the Neodymium Generator Coil's spinning model.
 */
public final class CaveClient {

    /** The coil body, drawn turning by Flywheel; created before models load. */
    private static PartialModel coil;

    private CaveClient() {
    }

    /** Called from the mod constructor on the client only. */
    public static void init(IEventBus modBus) {
        if (NeodymiumContent.COIL != null) {
            coil = PartialModel.of(new ResourceLocation(Quicreate.MODID, "block/neodymium_generator_coil/block"));
        }
        modBus.addListener(CaveClient::renderers);
        modBus.addListener(CaveClient::particles);
        modBus.addListener(CaveClient::setup);
    }


    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CaveContent.ECHO_RELAY_BE.get(), SmartBlockEntityRenderer::new);
        event.registerEntityRenderer(CaveContent.SANDSTORM.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        if (NeodymiumContent.COIL_BE != null) {
            event.registerBlockEntityRenderer(NeodymiumContent.COIL_BE.get(), KineticBlockEntityRenderer::new);
        }
    }

    private static void particles(net.minecraftforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CaveContent.SAND_PUFF.get(), sprites -> new SandParticle.Provider(sprites, SandParticle.Kind.PUFF));
        event.registerSpriteSet(CaveContent.SAND_BILLOW.get(), sprites -> new SandParticle.Provider(sprites, SandParticle.Kind.BILLOW));
        event.registerSpriteSet(CaveContent.SAND_GRIT.get(), sprites -> new SandParticle.Provider(sprites, SandParticle.Kind.GRIT));
        event.registerSpriteSet(CaveContent.SAND_GUST.get(), sprites -> new SandParticle.Provider(sprites, SandParticle.Kind.GUST));
        event.registerSpriteSet(CaveContent.SAND_CORE_FLAME.get(), net.minecraft.client.particle.FlameParticle.Provider::new);
    }

    private static void setup(FMLClientSetupEvent event) {
        IGoByJake.quicreate.caves.SandstormEntity.seesCore =
                () -> IGoByJake.quicreate.caves.SandstormTrinkets.seesCore(net.minecraft.client.Minecraft.getInstance().player);
        if (NeodymiumContent.COIL_BE == null || coil == null) return;
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(NeodymiumContent.COIL_BE.get())
                .factory(SingleAxisRotatingVisual.of(coil))
                .skipVanillaRender(be -> true)
                .apply());
    }
}
