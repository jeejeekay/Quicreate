package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.boss.dredge.Dredge;
import IGoByJake.quicreate.boss.world.CrustPlan;
import IGoByJake.quicreate.worldgen.MoundedStructure;
import com.mojang.serialization.Codec;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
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
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Venus volcanoes: a cone of Venus stone round every Ancient Factory, the factory sunk in the lava lake in its
 * crater, and hallways and stairs carved through the mountain.
 * <p>The factory's jigsaw layout is worked out once ({@link #factoryLayout}); the volcano is centred on it, and the
 * factory is lowered so its roof is {@code submerge} blocks under the lava. quicreate:mounded's {@code volcano}
 * option lowers it the same way, stands it on dungeon block footings down to the lake bed and cases any lava
 * touching it in dungeon block. The only way in by foot is the entrance tube: from the lowest maze level straight
 * down to the door, deepslate inside, tinted glass windows where it runs through the lava. (The hazheat suit's lava
 * vision lets you dive in and find it faster.)
 * <p>Tunnels: halls laid out from the volcano's seed on a few levels. Each level is a set of rings (lanes) between the
 * crater and the outer slope, cut into cells. There is one true way in to the factory, the entrance tube, which opens
 * onto the inner lane of the lowest level; the halls are the cheapest routes from every way in at the foot (and from
 * stairs, crater openings and side rooms) to that mouth, so they merge as they go inward and funnel you there,
 * with a few short cuts between them. On the other levels the routes lead to the stair toward the lowest level. The
 * hallways round the mouth are lined with the factory's stone. The crater ring, just behind the crater wall above
 * the lava, opens into the crater in a few places, each onto a tiny ledge. Two levels go under the ground (never
 * under the lake), a couple sit above. The rock has thin magma veins (they light the tunnels; never on a floor) and
 * clumps of calorite ore.
 * <p>Every volcano is bent out of round (seeded: oval, lobes, wander), and everything in it follows the same bend.
 * Built in the raw generation step, like the hoodoo field; a cleanup pass at the end ({@link CleanupFeature}) clears
 * what later features put on the slopes or in the tunnels, and lays the Dredge's floor on the lake over the factory. All numbers: {@link VolcanoSettings}.
 */
public final class VolcanoField {

    private static final ResourceKey<StructureSet> FACTORY_SET =
            ResourceKey.create(Registries.STRUCTURE_SET, new ResourceLocation("cataclysm", "ancient_factory"));
    private static final ResourceKey<Structure> FACTORY =
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("cataclysm", "ancient_factory"));
    private static final ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> FEATURE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation("quicreate", "volcano_field"));
    public static final ResourceLocation VENUS = new ResourceLocation("ad_astra", "venus");

    private VolcanoField() {
    }

    /** The volcano settings from the data file (the defaults if it is missing). */
    public static VolcanoSettings settings(RegistryAccess access) {
        var f = access.registryOrThrow(Registries.CONFIGURED_FEATURE).get(FEATURE);
        return f != null && f.config() instanceof VolcanoSettings s ? s : VolcanoSettings.DEFAULT;
    }

    private static <K, V> java.util.Map<K, V> lru(int max) {
        return java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<K, V> e) {
                return size() > max;
            }
        });
    }

    private static final java.util.Map<Long, Integer> BASES = lru(256);
    private static final java.util.Map<Long, Object> CENTERS = lru(1024);
    private static final java.util.Map<Long, Object> LAYOUTS = lru(256);
    private static final java.util.Map<Long, Plan> PLANS = lru(16);
    private static final Object NONE = new Object();

    // ---- the factory ---------------------------------------------------------------------------------------------

    /**
     * Where an Ancient Factory ends up: boxes / door already lowered (roof submerge blocks under the lava), the
     * way the door faces, the door's floor, the volcano centre (the middle of the factory), the base height, the
     * lava surface and the deepest point of the lake bed.
     */
    public record FactoryLayout(List<BoundingBox> boxes, BoundingBox door, Direction facing, int doorY, int cx, int cz, int base, int lava, int bed) {
        public int roof() {
            int y = Integer.MIN_VALUE;
            for (BoundingBox b : boxes) y = Math.max(y, b.maxY());
            return y;
        }

        public int floor() {
            int y = Integer.MAX_VALUE;
            for (BoundingBox b : boxes) y = Math.min(y, b.minY());
            return y;
        }

        /** Horizontal distance from a point to the nearest factory box (0 inside one). */
        public double distance(double x, double z) {
            double best = Double.MAX_VALUE;
            for (BoundingBox b : boxes) {
                double dx = Math.max(Math.max(b.minX() - x, 0), x - b.maxX() - 1);
                double dz = Math.max(Math.max(b.minZ() - z, 0), z - b.maxZ() - 1);
                best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
            }
            return best;
        }
    }

    /**
     * The factory at a structure start chunk and its volcano, or null if it has no door. Works out the factory's
     * jigsaw layout (the same one quicreate:mounded builds), centres the volcano on it and lowers it under the
     * lava. Cached.
     */
    @Nullable
    public static FactoryLayout factoryLayout(RegistryAccess access, ChunkGenerator gen, RandomState rs, StructureTemplateManager templates,
                                              LevelHeightAccessor heights, long seed, ChunkPos chunk) {
        long key = seed * 31 + chunk.toLong() ^ ((long) System.identityHashCode(rs) << 21);
        Object known = LAYOUTS.get(key);
        if (known != null) return known instanceof FactoryLayout f ? f : null;
        FactoryLayout out = null;
        Structure s = access.registryOrThrow(Registries.STRUCTURE).get(FACTORY);
        if (s instanceof MoundedStructure m) {
            var ctx = new Structure.GenerationContext(access, gen, gen.getBiomeSource(), rs, templates, seed, chunk, heights, s.biomes()::contains);
            var built = m.buildInner(ctx).orElse(null);
            if (built != null && built.tunnel() != null && built.facing() != null && !built.pieces().isEmpty()) {
                VolcanoSettings set = settings(access);
                List<BoundingBox> boxes = new ArrayList<>();
                for (var p : built.pieces()) boxes.add(p.getBoundingBox());
                BoundingBox all = BoundingBox.encapsulatingBoxes(boxes).orElseThrow();
                int cx = (all.minX() + all.maxX() + 1) / 2, cz = (all.minZ() + all.maxZ() + 1) / 2;
                int base = baseHeight(gen, heights, rs, set, cx, cz);
                int lava = base + set.layout().lavaRise();
                int dy = lava - set.factory().submerge() - all.maxY();
                List<BoundingBox> moved = new ArrayList<>();
                for (BoundingBox b : boxes) moved.add(b.moved(0, dy, 0));
                BoundingBox door = built.tunnel().moved(0, dy, 0);
                int bed = Math.min(lava - set.layout().lakeDepth(), all.minY() + dy - set.factory().footing());
                out = new FactoryLayout(moved, door, built.facing(), door.minY(), cx, cz, base, lava, bed);
            }
        }
        LAYOUTS.put(key, out == null ? NONE : out);
        return out;
    }

    // ---- finding volcanoes ---------------------------------------------------------------------------------

    /**
     * A volcano: its centre, its seed, its factory, how far from the centre it can reach, and how high the land lies all round its
     * foot (the first free block, at so many places one after the other), for the ways in.
     */
    public record Center(int x, int z, int seedSalt, FactoryLayout factory, double reach, int[] foot) {
        /** How high the land lies at the foot, this way from the centre (in round coordinates). */
        int foot(double angle) {
            return foot[Math.floorMod((int) Math.round(angle / (Math.PI * 2) * foot.length), foot.length)];
        }
    }

    /** How many places round the foot that is; and how far past the foot a way in may still climb. */
    private static final int FOOT = 96, PAST = 14;

    /** The volcano's base height: the ground round its centre, from the terrain noise (the same before and after). */
    public static int baseHeight(ChunkGenerator gen, LevelHeightAccessor heights, RandomState random, VolcanoSettings set, int x, int z) {
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL) ^ ((long) System.identityHashCode(random) << 17);
        Integer cached = BASES.get(key);
        if (cached != null) return cached;
        int span = (int) (set.layout().radius() * 0.6);
        int[] h = new int[49];
        int n = 0;
        for (int gx = 0; gx < 7; gx++) {
            for (int gz = 0; gz < 7; gz++) {
                h[n++] = gen.getFirstOccupiedHeight(x - span + gx * span / 3, z - span + gz * span / 3, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
            }
        }
        Arrays.sort(h);
        int v = h[24] - 1;
        BASES.put(key, v);
        return v;
    }

    /** How far out the bent outline can reach, as a share of the round radius. */
    private static double maxStretch(VolcanoSettings set) {
        var l = set.layout();
        return 1 / Math.max(0.3, 1 - l.oval() - l.lobes()) + l.wander() / Math.max(1, l.radius());
    }

    /** Volcanoes reaching within {@code margin} blocks of this chunk. */
    public static List<Center> near(WorldGenLevel level, ChunkPos chunk, int margin) {
        return near(level.getLevel(), level, chunk, margin);
    }

    public static List<Center> near(ServerLevel server, LevelHeightAccessor level, ChunkPos chunk, int margin) {
        if (!server.dimension().location().equals(VENUS)) return new ArrayList<>();
        var state = server.getChunkSource().getGeneratorState();
        return near(server.registryAccess(), server.getChunkSource().getGenerator(), server.getChunkSource().randomState(),
                server.getStructureManager(), level, state.getLevelSeed(), state, chunk, margin);
    }

    public static List<Center> near(RegistryAccess access, ChunkGenerator gen, RandomState rs, StructureTemplateManager templates,
                                    LevelHeightAccessor level, long seed, @Nullable ChunkGeneratorStructureState state, ChunkPos chunk, int margin) {
        List<Center> out = new ArrayList<>();
        Holder<StructureSet> set = access.registryOrThrow(Registries.STRUCTURE_SET).getHolder(FACTORY_SET).orElse(null);
        if (set == null || !(set.value().placement() instanceof RandomSpreadStructurePlacement spread)) return out;
        Structure factory = access.registryOrThrow(Registries.STRUCTURE).get(FACTORY);
        if (factory == null) return out;
        VolcanoSettings vs = settings(access);
        double round = vs.layout().radius() * maxStretch(vs);
        int search = (int) round + 160 + margin;
        int reachChunks = (search + 15) >> 4;
        int spacing = spread.spacing();
        int cellX0 = Math.floorDiv(chunk.x - reachChunks, spacing), cellX1 = Math.floorDiv(chunk.x + reachChunks, spacing);
        int cellZ0 = Math.floorDiv(chunk.z - reachChunks, spacing), cellZ1 = Math.floorDiv(chunk.z + reachChunks, spacing);
        for (int cx = cellX0; cx <= cellX1; cx++) {
            for (int cz = cellZ0; cz <= cellZ1; cz++) {
                ChunkPos p = spread.getPotentialStructureChunk(seed, cx * spacing, cz * spacing);
                int mx = p.getMiddleBlockX(), mz = p.getMiddleBlockZ();
                double fx = Mth.clamp(mx, chunk.getMinBlockX(), chunk.getMaxBlockX()) - mx;
                double fz = Mth.clamp(mz, chunk.getMinBlockZ(), chunk.getMaxBlockZ()) - mz;
                if (fx * fx + fz * fz > (double) search * search) continue;
                long key = seed * 31 + p.toLong() ^ ((long) System.identityHashCode(rs) << 21);
                Object known = CENTERS.get(key);
                if (known == null) {
                    known = NONE;
                    if (state == null || spread.isStructureChunk(state, p.x, p.z)) {
                        int y = gen.getFirstOccupiedHeight(mx, mz, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                        var biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(mx), QuartPos.fromBlock(y), QuartPos.fromBlock(mz), rs.sampler());
                        if (factory.biomes().contains(biome)) {
                            FactoryLayout f = factoryLayout(access, gen, rs, templates, level, seed, p);
                            if (f != null) {
                                double reach = round;
                                for (BoundingBox b : f.boxes()) {
                                    for (int corner = 0; corner < 4; corner++) {
                                        double bx = (corner & 1) == 0 ? b.minX() : b.maxX() + 1, bz = (corner & 2) == 0 ? b.minZ() : b.maxZ() + 1;
                                        reach = Math.max(reach, Math.sqrt((bx - f.cx()) * (bx - f.cx()) + (bz - f.cz()) * (bz - f.cz())) + 4);
                                    }
                                }
                                Center c = new Center(f.cx(), f.cz(), (int) (seed ^ (p.x * 341873128712L) ^ (p.z * 132897987541L)), f, reach + PAST, new int[FOOT]);
                                for (int i = 0; i < FOOT; i++) {
                                    double a = i * Math.PI * 2 / FOOT, r = vs.layout().radius();
                                    double[] at = unbend(c, vs, Math.cos(a) * r, Math.sin(a) * r);
                                    c.foot()[i] = gen.getFirstFreeHeight(Mth.floor(at[0]), Mth.floor(at[1]), Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                                }
                                known = c;
                            }
                        }
                    }
                    CENTERS.put(key, known);
                }
                if (known instanceof Center c) {
                    double dx = Mth.clamp(c.x(), chunk.getMinBlockX(), chunk.getMaxBlockX()) - c.x();
                    double dz = Mth.clamp(c.z(), chunk.getMinBlockZ(), chunk.getMaxBlockZ()) - c.z();
                    if (dx * dx + dz * dz <= (c.reach() + margin) * (c.reach() + margin)) out.add(c);
                }
            }
        }
        return out;
    }

    /** True when a position is on or near a volcano (plus a margin). */
    public static boolean inField(WorldGenLevel level, BlockPos pos, int margin) {
        if (!level.getLevel().dimension().location().equals(VENUS)) return false;
        VolcanoSettings set = settings(level.getLevel().registryAccess());
        for (Center c : near(level, new ChunkPos(pos), margin)) {
            double[] w = bend(c, set, pos.getX() + 0.5, pos.getZ() + 0.5);
            double r = Math.sqrt(w[0] * w[0] + w[1] * w[1]);
            if (r <= set.layout().radius() + margin || c.factory().distance(pos.getX() + 0.5, pos.getZ() + 0.5) <= margin) return true;
        }
        return false;
    }

    /** The plans of the volcanoes within reach of a position (on or near the mountain). */
    static List<Plan> plansNear(ServerLevel server, BlockPos pos, int margin) {
        List<Plan> out = new ArrayList<>();
        if (!server.dimension().location().equals(VENUS)) return out;
        VolcanoSettings set = settings(server.registryAccess());
        for (Center c : near(server, server, new ChunkPos(pos), margin)) {
            double[] w = bend(c, set, pos.getX() + 0.5, pos.getZ() + 0.5);
            if (Math.sqrt(w[0] * w[0] + w[1] * w[1]) <= set.layout().radius() + margin) out.add(plan(c, set));
        }
        return out;
    }

    /** The halls of the volcano a position is in, or null when it isn't in any volcano's halls. */
    static Plan hallsAt(ServerLevel server, double x, double y, double z) {
        if (!server.dimension().location().equals(VENUS)) return null;
        VolcanoSettings set = settings(server.registryAccess());
        BlockPos pos = BlockPos.containing(x, y, z);
        for (Center c : near(server, server, new ChunkPos(pos), 0)) {
            Plan plan = plan(c, set);
            if (plan.cellAt(x, y, z) >= 0) return plan;
        }
        return null;
    }

    // ---- noise and the bend --------------------------------------------------------------------------------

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

    private static double wrap(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    /**
     * World position to "round" position relative to the centre: everything about a volcano is laid out round, and
     * this bend (seeded oval, lobes and local wander) is what makes it come out of round.
     */
    static double[] bend(Center c, VolcanoSettings set, double x, double z) {
        var l = set.layout();
        int salt = c.seedSalt();
        double dx = x - c.x(), dz = z - c.z();
        if (l.wander() > 0) {
            double wx = l.wander() * fbm(salt + 211, x / 45, z / 45), wz = l.wander() * fbm(salt + 213, x / 45, z / 45);
            dx += wx;
            dz += wz;
        }
        double ang = Math.atan2(dz, dx);
        double tilt = unit(hash(salt, 7, 11)) * Math.PI;
        double k = 1 + l.oval() * Math.cos(2 * (ang - tilt)) + l.lobes() * fbm(salt + 217, Math.cos(ang) * 1.6, Math.sin(ang) * 1.6);
        k = Math.max(0.3, k);
        return new double[]{dx / k, dz / k};
    }

    /** The world position of a round one: undoes the bend by a few rounds of correction. */
    private static double[] unbend(Center center, VolcanoSettings set, double tx, double tz) {
        double x = center.x() + tx, z = center.z() + tz;
        for (int it = 0; it < 6; it++) {
            double[] w = bend(center, set, x, z);
            x += tx - w[0];
            z += tz - w[1];
        }
        return new double[]{x, z};
    }

    /** A way in at the foot: the angle it lies at, where its stairs begin (on the halls' level) and where they come out on the land. */
    record WayIn(double a, double from, double to, int y0, int y1) {
    }

    /** How long the level bit at the head of those stairs is, and how many blocks they go for each one up. */
    private static final double LANDING = 4, STEP = 1.25;

    /** Somewhere on the inside of the crater, between the lava and the rim, one can stand on its infernal spire block; null if this throw missed. */
    @Nullable
    static BlockPos onTheInside(ServerLevel server, Plan plan, java.util.Random rnd) {
        var l = plan.set.layout();
        double a = rnd.nextDouble() * Math.PI * 2, r = l.lakeRadius() + 2 + rnd.nextDouble() * (l.rimRadius() - l.lakeRadius() - 3);
        double[] at = unbend(plan.center, plan.set, Math.cos(a) * r, Math.sin(a) * r);
        BlockPos p = BlockPos.containing(at[0], 0, at[1]);
        if (!server.hasChunkAt(p)) return null;
        p = server.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p);
        if (p.getY() <= plan.center.factory().lava() + 1 || !server.getFluidState(p).isEmpty()) return null;
        return server.getBlockState(p.below()).is(block("ad_astra", "infernal_spire_block").getBlock()) ? p : null;
    }

    /** For the tests: of each way in to the nearest volcano, where one steps onto its stairs from the land, and the hall it leads to. */
    public static List<BlockPos[]> waysIn(ServerLevel server, BlockPos near) {
        List<BlockPos[]> out = new ArrayList<>();
        VolcanoSettings set = settings(server.registryAccess());
        for (Center c : near(server, server, new ChunkPos(near), 0)) for (WayIn w : plan(c, set).waysIn) {
            double[] a = unbend(c, set, Math.cos(w.a) * (w.to + 2), Math.sin(w.a) * (w.to + 2)), b = unbend(c, set, Math.cos(w.a) * (w.from - 1), Math.sin(w.a) * (w.from - 1));
            out.add(new BlockPos[]{BlockPos.containing(a[0], w.y1, a[1]), BlockPos.containing(b[0], w.y0, b[1])});
        }
        return out;
    }

    /** Crater radius at a height above the base (the lake radius at and below the lava). */
    static double craterRadius(VolcanoSettings set, double up) {
        var l = set.layout();
        if (up <= l.lavaRise()) return l.lakeRadius();
        double t = (up - l.lavaRise()) / Math.max(1, l.height() - l.lavaRise());
        return l.lakeRadius() + t * (l.rimRadius() - l.lakeRadius());
    }

    /** Where the smooth outer slope is at a height above the base. */
    static double outerRadius(VolcanoSettings set, double up) {
        var l = set.layout();
        double rel = Mth.clamp(up / l.height(), 0, 1);
        double t = 1 - Math.pow(rel, 1 / l.profile());
        return l.rimRadius() + t * (l.radius() - l.rimRadius());
    }

    private static double rimBump(int salt, VolcanoSettings set, double ang) {
        return set.surface().rimNoise() * fbm(salt + 13, Math.cos(ang) * 4, Math.sin(ang) * 4);
    }

    /**
     * The rock top in a column; for the lake, the lake bed (a bowl, deepest at bed, shallow at the shore). (rx, rz)
     * is the round position, (x, z) the world one; natural is the land there.
     */
    static int top(Center c, VolcanoSettings set, double rx, double rz, double x, double z, int natural) {
        var l = set.layout();
        var s = set.surface();
        FactoryLayout f = c.factory();
        int salt = c.seedSalt();
        int base = f.base(), lava = f.lava();
        double r = Math.sqrt(rx * rx + rz * rz);
        double ang = Math.atan2(rz, rx);
        if (r > l.radius()) return natural;
        if (r <= l.lakeRadius()) {
            double q = r / l.lakeRadius();
            double bed = f.bed() + (lava - 1 - f.bed()) * q * q * q + 1.5 * fbm(salt + 51, x / 9, z / 9);
            // ledges along the shore, level with the lava: here two blocks deep, there four, and none in some places
            if (l.lakeRadius() - r < 1.6 + 5.5 * fbm(salt + 53, x / 7, z / 7) + 1.6 * fbm(salt + 57, x / 2.6, z / 2.6)) return lava;
            return Math.min(lava - 1, (int) Math.round(bed));
        }
        double rim = rimBump(salt, set, ang);
        if (r <= l.rimRadius()) {
            double t = (r - l.lakeRadius()) / Math.max(1, l.rimRadius() - l.lakeRadius());
            double wall = lava + t * (l.height() + rim - l.lavaRise()) + 1.5 * fbm(salt + 17, x / 9, z / 9);
            wall -= Math.max(0, 1 - (r - l.lakeRadius()) / 5) * (1.5 + 3 * fbm(salt + 59, x / 6, z / 6));        // broken down where it meets the lava, more here than there
            return Math.max(lava + 1, (int) Math.round(wall));
        }
        double t = Mth.clamp((r - l.rimRadius()) / Math.max(1, l.radius() - l.rimRadius()), 0, 1);
        double cone = l.height() * Math.pow(1 - t, l.profile());
        cone += rim * Math.pow(1 - t, 4);
        cone += s.noise() * fbm(salt + 19, x / s.noiseScale(), z / s.noiseScale());
        if (s.ridges() > 0) {
            double warp = 1.2 * fbm(salt + 23, x / 40, z / 40);
            double ridge = 1 - Math.abs(Math.sin(ang * s.ridges() / 2.0 + warp));
            cone += s.ridgeHeight() * ridge * ridge * ridge * Math.sin(Math.PI * Math.min(1, t * 1.15));
        }
        double y = base + cone;
        double edge = (r - (l.radius() - l.blend())) / l.blend();
        if (edge > 0) {
            double b = Mth.clamp(edge, 0, 1);
            b = b * b * (3 - 2 * b);
            y = Mth.lerp(b, y, natural);
        }
        return (int) Math.round(y);
    }

    /** The rock at (x, y, z): calorite clumps, magma veins (never on a floor), infernal spire lining and streaks, else Venus stone. */
    static int rockKind(int salt, VolcanoSettings set, double r, double x, int y, double z, int top, boolean floor) {
        var s = set.surface();
        var l = set.layout();
        boolean skin = r > l.rimRadius() && top - y < 2;
        if (!skin && s.calorite() > 0 && unit(hash(salt + 87, ((long) Mth.floor(x) >> 1) * 73856093L ^ (Mth.floor(z) >> 1), y >> 1)) < s.calorite()) return 3;
        if (!floor && s.magmaWidth() > 0 && magma(salt, s.magmaScale(), s.magmaWidth(), x, y, z)) return 2;
        if (r <= l.rimRadius() && top - y < s.lining() + 1.5 * fbm(salt + 29, x / 7 + y * 0.1, z / 7)) return 1;
        if (skin) return 0;
        double th = 0.9 - 2.2 * s.spireShare();
        return fbm(salt + 31, (x + y * 0.6) / s.spireScale(), (z + y * 0.8) / s.spireScale()) > th ? 1 : 0;
    }

    /**
     * A vein of magma: a line that wanders, swells into patches, runs thin, breaks off and goes on, with holes in it and
     * a few loose blocks beside it. About as much magma in all as an even line of this width, so the tunnels stay lit.
     */
    static boolean magma(int salt, double scale, double width, double x, int y, double z) {
        double ax = x + y * 0.45 + 5 * fbm(salt + 74, (x - y * 0.5) / 9, (z + y * 0.5) / 9);
        double az = z - y * 0.55 + 5 * fbm(salt + 75, (x + y * 0.5) / 9, (z - y * 0.5) / 9);
        double line = fbm(salt + 71, ax / scale, az / scale);
        if (Math.abs(line) > width * 5.7 + 0.1) return false;                // too far from any
        double off = Math.abs(line + 0.1 * fbm(salt + 72, (x + y) / 2.3, (z - y) / 2.3));
        double wide = width * (1.1 + 1.9 * fbm(salt + 73, (x - y) / 10, (z + y) / 10));
        double roll = unit(hash(salt + 76, Mth.floor(x) * 73856093L ^ Mth.floor(z) * 19349663L, y));
        return off < wide ? roll < 0.9 : wide > width * 0.4 && off < wide + width * 2.7 && roll < 0.04;
    }

    // ---- the tunnels -----------------------------------------------------------------------------------------

    private static final int ARC = 0, RADIAL = 1, CHAMBER = 2;

    /**
     * The factory's own stone (deepslate, blackstone, basalt) lines the hallways round the mouth of the entrance tube:
     * all of it within CREEP_FULL blocks of the mouth, none past CREEP. Magma veins and calorite are never covered.
     */
    private static final double CREEP = 26, CREEP_FULL = 6;

    /**
     * A piece of tunnel besides the maze, in round coordinates. ARC (a spiral stair when y0 != y1 or r0 != r1): from
     * angle a0 through da radians, radius r0 to r1, floor y0 to y1. RADIAL: straight along angle a0 from radius r0
     * (floor y0) to r1 (floor y1). CHAMBER: a domed hall at radius r0, angle a0, floor y0.
     */
    private record Piece(int type, double a0, double da, double r0, double r1, int y0, int y1, double hw, int h) {
    }

    /** A tiny ledge at the end of a crater opening (round coordinates): angle, floor height, crater face radius. */
    private record Ledge(double a, int floor, double face) {
    }

    /**
     * The entrance tube, in world coordinates: from (x0, z0) along (fx, fz) for length blocks. The floor ramps from
     * y0 at the door to y1 over the first ramp blocks (to the middle of the hall it opens onto), then stays level
     * through the hall, so it meets the hall floor exactly.
     */
    private record Tube(double x0, double z0, int fx, int fz, double length, double ramp, int y0, int y1, double hw, int h) {
        /** {along, perp, floor} of a column, or null if it is outside the tube (with a 1-block shell). */
        double[] at(double x, double z) {
            return at(x, z, 0.5);
        }

        /** As at(x, z), reaching back blocks behind the start (into the factory's doorway). */
        double[] at(double x, double z, double back) {
            double ex = x - x0, ez = z - z0;
            double along = ex * fx + ez * fz, perp = -ex * fz + ez * fx;
            if (along < -back || along > length + 0.5 || Math.abs(perp) > hw + 1) return null;
            double t = Mth.clamp(along / Math.max(1, ramp), 0, 1);
            return new double[]{along, perp, Math.round(Mth.lerp(t, y0, y1))};
        }
    }

    /**
     * One level of the maze, in round coordinates: rings (lanes) at the radii in lane, each cut into the same number
     * of cells (sectors, the first starting at angle a0). cell: the cell is dug; around[i][s]: the passage from
     * sector s to s + 1 along lane i is open; radial[i][s]: the passage from lane i to i + 1 in sector s is open.
     */
    static final class Level {
        final int y, kind;
        final double[] lane;
        final int sectors;
        final double a0;
        final boolean[][] cell, around, radial;

        Level(int y, int kind, double[] lane, int sectors, double a0) {
            this.y = y;
            this.kind = kind;
            this.lane = lane;
            this.sectors = sectors;
            this.a0 = a0;
            cell = new boolean[lane.length][sectors];
            around = new boolean[lane.length][sectors];
            radial = new boolean[lane.length][sectors];
            for (boolean[] row : cell) Arrays.fill(row, true);
        }

        double span() {
            return Math.PI * 2 / sectors;
        }

        double centre(int s) {
            return a0 + (s + 0.5) * span();
        }

        /** Position round the ring in sectors, 0 to sectors. */
        double pos(double ang) {
            double s = (ang - a0) / span();
            return s - Math.floor(s / sectors) * sectors;
        }

        int sectorOf(double ang) {
            return Math.min(sectors - 1, (int) Math.floor(pos(ang)));
        }

        int nearestLane(double r) {
            int best = 0;
            for (int i = 1; i < lane.length; i++) if (Math.abs(r - lane[i]) < Math.abs(r - lane[best])) best = i;
            return best;
        }
    }

    /** All the tunnels of one volcano: the maze levels, stairs and openings, the entrance tube and its mouth. */
    static final class Plan {
        final List<Level> levels;
        final List<Piece> pieces;
        final List<Ledge> ledges;
        final Tube tube;
        final double mouthX, mouthZ;
        final int salt;
        final VolcanoSettings set;
        final double hw;
        final int h;
        final Center center;
        final int clearLow, clearHigh;
        final int[] offset;            // first cell id of each level (ids run lane * sectors + sector within a level)
        final List<int[]> stairs;      // {cell id at the bottom, cell id at the top}
        final List<Integer> posts;     // the chambers' cells, where guards start
        final List<WayIn> waysIn;

        Plan(List<Level> levels, List<Piece> pieces, List<Ledge> ledges, Tube tube, Center center, VolcanoSettings set,
             int[] offset, List<int[]> stairs, List<Integer> posts, List<WayIn> waysIn) {
            this.waysIn = waysIn;
            this.posts = posts;
            this.levels = levels;
            this.offset = offset;
            this.stairs = stairs;
            this.pieces = pieces;
            this.ledges = ledges;
            this.tube = tube;
            this.mouthX = tube == null ? Double.NaN : tube.x0 + tube.fx * tube.length;
            this.mouthZ = tube == null ? Double.NaN : tube.z0 + tube.fz * tube.length;
            this.center = center;
            this.salt = center.seedSalt();
            this.set = set;
            this.hw = set.tunnels().width() / 2.0;
            this.h = set.tunnels().height();
            this.clearLow = center.factory().floor() - set.tunnels().height() - set.factory().keepClear();
            this.clearHigh = center.factory().roof() + set.factory().keepClear();
        }

        // ---- the halls as a graph of cells, for the guards (VolcanoGuards) ----

        int levelOf(int id) {
            for (int k = 0; k < levels.size(); k++) if (id < offset[k + 1]) return k;
            return -1;
        }

        boolean dug(int id) {
            int k = levelOf(id);
            if (k < 0) return false;
            Level lv = levels.get(k);
            int q = id - offset[k];
            return lv.cell[q / lv.sectors][q % lv.sectors];
        }

        /** The dug cell a position is in (or the nearest dug cell next to it), or -1 when not in the halls. */
        int cellAt(double x, double y, double z) {
            double[] w = bend(center, set, x, z);
            double r = Math.sqrt(w[0] * w[0] + w[1] * w[1]), ang = Math.atan2(w[1], w[0]);
            int bestK = -1;
            for (int k = 0; k < levels.size(); k++) {
                int dy = (int) Math.floor(y) - levels.get(k).y;
                if (dy >= -3 && dy <= h + 2 && (bestK < 0 || Math.abs(dy) < Math.abs((int) Math.floor(y) - levels.get(bestK).y))) bestK = k;
            }
            if (bestK < 0) return -1;
            Level lv = levels.get(bestK);
            int i = lv.nearestLane(r);
            if (Math.abs(r - lv.lane[i]) > set.tunnels().lanePitch()) return -1;
            int sct = lv.sectorOf(ang), n = lv.sectors;
            int best = -1;
            double bestD = Double.MAX_VALUE;
            for (int di = -1; di <= 1; di++) {
                int li = i + di;
                if (li < 0 || li >= lv.lane.length) continue;
                for (int ds = -1; ds <= 1; ds++) {
                    int sc = Math.floorMod(sct + ds, n);
                    if (!lv.cell[li][sc]) continue;
                    double ca = lv.centre(sc);
                    double ex = Math.cos(ca) * lv.lane[li] - w[0], ez = Math.sin(ca) * lv.lane[li] - w[1];
                    double d = ex * ex + ez * ez;
                    if (d < bestD) {
                        bestD = d;
                        best = offset[bestK] + li * n + sc;
                    }
                }
            }
            return best;
        }

        /** The dug cells joined to a cell: along its lane, across lanes, and up or down a stair. */
        List<Integer> links(int id) {
            return links(id, true);
        }

        List<Integer> links(int id, boolean stairsToo) {
            List<Integer> out = new ArrayList<>(4);
            int k = levelOf(id);
            if (k < 0) return out;
            Level lv = levels.get(k);
            int n = lv.sectors, q = id - offset[k], i = q / n, sct = q % n;
            int base = offset[k];
            if (lv.around[i][sct] && lv.cell[i][(sct + 1) % n]) out.add(base + i * n + (sct + 1) % n);
            int back = Math.floorMod(sct - 1, n);
            if (lv.around[i][back] && lv.cell[i][back]) out.add(base + i * n + back);
            if (i + 1 < lv.lane.length && lv.radial[i][sct] && lv.cell[i + 1][sct]) out.add(id + n);
            if (i > 0 && lv.radial[i - 1][sct] && lv.cell[i - 1][sct]) out.add(id - n);
            for (int[] st : stairsToo ? stairs : List.<int[]>of()) {
                if (st[0] == id) out.add(st[1]);
                else if (st[1] == id) out.add(st[0]);
            }
            return out;
        }

        /** World position of a cell's middle, on its floor. */
        BlockPos cellPos(int id) {
            int k = levelOf(id);
            Level lv = levels.get(k);
            int q = id - offset[k];
            double a = lv.centre(q % lv.sectors), r = lv.lane[q / lv.sectors];
            double[] at = unbend(Math.cos(a) * r, Math.sin(a) * r);
            return BlockPos.containing(at[0], lv.y, at[1]);
        }

        /** The world position of a round one. */
        private double[] unbend(double tx, double tz) {
            return VolcanoField.unbend(center, set, tx, tz);
        }

        /** The floor of the open part of a way in at this place (round coordinates), its stairs and the landing; or MIN_VALUE. */
        int stair(double rx, double rz) {
            double r = Math.sqrt(rx * rx + rz * rz), ang = Math.atan2(rz, rx);
            for (WayIn w : waysIn) {
                double da = wrap(ang - w.a), along = r * Math.cos(da), perp = Math.abs(r * Math.sin(da));
                if (Math.abs(da) > 1 || along < w.from || along > w.to + LANDING) continue;
                double t = Mth.clamp((along - w.from) / Math.max(1, w.to - w.from), 0, 1);
                if (perp < hw + 1.6 * t) return (int) Math.round(Mth.lerp(t, w.y0, w.y1));       // it widens toward its end
            }
            return Integer.MIN_VALUE;
        }

        /** From one of the crater openings just over the lava to the Dredge's floor on the lake; null if there is no such opening. */
        @Nullable
        CrustPlan.Causeway causeway() {
            int lava = center.factory().lava();
            for (Ledge l : ledges) {
                if (l.floor != lava + set.tunnels().craterRingAboveLava()) continue;
                double r = l.face - set.openings().ledgeDepth() - 0.5;
                double[] at = unbend(Math.cos(l.a) * r, Math.sin(l.a) * r);
                BlockPos c = CrustPlan.over(center.x(), lava, center.z());
                return new CrustPlan.Causeway(at[0] - c.getX() - 0.5, at[1] - c.getZ() - 0.5, l.floor - c.getY(), salt);
            }
            return null;
        }

        /** Breadth-first route to the nearest dug cell on level k (over stairs), or null. */
        List<Integer> routeToLevel(int from, int k, int limit) {
            java.util.Map<Integer, Integer> prev = new java.util.HashMap<>();
            java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
            prev.put(from, from);
            queue.add(from);
            int found = -1;
            while (!queue.isEmpty() && prev.size() < limit) {
                int q = queue.poll();
                if (levelOf(q) == k) {
                    found = q;
                    break;
                }
                for (int v : links(q)) {
                    if (prev.containsKey(v)) continue;
                    prev.put(v, q);
                    queue.add(v);
                }
            }
            if (found < 0 || found == from) return null;
            List<Integer> path = new ArrayList<>();
            for (int q = found; q != from; q = prev.get(q)) path.add(0, q);
            return path;
        }

        /** Every dug cell of level k. */
        List<Integer> cellsOf(int k) {
            List<Integer> out = new ArrayList<>();
            Level lv = levels.get(k);
            for (int q = 0; q < lv.lane.length * lv.sectors; q++) if (lv.cell[q / lv.sectors][q % lv.sectors]) out.add(offset[k] + q);
            return out;
        }

        /** Breadth-first route over the hall graph; the cells after from, up to to, or null when not joined. */
        List<Integer> route(int from, int to, int limit) {
            return route(from, to, limit, true);
        }

        List<Integer> route(int from, int to, int limit, boolean stairsToo) {
            java.util.Map<Integer, Integer> prev = new java.util.HashMap<>();
            java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
            prev.put(from, from);
            queue.add(from);
            while (!queue.isEmpty() && prev.size() < limit) {
                int q = queue.poll();
                if (q == to) break;
                for (int v : links(q, stairsToo)) {
                    if (prev.containsKey(v)) continue;
                    prev.put(v, q);
                    queue.add(v);
                }
            }
            if (!prev.containsKey(to)) return null;
            List<Integer> path = new ArrayList<>();
            for (int q = to; q != from; q = prev.get(q)) path.add(0, q);
            return path;
        }

        /** Horizontal distance from a point to the mouth of the entrance tube (where it opens into the maze). */
        double mouthDistance(double x, double z) {
            if (tube == null) return Double.MAX_VALUE;
            return Math.sqrt((x - mouthX) * (x - mouthX) + (z - mouthZ) * (z - mouthZ));
        }

        /** The carved spans of a column (world x, z): pairs {floor, ceiling}; returns how many ints were written. */
        int intervals(double x, double z, int[] out) {
            double[] w = bend(center, set, x, z);
            return intervals(w[0], w[1], x, z, out);
        }

        int intervals(double rx, double rz, double x, double z, int[] out) {
            int n = 0;
            double r = Math.sqrt(rx * rx + rz * rz);
            double ang = Math.atan2(rz, rx);
            boolean nearFactory = center.factory().distance(x, z) <= set.factory().keepClear();
            if (tube != null) {
                double[] tb = tube.at(x, z);
                if (tb != null && Math.abs(tb[1]) < tube.hw && tb[0] >= 0) {
                    out[n++] = (int) tb[2];
                    out[n++] = (int) tb[2] + tube.h - 1;
                }
            }
            // the maze
            for (Level lv : levels) {
                if (n + 2 > out.length) break;
                double s = lv.pos(ang);
                int j = Math.min(lv.sectors - 1, (int) Math.floor(s));
                boolean dug = false;
                double k = 0;
                int i = lv.nearestLane(r);
                double d = Math.abs(r - lv.lane[i]);
                if (d < hw) {
                    double off = (s - (j + 0.5)) * lv.span() * lv.lane[i];
                    if (lv.cell[i][j] && Math.abs(off) < hw) dug = true;
                    else if (lv.around[i][Math.floorMod((int) Math.floor(s - 0.5), lv.sectors)]) dug = true;
                    k = d / hw;
                }
                for (int q = 0; !dug && q + 1 < lv.lane.length; q++) {
                    if (r < lv.lane[q] || r > lv.lane[q + 1] || !lv.radial[q][j]) continue;
                    double perp = Math.abs(r * Math.sin(wrap(ang - lv.centre(j))));
                    if (perp < hw) {
                        dug = true;
                        k = perp / hw;
                    }
                }
                if (!dug) continue;
                int lo = lv.y, hi = lo + h - 1 - (int) (k * k * 2.2);
                if (nearFactory && hi >= clearLow && lo <= clearHigh) continue;
                out[n++] = lo;
                out[n++] = hi;
            }
            // stairs, ways in, crater openings, chambers
            for (Piece p : pieces) {
                if (n + 2 > out.length) break;
                int lo, hi;
                if (p.type == ARC) {
                    double len = Math.abs(p.da);
                    double u = p.da >= 0 ? ang - p.a0 : p.a0 - ang;
                    u = u - Math.floor(u / (Math.PI * 2)) * Math.PI * 2;
                    if (u > len) continue;
                    double t = u / len;
                    double d = Math.abs(r - Mth.lerp(t, p.r0, p.r1));
                    if (d >= p.hw) continue;
                    lo = (int) Math.floor(Mth.lerp(t, p.y0, p.y1));
                    double k = d / p.hw;
                    hi = lo + p.h - 1 - (int) (k * k * 2.2);
                } else if (p.type == RADIAL) {
                    double da = wrap(ang - p.a0);
                    double along = r * Math.cos(da), perp = Math.abs(r * Math.sin(da));
                    double a = Math.min(p.r0, p.r1), b = Math.max(p.r0, p.r1);
                    if (along < a || along > b || perp >= p.hw) continue;
                    double t = (along - p.r0) / (p.r1 - p.r0);
                    lo = (int) Math.round(Mth.lerp(Mth.clamp(t, 0, 1), p.y0, p.y1));
                    double k = perp / p.hw;
                    hi = lo + p.h - 1 - (int) (k * k * 1.6);
                } else {
                    double cx = Math.cos(p.a0) * p.r0, cz = Math.sin(p.a0) * p.r0;
                    double ex = rx - cx, ez = rz - cz;
                    double k = (ex * ex + ez * ez) / (p.hw * p.hw);
                    if (k >= 1) continue;
                    lo = p.y0;
                    hi = lo + (int) Math.round(p.h * Math.sqrt(1 - k));
                }
                if (hi < lo) continue;
                if (nearFactory && hi >= clearLow && lo <= clearHigh) continue;
                out[n++] = lo;
                out[n++] = hi;
            }
            return n;
        }

        /** Floor height of a crater ledge in this column (round coordinates), or MIN_VALUE. */
        int ledge(double rx, double rz, double x, double z) {
            var o = set.openings();
            double r = Math.sqrt(rx * rx + rz * rz);
            double ang = Math.atan2(rz, rx);
            for (Ledge l : ledges) {
                double da = wrap(ang - l.a);
                double along = r * Math.cos(da), perp = Math.abs(r * Math.sin(da));
                double edge = o.ledgeDepth() + 0.6 * fbm(salt + 61, x / 3, z / 3);
                if (perp < o.ledgeWidth() / 2 + 0.3 && along <= l.face + 0.5 && along >= l.face - edge) return l.floor;
            }
            return Integer.MIN_VALUE;
        }
    }

    static Plan plan(Center c, VolcanoSettings set) {
        long key = ((long) c.seedSalt() << 20) ^ c.factory().base() ^ ((long) set.hashCode() << 40);
        Plan p = PLANS.get(key);
        if (p != null) return p;
        p = buildPlan(c, set);
        PLANS.put(key, p);
        return p;
    }

    /** Opens the link between two neighbouring cells of a level (cell ids lane * sectors + sector). */
    private static void open(Level lv, int a, int b) {
        int n = lv.sectors;
        int ia = a / n, sa = a % n, ib = b / n, sb = b % n;
        if (ia == ib) {
            if ((sa + 1) % n == sb) lv.around[ia][sa] = true;
            else lv.around[ia][sb] = true;
        } else {
            lv.radial[Math.min(ia, ib)][sa] = true;
        }
    }

    /**
     * Lays out the volcano's tunnels from its seed: the maze levels (lanes and cells), stairs between them, the
     * entrance tube from the factory door to the inner lane of the lowest level, the ways in round the foot (into its
     * outer lane), crater openings and windows, chambers, then the halls: on each level the cheapest routes from all of
     * these to the level's root (the tube's mouth, or the stair toward the lowest level), so they funnel inward.
     */
    private static Plan buildPlan(Center c, VolcanoSettings set) {
        var l = set.layout();
        var t = set.tunnels();
        var o = set.openings();
        var hs = set.halls();
        FactoryLayout f = c.factory();
        int base = f.base();
        Random rnd = new Random(c.seedSalt() * 0x5DEECE66DL + 11);
        double hw = t.width() / 2.0;
        double edge = hw + 3;
        int ringUp = l.lavaRise() + t.craterRingAboveLava();
        // Levels: height above the base, the band of rock they fit in (round radii), kind (0 normal, 1 crater ring, 2 underground).
        List<int[]> spec = new ArrayList<>();       // {up, kind}
        List<double[]> bands = new ArrayList<>();   // {inner, outer}
        for (int u = t.underground(); u >= 1; u--) {
            spec.add(new int[]{-u * t.undergroundStep(), 2});
            bands.add(new double[]{l.lakeRadius() + 10 - edge, l.radius() - 24});
        }
        for (int up = t.firstLevel(); up < ringUp - t.levelStep() / 2; up += t.levelStep()) {
            double inner = Math.max(craterRadius(set, up + t.height()), l.lakeRadius()), outer = outerRadius(set, up + t.height());
            if (outer - inner < t.minWall()) continue;
            spec.add(new int[]{up, 0});
            bands.add(new double[]{inner, outer});
        }
        spec.add(new int[]{ringUp, 1});
        bands.add(new double[]{craterRadius(set, ringUp), outerRadius(set, ringUp + t.height())});
        for (int k = 1; k <= t.upperLevels(); k++) {
            int up = ringUp + k * t.levelStep();
            double inner = craterRadius(set, up + t.height()), outer = outerRadius(set, up + t.height());
            if (outer - inner < t.minWall() || up + t.height() > l.height() - 6) break;
            spec.add(new int[]{up, 0});
            bands.add(new double[]{inner, outer});
        }
        List<Level> levels = new ArrayList<>();
        for (int k = 0; k < spec.size(); k++) {
            double inner = bands.get(k)[0] + edge, outer = bands.get(k)[1] - edge;
            int m = Math.max(1, (int) Math.floor((outer - inner) / t.lanePitch()) + 1);
            double[] lane = new double[m];
            double start = m == 1 ? (inner + outer) / 2 : inner;
            for (int i = 0; i < m; i++) lane[i] = start + i * t.lanePitch();
            double mid = (lane[0] + lane[m - 1]) / 2;
            int sectors = Math.max(12, (int) Math.round(Math.PI * 2 * mid / t.cellLength()));
            levels.add(new Level(base + spec.get(k)[0], spec.get(k)[1], lane, sectors, rnd.nextDouble() * Math.PI * 2));
        }
        int first = -1;
        for (int k = 0; k < levels.size(); k++) {
            if (levels.get(k).kind != 2) {
                first = k;
                break;
            }
        }
        // The tube opens onto a level tube_depth below the ground floor (where the ways in are), so the way to the
        // factory leads down through the levels rather than starting where you came in.
        int entry = first;
        int mouth = first < 0 ? -1 : Math.max(0, first - t.tubeDepth());
        // Cell ids, and the cells the stairs must not take (ways in, the tube's mouth).
        int[] offset = new int[levels.size() + 1];
        for (int k = 0; k < levels.size(); k++) offset[k + 1] = offset[k] + levels.get(k).lane.length * levels.get(k).sectors;
        int cells = offset[levels.size()];
        boolean[] reserved = new boolean[cells];
        List<int[]> forced = new ArrayList<>();   // {cell a, cell b, kind 0 around / 1 radial / 2 stair, level, lane, sector}
        List<Piece> pieces = new ArrayList<>();
        List<Ledge> ledges = new ArrayList<>();
        List<Integer> enter = new ArrayList<>();      // the cells the ways in open onto
        // The entrance tube: straight out from the factory door to the inner lane of the mouth level.
        Tube tube = null;
        if (mouth >= 0) {
            Level lv = levels.get(mouth);
            BoundingBox d = f.door();
            int fx = f.facing().getStepX(), fz = f.facing().getStepZ();
            double px = (d.minX() + d.maxX() + 1) / 2.0, pz = (d.minZ() + d.maxZ() + 1) / 2.0;
            double halfAlong = fx != 0 ? (d.maxX() - d.minX() + 1) / 2.0 : (d.maxZ() - d.minZ() + 1) / 2.0;
            px += fx * halfAlong;
            pz += fz * halfAlong;
            double len = 0, endA = 0;
            while (len < 400) {
                double[] w = bend(c, set, px + fx * len, pz + fz * len);
                if (Math.sqrt(w[0] * w[0] + w[1] * w[1]) >= lv.lane[0]) {
                    endA = Math.atan2(w[1], w[0]);
                    break;
                }
                len++;
            }
            tube = new Tube(px, pz, fx, fz, len + hw + 2, len, f.doorY(), lv.y, set.factory().tubeWidth() / 2.0, set.factory().tubeHeight());
            // the lane passage the tube opens onto is always dug
            double s = lv.pos(endA);
            int pa = Math.floorMod((int) Math.floor(s - 0.5), lv.sectors), pb = (pa + 1) % lv.sectors;
            reserved[offset[mouth] + pa] = reserved[offset[mouth] + pb] = true;
            forced.add(new int[]{offset[mouth] + pa, offset[mouth] + pb, 0, mouth, 0, pa});
        }
        // Ways in round the foot: straight out from the outer lane of the lowest level, and then stairs, up or down, to where the
        // land really is there, so that every one of them comes out in the open. Of a few places next to each other it takes the one
        // with the fewest steps.
        List<WayIn> waysIn = new ArrayList<>();
        if (entry >= 0) {
            Level lv = levels.get(entry);
            int outerLane = lv.lane.length - 1;
            double from = rnd.nextDouble() * Math.PI * 2;
            for (int e = 0; e < o.entrances(); e++) {
                double a = from + (e + (rnd.nextDouble() - 0.5) * 0.5) * Math.PI * 2 / o.entrances();
                int s = lv.sectorOf(a);
                for (int d : new int[]{1, -1}) {
                    int other = Math.floorMod(lv.sectorOf(a) + d, lv.sectors);
                    if (Math.abs(c.foot(lv.centre(other)) - lv.y) < Math.abs(c.foot(lv.centre(s)) - lv.y)) s = other;
                }
                int way = offset[entry] + outerLane * lv.sectors + s;
                if (reserved[way]) continue;
                reserved[way] = true;
                double at = lv.centre(s), out = lv.lane[outerLane] + 1, most = l.radius() + PAST - LANDING;
                int land = c.foot(at), rise = (int) Mth.clamp(land - lv.y, -(most - out) / STEP, (most - out) / STEP);
                double from1 = Math.max(out, l.radius() - LANDING - Math.abs(rise) * STEP), to = from1 + Math.max(1, Math.abs(rise) * STEP);
                WayIn w = new WayIn(at, from1, to, lv.y, lv.y + rise);
                waysIn.add(w);
                pieces.add(new Piece(RADIAL, at, 0, lv.lane[outerLane] - hw, from1, lv.y, lv.y, hw, t.height()));
                pieces.add(new Piece(RADIAL, at, 0, from1, to, lv.y, lv.y + rise, hw, t.height()));
                pieces.add(new Piece(RADIAL, at, 0, to, to + LANDING, lv.y + rise, lv.y + rise, hw + 1.6, t.height()));
                enter.add(way);
            }
        }
        // Stairs: from each level up to the next, along a lane, over the cells it passes (which are left as rock).
        boolean[] blocked = new boolean[cells];
        for (int k = 0; k + 1 < levels.size(); k++) {
            Level a = levels.get(k), b = levels.get(k + 1);
            int rise = b.y - a.y;
            int made = 0;
            for (int attempt = 0; attempt < 80 && made < t.stairsPerLevel(); attempt++) {
                int i = rnd.nextInt(a.lane.length), j = rnd.nextInt(a.sectors);
                double r0 = a.lane[i];
                int i2 = b.nearestLane(r0);
                double r1 = b.lane[i2];
                if (Math.abs(r1 - r0) > t.lanePitch() * 0.6) continue;
                int dir = rnd.nextBoolean() ? 1 : -1;
                double a0 = a.centre(j);
                double need = rise / t.stairSlope() / ((r0 + r1) / 2);
                int j2 = b.sectorOf(a0 + dir * need);
                double da = wrap(b.centre(j2) - a0);
                if (da * dir < need * 0.9) {
                    j2 = Math.floorMod(j2 + dir, b.sectors);
                    da = wrap(b.centre(j2) - a0);
                }
                if (da * dir <= 0 || Math.abs(da) * Math.min(r0, r1) < rise) continue;
                int startCell = offset[k] + i * a.sectors + j, endCell = offset[k + 1] + i2 * b.sectors + j2;
                if (blocked[startCell] || blocked[endCell]) continue;
                // the cells the stair passes over (in its level) and under (in the next) are left as rock
                List<Integer> pass = new ArrayList<>();
                int jEnd = a.sectorOf(a0 + da);
                for (int s = Math.floorMod(j + dir, a.sectors), guard = 0; guard < a.sectors; s = Math.floorMod(s + dir, a.sectors), guard++) {
                    pass.add(offset[k] + i * a.sectors + s);
                    if (s == jEnd) break;
                }
                int jStart = b.sectorOf(a0);
                for (int s = jStart, guard = 0; s != j2 && guard < b.sectors; s = Math.floorMod(s + dir, b.sectors), guard++) {
                    pass.add(offset[k + 1] + i2 * b.sectors + s);
                }
                boolean ok = !pass.contains(startCell) && !pass.contains(endCell);
                for (int q : pass) if (reserved[q] || blocked[q]) ok = false;
                if (!ok) continue;
                for (int q : pass) blocked[q] = true;
                reserved[startCell] = reserved[endCell] = true;
                forced.add(new int[]{startCell, endCell, 2, k, i, j});
                pieces.add(new Piece(ARC, a0, da, r0, r1, a.y, b.y, hw, t.height()));
                made++;
            }
        }
        // Every level's halls are routes to one root: on the lowest level the tube's mouth, on the others the stair
        // that leads toward the lowest level. The ways in, the other stairs, the crater openings and windows, and a few
        // chambers (side rooms) are the targets; each gets the cheapest route to the root over randomly weighted cell
        // links, so the routes merge as they go in, like streams into a river, and everything leads to the factory.
        List<List<Integer>> targets = new ArrayList<>();
        int[] tubeLink = null;
        int[] rootCell = new int[levels.size()];
        Arrays.fill(rootCell, -1);
        for (int k = 0; k < levels.size(); k++) targets.add(new ArrayList<>());
        for (int[] e : forced) {
            if (e[2] == 0) {                       // the tube's mouth: the lane passage it opens onto
                rootCell[mouth] = e[0];
                targets.get(mouth).add(e[1]);
                tubeLink = new int[]{e[0], e[1]};
                continue;
            }
            int k = e[3];                          // a stair from level k up to k + 1
            targets.get(k).add(e[0]);
            targets.get(k + 1).add(e[1]);
            if (k + 1 > mouth && rootCell[k + 1] < 0) rootCell[k + 1] = e[1];
            if (k < mouth && rootCell[k] < 0) rootCell[k] = e[0];
        }
        if (entry >= 0) targets.get(entry).addAll(enter);
        // Crater openings from the crater ring's inner lane, and windows from the upper levels, each with a ledge.
        for (int k = 0; k < levels.size(); k++) {
            Level lv = levels.get(k);
            int up = lv.y - base;
            int count = lv.kind == 1 ? o.craterOpenings() : up > ringUp ? o.windows() : 0;
            double face = craterRadius(set, up);
            if (rootCell[k] < 0 || lv.lane[0] - face > 24) continue;
            for (int w = 0; w < count; w++) {
                int sct = Math.floorMod(lv.sectors * w / Math.max(1, count) + rnd.nextInt(Math.max(1, lv.sectors / Math.max(1, count))), lv.sectors);
                if (blocked[offset[k] + sct]) continue;
                double a = lv.centre(sct);
                pieces.add(new Piece(RADIAL, a, 0, face - 1.5, lv.lane[0] + 1, lv.y, lv.y, 1.6, 4));
                ledges.add(new Ledge(a, lv.y, face - 1));
                targets.get(k).add(offset[k] + sct);
            }
        }
        // Chambers: side rooms (guard posts) off the routes.
        List<Integer> posts = new ArrayList<>();
        double cr = Math.min(o.chamberRadius(), t.lanePitch() - hw);
        for (int k = 0; k < levels.size(); k++) {
            Level lv = levels.get(k);
            if (rootCell[k] < 0 || cr < hw + 1) continue;
            for (int ch = 0; ch < o.chambers(); ch++) {
                int i = rnd.nextInt(lv.lane.length), sct = rnd.nextInt(lv.sectors);
                int id = offset[k] + i * lv.sectors + sct;
                if (blocked[id]) continue;
                pieces.add(new Piece(CHAMBER, lv.centre(sct), 0, lv.lane[i], lv.lane[i], lv.y, lv.y, cr, t.height() + 2));
                targets.get(k).add(id);
                posts.add(id);
            }
        }
        for (int k = 0; k < levels.size(); k++) {
            Level lv = levels.get(k);
            for (boolean[] row : lv.cell) Arrays.fill(row, false);
            if (rootCell[k] < 0) continue;
            int m = lv.lane.length, n = lv.sectors, size = m * n;
            int root = rootCell[k] - offset[k];
            int[] prev = routes(lv, rnd, t.lanePitch(), blocked, offset[k], root, 1);
            lv.cell[root / n][root % n] = true;
            for (int target : targets.get(k)) {
                int q = target - offset[k];
                if (q < 0 || q >= size || (q != root && prev[q] < 0)) continue;
                lv.cell[q / n][q % n] = true;
                // walk back toward the root until this route joins one already dug
                while (q != root) {
                    int p = prev[q];
                    if (p < 0) break;
                    open(lv, p, q);
                    boolean joined = lv.cell[p / n][p % n];
                    lv.cell[p / n][p % n] = true;
                    if (joined) break;
                    q = p;
                }
            }
            // second routes: laid with fresh costs that make dug halls dear, so they run beside the first ones as a
            // parallel way in, meeting them again nearer the root
            int[] alt = routes(lv, rnd, t.lanePitch(), blocked, offset[k], root, 4);
            for (int target : targets.get(k)) {
                int q = target - offset[k];
                if (rnd.nextDouble() >= hs.alternates() || q < 0 || q >= size) continue;
                for (int guard = 0; q != root && guard < size; guard++) {
                    int p = alt[q];
                    if (p < 0) break;
                    open(lv, p, q);
                    lv.cell[p / n][p % n] = true;
                    q = p;
                }
            }
            if (k == mouth && tubeLink != null) open(lv, tubeLink[0] - offset[k], tubeLink[1] - offset[k]);
            // dead ends: short spurs off the halls into rock, going nowhere
            List<Integer> dug = new ArrayList<>();
            for (int q = 0; q < size; q++) if (lv.cell[q / n][q % n]) dug.add(q);
            int spurs = Math.round(dug.size() * hs.deadEnds());
            for (int sp = 0; sp < spurs && !dug.isEmpty(); sp++) {
                int q = dug.get(rnd.nextInt(dug.size()));
                int len = 2 + rnd.nextInt(Math.max(1, hs.deadEndLength() - 1));
                for (int st = 0; st < len; st++) {
                    int i = q / n, sct = q % n;
                    int[] nb = {i * n + (sct + 1) % n, i * n + Math.floorMod(sct - 1, n), i + 1 < m ? q + n : -1, i > 0 ? q - n : -1};
                    List<Integer> free = new ArrayList<>();
                    for (int v : nb) if (v >= 0 && !lv.cell[v / n][v % n] && !blocked[offset[k] + v]) free.add(v);
                    if (free.isEmpty()) break;
                    int v = free.get(rnd.nextInt(free.size()));
                    open(lv, q, v);
                    lv.cell[v / n][v % n] = true;
                    q = v;
                }
            }
            // a few short cuts between neighbouring halls
            for (int q = 0; q < size; q++) {
                int i = q / n, sct = q % n;
                if (!lv.cell[i][sct]) continue;
                if (lv.cell[i][(sct + 1) % n] && !lv.around[i][sct] && rnd.nextDouble() < hs.loops()) lv.around[i][sct] = true;
                if (i + 1 < m && lv.cell[i + 1][sct] && !lv.radial[i][sct] && rnd.nextDouble() < hs.loops()) lv.radial[i][sct] = true;
            }
        }
        List<int[]> stairs = new ArrayList<>();
        for (int[] e : forced) if (e[2] == 2) stairs.add(new int[]{e[0], e[1]});
        return new Plan(levels, pieces, ledges, tube, c, set, offset, stairs, posts, waysIn);
    }

    /**
     * Cheapest routes over a level's cell links to its root, with random costs (along a lane its cell length, across
     * lanes the lane pitch, each times 1 to 1.8); stepping onto a cell already dug costs dug times more. Returns
     * each cell's next cell toward the root (-1 where none).
     */
    private static int[] routes(Level lv, Random rnd, int pitch, boolean[] blocked, int offset, int root, double dug) {
        int m = lv.lane.length, n = lv.sectors, size = m * n;
        double[] wa = new double[size], wr = new double[size];
        for (int q = 0; q < size; q++) {
            wa[q] = lv.span() * lv.lane[q / n] * (1 + 0.8 * rnd.nextDouble());
            wr[q] = pitch * (1 + 0.8 * rnd.nextDouble());
        }
        double[] dist = new double[size];
        int[] prev = new int[size];
        Arrays.fill(dist, Double.MAX_VALUE);
        Arrays.fill(prev, -1);
        dist[root] = 0;
        java.util.PriorityQueue<double[]> queue = new java.util.PriorityQueue<>((x, y) -> Double.compare(x[0], y[0]));
        queue.add(new double[]{0, root});
        while (!queue.isEmpty()) {
            double[] top = queue.poll();
            int q = (int) top[1];
            if (top[0] > dist[q]) continue;
            int i = q / n, sct = q % n;
            int[] nb = {i * n + (sct + 1) % n, i * n + Math.floorMod(sct - 1, n), i + 1 < m ? q + n : -1, i > 0 ? q - n : -1};
            double[] cost = {wa[q], wa[i * n + Math.floorMod(sct - 1, n)], i + 1 < m ? wr[q] : 0, i > 0 ? wr[q - n] : 0};
            for (int d = 0; d < 4; d++) {
                int v = nb[d];
                if (v < 0 || blocked[offset + v]) continue;
                double nd = dist[q] + cost[d] * (lv.cell[v / n][v % n] ? dug : 1);
                if (nd < dist[v]) {
                    dist[v] = nd;
                    prev[v] = q;
                    queue.add(new double[]{nd, v});
                }
            }
        }
        return prev;
    }

    // ---- building -----------------------------------------------------------------------------------------------

    private static BlockState block(String ns, String path) {
        var b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(ns, path));
        return (b == null ? Blocks.AIR : b).defaultBlockState();
    }

    /** The volcano itself: raw generation, before any other feature. */
    public static class FieldFeature extends Feature<VolcanoSettings> {

        public FieldFeature(Codec<VolcanoSettings> codec) {
            super(codec);
        }

        @Override
        public boolean place(FeaturePlaceContext<VolcanoSettings> ctx) {
            VolcanoSettings set = ctx.config();
            var l = set.layout();
            var fs = set.factory();
            WorldGenLevel level = ctx.level();
            ChunkPos chunk = new ChunkPos(ctx.origin());
            List<Center> centers = near(level, chunk, 0);
            if (centers.isEmpty()) return false;
            ChunkAccess c = level.getChunk(chunk.x, chunk.z);
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockState lavaBlock = Blocks.LAVA.defaultBlockState();
            BlockState[] rock = {block("ad_astra", "venus_stone"), block("ad_astra", "infernal_spire_block"), Blocks.MAGMA_BLOCK.defaultBlockState(),
                    block("ad_astra", "venus_calorite_ore")};
            BlockState tubeFloor = Blocks.POLISHED_DEEPSLATE.defaultBlockState(), tubeWall = Blocks.DEEPSLATE_TILES.defaultBlockState();
            BlockState tubeRoof = Blocks.DEEPSLATE_BRICKS.defaultBlockState(), glass = Blocks.TINTED_GLASS.defaultBlockState();
            // The factory's own stone, lining the hallways round the tube's mouth (walls, then floors).
            BlockState[] factoryWall = {Blocks.DEEPSLATE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                    Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
                    Blocks.POLISHED_BASALT.defaultBlockState(), Blocks.POLISHED_DEEPSLATE.defaultBlockState()};
            BlockState[] factoryFloor = {Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
                    Blocks.POLISHED_BLACKSTONE.defaultBlockState()};
            ChunkWriter w = new ChunkWriter(c);
            int[] iv = new int[64];
            int[][] niv = new int[4][64];
            int[] nn = new int[4];
            boolean any = false;
            for (Center center : centers) {
                FactoryLayout f = center.factory();
                int base = f.base();
                int lava = f.lava();
                Plan plan = plan(center, set);
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        int x = chunk.getMinBlockX() + lx, z = chunk.getMinBlockZ() + lz;
                        double cx = x + 0.5, cz = z + 0.5;
                        double[] rw = bend(center, set, cx, cz);
                        double r = Math.sqrt(rw[0] * rw[0] + rw[1] * rw[1]);
                        double[] tb = plan.tube == null ? null : plan.tube.at(cx, cz);
                        int stair = r < l.radius() - 40 ? Integer.MIN_VALUE : plan.stair(rw[0], rw[1]);
                        if (r > l.radius() && tb == null) {
                            if (stair != Integer.MIN_VALUE) {                      // the head of a way in, out in the land
                                int up = Math.max(c.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz), stair + set.tunnels().height());
                                for (int y = stair; y <= up; y++) w.set(lx, y, lz, air);
                                if (!w.get(lx, stair - 1, lz).isAir()) w.set(lx, stair - 1, lz, rock[1]);
                                any = true;
                            }
                            continue;
                        }
                        int natural = c.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                        int top = top(center, set, rw[0], rw[1], cx, cz, natural);
                        boolean lake = r <= l.lakeRadius();
                        int n = plan.intervals(rw[0], rw[1], cx, cz, iv);
                        int ledge = plan.ledge(rw[0], rw[1], cx, cz);
                        // How far the factory's stone has crept here: none past CREEP blocks from the tube's mouth, all of it there.
                        double creep = Mth.clamp(1 - (plan.mouthDistance(cx, cz) - CREEP_FULL) / (CREEP - CREEP_FULL), 0, 1);
                        if (creep > 0) {
                            for (int k = 0; k < 4; k++) {
                                double ox = cx + (k == 0 ? 1 : k == 1 ? -1 : 0), oz = cz + (k == 2 ? 1 : k == 3 ? -1 : 0);
                                double[] nw = bend(center, set, ox, oz);
                                nn[k] = plan.intervals(nw[0], nw[1], ox, oz, niv[k]);
                            }
                        }
                        int low = Math.min(natural, base) - 3;
                        if (lake) low = Math.min(low, top - 2);
                        for (int i = 0; i < n; i += 2) low = Math.min(low, iv[i] - 2);
                        int high = Math.max(Math.max(natural, top), lake ? lava : top);
                        if (tb != null) {
                            low = Math.min(low, (int) tb[2] - 2);
                            high = Math.max(high, (int) tb[2] + fs.tubeHeight() + 1);
                        }
                        if (r > l.radius()) {
                            // Only the tube reaches past the foot (it never should, but stay safe).
                            low = (int) tb[2] - 1;
                            high = (int) tb[2] + fs.tubeHeight();
                        }
                        for (int y = low; y <= high; y++) {
                            boolean carved = false, floor = false;
                            for (int i = 0; i < n; i += 2) {
                                if (y >= iv[i] && y <= iv[i + 1]) carved = true;
                                if (y + 1 == iv[i]) floor = true;
                            }
                            // The stairs of a way in lie open to the sky once there is little left over them, and are of another rock.
                            boolean step = stair != Integer.MIN_VALUE && y == stair - 1;
                            if (stair != Integer.MIN_VALUE && y >= stair && top - stair <= set.tunnels().height() + 2) carved = true;
                            BlockState s;
                            boolean solid = r <= l.radius() && (y <= top || step && y <= top + 3 || (ledge != Integer.MIN_VALUE && (y == ledge - 1 || y == ledge - 2)));
                            if (carved) {
                                s = air;
                            } else if (tb != null && isTubeShell(tb, y, fs)) {
                                // The tube's shell: deepslate, with tinted glass windows where it runs through the lava.
                                int fl = (int) tb[2];
                                boolean inLava = lake && y > top && y <= lava;
                                boolean windowRow = Math.floorMod((int) Math.floor(tb[0]), fs.windowEvery()) == 0;
                                if (y == fl - 1) s = tubeFloor;
                                else if (y == fl + fs.tubeHeight()) s = inLava && windowRow && Math.abs(tb[1]) < 1.5 ? glass : tubeRoof;
                                else s = inLava && windowRow && y > fl && y < fl + fs.tubeHeight() - 1 ? glass : tubeWall;
                            } else if (solid) {
                                int kind = rockKind(center.seedSalt(), set, r, cx, y, cz, top, floor || y == top);
                                s = rock[step ? 1 : kind];
                                if (!step && creep > 0 && kind <= 1) {
                                    boolean ceiling = false, wall = false;
                                    for (int i = 0; i < n; i += 2) if (y - 1 == iv[i + 1]) ceiling = true;
                                    for (int k = 0; k < 4 && !wall; k++) {
                                        for (int i = 0; i < nn[k]; i += 2) if (y >= niv[k][i] && y <= niv[k][i + 1]) wall = true;
                                    }
                                    if (floor || ceiling || wall) {
                                        long h = hash(center.seedSalt() + 313, (long) x * 73856093L ^ (long) z * 19349663L, y);
                                        // walls first, floors a little later: they need a bit more creep to turn
                                        double need = floor ? creep * creep : creep;
                                        if (unit(h) < need) {
                                            int pick = (int) ((h >>> 40) & 0xFFFF);
                                            s = floor ? factoryFloor[pick % factoryFloor.length] : factoryWall[pick % factoryWall.length];
                                        }
                                    }
                                }
                            } else if (lake && y <= lava && y > top) {
                                s = lavaBlock;
                            } else {
                                s = air;
                            }
                            if (w.get(lx, y, lz) != s) w.set(lx, y, lz, s);
                        }
                        any = true;
                    }
                }
            }
            w.finish();
            return any;
        }

        private static boolean isTubeShell(double[] tb, int y, VolcanoSettings.Factory fs) {
            if (tb[0] < 0) return false;
            int fl = (int) tb[2];
            double hw = fs.tubeWidth() / 2.0;
            double p = Math.abs(tb[1]);
            if (y < fl - 1 || y > fl + fs.tubeHeight()) return false;
            if (y == fl - 1 || y == fl + fs.tubeHeight()) return p <= hw + 1;
            return p >= hw && p <= hw + 1;
        }
    }

    /**
     * Last step on Venus: clears what later features put on a volcano's outer slope (spires, pillars, mushrooms) and
     * anything left in the tunnels. The crater and the factory are left alone.
     */
    public static class CleanupFeature extends Feature<NoneFeatureConfiguration> {

        /** How far the tube's clearing reaches back past its start, into the factory's doorway. */
        private static final double DOORWAY = 6;

        public CleanupFeature(Codec<NoneFeatureConfiguration> codec) {
            super(codec);
        }

        /** Rock the volcano or the planet put there (not the factory's own blocks). */
        private static boolean natural(BlockState b) {
            var id = ForgeRegistries.BLOCKS.getKey(b.getBlock());
            return !b.getFluidState().isEmpty() || b.is(Blocks.MAGMA_BLOCK)
                    || (id != null && (id.getNamespace().equals("ad_astra") || id.getPath().startsWith("radrock")));
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.level();
            ChunkPos chunk = new ChunkPos(ctx.origin());
            List<Center> centers = near(level, chunk, 0);
            if (centers.isEmpty()) return false;
            VolcanoSettings set = settings(level.getLevel().registryAccess());
            var l = set.layout();
            BlockState air = Blocks.AIR.defaultBlockState();
            ChunkWriter w = new ChunkWriter(level.getChunk(chunk.x, chunk.z));
            int[] iv = new int[64];
            boolean any = false;
            for (Center center : centers) {
                Plan plan = plan(center, set);
                FactoryLayout f = center.factory();
                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        double cx = chunk.getMinBlockX() + lx + 0.5, cz = chunk.getMinBlockZ() + lz + 0.5;
                        double[] rw = bend(center, set, cx, cz);
                        double r = Math.sqrt(rw[0] * rw[0] + rw[1] * rw[1]);
                        // The entrance tube is kept open the whole way into the factory's doorway: features placed
                        // after the carve (pillars, spires) or rock left in the doorway used to wall it off. Inside the
                        // factory's own boxes only natural rock is cleared (Venus stone, ores, magma, lava), never the
                        // factory's blocks.
                        if (plan.tube != null) {
                            double[] tb = plan.tube.at(cx, cz, DOORWAY);
                            if (tb != null && Math.abs(tb[1]) < plan.tube.hw()) {
                                boolean inFactory = f.distance(cx, cz) <= 0.5;
                                int fl = (int) tb[2];
                                for (int y = fl; y < fl + plan.tube.h(); y++) {
                                    BlockState b = w.get(lx, y, lz);
                                    if (b.isAir() || (inFactory && !natural(b))) continue;
                                    w.set(lx, y, lz, air);
                                    any = true;
                                }
                            }
                        }
                        int stair = r < l.radius() - 40 || r > l.radius() + PAST + 2 ? Integer.MIN_VALUE : plan.stair(rw[0], rw[1]);
                        if (stair != Integer.MIN_VALUE && top(center, set, rw[0], rw[1], cx, cz, f.base()) - stair <= set.tunnels().height() + 2) {
                            for (int y = stair; y <= stair + 24; y++) if (!w.get(lx, y, lz).isAir()) {
                                w.set(lx, y, lz, air);
                                any = true;
                            }
                        }
                        if (r > l.radius() - l.blend() || r <= l.lakeRadius()) continue;
                        if (f.distance(cx, cz) <= set.factory().keepClear() + 2) continue;
                        if (r > l.rimRadius() + 2) {
                            int top = top(center, set, rw[0], rw[1], cx, cz, f.base());
                            for (int y = top + 1; y <= top + 40; y++) {
                                if (!w.get(lx, y, lz).isAir()) {
                                    w.set(lx, y, lz, air);
                                    any = true;
                                }
                            }
                        }
                        int n = plan.intervals(rw[0], rw[1], cx, cz, iv);
                        for (int i = 0; i < n; i += 2) {
                            for (int y = iv[i]; y <= iv[i + 1]; y++) {
                                if (!w.get(lx, y, lz).isAir()) {
                                    w.set(lx, y, lz, air);
                                    any = true;
                                }
                            }
                        }
                    }
                }
                if (breachRoof(w, chunk, f, center.seedSalt())) any = true;
                if (crust(w, chunk, f, plan)) any = true;
            }
            w.finish();
            for (Center center : centers) {                        // and what lives under it
                BlockPos home = CrustPlan.over(center.x(), center.factory().lava(), center.z());
                if (new ChunkPos(home).equals(chunk)) Dredge.lay(level, home);
            }
            return any;
        }

        /** The Dredge's floor on the lake, right over the factory, and what is left of the way to it. */
        private static boolean crust(ChunkWriter w, ChunkPos chunk, FactoryLayout f, Plan plan) {
            CrustPlan.Causeway way = plan.causeway();
            BlockPos c = CrustPlan.over(f.cx(), f.lava(), f.cz());
            boolean any = false;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = chunk.getMinBlockX() + lx - c.getX(), z = chunk.getMinBlockZ() + lz - c.getZ();
                boolean floor = Math.sqrt(x * x + z * z) <= CrustPlan.RADIUS;
                for (int y = -4; y <= 9; y++) {
                    BlockState s = floor && y < -1 || y < -3 ? null : way == null ? CrustPlan.at(x, y, z) : CrustPlan.at(x, y, z, way.angle);
                    if (s == null || s.isAir() || !s.getFluidState().isEmpty()) s = way == null || floor ? null : way.at(x, y, z);
                    if (s == null) continue;
                    w.set(lx, c.getY() + y, lz, s);
                    any = true;
                }
            }
            return any;
        }

        /** How many ways in through the factory roof each volcano gets (some may land on solid floor and be skipped). */
        private static final int ROOF_BREACHES = 5;

        /**
         * Ways in from above for a player in a heat suit: a few 3x3 shafts through the dungeon-block roof (and the
         * casing over it) made of plain deepslate, down to the first room under them. The spots are worked out the
         * same way in every chunk; each chunk only builds the ones that lie wholly inside it.
         */
        private static boolean breachRoof(ChunkWriter w, ChunkPos chunk, FactoryLayout f, int salt) {
            BlockState deepslate = Blocks.DEEPSLATE.defaultBlockState();
            boolean any = false;
            int found = 0;
            for (int i = 0; i < 40 && found < ROOF_BREACHES && !f.boxes().isEmpty(); i++) {
                BoundingBox b = f.boxes().get((int) (unit(hash(salt, 7001, i)) * f.boxes().size()));
                if (b.getXSpan() < 9 || b.getZSpan() < 9) continue;
                int x = b.minX() + 3 + (int) (unit(hash(salt, 7002, i)) * (b.getXSpan() - 6));
                int z = b.minZ() + 3 + (int) (unit(hash(salt, 7003, i)) * (b.getZSpan() - 6));
                int mx = Math.floorMod(x, 16), mz = Math.floorMod(z, 16);
                if (mx < 1 || mx > 14 || mz < 1 || mz > 14) continue;
                found++;
                if (SectionPos.blockToSectionCoord(x) != chunk.x || SectionPos.blockToSectionCoord(z) != chunk.z) continue;
                // The top of the roof (lava over it doesn't count), then the first air under it in the middle column.
                int top = Integer.MIN_VALUE;
                for (int y = b.maxY() + 3; y >= b.minY(); y--) {
                    BlockState s = w.get(mx, y, mz);
                    if (!s.isAir() && s.getFluidState().isEmpty()) {
                        top = y;
                        break;
                    }
                }
                if (top == Integer.MIN_VALUE) continue;
                int room = Integer.MIN_VALUE;
                for (int y = top - 1; y >= Math.max(b.minY(), top - 16); y--) {
                    if (w.get(mx, y, mz).isAir()) {
                        room = y;
                        break;
                    }
                }
                if (room == Integer.MIN_VALUE) continue;
                for (int y = room + 1; y <= top; y++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockState s = w.get(mx + dx, y, mz + dz);
                            if (s.isAir() || !s.getFluidState().isEmpty() || s.hasBlockEntity()) continue;
                            w.set(mx + dx, y, mz + dz, deepslate);
                            any = true;
                        }
                    }
                }
            }
            return any;
        }
    }
}
