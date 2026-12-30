package IGoByJake.quicreate.worldgen;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.SinkholeConfiguration;
import IGoByJake.quicreate.caves.SinkholeField;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Base for Quicreate's terrain shapes (spikes, fissures, craters, mushrooms, arches, boulders).
 * Each feature describes its blocks as a {@link Shape}; this class handles placing it.
 * <p>
 * During world generation a feature may only write within the chunk being decorated and the ring of
 * chunks around it (a 48x48 area). Rather than letting big shapes get sliced off with flat walls, the
 * whole shape is shifted sideways until it fits, then rebuilt on the ground at its new spot.
 * {@code /qshape} uses the same code, so a tested shape is exactly what generates.
 */
public abstract class ShapedFeature<C extends FeatureConfiguration> extends Feature<C> {

    /** Widest a shape should be built so it can always be shifted into the writable area. */
    public static final int MAX_SPAN = 44;

    /** Structures shapes keep clear of (data tag), with this many blocks of space around them. */
    public static final TagKey<Structure> AVOIDED = TagKey.create(Registries.STRUCTURE, new ResourceLocation(Quicreate.MODID, "avoided_by_shapes"));
    private static final int STRUCTURE_MARGIN = 6;
    /** The land itself never drops further than this from one block to the next; a canyon does. */
    protected static final int CLIFF = 6;

    private final Codec<C> configCodec;

    protected ShapedFeature(Codec<C> codec) {
        super(codec);
        this.configCodec = codec;
    }

    public Codec<C> configCodec() {
        return configCodec;
    }

    /** Fills {@code shape} with blocks around (0,0,0), the origin (the first air block above the ground). */
    protected abstract void build(C config, RandomSource random, Ground ground, Shape shape);

    /** Height of the top solid block at an offset from the origin, relative to the origin's y. */
    @FunctionalInterface
    public interface Ground {
        int at(int dx, int dz);
    }

    private record Bounds(int minX, int maxX, int minZ, int maxZ) {
        boolean contains(BlockPos pos) {
            return pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ;
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<C> context) {
        WorldGenLevel level = context.level();
        C config = context.config();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        long seed = random.nextLong();
        // Hoodoo fields shape their own ground: craters, fissures, arches and the like stay out of them.
        if (IGoByJake.quicreate.caves.HoodooField.inField(level, origin, 24)) {
            return false;
        }

        Shape shape = make(config, seed, level, origin);
        if (shape.isEmpty()) {
            return false;
        }
        Bounds bounds = bounds(level);
        if (bounds != null) {
            int sx = fit(shape.minX() + origin.getX(), shape.maxX() + origin.getX(), bounds.minX(), bounds.maxX());
            int sz = fit(shape.minZ() + origin.getZ(), shape.maxZ() + origin.getZ(), bounds.minZ(), bounds.maxZ());
            if (sx != 0 || sz != 0) {
                int x = origin.getX() + sx;
                int z = origin.getZ() + sz;
                origin = new BlockPos(x, level.getHeight(heightmap(level), x, z), z);
                shape = make(config, seed, level, origin);
            }
        }
        if (bounds != null && nearAvoidedStructure(level, shape, origin)) {
            return false; // e.g. no giant mushrooms growing through Umvuthi's throne
        }
        if (bounds != null && digs() && nearSinkhole(level, shape, origin)) {
            return false;
        }
        return write(shape, level, origin, bounds, random);
    }

    /** True if the shape (plus a margin) would touch a structure in {@link #AVOIDED}. */
    private static boolean nearAvoidedStructure(WorldGenLevel level, Shape shape, BlockPos origin) {
        int m = STRUCTURE_MARGIN;
        return touchesAvoided(level, new BoundingBox(origin.getX() + shape.minX() - m, origin.getY() + shape.minY() - m, origin.getZ() + shape.minZ() - m,
                origin.getX() + shape.maxX() + m, origin.getY() + shape.maxY() + m, origin.getZ() + shape.maxZ() + m));
    }

    /** True if {@code box} touches a structure in {@link #AVOIDED} (only known while generating). */
    public static boolean touchesAvoided(WorldGenLevel level, BoundingBox box) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        if (IGoByJake.quicreate.caves.ChasmField.touches(region.getLevel().getChunkSource().randomState(), box)) return true;      // nor an abyssal chasm
        Registry<Structure> registry = region.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                if (!region.hasChunk(cx, cz)) {
                    continue;
                }
                ChunkAccess chunk = region.getChunk(cx, cz);
                for (Map.Entry<Structure, LongSet> reference : chunk.getAllReferences().entrySet()) {
                    boolean avoided = registry.getResourceKey(reference.getKey())
                            .flatMap(registry::getHolder)
                            .map(holder -> holder.is(AVOIDED))
                            .orElse(false);
                    if (!avoided) {
                        continue;
                    }
                    for (long packed : reference.getValue()) {
                        int sx = ChunkPos.getX(packed);
                        int sz = ChunkPos.getZ(packed);
                        if (!region.hasChunk(sx, sz)) {
                            return true; // can't look at it from here, so stay away
                        }
                        StructureStart start = region.getChunk(sx, sz, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(reference.getKey());
                        if (start != null && start.isValid() && start.getBoundingBox().intersects(box)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private Shape make(C config, long seed, WorldGenLevel level, BlockPos origin) {
        return buildShape(config, seed, ground(level, origin));
    }

    /** Builds the shape with a fixed seed, so the same seed and ground always give the same blocks. */
    public Shape buildShape(C config, long seed, Ground ground) {
        return buildInto(config, seed, ground, new Shape());
    }

    /** Same as {@link #buildShape}, into a measuring or clipped shape. */
    public Shape buildInto(C config, long seed, Ground ground, Shape shape) {
        build(config, RandomSource.create(seed), ground, shape);
        return shape;
    }

    /**
     * True if this shape comes out the same however it is clipped: it never reads back its own
     * blocks and draws the same random numbers whichever blocks are kept. Giant structures of such
     * shapes are built one chunk at a time instead of whole.
     */
    public boolean clipSafe() {
        return false;
    }

    private static boolean write(Shape shape, WorldGenLevel level, BlockPos origin, Bounds bounds, RandomSource random) {
        Predicate<BlockPos> allowed = bounds == null ? null : bounds::contains;
        return writeFiltered(shape, level, origin, allowed, random);
    }

    /** Writes the shape's blocks that pass {@code allowed} (null = all), using the FORCE/BUILD rules. */
    public static boolean writeFiltered(Shape shape, WorldGenLevel level, BlockPos origin, Predicate<BlockPos> allowed, RandomSource random) {
        boolean placed = false;
        Set<Long> hanging = hanging(shape, level, origin, allowed);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Map.Entry<BlockPos, Shape.Put> entry : shape.blocks().entrySet()) {
            if (entry.getValue().mode() == Shape.Mode.RESTING && hanging.contains(ChunkPos.asLong(entry.getKey().getX(), entry.getKey().getZ()))) {
                continue;
            }
            pos.setWithOffset(origin, entry.getKey());
            if (pos.getY() <= level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()) {
                continue;
            }
            if ((allowed != null && !allowed.test(pos)) || !level.ensureCanWrite(pos)) {
                continue;
            }
            BlockState existing = level.getBlockState(pos);
            if (existing.hasBlockEntity() || existing.getDestroySpeed(level, pos) < 0) {
                continue; // never break chests, spawners, bedrock and the like
            }
            if (entry.getValue().mode() == Shape.Mode.BUILD && !existing.isAir() && !existing.canBeReplaced()) {
                continue;
            }
            BlockState state = entry.getValue().block().getState(random, pos);
            if (state != existing) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                placed = true;
            }
        }
        return placed;
    }

    /** The columns whose RESTING blocks have nothing to rest on: neither where the lowest of them goes nor in the two blocks below it. */
    private static Set<Long> hanging(Shape shape, WorldGenLevel level, BlockPos origin, Predicate<BlockPos> allowed) {
        Map<Long, Integer> feet = new HashMap<>();
        for (Map.Entry<BlockPos, Shape.Put> entry : shape.blocks().entrySet()) {
            if (entry.getValue().mode() == Shape.Mode.RESTING) {
                feet.merge(ChunkPos.asLong(entry.getKey().getX(), entry.getKey().getZ()), entry.getKey().getY(), Math::min);
            }
        }
        Set<Long> out = new HashSet<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, Integer> foot : feet.entrySet()) {
            pos.setWithOffset(origin, ChunkPos.getX(foot.getKey()), foot.getValue(), ChunkPos.getZ(foot.getKey()));
            if (allowed != null && !allowed.test(pos) || !level.ensureCanWrite(pos)) {
                continue;
            }
            boolean land = false;
            for (int i = 0; i < 3 && !land && pos.getY() > level.getMinBuildHeight(); i++) {
                land = solid(level, pos);
                pos.move(0, -1, 0);
            }
            if (!land) {
                out.add(foot.getKey());
            }
        }
        return out;
    }

    /** Is there a cliff in this ground, this far round: a drop of more than {@link #CLIFF} from one block to the next? The edge of a canyon is one. */
    protected static boolean broken(Ground ground, int reach) {
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z > reach * reach) {
                    continue;
                }
                int g = ground.at(x, z);
                if (Math.abs(ground.at(x + 1, z) - g) > CLIFF || Math.abs(ground.at(x, z + 1) - g) > CLIFF) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True for shapes that are holes in the ground: they keep off the openings of sinkholes with all of their width. */
    protected boolean digs() {
        return false;
    }

    /** Would any of it reach a sinkhole of this planet? Whichever is dug first, the other would be left hanging in it. */
    private static boolean nearSinkhole(WorldGenLevel level, Shape shape, BlockPos origin) {
        BlockPos middle = origin.offset((shape.minX() + shape.maxX()) / 2, 0, (shape.minZ() + shape.maxZ()) / 2);
        int half = (Math.max(shape.maxX() - shape.minX(), shape.maxZ() - shape.minZ()) + 1) / 2;
        for (ConfiguredFeature<?, ?> feature : level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)) {
            if (feature.config() instanceof SinkholeConfiguration sinkhole && SinkholeField.near(level, middle, sinkhole, half)) {
                return true;
            }
        }
        return false;
    }

    /** The writable area during world generation, or null when placing in a live world (the command). */
    private static Bounds bounds(WorldGenLevel level) {
        if (level instanceof WorldGenRegion region) {
            ChunkPos centre = region.getCenter();
            return new Bounds(centre.getMinBlockX() - 16, centre.getMaxBlockX() + 16, centre.getMinBlockZ() - 16, centre.getMaxBlockZ() + 16);
        }
        return null;
    }

    /** How far to move [min, max] so it lies inside [lo, hi] (with a 1 block margin). */
    private static int fit(int min, int max, int lo, int hi) {
        lo += 1;
        hi -= 1;
        if (max - min > hi - lo) {
            return (lo + hi) / 2 - (min + max) / 2;
        }
        if (min < lo) {
            return lo - min;
        }
        if (max > hi) {
            return hi - max;
        }
        return 0;
    }

    private static Heightmap.Types heightmap(WorldGenLevel level) {
        return level instanceof WorldGenRegion ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.WORLD_SURFACE;
    }

    private static Ground ground(WorldGenLevel level, BlockPos origin) {
        Heightmap.Types type = heightmap(level);
        Map<Long, Integer> cache = new HashMap<>();
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        return (dx, dz) -> cache.computeIfAbsent(((long) dx << 32) ^ (dz & 0xFFFFFFFFL),
                key -> surface(level, type, ox + dx, oz + dz) - oy);
    }

    /**
     * The top solid block of a column as it is now. The worldgen heightmap isn't updated while
     * features are placed, so on its own it misses what earlier shapes did (a crater dug into another
     * crater would put its rim over the old bowl, floating). Columns outside the generating area use
     * the heightmap as it is.
     */
    private static int surface(WorldGenLevel level, Heightmap.Types type, int x, int z) {
        int y = level.getHeight(type, x, z) - 1;
        if (!(level instanceof WorldGenRegion region) || !region.hasChunk(x >> 4, z >> 4)) {
            return y;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        if (solid(level, pos)) {
            for (int i = 0; i < 24 && solid(level, pos.move(0, 1, 0)); i++) {
                y++;
            }
        } else {
            for (int i = 0; i < 64 && y > level.getMinBuildHeight() && !solid(level, pos.move(0, -1, 0)); i++) {
                y--;
            }
            y--;
        }
        return y;
    }

    private static boolean solid(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.canBeReplaced();
    }

    // ---- Helpers shared by the shapes ----

    /** A filled horizontal disk. */
    protected static void disk(Shape shape, double cx, int y, double cz, double radius, BlockStateProvider block, Shape.Mode mode) {
        int reach = (int) Math.ceil(radius) + 1;
        int bx = (int) Math.round(cx);
        int bz = (int) Math.round(cz);
        double limit = (radius + 0.25) * (radius + 0.25);
        for (int x = bx - reach; x <= bx + reach; x++) {
            for (int z = bz - reach; z <= bz + reach; z++) {
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= limit) {
                    shape.set(x, y, z, block, mode);
                }
            }
        }
    }

    /** A filled ellipsoid. */
    protected static void ellipsoid(Shape shape, double cx, double cy, double cz, double rx, double ry, double rz,
                                    BlockStateProvider block, Shape.Mode mode) {
        rx = Math.max(rx, 0.5);
        ry = Math.max(ry, 0.5);
        rz = Math.max(rz, 0.5);
        for (int x = (int) Math.floor(cx - rx); x <= (int) Math.ceil(cx + rx); x++) {
            for (int y = (int) Math.floor(cy - ry); y <= (int) Math.ceil(cy + ry); y++) {
                for (int z = (int) Math.floor(cz - rz); z <= (int) Math.ceil(cz + rz); z++) {
                    double fx = (x - cx) / rx;
                    double fy = (y - cy) / ry;
                    double fz = (z - cz) / rz;
                    if (fx * fx + fy * fy + fz * fz <= 1.0) {
                        shape.set(x, y, z, block, mode);
                    }
                }
            }
        }
    }
}
