package IGoByJake.quicreate.caves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Where the {@link SinkholeFeature} sinkholes are, worked out from the world seed alone (no blocks, no feature
 * random), so any chunk can ask whether a sinkhole is near before it places something. Features that stand on the
 * ground (giant mushrooms, spires, boulders) use {@code quicreate:outside_sinkhole} to stay off the openings;
 * otherwise a neighbour decorated first could put a mushroom where a later sinkhole cuts its stem away.
 * <p>A chunk gets one in {@code chance}, centred on its middle, if the target cave biome lies under that middle
 * and it isn't on a volcano or in a maze.
 */
public final class SinkholeField {

    /** One sinkhole's shape: its middle, size and lean. */
    public record Sink(double x, double z, int radius, float stretch, float cos, float sin, float phase, double tiltX, double tiltZ, long seed) {

        /** Widest radius the opening can have at the surface (across; along it is this times stretch). */
        public float topRadius(SinkholeConfiguration cfg) {
            return radius + cfg.roughness() + cfg.slope() + cfg.funnelWidth();
        }

        /**
         * True when (x, z) is in or within margin blocks of the opening (the top of the funnel, wherever the lean puts it,
         * plus room for the shaft's wander and the fluid seal).
         */
        public boolean covers(SinkholeConfiguration cfg, double px, double pz, double margin) {
            float r = topRadius(cfg);
            int reach = (int) Math.ceil((r + 2) * stretch) + 1;
            double room = Math.max(0, 23 - reach);
            double cx = x + Mth.clamp(-tiltX, -room, room), cz = z + Mth.clamp(-tiltZ, -room, room);
            double ex = px - cx, ez = pz - cz;
            double u = ex * cos + ez * sin, v = -ex * sin + ez * cos;
            double m = margin + 5;   // wander (3) and seal (2)
            double a = r * stretch + m, b = r + m;
            return (u * u) / (a * a) + (v * v) / (b * b) <= 1;
        }
    }

    private static final int CACHE = 4096;
    /** Whole, not hashed together: a chunk and the one opposite it hash alike, and used to be handed each other's sinkholes. */
    private record Key(long seed, int kind, int x, int z) {
    }

    private static final Map<Key, Optional<Sink>> SINKS = new LinkedHashMap<>(CACHE, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Optional<Sink>> e) {
            return size() > CACHE;
        }
    };

    private SinkholeField() {
    }

    private static long hash(long a, long b, long c) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    /** The sinkhole in this chunk, or null. */
    @Nullable
    public static Sink at(WorldGenLevel level, int chunkX, int chunkZ, SinkholeConfiguration cfg) {
        long seed = level.getSeed();
        Key key = new Key(seed, System.identityHashCode(cfg), chunkX, chunkZ);
        synchronized (SINKS) {
            Optional<Sink> known = SINKS.get(key);
            if (known != null) return known.orElse(null);
        }
        Sink sink = find(level, seed, chunkX, chunkZ, cfg);
        synchronized (SINKS) {
            SINKS.put(key, Optional.ofNullable(sink));
        }
        return sink;
    }

    @Nullable
    private static Sink find(WorldGenLevel level, long seed, int chunkX, int chunkZ, SinkholeConfiguration cfg) {
        long h = hash(seed + 0x51C4L, chunkX, chunkZ);
        if (Math.floorMod(h >>> 8, (long) cfg.chance()) != 0) return null;
        int bx = (chunkX << 4) + 8, bz = (chunkZ << 4) + 8;
        if (VolcanoField.inField(level, new BlockPos(bx, 0, bz), 8) || HoodooField.inField(level, new BlockPos(bx, 0, bz), 24)) return null;
        // The target biome somewhere under the middle (from the biome noise, the same in every chunk).
        var source = level.getLevel().getChunkSource();
        var sampler = source.randomState().sampler();
        var biomes = source.getGenerator().getBiomeSource();
        boolean found = false;
        for (int y = level.getMaxBuildHeight() - 8; y > level.getMinBuildHeight() + 6 && !found; y -= 8) {
            found = biomes.getNoiseBiome(QuartPos.fromBlock(bx), QuartPos.fromBlock(y), QuartPos.fromBlock(bz), sampler).is(cfg.target());
        }
        if (!found) return null;
        RandomSource rand = RandomSource.create(h);
        int radius = Mth.nextInt(rand, cfg.minRadius(), Math.max(cfg.minRadius(), cfg.maxRadius()));
        float stretch = 1.0F + rand.nextFloat() * (cfg.stretch() - 1.0F);
        float angle = rand.nextFloat() * Mth.TWO_PI;
        float phase = rand.nextFloat() * 10.0F;
        float tiltAngle = rand.nextFloat() * Mth.TWO_PI;
        return new Sink(bx + 0.5, bz + 0.5, radius, stretch, Mth.cos(angle), Mth.sin(angle), phase,
                Mth.cos(tiltAngle) * cfg.tilt(), Mth.sin(tiltAngle) * cfg.tilt(), rand.nextLong());
    }

    /** True when a sinkhole's opening is at or within margin blocks of pos. */
    public static boolean near(WorldGenLevel level, BlockPos pos, SinkholeConfiguration cfg, int margin) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        int span = (23 + margin + 5 + 15) >> 4;
        for (int dx = -span; dx <= span; dx++) {
            for (int dz = -span; dz <= span; dz++) {
                Sink s = at(level, cx + dx, cz + dz, cfg);
                if (s != null && s.covers(cfg, pos.getX() + 0.5, pos.getZ() + 0.5, margin)) return true;
            }
        }
        return false;
    }
}
