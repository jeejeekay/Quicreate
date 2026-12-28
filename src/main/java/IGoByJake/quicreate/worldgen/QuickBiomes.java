package IGoByJake.quicreate.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Function;

/**
 * The same biome for a block as the game finds, sooner. The rules for a planet's ground ask for the biome of every block of it (Citadel puts those
 * of Alex's Caves' six biomes before all others, everywhere), and the game weighs eight cells of 4x4x4 against each other each time. Here
 * the eight are looked at once for all 64 blocks that lie between them: where they agree, that is the answer. Only on the edge of a biome is
 * the game asked. For one chunk, on one thread.
 */
public final class QuickBiomes implements Function<BlockPos, Holder<Biome>> {
    private static final Object MIXED = new Object();

    /** Gives the biome of one 4x4x4 cell. */
    public interface Cells {
        Holder<Biome> at(int x, int y, int z);
    }

    /** How many chunks have used it; for the tests. */
    public static volatile int chunks;

    private final Function<BlockPos, Holder<Biome>> game;
    private final Cells cells;
    private final int x0, z0, y0;
    private final Object[] known;

    public QuickBiomes(Function<BlockPos, Holder<Biome>> game, Cells cells, int minX, int minZ, int minY, int height) {
        chunks++;
        this.game = game;
        this.cells = cells;
        x0 = minX - 2 >> 2;
        z0 = minZ - 2 >> 2;
        y0 = minY - 2 >> 2;
        known = new Object[5 * 5 * ((height >> 2) + 3)];
    }

    @Override
    @SuppressWarnings("unchecked")
    public Holder<Biome> apply(BlockPos p) {
        int x = (p.getX() - 2 >> 2) - x0, y = (p.getY() - 2 >> 2) - y0, z = (p.getZ() - 2 >> 2) - z0, i = (y * 5 + z) * 5 + x;
        if (x < 0 || x > 4 || z < 0 || z > 4 || i < 0 || i >= known.length) return game.apply(p);
        Object b = known[i];
        if (b == null) known[i] = b = agree(x + x0, y + y0, z + z0);
        return b == MIXED ? game.apply(p) : (Holder<Biome>) b;
    }

    private Object agree(int x, int y, int z) {
        Holder<Biome> one = cells.at(x, y, z);
        for (int k = 1; k < 8; k++) if (cells.at(x + (k & 1), y + (k >> 1 & 1), z + (k >> 2)) != one) return MIXED;
        return one;
    }
}
