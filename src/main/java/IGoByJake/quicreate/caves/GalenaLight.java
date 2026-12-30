package IGoByJake.quicreate.caves;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * The energized galena of Alex's Caves lights up the magnetic caves: a little brighter than that mod has it. A block's light is a number kept in each of its states; it is changed there once, while the game starts.
 */
public final class GalenaLight {
    /** So much more than it has of its own. */
    private static final int MORE = 2;

    private GalenaLight() {
    }

    public static void brightens() {
        Field light = null;
        for (Field f : BlockBehaviour.BlockStateBase.class.getDeclaredFields()) if (f.getType() == int.class && !Modifier.isStatic(f.getModifiers())) {
            if (light != null) return;                             // not the game this was written for
            light = f;
        }
        if (light == null) return;
        try {
            light.setAccessible(true);
            for (String kind : new String[]{"neutral", "scarlet", "azure"}) {
                Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("alexscaves", "energized_galena_" + kind));
                if (b == null || b == net.minecraft.world.level.block.Blocks.AIR) continue;
                for (BlockState s : b.getStateDefinition().getPossibleStates()) light.setInt(s, Math.min(15, light.getInt(s) + MORE));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            IGoByJake.quicreate.Quicreate.LOGGER.warn("Quicreate: energized galena keeps its own light: {}", e.toString());
        }
    }
}
