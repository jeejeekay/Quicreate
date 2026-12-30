package IGoByJake.quicreate.worldgen;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Arrays;

/**
 * The noises of Alex's Caves that do not change with the height: its ocean trenches, acid pits and canyons ask for the same few of them again
 * for every block of a column. The last ones are kept, for each thread on its own.
 */
public final class QuickNoise {
    private static final int SIZE = 1 << 13;
    private static final ThreadLocal<QuickNoise> OWN = ThreadLocal.withInitial(QuickNoise::new);

    private final int[] xs = new int[SIZE], zs = new int[SIZE], rates = new int[SIZE];
    private final float[] values = new float[SIZE];

    private static final MethodHandle NOISE = find();

    private static MethodHandle find() {
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("com.github.alexmodguy.alexscaves.server.misc.ACMath"), "sampleNoise3D",
                    MethodType.methodType(float.class, int.class, int.class, int.class, float.class));
        } catch (ReflectiveOperationException e) {
            return MethodHandles.dropArguments(MethodHandles.constant(float.class, 0F), 0, int.class, int.class, int.class, float.class);
        }
    }

    /** Alex's Caves' own noise. */
    public static float noise(int x, int y, int z, float rate) {
        try {
            return (float) NOISE.invokeExact(x, y, z, rate);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    /** How much farther than its own size an acid pit can reach, squared: 0.7 times 1.94, the most its sums
     * can come to. (Where two of them turn negative together the mod digs a stray block far outside of the pit, about one in 7000: those stay rock.) */
    public static final double PIT = 1.36;

    /** Whether a block is farther from the middle of an acid pit than the pit could reach there, however wide its noise makes it. */
    public static boolean pastPit(int dx, int dy, int dz, int radius, int height, float high) {
        if (high <= 0) return false;
        float down = 1 - Math.abs(dy) / (height * high);
        return down > 0 && (double) dx * dx + (double) dz * dz > Math.min(down, 0.7) / 0.7 * PIT * radius * radius + 1;
    }

    /** Whether all of a piece of 16 by 16 blocks lies farther from a cave's middle, seen from above, than the square root of this. */
    public static boolean past(net.minecraft.core.BlockPos corner, net.minecraft.core.BlockPos middle, double reach) {
        double dx = Math.max(0, Math.max(corner.getX() - middle.getX(), middle.getX() - corner.getX() - 15)), dz = Math.max(0, Math.max(corner.getZ() - middle.getZ(), middle.getZ() - corner.getZ() - 15));
        return dx * dx + dz * dz > reach;
    }

    /** A noise that is the same for ten blocks on end up a column: worked out once for them. */
    public static float layer(int x, int layer, int z, float rate) {
        float key = rate * 1000 + layer, value = known(x, z, key, true);
        if (value == value) return value;
        value = noise(x, layer, z, rate);
        keep(x, z, key, true, value);
        return value;
    }

    private QuickNoise() {
        Arrays.fill(values, Float.NaN);
    }

    private static int slot(int x, int z, int rate) {
        int h = (x * 31 + z) * 0x9E3779B1 ^ rate * 0x85EBCA6B;
        return (h ^ h >>> 15) & SIZE - 1;
    }

    /** @param flat whether it is the noise with only two numbers, which is another one */
    private static int rate(float rate, boolean flat) {
        return Float.floatToRawIntBits(flat ? -rate : rate);
    }

    /** What was worked out for this column before, or not a number. */
    public static float known(int x, int z, float rate, boolean flat) {
        QuickNoise q = OWN.get();
        int r = rate(rate, flat), i = slot(x, z, r);
        return q.xs[i] == x && q.zs[i] == z && q.rates[i] == r ? q.values[i] : Float.NaN;
    }

    public static void keep(int x, int z, float rate, boolean flat, float value) {
        QuickNoise q = OWN.get();
        int r = rate(rate, flat), i = slot(x, z, r);
        q.xs[i] = x;
        q.zs[i] = z;
        q.rates[i] = r;
        q.values[i] = value;
    }
}
