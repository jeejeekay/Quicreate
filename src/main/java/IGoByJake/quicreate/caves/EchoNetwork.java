package IGoByJake.quicreate.caves;

import java.util.HashMap;
import java.util.Map;

/**
 * Echo channels: one shared energy pool per tuning item per dimension. Sending relays fill it,
 * receiving relays drain it. Server thread only; the pools are not saved (a restart loses what is
 * in transit, never what is in batteries).
 */
final class EchoNetwork {

    /** Most FE a channel holds. Placeholder for balance. */
    static final long CAPACITY = 200_000;

    private static final Map<String, long[]> POOLS = new HashMap<>();

    private EchoNetwork() {
    }

    static long stored(String key) {
        long[] p = POOLS.get(key);
        return p == null ? 0 : p[0];
    }

    static int add(String key, int amount, boolean simulate) {
        long[] p = POOLS.computeIfAbsent(key, k -> new long[1]);
        int in = (int) Math.max(0, Math.min(amount, CAPACITY - p[0]));
        if (!simulate) p[0] += in;
        return in;
    }

    static int take(String key, int amount, boolean simulate) {
        long[] p = POOLS.get(key);
        if (p == null) return 0;
        int out = (int) Math.max(0, Math.min(amount, p[0]));
        if (!simulate) p[0] -= out;
        return out;
    }

    static void clear() {
        POOLS.clear();
    }
}
