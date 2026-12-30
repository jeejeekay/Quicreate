package IGoByJake.quicreate.boss.moon;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Crescent Ray's body: a short trunk, two wings of five spans each that beat like a slow wave, and a tail that trails wherever it
 * has been. Along the front of the wings runs the light of the moon, more of it the longer the fight goes on; its back is dark, and its
 * belly is the night sky, so that from below one sees stars where it is. It leans into its turns by itself. Plain maths only.
 */
public final class RayBody {
    public static final int SPANS = 5, TAIL = 8;
    /** How large it is drawn; one pixel of its model, in blocks. */
    public static final double SIZE = 1.45, PX = SIZE / 16;
    /** The five spans: how long. The same numbers as in tools/bestiary.py. */
    private static final double[] LONG = {14, 14, 14, 13, 11};
    /** How each span lies to the one before: raised, and swept back. */
    private static final double[] RISE = {4, 6, 4, 0, -4}, SWEEP = {10, 20, 24, 24, 22};
    /** How much of the light on it is lit. New: none, and it cannot be seen. */
    public static final int NEW = 0, CRESCENT = 1, HALF = 2, FULL = 3;

    public static final class Frame {
        public Vec3 at = Vec3.ZERO, way = new Vec3(0, 0, 1), up = new Vec3(0, 1, 0);
        /** How far each span is raised, left and right, in radians. */
        public final double[][] raise = new double[2][SPANS];
        /** How bright the light along each span is. */
        public final double[][] lit = new double[2][SPANS];
        /** Swept back; mouth; how bright the stars on its belly are; how much of it cannot be seen; its eyes. */
        public double sweep, jaw, sky, gone, firm, eyes = 1;
        public final Vec3[] tail = new Vec3[TAIL];

        public void between(Frame a, Frame b, double t) {
            at = a.at.lerp(b.at, t);
            way = norm(a.way.lerp(b.way, t), b.way);
            up = Pieces.square(way, norm(a.up.lerp(b.up, t), b.up));
            for (int s = 0; s < 2; s++) for (int i = 0; i < SPANS; i++) {
                raise[s][i] = Mth.lerp(t, a.raise[s][i], b.raise[s][i]);
                lit[s][i] = Mth.lerp(t, a.lit[s][i], b.lit[s][i]);
            }
            sweep = Mth.lerp(t, a.sweep, b.sweep);
            jaw = Mth.lerp(t, a.jaw, b.jaw);
            sky = Mth.lerp(t, a.sky, b.sky);
            gone = Mth.lerp(t, a.gone, b.gone);
            firm = Mth.lerp(t, a.firm, b.firm);
            eyes = Mth.lerp(t, a.eyes, b.eyes);
            for (int i = 0; i < TAIL; i++) tail[i] = a.tail[i].lerp(b.tail[i], t);
        }
    }

    public final Frame now = new Frame(), before = new Frame();
    private boolean made;
    private Vec3 was;
    private double yawed, climb, lean, beat;
    // what the move wants
    /** This much of it is nothing but its stars, most of the time; it is all there only when it comes at somebody. */
    private static final double STARS_ONLY = 0.88;
    private double sweep, jaw, sky, gone, firm, eyes, flap, pace, slap, dip, snap;
    /** In degrees; not a number = as it flies. */
    private double bank, pitch;
    /** While it spins: how far over it is, in degrees, from whoever makes it spin. */
    public double roll;
    private boolean limp;

    public boolean ready() {
        return made;
    }

    private static Vec3 norm(Vec3 a, Vec3 or) {
        return a.lengthSqr() < 1.0E-6 ? or : a.normalize();
    }

    /**
     * @param moon which moon it is just now; side = which wing is the lit one, for the half
     */
    public void pose(String move, int stage, double t, double n, boolean asleep, int moon, int side, double age) {
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        jaw = slap = dip = sweep = 0;
        sky = 0.45;
        gone = moon == NEW ? 0.75 : 0;
        firm = 0;
        eyes = 1;
        flap = 15;
        pace = 0.15;
        snap = 0.2;
        bank = pitch = Double.NaN;
        limp = move.equals("daze");
        if (asleep) {                                              // on its way over the plain, in no hurry: now it is there, and now it is not
            flap = 12;
            pace = 0.1;
            gone = Mth.clamp(0.55 + 0.75 * Math.sin(age * 0.021), 0, 1);
            sky = 0.6;
        } else if (move.isEmpty() || move.equals("swoop") || move.equals("hunt")) {
            gone = STARS_ONLY + 0.03 * Math.sin(age * 0.05);
            sky = 0.7;
        }
        switch (move) {
            case "wake" -> {                                       // all of it at once, wings wide
                flap = stage == 0 ? 8 : 30;
                pace = stage == 0 ? 0.12 : 0.3;
                gone = stage == 0 ? 0.7 * (1 - p) : 0;
                pitch = stage == 1 && t < 34 ? -34 : 0;
                jaw = stage == 1 && t > 5 && t < 37 ? 1 : 0;
                sky = 1.1;
            }
            case "fades" -> {                                      // gone, and somewhere else
                flap = 10;
                gone = in;
                sky = 0.45 + in;
            }
            case "spin" -> {                                       // round and round the way it flies, its wings held out; and all of them begin the next beat together
                flap = 3;
                beat = 0;
                gone = 0.55;
                sky = 1.5;
                sweep = 12;
                bank = roll;
                pitch = 0;
                snap = 0.8;
            }
            case "part" -> {                                       // and away with it, level again
                flap = 20;
                pace = 0.36;
                gone = 0.7;
                sky = 1.3;
                sweep = 5;
                bank = roll;
                snap = 0.55;
            }
            case "hang" -> {
                flap = 14;
                pace = 0.17;
                gone = STARS_ONLY + 0.03 * Math.sin(age * 0.09);
                sky = 0.7;
            }
            case "lit", "draw" -> {                                // its turn: the stars in it blaze, it draws its wings in, and then the rest of it is there as well
                gone = move.equals("lit") ? STARS_ONLY : 0;
                firm = move.equals("lit") ? 0 : 1;
                flap = 20;
                pace = 0.3;
                sweep = 10;
                jaw = 0.5;
                sky = 1.4;
                pitch = 14;
                snap = 0.35;
            }
            case "dive" -> {
                firm = 1;
                sweep = 26;
                flap = 3;
                jaw = 0.9;
                sky = 1.2;
            }
            case "flung" -> {
                sweep = 30;
                flap = 2;
                sky = 1.4;
                bank = age * 40;
                snap = 0.8;
            }
            case "ring" -> {                                       // round and round, nose to tail
                flap = 24;
                pace = 0.34;
                gone = STARS_ONLY;
                sky = 0.9;
                sweep = 8;
            }
            case "brood" -> {
                dip = 1;
                flap = 26;
                pace = 0.5;
                jaw = stage == 1 ? 1 : 0;
                gone = STARS_ONLY;
            }
            case "buffet" -> {
                slap = stage == 0 ? 58 * in : stage == 1 ? -44 : 0;
                flap = 2;
                pitch = stage == 0 ? -34 * in : -20;
                bank = 0;
                snap = 0.6;
            }
            case "daze" -> {
                flap = stage == 1 ? 3 : 0;
                pace = 0.5;
                slap = -9;
                bank = 11 * side;
                pitch = stage == 0 ? 30 : 5;
                jaw = 0.8;
                eyes = 0.3;
                snap = 0.35;
            }
            case "death" -> {                                      // up once more, all of it lit; then it comes down, and its stars go home
                flap = stage == 0 ? 20 : 3;
                pace = stage == 0 ? 0.3 : 0.1;
                pitch = stage == 0 ? -40 * in : 0;
                bank = stage == 0 ? 0 : 16 * Math.sin(t * 0.12) * Math.max(0, 1 - t / 30);
                slap = stage == 0 ? 0 : -12;
                sky = stage == 0 ? 1.2 : Math.max(0, 1.2 - t / 30);
                eyes = stage == 0 ? 1 : Math.max(0, 1 - t / 20);
                gone = stage == 0 ? 0 : 0.7 * p;
                limp = stage == 1;
            }
            default -> {
            }
        }
        for (int s = 0; s < 2; s++) for (int i = 0; i < SPANS; i++) {
            boolean left = s == 0;
            double want = switch (moon) {
                case CRESCENT -> i < 1 ? 0.12 : i < 2 ? 0.45 : 1;
                case HALF -> left == side > 0 ? 1 : 0.02;
                case FULL -> 1;
                default -> 0;
            };
            if (move.equals("death") && stage == 0) want = 1;
            if (move.equals("death") && stage == 1) want = Mth.clamp((left ? i + 5 : 4 - i) - t / 4.5 + 1, 0, 1);
            now.lit[s][i] = made ? Mth.lerp(0.2, now.lit[s][i], want) : want;
        }
    }

    /** Just made: it is not all there yet. */
    void fades(double by) {
        gone = Math.max(gone, by);
    }

    /** How much of it is there to be seen: never all of it, but when it comes. */
    public float solid(float partial, double age) {
        double g = Mth.lerp(partial, before.gone, now.gone);
        return (float) Mth.clamp((1 - g) * Mth.lerp(Mth.lerp(partial, before.firm, now.firm), 0.56 + 0.14 * Math.sin((age + partial) * 0.07), 1), 0, 1);
    }

    /** One tick: c = where its middle is, yaw as the entity has it. */
    public void tick(Vec3 c, float yaw) {
        boolean fresh = !made;
        if (!fresh) before.between(now, now, 0);
        Vec3 v = was == null ? Vec3.ZERO : c.subtract(was);
        if (v.length() > 4) v = Vec3.ZERO;                          // put there, not flown
        double turned = was == null ? 0 : Mth.wrapDegrees(yaw - yawed);
        was = c;
        yawed = yaw;
        double flat = v.horizontalDistance();
        climb = Mth.lerp(0.2, climb, flat + Math.abs(v.y) < 0.02 ? 0 : -Math.toDegrees(Math.atan2(v.y, Math.max(0.12, flat))) * 0.75);
        lean = Mth.lerp(0.14, lean, Mth.clamp(turned * -7, -52, 52));
        double toBank = Double.isNaN(bank) ? lean : bank, toPitch = Double.isNaN(pitch) ? climb : pitch;
        beat += pace * (1 + Mth.clamp(v.y * 1.4, -0.7, 0.9));
        double q = fresh ? 1 : snap;
        now.sweep = Mth.lerp(q, now.sweep, sweep);
        now.jaw = Mth.lerp(fresh ? 1 : 0.3, now.jaw, jaw);
        now.sky = Mth.lerp(fresh ? 1 : 0.2, now.sky, sky);
        now.gone = Mth.lerp(fresh ? 1 : firm > 0 ? 0.22 : 0.14, now.gone, gone);
        now.firm = Mth.lerp(fresh ? 1 : 0.22, now.firm, firm);
        now.eyes = Mth.lerp(fresh ? 1 : 0.35, now.eyes, eyes);
        // which way it points: heading, nose up or down, and over to one side
        double a = Math.toRadians(yaw), e = Math.toRadians(toPitch);
        Vec3 f = new Vec3(-Math.sin(a), 0, Math.cos(a)), l = new Vec3(f.z, 0, -f.x), up = new Vec3(0, 1, 0);
        Vec3 way = f.scale(Math.cos(e)).subtract(up.scale(Math.sin(e))), top = up.scale(Math.cos(e)).add(f.scale(Math.sin(e)));
        double b = Math.toRadians(toBank);
        top = top.scale(Math.cos(b)).add(l.scale(Math.sin(b)));       // + = its left wing goes down
        double k = fresh ? 1 : 0.2 + snap;
        now.way = norm(now.way.lerp(way, Math.min(1, k)), way);
        now.up = Pieces.square(now.way, norm(now.up.lerp(top, Math.min(1, k)), top));
        now.at = c;
        for (int s = 0; s < 2; s++) for (int i = 0; i < SPANS; i++) {
            double wave = flap * Math.sin(beat - i * 0.62) * (0.55 + 0.3 * i) * 0.75, open = RISE[i] + wave + slap * (i < 3 ? 0.42 : 0.2) + dip * 6;
            double want = Math.toRadians(open);
            now.raise[s][i] = fresh ? want : Mth.lerp(Math.max(0.5, snap), now.raise[s][i], want);
        }
        // the tail goes where the rest has been
        Vec3 root = c.subtract(now.way.scale(13 * PX)).add(now.up.scale(2 * PX));
        double step = 14 * PX;
        for (int i = 0; i < TAIL; i++) {
            Vec3 from = i == 0 ? root : now.tail[i - 1], back = i == 0 ? now.way.scale(-1) : i == 1 ? now.tail[0].subtract(root) : now.tail[i - 1].subtract(now.tail[i - 2]);
            if (fresh) now.tail[i] = from.add(back.normalize().scale(step));
            else {
                Vec3 to = now.tail[i].add(v.scale(0.12)).add(0, limp ? -0.12 : -0.012, 0).subtract(from), stiff = norm(back, now.way.scale(-1));
                to = norm(to, stiff).lerp(stiff, 0.22);
                now.tail[i] = from.add(norm(to, stiff).scale(step));
            }
        }
        made = true;
        if (fresh) before.between(now, now, 0);
    }

    // ------------------------------------------------------------------ what the fight has to know

    /** The tip of one of its wings. */
    public Vec3 tip(int s) {
        Vec3[] w = {null};
        wing(now, s, (i, at, out, fwd, top) -> w[0] = at.add(out.scale(LONG[i] * PX)));
        return w[0];
    }

    /** The middle of one of its wings. */
    public Vec3 half(int s) {
        Vec3[] w = {null};
        wing(now, s, (i, at, out, fwd, top) -> {
            if (i == 2) w[0] = at;
        });
        return w[0];
    }

    private interface Span {
        void span(int i, Vec3 at, Vec3 out, Vec3 forward, Vec3 top);
    }

    /** Goes along a wing, joint by joint. */
    private static void wing(Frame f, int side, Span what) {
        Vec3 g = f.way, n = f.up, o = n.cross(g).normalize().scale(side == 0 ? 1 : -1);
        Vec3 at = f.at.add(o.scale(8 * PX)).add(n.scale(3 * PX));
        for (int i = 0; i < SPANS; i++) {
            double a = f.raise[side][i], b = Math.toRadians(SWEEP[i] + f.sweep * (i == 0 ? 1 : 0.35));
            Vec3 o1 = o.scale(Math.cos(a)).add(n.scale(Math.sin(a))), n1 = n.scale(Math.cos(a)).subtract(o.scale(Math.sin(a)));
            Vec3 o2 = o1.scale(Math.cos(b)).subtract(g.scale(Math.sin(b))), g2 = g.scale(Math.cos(b)).add(o1.scale(Math.sin(b)));
            o = o2;
            n = n1;
            g = g2;
            what.span(i, at, o, g, n);
            at = at.add(o.scale(LONG[i] * PX));
        }
    }

    private static int mix(int a, int b, double t) {
        t = Mth.clamp(t, 0, 1);
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    private static double rnd(int i) {
        return Mth.frac(Math.sin(i * 12.9898 + 78.233) * 43758.5453);
    }

    /** What the light does on it as it moves: from the blue of the night to ice and to violet, and back, along it like oil on water. */
    private static String shimmer(double i, double age, double dark) {
        int c = mix(0x4A5AA8, 0x7FE4F4, 0.5 + 0.5 * Math.sin(age * 0.045 + i * 0.9));
        c = mix(c, 0xB088FF, 0.45 + 0.45 * Math.sin(age * 0.031 + i * 1.6 + 2));
        return ";" + mix(c, 0x10122A, dark);
    }

    /** How far ahead and behind its middle line each span reaches, in pixels. The same numbers as in tools/bestiary.py. */
    private static final double[] AHEAD = {12, 10, 8, 5, 3}, BEHIND = {12, 11, 9, 7, 4};
    private static final int[] STARS = {0xFFFFFF, 0xDDF4FF, 0xFFFFFF, 0xFFE9B0, 0xCDB8FF};

    /** @param mirrored a reflection: the stars in it run the other way */
    public static void place(Frame f, double age, boolean mirrored, Pieces.Sink out) {
        double k = SIZE, there = 1 - f.gone;
        int light = 0xEAF2FF;
        Vec3 w = f.way, u = f.up, l = u.cross(w).normalize(), c = f.at;
        Vec3 h = c.add(w.scale(12 * PX));
        // first the stars: solid, and always on their way through it
        double big = (0.55 + 0.6 * f.sky) * Math.sqrt(Mth.clamp(there / (1 - STARS_ONLY - 0.03), 0, 1)), run = mirrored ? -1 : 1;
        if (big > 0.05) {
            for (int i = 0; i < 16; i++) {
                double along = Mth.frac(rnd(i * 5 + 3) + run * age * 0.0045 * (0.7 + rnd(i))), tw = 0.7 + 0.45 * Math.sin(age * 0.14 + i * 2.3);
                Vec3 at = c.add(w.scale((13 - 27 * along) * PX)).add(l.scale((rnd(i * 7) - 0.5) * 13 * PX)).add(u.scale((rnd(i * 11) - 0.5) * 6 * PX));
                out.piece("!dot;" + STARS[i % 5], at, w, u, k * big * tw * Math.sqrt(Math.sin(Math.PI * along)), k * big * tw, 1);
            }
            for (int s = 0; s < 2; s++) {
                int side = s;
                wing(f, s, (i, at, o, g, top) -> {
                    for (int n = 0; n < 8 - i; n++) {
                        int id = n + i * 10 + side * 100;
                        double along = Mth.frac(rnd(id * 5 + 1) + run * age * 0.0055 * (0.7 + rnd(id))), tw = 0.65 + 0.5 * Math.sin(age * 0.13 + id * 1.9), ends = Math.sqrt(Math.sin(Math.PI * along));
                        Vec3 p = at.add(o.scale(rnd(id * 3) * LONG[i] * PX)).add(g.scale(Mth.lerp(along, AHEAD[i], -BEHIND[i]) * PX)).add(top.scale((rnd(id * 7) - 0.5) * 2.4 * PX));
                        out.piece("!dot;" + STARS[id % 5], p, g, top, k * big * tw * ends, k * big * tw * ends, 1);
                    }
                });
            }
        }
        if (there < 0.03) return;
        out.piece("torso" + shimmer(0, age, 0.15), c, w, u, k, k, 0);
        out.piece("head" + shimmer(-1, age, 0.05), h, w, u, k, k, 0);
        double open = Math.toRadians(4 + 34 * f.jaw);
        Vec3 jw = w.scale(Math.cos(open)).subtract(u.scale(Math.sin(open)));
        out.piece("jaw" + shimmer(-2, age, 0.3), h.subtract(u.scale(2 * PX)), jw, u.scale(Math.cos(open)).add(w.scale(Math.sin(open))), k, k, 0);
        for (int s = 0; s < 2; s++) {
            Vec3 o = l.scale(s == 0 ? 1 : -1);
            if (f.eyes > 0.05 && there > 0.25) out.piece("!eye;" + mix(0x0A0E08, 0xC9FF6A, f.eyes), h.add(o.scale(5.6 * PX)).add(w.scale(5 * PX)).subtract(u.scale(1.4 * PX)), w, u, k * (0.8 + 0.25 * f.eyes), k, Math.min(1, f.eyes));
            Vec3 lw = w.scale(0.95).add(o.scale(0.26)).normalize();
            out.piece((s == 0 ? "lobe_l" : "lobe_r") + shimmer(-1.5, age, 0.1), h.add(o.scale(5.4 * PX)).add(w.scale(5 * PX)), lw, u, k, k, 0);
            String n = s == 0 ? "_l" : "_r";
            int side = s;
            wing(f, s, (i, at, along, g, top) -> {
                double lit = f.lit[side][i] * there;
                out.piece("wing" + i + n + shimmer(i + 1, age, 0.12), at, g, top, k, k, 0);
                out.piece("rim" + i + n + ";" + mix(0x30407A, light, lit), at, g, top, k, k, 0.75 * lit);
            });
        }
        Vec3 root = c.subtract(w.scale(13 * PX)).add(u.scale(2 * PX));
        Vec3 back = u, along = w.scale(-1);
        for (int i = 0; i < TAIL; i++) {
            Vec3 a = i == 0 ? root : f.tail[i - 1], d = f.tail[i].subtract(a);
            double far = d.length();
            if (far < 0.01) continue;
            d = d.scale(1 / far);
            back = Pieces.square(d, Pieces.carry(back, along, d));
            along = d;
            out.piece("tail" + shimmer(i * 0.7 + 1, age, 0.1), a, d, back, k * (1.15 - i * 0.1), far / (14 * PX) * k, 0);
            if (i == TAIL - 1) {
                double lit = Math.max(f.lit[0][4], f.lit[1][4]) * there;
                out.piece("tail_blade;" + mix(0x30407A, light, lit), f.tail[i], d, back, k, k, 0.75 * lit);
            }
        }
    }
}
