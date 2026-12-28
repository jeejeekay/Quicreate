package IGoByJake.quicreate.caves;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * The energized galena of Alex's Caves lights up the magnetic caves: brighter than that mod has it, so that nothing else has to be put there
 * to see by. A block's light is a number kept in each of its states; it is changed there once, while the game starts.
 */
public final class GalenaLight {
    private static final int LIGHT = 12;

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
                for (BlockState s : b.getStateDefinition().getPossibleStates()) if (light.getInt(s) < LIGHT) light.setInt(s, LIGHT);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            IGoByJake.quicreate.Quicreate.LOGGER.warn("Quicreate: energized galena keeps its own light: {}", e.toString());
        }
    }
}
