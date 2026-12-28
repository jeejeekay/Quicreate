package IGoByJake.quicreate.worldgen;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Whether there is a cave here, before the land has been made. The game's own way sets up a whole machine for every column asked for, most of
 * the time of a search. The land is worked out only at every fourth block along and every eighth up, and evenly between those, so here the
 * formula is asked at just these points, each once. For columns whose x and z can be divided by four. For one search, on one thread.
 */
public final class Hollows {
    private final DensityFunction land;
    private final int low, high, cell, sea;
    private final Long2DoubleOpenHashMap known = new Long2DoubleOpenHashMap();

    private Hollows(NoiseGeneratorSettings s, RandomState random) {
        land = random.router().finalDensity();
        low = s.noiseSettings().minY();
        high = low + s.noiseSettings().height();
        cell = s.noiseSettings().getCellHeight();
        sea = s.defaultFluid().isAir() ? Integer.MIN_VALUE : s.seaLevel();
        known.defaultReturnValue(Double.NaN);
    }

    /** null for a world that is not made of noise. */
    public static Hollows of(ChunkGenerator generator, RandomState random) {
        return generator instanceof NoiseBasedChunkGenerator n ? new Hollows(n.generatorSettings().value(), random) : null;
    }

    public boolean air(int x, int y, int z) {
        if (y < low || y >= high) return true;
        int under = low + Math.floorDiv(y - low, cell) * cell;
        double a = at(x, under, z), b = y == under ? 0 : at(x, under + cell, z);
        return Mth.lerp((y - under) / (double) cell, a, b) <= 0 && y >= sea;
    }

    private double at(int x, int y, int z) {
        long k = BlockPos.asLong(x, y, z);
        double d = known.get(k);
        if (Double.isNaN(d)) known.put(k, d = land.compute(new DensityFunction.SinglePointContext(x, y, z)));
        return d;
    }
}
