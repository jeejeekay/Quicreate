package IGoByJake.quicreate.boss.venus;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The Toxolotl's gills: three long streamers a side. Every one is a chain that keeps the way it has, hangs with its own weight and lags
 * behind the head; each move says what it does with them on top of that: folds them back, fans them out round its head like a wheel,
 * shakes them, throws them forward. They also tell what is coming: before it lets anything go, light runs up them from the tips to its throat.
 */
public final class Streamers {
    private static final int EACH = 3, PIECES = 4;
    private static final int[] JOINTS = {12, 10, 8};
    /** From joint to joint, and how long each piece of them was made, in blocks. */
    private static final double STEP = 0.31, MADE = 6 / 16.0;

    private final Vec3[][] now = new Vec3[EACH * 2][], before = new Vec3[EACH * 2][];
    private boolean made;
    // what the move wants, and how far they have got with it
    private double fan, fore, shake, quick, stiff, limp, light;
    private double fanned, reached, shaken, limped, lit, litO, beat;
    /** How far the light has come, 0 at the tips to 1 at the throat; less than 0 = there is none. */
    private double runs, run, runO;

    public Streamers() {
        for (int i = 0; i < now.length; i++) {
            now[i] = new Vec3[JOINTS[i % EACH] + 1];
            before[i] = new Vec3[JOINTS[i % EACH] + 1];
        }
    }

    /**
     * @param stage of the move, t ticks into it of n
     * @param hurt how far on the fight is, 0 to 1: the angrier it is, the less still they are
     */
    private void cues(String move, int stage, double t, double n, int side, boolean asleep, double hurt, double age) {
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        fan = 0.1 + 0.12 * hurt + 0.06 * Math.sin(age * 0.05);
        fore = -0.9;
        shake = 0.16 + 0.1 * hurt;
        quick = 0.13 + 0.07 * hurt;
        stiff = 0.13;
        limp = 0.12;
        light = 0.15;
        runs = -1;
        if (asleep) {
            fan = 0.5;
            shake = 0.03;
            stiff = 0.02;
            limp = 1;
            light = 0;
            return;
        }
        switch (move) {
            case "wake" -> {                                       // the first anyone sees of them: all the way open, and rattling
                fan = in;
                fore = 0.1 * in - 0.5;
                shake = stage == 1 ? 0.5 : 0.15;
                quick = 1.1;
                stiff = 0.5;
                light = in;
            }
            case "spit" -> {                                       // flat back while it fills; every shot throws them forward
                double shot = stage == 1 ? shot(t) : 0;
                fan = stage == 0 ? 0.05 : 0.2 + 0.6 * shot;
                fore = stage == 0 ? -1.3 : -0.8 + 1.7 * shot;
                shake = 0.05;
                stiff = 0.5;
                if (stage == 0) runs = p;
                light = stage == 1 ? shot : 0.3;
            }
            case "snap" -> {
                fan = stage == 0 ? 0.75 * in : 0.1;
                fore = stage == 0 ? -0.3 : stage == 1 && t < 7 ? 1 : -0.8;
                shake = stage == 0 ? 0.35 : 0.1;
                quick = 1;
                stiff = 0.45;
            }
            case "tail" -> {                                       // stream out as it goes round
                fan = 0.55 * in;
                shake = 0.1;
                stiff = stage == 1 ? 0.06 : 0.25;
            }
            case "tongue" -> {                                     // plays with them, first one side and then the other, so that nobody watches the mouth
                fan = stage == 0 ? 0.65 * in : 0.15;
                fore = stage == 0 ? -0.1 : -1.2;
                shake = stage == 0 ? 0.6 : 0.05;
                quick = 0.32;
                stiff = 0.35;
                if (stage == 0) runs = t / 9 % 1;
            }
            case "slip" -> {                                       // flat along its sides while it swims; as it comes round they burst open, all of them
                boolean opens = stage == 1 && side < 0 || stage == 2;
                fan = opens ? stage == 2 ? in : 1 : stage == 0 || side == 2 ? 0.3 * (stage == 0 ? 1 - in : 1) : 0;
                fore = opens ? 0.2 : -1.3;
                shake = opens ? 0.4 : stage == 0 || side == 2 ? 0.2 : 0.05;
                quick = opens ? 1.3 : 0.5;
                stiff = opens ? 0.5 : 0.16;
                light = opens ? 1 : 0.25;
                if (stage == 0) runs = p;
            }
            case "pulse", "meltdown", "split" -> {                 // the whole wheel, upright, and with every beat light runs in from the ends
                fan = in;
                fore = 0.12 * in - 0.2;
                shake = 0.22 + 0.4 * p * (stage == 0 ? 0.5 : 1);
                quick = move.equals("pulse") ? 0.7 : 0.6 + 1.2 * p;
                stiff = 0.55;
                light = in;
                runs = move.equals("pulse") ? t % 18 / 18 : t / 12 % 1;
            }
            case "bond" -> {
                fan = 0.8 * in;
                fore = 0.7 * in;
                shake = 0.4;
                quick = 0.5;
                stiff = 0.4;
                runs = t / 14 % 1;
            }
            case "tend" -> {
                fan = 0.35;
                fore = 0.5;
                shake = 0.25;
                quick = 0.25;
                limp = 0.4;
            }
            case "spray" -> {                                      // open round its mouth like a flower, with the stream out of the middle of it
                fan = in;
                fore = stage == 0 ? -0.2 : 0.35;
                shake = stage == 0 ? 0.1 : 0.4;
                quick = stage == 0 ? 0.3 : 0.9;
                stiff = 0.5;
                light = in;
                runs = stage == 0 ? p : t / 10 % 1;
            }
            case "drop", "leap" -> {
                fan = stage == 0 ? 0.6 * in : stage == 1 ? 0.3 : 0.9 * in;
                shake = stage == 0 ? 0.4 : 0.1;
                quick = 1.2;
                stiff = stage == 1 ? 0.04 : 0.35;                  // nothing holds them as it falls: they stand up behind it
            }
            case "belly" -> {
                fan = 0.6;
                shake = 0.12;
                quick = 0.9;
                stiff = 0.03;
                limp = 1;
                light = 0;
            }
            case "puddle", "death" -> {
                fan = 0.9;
                shake = move.equals("death") && stage == 0 ? 0.5 * (1 - p) : 0.02;
                quick = 1;
                stiff = 0.06;
                limp = in;
                light = 1 - in;
            }
            default -> {
            }
        }
    }

    /** The three it spits, as they go: see its move. */
    static double shot(double t) {
        double b = 0;
        for (int s : new int[]{0, 6, 13}) b = Math.max(b, t < s ? Math.exp(-(t - s) * (t - s) / 2.5) : Math.exp(-(t - s) / 2.6));
        return b;
    }

    /** One tick. Down is which way things fall for it, wherever it hangs. */
    public void tick(Gait.Frame f, double size, String move, int stage, double t, double n, int side, boolean asleep, double hurt, Vec3 down, double floor, double age) {
        cues(move, stage, t, n, side, asleep, hurt, age);
        fanned = Mth.lerp(0.3, fanned, fan);
        reached = Mth.lerp(0.35, reached, fore);
        shaken = Mth.lerp(0.3, shaken, shake);
        limped = Mth.lerp(0.12, limped, limp);
        litO = lit;
        lit = Mth.lerp(0.25, lit, light);
        runO = runs < 0 || run < 0 || runs < run ? runs : run;
        run = runs;
        beat += quick;
        Vec3 w = f.headWay, u = f.headUp, l = u.cross(w).normalize();
        for (int k = 0; k < now.length; k++) {
            int s = k < EACH ? 1 : -1, i = k % EACH;
            Vec3[] c = now[k], o = before[k];
            Vec3 root = root(f, size, s, i);
            boolean fresh = !made || c[0].distanceTo(root) > 3;
            double a0 = 1.2 - 0.5 * i, step = STEP * size;
            for (int j = 0; j < c.length; j++) {
                double far = j / (double) (c.length - 1), wave = Math.sin(beat - j * 0.75 + i * 0.9 + (s > 0 ? 0 : 0.6)) * shaken * Math.min(1, j / 3.0);
                Vec3 out = l.scale(s * Mth.lerp(Math.min(1, far * 2.4), 0.95, 0.22)).add(u.scale(Mth.lerp(Math.min(1, far * 2.4), 0.55 - 0.3 * i, 0.12 - 0.12 * i)));
                Vec3 calm = out.add(w.scale(-1)).add(u.scale(wave * 0.9)).add(l.scale(s * wave * 0.5));
                double a = a0 + wave - 0.03 * j * (i - 1);
                Vec3 wide = l.scale(s * Math.cos(a)).add(u.scale(Math.sin(a))).add(w.scale(reached * (0.35 + 0.65 * far)));
                Vec3 want = calm.normalize().lerp(wide.normalize(), Mth.clamp(fanned, 0, 1)).add(down.scale(limped * (0.35 + far))).normalize();
                if (fresh) {
                    c[j] = j == 0 ? root : c[j - 1].add(want.scale(step));
                    o[j] = c[j];
                    continue;
                }
                Vec3 was = c[j], moved = was.subtract(o[j]);
                o[j] = was;
                if (j == 0) {
                    c[0] = root;
                    continue;
                }
                double drag = Math.min(1, 0.4 / Math.max(0.01, moved.length()));
                Vec3 on = was.add(moved.scale(0.55 * drag)).add(down.scale(0.02 + 0.05 * limped)).subtract(c[j - 1]);
                on = on.lengthSqr() < 1.0E-6 ? want : on.normalize();
                double hold = Math.min(1, (0.16 + stiff) * (1.25 - 0.5 * far));
                on = on.lerp(want, hold);
                Vec3 at = c[j - 1].add((on.lengthSqr() < 1.0E-6 ? want : on.normalize()).scale(step));
                if (down.y < -0.9 && at.y < floor + 0.06) at = new Vec3(at.x, floor + 0.06, at.z);         // they lie on the ground, not in it
                c[j] = at;
            }
        }
        made = true;
    }

    private static Vec3 root(Gait.Frame f, double size, int s, int i) {
        Vec3 l = f.headUp.cross(f.headWay).normalize();
        return f.head.add(l.scale(0.5 * s * size)).add(f.headUp.scale((0.2 - 0.17 * i) * size)).add(f.headWay.scale(-0.22 * size));
    }

    public void place(Gait.Frame f, double size, float partial, Pieces.Sink out) {
        if (!made) return;
        Vec3 w = f.headWay, u = f.headUp, l = u.cross(w).normalize();
        double shine = Mth.lerp(partial, litO, lit), goes = run < 0 ? -1 : Mth.lerp(partial, Math.max(0, runO), run);
        for (int k = 0; k < now.length; k++) {
            int s = k < EACH ? 1 : -1, i = k % EACH, n = now[k].length - 1;
            double a = 1.2 - 0.5 * i, q = Mth.clamp(fanned * 1.4, 0, 1);
            Vec3 side = u.scale(1 - q).add(l.scale(-s * Math.sin(a) * q)).add(u.scale(Math.cos(a) * q)).add(w.scale(0.01));
            Vec3 at = root(f, size, s, i);
            for (int j = 0; j < n; j++) {
                Vec3 to = before[k][j + 1].lerp(now[k][j + 1], partial), way = to.subtract(at);
                double far = way.length();
                if (far < 1.0E-3) continue;
                way = way.scale(1 / far);
                Vec3 up = Pieces.square(way, side);
                double thin = 1 - 0.3 * (j / (double) n);
                out.piece("rib" + Math.min(PIECES - 1, j * PIECES / n), at, way, up, size * thin, far / MADE * 1.08, 0);
                double x = goes < 0 ? 9 : (1 - j / (double) n - goes) * 4.5, lamp = goes < 0 ? 0 : 1.5 * Math.exp(-x * x);
                if (j == n - 1) lamp = Math.max(lamp, 0.45 + 0.75 * shine);
                if (lamp > 0.12) out.piece("!lamp;16777215", at.add(way.scale(far * 0.5)), way, up, size * lamp, size * lamp, 1);
                at = to;
            }
        }
    }

    /** How far the light is on its way down its throat, for what is inside it; 0 = not at all. */
    public double arrives(float partial) {
        return run < 0 ? 0 : Mth.clamp((Mth.lerp(partial, Math.max(0, runO), run) - 0.6) / 0.4, 0, 1);
    }
}
