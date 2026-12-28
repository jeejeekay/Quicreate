package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.entity.Field;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * The one warning every boss shares: it shows from the start how far it reaches; the light runs through it, and when it is full the blow lands. It is painted
 * onto whatever is there: floors, steps, walls, ceilings.
 */
public final class Warning {
    private Warning() {
    }

    /**
     * A ring as wide as what is coming, with fangs that point at the middle. The light closes in from the ring; when it meets in the middle,
     * it lands.
     *
     * @param t 0 as it appears, 1 as the blow lands
     */
    public static void draw(Entity e, Vec3 at, Direction side, double radius, float t, float age, PoseStack pose, MultiBufferSource buffers) {
        if (t <= 0 || t > 1.001F) return;
        Direction.Axis n = side.getAxis(), ua = n == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X, va = n == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
        Track track = track(e, Shape.mark(at.get(ua), at.get(va), radius));
        if (!track.ready()) return;
        track.moves(t * radius, 0, t >= 1);
        track.draw(e, at, side, shown(t, age), pose, buffers);
    }

    // ------------------------------------------------------------------ rails and an arrow

    private static final int RIM = 0x1A0508, DEEP = 0x7C1218, RED = 0xE8262C, PALE = 0xFF7A5E, HOT = 0xFFE8D4, GOLD = 0xFFB01E, BRIGHT = 0xFFE678;
    private static final double X = 1 / 16.0;
    private static final Map<Entity, Track> TRACKS = new HashMap<>();
    private static int names;

    /** What a strip or a slice looks like: along it, across it, how wide and how long. Everything in blocks. */
    private record Shape(int kind, double x, double z, double way, double half, double length, double mid, int turns) {
        private static final int LANE = 0, FAN = 1, ROUND = 2;

        /** Its middle on a corner between pixels, so that it is the same all round. */
        static Shape mark(double x, double z, double radius) {
            return new Shape(ROUND, Math.round(x * 16) / 16.0, Math.round(z * 16) / 16.0, 0, 0, radius, 1, 0);
        }

        static Shape lane(double x, double z, double dx, double dz, double half) {
            return new Shape(LANE, x, z, Math.atan2(dz, dx), half, Math.hypot(dx, dz), 1, 1);
        }

        /** Between a small ring round its middle and its full reach. With no turn to it, along is outward and across is round. */
        static Shape fan(double x, double z, double way, double half, double reach, int turns) {
            double in = Math.min(1.2, reach * 0.15), mid = (in + reach) / 2;
            return turns == 0 ? new Shape(FAN, x, z, way, half, reach, 1, 0) : new Shape(FAN, x, z, way - turns * half, (reach - in) / 2, 2 * half * mid, mid, turns);
        }

        double wide() {
            return kind == ROUND ? length + 0.2 : kind == FAN ? (turns == 0 ? length : mid + half) + 0.7 : length + half + 4;
        }

        /** The colour of one pixel of the floor, dark and then lit; its place in the order in which they light up goes into at[0]. Not a pixel of it: 0. */
        long paint(double px, double pz, boolean even, boolean thin, double[] at) {
            double s, d, m = 1, dx = px - x, dz = pz - z, o = 1.25 * X;
            if (kind == ROUND) return round(dx, dz, o, even, thin, at);
            boolean curved = kind == FAN;
            if (!curved) {
                double c = Math.cos(way), n = Math.sin(way);
                s = dx * c + dz * n;
                d = dz * c - dx * n;
            } else {
                double r = Math.hypot(dx, dz);
                if (turns == 0) {
                    if (r > length + o) return 0;
                    double off = Math.abs(Mth.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx) - way))), side = half > 3.1 ? 99 : (half - Math.toRadians(off)) * r;
                    at[0] = r;
                    return body(Math.min(length - r, side), o, even, thin);
                }
                if (r > mid + half + 0.7) return 0;
                double a = (Math.atan2(dz, dx) - way) * turns;
                a -= Math.floor((a + 0.3) / (Math.PI * 2)) * Math.PI * 2;
                s = a * mid;
                d = r - mid;
                m = r / mid;
            }
            boolean head = turns != 0 && length < Math.PI * 2 * mid - 2.5 || !curved;
            double w = half + (curved && d < 0 ? 0.25 : 0.5), u = 1 - Math.abs(d) / w, lead = head ? curved ? Math.min(4.5, 1.6 + half * 0.4) : Math.min(2.6, 1.2 + half * 0.45) : 0, notch = lead * 0.47;
            double front = length + lead * u, back = length + notch * u, kf = m / Math.hypot(1, lead * m / w), kb = m / Math.hypot(1, notch * m / w);
            if (head && u > -X && s >= back - o / kb) {
                double h = Math.min((front - s) * kf, (s - back) * kb);
                at[0] = length + 0.01;
                if (h < -o) return 0;
                return h < 0 ? both(RIM, 255) : both((front - s) * kf < 2 * X ? PALE : RED, 255);
            }
            at[0] = s - notch * u;
            double in = Math.min(half - Math.abs(d), s * m);
            if (!head) in = Math.min(in, (length - s) * m);
            return s > back ? 0 : body(in, o, even, thin);
        }

        private long round(double dx, double dz, double o, boolean even, boolean thin, double[] at) {
            double r = Math.hypot(dx, dz), in = length - r;
            if (in < -o) return 0;
            at[0] = in;
            long ground = body(in, o, even, thin);
            if (length < 0.8 || in < 3 * X) return ground;
            boolean small = length < 1.5;                          // too few pixels for barbs: plain teeth that grow out of the ring
            double part = Math.PI * 2 / (small ? 4 : 6), a = Math.atan2(dz, dx) + Math.PI * 2, b = a % part - part / 2, u = Math.abs(Math.sin(b) * r), v = Math.cos(b) * r;
            double big = small ? length * 0.62 : Math.min(length * 0.6, 2.6), wide = small ? length * 0.3 : Math.min(length * 0.33, 1.3), top = length - (small ? 3 : 6) * X;
            double k = 1 - u / wide, front = (v - top + big * k) / Math.hypot(1, big / wide), back = small ? 9 : (top - big * 0.42 * k - v) / Math.hypot(1, big * 0.42 / wide), h = Math.min(front, back);
            if (k < -0.15 || h < -o) return ground;
            if (h < 0) return in < 3 * X + o && small ? ground : both(RIM, 255);
            return both(front < 1.4 * X ? PALE : RED, 255);
        }

        private static long body(double in, double o, boolean even, boolean thin) {
            if (in < -o) return 0;
            if (in < 0) return both(RIM, 255);
            if (in < X) return both(PALE, 255);
            if (in < 3 * X) return both(RED, 255);
            if (in < 3 * X + o) return both(RIM, 255);
            return (long) (thin ? abgr(RED, 128) : abgr(RIM, 62)) << 32 | abgr(even ? RED : DEEP, even ? 200 : 150) & 0xFFFFFFFFL;
        }

        private static long both(int colour, int alpha) {
            return (long) abgr(colour, alpha) << 32 | abgr(colour, alpha) & 0xFFFFFFFFL;
        }
    }

    /** The same picture for a blow that beats a shield aside: everything solid in it is gold. */
    private static int gilds(int c) {
        return c == abgr(PALE, 255) ? abgr(BRIGHT, 255) : c == abgr(RED, 255) ? abgr(GOLD, 255) : c;
    }

    private static int abgr(int c, int a) {
        return a << 24 | (c & 255) << 16 | (c >> 8 & 255) << 8 | c >> 16 & 255;
    }

    /** All the pixels of one of them, in the order in which they light up. Worked out beside the game, once. */
    private record Plan(int x0, int z0, int blocks, int[] pixel, int[] dark, int[] lit, int[] starts, double first, boolean[] used) {
        static Plan of(Shape s, boolean gold) {
            double w = s.wide();
            int x0 = Mth.floor(s.x - w), z0 = Mth.floor(s.z - w), n = Math.max(Mth.floor(s.x + w) - x0, Mth.floor(s.z + w) - z0) + 1, side = n * 16, count = 0;
            double first = -4;
            int slots = (int) Math.ceil((s.length + 10) * 16);
            int[] pixel = new int[1024], dark = new int[1024], lit = new int[1024], slot = new int[1024], many = new int[slots + 1];
            boolean[] used = new boolean[n * n];
            double[] at = new double[1];
            for (int j = 0; j < side; j++) for (int i = 0; i < side; i++) {
                long c = s.paint(x0 + (i + 0.5) / 16, z0 + (j + 0.5) / 16, (i + j) % 2 == 0, (i + j) % 2 == 0 && i % 2 == 0, at);
                if (c == 0) continue;
                if (count == pixel.length) {
                    int more = count * 2;
                    pixel = java.util.Arrays.copyOf(pixel, more);
                    dark = java.util.Arrays.copyOf(dark, more);
                    lit = java.util.Arrays.copyOf(lit, more);
                    slot = java.util.Arrays.copyOf(slot, more);
                }
                pixel[count] = j * side + i;
                dark[count] = gold ? gilds((int) (c >> 32)) : (int) (c >> 32);
                lit[count] = gold ? gilds((int) c) : (int) c;
                many[(slot[count++] = Mth.clamp((int) ((at[0] - first) * 16), 0, slots - 1)) + 1]++;
                used[j / 16 * n + i / 16] = true;
            }
            for (int k = 0; k < slots; k++) many[k + 1] += many[k];
            int[] next = many.clone(), p = new int[count], d = new int[count], l = new int[count];
            for (int k = 0; k < count; k++) {
                int to = next[slot[k]]++;
                p[to] = pixel[k];
                d[to] = dark[k];
                l[to] = lit[k];
            }
            return new Plan(x0, z0, n, p, d, l, many, first, used);
        }

        /** The first pixel that lies this far along or farther. */
        int from(double at) {
            return starts[Mth.clamp((int) ((at - first) * 16), 0, starts.length - 1)];
        }
    }

    /** One of them as it lies there now. */
    private static final class Track {
        private Shape shape;
        private java.util.concurrent.CompletableFuture<Plan> planned;
        private Plan plan;
        private DynamicTexture texture;
        private ResourceLocation name;
        private RenderType look;
        private int gone, lit, hot;
        private double[] high;
        /** Where the picture hangs down the side of a block: which one, on which side of it, from here down to there. */
        private final java.util.List<double[]> sides = new java.util.ArrayList<>();
        private int measured = -99;

        private final boolean gold;

        private Track(Shape shape, boolean gold) {
            this.shape = shape;
            this.gold = gold;
            planned = shape.kind == Shape.ROUND ? java.util.concurrent.CompletableFuture.completedFuture(Plan.of(shape, gold)) : java.util.concurrent.CompletableFuture.supplyAsync(() -> Plan.of(shape, gold), net.minecraft.Util.backgroundExecutor());
        }

        private boolean ready() {
            if (plan != null) return true;
            if (!planned.isDone() || planned.isCompletedExceptionally()) return false;
            plan = planned.join();
            if (texture == null) open();
            for (int i = 0; i < plan.pixel.length; i++) put(i, plan.dark[i]);
            texture.upload();
            return true;
        }

        private void open() {
            texture = new DynamicTexture(plan.blocks * 16, plan.blocks * 16, true);
            name = new ResourceLocation(Bosses.MODID, "track_" + names++ % 4096);
            Minecraft.getInstance().getTextureManager().register(name, texture);
            look = RenderType.textPolygonOffset(name);
        }

        /** It goes along with somebody: the same picture, painted again a pixel farther on. */
        private void follows(Shape to) {
            int n = plan == null ? 0 : plan.blocks;
            shape = to;
            Plan next = Plan.of(to, gold);
            if (texture != null && next.blocks == n) for (int i = 0; i < plan.pixel.length; i++) put(i, 0);
            else if (texture != null) {
                close();
                texture = null;
            }
            planned = java.util.concurrent.CompletableFuture.completedFuture(next);
            plan = null;
            lit = hot = gone = 0;
            high = null;
        }

        private void put(int i, int colour) {
            NativeImage image = texture.getPixels();
            if (image != null) image.setPixelRGBA(plan.pixel[i] % (plan.blocks * 16), plan.pixel[i] / (plan.blocks * 16), colour);
        }

        /** Lit as far as this, and wiped away as far as that. Only the pixels in between are touched. */
        private void moves(double front, double wiped, boolean arrived) {
            int l = arrived ? plan.pixel.length : plan.from(front - 0.1), h = arrived ? l : Math.max(l, plan.from(front + 0.1)), g = wiped <= 0 ? 0 : plan.from(wiped);
            if (l <= lit && h <= hot && g <= gone) return;
            for (int i = lit; i < l; i++) put(i, plan.lit[i]);
            for (int i = Math.max(l, hot); i < h; i++) if ((plan.dark[i] >>> 24) < 255) put(i, abgr(HOT, 255));
            for (int i = gone; i < g; i++) put(i, 0);
            lit = Math.max(l, lit);
            hot = Math.max(h, hot);
            gone = Math.max(g, gone);
            texture.upload();
        }

        private void draw(Entity e, Vec3 at, Direction side, float alpha, PoseStack pose, MultiBufferSource buffers) {
            int n = plan.blocks, sign = side.getAxisDirection().getStep();
            Direction.Axis axis = side.getAxis(), ua = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X, va = axis == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
            if (high == null || e.tickCount - measured > 4) {
                high = new double[n * n];
                double[] all = new double[(n + 2) * (n + 2)];      // and what lies round about, for where the edge of it hangs over
                java.util.Arrays.fill(all, Double.MAX_VALUE);
                measured = e.tickCount;
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int j = 0; j < n; j++) for (int i = 0; i < n; i++)
                    all[(j + 1) * (n + 2) + i + 1] = high[j * n + i] = plan.used[j * n + i] ? face(e.level(), p, side, axis, ua, va, plan.x0 + i, plan.z0 + j, at.get(axis), sign) : Double.NaN;
                sides.clear();
                for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
                    double h = high[j * n + i];
                    if (Double.isNaN(h)) continue;
                    for (int k = 0; k < 4; k++) {
                        int di = k == 0 ? 1 : k == 1 ? -1 : 0, dj = k == 2 ? 1 : k == 3 ? -1 : 0, o = (j + dj + 1) * (n + 2) + i + di + 1;
                        if (all[o] == Double.MAX_VALUE) all[o] = face(e.level(), p, side, axis, ua, va, plan.x0 + i + di, plan.z0 + j + dj, at.get(axis), sign);
                        double to = all[o];
                        if (!Double.isNaN(to) && (h - to) * sign > 0.05) sides.add(new double[]{i, j, k, h, to});
                    }
                }
            }
            VertexConsumer out = buffers.getBuffer(look);
            Matrix4f m = pose.last().pose();
            int a = (int) (alpha * 255);
            for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
                double h = high[j * n + i];
                if (Double.isNaN(h)) continue;
                float x = (float) (plan.x0 + i - at.get(ua)), z = (float) (plan.z0 + j - at.get(va)), y = (float) (h - at.get(axis) + sign * 0.014), u = i / (float) n, v = j / (float) n, w = 1F / n;
                square(out, m, axis, new float[][]{{x, z, y, u, v}, {x, z + 1, y, u, v + w}, {x + 1, z + 1, y, u + w, v + w}, {x + 1, z, y, u + w, v}}, a);
            }
            for (double[] s : sides) {                             // the outermost row of pixels, drawn out all the way down
                int i = (int) s[0], j = (int) s[1], k = (int) s[2];
                float x = (float) (plan.x0 + i - at.get(ua)), z = (float) (plan.z0 + j - at.get(va)), y = (float) (s[3] - at.get(axis) + sign * 0.014), low = (float) (s[4] - at.get(axis) + sign * 0.014), w = 1F / n, u = i * w, v = j * w, p = w / 32, off = 0.014F;
                if (k < 2) {
                    float e0 = k == 0 ? x + 1 + off : x - off, t = k == 0 ? u + w - p : u + p;
                    square(out, m, axis, new float[][]{{e0, z, y, t, v}, {e0, z + 1, y, t, v + w}, {e0, z + 1, low, t, v + w}, {e0, z, low, t, v}}, a);
                } else {
                    float e0 = k == 2 ? z + 1 + off : z - off, t = k == 2 ? v + w - p : v + p;
                    square(out, m, axis, new float[][]{{x, e0, y, u, t}, {x + 1, e0, y, u + w, t}, {x + 1, e0, low, u + w, t}, {x, e0, low, u, t}}, a);
                }
            }
        }

        /** One square of it, seen from both sides: four corners as (u, v, along the normal), each with its place in the picture. */
        private static void square(VertexConsumer out, Matrix4f m, Direction.Axis axis, float[][] at, int a) {
            for (int turn = 0; turn < 2; turn++) for (int c = 0; c < 4; c++) {
                float[] p = at[turn == 0 ? c : 3 - c];
                (axis == Direction.Axis.Y ? out.vertex(m, p[0], p[2], p[1]) : axis == Direction.Axis.X ? out.vertex(m, p[2], p[1], p[0]) : out.vertex(m, p[0], p[1], p[2])).color(255, 255, 255, a).uv(p[3], p[4]).uv2(15728880).endVertex();
            }
        }

        private void close() {
            if (name != null) Minecraft.getInstance().getTextureManager().release(name);
        }
    }

    private static Track track(Entity e, Shape shape) {
        Track t = TRACKS.get(e);
        boolean gold = e instanceof Field f && f.breaking();
        if (t != null && t.gold != gold) {                         // that it breaks shields may be known a tick later than that it is there
            t.close();
            t = null;
        }
        if (t != null && t.shape.equals(shape)) return t;
        if (t != null && shape.kind == Shape.ROUND) {
            t.follows(shape);
            return t;
        }
        if (t != null) t.close();
        TRACKS.put(e, t = new Track(shape, gold));
        return t;
    }

    /** Once a tick: what is no longer there needs no picture. */
    public static void tidy() {
        if (TRACKS.isEmpty()) return;
        TRACKS.entrySet().removeIf(t -> {
            if (!t.getKey().isRemoved() && t.getKey().level() == Minecraft.getInstance().level) return false;
            t.getValue().close();
            return true;
        });
    }

    private static float shown(double done, double age) {
        return (float) (Math.min(1, age / 3) * (done > 0.82 && done < 1 && (int) age % 2 == 0 ? 0.72 : 1));
    }

    /** Two rails and an arrow at the end; the light runs along it, and when it gets there, so does the boss. */
    static void lane(Field e, float partial, PoseStack pose, MultiBufferSource buffers) {
        org.joml.Vector3f s = e.shape();
        double l = Math.hypot(s.x, s.z), age = e.tickCount + partial, ticks = e.life() - s.y, done = Mth.clamp(age / Math.max(1, ticks), 0, 1);
        if (l < 0.5) return;
        Track t = track(e, Shape.lane(e.getX(), e.getZ(), s.x, s.z, e.reach()));
        if (!t.ready()) return;
        t.moves(done * (l + 1) - 1, s.y <= 0 ? 0 : Mth.clamp((age - ticks) / s.y, 0, 1) * l, done >= 1);
        t.draw(e, e.getPosition(partial), Direction.UP, shown(done, age), pose, buffers);
    }

    /** The same bent round, for a sweep. One that comes from everywhere at once has no arrow and fills from the middle out. */
    static void fan(Field e, float partial, PoseStack pose, MultiBufferSource buffers) {
        org.joml.Vector3f s = e.shape();
        double age = e.tickCount + partial, done = e.done(partial);
        Track t = track(e, Shape.fan(e.getX(), e.getZ(), s.x, s.y, e.reach(), (int) s.z));
        if (!t.ready()) return;
        t.moves(done * (t.shape.length + (s.z == 0 ? 0 : 1.5)) - (s.z == 0 ? 0 : 1.5), 0, done >= 1);
        t.draw(e, e.getPosition(partial), Direction.UP, shown(done, age), pose, buffers);
    }

    /** Where along the normal the face is that looks this way, up or down from here; not a number if there is none near, or it is a wall. */
    private static double face(Level level, BlockPos.MutableBlockPos p, Direction side, Direction.Axis n, Direction.Axis ua, Direction.Axis va, int u, int v, double cn, int sign) {
        int from = Mth.floor(cn + sign * 0.3);
        double top = Double.NaN;
        for (int i = 0; i < 6; i++) {                              // up and out of what stands there
            VoxelShape shape = shape(level, p, n, ua, u, v, from + sign * i);
            if (shape.isEmpty()) break;
            if (i == 5) return Double.NaN;
            top = from + sign * i + (sign > 0 ? shape.max(n) : shape.min(n));
        }
        if (!Double.isNaN(top)) return top;
        for (int i = 1; i < 6; i++) {                              // or down to the ground
            VoxelShape shape = shape(level, p, n, ua, u, v, from - sign * i);
            if (!shape.isEmpty()) return from - sign * i + (sign > 0 ? shape.max(n) : shape.min(n));
        }
        return Double.NaN;
    }

    private static VoxelShape shape(Level level, BlockPos.MutableBlockPos p, Direction.Axis n, Direction.Axis ua, int u, int v, int w) {
        p.set(n == Direction.Axis.X ? w : ua == Direction.Axis.X ? u : v, n == Direction.Axis.Y ? w : v, n == Direction.Axis.Z ? w : ua == Direction.Axis.Z ? u : v);
        return level.getBlockState(p).getCollisionShape(level, p);
    }

    static Level level() {
        return Minecraft.getInstance().level;
    }
}
