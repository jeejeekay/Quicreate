package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What closes in as each boss begins, see {@link Fanfare}. Squares, worked out for column and tick, and pictures pasted over one another (textures/gui/fanfare). For the bosses of other mods see {@link Planets}. */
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
    }.out(3F, 2.5F);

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
    }.out(4F, 3F);

    static float r(int a, int b) {
        int h = a * 73428767 ^ b * 912931;
        h = (h ^ h >>> 13) * 1274126177;
        return (h >>> 16 & 1023) / 1023F;
    }

    static float springs(float q) {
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
    static float gone(boolean low, float k) {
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
    }.out(5F, 4F);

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
    }.out(4F, 2.5F);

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
    private static final class Court extends Fanfare.Look {
        private static final int KINDS = 5, SIZE = 32;
        private final ResourceLocation rats = Bosses.id("textures/gui/fanfare/rats.png");

        private Court() {
            super(ECHO, 0xFFE8FFFF, 0xFF29DFEB, 0xFF050D12);
        }

        @Override
        protected float depth(boolean low, int x, float t) {
            return low ? 0 : sculk(false, x, t);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            return sculkHue(low, x, y, deep, t);
        }

        @Override
        protected void over(GuiGraphics g, float t, int w, int h) {
            float u = h / (float) ROWS, big = 0.6F * u, wide = SIZE * big;
            RenderSystem.enableBlend();
            for (int row = 0; row < 3; row++) {
                float light = 0.5F + 0.25F * row, step = wide * (row == 1 ? 0.52F : 0.6F);
                int n = (int) Math.ceil(w / step) + 1, last = -1;
                for (int k = 0; k < n; k++) {
                    int s = 100 + row * 40, kind = (int) (r(k, s) * KINDS);
                    if (kind == last) kind = (kind + 1) % KINDS;             // never the same one twice side by side
                    last = kind;
                    float up = springs((t - 6 * r(k, s + 1)) / 6), late = t - GO - 5 * r(k, s + 2), down = late > 0 ? 0.42F * late * late : 0;
                    float bob = Math.abs(Mth.sin(t * (0.22F + 0.16F * r(k, s + 3)) + 6 * r(k, s + 4))) * 1.7F, x = (k - 0.5F + (r(k, s + 5) - 0.5F) * 0.7F) * step - wide * 0.2F;
                    float y = h - (up * (15 + 3.8F * (2 - row) + 2.4F * (r(k, s + 6) - 0.5F)) + bob * up - down) * u;
                    if (y > h) continue;
                    boolean turned = r(k, s + 7) < 0.5F;
                    g.pose().pushPose();
                    g.pose().translate(turned ? x + wide : x, y, 0);
                    g.pose().scale(turned ? -big : big, big, 1);
                    RenderSystem.disableCull();
                    g.setColor(light, light, light, 1);
                    g.blit(rats, 0, 0, kind * SIZE, 0, SIZE, SIZE, KINDS * SIZE, 2 * SIZE);
                    g.setColor(1, 1, 1, 1);
                    g.blit(rats, 0, 0, kind * SIZE, SIZE, SIZE, SIZE, KINDS * SIZE, 2 * SIZE);
                    RenderSystem.enableCull();
                    g.pose().popPose();
                }
            }
            float in = Mth.clamp((t - 3) / 5, 0, 1) * (1 - Mth.clamp((t - GO) / 6, 0, 1));                 // dark at their feet, for the name
            for (int i = 0; i < 12; i++) g.fill(0, (int) (h - (i + 1) * u), w, (int) (h - i * u), (int) (in * Math.min(235, 270 - i * i * 1.8F)) << 24 | 0x050D12);
            g.flush();
        }
    }

    public static final Fanfare.Look COURT = new Court().out(7, 3);

    static int mix(int a, int b, float q) {
        q = Mth.clamp(q, 0, 1);
        int o = 0xFF;
        for (int i = 16; i >= 0; i -= 8) o = o << 8 | (int) Mth.lerp(q, a >> i & 255, b >> i & 255);
        return o;
    }

    /** From the red one on the left to the blue one on the right. */
    private static float blue(int x) {
        return Mth.clamp((x - 47) / 12F, 0, 1);
    }

    private abstract static class Poles extends Fanfare.Look {
        Poles() {
            super(new int[]{0xFFFFFF, 0xFF5A4A, 0x4A9AFF, 0xB8BCC8}, 0xFFFFFFFF, 0xFFE03A34, 0xFF0C0A10);
        }

        @Override
        protected int under(float at) {
            return mix(0xE83A30, 0x3A86F0, (at - 0.45F) * 8);
        }
    }

    /** Pictures of the same size on one sheet. */
    private record Sheet(ResourceLocation at, int w, int h, int cols, int rows) {
        Sheet(String name, int w, int h, int cols, int rows) {
            this(Bosses.id("textures/gui/fanfare/" + name + ".png"), w, h, cols, rows);
        }

        /** One of them with its middle there; turned about it; big = how large a pixel of it is. */
        void put(GuiGraphics g, int n, float x, float y, float big, float turned, boolean back, boolean down, float light) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            if (turned != 0) g.pose().mulPose(Axis.ZP.rotationDegrees(turned));
            g.pose().scale(back ? -big : big, down ? -big : big, 1);
            g.pose().translate(-w / 2F, -h / 2F, 0);
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            g.setColor(light, light, light, 1);
            g.blit(at, 0, 0, n % cols * w, n / cols * h, w, h, cols * w, rows * h);
            g.setColor(1, 1, 1, 1);
            RenderSystem.enableCull();
            g.pose().popPose();
        }
    }

    /** What the name stands on: dark, in the squares of the rest, so many of them high. */
    static void shade(GuiGraphics g, float t, int w, int h, float high, int hue) {
        float u = h / (float) ROWS, up = high * Mth.clamp(t / 4, 0, 1) - gone(true, t - GO);
        for (int i = 0; i < up; i++) g.fill(0, Math.round(h - (i + 1) * u), w, Math.round(h - i * u), (i > up - 2 ? 0x90 : i > up - 3 ? 0xC0 : 0xF0) << 24 | hue);
    }

    /** All in pieces: nothing worked out square by square but a strip at the edge. */
    private abstract static class Pasted extends Fanfare.Look {
        final int dark;

        Pasted(int[] darts, int ink, int under, int round) {
            super(darts, ink, under, round);
            dark = round & 0xFFFFFF;
        }

        @Override
        protected float depth(boolean low, int x, float t) {
            return low ? 0 : 3 * Math.min(1, t / 3) + 0.6F * Mth.sin(x * 0.4F) - gone(false, t - GO);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            return 0xFF000000 | dark;
        }
    }

    private static final Sheet SPIRES = new Sheet("spires", 20, 40, 6, 2);

    /** Galena in steps, the light of it in the cracks, and blocks of magnet between: red on this side, blue on that. */
    public static final Fanfare.Look GALENA = new Poles() {
        @Override
        protected boolean both() {
            return true;
        }

        @Override
        protected float depth(boolean low, int x, float t) {
            float k = t - GO - 3 * r(x / 5, 610);
            return ((low ? 9 : 3.2F) + 1.8F * r(x / 4, low ? 601 : 602)) * springs((t - 2 * r(x / 9, 603)) / 4) - gone(low, k);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            if (deep > (low ? 3 : 2.4F)) return 0xFF0C0A10;
            return deep < 1 ? 0xFF5A4D64 : r(x / 3, y / 2 + 620) < 0.5F ? 0xFF42384C : 0xFF2E2637;
        }

        @Override
        protected void over(GuiGraphics g, float t, int w, int h) {
            float u = h / (float) ROWS, big = 0.45F * u;
            for (int side = 0; side < 2; side++) for (int row = 0; row < 2; row++) {
                boolean low = side == 1;
                float step = (row == 0 ? 9 : 11.5F) * u;
                int n = (int) (w / step) + 2;
                for (int i = 0; i < n; i++) {
                    int s = 630 + side * 20 + row * 40;
                    float x = (i - 0.3F + 0.7F * (r(i, s) - 0.5F) + row * 0.4F) * step, k = t - GO - 4 * r(i, s + 1);
                    int kind = (int) (r(i, s + 2) * 6);
                    if (low && kind > 3 && r(i, s + 3) < 0.5F) kind -= 4;                  // magnet rather hangs than stands
                    float up = springs((t - 1 - 5 * r(i, s + 4)) / 4), foot = low ? 3.5F : -7 - 2 * row, high = (foot + 40 * 0.45F * up) - gone(low, k);
                    float shakes = 0.12F * Mth.sin(t * 2.6F + i * 2) * u;
                    SPIRES.put(g, kind + (x > w / 2F ? 6 : 0), x + shakes, low ? h - high * u + 20 * big : high * u - 20 * big, big, 0, r(i, s + 5) < 0.5F, !low, row == 0 ? 0.65F : 1);
                }
            }
            shade(g, t, w, h, 9.5F, 0x0C0A10);
        }
    }.out(6.5F, 3F);

    private static final Sheet FINGERS = new Sheet("fingers", 24, 48, 4, 1);

    /** The rays of its nose above, feeling about; and below, at the sides, clear of the name, the claws of both its hands, four and four, drumming, before they come down. */
    public static final Fanfare.Look HANDS = new Fanfare.Look(new int[]{0xFFFFFF, 0xF2A0AE, 0xC8405C, 0x5A1428}, 0xFFFFF0EC, 0xFFD85A74, 0xFF1C060E) {
        @Override
        protected float depth(boolean low, int x, float t) {
            return low ? 0 : 13;
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            float step = 5.4F;
            int found = 0, i0 = (int) (x / step);
            for (int i = i0 - 2; i <= i0 + 2; i++) {
                float long_ = 6.5F + 4 * r(i, 701), up = springs((t - 5 * r(i, 702)) / 6), end = long_ * up - gone(false, t - GO - r(i, 703) * 4);
                if (y > end) continue;
                float q = y / long_, at = (i + 0.5F) * step + (r(i, 704) - 0.5F) * 3 + Mth.sin(y * 0.34F - t * 0.34F + i * 1.7F) * 2.6F * q * q + (r(i, 705) - 0.5F) * 5 * q;
                float half = 2 - 0.8F * q + (y > end - 1.6F ? 0.4F : 0), off = (x - at) / half;
                if (Math.abs(off) > 1 + 1 / half) continue;
                found = Math.abs(off) > 1 ? 0xFF2A0812 : y > end - 1.8F ? 0xFFFFC4C4 : (y + i) % 3 == 0 ? 0xFF9A2C48 : off < -0.3F ? 0xFFF2A0AE : off < 0.4F ? 0xFFD85A74 : 0xFFA83450;
            }
            return found == 0 && y < 2.5F * Math.min(1, t / 3) - gone(false, t - GO) ? 0xFF1C060E : found;
        }

        @Override
        protected void over(GuiGraphics g, float t, int w, int h) {
            float u = h / (float) ROWS, big = 0.47F * u;
            for (int hand = 0; hand < 2; hand++) for (int f = 0; f < 4; f++) {
                float in = (2.6F + f * 6.1F) * u, x = hand == 0 ? in : w - in, up = springs((t - 1 - f * 1.4F) / 5), k = t - GO - f * 0.8F;
                float drums = t > 9 && k < 0 ? Math.max(0, Mth.sin(t * 0.55F - f * 0.9F + hand)) * 2.2F : 0, claws = k > 0 ? k < 3 ? 1.6F * k / 3 : 1.6F - 0.7F * (k - 3) * (k - 3) : 0;
                float high = 20.5F * up - drums + claws;
                FINGERS.put(g, f, x, h - high * u + 24 * big, big, (hand == 0 ? 1 : -1) * (f * 4 - 5), hand == 1, false, 1);
            }
            shade(g, t, w, h, 9, 0x1C060E);
        }
    }.out(5.5F, 3.5F);

    private static final Sheet BACK = new Sheet("spine", 28, 36, 5, 1);
    private static final int[] SAND = {0xFFFFFF, 0xFFE2A0, 0xFFA030, 0x5A2C0C};

    /** Its own backbone, twice, put together bone by bone as it is itself, with a band of gold or lapis where one gave out: one straight line, and something alive still runs through it. */
    public static final Fanfare.Look SPINE = new Pasted(SAND, 0xFFFFF6DC, 0xFFFFA030, 0xFF1A0F06) {
        @Override
        protected boolean both() {
            return true;
        }

        @Override
        protected void over(GuiGraphics g, float t, int w, int h) {
            float u = h / (float) ROWS, big = 0.46F * u, step = 20 * big;
            shade(g, t, w, h, 9.5F, 0x1A0F06);
            for (int side = 0; side < 2; side++) {
                boolean low = side == 1;
                int n = (int) (w / step) + 3;
                for (int i = 0; i < n; i++) {
                    int turn = low ? i : n - 1 - i;
                    float in = Mth.clamp((t - turn * 0.28F - r(i, 801)) / 5, 0, 1), k = Math.max(0, t - GO - 4 * r(i, 802));
                    in = springs(in);
                    float x = (i - 0.8F) * step + (1 - in) * (r(i, 803) - 0.5F) * 30 * u, wave = Mth.sin(i * 0.3F - t * 0.24F + side * 2), lean = Mth.cos(i * 0.3F - t * 0.24F + side * 2) * 2.2F;
                    float y = (low ? 13.4F : 2.4F) + (low ? 0.6F : 0.45F) * wave - (1 - in) * 16 - gone(low, k), spin = (1 - in) * 200 * (r(i, 804) - 0.5F) + k * 14 * (r(i, 805) - 0.5F);
                    int kind = i % 7 == 3 ? 3 : i % 11 == 8 ? 4 : Math.min(2, (int) (r(i, 806 + side) * 3));
                    BACK.put(g, kind, x, low ? h - y * u : y * u, big, (low ? -lean : lean) + spin, !low, !low, 1);
                }
            }
        }
    }.out(4.5F, 1.5F);

    private static final int[] TOXIC = {0xFFFFFF, 0xD8FF70, 0x7CE83A, 0x1C5A1C};

    private static int slime(boolean low, int x, int y, float deep) {
        if (deep < 1.1F) return 0xFFE4FF9A;
        if (deep < 2.2F) return 0xFFA8F63C;
        return deep < 3.8F ? 0xFF5CC428 : deep < 5.4F ? 0xFF2C7A20 : deep < 7 ? 0xFF153F16 : 0xFF081808;
    }

    private static float drips(int x, float t) {
        float best = 2.2F * Math.min(1, t / 3) + 0.8F * Mth.sin(x * 0.35F);
        for (int i = x / 7 - 1; i <= x / 7 + 1; i++) {
            float at = i * 7 + 3.5F + (r(i, 901) - 0.5F) * 4, half = 1.3F + 1.6F * r(i, 902), off = Math.abs(x - at) / half, long_ = (2 + 6.5F * r(i, 903)) * Fanfare.ease((t - 5 * r(i, 904)) / 9);
            if (off < 1.6F) best = Math.max(best, 1.6F + long_ * (float) Math.sqrt(Math.max(0, 1 - off * off / 2.56F)));
        }
        return best - gone(false, t - GO);
    }

    /** Waste: it runs down from above, and below it boils. */
    public static final Fanfare.Look WASTE = new Fanfare.Look(TOXIC, 0xFFF6FFDC, 0xFF7CE83A, 0xFF081808) {
        private int bubble(int x, int y, float top, float t) {
            for (int i = x / 9 - 1; i <= x / 9 + 1; i++) {
                float all = 14 + 10 * r(i, 911), q = ((t + 40 * r(i, 912)) % all) / all, big = 0.8F + 2.6F * q * (0.6F + 0.4F * r(i, 913)), at = i * 9 + 4 + 5 * (r(i, 914) - 0.5F), high = top - 1.5F + 3.2F * q;
                if (q > 0.93F) {                                      // it has burst: drops to either side
                    if (Math.abs(Math.abs(x - at) - 3) < 0.7F && Math.abs(y - high - 2) < 0.8F) return 0xFFE4FF9A;
                    continue;
                }
                float d = (float) Math.hypot(x - at, y - high);
                if (d < big) return d > big - 1.1F ? 0xFFD8FF70 : x < at && y > high ? 0xFFFFFFFF : 0xFF5CC428;
            }
            return 0;
        }

        private float top(int x, float t) {
            return (11.5F + 0.8F * Mth.sin(x * 0.2F + t * 0.22F) + 0.6F * Mth.sin(x * 0.47F - t * 0.3F)) * springs(t / 6) - gone(true, t - GO);
        }

        @Override
        protected float depth(boolean low, int x, float t) {
            return low ? top(x, t) + 5 : drips(x, t);
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            if (!low) return slime(false, x, y, deep);
            float top = top(x, t);
            if (top < 1) return 0;
            int b = bubble(x, y, top, t);
            return b != 0 ? b : y < top ? slime(true, x, y, top - y) : 0;
        }
    }.out(2F, 2F);

    /** The crust over its lava: slabs of basalt, fire in every crack; and they give way. */
    public static final Fanfare.Look CRUST = new Fanfare.Look(new int[]{0xFFFFFF, 0xFFB038, 0xF0501C, 0x3A2A2A}, 0xFFFFF0D0, 0xFFF0501C, 0xFF0E0B0C) {
        private int slab(int x, boolean low) {
            return Math.floorDiv(x + (low ? 0 : 6) + (int) (2 * Mth.sin(x * 0.9F)), 13);
        }

        private float rock(boolean low, int x, float t) {
            int i = slab(x, low);
            float k = t - GO - 5 * r(i, 951), tips = k > 0 ? (r(i, 952) - 0.5F) * (Math.floorMod(x, 13) - 6) * 0.12F * k : 0;
            return ((low ? 11.5F : 4) + 2.4F * r(i, low ? 953 : 954) + 0.7F * r(x, 955)) * springs((t - 4 * r(i, 956)) / 5) + tips - gone(low, k);
        }

        private float fire(boolean low, int x, float t) {
            return ((low ? 11 : 3.4F) + 1.1F * Mth.sin(x * 0.3F + t * 0.35F) + 0.8F * Mth.sin(x * 0.71F - t * 0.5F)) * Math.min(1, t / 5) - gone(low, t - GO - 5);
        }

        private boolean crack(boolean low, int x) {
            return slab(x, low) != slab(x + 1, low) || slab(x, low) != slab(x - 1, low);
        }

        @Override
        protected float depth(boolean low, int x, float t) {
            return Math.max(fire(low, x, t), crack(low, x) ? 0 : rock(low, x, t));
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            float rock = crack(low, x) ? -1 : rock(low, x, t) - y;
            if (low && y < 7.5F && deep > 2) return 0xFF0E0B0C;
            if (rock > 0) return rock < 1.1F ? 0xFF8A8690 : rock < 2.2F ? 0xFF5A5660 : r(x / 2, y / 2 + 960) > 0.9F ? 0xFFF0801C : r(x / 3, y / 2 + 970) < 0.5F ? 0xFF3A363E : 0xFF2A262C;
            float f = fire(low, x, t) - y;
            return f < 1.1F ? 0xFFFFF0A8 : f < 2.4F ? 0xFFFFB038 : f < 4 ? 0xFFF0641C : 0xFFB02A14;
        }
    }.out(3.5F, 1F);
}
