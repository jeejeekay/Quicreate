package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.worldgen.MoundedStructure;
import com.mojang.serialization.Codec;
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
 * <p>Tunnels: every way in is at ground level round the foot. Rings of hallway at several heights (broken into arcs
 * with rock between) are joined by spiral stairs; every arc has a stair up. The crater ring, just behind the
 * crater wall above the lava, opens into the crater in a few places, each onto a tiny ledge. Two levels go under
 * the ground (never under the lake), a couple of levels sit above. The rock has thin magma veins (they light the
 * tunnels; never on a floor) and clumps of calorite ore.
 * <p>Every volcano is bent out of round (seeded: oval, lobes, wander), and everything in it follows the same bend.
 * Built in the raw generation step, like the hoodoo field; a cleanup pass at the end ({@link CleanupFeature}) clears
 * what later features put on the slopes or in the tunnels. All numbers: {@link VolcanoSettings}.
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

    /** A volcano: its centre, its seed, its factory and how far from the centre it can reach. */
    public record Center(int x, int z, int seedSalt, FactoryLayout factory, double reach) {
    }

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
                                known = new Center(f.cx(), f.cz(), (int) (seed ^ (p.x * 341873128712L) ^ (p.z * 132897987541L)), f, reach);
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

    /** True when a mob standing at pos would be on a tunnel floor (Prowlers spawn there). */
    public static boolean onTunnelFloor(ServerLevel server, BlockPos pos) {
        if (!server.dimension().location().equals(VENUS)) return false;
        VolcanoSettings set = settings(server.registryAccess());
        for (Center c : near(server, server, new ChunkPos(pos), 0)) {
            Plan plan = plan(c, set);
            int[] iv = new int[64];
            int n = plan.intervals(pos.getX() + 0.5, pos.getZ() + 0.5, iv);
            for (int i = 0; i < n; i += 2) if (iv[i] == pos.getY()) return true;
        }
        return false;
    }

    /** True on a volcano's open outer slope, away from the crater (Watchers spawn there). */
    public static boolean onOuterSlope(ServerLevel server, BlockPos pos) {
        if (!server.dimension().location().equals(VENUS)) return false;
        VolcanoSettings set = settings(server.registryAccess());
        for (Center c : near(server, server, new ChunkPos(pos), 0)) {
            double[] w = bend(c, set, pos.getX() + 0.5, pos.getZ() + 0.5);
            double r = Math.sqrt(w[0] * w[0] + w[1] * w[1]);
            if (r <= set.layout().rimRadius() + 4 || r > set.layout().radius()) continue;
            return server.canSeeSky(pos);
        }
        return false;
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
            return Math.min(lava - 1, (int) Math.round(bed));
        }
        double rim = rimBump(salt, set, ang);
        if (r <= l.rimRadius()) {
            double t = (r - l.lakeRadius()) / Math.max(1, l.rimRadius() - l.lakeRadius());
            double wall = lava + t * (l.height() + rim - l.lavaRise()) + 1.5 * fbm(salt + 17, x / 9, z / 9);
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
        if (!floor && s.magmaWidth() > 0
                && Math.abs(fbm(salt + 71, (x + y * 0.45) / s.magmaScale(), (z - y * 0.55) / s.magmaScale())) < s.magmaWidth()) return 2;
        if (r <= l.rimRadius() && top - y < s.lining() + 1.5 * fbm(salt + 29, x / 7 + y * 0.1, z / 7)) return 1;
        if (skin) return 0;
        double th = 0.9 - 2.2 * s.spireShare();
        return fbm(salt + 31, (x + y * 0.6) / s.spireScale(), (z + y * 0.8) / s.spireScale()) > th ? 1 : 0;
    }

    // ---- the tunnels -----------------------------------------------------------------------------------------

    private static final int ARC = 0, RADIAL = 1, CHAMBER = 2;

    /**
     * A piece of tunnel, in round coordinates. ARC (a ring arc, or a spiral stair when y0 != y1 or r0 != r1): from
     * angle a0 through da radians, radius r0 to r1, floor y0 to y1; wobbly ones wander off their radius. RADIAL:
     * straight along angle a0 from radius r0 (floor y0) to r1 (floor y1). CHAMBER: a domed hall at radius r0, angle
     * a0, floor y0.
     */
    private record Piece(int type, double a0, double da, double r0, double r1, int y0, int y1, double hw, int h, boolean wobbly) {
    }

    /** A tiny ledge at the end of a crater opening (round coordinates): angle, floor height, crater face radius. */
    private record Ledge(double a, int floor, double face) {
    }

    /** The entrance tube, in world coordinates: from (x0, z0) along (fx, fz) for length blocks, floor y0 to y1. */
    private record Tube(double x0, double z0, int fx, int fz, double length, int y0, int y1, double hw, int h) {
        /** {along, perp, floor} of a column, or null if it is outside the tube (with a 1-block shell). */
        double[] at(double x, double z) {
            double ex = x - x0, ez = z - z0;
            double along = ex * fx + ez * fz, perp = -ex * fz + ez * fx;
            if (along < -0.5 || along > length + 0.5 || Math.abs(perp) > hw + 1) return null;
            double t = Mth.clamp(along / Math.max(1, length), 0, 1);
            return new double[]{along, perp, Math.round(Mth.lerp(t, y0, y1))};
        }
    }

    /** All the tunnels of one volcano. */
    static final class Plan {
        final List<Piece> pieces;
        final List<Ledge> ledges;
        final Tube tube;
        final int salt;
        final VolcanoSettings set;
        final int lava;
        final Center center;
        final int clearLow, clearHigh;

        Plan(List<Piece> pieces, List<Ledge> ledges, Tube tube, Center center, VolcanoSettings set) {
            this.pieces = pieces;
            this.ledges = ledges;
            this.tube = tube;
            this.center = center;
            this.salt = center.seedSalt();
            this.set = set;
            this.lava = center.factory().lava();
            this.clearLow = center.factory().floor() - set.tunnels().height() - set.factory().keepClear();
            this.clearHigh = center.factory().roof() + set.factory().keepClear();
        }

        double wobble(double ang, double rb) {
            var t = set.tunnels();
            return t.wobble() * fbm(salt + 101, Math.cos(ang) * rb / t.wobbleScale(), Math.sin(ang) * rb / t.wobbleScale());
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
            int lakeR = set.layout().lakeRadius();
            boolean nearFactory = center.factory().distance(x, z) <= set.factory().keepClear();
            if (tube != null) {
                double[] tb = tube.at(x, z);
                if (tb != null && Math.abs(tb[1]) < tube.hw && tb[0] >= 0) {
                    out[n++] = (int) tb[2];
                    out[n++] = (int) tb[2] + tube.h - 1;
                }
            }
            for (Piece p : pieces) {
                if (n + 2 > out.length) break;
                int lo, hi;
                if (p.type == ARC) {
                    double len = Math.abs(p.da);
                    double u = p.da >= 0 ? ang - p.a0 : p.a0 - ang;
                    u = u - Math.floor(u / (Math.PI * 2)) * Math.PI * 2;
                    boolean full = len >= Math.PI * 2 - 1e-6;
                    double t, d;
                    if (full || u <= len) {
                        t = full ? 0 : u / len;
                        double rb = Mth.lerp(t, p.r0, p.r1);
                        double rc = rb + (p.wobbly ? wobble(ang, rb) : 0);
                        int floorGuess = (int) Math.floor(Mth.lerp(t, p.y0, p.y1));
                        if (floorGuess <= lava + 1) rc = Math.max(rc, lakeR + p.hw + 3);
                        d = Math.abs(r - rc);
                    } else {
                        double over = u - len, under = Math.PI * 2 - u;
                        t = over < under ? 1 : 0;
                        double ea = t == 1 ? p.a0 + p.da : p.a0;
                        double rb = t == 1 ? p.r1 : p.r0;
                        double rc = rb + (p.wobbly ? wobble(ea, rb) : 0);
                        double ex = Math.cos(ea) * rc - rx, ez = Math.sin(ea) * rc - rz;
                        d = Math.sqrt(ex * ex + ez * ez);
                    }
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

    private static boolean inRel(List<double[]> arcs, double a) {
        for (double[] arc : arcs) {
            double u = a - arc[0];
            u = u - Math.floor(u / (Math.PI * 2)) * Math.PI * 2;
            if (u <= arc[1] - arc[0]) return true;
        }
        return false;
    }

    private static double inside(double[] arc, Random rnd, double edge) {
        double span = arc[1] - arc[0];
        return arc[0] + span * (edge + rnd.nextDouble() * (1 - 2 * edge));
    }

    private static Plan buildPlan(Center c, VolcanoSettings set) {
        var l = set.layout();
        var t = set.tunnels();
        var o = set.openings();
        FactoryLayout f = c.factory();
        int base = f.base();
        Random rnd = new Random(c.seedSalt() * 0x5DEECE66DL + 11);
        double hw = t.width() / 2.0;
        int ringUp = l.lavaRise() + t.craterRingAboveLava();
        // Levels (heights above the base, radii in round coordinates).
        List<Integer> ups = new ArrayList<>();
        List<Double> rs = new ArrayList<>();
        List<Integer> kinds = new ArrayList<>();   // 0 normal, 1 crater ring, 2 underground
        double ugR = (l.lakeRadius() + 10 + l.radius() - 24) / 2.0;
        for (int u = t.underground(); u >= 1; u--) {
            ups.add(-u * t.undergroundStep());
            rs.add(ugR);
            kinds.add(2);
        }
        for (int up = t.firstLevel(); up < ringUp - t.levelStep() / 2; up += t.levelStep()) {
            double inner = craterRadius(set, up + t.height()), outer = outerRadius(set, up + t.height());
            if (outer - inner < t.minWall()) continue;
            ups.add(up);
            rs.add((Math.max(inner, l.lakeRadius()) + outer) / 2);
            kinds.add(0);
        }
        ups.add(ringUp);
        rs.add(craterRadius(set, ringUp) + hw + 3);
        kinds.add(1);
        for (int k = 1; k <= t.upperLevels(); k++) {
            int up = ringUp + k * t.levelStep();
            double inner = craterRadius(set, up + t.height()), outer = outerRadius(set, up + t.height());
            if (outer - inner < t.minWall() || up + t.height() > l.height() - 6) break;
            ups.add(up);
            rs.add((inner + outer) / 2);
            kinds.add(0);
        }
        int levels = ups.size();
        List<Piece> pieces = new ArrayList<>();
        List<Ledge> ledges = new ArrayList<>();
        List<List<double[]>> arcs = new ArrayList<>();
        for (int k = 0; k < levels; k++) {
            List<double[]> list = new ArrayList<>();
            double r = rs.get(k);
            double from = rnd.nextDouble() * Math.PI * 2;
            if (kinds.get(k) == 1) {
                list.add(new double[]{from, from + Math.PI * 2});
            } else {
                int n = t.arcs();
                double gap = (t.width() + 4) / r;
                double[] cuts = new double[n + 1];
                for (int i = 0; i <= n; i++) cuts[i] = from + (i + (i == 0 || i == n ? 0 : (rnd.nextDouble() - 0.5) * 0.5)) * Math.PI * 2 / n;
                for (int i = 0; i < n; i++) {
                    if (rnd.nextDouble() >= t.arcChance()) continue;
                    double a0 = cuts[i] + gap / 2, a1 = cuts[i + 1] - gap / 2;
                    if (a1 - a0 > 0.05) list.add(new double[]{a0, a1});
                }
                if (list.isEmpty()) list.add(new double[]{cuts[0] + gap / 2, cuts[1] - gap / 2});
            }
            arcs.add(list);
        }
        // Stairs: one up from every arc (and extras), landing on the next level up.
        for (int k = 0; k + 1 < levels; k++) {
            List<double[]> here = arcs.get(k);
            int stairs = here.size() + t.extraStairs();
            for (int s = 0; s < stairs; s++) {
                double[] arc = s < here.size() ? here.get(s) : here.get(rnd.nextInt(here.size()));
                double r0 = rs.get(k), r1 = rs.get(k + 1);
                int rise = ups.get(k + 1) - ups.get(k);
                double run = rise / t.stairSlope();
                double a0 = inside(arc, rnd, 0.1);
                double da = (rnd.nextBoolean() ? 1 : -1) * run / ((r0 + r1) / 2);
                double a1 = a0 + da;
                if (kinds.get(k + 1) != 1 && !inRel(arcs.get(k + 1), a1)) {
                    double half = (t.width() + 6) / r1;
                    arcs.get(k + 1).add(new double[]{a1 - half, a1 + half});
                }
                pieces.add(new Piece(ARC, a0, da, r0, r1, base + ups.get(k), base + ups.get(k + 1), hw, t.height(), kinds.get(k) != 1 && kinds.get(k + 1) != 1));
            }
        }
        // The lowest level above the ground (the entrances and the tube lead to it).
        int first = -1;
        for (int k = 0; k < levels; k++) {
            if (kinds.get(k) != 2) {
                first = k;
                break;
            }
        }
        // The entrance tube: straight out from the factory door to the lowest level.
        Tube tube = null;
        if (first >= 0) {
            BoundingBox d = f.door();
            int fx = f.facing().getStepX(), fz = f.facing().getStepZ();
            double px = (d.minX() + d.maxX() + 1) / 2.0, pz = (d.minZ() + d.maxZ() + 1) / 2.0;
            double halfAlong = fx != 0 ? (d.maxX() - d.minX() + 1) / 2.0 : (d.maxZ() - d.minZ() + 1) / 2.0;
            px += fx * halfAlong;
            pz += fz * halfAlong;
            double target = rs.get(first);
            double len = 0;
            double endA = 0;
            while (len < 400) {
                double[] w = bend(c, set, px + fx * len, pz + fz * len);
                double r = Math.sqrt(w[0] * w[0] + w[1] * w[1]);
                if (r >= target) {
                    endA = Math.atan2(w[1], w[0]);
                    break;
                }
                len++;
            }
            tube = new Tube(px, pz, fx, fz, len + 2, f.doorY(), base + ups.get(first), set.factory().tubeWidth() / 2.0, set.factory().tubeHeight());
            if (!inRel(arcs.get(first), endA)) {
                double half = (t.width() + 8) / target;
                arcs.get(first).add(new double[]{endA - half, endA + half});
            }
        }
        // The level rings.
        for (int k = 0; k < levels; k++) {
            double r = rs.get(k);
            int y = base + ups.get(k);
            for (double[] arc : arcs.get(k)) pieces.add(new Piece(ARC, arc[0], arc[1] - arc[0], r, r, y, y, hw, t.height(), kinds.get(k) != 1));
        }
        // Ground-level ways in round the foot.
        if (first >= 0) {
            double r0 = rs.get(first) - t.wobble() - 1;
            double out = l.radius() - 2;
            for (int e = 0; e < o.entrances(); e++) {
                double a = (e + 0.5 + (rnd.nextDouble() - 0.5) * 0.6) * Math.PI * 2 / o.entrances();
                if (!inRel(arcs.get(first), a)) {
                    double half = (t.width() + 6) / rs.get(first);
                    pieces.add(new Piece(ARC, a - half, 2 * half, rs.get(first), rs.get(first), base + ups.get(first), base + ups.get(first), hw, t.height(), true));
                }
                pieces.add(new Piece(RADIAL, a, 0, r0, out, base + ups.get(first), base, hw, t.height(), false));
            }
        }
        // Crater openings from the crater ring, each with a ledge.
        for (int k = 0; k < levels; k++) {
            if (kinds.get(k) != 1) continue;
            double r = rs.get(k);
            int y = base + ups.get(k);
            double face = craterRadius(set, ups.get(k));
            for (int w = 0; w < o.craterOpenings(); w++) {
                double a = (w + rnd.nextDouble() * 0.6) * Math.PI * 2 / Math.max(1, o.craterOpenings());
                pieces.add(new Piece(RADIAL, a, 0, face - 1.5, r + 1, y, y, 1.6, 4, false));
                ledges.add(new Ledge(a, y, face - 1));
            }
        }
        // Windows into the crater from the upper levels (each with a ledge), chambers and blind side tunnels.
        for (int k = 0; k < levels; k++) {
            if (kinds.get(k) == 1) continue;
            double r = rs.get(k);
            int up = ups.get(k);
            int y = base + up;
            List<double[]> here = arcs.get(k);
            double inner = kinds.get(k) == 2 ? l.lakeRadius() + 10 : Math.max(craterRadius(set, up + t.height()), l.lakeRadius());
            double outer = kinds.get(k) == 2 ? l.radius() - 24 : outerRadius(set, up + t.height());
            if (up > ringUp) {
                for (int w = 0; w < o.windows(); w++) {
                    double a = inside(here.get(rnd.nextInt(here.size())), rnd, 0.1);
                    double face = craterRadius(set, up);
                    if (r - face > 24) continue;
                    pieces.add(new Piece(RADIAL, a, 0, face - 1.5, r + t.wobble() + 1, y, y, 1.6, 4, false));
                    ledges.add(new Ledge(a, y, face - 1));
                }
            }
            for (int ch = 0; ch < o.chambers(); ch++) {
                double a = inside(here.get(rnd.nextInt(here.size())), rnd, 0.2);
                double cr = Math.min(o.chamberRadius(), (outer - inner) / 2 - 2);
                if (cr < hw + 1) continue;
                pieces.add(new Piece(CHAMBER, a, 0, r, r, y, y, cr, t.height() + 2, false));
            }
            for (int s = 0; s < o.spurs(); s++) {
                double a = inside(here.get(rnd.nextInt(here.size())), rnd, 0.1);
                double len = 5 + rnd.nextInt(4);
                boolean outward = rnd.nextBoolean();
                double end = outward ? Math.min(r + len, outer - 5) : Math.max(r - len, inner + 4);
                if (Math.abs(end - r) < 3) continue;
                pieces.add(new Piece(RADIAL, a, 0, r, end, y, y, hw, t.height(), false));
            }
        }
        return new Plan(pieces, ledges, tube, c, set);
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
            ChunkWriter w = new ChunkWriter(c);
            int[] iv = new int[64];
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
                        if (r > l.radius() && tb == null) continue;
                        int natural = c.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                        int top = top(center, set, rw[0], rw[1], cx, cz, natural);
                        boolean lake = r <= l.lakeRadius();
                        int n = plan.intervals(rw[0], rw[1], cx, cz, iv);
                        int ledge = plan.ledge(rw[0], rw[1], cx, cz);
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
                            BlockState s;
                            boolean solid = r <= l.radius() && (y <= top || (ledge != Integer.MIN_VALUE && (y == ledge - 1 || y == ledge - 2)));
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
                                s = rock[rockKind(center.seedSalt(), set, r, cx, y, cz, top, floor || y == top)];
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

        public CleanupFeature(Codec<NoneFeatureConfiguration> codec) {
            super(codec);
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
            }
            w.finish();
            return any;
        }
    }
}
