package IGoByJake.quicreate.boss.body;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How a low, sprawling animal runs: laid over the body a {@link Gait} has worked out, and worked out itself for the very moment it is drawn, not
 * only twenty times a second. One clock, and the ground covered drives it. Shoulders and hips turn against each other with it, so that every foot
 * is thrown forward by the side of the body it hangs on; the wave runs on from the hips to the tip of the tail; and a foot that is down stays
 * where it was put, to the last hair, until its turn comes again.
 */
public final class Scurry {
    /**
     * @param near,far   how many blocks one round of all four feet covers, creeping and flat out; at = the speed that counts as flat out
     * @param down,quick what share of it each foot is on the ground, creeping and flat out
     * @param bend       how far shoulders and hips turn against each other, in degrees; whip the same for the tail; lag how late each bone of that is
     * @param lift       how high the feet come up; wide how far out they stand; low how high its belly is carried, 1 = as it stands
     * @param keeps      how steady it keeps its head: 1 = it looks straight ahead, 0 = that goes with the shoulders
     */
    public record Style(double near, double far, double at, double down, double quick, double bend, double whip, double lag, double lift, double wide, double low, double roll, double bob, double keeps) {
    }

    private static final double[] BEAT = {0, 0.5, 0.45, 0.95};         // left fore, right fore, left hind, right hind: a trot, the hind foot a moment before its partner
    public Style style;
    private double beat, beatO, much, muchO, fast, fastO;
    private Vec3 vel = Vec3.ZERO;
    private final Vec3[] stood = new Vec3[4], next = new Vec3[4];
    private final Gait.Build b;

    public Scurry(Gait.Build build, Style style) {
        b = build;
        this.style = style;
    }

    /** Its flat world is another one now. */
    public void again() {
        much = muchO = 0;
        vel = Vec3.ZERO;
        java.util.Arrays.fill(next, null);
        java.util.Arrays.fill(stood, null);
    }

    /** How much it is running just now, 0 to 1. */
    public double much() {
        return much;
    }

    public double beat(double p) {
        return Mth.lerp(p, beatO, beat);
    }

    private double down(double f) {
        return Mth.lerp(f, style.down, style.quick);
    }

    private double stride(double f) {
        return Mth.lerp(f, style.near, style.far) * b.stand() / Gait.Build.NEWT.stand();
    }

    /** One tick, after the gait's own. How far it has gone in it, and whether it runs at all (or is in the air, or about something else). */
    public void tick(Gait g, Vec3 moved, boolean runs, Gait.Ground ground) {
        double v = Gait.flat(moved);
        vel = vel.lerp(moved.multiply(1, 0, 1), 0.6);
        muchO = much;
        fastO = fast;
        beatO = beat;
        much = Mth.clamp(much + (runs && v > 0.04 ? 0.2 : -0.17), 0, 1);
        fast = Mth.lerp(0.25, fast, Mth.clamp((v - 0.12) / (style.at - 0.12), 0, 1));
        if (much <= 0) beat = Math.floor(beat);
        beat += v / stride(fast);
        double d = down(fast);
        for (int i = 0; i < 4; i++) {
            double q0 = beatO + BEAT[i] + 1, q1 = beat + BEAT[i] + 1;          // comes down at whole numbers
            if (stood[i] == null || muchO <= 0) {
                stood[i] = g.now.foot[i];
                next[i] = null;
            }
            if (next[i] != null && Math.floor(beatO + BEAT[i]) > lands[i]) {       // it is down on that one now
                stood[i] = next[i];
                next[i] = null;
            }
            if (Math.floor(q1) > Math.floor(q0)) {                       // comes down in this tick
                double p = (Math.floor(q1) - q0) / (q1 - q0);
                next[i] = goes(g.before, g.now, i, p, 0, d, ground);
                lands[i] = Math.floor(beatO + BEAT[i]);
            }
        }
    }

    private final double[] lands = new double[4];

    private Vec3 left(Vec3 way) {
        return new Vec3(way.z, 0, -way.x).normalize();
    }

    /** Where this foot is going to come down: under its joint half way through the time it stands there. {@code left} = how much of a round is left until then. */
    private Vec3 goes(Gait.Frame a, Gait.Frame c, int i, double p, double left, double d, Gait.Ground ground) {
        boolean front = i < 2;
        Vec3 at = (front ? a.chest : a.hips).lerp(front ? c.chest : c.hips, p), way = (front ? a.foreWay.lerp(c.foreWay, p) : a.hindWay.lerp(c.hindWay, p)).multiply(1, 0, 1).normalize();
        double v = Gait.flat(vel), one = stride(fast);
        Vec3 go = v < 1.0E-3 ? way : vel.scale(1 / v);
        Vec3 to = at.add(left(way).scale((i % 2 == 0 ? 1 : -1) * b.feet() * style.wide)).add(way.scale(front ? 0.2 : 0.05)).add(go.scale(one * (left + d * 0.5)));
        return new Vec3(to.x, ground.at(to.x, to.z, at.y), to.z);
    }

    /** Lays it over what the gait has for this moment. */
    public void pose(Gait g, Gait.Frame f, double p, Gait.Ground ground) {
        double k = Gait.ease(Mth.lerp(p, muchO, much));
        if (k <= 0) return;
        double t = beat(p), fast = Mth.lerp(p, fastO, this.fast), d = down(fast), w = t * Math.PI * 2, one = b.stand() / Gait.Build.NEWT.stand();
        double strong = k * (0.6 + 0.4 * fast), turn = Math.toRadians(style.bend) * strong, c = Math.cos(w), late = Math.cos(w - 0.35);
        // shoulders to the right as the left fore foot comes down, hips to the left: the back is a bow, first one way, then the other
        Vec3 way = f.chest.subtract(f.hips), flat = way.multiply(1, 0, 1).normalize(), l = left(flat), mid = f.chest.lerp(f.hips, 0.5);
        double half = way.length() / 2, bow = half * Math.sin(turn) * 0.62, sink = (style.low - 1) * b.stand() * k;
        double bounce = Math.cos(w * 2 - 1.1) * style.bob * strong * one, rolls = Math.toRadians(style.roll) * strong * Math.cos(w - 0.6);
        Vec3 lifts = new Vec3(0, sink + bounce, 0), lifts2 = new Vec3(0, sink + Math.cos(w * 2 - 2.0) * style.bob * strong * one, 0);
        Vec3 chest = f.chest.add(l.scale(-bow * 0.5 * c)).add(lifts), hips = f.hips.add(l.scale(-bow * 0.5 * late)).add(lifts2);
        Vec3 back = f.back.add(l.scale(bow * 0.9 * c)).add(lifts.add(lifts2).scale(0.5));
        Vec3 foreWay = yawed(f.foreWay, -turn * c), hindWay = yawed(f.hindWay, turn * 0.9 * late);
        Vec3 fl = f.foreLeft(), foreUp = rolled(f.foreUp, foreWay, rolls), hindUp = rolled(f.hindUp, hindWay, -rolls * 0.8);
        // neck and head: a moment behind the shoulders, and most of it taken back again
        double look = -turn * Math.cos(w - 0.7) * (1 - style.keeps) - turn * 0.25 * Math.cos(w - 1.6) * strong;
        Vec3 neck = chest.add(rebased(f.neck.subtract(f.chest), f.foreWay, foreWay)), head = neck.add(yawed(f.head.subtract(f.neck), look * 1.3)).add(0, -bounce * 0.5, 0);
        Vec3 headWay = yawed(f.headWay, look);
        // the tail: bone by bone, each a little later than the one before and a little farther
        int n = f.tail.length - 1;
        Vec3 root = hips.add(rebased(f.tail[0].subtract(f.hips), f.hindWay, hindWay)), at = root;
        Vec3[] tail = new Vec3[n + 1];
        tail[0] = root;
        for (int i = 0; i < n; i++) {
            double far = (i + 1.0) / n, a = Math.toRadians(style.whip) * strong * (0.35 + 0.65 * far) * Math.cos(w - 0.35 - (i + 1) * style.lag) + turn * 0.9 * late * (1 - far);
            Vec3 bone = yawed(f.tail[i + 1].subtract(f.tail[i]), a);
            at = at.add(bone);
            double low = ground.at(at.x, at.z, f.hips.y) + 0.15;
            tail[i + 1] = at = new Vec3(at.x, Math.max(low, at.y + sink * 0.12), at.z);
        }
        System.arraycopy(tail, 0, f.tail, 0, n + 1);
        java.util.Arrays.fill(f.tailUp, null);
        f.chest = chest;
        f.hips = hips;
        f.back = back;
        f.foreWay = foreWay;
        f.hindWay = hindWay;
        f.foreUp = foreUp;
        f.hindUp = hindUp;
        f.neck = neck;
        f.head = head;
        f.headWay = headWay;
        f.headUp = Pieces.square(headWay, f.headUp);
        for (int i = 0; i < 4; i++) leg(g, f, i, p, t, d, k, fast, one, ground);
    }

    private void leg(Gait g, Gait.Frame f, int i, double p, double t, double d, double k, double fast, double one, Gait.Ground ground) {
        boolean front = i < 2;
        int s = i % 2 == 0 ? 1 : -1;
        Vec3 way = front ? f.foreWay : f.hindWay, up = front ? f.foreUp : f.hindUp, l = up.cross(way).normalize(), flat = way.multiply(1, 0, 1).normalize(), out = left(flat).scale(s);
        double q = Mth.frac(t + BEAT[i]);
        boolean now = next[i] != null && Math.floor(t + BEAT[i]) > lands[i];
        Vec3 foot, from = stood[i];
        double pitch;                                                // of the foot: + = toes down
        if (now || q < d) {
            foot = now ? next[i] : from;
            double u = q / d;
            pitch = u < 0.12 ? -0.35 * (1 - u / 0.12) : u > 0.68 ? 0.95 * Gait.ease((u - 0.68) / 0.32) : 0;
            foot = foot.add(0, 0.13 * one * Math.max(0, pitch), 0);           // up on its toes before it lets go
        } else {
            double u = (q - d) / (1 - d), e = u * u * (3 - 2 * u);
            Vec3 to = next[i] != null ? next[i] : goes(g.before, g.now, i, p, 1 - q, d, ground);
            double high = Math.pow(Math.sin(Math.PI * Math.pow(u, 0.85)), 1.35) * style.lift * one * (0.7 + 0.3 * fast);
            foot = from.lerp(to, e).add(0, high + 0.12 * one * (1 - u) * (1 - u), 0).add(out.scale(Math.pow(Math.sin(Math.PI * u), 2) * 0.3 * one));
            pitch = u < 0.45 ? 0.95 : Mth.lerp(Gait.ease((u - 0.45) / 0.55), 0.95, -0.35);
        }
        double joint = front ? b.joint() : b.hip(), a = front ? b.arm() : b.thigh(), c = front ? b.forearm() : b.shin();
        // turning on the spot the body comes over its own foot: that keeps to its side, or the leg would fold up under it and over
        double beside = foot.subtract(front ? f.chest : f.hips).dot(out) - joint, least = 0.55 * one;
        if (beside < least) foot = foot.add(out.scale((least - beside) * Gait.ease((least - beside) / (0.4 * one)) ));
        foot = f.foot[i].lerp(foot, k);
        // the shoulder blade, or the hip, goes with the foot a little
        Vec3 top = (front ? f.chest : f.hips).add(l.scale(s * joint)).add(up.scale(-0.08)).add(flat.scale((front ? 0.12 : 0) + Mth.clamp(foot.subtract(front ? f.chest : f.hips).dot(flat), -1, 1) * 0.13 * one));
        Vec3 ankle = foot.add(flat.scale(-0.1 * one)).add(0, (front ? b.wrist() : b.heelUp()) + 0.1 * one * Math.max(0, pitch), 0);
        Vec3 r = ankle.subtract(top);
        double most = (a + c) * 0.985;
        if (r.length() > most) {
            Vec3 shift = top.add(r.normalize().scale(most)).subtract(ankle);
            ankle = ankle.add(shift);
            foot = foot.add(shift);
        }
        Vec3 elbow = flat.cross(ankle.subtract(top)).scale(s).normalize();      // square to the leg, on its outer side whichever way it hangs
        if (flat.cross(new Vec3(0, -1, 0)).scale(s).dot(out) < 0) elbow = elbow.scale(-1);
        Vec3 bend = Gait.joint(top, ankle, a, c, elbow.scale(0.8).add(out.scale(0.7)).add(0, 0.9, 0).add(flat.scale(front ? -0.4 : 0.4)));     // elbows and knees out and up, like a lizard's
        f.top[i] = top;
        f.bend[i] = f.bend[i] == null ? bend : top.add(f.bend[i].subtract(top).lerp(bend.subtract(top), k).normalize().scale(a));
        f.ankle[i] = ankle;
        f.foot[i] = foot;
        f.front[i * 3] = Pieces.front(f.bend[i].subtract(top).normalize(), flat);
        f.front[i * 3 + 1] = Pieces.front(ankle.subtract(f.bend[i]).normalize(), flat);
        f.front[i * 3 + 2] = flat;
        double spread = 0.35;                                       // toes a little outward
        Vec3 ahead = flat.add(out.scale(spread)).normalize();
        f.toe[i] = ahead.scale(Math.cos(pitch * k)).add(0, -Math.sin(pitch * k), 0);
    }

    private static Vec3 yawed(Vec3 v, double a) {                    // + to its left
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c + v.z * s, v.y, v.z * c - v.x * s);
    }

    private static Vec3 rebased(Vec3 v, Vec3 from, Vec3 to) {
        return yawed(v, Math.toRadians(-Mth.wrapDegrees(Gait.yawOf(to) - Gait.yawOf(from))));
    }

    private static Vec3 rolled(Vec3 up, Vec3 way, double a) {
        Vec3 u = Pieces.square(way, up), l = u.cross(way);
        return u.scale(Math.cos(a)).add(l.scale(Math.sin(a))).normalize();
    }
}
