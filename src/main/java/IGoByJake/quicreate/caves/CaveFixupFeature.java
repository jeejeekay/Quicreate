package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * A once-per-chunk tidy-up for Alex's Caves biomes on the planets, run after everything else has generated
 * (placed with no placement modifiers, so it runs once in every chunk that holds the biome).
 * It swaps listed blocks (grass and dirt for mud, dirt for planet stone, a log for another; a log keeps its axis) and seals pools of a fluid that were left hanging
 * over open cave. It only reads the one chunk, from the bottom of the world up to max_y.
 */
public class CaveFixupFeature extends Feature<CaveFixupConfiguration> {

    private static final Direction[] SEAL_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    public CaveFixupFeature(Codec<CaveFixupConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<CaveFixupConfiguration> ctx) {
        CaveFixupConfiguration cfg = ctx.config();
        WorldGenLevel level = ctx.level();
        ChunkAccess chunk = level.getChunk(ctx.origin());
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        int minY = level.getMinBuildHeight(), maxY = Math.min(cfg.maxY(), level.getMaxBuildHeight() - 1);
        Block fluid = cfg.sealFluid().orElse(null);
        BlockState seal = cfg.sealWith().orElse(null);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        boolean changed = false;
        // Most sections hold none of the blocks we look for: the section's palette says so without reading
        // every block, so those are skipped whole.
        java.util.function.Predicate<BlockState> wanted = st -> (fluid != null && seal != null && st.is(fluid))
                || cfg.replace().stream().anyMatch(sw -> st.is(sw.from()));
        int[] tops = new int[256];
        int highest = minY;
        for (int i = 0; i < 256; i++) {
            tops[i] = cfg.toSurface() ? chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, i >> 4, i & 15) : maxY;
            highest = Math.max(highest, tops[i]);
        }
        LevelChunkSection[] sections = chunk.getSections();
        for (int si = 0; si < sections.length; si++) {
            LevelChunkSection section = sections[si];
            int sy = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(si));
            if (sy > highest || sy + 15 < minY) continue;
            if (section.hasOnlyAir() || !section.maybeHas(wanted)) continue;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    int top = Math.min(tops[(x << 4) | z], sy + 15);
                    for (int y = Math.max(sy, minY); y <= top; y++) {
                        BlockState s = section.getBlockState(x, y - sy, z);
                        if (s.isAir()) continue;
                        p.set(x0 + x, y, z0 + z);
                        for (CaveFixupConfiguration.Swap swap : cfg.replace()) {
                            if (s.is(swap.from())) {
                                level.setBlock(p, keepShape(s, swap.to()), 2);
                                changed = true;
                                break;
                            }
                        }
                        if (fluid != null && seal != null && s.is(fluid)) {
                            for (Direction d : SEAL_SIDES) {
                                n.setWithOffset(p, d);
                                BlockState o = level.getBlockState(n);
                                if (o.is(fluid) || !o.getFluidState().isEmpty()) continue;
                                if (o.isAir() || o.canBeReplaced()) {
                                    level.setBlock(n, seal, 2);
                                    changed = true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return changed;
    }

    /** The new block, keeping whatever block properties the two share (a log's axis, a stair's facing). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState keepShape(BlockState from, BlockState to) {
        for (net.minecraft.world.level.block.state.properties.Property p : from.getProperties()) {
            if (to.hasProperty(p)) to = to.setValue(p, from.getValue(p));
        }
        return to;
    }
}
