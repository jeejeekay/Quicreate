package IGoByJake.quicreate.boss.moon;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The part of the Cratershear that is out of the ground: a slim body that comes up out of its hole however far it is wanted, and a flat
 * head with two saws for jaws. The head is pulled where a move wants it, on a spring; the body lies behind it on a smooth line back to
 * the hole, piece after piece, always the same distance apart, so that it slides out of the ground and back into it. Places are from
 * the hole; plain maths only.
 */
public final class ShearBody {
    /** How many pieces there are of it, how far apart, and how large it is drawn against how it was made. */
    public static final int BONES = 14;
    public static final double STEP = 1.75, SIZE = 1.2, PX = SIZE / 16;
    /** How high it goes from one hole to the next. */
    public static final double HIGH = 6.4;
    /** The saws, joint by joint: how far each turns in, how long it is. The same numbers as in tools/bestiary.py. */
    private static final double[] TURN = {-6, 10, 15, 18}, LONG = {15, 15, 14, 11};

    public static final class Frame {
        /** From the head (0) back into the ground. */
        public final Vec3[] spine = new Vec3[BONES + 1];
        public Vec3 way = new Vec3(0, 1, 0), up = new Vec3(0, 0, -1);
        /** Its jaws: 0 shut, 1 as wide as they go. How far the colour has run down it from the head. How helpless it is. */
        public double jaw, lit, limp;
        /** The quick flash before a small thing; how far the beating of its lights has got. */
        public double wink, beat;

        public Vec3 head() {
            return spine[0];
        }

        public Vec3 mouth() {
            return spine[0].add(way.scale(15 * PX));
        }

        /** Between the points of its jaws. */
        public Vec3 tips() {
            return spine[0].add(way.scale(66 * PX));
        }

        public void between(Frame a, Frame b, double t) {
            for (int i = 0; i <= BONES; i++) spine[i] = a.spine[i].lerp(b.spine[i], t);
            way = norm(a.way.lerp(b.way, t), b.way);
            up = Pieces.square(way, a.up.lerp(b.up, t));
            jaw = Mth.lerp(t, a.jaw, b.jaw);
            lit = Mth.lerp(t, a.lit, b.lit);
            limp = Mth.lerp(t, a.limp, b.limp);
            wink = Mth.lerp(t, a.wink, b.wink);
            beat = Mth.lerp(t, a.beat, b.beat);
        }
    }

    public final Frame now = new Frame(), before = new Frame();
    private Vec3 headAt, headV = Vec3.ZERO, was;
    // what the move wants
    private Vec3 want = Vec3.ZERO, look = Vec3.ZERO, to = Vec3.ZERO;
    private double jaw, snap, lit, limp, tilt, wink;
    /** How far it snakes from side to side, and how far it winds round its way through the air. How far on it is with either. */
    private double wave, wind, slide;
    /** How much of it lies out along the floor before it stands up (0 to 1), and does not go straight up out of its hole. */
    private double arm;
    /** What hangs behind when the head is thrown about: the body comes after it like the rest of a whip. */
    private Vec3 bow = Vec3.ZERO;
    /** How high the ground stands so far from its hole, against the hole itself. */
    public java.util.function.DoubleBinaryOperator floor = (x, z) -> 0;

    private double under(Vec3 at) {
        return at.horizontalDistance() < 0.9 ? 0 : floor.applyAsDouble(at.x, at.z);
    }
    /** While it is in the air from one hole to another: how far along that way its head is, in blocks; less than 0 = it is not. */
    private double flown = -1;
    /** How it lay in the air, if it was struck down there, and how much of that is left: it comes down from there, not from nowhere. */
    @javax.annotation.Nullable
    private Vec3[] fell;
    private double falling;
    /** While it throws itself at somebody out of its hole: the same, and how it stood when it let go (from the hole; the head first). */
    private double dived = -1;
    @javax.annotation.Nullable
    private Vec3[] stood;

    public boolean ready() {
        return before.spine[0] != null;
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static Vec3 norm(Vec3 a, Vec3 or) {
        return a.lengthSqr() < 1.0E-6 ? or : a.normalize();
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    // ---- what the fight has to know as well

    /** The leap: on the way from here (0) to there (1), under the ground at either end. */
    public static Vec3 arc(Vec3 to, double p) {
        return to.scale(Mth.clamp((p - 0.12) / 0.76, 0, 1)).add(0, -4 + (HIGH + 4) * Math.sin(Math.PI * Mth.clamp(p, 0, 1)), 0);
    }

    /** How long that way is. */
    public static double length(Vec3 to) {
        double l = 0;
        Vec3 a = arc(to, 0);
        for (int i = 1; i <= 24; i++) {
            Vec3 b = arc(to, i / 24.0);
            l += b.distanceTo(a);
            a = b;
        }
        return l;
    }

    private static Vec3 along(Vec3 to, double far) {
        if (far <= 0) return arc(to, 0).add(0, far, 0);
        Vec3 a = arc(to, 0);
        for (int i = 1; i <= 24; i++) {
            Vec3 b = arc(to, i / 24.0);
            double l = b.distanceTo(a);
            if (far <= l) return a.lerp(b, far / l);
            far -= l;
            a = b;
        }
        return a.add(0, -far, 0);
    }

    /** The leap, in ticks of its middle part: its head is in the ground where it was aimed; the last of it is under; it comes out of the other hole; it is all over. */
    public static final int DIVES = 9, GONE = 23, RISES = 30, LEAPS = 60;

    /** How many ticks after it came out of the other hole its head goes into the ground again. */
    public static int lands(Vec3 to) {
        double l = length(to);
        return (int) Math.ceil(l * 0.9 / (l + BONES * STEP) * (LEAPS - RISES));
    }

    /** The dive: from where its head was to there, a little up and then steeply down; and on down, once it is in. */
    private static Vec3 falls(Vec3 from, Vec3 to, double p) {
        Vec3 d = to.subtract(from);
        double high = 1.4 + 0.05 * d.horizontalDistance();
        if (p <= 1) return from.add(d.scale(p)).add(0, 4 * high * p * (1 - p), 0);
        return to.add(d.x * 0.25 * (p - 1), (d.y - 4 * high) * (p - 1), d.z * 0.25 * (p - 1));
    }

    /** That far along it, in blocks from where the head was; behind that (less than 0) it is the way it stood. */
    private Vec3 dive(double far) {
        if (far >= 0) {
            Vec3 a = stood[0];
            for (int i = 1; i <= 64; i++) {
                Vec3 b = falls(stood[0], to, i / 24.0);
                double l = b.distanceTo(a);
                if (far <= l) return a.lerp(b, far / l);
                far -= l;
                a = b;
            }
            return a.add(0, -far, 0);
        }
        far = -far;
        for (int i = 0; i < BONES; i++) {
            double l = stood[i + 1].distanceTo(stood[i]);
            if (far <= l) return stood[i].lerp(stood[i + 1], far / Math.max(0.01, l));
            far -= l;
        }
        return stood[BONES].add(0, -far, 0);
    }

    /** How long that way is, from its head to the ground. */
    private double dives() {
        double l = 0;
        Vec3 a = stood[0];
        for (int i = 1; i <= 24; i++) {
            Vec3 b = falls(stood[0], to, i / 24.0);
            l += b.distanceTo(a);
            a = b;
        }
        return l;
    }

    /** The gate: how far along its way it is, that long after it set off. */
    public static double runs(double t) {
        return Mth.clamp(t / 13, 0, 1);
    }

    /**
     * The whip, in three versions to choose from: a hook that stands up from the floor, over your head and back in, once round (0); an arm that
     * goes round twice, low and then high (1); one that goes round once, tilted (2).
     */
    public static int whip = 0;

    /** How many ticks that takes. */
    public static int whips() {
        return whip == 1 ? 19 : 12;
    }

    /** How many degrees round, that long after it began. */
    public static double sweeps(double t) {
        double p = Mth.clamp(t / (whips() - 2), 0, 1);
        return (0.3 * p + 0.7 * p * p * (3 - 2 * p)) * (whip == 1 ? 700 : 350) - 60;
    }

    /** How high its head is held then. */
    private static double lifts(double t) {
        return whip == 0 ? 6.9 : whip == 1 ? mix(1.1, 7, Gait.ease((t - 5) / 9)) : 4 + 3 * Math.cos(Math.toRadians(sweeps(t)));
    }

    /** When, waking, it has got to its crab under the sand. */
    public static final int FINDS = 32;

    /** When, coming up under someone: its points show; it is up. */
    public static final int SHOWS = 15, UP = 28;

    /**
     * @param spot where the move under way is aimed, prey the way whoever it is after is: from the hole
     * @param age  ticks, for whatever is never still
     */
    public void pose(String move, int stage, double t, double n, boolean asleep, Vec3 spot, Vec3 prey, int side, double age) {
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        jaw = 0.42 + 0.08 * Math.sin(age * 0.09);
        snap = 1;
        lit = limp = wink = wave = wind = arm = 0;
        tilt = 7 * Math.sin(age * 0.04);
        flown = dived = -1;
        Vec3 way = norm(prey.multiply(1, 0, 1), v(0, 0, 1)), left = v(way.z, 0, -way.x);
        // swaying, watching
        double up = Mth.clamp(prey.y * 0.45, -0.6, 2.4);              // somebody stands on the slope: it lifts its head to them
        want = way.scale(1.8 + 0.5 * Math.sin(age * 0.05)).add(left.scale(1.4 * Math.sin(age * 0.037))).add(0, 4.5 + up + 0.4 * Math.sin(age * 0.07), 0);
        look = prey.add(0, 1, 0);
        if (asleep) {                                              // the points of its jaws are just out of the sand
            want = v(0, -4.6, 0);
            look = v(0.2 * Math.sin(age * 0.02), 20, 0.2);
            jaw = 0;
            return;
        }
        Vec3 aim = spot.multiply(1, 0, 1), there = norm(aim, way);
        double far = aim.length(), rise = spot.y;
        switch (move) {
            case "wake" -> {
                if (stage == 0) {                                  // on its way under the sand; and there two points come up on either side
                    want = v(0, t < FINDS ? -6 : mix(-6, -3.1, Gait.ease((t - FINDS) / (n - FINDS))), 0);
                    look = v(0, 20, 0.2);
                    jaw = 1;
                    snap = 1.6;
                } else {                                           // and shut on whatever stood there, all at once
                    double u = stage == 1 ? t : 99;
                    want = u < 34 ? v(0, mix(-3.1, 5.6, Gait.ease((u - 5) / 9)), 0) : v(0, 4.6, 0).add(way.scale(2.4));
                    look = u < 34 ? v(0, 30, 0.2).add(way.scale(4)) : prey.add(0, 1, 0);
                    jaw = u < 5 ? 0 : u < 34 ? 0.16 * Math.max(0, Math.sin(u * 0.9)) : u < 56 ? 1 : 0.4;
                    snap = u < 14 ? 3 : 1.2;
                    lit = u > 36 && u < 50 ? 1 : 0;
                }
            }
            case "snip" -> {                                       // a feint, then drawn back into a deep S, rattling; and then the head is simply there, and worries what it has got
                double q = stage == 1 ? Math.min(1, t / 3.4) : 0, feint = stage == 0 ? Math.sin(Math.PI * Mth.clamp(p / 0.34, 0, 1)) : 0, coil = stage == 0 ? Gait.ease((p - 0.26) / 0.6) : 1 - q;
                double worry = stage == 1 && t > 4 ? Math.sin(t * 2.3) : 0;
                want = there.scale(mix(stage == 0 ? 1.8 + 2.4 * feint : far - 2.8, -3.6, coil)).add(left.scale(side * 1.9 * coil + worry * 0.7)).add(0, mix(stage == 0 ? 4.3 - 1.6 * feint : 0.95 + rise, 4.9 + up, coil), 0);
                look = aim.add(there.scale(5)).add(left.scale(worry * 4)).add(0, rise + (stage == 0 ? 0.3 : 0.7), 0);
                jaw = stage == 0 ? Math.min(1, coil * 1.05) - 0.13 * coil * Math.abs(Math.sin(t * 1.7)) + 0.3 * feint : t < 3.2 ? 1 : -0.05;
                wink = stage == 0 && p > 0.3 ? 1 : 0;
                snap = stage == 1 ? 4 : stage == 0 ? 2.4 : 1.7;
                tilt = stage == 0 ? side * 34 * coil : worry * 70;
                if (stage == 2) {                                  // up and back with it, the head thrown high
                    want = there.scale(mix(1.6, far - 2.8, in)).add(0, mix(4.3, 1 + rise, in) + 2.2 * Math.sin(Math.PI * p), 0);
                    look = want.add(there.scale(6)).add(0, 5 * Math.sin(Math.PI * p) - 0.5, 0);
                    jaw = 0.25 * p;
                }
            }
            case "gate" -> {                                       // rears, throws itself flat with its jaws as wide as they go, scrapes back, and then comes snaking over the floor behind them
                double q = stage == 1 ? runs(t) : stage == 2 ? 1 : 0, rears = Math.sin(Math.PI / 2 * Mth.clamp(p / 0.42, 0, 1)), slams = Mth.clamp((p - 0.45) / 0.14, 0, 1), drags = Gait.ease((p - 0.62) / 0.38);
                want = stage == 0 ? there.scale(mix(mix(1.6, -0.8, rears), mix(3.6, 0.9, drags), slams)).add(left.scale(0.5 * Math.sin(t * 1.9) * drags)).add(0, mix(mix(4.4, 7, rears), 1.0, slams * slams), 0)
                        : there.scale(mix(0.9, far, q)).add(0, 1.0 + under(there.scale(far * q)), 0);
                look = want.add(there.scale(8)).add(0, stage == 0 ? mix(5 * rears, -0.2, slams) : (stage == 1 ? under(there.scale(Math.min(far, far * q + 5))) - under(there.scale(far * q)) : 0) * 1.6 - 0.2, 0);
                jaw = stage == 0 ? Math.max(0.3, Math.min(1, p / 0.4)) : stage == 1 && t < 14 ? 1 - 0.16 * Math.abs(Math.sin(t * 1.3)) : -0.05;
                wave = stage == 1 ? 1.5 * Math.sin(Math.PI * Mth.clamp((t + 2) / 17, 0, 1)) : stage == 0 ? 0.6 * drags : 0;
                wink = stage == 0 && slams > 0 || stage == 1 && t < 14 ? 1 : 0;
                lit = stage == 0 && drags > 0 || stage == 1 && t < 8 ? 1 : 0;
                snap = stage == 0 ? slams > 0 && drags <= 0 ? 4 : 2.2 : 3.4;
                tilt = stage == 0 ? 0 : 12 * Math.sin(t * 0.9);
                if (stage == 2) {                                  // shut, and up with it over its shoulder
                    want = there.scale(mix(1.6, far, in)).add(0, mix(4, 1.05 + rise, in) + 2.4 * Math.sin(Math.PI * p), 0);
                    look = want.add(there.scale(6)).add(left.scale(3 * Math.sin(p * 9))).add(0, 6 * Math.sin(Math.PI * p), 0);
                    tilt = 40 * Math.sin(p * 9);
                    snap = 2;
                }
            }
            case "fling" -> {                                      // winds itself up the wrong way, and higher than anybody jumps; once round like a whip, all of it after the head; then it shakes the sand off
                double w = Math.sin(Math.PI * p), last = sweeps(99), a = Math.toRadians(stage == 0 ? -60 - 75 * w : stage == 1 ? sweeps(t) : last + 26 * Math.sin(p * 5) * (1 - p)) * side, r = stage == 0 ? mix(1.6, whip == 0 ? 4.6 : 4.8, p * p) : stage == 1 ? whip == 0 ? 4.8 : 5.4 : mix(2.2, 5, in);
                double first = lifts(0), end = lifts(99);
                want = way.scale(Math.cos(a) * r).add(left.scale(Math.sin(a) * r)).add(0, stage == 0 ? mix(4.4, first, p * p * (whip == 0 ? 1 : p)) + 1.4 * w : stage == 1 ? lifts(t) : mix(4.5, end, in), 0);
                double on = stage == 0 ? mix(0.3, 1, p) : stage == 1 ? 1 : in;
                Vec3 round = way.scale(-Math.sin(a) * side).add(left.scale(Math.cos(a) * side)), out = norm(want.multiply(1, 0, 1), way);
                Vec3 leads = whip == 0 ? out.scale(-4.6).add(round.scale(3.4)).add(0, 1.2, 0) : round.scale(6);
                arm = whip == 0 ? on * (stage == 0 ? p : 1) : 0;
                look = want.add(leads.scale(on)).add(way.scale(6 * (1 - on))).add(0, stage == 2 ? 1.6 * Math.sin(p * 14) * (1 - p) : 0, 0);
                jaw = stage == 2 ? 0.5 * Math.abs(Math.sin(p * 9)) * (1 - p) : 0;
                snap = stage == 1 ? 4 : stage == 0 ? 2.8 : 1.8;
                wink = stage == 0 ? 1 : 0;
                tilt = stage == 2 ? 60 * Math.sin(p * 14) * (1 - p) : side * mix(-40, 46, stage == 0 ? p : 1);
            }
            case "erupt" -> {
                look = v(0, 30, 0.2);
                if (stage == 0) {                                  // backwards down its own hole
                    want = v(0, mix(4.4, -6, in), 0);
                    look = look.add(way.scale(6));
                    jaw = 0;
                    snap = 2;
                } else if (stage == 1) {
                    want = v(0, t < SHOWS ? -6 : t < UP - 3 ? -2.9 + 0.12 * Math.sin(age * 0.8) : 5, 0);
                    jaw = t < UP - 1 ? 1 : 0;
                    snap = t < UP - 3 ? 1.6 : 3.6;
                    wink = t >= SHOWS && t < UP ? 1 : 0;
                } else {
                    want = v(0, mix(4.5, 5, in), 0);
                    jaw = 0.05;
                }
            }
            case "leap" -> {
                if (stage == 0) {                                  // rises, sways back like a cobra with its jaws coming open, and there it hangs a moment
                    double back = Gait.ease(p / 0.62), held = Gait.ease((p - 0.6) / 0.4);
                    want = there.scale(mix(1.8, -2.9 - 0.7 * held, back)).add(left.scale(side * 1.5 * Math.sin(Math.PI * Math.min(1, p / 0.8)))).add(0, mix(4.5, 7.4 + 0.5 * held, back) + 0.12 * Math.sin(t * 2.2) * held, 0);
                    look = aim.scale(mix(1, 1.05, back)).add(0, mix(3, 1.5, held), 0);
                    jaw = 0.4 + 0.55 * back;
                    wink = 1;
                    lit = p > 0.4 ? 1 : 0;
                    snap = 2.2;
                    tilt = side * 24 * Math.sin(Math.PI * Math.min(1, p / 0.8));
                } else if (stage == 1 && t < GONE) {               // and it is on its way, all of it after the head
                    to = spot;
                    dived = t + 1;
                    tilt = side * 46 * Math.min(1, t / 4);
                    jaw = t < DIVES - 2 ? 1 : -0.05;
                    snap = 3;
                    wink = t < DIVES ? 1 : 0;
                } else if (stage == 1 && t < RISES) {              // nothing of it to be seen
                    want = v(0, -6, 0);
                    look = v(0, 20, 0.2);
                    jaw = 0;
                } else if (stage == 1) {                           // through the air it turns round itself, and round its own way
                    flown = (t - RISES) / Math.max(1, n - RISES) * (length(spot) + BONES * STEP);
                    to = spot;
                    double q = flown / length(spot);
                    wind = 0.85 * side;
                    tilt = side * 95;
                    wink = q < 0.9 ? 1 : 0;
                    jaw = q < 0.3 ? 0.05 : q < 0.86 ? Math.min(1, (q - 0.3) * 3) : -0.05;
                } else {
                    want = v(0, mix(4.4, -5, in) + 1.4 * Math.sin(Math.PI * p), 0);
                    tilt = 50 * Math.sin(p * 10) * (1 - p);
                }
            }
            case "spray" -> {                                      // its jaws into the ground like a shovel, up over its back with them, and all of it over in one throw
                if (stage == 0) {
                    double dig = Math.min(1, p / 0.45), back = Gait.ease(Mth.clamp((p - 0.62) / 0.34, 0, 1));
                    want = way.scale(mix(mix(1.8, 3.6, Gait.ease(dig)), -2.4, back)).add(0, mix(mix(4.5, 1.1, Gait.ease(dig)), 6.4 + up, back), 0);
                    look = want.add(way.scale(3)).add(0, mix(-3.4 * dig, 6, back), 0);
                    jaw = p < 0.5 ? 1 : 0.5 - 0.45 * Mth.clamp((p - 0.5) / 0.12, 0, 1);
                    lit = p > 0.4 ? 1 : 0;
                    wink = 1;
                    snap = 2.6;
                    tilt = 9 * Math.sin(t * 1.7) * back;
                } else {
                    want = way.scale(stage == 1 ? 4.2 : mix(1.8, 4.2, in)).add(0, stage == 1 ? 2.4 : mix(4.6, 2.4, in), 0);
                    look = want.add(way.scale(8)).add(0, stage == 1 ? 0.4 : -1.5 * in, 0);
                    jaw = stage == 1 ? 1 : 0.4 * in;
                    snap = stage == 1 && t < 5 ? 4.2 : 1.6;
                }
            }
            case "orb", "watch" -> {                               // leans over the floor with something round and white between its points; then watches it go
                boolean makes = stage == 0 && move.equals("orb"), shut = side < 0;
                want = way.scale(makes ? mix(1.6, 0.2, in) : 1.6 + (stage == 1 && t < 6 ? 1.6 : 0)).add(0, 3.7 + up, 0);
                look = prey.add(0, 1.2, 0);
                jaw = makes ? shut ? -0.05 + 0.04 * Math.sin(t * 1.9) * p : mix(0.45, 0.72, in) : stage == 1 && move.equals("orb") && t < 6 ? 0.95 : 0.35;
                lit = makes && t > n - 17 ? 1 : 0;
                wink = makes ? 1 : 0;
                snap = stage == 1 && t < 6 ? 2.6 : 1.3;
                tilt *= 0.3;
            }
            case "bat" -> {                                        // it has seen that before: shuts its jaws, and off the flat of them it goes
                double a = stage == 0 ? -62 * in : stage == 1 ? mix(-62, 64, Gait.ease(t / 4)) : 64 * (1 - in);
                want = way.scale(2.4 + (stage == 1 ? 1.4 : 0)).add(left.scale(Math.sin(Math.toRadians(a)) * 3 * side)).add(0, 3.4 + up, 0);
                look = want.add(way.scale(7 * Math.cos(Math.toRadians(a)))).add(left.scale(Math.sin(Math.toRadians(a)) * 9 * side)).add(0, 0.3, 0);
                jaw = -0.05;
                snap = 3.8;
                wink = stage == 0 ? 1 : 0;
                tilt = side * a * 0.9;
            }
            case "daze" -> {                                       // it has gone off in its own mouth: over, and flat on the floor, with everything hanging open
                double k = stage == 2 ? 1 - in : 0;
                if (stage == 0) {
                    want = way.scale(-1.5).add(0, 6.4, 0);
                    look = v(0, 24, 0).subtract(way.scale(6));
                    snap = 2.6;
                } else {
                    want = way.scale(mix(6, 2, k)).add(left.scale(1.2 * side)).add(0, mix(0.95, 4.4, k), 0);
                    look = want.add(way.scale(5)).add(left.scale(2.5 * side + 0.8 * Math.sin(age * 0.09))).add(0, 0.1, 0);
                    snap = stage == 1 ? 2.2 : 1;
                }
                jaw = 0.7 + 0.1 * Math.sin(age * 0.2);
                limp = 1 - k;
                tilt = 24 * side * (1 - k);
            }
            case "death" -> {
                want = stage == 0 ? v(3 * Math.sin(t * 0.35), 5.4 + Math.sin(t * 0.5), 3 * Math.cos(t * 0.29)) : way.scale(6).add(left.scale(2 * side)).add(0, 0.9 - Math.max(0, t - 24) * 0.05, 0);
                look = stage == 0 ? want.add(4 * Math.sin(t * 0.7), 6, 4 * Math.cos(t * 0.6)) : want.add(way.scale(5)).add(0, -0.2, 0);
                jaw = stage == 0 ? 0.6 + 0.4 * Math.sin(t * 0.8) : 0.85;
                lit = stage == 0 && (int) (t / 6) % 2 == 0 ? 1 : 0;
                limp = stage == 0 ? 0.3 : 1;
                snap = stage == 0 ? 2 : 1.4;
                tilt = 30 * side;
            }
            default -> {
            }
        }
    }

    public void tick(Vec3 c) {
        boolean fresh = now.spine[0] == null;
        if (!fresh) before.between(now, now, 0);
        if (fresh) headAt = want;
        else if (was != null && headAt.y > -1.6) headAt = headAt.add(was.subtract(c));          // another hole: what is out of the ground stays where it is
        was = c;
        boolean flying = dived >= 0 && dived < GONE || flown >= 0;
        if (flying) falling = 1;
        else if (falling >= 1 && now.limp + limp > 0 && !fresh) {
            fell = now.spine.clone();
            falling = 0.999;
        } else if (falling >= 1) falling = 0;
        if (dived < 0) stood = null;
        if (dived >= 0) {
            if (stood == null) {
                stood = new Vec3[BONES + 1];
                for (int i = 0; i <= BONES; i++) stood[i] = now.spine[i] == null ? v(0, -i * STEP, 0) : now.spine[i].subtract(c);
            }
            double l = dives(), p = dived / DIVES, far = p < 1 ? l * (0.35 * p + 0.65 * p * p) : l * (1 + 1.65 * (p - 1));
            headV = Vec3.ZERO;
            for (int i = 0; i <= BONES; i++) now.spine[i] = c.add(dive(far - i * STEP));
            headAt = now.spine[0].subtract(c);
            bow = Vec3.ZERO;
            now.way = norm(now.way.lerp(norm(headAt.subtract(now.spine[1].subtract(c)), now.way), 0.6), now.way);
        } else if (flown >= 0) {
            headV = Vec3.ZERO;
            slide += 0.24;
            for (int i = 0; i <= BONES; i++) now.spine[i] = c.add(wound(flown - i * STEP, i));
            headAt = now.spine[0].subtract(c);
            bow = Vec3.ZERO;
            now.way = norm(headAt.subtract(now.spine[1].subtract(c)), now.way);
        } else {
            if (headAt.y < -1.6) headAt = v(0, Math.max(-6, headAt.y), 0);
            headV = headV.scale(Mth.clamp(0.8 - 0.1 * snap, 0.35, 0.8)).add(want.subtract(headAt).scale(0.075 * snap));
            double most = 0.75 * snap + 0.2;
            if (headV.length() > most) headV = headV.normalize().scale(most);
            headAt = headAt.add(headV);
            slide += 0.55 + 0.25 * headV.length();
            bow = bow.lerp(headV.multiply(-3.4, -0.8, -3.4), 0.34);
            double least = under(headAt) + 0.9;                    // over the slope, not into it
            if (headAt.y > 0 && headAt.horizontalDistance() > 1.4 && headAt.y < least) headAt = v(headAt.x, mix(headAt.y, least, 0.6), headAt.z);
            Vec3 w = norm(look.subtract(headAt), v(0, 1, 0));
            now.way = fresh ? w : norm(now.way.lerp(w, Math.min(0.85, 0.16 * snap)), w);
            lie(c);
            if (fell != null) {
                falling -= 0.11;
                double k = Gait.ease(Mth.clamp(falling, 0, 1));
                for (int i = 0; i <= BONES; i++) now.spine[i] = now.spine[i].lerp(fell[i], k);
                if (falling <= 0) fell = null;
            }
        }
        Vec3 u = Pieces.square(now.way, fresh ? v(0, 1, 0.01) : now.up.lerp(v(0, 1, 0), 0.25)), l = u.cross(now.way);
        double a = Math.toRadians(tilt) * 0.25;
        now.up = Pieces.square(now.way, u.scale(Math.cos(a)).add(l.scale(Math.sin(a))));
        now.jaw = fresh ? jaw : Mth.lerp(Math.min(0.8, 0.28 * snap), now.jaw, jaw);
        now.lit = fresh ? lit : now.lit + Mth.clamp(lit - now.lit, -0.05, 0.11);
        now.limp = fresh ? limp : Mth.lerp(0.2, now.limp, limp);
        now.wink = fresh ? wink : now.wink + Mth.clamp(wink - now.wink, -0.2, 0.5);
        now.beat += 0.34 + 0.75 * now.lit;
        if (fresh) before.between(now, now, 0);
    }

    /** The way through the air, and the turns it winds round that. */
    private Vec3 wound(double far, int i) {
        Vec3 at = along(to, far);
        double much = wind * Math.sin(Math.PI * Mth.clamp(far / length(to), 0, 1));
        if (Math.abs(much) < 0.01) return at;
        Vec3 d = norm(along(to, far + 0.5).subtract(at), v(0, 1, 0)), u = Pieces.square(d, v(0, 1, 0.01)), l = u.cross(d);
        double a = far * 0.42 * Math.signum(wind);
        return at.add(u.scale(Math.cos(a) * Math.abs(much))).add(l.scale(Math.sin(a) * Math.abs(much)));
    }

    /** Straight up out of the hole, over, and into the back of the head; what is not needed for that stays below. */
    private void lie(Vec3 c) {
        double far = headAt.length(), out = Mth.clamp((headAt.y - 0.3) / 1.5, 0, 1);
        Vec3 a = v(0, Math.min(-1.2, headAt.y - 3), 0), b = v(0, mix(headAt.y - 1.5, Math.min(Mth.clamp(far * 0.42, 1, 4), headAt.y + 2), out), 0).add(bow.multiply(0.8, 0, 0.8));
        if (arm > 0) b = b.lerp(v(headAt.x * 1.05, 0.9, headAt.z * 1.05), arm);
        Vec3 d = headAt.subtract(now.way.scale(Mth.clamp(far * 0.42, 1, 3.6))).add(bow.scale(0.75)), across = norm(v(headAt.z, 0, -headAt.x), v(1, 0, 0));
        Vec3[] line = new Vec3[33];
        for (int i = 0; i <= 32; i++) {
            double r = i / 32.0, q = 1 - r;
            Vec3 at = a.scale(r * r * r).add(b.scale(3 * r * r * q)).add(d.scale(3 * r * q * q)).add(headAt.scale(q * q * q));
            if (wave > 0.01) at = at.add(across.scale(wave * Math.sin(r * 9 + slide) * Math.sin(Math.PI * Math.min(1, r * 1.15))));
            double off = Mth.clamp((at.horizontalDistance() - 0.7) / 1.1, 0, 1);
            line[i] = off > 0 && headAt.y > 0 ? v(at.x, Math.max(at.y, mix(at.y, 0.85 + under(at), off)), at.z) : at;          // it lies on the floor, not in it
        }
        int k = 0;
        Vec3 at = line[0];
        now.spine[0] = c.add(at);
        for (int i = 1; i <= BONES; i++) {
            double left = STEP;
            while (left > 0) {
                if (k >= 32) {
                    at = at.add(0, -left, 0);
                    break;
                }
                double l = line[k + 1].distanceTo(at);
                if (l <= left) {
                    left -= l;
                    at = line[++k];
                } else {
                    at = at.lerp(line[k + 1], left / l);
                    left = 0;
                }
            }
            now.spine[i] = c.add(at);
        }
    }

    // ------------------------------------------------------------------ what it is put together from

    /** A colour out of the rainbow: how far round, how full, how bright, all 0 to 1; as the name of a tint. */
    public static String hue(double h, double full, double bright) {
        h = (h - Math.floor(h)) * 6;
        int i = (int) h;
        double f = h - i, p = bright * (1 - full), q = bright * (1 - full * f), t = bright * (1 - full * (1 - f));
        double r = i == 0 || i == 5 ? bright : i == 1 ? q : i == 4 ? t : p, g = i == 0 ? t : i == 1 || i == 2 ? bright : i == 3 ? q : p, b = i < 2 ? p : i == 2 ? t : i == 3 || i == 4 ? bright : q;
        return ";" + ((int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255));
    }

    /** How far the colour has got to at this piece, counted from the head: it starts there and runs down. */
    private static double reach(Frame f, double i) {
        return Mth.clamp(f.lit * (BONES + 5) - Math.max(0, i) - 0.5, 0, 1);
    }

    /** Pearl. It is its lights that say what it is about to do; the hide only takes a breath of their colour. */
    private static String hide(Frame f, double i, double age) {
        double l = reach(f, i);
        return hue(0.68 + 0.13 * Math.sin(i * 0.5 + age * 0.021), (0.12 + 0.05 * l) * (1 - 0.4 * f.limp), 1 - 0.05 * l - 0.15 * f.limp);
    }

    /**
     * How bright a light of it is. They burn white, always; a little stronger before it does something, and dull while it lies there. Only
     * before the little moon does every colour there is run down them from the head.
     */
    private static double lamp(Frame f, double i) {
        double l = reach(f, i), beat = 0.5 + 0.5 * Math.sin(f.beat - i * 0.55);
        return Mth.lerp(l, 0.62 + 0.38 * f.wink, 0.45 + 0.55 * beat * beat) * (1 - 0.6 * f.limp);
    }

    private static String light(Frame f, double i) {
        double on = reach(f, i);
        return hue(i * 0.11 - f.beat * 0.07, 0.75 * on, 1 - 0.35 * f.limp);
    }

    private static double gleam(Frame f, double i) {
        return 0.05 + 0.05 * reach(f, i);
    }

    public static void place(Frame f, double age, Pieces.Sink out) {
        double k = SIZE;
        Vec3 w = f.way, u = f.up, l = u.cross(w).normalize(), h = f.head(), side = l, along = w.scale(-1);
        for (int i = 0; i < BONES; i++) {
            Vec3 a = f.spine[i], d = f.spine[i + 1].subtract(a);
            double far = d.length();
            if (far < 0.01) continue;
            d = d.scale(1 / far);
            side = Pieces.carry(side, along, d);                    // turned with the body, link by link: it never changes sides
            along = d;
            side = side.subtract(d.scale(side.dot(d)));
            side = side.lengthSqr() < 1.0E-4 ? Pieces.square(d, l) : side.normalize();
            Vec3 top = side.cross(d).normalize();
            // thin behind the head, stout in the middle, and drawn out to nothing; and it breathes, all the way down
            double wide = k * (0.8 + 0.28 * Math.sin(Math.PI * Math.min(1, (i + 0.6) / 7.0))) * Math.min(1, (BONES - i - 0.45) / 5.0) * (1 + 0.03 * Math.sin(age * 0.11 - i * 0.9)), run = far / STEP * k;
            out.piece("seg" + hide(f, i, age), a, d, top, wide, run, gleam(f, i));
            out.piece("seg_back" + hide(f, i + 1.6, age), a, d, top, wide, run, gleam(f, i));
            if (i < BONES - 2) for (int s = -1; s <= 1; s += 2) {
                double on = lamp(f, i), big = k * (0.8 + 0.42 * on);
                out.piece("spot" + light(f, i), a.add(d.scale(far * 0.5)).add(side.scale(s * 11.2 / 16 * wide)), side.scale(s), top, big, k, 0.3 + 0.7 * on);
                Vec3 up = side.scale(s * 0.62).add(top.scale(0.78)), at = a.add(d.scale(far * 0.5)).add(side.scale(s * 8.6 / 16 * wide)).add(top.scale(8.8 / 16 * wide));       // and on its shoulders, so that they are seen from in front too
                out.piece("spot" + light(f, i), at, up, Pieces.square(up, d), big * 0.92, k, 0.3 + 0.7 * on);
            }
        }
        head(f, age, w, u, l, h, k, out);
    }

    private static void head(Frame f, double age, Vec3 w, Vec3 u, Vec3 l, Vec3 h, double k, Pieces.Sink out) {
        double px = k / 16, open = f.jaw, g = gleam(f, -1);
        out.piece("head" + hide(f, -1.6, age), h, w, u, k, k, g);
        out.piece("head_back" + hide(f, -0.6, age), h, w, u, k, k, g);
        out.piece("mouth", h, w, u, k, k, 0.3);
        double drop = Math.toRadians(12 + 24 * Math.max(0, open) + 14 * f.limp + 3 * Math.sin(age * 0.21));
        Vec3 lip = w.scale(Math.cos(drop)).subtract(u.scale(Math.sin(drop)));
        out.piece("lip", h.add(w.scale(7 * px)).subtract(u.scale(4 * px)), lip, u.scale(Math.cos(drop)).add(w.scale(Math.sin(drop))), k, k, 0.3);
        for (int s = -1; s <= 1; s += 2) {
            String n = s > 0 ? "_l" : "_r";
            for (int j = 0; j < 2; j++) {
                double on = lamp(f, -1 - j * 0.6);
                out.piece("spot" + light(f, -1 - j * 0.6), h.add(l.scale(s * 18.2 * px)).add(u.scale(1 * px)).add(w.scale((4 - j * 7) * px)), l.scale(s), u, k * (0.65 + 0.55 * on), k, 0.3 + 0.7 * on);
            }
            for (int j = 0; j < 2; j++) {                          // along its brow, towards whoever it faces
                double on = lamp(f, -2 - j * 0.6);
                out.piece("spot" + light(f, -2 - j * 0.6), h.add(l.scale(s * (5.5 + j * 7.5) * px)).add(u.scale(5 * px)).add(w.scale(12 * px)), w.scale(0.8).add(u.scale(0.6)), u, k * (0.6 + 0.35 * on), k * 0.8, 0.3 + 0.7 * on);
            }
            // a saw: hinge, three more joints, a point. One lies a little over the other
            double a = Math.toRadians(4 + 50 * (open + 0.03 * Math.sin(age * 0.23 + s) * (1 + f.limp)));
            Vec3 at = h.add(l.scale(s * 13 * px)).add(u.scale(1.6 * s * px)).add(w.scale(11 * px)), way = w;
            for (int j = 0; j < 4; j++) {
                a -= Math.toRadians(TURN[j] + (j > 0 ? 3 * Math.max(0, 0.4 - open) : 0));
                way = w.scale(Math.cos(a)).add(l.scale(s * Math.sin(a)));
                out.piece("blade" + j + n, at, way, u, k, k, 0.3);
                out.piece("edge" + j + n, at, way, u, k, k, 0.35 + 0.65 * Math.max(f.wink, f.lit * (0.5 + 0.5 * Math.sin(f.beat + j))));
                at = at.add(way.scale(LONG[j] * px));
            }
            a -= Math.toRadians(12);
            way = w.scale(Math.cos(a)).add(l.scale(s * Math.sin(a)));
            out.piece("point" + n, at, way, u, k, k, 0.3);
            // two little arms that push things in
            double b = Math.toRadians(16 + 26 * Math.max(0, open) + 8 * Math.sin(age * 0.31 + s * 1.4));
            Vec3 pw = w.scale(Math.cos(b) * 0.93).add(l.scale(s * Math.sin(b))).subtract(u.scale(0.37)).normalize(), pa = h.add(l.scale(s * 5 * px)).add(w.scale(13 * px)).subtract(u.scale(4 * px));
            for (int j = 0; j < 3; j++) {
                out.piece(j == 0 ? "palp_a" : j == 1 ? "palp_b" : "palp_c", pa, pw, Pieces.square(pw, u), k, k, 0.3);
                pa = pa.add(pw.scale((j == 0 ? 8.5 : 7) * px));
                b -= Math.toRadians(j == 0 ? 52 : 22);
                pw = w.scale(Math.cos(b) * 0.95).add(l.scale(s * Math.sin(b))).subtract(u.scale(0.3)).normalize();
            }
        }
        for (int i = 0; i < 5; i++) {                               // what it feels with
            double fan = Math.toRadians((i - 2) * 21), rise = Math.toRadians(40 - Math.abs(i - 2) * 7 - 46 * f.limp + 6 * Math.sin(age * 0.13 + i * 1.3));
            Vec3 at = h.add(l.scale((i - 2) * 6 * px)).add(u.scale(8.5 * px)).add(w.scale(7 * px));
            for (int j = 0; j < 3; j++) {
                Vec3 way = w.scale(Math.cos(rise) * Math.cos(fan)).add(l.scale(Math.cos(rise) * Math.sin(fan))).add(u.scale(Math.sin(rise)));
                out.piece(j == 0 ? "feeler_a" + hide(f, -1, age) : j == 1 ? "feeler_b" : "feeler_c", at, way, Pieces.square(way, u), k, k, j == 0 ? g : 0.3);
                at = at.add(way.scale(7 * px));
                rise -= Math.toRadians(15 + 6 * Math.sin(age * 0.11 + i + j));
            }
        }
    }
}
