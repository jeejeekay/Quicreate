package IGoByJake.quicreate.caves;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where a planet's abyssal chasms are, and the only one who says so: this stands in the planet's noise settings in the place of the erosion
 * ({@code quicreate:chasms}), so that the biome lies exactly where the ground is cut ({@link ChasmFeature}), and whatever else is put there
 * can ask. One chasm to a square of {@code cell} blocks, now and then none, a long winding one with ragged ends.
 * <p>What it gives is twenty and more inside and minus twenty and less outside, so far apart that no other climate has a say, and in the
 * hundredths how many blocks it is to the rim.
 */
public final class ChasmField implements DensityFunction.SimpleFunction {
    /** So far round a chasm its biome goes: nothing grows there that would be cut. */
    public static final int LIP = 7;
    private static final double FAR = 200;

    private static final MapCodec<ChasmField> DATA = RecordCodecBuilder.mapCodec(i -> i.group(
            NoiseHolder.CODEC.fieldOf("seeded_by").forGetter(f -> f.seeded),
            Codec.intRange(256, 8192).fieldOf("cell").forGetter(f -> f.cell),
            Codec.intRange(8, 256).fieldOf("min_half_width").forGetter(f -> f.thin),
            Codec.intRange(8, 256).fieldOf("max_half_width").forGetter(f -> f.wide),
            Codec.intRange(16, 4096).fieldOf("min_length").forGetter(f -> f.brief),
            Codec.intRange(16, 4096).fieldOf("max_length").forGetter(f -> f.lengthy),
            Codec.doubleRange(0, 1).fieldOf("chance").forGetter(f -> f.chance)
    ).apply(i, ChasmField::new));
    public static final KeyDispatchDataCodec<ChasmField> CODEC = KeyDispatchDataCodec.of(DATA);

    private final NoiseHolder seeded;
    private final int cell, thin, wide, brief, lengthy;
    private final double chance;
    private final Map<Long, Optional<Chasm>> known = new ConcurrentHashMap<>();

    private ChasmField(NoiseHolder seeded, int cell, int thin, int wide, int brief, int lengthy, double chance) {
        this.seeded = seeded;
        this.cell = cell;
        this.thin = thin;
        this.wide = Math.max(thin, wide);
        this.brief = brief;
        this.lengthy = Math.max(brief, lengthy);
        this.chance = chance;
    }

    private static final int PARTS = 14;

    /** One of them: its middle line, and how it wanders about that. */
    private static final class Chasm {
        final double[] x = new double[PARTS + 1], z = new double[PARTS + 1], half = new double[PARTS + 1];
        final double minX, maxX, minZ, maxZ;
        final SimplexNoise bends;

        Chasm(RandomSource r, double cx, double cz, double length, double width) {
            double a = r.nextDouble() * Math.PI, cos = Math.cos(a), sin = Math.sin(a), sway = 14 + r.nextDouble() * 22, turns = 0.8 + r.nextDouble() * 0.9, at = r.nextDouble() * Math.PI * 2;
            double x0 = 1.0E9, x1 = -1.0E9, z0 = 1.0E9, z1 = -1.0E9;
            for (int i = 0; i <= PARTS; i++) {
                double t = i / (double) PARTS, u = (t - 0.5) * length, v = Math.sin(at + t * turns * Math.PI * 2) * sway;
                x[i] = cx + cos * u - sin * v;
                z[i] = cz + sin * u + cos * v;
                half[i] = width * Math.pow(Math.sin(Math.PI * Mth.clamp(t, 0.02, 0.98)), 0.5) * (0.88 + r.nextDouble() * 0.24);
                x0 = Math.min(x0, x[i]);
                x1 = Math.max(x1, x[i]);
                z0 = Math.min(z0, z[i]);
                z1 = Math.max(z1, z[i]);
            }
            minX = x0 - width;
            maxX = x1 + width;
            minZ = z0 - width;
            maxZ = z1 + width;
            bends = new SimplexNoise(new LegacyRandomSource(r.nextLong()));
        }

        /** Blocks to the rim, more than 0 = inside. */
        double inside(double px, double pz) {
            double out = Math.max(Math.max(minX - px, px - maxX), Math.max(minZ - pz, pz - maxZ));
            if (out > 40) return -Math.min(FAR, out);
            double wx = px + bends.getValue(px / 90, pz / 90) * 11, wz = pz + bends.getValue(px / 90 + 40, pz / 90 - 40) * 11, best = -FAR;
            for (int i = 0; i < PARTS; i++) {
                double dx = x[i + 1] - x[i], dz = z[i + 1] - z[i], t = Mth.clamp(((wx - x[i]) * dx + (wz - z[i]) * dz) / (dx * dx + dz * dz), 0, 1);
                double ex = wx - x[i] - dx * t, ez = wz - z[i] - dz * t;
                best = Math.max(best, Mth.lerp(t, half[i], half[i + 1]) - Math.sqrt(ex * ex + ez * ez));
            }
            return best + bends.getValue(px / 26 + 90, pz / 26) * 3.5;
        }
    }

    private Optional<Chasm> chasm(int i, int k) {
        return known.computeIfAbsent((long) i << 32 | k & 0xFFFFFFFFL, c -> {
            long seed = Double.doubleToLongBits(seeded.getValue(1234.5 + i * 317.25, 0, 987.5 + k * 291.75)) ^ i * 341873128712L ^ k * 132897987541L;
            RandomSource r = new LegacyRandomSource(seed);
            r.nextLong();
            if (r.nextDouble() >= chance) return Optional.empty();
            double length = Mth.lerp(r.nextDouble(), brief, lengthy), width = Mth.lerp(r.nextDouble(), thin, wide);
            double play = Math.max(0, cell / 2.0 - length / 2 - width - 40);                  // all of it within its square, so nobody has to look at the ones next to it
            return Optional.of(new Chasm(r, (i + 0.5) * cell + (r.nextDouble() * 2 - 1) * play, (k + 0.5) * cell + (r.nextDouble() * 2 - 1) * play, length, width));
        });
    }

    @Override
    public double compute(FunctionContext at) {
        int x = at.blockX(), z = at.blockZ();
        Optional<Chasm> one = chasm(Math.floorDiv(x, cell), Math.floorDiv(z, cell));
        double in = one.isEmpty() ? -FAR : Math.max(-FAR, one.get().inside(x + 0.5, z + 0.5));
        return (in > -LIP ? 20 : -20) + in / 100;
    }

    /** Blocks to the rim of the nearest chasm here, more than 0 = inside; -200 where it is farther than that, or there are none in this world. */
    public static double inside(RandomState state, int x, int z) {
        double v = state.sampler().erosion().compute(new SinglePointContext(x, 0, z));
        return v > 10 ? (v - 20) * 100 : v < -10 ? (v + 20) * 100 : -FAR;
    }

    public static double inside(ServerLevel level, int x, int z) {
        return inside(level.getChunkSource().randomState(), x, z);
    }

    /** Does a chasm, with its lip, come into this box, seen from above? */
    public static boolean touches(RandomState state, BoundingBox box) {
        if (inside(state, box.getCenter().getX(), box.getCenter().getZ()) < -Math.min(FAR - 1, Math.hypot(box.getXSpan(), box.getZSpan()) / 2 + 60)) return false;
        for (int x = box.minX(); ; x = Math.min(box.maxX(), x + 8)) {
            for (int z = box.minZ(); ; z = Math.min(box.maxZ(), z + 8)) {
                if (inside(state, x, z) > -LIP) return true;
                if (z >= box.maxZ()) break;
            }
            if (x >= box.maxX()) return false;
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ChasmField(visitor.visitNoise(seeded), cell, thin, wide, brief, lengthy, chance));
    }

    @Override
    public double minValue() {
        return -23;
    }

    @Override
    public double maxValue() {
        return 25;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
