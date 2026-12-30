package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.worldgen.ShapedFeature;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * {@code quicreate:sinkhole}: a long, sky-open shaft from the surface down into a cave biome below
 * (Venus: into the Toxic Caves; every other planet has its own, down to its own caves). It only forms where the target biome lies under the spot; it
 * digs to the first open cave inside the biome, or {@code extra_depth} blocks in. The opening is an
 * oval that wanders a little on the way down. Its walls lean outward toward the top (slope), and the top
 * flares into a funnel.
 * <p>Which chunks get one is worked out from the seed ({@link SinkholeField}); surface features use
 * {@code quicreate:outside_sinkhole} to keep off the openings, so nothing is left with its stem cut away.
 * <p>It starts from the land's own height (the terrain noise), not from the top of a spire or pillar standing
 * there, and clears anything standing over the hole, so nothing is left floating. Any fluid (lava, acid) right
 * next to the shaft is walled off with the planet's rock, so nothing pours in and has to flow while the chunk loads. Place it
 * late (after pillars, deltas and lava springs).
 */
public class SinkholeFeature extends Feature<SinkholeConfiguration> {

    public SinkholeFeature(Codec<SinkholeConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<SinkholeConfiguration> ctx) {
        SinkholeConfiguration cfg = ctx.config();
        WorldGenLevel level = ctx.level();
        // Where sinkholes go comes from the seed (SinkholeField), so other features can keep off them.
        var chunk = new ChunkPos(ctx.origin());
        SinkholeField.Sink sink = SinkholeField.at(level, chunk.x, chunk.z, cfg);
        if (sink == null) return false;
        // centred in its chunk, so the widest shaft still stays inside the chunks being decorated
        BlockPos o = new BlockPos(chunk.getMinBlockX() + 8, ctx.origin().getY(), chunk.getMinBlockZ() + 8);
        var server = level.getLevel().getChunkSource();
        int top = server.getGenerator().getBaseHeight(o.getX(), o.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, server.randomState());
        var rock = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(cfg.wall());
        BlockState wall = (rock == null || rock == Blocks.AIR ? Blocks.STONE : rock).defaultBlockState();
        int floor = level.getMinBuildHeight() + 6;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int biomeTop = Integer.MIN_VALUE;
        for (int y = top - 6; y > floor; y -= 4) {
            if (level.getBiome(m.set(o.getX(), y, o.getZ())).is(cfg.target())) {
                biomeTop = y;
                break;
            }
        }
        if (biomeTop == Integer.MIN_VALUE) biomeTop = top - 24;   // the field saw it in the noise; dig on regardless

        // Bottom: the first open cave (6+ air in a row, at least 6 blocks into the biome), else extra_depth blocks in.
        int bottom = Math.max(floor, biomeTop - cfg.extraDepth());
        int air = 0;
        for (int y = biomeTop + 4; y > bottom; y--) {
            air = level.getBlockState(m.set(o.getX(), y, o.getZ())).isAir() ? air + 1 : 0;
            if (air >= 6 && y < biomeTop - 6) {
                bottom = y;
                break;
            }
        }

        // a feature may only change its own chunk and the ones round it
        BoundingBox near = new BoundingBox(chunk.getMinBlockX() - 16, level.getMinBuildHeight(), chunk.getMinBlockZ() - 16, chunk.getMaxBlockX() + 16, level.getMaxBuildHeight(), chunk.getMaxBlockZ() + 16);
        // nothing that was built here is cut into
        if (ShapedFeature.touchesAvoided(level, new BoundingBox(o.getX() - 16, bottom - 3, o.getZ() - 16, o.getX() + 16, top + 4, o.getZ() + 16))) return false;
        dig(level, sink, cfg, wall, top, bottom, near);
        return true;
    }

    /** The rock of a planet's caves, by the rock of its ground. */
    private static final java.util.Map<String, String> DEEPER = java.util.Map.of("ad_astra:moon_stone", "ad_astra:moon_deepslate", "ad_astra:mars_stone", "alexscaves:guanostone",
            "ad_astra:venus_stone", "alexscaves:radrock", "ad_astra:mercury_stone", "alexscaves:galena", "ad_astra:glacio_stone", "alexscaves:limestone");

    @javax.annotation.Nullable
    private static BlockState deeper(BlockState wall) {
        var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(wall.getBlock());
        String to = id == null ? null : DEEPER.get(id.toString());
        var rock = to == null ? null : net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(to));
        return rock == null || rock == Blocks.AIR ? null : rock.defaultBlockState();
    }

    private static final net.minecraft.world.level.levelgen.synth.SimplexNoise PATCHES = new net.minecraft.world.level.levelgen.synth.SimplexNoise(new net.minecraft.world.level.levelgen.LegacyRandomSource(0x51A4L));

    /** From a sixth of the way down on, in patches that grow together: all of it from a little over half way. */
    private static boolean turns(BlockPos at, int top, int bottom) {
        double down = (top - at.getY()) / (double) Math.max(1, top - bottom);
        return PATCHES.getValue(at.getX() / 7.0, at.getY() / 5.0, at.getZ() / 7.0) * 0.8 + 0.2 * PATCHES.getValue(at.getX() / 2.0, at.getY() / 2.0, at.getZ() / 2.0) < (down - 0.36) * 5;
    }

    /**
     * Digs the part of the shaft that lies in the box: from bottom up to top, and clear above that. The same sink gives the same
     * shaft whichever part is dug first, so a structure can build one piece by piece too.
     */
    public static void dig(WorldGenLevel level, SinkholeField.Sink sink, SinkholeConfiguration cfg, BlockState wall, int top, int bottom, BoundingBox box) {
        dig(level, sink, cfg, wall, top, bottom, box, p -> true);
    }

    /** The same, only where it may. */
    public static void dig(WorldGenLevel level, SinkholeField.Sink sink, SinkholeConfiguration cfg, BlockState wall, int top, int bottom, BoundingBox box, java.util.function.Predicate<BlockPos> may) {
        RandomSource rand = RandomSource.create(sink.seed());
        BlockPos o = BlockPos.containing(sink.x(), top, sink.z());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int radius = sink.radius();
        float stretch = sink.stretch();
        float cos = sink.cos(), sin = sink.sin();
        float phase = sink.phase();
        // The whole shaft leans: its middle drifts tilt blocks sideways from top to bottom, so one wall
        // overhangs and the other slopes back; plus a slow wander and bulges so no wall runs straight.
        double tiltX = sink.tiltX(), tiltZ = sink.tiltZ();
        double wx = 0, wz = 0;
        BlockState below = deeper(wall);

        for (int y = top + 40; y >= bottom; y--) {
            boolean above = y > top + 2;   // over the hole: only clear what stands there (spires, pillars, lava)
            if ((top - y) % 6 == 0) {
                wx = Mth.clamp(wx + rand.nextInt(3) - 1, -3, 3);
                wz = Mth.clamp(wz + rand.nextInt(3) - 1, -3, 3);
            }
            int sy = Math.min(y, top + 2);
            float frac = SinkholeShape.height(sy, top + 2, bottom);   // 1 at the top, 0 at the bottom
            float r = SinkholeShape.radius(radius, cfg.slope(), cfg.funnelDepth(), cfg.funnelWidth(), cfg.roughness(), phase, sy, top + 2, bottom);
            // The funnel may not grow past what a feature can write (the chunks next to this one): it used to, and its
            // writes into far chunks could crash the game while Venus generated.
            r = Math.min(r, 22F / stretch - 2);
            float seal = r + 2;
            int reach = (int) Math.ceil(seal * stretch) + 1;
            // Keep every block within the area a feature may change (23 blocks either side of the chunk middle).
            double room = Math.max(0, 23 - reach);
            double cx = o.getX() + 0.5 + Mth.clamp(tiltX * -frac + wx, -room, room);
            double cz = o.getZ() + 0.5 + Mth.clamp(tiltZ * -frac + wz, -room, room);
            float r2 = r * r, s2 = seal * seal;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double px = Math.floor(cx) + dx + 0.5 - cx, pz = Math.floor(cz) + dz + 0.5 - cz;
                    double u = (px * cos + pz * sin) / stretch, v = -px * sin + pz * cos;
                    double d2 = u * u + v * v;
                    if (d2 > s2) continue;
                    m.set(Mth.floor(cx) + dx, y, Mth.floor(cz) + dz);
                    if (!box.isInside(m) || !may.test(m)) continue;
                    BlockState s = level.getBlockState(m);
                    if (s.isAir() || s.is(Blocks.BEDROCK) || s.is(BlockTags.FEATURES_CANNOT_REPLACE) || s.hasBlockEntity()) continue;
                    if (d2 > r2) {
                        // The wall: fluids next to the shaft are walled off, and the farther down, the more of it is the rock of the caves it leads to.
                        if (above) continue;
                        boolean wet = !s.getFluidState().isEmpty();
                        if (!wet && !s.is(wall.getBlock())) continue;
                        BlockState rock = below != null && turns(m, top, bottom) ? below : wall;
                        if (wet || rock != wall) level.setBlock(m, rock, 2);
                        continue;
                    }
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }
}
