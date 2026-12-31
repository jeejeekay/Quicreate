package IGoByJake.quicreate.boss.client;

import net.minecraft.util.Mth;

/** What closes in as each boss begins, see {@link Fanfare}. All of it is squares, worked out for column and tick; there are no pictures. */
public final class Looks {
    private static final int GO = Fanfare.GO, ROWS = Fanfare.ROWS, BOARD = 7;
    /** How the end of a board is broken. */
    private static final int[] SPLIT = {0, 2, 1, -1, 2, 0, -2, 1, 0, 3, -1, 1, 2, -1, 0, 1};

    private Looks() {
    }

    /** Sea, black at the back and foam in front. The lower one sinks, the upper one swells and runs off. */
    public static final Fanfare.Look SEA = new Fanfare.Look(new int[]{0xFFFFFF, 0xFFFFFF, 0x1C6A98, 0x0E3B5C}, 0xFFFFFFFF, 0xFF3A9CCB, 0xFF0A1A28) {
        @Override
        protected float depth(boolean low, int x, float t) {
            float k = t - GO, in = Fanfare.ease(t / 6) * (1 + 0.16F * Mth.sin(Math.min(1, t / 9) * Mth.PI));
            if (low) return (k > 0 ? Mth.lerp(Fanfare.ease(k / 8), 13, -6) : 13 * in) - Mth.sin(x * 0.15F - t * 0.4F + 2) - 0.8F * Mth.sin(x * 0.39F + t * 0.65F);
            float deep = k < 1 ? 8 * in : k < 5 ? Mth.lerp(Fanfare.ease((k - 1) / 4), 8, 14) : Mth.lerp(Fanfare.ease((k - 6) / 13), 14, -4);
            return deep + (Mth.sin(x * 0.17F + t * 0.45F) + 0.8F * Mth.sin(x * 0.43F - t * 0.7F)) * Math.min(1, t / 4);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            boolean spray = (x * 31 + (low ? ROWS - 1 - y : y) * 17 + (int) (t / 2) * 13) % 7 < 3;
            return deep < 1.1F || deep < 2.1F && spray ? 0xFFFFFFFF : deep < 3.4F ? 0xFF8FD8F0 : deep < 5 ? 0xFF3A9CCB : deep < 6.6F ? 0xFF1C5C86 : 0xFF0A1A28;
        }
    };

    /** Boards of a wreck, some with the red of the ship still on them, rime on their broken ends and ice hanging from the upper ones. One after the other they are driven in, and give way. */
    public static final Fanfare.Look WRECK = new Fanfare.Look(new int[]{0xFFFFFF, 0xC9F1FA, 0xC9503A, 0x5A1D18}, 0xFFFFFFFF, 0xFF86CFE6, 0xFF140B08) {
        @Override
        protected float depth(boolean low, int x, float t) {
            float d = board(low, x, t);
            return low ? d : Math.max(d, d + 0.9F * Math.max(0, icicle(x, Math.min(t, GO))));
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            float in = board(low, x, t) - depth(low, x, t) + deep;         // how deep behind the end of the board
            if (!low && in <= 0) return deep < 1.2F ? 0xFFFFFFFF : deep < 3 ? 0xFFC9F1FA : 0xFF86CFE6;
            if (in < 1.1F + 1.6F * r(x, 77) * Fanfare.ease((t - 5) / 6)) return r(x, 78 + y) < 0.6F ? 0xFFFFFFFF : 0xFFC9F1FA;
            return wood(low, x, in);
        }
    };

    private static float r(int a, int b) {
        int h = a * 73428767 ^ b * 912931;
        h = (h ^ h >>> 13) * 1274126177;
        return (h >>> 16 & 1023) / 1023F;
    }

    private static float springs(float q) {
        q = Mth.clamp(q, 0, 1) - 1;
        return 1 + 2.4F * q * q * q + 1.4F * q * q;
    }

    /** Boards driven in one after the other, broken off at the front; then they give way one by one. */
    private static float board(boolean low, int x, float t) {
        int i = x / BOARD, s = low ? 1 : 2;
        float k = t - GO - r(i, s + 4) * 5, in = springs((t - r(i, s) * 4) / 5), long_ = (low ? 14.5F : 9) + (r(i, s + 8) - 0.5F) * 3.4F;
        float d = long_ * in;
        if (k > 0) d = low ? d - 0.42F * k * k : k < 3 ? d + 1.1F * k : d + 3.3F - 0.3F * (k - 3) * (k - 3);
        return d + SPLIT[(x * 5 + i * 3 + s) & 15] * 0.55F;
    }

    private static int wood(boolean low, int x, float deep) {
        int i = x / BOARD, c = x % BOARD, along = (int) deep;
        if (c == BOARD - 1) return 0xFF140B08;
        boolean red = r(i, low ? 21 : 22) < 0.3F;
        if (deep < 1.1F) return red ? 0xFFF2A07A : 0xFFE2B27C;
        if (deep > 7.4F + (r(i, 30) - 0.5F) * 2) return 0xFF140B08;
        if (along == 4 && (c == 1 || c == BOARD - 3)) return 0xFFB9C4C8;                  // nails
        float grain = r(x, 40 + (along + (int) (r(x, 3) * 9)) / 4);
        int[] w = red ? new int[]{0xFFC9503A, 0xFFA83A2C, 0xFF7C2620} : new int[]{0xFFA9713F, 0xFF8A5630, 0xFF643B22};
        return c == 0 ? w[0] : w[deep > 5.4F ? 2 : grain < 0.35F ? 2 : grain < 0.75F ? 1 : 0];
    }

    /** How far the ice hangs down in this column. */
    private static float icicle(int x, float t) {
        float most = -9;
        for (int i = x / 6 - 2; i <= x / 6 + 2; i++) {
            float at = i * 6 + 3 + (r(i, 61) - 0.5F) * 5 + (r(i, 64) - 0.5F) * 2, half = 3 + 3 * r(i, 62), off = Math.abs(x - at) / half;
            if (off < 1) most = Math.max(most, 6.5F * (0.45F + 0.75F * r(i, 63)) * springs((t - 5 - r(i, 66) * 5) / 4) * (1 - off));
        }
        return most;
    }
}
