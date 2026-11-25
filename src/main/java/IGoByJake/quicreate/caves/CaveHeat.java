package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import com.simibubi.create.api.boiler.BoilerHeater;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Fuel-free cave heat for Create boilers. Primal magma is a passive heater (a block tag, data only);
 * a Volcanic Core heats like a superheated blaze burner. Loaded only with Create and Alex's Caves present.
 */
final class CaveHeat {

    /** Heat level of a Volcanic Core under a boiler: 2 = superheated blaze burner. Placeholder for balance. */
    static final float VOLCANIC_CORE_HEAT = 2.0F;

    private CaveHeat() {
    }

    static void register() {
        ResourceLocation id = new ResourceLocation("alexscaves", "volcanic_core");
        if (!ForgeRegistries.BLOCKS.containsKey(id)) return;
        Block core = ForgeRegistries.BLOCKS.getValue(id);
        BoilerHeater.REGISTRY.register(core, (level, pos, state) -> VOLCANIC_CORE_HEAT);
        Quicreate.LOGGER.info("Quicreate: Volcanic Core registered as a boiler heater");
    }
}
