package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Hoodoo fields: a 600-block-wide maze of banded rock around every Cursed Pyramid on Mars.
 * <p>Built as a feature, not as part of the structure, because a structure can only place blocks within 8 chunks
 * of its start and the field is wider than that. Each chunk works out on its own whether a pyramid start is near
 * (from the pyramid's structure set placement and its biome, the same checks the game makes), so every chunk of
 * a field agrees on where the field is. The pyramid is centred on its start chunk (see {@link SunkenStructure}).
 * <p>The rock is a radial maze (see {@link Maze}): rings of corridors around the plaza between flat-topped walls.
 * From the centre out: the flat plaza where the pyramid stands as built, Mars sand sloping down to the maze
 * floor, the maze rings (plain walls, then walls with arched windows, then walls broken into spires), low mounds,
 * and the bowl rim where the ground dips in from the normal terrain. Every number is a setting in
 * {@link HoodooSettings} (data/quicreate/worldgen/configured_feature/hoodoo_field.json).
 * Some corridor cells have shafts down to the Forlorn caves. The rock is horizontal bands of smooth Mars sandstone
 * and Mars stone, set by height so they line up across the field. Built first (raw generation step), before any other
 * feature, so nothing is left floating over the lowered ground.
 */
public final class HoodooField {

    private static final ResourceKey<StructureSet> PYRAMID_SET =
            ResourceKey.create(Registries.STRUCTURE_SET, new ResourceLocation("cataclysm", "cursed_pyramid"));
    private static final ResourceKey<Structure> PYRAMID =
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("cataclysm", "cursed_pyramid"));
    private static final ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> FEATURE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation("quicreate", "hoodoo_field"));
    private static final ResourceLocation MARS = new ResourceLocation("ad_astra", "mars");

    private HoodooField() {
    }

    /** The field settings from the data file (the defaults if it is missing). */
    public static HoodooSettings settings(net.minecraft.core.RegistryAccess access) {
        var f = access.registryOrThrow(Registries.CONFIGURED_FEATURE).get(FEATURE);
        return f != null && f.config() instanceof HoodooSettings s ? s : HoodooSettings.DEFAULT;
    }

    /** Worked-out answers, so neighbouring chunks don't repeat the terrain sampling (keyed by seed and position). */
    private static final java.util.Map<Long, Integer> PLAZAS = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Long, Integer> e) {
            return size() > 256;
        }
    });
    private static final java.util.Map<Long, Object> CENTERS = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Long, Object> e) {
            return size() > 1024;
        }
    });
    private static final Object NONE = new Object();

    /** The plaza height for a field centred at (x, z): the ground under the pyramid, sampled like the pyramid does. */
    public static int plazaHeight(ChunkGenerator gen, LevelHeightAccessor heights, RandomState random, int x, int z) {
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL) ^ ((long) System.identityHashCode(random) << 17);
        Integer cached = PLAZAS.get(key);
        if (cached != null) return cached;
        int v = samplePlaza(gen, heights, random, x, z);
        PLAZAS.put(key, v);
        return v;
    }

    private static int samplePlaza(ChunkGenerator gen, LevelHeightAccessor heights, RandomState random, int x, int z) {
        int[] h = new int[49];
        int n = 0;
        for (int gx = 0; gx < 7; gx++) {
            for (int gz = 0; gz < 7; gz++) {
                h[n++] = gen.getFirstOccupiedHeight(x - 47 + gx * 94 / 6, z - 47 + gz * 94 / 6, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
            }
        }
        Arrays.sort(h);
        return h[Math.round(0.3F * 48)] - 1;
    }

    /** A field centre: the middle of a pyramid start chunk. */
    public record Center(int x, int z, int seedSalt) {
    }

    /** Centres of fields whose rim reaches within {@code margin} blocks of this chunk. */
    public static List<Center> near(WorldGenLevel level, ChunkPos chunk, int margin) {
        return near(level.getLevel(), level, chunk, margin);
    }

    /** As above, from a running server level (for spawn checks). */
    public static List<Center> near(ServerLevel server, LevelHeightAccessor level, ChunkPos chunk, int margin) {
        if (!server.dimension().location().equals(MARS)) return new ArrayList<>();
        var state = server.getChunkSource().getGeneratorState();
        return near(server.registryAccess(), server.getChunkSource().getGenerator(), server.getChunkSource().randomState(), level,
                state.getLevelSeed(), state, chunk, margin);
    }

    /**
     * The core search, usable while structures are being placed (no level yet). Without a structure state the
     * pyramid's own placement check is skipped; the pyramid has no exclusion zone, so the answer is the same.
     */
    public static List<Center> near(net.minecraft.core.RegistryAccess access, ChunkGenerator gen, RandomState rs, LevelHeightAccessor level,
                                    long seed, @Nullable net.minecraft.world.level.chunk.ChunkGeneratorStructureState state, ChunkPos chunk, int margin) {
        List<Center> out = new ArrayList<>();
        Holder<StructureSet> set = access.registryOrThrow(Registries.STRUCTURE_SET).getHolder(PYRAMID_SET).orElse(null);
        if (set == null || !(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) return out;
        Structure pyramid = access.registryOrThrow(Registries.STRUCTURE).get(PYRAMID);
        if (pyramid == null) return out;
        int rim = settings(access).layout().radius();
        int reach = (rim + margin + 15) >> 4;
        int spacing = spread.spacing();
        int cellX0 = Math.floorDiv(chunk.x - reach, spacing), cellX1 = Math.floorDiv(chunk.x + reach, spacing);
        int cellZ0 = Math.floorDiv(chunk.z - reach, spacing), cellZ1 = Math.floorDiv(chunk.z + reach, spacing);
        for (int cx = cellX0; cx <= cellX1; cx++) {
            for (int cz = cellZ0; cz <= cellZ1; cz++) {
                ChunkPos p = spread.getPotentialStructureChunk(seed, cx * spacing, cz * spacing);
                int mx = p.getMiddleBlockX(), mz = p.getMiddleBlockZ();
                double dx = Mth.clamp(mx, chunk.getMinBlockX(), chunk.getMaxBlockX()) - mx;
                double dz = Mth.clamp(mz, chunk.getMinBlockZ(), chunk.getMaxBlockZ()) - mz;
                if (dx * dx + dz * dz > (double) (rim + margin) * (rim + margin)) continue;
                long key = seed * 31 + p.toLong();
                Object known = CENTERS.get(key);
                if (known == null) {
                    known = NONE;
                    if (state == null || spread.isStructureChunk(state, p.x, p.z)) {
                        int y = gen.getFirstOccupiedHeight(mx, mz, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                        var biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(mx), QuartPos.fromBlock(y), QuartPos.fromBlock(mz), rs.sampler());
                        if (pyramid.biomes().contains(biome)) known = new Center(mx, mz, (int) (seed ^ (p.x * 341873128712L) ^ (p.z * 132897987541L)));
                    }
                    CENTERS.put(key, known);
                }
                if (known instanceof Center c) out.add(c);
            }
        }
        return out;
    }

    /** True when a position is inside a field (with a margin), so other features stay out. Mars only, cheap elsewhere. */
    public static boolean inField(WorldGenLevel level, BlockPos pos, int margin) {
        if (!level.getLevel().dimension().location().equals(MARS)) return false;
        int rim = settings(level.getLevel().registryAccess()).layout().radius();
        for (Center c : near(level, new ChunkPos(pos), margin)) {
            double dx = pos.getX() - c.x(), dz = pos.getZ() - c.z();
            if (dx * dx + dz * dz <= (double) (rim + margin) * (rim + margin)) return true;
        }
        return false;
    }

    /** True when a position is inside a field, from a running server level (for spawn checks). */
    public static boolean inField(ServerLevel server, BlockPos pos) {
        if (!server.dimension().location().equals(MARS)) return false;
        int rim = settings(server.registryAccess()).layout().radius();
        for (Center c : near(server, server, new ChunkPos(pos), 0)) {
            double dx = pos.getX() - c.x(), dz = pos.getZ() - c.z();
            if (dx * dx + dz * dz <= (double) rim * rim) return true;
        }
        return false;
    }

    /**
     * True when a mob may spawn here as a hoodoo-floor spawn: on Mars, in a field's maze or mound ring, standing on
     * the corridor floor (not on top of the rock, not in a shaft).
     */
    public static boolean onValleyFloor(ServerLevel server, BlockPos pos) {
        if (!server.dimension().location().equals(MARS)) return false;
        HoodooSettings set = settings(server.registryAccess());
        for (Center c : near(server, server, new ChunkPos(pos), 0)) {
            double dx = pos.getX() - c.x(), dz = pos.getZ() - c.z();
            double r = Math.sqrt(dx * dx + dz * dz);
            if (r < set.mazeStart() || r > set.layout().radius() - set.layout().bowlWidth()) continue;
            int floor = floorAt(set, c.seedSalt(), plazaHeight(server.getChunkSource().getGenerator(), server, server.getChunkSource().randomState(), c.x(), c.z())
                    - set.layout().floorDrop(), pos.getX(), pos.getZ());
            if (pos.getY() == floor + 1 && server.getBlockState(pos.below()).isSolid()) return true;
        }
        return false;
    }

    private static long hash(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    // ---- the maze ------------------------------------------------------------------------------------------

    /**
     * A radial maze, like a round paper maze: rings of corridors around the plaza, separated by circular walls
     * with gaps, and split into cells by radial walls. A random spanning tree makes every cell reachable; then
     * extra walls are opened (more or fewer toward the outside, per the settings) so there are loops and more than
     * one way through. Circular wall pieces shorter than {@code min_wall_piece} between two gaps are removed.
     * Built once per field and cached.
     */
    private static final class Maze {
        final HoodooSettings set;
        final int rings, pitch;
        final int[] cells;
        final boolean[][] side;                                   // side[i][j]: wall between cell j and j+1 is open
        final java.util.Set<Long> up = new java.util.HashSet<>(); // open between ring i cell j and ring i+1 cell k
        final double[][] gaps;                                    // per circular wall: sorted gap intervals (fractions of a turn)

        Maze(int salt, HoodooSettings set) {
            this.set = set;
            var ms = set.maze();
            rings = ms.rings();
            pitch = ms.pitch();
            java.util.Random rnd = new java.util.Random(salt);
            cells = new int[rings];
            side = new boolean[rings][];
            for (int i = 0; i < rings; i++) {
                double mid = set.mazeStart() + (i + 0.5) * pitch;
                cells[i] = Math.max(6, (int) Math.round(2 * Math.PI * mid / ms.cellLength()));
                side[i] = new boolean[cells[i]];
            }
            // Spanning tree by randomised depth-first search over the cell graph.
            boolean[][] seen = new boolean[rings][];
            for (int i = 0; i < rings; i++) seen[i] = new boolean[cells[i]];
            java.util.ArrayDeque<int[]> stack = new java.util.ArrayDeque<>();
            int[] first = {0, rnd.nextInt(cells[0])};
            seen[0][first[1]] = true;
            stack.push(first);
            while (!stack.isEmpty()) {
                int[] c = stack.peek();
                List<int[]> next = new ArrayList<>();
                for (int[] n : neighbours(c[0], c[1])) if (!seen[n[0]][n[1]]) next.add(n);
                if (next.isEmpty()) {
                    stack.pop();
                    continue;
                }
                int[] n = next.get(rnd.nextInt(next.size()));
                open(c[0], c[1], n[0], n[1]);
                seen[n[0]][n[1]] = true;
                stack.push(n);
            }
            // Extra openings, scaled from the inner to the outer ring.
            for (int i = 0; i < rings; i++) {
                double chance = Mth.lerp(rings == 1 ? 0 : (double) i / (rings - 1), ms.openingsInner(), ms.openingsOuter());
                for (int j = 0; j < cells[i]; j++) {
                    for (int[] n : neighbours(i, j)) {
                        if ((n[0] > i || (n[0] == i && n[1] == (j + 1) % cells[i])) && rnd.nextDouble() < chance) open(i, j, n[0], n[1]);
                    }
                }
            }
            // Gaps in each circular wall: entrances from the plaza, passages between rings, exits outward.
            gaps = new double[rings + 1][];
            for (int b = 0; b <= rings; b++) {
                double rb = set.mazeStart() + b * (double) pitch;
                double half = ms.gapWidth() / 2.0 / (2 * Math.PI * rb);
                List<double[]> list = new ArrayList<>();
                if (b == 0 || b == rings) {
                    int n = cells[b == 0 ? 0 : rings - 1], count = b == 0 ? ms.plazaEntrances() : ms.outerExits();
                    for (int k = 0; k < count; k++) {
                        double c = (k + 0.25 + 0.5 * rnd.nextDouble()) / count;
                        c = (Math.floor(c * n) + 0.5) / n;      // middle of a cell
                        list.add(new double[]{c - half, c + half});
                    }
                } else {
                    for (int a = 0; a < cells[b - 1]; a++) {
                        for (int k = 0; k < cells[b]; k++) {
                            if (!up.contains(key(b - 1, a, k))) continue;
                            double lo = Math.max((double) a / cells[b - 1], (double) k / cells[b]);
                            double hi = Math.min((double) (a + 1) / cells[b - 1], (double) (k + 1) / cells[b]);
                            double c = (lo + hi) / 2;
                            list.add(new double[]{c - half, c + half});
                        }
                    }
                }
                list.sort((x, y) -> Double.compare(x[0], y[0]));
                // Remove wall pieces too short to stand on their own between two gaps.
                double minPiece = ms.minWallPiece() / (2 * Math.PI * rb);
                List<double[]> merged = new ArrayList<>();
                for (double[] g : list) {
                    if (!merged.isEmpty() && g[0] - merged.get(merged.size() - 1)[1] < minPiece) {
                        merged.get(merged.size() - 1)[1] = Math.max(merged.get(merged.size() - 1)[1], g[1]);
                    } else {
                        merged.add(g.clone());
                    }
                }
                if (merged.size() > 1 && merged.get(0)[0] + 1 - merged.get(merged.size() - 1)[1] < minPiece) {
                    merged.get(merged.size() - 1)[1] = merged.get(0)[1] + 1;   // wraps round past a full turn
                    merged.remove(0);
                }
                gaps[b] = new double[merged.size() * 2];
                for (int g = 0; g < merged.size(); g++) {
                    gaps[b][g * 2] = merged.get(g)[0];
                    gaps[b][g * 2 + 1] = merged.get(g)[1];
                }
            }
        }

        /** Distance (fraction of a turn) from an angle on circular wall b to the nearest opening edge. */
        double gapDist(int b, double ang) {
            double[] g = gaps[b];
            double best = 1;
            for (int i = 0; i < g.length; i++) {
                double d = Math.abs(ang - g[i]);
                d = Math.min(d, Math.min(Math.abs(ang + 1 - g[i]), Math.abs(ang - 1 - g[i])));
                best = Math.min(best, d);
            }
            return best;
        }

        boolean inGap(int b, double ang) {
            double[] g = gaps[b];
            for (int i = 0; i < g.length; i += 2) {
                if ((ang >= g[i] && ang <= g[i + 1]) || (ang + 1 >= g[i] && ang + 1 <= g[i + 1]) || (ang - 1 >= g[i] && ang - 1 <= g[i + 1])) return true;
            }
            return false;
        }

        /** Cells next to (i, j): both sides in its ring, and the cells of the rings in and out that overlap it. */
        List<int[]> neighbours(int i, int j) {
            List<int[]> out = new ArrayList<>();
            out.add(new int[]{i, (j + 1) % cells[i]});
            out.add(new int[]{i, (j + cells[i] - 1) % cells[i]});
            for (int o : new int[]{i - 1, i + 1}) {
                if (o < 0 || o >= rings) continue;
                double a0 = (double) j / cells[i], a1 = (double) (j + 1) / cells[i];
                for (int k = 0; k < cells[o]; k++) {
                    double b0 = (double) k / cells[o], b1 = (double) (k + 1) / cells[o];
                    if (Math.min(a1, b1) - Math.max(a0, b0) > 0.25 / cells[i]) out.add(new int[]{o, k});
                }
            }
            return out;
        }

        void open(int i, int j, int o, int k) {
            if (i == o) {
                if (k == (j + 1) % cells[i]) side[i][j] = true;
                else side[i][k] = true;
            } else if (o > i) {
                up.add(key(i, j, k));
            } else {
                up.add(key(o, k, j));
            }
        }

        static long key(int i, int j, int k) {
            return ((long) i << 40) | ((long) j << 20) | k;
        }
    }

    private static final java.util.Map<Long, Maze> MAZES = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Long, Maze> e) {
            return size() > 16;
        }
    });

    private static Maze maze(int salt, HoodooSettings set) {
        long key = ((long) salt << 32) ^ set.hashCode();
        Maze m = MAZES.get(key);
        if (m == null || m.set != set) {
            m = new Maze(salt, set);
            MAZES.put(key, m);
        }
        return m;
    }

    // ---- navigation, for the roaming sandstorms ---------------------------------------------------------------

    public static int mazeRings(HoodooSettings set, int salt) {
        return maze(salt, set).rings;
    }

    public static int mazeCells(HoodooSettings set, int salt, int ring) {
        return maze(salt, set).cells[ring];
    }

    /** Ideal (unwarped) polar position of a cell's middle: {radius, angle in radians}. */
    public static double[] cellCentre(HoodooSettings set, int salt, int ring, int cell) {
        Maze m = maze(salt, set);
        return new double[]{set.mazeStart() + (ring + 0.5) * m.pitch, (cell + 0.5) / m.cells[ring] * 2 * Math.PI};
    }

    /**
     * Open moves out of a cell: {ring, cell, viaRadius, viaAngle}. A move to the next ring passes through the
     * opening in the wall between (the via point); a move along the ring has NaN for the via point.
     */
    public static List<double[]> moves(HoodooSettings set, int salt, int ring, int cell) {
        Maze m = maze(salt, set);
        List<double[]> out = new ArrayList<>();
        int n = m.cells[ring];
        if (m.side[ring][cell]) out.add(new double[]{ring, (cell + 1) % n, Double.NaN, Double.NaN});
        if (m.side[ring][(cell + n - 1) % n]) out.add(new double[]{ring, (cell + n - 1) % n, Double.NaN, Double.NaN});
        if (ring + 1 < m.rings) {
            int o = m.cells[ring + 1];
            for (int k = 0; k < o; k++) {
                if (!m.up.contains(Maze.key(ring, cell, k))) continue;
                double lo = Math.max((double) cell / n, (double) k / o), hi = Math.min((double) (cell + 1) / n, (double) (k + 1) / o);
                out.add(new double[]{ring + 1, k, set.mazeStart() + (ring + 1) * (double) m.pitch, (lo + hi) * Math.PI});
            }
        }
        if (ring > 0) {
            int o = m.cells[ring - 1];
            for (int k = 0; k < o; k++) {
                if (!m.up.contains(Maze.key(ring - 1, k, cell))) continue;
                double lo = Math.max((double) cell / n, (double) k / o), hi = Math.min((double) (cell + 1) / n, (double) (k + 1) / o);
                out.add(new double[]{ring - 1, k, set.mazeStart() + ring * (double) m.pitch, (lo + hi) * Math.PI});
            }
        }
        return out;
    }

    /** A world offset from the field centre, in the maze's own (unwarped) layout: {radius, angle in radians}. */
    public static double[] toMaze(HoodooSettings set, int salt, double dx, double dz) {
        double[] w = windWarp(salt, set, dx, dz, Math.sqrt(dx * dx + dz * dz));
        return new double[]{w[2], Math.atan2(w[1], w[0])};
    }

    /** Offset from the field centre of an ideal maze point, with the wind warp undone (so it lands in a corridor). */
    public static double[] toWorld(HoodooSettings set, int salt, double r, double ang) {
        // Solved in polar form (the warp is a push in and out plus a turn), with damped steps so strong swirl
        // or wobble settings still settle instead of flinging the answer around.
        double wr = r, wa = ang;
        for (int i = 0; i < 16; i++) {
            double x = Math.cos(wa) * wr, z = Math.sin(wa) * wr;
            double[] w = windWarp(salt, set, x, z, Math.max(wr, 1e-3));
            double dr = w[2] - wr, da = Mth.wrapDegrees(Math.toDegrees(Math.atan2(w[1], w[0]) - wa)) * Mth.DEG_TO_RAD;
            wr += 0.5 * ((r - dr) - wr);
            wa += 0.5 * Mth.wrapDegrees(Math.toDegrees((ang - da) - wa)) * Mth.DEG_TO_RAD;
        }
        return new double[]{Math.cos(wa) * wr, Math.sin(wa) * wr};
    }

    /** How tall the rock stands at one column above the floor (0 = corridor), and where its window is. */
    private record Column(int top, double windowT, int windowBottom) {
    }

    private static final Column OPEN_FLOOR = new Column(0, 999, 0);

    /** A sinkhole in the maze: its middle in maze space, and its own bulge phase and lean. */
    private record Sink(double x, double z, float phase, double leanX, double leanZ, long key) {
    }

    private static final java.util.Map<Long, Integer> SINK_BOTTOMS = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<Long, Integer> e) {
            return size() > 512;
        }
    });

    /**
     * How deep a sinkhole goes: from sinkholes.depth, on down to the first open cave below it (6 air in a row), so
     * it always breaks into the caves. Read from the terrain noise alone (before carvers and features), so every
     * chunk the sinkhole crosses gets the same answer whatever order they generate in. Searches 96 blocks; if no
     * cave turns up it goes 24 blocks below sinkholes.depth.
     */
    private static int sinkBottom(ChunkGenerator gen, LevelHeightAccessor heights, RandomState rs, HoodooSettings set, Center center, Sink sink) {
        long key = sink.key() ^ ((long) center.x() << 20) ^ center.z();
        Integer known = SINK_BOTTOMS.get(key);
        if (known != null) return known;
        double[] w = toWorld(set, center.seedSalt(), Math.sqrt(sink.x() * sink.x() + sink.z() * sink.z()), Math.atan2(sink.z(), sink.x()));
        int x = center.x() + (int) Math.floor(w[0]), z = center.z() + (int) Math.floor(w[1]);
        var column = gen.getBaseColumn(x, z, heights, rs);
        int depth = set.sinkholes().depth(), bottom = depth - 24, air = 0;   // no cave found: still dig 24 deeper
        for (int y = depth; y > Math.max(heights.getMinBuildHeight() + 2, depth - 96); y--) {
            air = column.getBlock(y).isAir() ? air + 1 : 0;
            if (air >= 6) {
                bottom = y + 3;   // stop a few blocks into the cave's open air
                break;
            }
        }
        SINK_BOTTOMS.put(key, bottom);
        return bottom;
    }

    /** Sinkholes whose cell is next to this maze-space spot (in the window rings, by the sinkhole chance). */
    private static List<Sink> sinksNear(int salt, HoodooSettings set, double mx, double mz, double mr) {
        List<Sink> out = new ArrayList<>(2);
        var sk = set.sinkholes();
        if (sk.chance() <= 0) return out;
        Maze m = maze(salt, set);
        int first = set.maze().plainRings(), last = first + set.maze().windowRings() - 1;
        int ring = (int) Math.floor((mr - set.mazeStart()) / m.pitch);
        double ang = Math.atan2(mz, mx) / (2 * Math.PI);
        if (ang < 0) ang += 1;
        for (int i = Math.max(first, ring - 1); i <= Math.min(last, ring + 1); i++) {
            if (i < 0 || i >= m.rings) continue;
            int n = m.cells[i], j0 = (int) Math.floor(ang * n);
            for (int dj = -1; dj <= 1; dj++) {
                int j = Math.floorMod(j0 + dj, n);
                if (unit(hash(salt + 5, i, j)) >= sk.chance()) continue;
                double cr = set.mazeStart() + (i + 0.5) * m.pitch, ca = (j + 0.5) / n * 2 * Math.PI;
                double lean = unit(hash(salt + 11, i, j)) * 2 * Math.PI;
                out.add(new Sink(Math.cos(ca) * cr, Math.sin(ca) * cr, (float) (unit(hash(salt + 9, i, j)) * Math.PI * 2),
                        Math.cos(lean) * sk.tilt(), Math.sin(lean) * sk.tilt(), hash(salt, 7000 + i, j)));
            }
        }
        return out;
    }

    private static Column column(int salt, HoodooSettings set, double x, double z, double r) {
        var ms = set.maze();
        var dt = set.details();
        var ws = set.walls();
        double wall = ms.wallThickness();
        int mazeStart = set.mazeStart(), mazeEnd = set.mazeEnd();
        if (r < mazeStart - wall / 2) return OPEN_FLOOR;
        int salty = salt;
        if (r >= mazeEnd + wall / 2) {
            // Mounds: low rounded humps scattered beyond the maze, up to the bowl.
            if (r > set.layout().radius() - set.layout().bowlWidth() || r > mazeEnd + set.layout().moundWidth()) return OPEN_FLOOR;
            int si = (int) Math.floor(x / 13), sj = (int) Math.floor(z / 13);
            for (int i = si - 1; i <= si + 1; i++) {
                for (int j = sj - 1; j <= sj + 1; j++) {
                    long hs = hash(salty + 21, i, j);
                    if (unit(hs) >= dt.moundChance()) continue;
                    double cx = (i + 0.5) * 13, cz = (j + 0.5) * 13, rad = 4 + 3 * unit(hs * 3);
                    double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                    if (d < rad) return new Column((int) Math.round((3 + 5 * unit(hs * 5)) * Math.sqrt(1 - d / rad)), 999, 0);
                }
            }
            return OPEN_FLOOR;
        }
        Maze m = maze(salt, set);
        int pitch = m.pitch, rings = m.rings;
        double ang = Math.atan2(z, x) / (2 * Math.PI);
        if (ang < 0) ang += 1;
        double rel = r - mazeStart;
        int ring = (int) Math.floor(rel / pitch);
        double inRing = rel - ring * pitch;
        int circle = -1;   // circular wall index: 0 = plaza side of ring 0, b = between ring b-1 and b
        var er = set.wind();
        double half = Math.max(1, wall / 2 + er.sideNoise() * fbm(salt + 61, x / 9.0, z / 9.0));
        if (inRing < half) circle = ring;
        else if (inRing > pitch - half) circle = ring + 1;
        double endDist = 999;   // blocks to the nearest opening along a circular wall
        long wallId;
        double along;      // position along the wall, in blocks
        int stage;
        double across;     // distance from the wall's centre line
        if (circle >= 0) {
            if (circle > rings || m.inGap(circle, ang)) return OPEN_FLOOR;
            double rb = mazeStart + circle * (double) pitch;
            stage = Math.min(circle, rings - 1);
            wallId = hash(salt, 1000 + circle, 0) ^ (long) Math.floor(ang * 2 * Math.PI * rb / 40); // height per 40-block stretch
            along = ang * 2 * Math.PI * rb;
            across = Math.abs(r - rb);
            endDist = m.gapDist(circle, ang) * 2 * Math.PI * rb;
        } else {
            if (ring < 0 || ring >= rings) return OPEN_FLOOR;
            int n = m.cells[ring];
            double cellPos = ang * n;
            int j = (int) Math.floor(cellPos);
            double toEdge = Math.min(cellPos - j, j + 1 - cellPos) * 2 * Math.PI * r / n;
            int wallJ = cellPos - j < 0.5 ? (j + n - 1) % n : j;
            if (toEdge >= half || m.side[ring][wallJ]) return OPEN_FLOOR;   // corridor
            stage = ring;
            wallId = hash(salt, ring, wallJ);
            along = inRing;
            across = toEdge;
        }
        // Flat-topped walls, each stretch its own height, in steps.
        int span = Math.max(0, ws.heightMax() - ws.heightMin());
        int top = ws.heightMin() + (int) (unit(hash(wallId, 1, 1)) * (span + 1));
        top = (top / ws.heightStep()) * ws.heightStep();
        // Mesa wear: lumpy tops, terraced shoulders along the edges, rounded ends at openings.
        double h = top + er.topNoise() * fbm(salt + 71, x / er.topNoiseScale(), z / er.topNoiseScale());
        if (er.shoulderWidth() > 0) {
            double s = Mth.clamp((across - (half - er.shoulderWidth())) / er.shoulderWidth(), 0, 1);
            h -= er.shoulderDrop() * s * s;
        }
        if (er.endRounding() > 0) {
            double e = Mth.clamp(1 - endDist / er.endRounding(), 0, 1);
            h -= top * 0.75 * e * e;
        }
        top = (int) Math.floor(h / ws.heightStep()) * ws.heightStep();
        if (top <= 0) return OPEN_FLOOR;
        if (stage < ms.plainRings()) return new Column(top, 999, 0);
        if (stage < ms.plainRings() + ms.windowRings()) {
            // Arched windows through the circular walls, on some slots along the wall.
            double slot = Math.floor(along / dt.windowSpacing());
            if (circle >= 0 && unit(hash(wallId, (long) slot, 3)) < dt.windowChance()) {
                return new Column(top, Math.abs(along - (slot + 0.5) * dt.windowSpacing()), top - dt.windowHeight() - 2);
            }
            return new Column(top, 999, 0);
        }
        // Outer rings: the walls break into separate spires along the wall.
        double slot = Math.floor(along / dt.spireSpacing());
        double c = (slot + 0.5) * dt.spireSpacing();
        double d = Math.sqrt((along - c) * (along - c) + across * across);
        double rad = dt.spireRadiusMin() + (dt.spireRadiusMax() - dt.spireRadiusMin()) * unit(hash(wallId, (long) slot, 5));
        if (d > rad) return OPEN_FLOOR;
        int spireSpan = Math.max(0, dt.spireHeightMax() - dt.spireHeightMin());
        int sh = (int) ((dt.spireHeightMin() + spireSpan * unit(hash(wallId, (long) slot, 7))) * Math.min(1, (rad - d) / (rad * 0.4)));
        return new Column(Math.min(sh, top), 999, 0);
    }

    /** The gentle rise and fall of the corridor floor, in blocks (floor_noise either way, floor_noise_scale across). */
    private static double floorBump(HoodooSettings set, int salt, int x, int z) {
        var l = set.layout();
        return l.floorNoise() <= 0 ? 0 : l.floorNoise() * fbm(salt + 91, x / l.floorNoiseScale(), z / l.floorNoiseScale());
    }

    /** The maze floor's height at a column, from the field's base floor height. */
    public static int floorAt(HoodooSettings set, int salt, int floor, int x, int z) {
        return floor + (int) Math.round(floorBump(set, salt, x, z));
    }

    /** Smooth value noise, -1 to 1, about one lump per unit. */
    private static double valueNoise(int salt, double x, double z) {
        int x0 = Mth.floor(x), z0 = Mth.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = unit(hash(salt, x0, z0)), b = unit(hash(salt, x0 + 1, z0));
        double c = unit(hash(salt, x0, z0 + 1)), d = unit(hash(salt, x0 + 1, z0 + 1));
        return (Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d))) * 2 - 1;
    }

    private static double fbm(int salt, double x, double z) {
        return valueNoise(salt, x, z) * 0.7 + valueNoise(salt + 1, x * 2.3, z * 2.3) * 0.3;
    }

    /**
     * Where a column sits in the "ideal" maze once the wind has worn it: the maze is looked up at a pushed-about
     * radius and angle, so its rings and radial walls wobble and twist instead of being perfect circles and spokes.
     * Returns {x, z, r} in maze space.
     */
    private static double[] windWarp(int salt, HoodooSettings set, double x, double z, double r) {
        var w = set.wind();
        double t = Mth.clamp((r - set.mazeStart()) / Math.max(1, set.mazeEnd() - set.mazeStart()), 0, 1);
        double grow = Mth.lerp(t, 1, w.wobbleGrowth());
        double nr = r + w.ringWobble() * grow * fbm(salt + 31, x / w.ringWobbleScale(), z / w.ringWobbleScale());
        double ang = Math.atan2(z, x)
                + w.radialBend() * grow * fbm(salt + 47, x / w.radialBendScale(), z / w.radialBendScale()) / Math.max(r, 1)
                + Math.toRadians(w.swirl()) * t;
        return new double[]{Math.cos(ang) * nr, Math.sin(ang) * nr, nr};
    }

    /** Wall rock at height y: bands of smooth Mars sandstone, Mars cobblestone or Mars stone; some bands split in two.
     *  wave: this column's band offset (see {@link #bandWave}). */
    private static BlockState band(int y, int wave, HoodooSettings set, BlockState smooth, BlockState stone, BlockState cobble) {
        int k = bandKind(y, wave, set);
        return k == BAND_SMOOTH ? smooth : k == BAND_COBBLE ? cobble : stone; // conglomerate bands: stone for now, see HoodooCleanupFeature
    }

    static final int BAND_SMOOTH = 0, BAND_COBBLE = 1, BAND_CONGLOMERATE = 2, BAND_STONE = 3;

    /** Which rock the band at height y is in a column with this wave offset. */
    static int bandKind(int y, int wave, HoodooSettings set) {
        var ws = set.walls();
        int t = ws.bandThickness();
        int yy = y + wave;
        int b = Math.floorDiv(yy, t);
        long id = b * 4L;
        if (t > 1 && unit(hash(b, 91, 7)) < ws.thinBandChance()) id += Math.floorMod(yy, t) * 2 >= t ? 1 : 0;
        double u = unit(hash(id, 77, 13));
        if (u < ws.sandstoneShare()) return BAND_SMOOTH;
        if (u < ws.sandstoneShare() + ws.cobblestoneShare()) return BAND_COBBLE;
        return u < ws.sandstoneShare() + ws.cobblestoneShare() + ws.conglomerateShare() ? BAND_CONGLOMERATE : BAND_STONE;
    }

    /** How far the bands are shifted up or down in this column: smooth 2D noise, one sample per column. */
    static int bandWave(int salt, HoodooSettings set, double dx, double dz) {
        var ws = set.walls();
        if (ws.bandWave() <= 0) return 0;
        return (int) Math.round(ws.bandWave() * fbm(salt + 131, dx / ws.bandWaveScale(), dz / ws.bandWaveScale()));
    }

    // ---- the plaza ---------------------------------------------------------------------------------------------

    /** Ground of one plaza column: flat on the pyramid's pad, round Mars sand dunes around it. */
    private static int plazaColumn(ChunkWriter w, int lx, int lz, HoodooSettings set, int salt, double dx, double dz, int plaza, BlockState sand) {
        int ground = plaza + duneHeight(set, salt, dx, dz);
        for (int y = plaza; y <= ground; y++) w.set(lx, y, lz, sand);
        return ground;
    }

    /** The tallest dune over (dx, dz): one dome per grid cell at most, kept clear of the pad and the plaza edge. */
    private static int duneHeight(HoodooSettings set, int salt, double dx, double dz) {
        var ps = set.plaza();
        int s = ps.duneSpacing();
        double rad = ps.duneRadius();
        int cx = Math.floorDiv((int) Math.floor(dx), s), cz = Math.floorDiv((int) Math.floor(dz), s);
        int reach = (int) Math.ceil(rad / s) + 1;
        double best = 0;
        for (int i = cx - reach; i <= cx + reach; i++) {
            for (int k = cz - reach; k <= cz + reach; k++) {
                if (unit(hash(salt + 141, i, k)) >= ps.duneChance()) continue;
                double ox = (i + 0.2 + 0.6 * unit(hash(salt + 143, i, k))) * s;
                double oz = (k + 0.2 + 0.6 * unit(hash(salt + 147, i, k))) * s;
                double r = rad * (0.75 + 0.25 * unit(hash(salt + 149, i, k)));
                // Whole dunes only: off the pad, and inside the plaza.
                if (Math.max(Math.abs(ox), Math.abs(oz)) - r < ps.padHalf()) continue;
                if (Math.sqrt(ox * ox + oz * oz) + r > set.layout().plazaRadius()) continue;
                double ex = dx - ox, ez = dz - oz, d2 = (ex * ex + ez * ez) / (r * r);
                if (d2 >= 1) continue;
                double h = Mth.lerp(unit(hash(salt + 151, i, k)), ps.duneHeightMin(), ps.duneHeightMax());
                best = Math.max(best, h * Math.sqrt(1 - d2)); // dome profile
            }
        }
        return (int) Math.round(best);
    }

    private static BlockState block(String ns, String path) {
        var b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(ns, path));
        return (b == null ? Blocks.AIR : b).defaultBlockState();
    }

    /** The feature: builds this chunk's part of any field around it. */
    public static class FieldFeature extends Feature<HoodooSettings> {

        public FieldFeature(Codec<HoodooSettings> codec) {
            super(codec);
        }

        @Override
        public boolean place(FeaturePlaceContext<HoodooSettings> ctx) {
            HoodooSettings set = ctx.config();
            var lay = set.layout();
            WorldGenLevel level = ctx.level();
            ChunkPos chunk = new ChunkPos(ctx.origin());
            List<Center> centers = near(level, chunk, 0);
            if (centers.isEmpty()) return false;
            ServerLevel server = level.getLevel();
            ChunkGenerator gen = server.getChunkSource().getGenerator();
            RandomState rs = server.getChunkSource().randomState();
            ChunkAccess c = level.getChunk(chunk.x, chunk.z);
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockState sand = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_sand")).defaultBlockState();
            BlockState stone = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_stone")).defaultBlockState();
            BlockState smooth = MarsSandstone.SMOOTH.get().defaultBlockState();
            BlockState cobble = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_cobblestone")).defaultBlockState();
            ChunkWriter w = new ChunkWriter(c);
            int mazeStart = set.mazeStart(), bowlStart = lay.radius() - lay.bowlWidth();
            double hw = set.details().windowWidth() / 2.0;
            int rectH = Math.max(0, set.details().windowHeight() - (int) Math.ceil(hw));
            boolean any = false;
            for (Center center : centers) {
                int plaza = plazaHeight(gen, level, rs, center.x(), center.z());
                int floor = plaza - lay.floorDrop();
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        int x = chunk.getMinBlockX() + lx, z = chunk.getMinBlockZ() + lz;
                        double dx = x - center.x(), dz = z - center.z();
                        double r = Math.sqrt(dx * dx + dz * dz);
                        if (r > lay.radius()) continue;
                        int natural = c.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                        int ground;
                        if (r < lay.plazaRadius()) {
                            ground = plaza;
                        } else if (r < mazeStart) {
                            double t = (r - lay.plazaRadius()) / Math.max(1, lay.slopeWidth());
                            ground = (int) Math.round(Mth.lerp(t, plaza, floor + floorBump(set, center.seedSalt(), x, z) * t));
                        } else if (r < bowlStart) {
                            ground = floorAt(set, center.seedSalt(), floor, x, z);
                        } else {
                            // The bowl: from the field floor back up to the natural ground.
                            double s = (r - bowlStart) / Math.max(1, lay.bowlWidth());
                            s = s * s * (3 - 2 * s);
                            ground = (int) Math.round(Mth.lerp(s, floorAt(set, center.seedSalt(), floor, x, z), natural));
                        }
                        Column col = null;
                        double[] warped = null;
                        if (r >= lay.plazaRadius()) {
                            warped = windWarp(center.seedSalt(), set, dx, dz, r);
                            col = column(center.seedSalt(), set, warped[0], warped[1], warped[2]);
                        }
                        // Clear everything above the ground (hills, old features), fill hollows below it.
                        for (int y = ground + 1; y <= natural; y++) {
                            if (!w.get(lx, y, lz).isAir()) w.set(lx, y, lz, air);
                        }
                        for (int y = Math.max(natural + 1, w.minY()); y < ground; y++) {
                            if (w.get(lx, y, lz).canBeReplaced()) w.set(lx, y, lz, stone);
                        }
                        if (r < lay.plazaRadius()) {
                            plazaColumn(w, lx, lz, set, center.seedSalt(), dx, dz, plaza, sand);
                        } else {
                            w.set(lx, ground, lz, sand);
                        }
                        // Sinkholes: carve this column wherever it falls inside one, from the floor down.
                        boolean sunk = false;
                        if (warped != null) {
                            var sk = set.sinkholes();
                            int sinkTop = floor + 2;
                            double reach = sk.radius() + sk.slope() + sk.funnelWidth() + sk.roughness() + sk.tilt() + 1;
                            for (Sink sink : sinksNear(center.seedSalt(), set, warped[0], warped[1], warped[2])) {
                                double fx = warped[0] - sink.x(), fz = warped[1] - sink.z();
                                if (fx * fx + fz * fz > reach * reach) continue;
                                int bottom = sinkBottom(gen, level, rs, set, center, sink);
                                for (int y = Math.max(ground, sinkTop); y > bottom; y--) {
                                    float h = SinkholeShape.height(y, sinkTop, bottom);
                                    double ox = warped[0] - (sink.x() + sink.leanX() * h), oz = warped[1] - (sink.z() + sink.leanZ() * h);
                                    float rad = SinkholeShape.radius(sk.radius(), sk.slope(), sk.funnelDepth(), sk.funnelWidth(), sk.roughness(),
                                            sink.phase(), y, sinkTop, bottom);
                                    if (ox * ox + oz * oz >= rad * rad) continue;
                                    if (!w.get(lx, y, lz).isAir()) w.set(lx, y, lz, air);
                                    if (y >= ground) sunk = true;
                                }
                            }
                        }
                        if (sunk) {
                            // The hole has taken the floor here: no rock stands on it.
                        } else if (col != null && col.top() > 0) {
                            int wave = bandWave(center.seedSalt(), set, dx, dz);
                            for (int h = 1; h <= col.top(); h++) {
                                int y = ground + h;
                                if (col.windowT() < hw && h >= col.windowBottom()) {
                                    int above = h - col.windowBottom() - rectH;
                                    if (above < 0 || col.windowT() * col.windowT() + above * above < hw * hw) continue;
                                }
                                w.set(lx, y, lz, band(y, wave, set, smooth, stone, cobble));
                            }
                        }
                        any = true;
                    }
                }
            }
            w.finish();
            return any;
        }
    }
}
