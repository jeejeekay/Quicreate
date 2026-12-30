package IGoByJake.quicreate.boss.body;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A round room whose floor runs up into the wall, and the wall into the ceiling, along a rounded edge: the way something takes that crawls over
 * all of it. Its body is worked out flat (see {@link Cling}); where a part of that reaches over an edge it is bent round it here, so that the front of
 * it can be on the wall while the rest is still on the floor. In the middle of the floor, or up on the wall, nothing changes.
 */
public final class Bend {
    /** How round it takes an edge. */
    public static final double ROUND = 2.4;
    private static final double QUARTER = Math.PI / 2, ARC = ROUND * QUARTER;

    public final Vec3 middle;
    public final double wall, roof;
    /** Along the way up, from the floor's edge (-ROUND): where the wall begins, where it ends, where the ceiling begins. */
    private final double foot, top, over;

    public Bend(Vec3 middle, double wall, double roof) {
        this.middle = middle;
        this.wall = wall;
        this.roof = roof;
        foot = -ROUND + ARC;
        top = foot + roof - 2 * ROUND;
        over = top + ARC;
    }

    /** How high up the wall that is, for something that counts the wall's own height and goes on counting round both edges. */
    public static double lowest() {
        return ROUND - ARC;
    }

    public double highest() {
        return roof - ROUND + ARC;
    }

    /** From such a height to a place along the way. */
    public double along(double up) {
        return up - ROUND + foot;
    }

    /** How far it is tipped there: 0 on the floor, a quarter turn on the wall, half a turn on the ceiling. */
    public double angle(double s) {
        return s < foot ? Mth.clamp((s + ROUND) / ROUND, 0, QUARTER) : QUARTER + Mth.clamp((s - top) / ROUND, 0, QUARTER);
    }

    /** The place this far round, this far along, and this far off the surface. */
    public Vec3 point(double round, double s, double h) {
        double in, y;                                              // how far from the wall, how high
        if (s <= -ROUND) {
            in = -s;
            y = h;
        } else if (s < foot) {
            double a = (s + ROUND) / ROUND, r = ROUND - Math.min(h, ROUND * 0.93);
            in = ROUND - r * Math.sin(a);
            y = ROUND - r * Math.cos(a);
        } else if (s <= top) {
            in = h;
            y = s - foot + ROUND;
        } else if (s < over) {
            double a = (s - top) / ROUND, r = ROUND - Math.min(h, ROUND * 0.93);
            in = ROUND - r * Math.cos(a);
            y = roof - ROUND + r * Math.sin(a);
        } else {
            in = ROUND + s - over;
            y = roof - h;
        }
        return middle.add(Math.cos(round) * (wall - in), y, Math.sin(round) * (wall - in));
    }

    /** Which way is off the surface there. */
    public Vec3 off(double round, double s) {
        double a = angle(s);
        return new Vec3(-Math.cos(round) * Math.sin(a), Math.cos(a), -Math.sin(round) * Math.sin(a));
    }

    /** Which way leads on, up the wall and over. */
    public Vec3 on(double round, double s) {
        double a = angle(s);
        return new Vec3(Math.cos(round) * Math.cos(a), Math.sin(a), Math.sin(round) * Math.cos(a));
    }

    /** The corner itself is square: how far the ground lies under the round it takes there. */
    public double dip(double s) {
        double a = s < foot ? (s + ROUND) / ROUND : (s - top) / ROUND;
        return a <= 0 || a >= QUARTER || s >= foot && s <= top ? 0 : ROUND / Math.max(Math.cos(a), Math.sin(a)) - ROUND;
    }

    /** Where something is: how far round, how far along, how far off, and how much of all this holds for it (0 = it is in the air). */
    private double[] where(Vec3 at) {
        Vec3 p = at.subtract(middle);
        double r = Math.sqrt(p.x * p.x + p.z * p.z), in = wall - r, s, h;
        if (in >= ROUND && p.y < roof / 2) {
            s = -in;
            h = p.y;
        } else if (in >= ROUND) {
            s = over + in - ROUND;
            h = roof - p.y;
        } else if (p.y < ROUND) {
            s = -ROUND + ROUND * Mth.clamp(Math.atan2(ROUND - in, ROUND - p.y), 0, QUARTER);
            h = ROUND - Math.hypot(ROUND - in, ROUND - p.y);
        } else if (p.y > roof - ROUND) {
            s = top + ROUND * Mth.clamp(Math.atan2(p.y - roof + ROUND, ROUND - in), 0, QUARTER);
            h = ROUND - Math.hypot(ROUND - in, p.y - roof + ROUND);
        } else {
            s = foot + p.y - ROUND;
            h = in;
        }
        return new double[]{Math.atan2(p.z, p.x), s, h, 1 - Mth.clamp((Math.abs(h) - 0.45) / 1.2, 0, 1), r};
    }

    /** Round, along and off, for what lies this far from something there. */
    private double[] unrolled(double[] w, Vec3 v) {
        double a = angle(w[1]), c = Math.cos(a), sn = Math.sin(a), ox = Math.cos(w[0]), oz = Math.sin(w[0]);
        double x = v.z * ox - v.x * oz, out = v.x * ox + v.z * oz, u = out * c + v.y * sn, h = v.y * c - out * sn;
        double flat = Math.abs(c), rr = w[4] + u * c, hyp = Math.hypot(rr, x);
        return new double[]{w[0] + flat * Math.atan2(x, rr) + (1 - flat) * x / wall, w[1] + u + (hyp - rr) * c, w[2] + h};
    }

    /** How far along the way that lies. */
    public double along(Vec3 at, Vec3 v) {
        return unrolled(where(at), v)[1];
    }

    /** Something held stiffly at v from a place on the surface: where it is when the body is bent. */
    public Vec3 map(Vec3 at, Vec3 v) {
        double[] w = where(at);
        if (w[3] <= 0) return at.add(v);
        double[] p = unrolled(w, v);
        if (w[1] <= -ROUND && p[1] <= -ROUND || w[1] >= over && p[1] >= over) return at.add(v);
        Vec3 bent = point(p[0], p[1], p[2]);
        return w[3] >= 1 ? bent : at.add(v).lerp(bent, w[3]);
    }
}
