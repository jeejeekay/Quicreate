package IGoByJake.quicreate.caves;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Reads and writes blocks straight into a chunk's sections during generation, the way terrain itself is made,
 * instead of placing them one at a time through the world (which updates light and heightmaps per block). Call
 * {@link #finish()} after writing so the heightmaps match the new ground. Local x/z (0-15), world y.
 */
final class ChunkWriter {

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final ChunkAccess chunk;
    private final int minY, maxY;
    private int lastIndex = Integer.MIN_VALUE;
    private LevelChunkSection last;
    private boolean changed;

    ChunkWriter(ChunkAccess chunk) {
        this.chunk = chunk;
        this.minY = chunk.getMinBuildHeight();
        this.maxY = chunk.getMaxBuildHeight() - 1;
    }

    int minY() {
        return minY;
    }

    int maxY() {
        return maxY;
    }

    LevelChunkSection section(int y) {
        int i = chunk.getSectionIndex(y);
        if (i != lastIndex) {
            lastIndex = i;
            last = chunk.getSection(i);
        }
        return last;
    }

    BlockState get(int lx, int y, int lz) {
        if (y < minY || y > maxY) return AIR;
        return section(y).getBlockState(lx, y & 15, lz);
    }

    void set(int lx, int y, int lz, BlockState state) {
        if (y < minY || y > maxY) return;
        section(y).setBlockState(lx, y & 15, lz, state);
        changed = true;
    }

    boolean changed() {
        return changed;
    }

    /** Recompute the heightmaps the chunk keeps, so later features see the new ground. */
    void finish() {
        if (!changed) return;
        Heightmap.primeHeightmaps(chunk, chunk.getStatus().heightmapsAfter());
        chunk.setUnsaved(true);
    }
}
