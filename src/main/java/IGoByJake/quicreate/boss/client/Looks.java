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

    /** How far the lower one has gone down, or the upper one up, since the name had its time. */
    private static float gone(boolean low, float k) {
        return k <= 0 ? 0 : low ? 0.4F * k * k : k < 4 ? -1.2F * Mth.sin(k / 4 * Mth.PI) : 0.14F * (k - 4) * (k - 4);
    }

    /** On which side of its point the last crystal was looked at: -1 the light one, 1 the dark one. */
    private static float side;

    private static float crystal(boolean low, int x, float t) {
        float best = Math.min(1, t / 3) * (low ? 9 : 3.5F) - gone(low, t - GO - 2);           // what they grow out of
        side = 9;
        int step = 8;
        for (int i = x / step - 2; i <= x / step + 2; i++) {
            int s = low ? 11 : 31;
            float at = i * step + 4 + (r(i, s) - 0.5F) * 6, half = 2.6F + 2.6F * r(i, s + 1), tall = (low ? 8 : 10) * (0.4F + 0.7F * r(i, s + 2)), k = t - GO - r(i, s + 4) * 4;
            float in = springs((t - r(i, s + 5) * 6) / 4), lean = (r(i, s + 3) - 0.5F) * 0.7F, foot = (low ? 10 : 4.5F) * Math.min(1, t / 3), long_ = foot + tall * in;
            float off = (x - at - lean * long_ * 0.5F) / half, d = Math.abs(off) >= 1 ? -9 : long_ - Math.abs(off) * half * 1.1F;
            d -= gone(low, k);
            if (d > best) {
                best = d;
                side = off;
            }
        }
        return best;
    }

    /** Its teeth: diamond, cut to points, and a light that goes along them. */
    public static final Fanfare.Look DIAMOND = new Fanfare.Look(new int[]{0xFFFFFF, 0xA1FBE8, 0x4AEDD9, 0x145E53}, 0xFFFFFFFF, 0xFF4AEDD9, 0xFF051A1C) {
        @Override
        protected float depth(boolean low, int x, float t) {
            return crystal(low, x, t);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            crystal(low, x, t);
            if (side > 1) return deep < 1.1F ? 0xFF1C8A8C : deep < 2.2F ? 0xFF0E4448 : 0xFF051A1C;
            boolean shine = Math.abs((x + y * 2) % 60 - (t - 6) * 5 % 60) < 1.6F;
            if (deep < 1.1F) return 0xFFFFFFFF;
            if (deep > 10.5F) return 0xFF051A1C;
            int[] c = deep < 6 ? new int[]{0xFFD8FFF7, 0xFFA1FBE8, 0xFF4AEDD9, 0xFF2CC5BC} : new int[]{0xFF39D6C6, 0xFF20B5AC, 0xFF1C8A8C, 0xFF145E63};
            return shine && deep < 7 ? 0xFFFFFFFF : side < -0.55F ? c[0] : side < 0 ? c[1] : side < 0.55F ? c[2] : c[3];
        }
    };

    /** The edge of its own wing, spotted, one beat after the other running along it. */
    public static final Fanfare.Look WINGS = new Fanfare.Look(new int[]{0xFFFFFF, 0xDDE4FF, 0x8E9CF0, 0x3C3F90}, 0xFFFFFFFF, 0xFF8E9CF0, 0xFF0C0C26) {
        @Override
        protected float depth(boolean low, int x, float t) {
            float in = springs(t / 8), beat = Mth.sin(x * 0.075F - t * 0.33F + (low ? 0 : 2.4F));
            return ((low ? 14.5F : 7.5F) + 2.6F * beat + 0.7F * Mth.sin(x * 0.33F - t * 0.8F)) * in - gone(low, t - GO);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            if (deep < 1.1F) return 0xFFFFFFFF;
            if (deep < 2.4F) return 0xFFDDE4FF;
            int a = Math.floorDiv(x, 5), b = (int) (deep - 2.4F) / 3;
            boolean spot = deep < 7 && r(a, b + 40) < 0.45F && Math.floorMod(x, 5) > 0 && Math.floorMod(x, 5) < (r(a, b + 50) < 0.5F ? 3 : 2) && (int) (deep - 2.4F) % 3 < 2;
            if (spot) return 0xFFFFF8DC;
            return deep < 5 ? 0xFF8E9CF0 : deep < 6.4F ? 0xFF5E68C4 : deep < 7.4F ? 0xFF34387E : 0xFF0C0C26;
        }
    };

    private static float sculk(boolean low, int x, float t) {
        float grows = Fanfare.ease((t - r(x / 3, 5) * 3) / 6), drip = 0;
        int i = Math.floorDiv(x, 4);
        if (r(i, low ? 6 : 7) < 0.45F && Math.floorMod(x, 4) < 2) drip = (1.5F + 5 * r(i, 8)) * Fanfare.ease((t - 4 - 6 * r(i, 9)) / 8) * (low ? 0.6F : 1);
        float k = t - GO - r(i, 10) * 4;
        return ((low ? 14.5F : 6.5F) + 1.6F * Mth.sin(x * 0.21F + (low ? 1 : 4)) + 1.1F * Mth.sin(x * 0.53F)) * grows + drip - gone(low, k);
    }

    private static int sculkHue(boolean low, int x, int y, float deep, float t) {
        float n = r(x * 3 + (low ? 1 : 0), y * 5 + 2), pulse = 0.5F + 0.5F * Mth.sin(t * 0.4F - x * 0.12F);
        if (deep < 1.1F) return pulse > 0.55F ? 0xFF29DFEB : 0xFF1A8C99;
        if (deep > (low ? 5.5F : 8.5F)) return 0xFF050D12;
        if (n > 0.95F) return pulse > 0.35F ? 0xFFA8FBFF : 0xFF29DFEB;
        if (n > 0.86F) return pulse > 0.5F ? 0xFF29DFEB : 0xFF0F6470;
        return n < 0.3F ? 0xFF0A1A22 : n < 0.65F ? 0xFF0D2A34 : 0xFF11404C;
    }

    private static final int[] ECHO = {0xFFFFFF, 0x29DFEB, 0x0F7A88, 0x0A2C36};

    /** Sculk grows in from above; from below come his own, each a picture for itself (textures/gui/fanfare/rats.png: five of them, and under each what glows), three rows of them pasted one over the other. */
    public static final Fanfare.Look COURT = new Fanfare.Look(ECHO, 0xFFE8FFFF, 0xFF29DFEB, 0xFF050D12) {
        private static final int KINDS = 5, SIZE = 32;
        private final net.minecraft.resources.ResourceLocation rats = IGoByJake.quicreate.boss.Bosses.id("textures/gui/fanfare/rats.png");

        @Override
        protected float depth(boolean low, int x, float t) {
            return low ? 0 : sculk(false, x, t);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            return sculkHue(low, x, y, deep, t);
        }

        @Override
        protected void over(net.minecraft.client.gui.GuiGraphics g, float t, int w, int h) {
            float u = h / (float) ROWS, big = 0.72F * u, wide = SIZE * big;
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            for (int row = 0; row < 3; row++) {
                float light = 0.5F + 0.25F * row, step = wide * (row == 1 ? 0.52F : 0.6F);
                int n = (int) Math.ceil(w / step) + 1, last = -1;
                for (int k = 0; k < n; k++) {
                    int s = 100 + row * 40, kind = (int) (r(k, s) * KINDS);
                    if (kind == last) kind = (kind + 1) % KINDS;             // never the same one twice side by side
                    last = kind;
                    float up = springs((t - 6 * r(k, s + 1)) / 6), late = t - GO - 5 * r(k, s + 2), down = late > 0 ? 0.42F * late * late : 0;
                    float bob = Math.abs(Mth.sin(t * (0.22F + 0.16F * r(k, s + 3)) + 6 * r(k, s + 4))) * 1.7F, x = (k - 0.5F + (r(k, s + 5) - 0.5F) * 0.7F) * step - wide * 0.2F;
                    float y = h - (up * (20 + 5 * (2 - row) + 4 * (r(k, s + 6) - 0.5F)) + bob * up - down) * u;
                    if (y > h) continue;
                    boolean turned = r(k, s + 7) < 0.5F;
                    g.pose().pushPose();
                    g.pose().translate(turned ? x + wide : x, y, 0);
                    g.pose().scale(turned ? -big : big, big, 1);
                    com.mojang.blaze3d.systems.RenderSystem.disableCull();
                    g.setColor(light, light, light, 1);
                    g.blit(rats, 0, 0, kind * SIZE, 0, SIZE, SIZE, KINDS * SIZE, 2 * SIZE);
                    g.setColor(1, 1, 1, 1);
                    g.blit(rats, 0, 0, kind * SIZE, SIZE, SIZE, SIZE, KINDS * SIZE, 2 * SIZE);
                    com.mojang.blaze3d.systems.RenderSystem.enableCull();
                    g.pose().popPose();
                }
            }
            float in = Mth.clamp((t - 3) / 5, 0, 1) * (1 - Mth.clamp((t - GO) / 6, 0, 1));                 // dark at their feet, for the name
            for (int i = 0; i < 12; i++) g.fill(0, (int) (h - (i + 1) * u), w, (int) (h - i * u), (int) (in * Math.min(235, 270 - i * i * 1.8F)) << 24 | 0x050D12);
            g.flush();
        }
    };
}
