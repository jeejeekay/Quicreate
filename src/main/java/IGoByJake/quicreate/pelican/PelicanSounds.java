package IGoByJake.quicreate.pelican;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * quicreate:entity.pelican.call: the pelican's call when it drops a gift. sounds.json points it at a low,
 * slowed parrot call for now; drop a real recording in at assets/quicreate/sounds/pelican/call.ogg and point
 * sounds.json at it to replace it.
 */
public final class PelicanSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Quicreate.MODID);
    public static final RegistryObject<SoundEvent> CALL = SOUNDS.register("entity.pelican.call",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Quicreate.MODID, "entity.pelican.call")));

    private PelicanSounds() {
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
