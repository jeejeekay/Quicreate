package IGoByJake.quicreate.worldgen;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How high the land is before anything has been put on it. Asking for that is slow, because the game works out the whole column of the world
 * for it, up to the sky: here only the part any land reaches into is looked at, and what has been asked once is remembered.
 */
public final class Land {
    /** No planet's land is higher, nor its surface lower. */
    public static final int LOW = -32, HIGH = 144;
    private static final int MOST = 60000;
    private static final Map<RandomState, Map<Long, Integer>> KNOWN = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    private Land() {
    }

    /** The first free block over the land here. */
    public static int top(ChunkGenerator generator, int x, int z, LevelHeightAccessor world, RandomState random) {
        Map<Long, Integer> known = KNOWN.computeIfAbsent(random, k -> new ConcurrentHashMap<>());
        long at = ChunkPos.asLong(x, z);
        Integer h = known.get(at);
        if (h != null) return h;
        int low = Math.max(LOW, world.getMinBuildHeight()), high = Math.min(HIGH, world.getMaxBuildHeight());
        h = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, LevelHeightAccessor.create(low, high - low), random);
        if (h <= low) h = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, world, random);
        if (known.size() > MOST) known.clear();
        known.put(at, h);
        return h;
    }
}
