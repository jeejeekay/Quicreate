package IGoByJake.quicreate.worldgen;

import net.minecraft.core.SectionPos;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;
import java.util.function.Predicate;

/**
 * The game finds how high each column of a new chunk is by looking at every block from the top down. Over a skyblock's sea there is no ground to
 * meet, so it looked at all of the water down to the bottom of the world, 256 times over. Here a part of the chunk that holds nothing of the
 * kind looked for is passed over in one go. The heights are the same.
 */
public final class QuickHeights {
    private QuickHeights() {
    }

    /** @return false if it has not been done, and the game has to do it */
    public static boolean prime(ChunkAccess chunk, Set<Heightmap.Types> types) {
        int low = chunk.getMinBuildHeight();
        LevelChunkSection[] parts = chunk.getSections();
        for (Heightmap.Types type : types) {
            Heightmap map = chunk.getOrCreateHeightmapUnprimed(type);
            long[] raw = map.getRawData();
            int bits = net.minecraft.util.Mth.ceillog2(chunk.getHeight() + 1);
            if (raw.length != net.minecraft.util.Mth.positiveCeilDiv(256, 64 / bits)) return false;
            SimpleBitStorage heights = new SimpleBitStorage(bits, 256, raw.clone());
            Predicate<BlockState> counts = type.isOpaque();
            boolean[] found = new boolean[256];
            int left = 256;
            for (int i = parts.length - 1; i >= 0 && left > 0; i--) {
                LevelChunkSection part = parts[i];
                if (part.hasOnlyAir() || !part.maybeHas(counts)) continue;
                int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i)) - low;
                for (int y = 15; y >= 0 && left > 0; y--) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    int at = x + z * 16;
                    if (found[at] || !counts.test(part.getBlockState(x, y, z))) continue;
                    found[at] = true;
                    left--;
                    heights.set(at, y0 + y + 1);
                }
            }
            map.setRawData(chunk, type, heights.getRaw());
        }
        return true;
    }
}
