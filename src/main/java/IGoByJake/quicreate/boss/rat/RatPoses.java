package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.body.Gait;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Turns the move under way into what the {@link Gait} should do with the body. The same on both sides. */
public final class RatPoses {
    /** Ticks into a rake at which each cut lands. */
    public static final int CUT_ONE = 5, CUT_TWO = 16, RAKE = 27;
    /** The zigzag: when each of its three jumps begins and ends. On his feet between them, for as long as one needs to see it. */
    public static final int[] ZIG = {0, 8, 12, 20, 27, 36};
    /** When his teeth come down. */
    public static final int CHOMP = 5;
    /** His two leaps, and how long he is in the air for each. */
    public static final int POUNCE = 0, FLOP = 1;
    public static final int[] FLIES = {12, 21};

    private RatPoses() {
    }

    public static void cue(Gait gait, String move, int stage, double t, double n, boolean asleep, boolean friend, int side, double age) {
        Gait.Cues c = gait.cues;
        c.rest();
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        if (asleep) {
            lie(c, 1, age);
            return;
        }
        if (friend && move.isEmpty()) {                          // sat back on his haunches, whiskers going
            c.fore = 1.06 + 0.015 * Math.sin(age * 0.1);
            c.hind = 0.72;
            c.head = new Vec3(Math.sin(age * 0.03) * 0.12, 0.35, 0.8);
            c.nod = 4 + 5 * Math.sin(age * 0.05);
            c.tilt = 9 * Math.sin(age * 0.021);
            c.jaw = 0.05;
            c.lash = Math.sin(age * 0.04) * 0.8;
            return;
        }
        // prowling: head low, shoulders rolling
        c.head = new Vec3(Math.sin(age * 0.07) * 0.06, 0.02 + Math.sin(age * 0.09) * 0.05, 1.05);
        c.fore = 0.95;
        c.lash = Math.sin(age * 0.11) * 0.5;
        switch (move) {
            case "wake" -> {
                if (stage == 0) lie(c, 1 - Gait.ease(p), age);
                else shriek(c, stage == 1 ? 1 : 1 - Gait.ease(p), age);
            }
            case "shed" -> shriek(c, in, age);
            case "leap" -> {
                if (side == FLOP) flop(c, stage, t, p, in, age);
                else if (stage == 0) {                             // like a cat before it goes: flat, chin on the floor, and then the hind end cannot wait
                    double low = Gait.ease(t / 8), wriggle = Gait.ease((t - 8) / 5);
                    crouch(c, 1.35 * low);
                    c.hind = 1 - 0.1 * low + 0.07 * Math.abs(Math.sin(t * 1.5)) * wriggle;
                    c.swing = Math.sin(t * 1.5) * 26 * wriggle;
                    c.roll = Math.sin(t * 1.5 + 0.6) * 9 * wriggle;
                    c.lash = Math.sin(t * 1.5 + 1) * 4.5 * wriggle;
                    c.tilt = Math.sin(t * 0.7) * 10 * low;
                    c.head = new Vec3(0, -0.45 * low, 1.1);
                    double off = Gait.ease((t - n + 4) / 4);       // the last moment: chest up, all of him on his hind legs
                    c.pitch = 20 * off;
                    c.arch = 0.3 * low - 0.35 * off;
                    c.head = c.head.add(0, 0.4 * off, 0.1 * off);
                    if (off > 0) c.snap = 2;
                } else if (stage == 1) {
                    double q = t / FLIES[POUNCE];
                    c.air = true;
                    jumps(c, q, 40);
                    c.lash = 4 * Math.sin(q * 6);
                    c.head = new Vec3(0, Mth.lerp(q, 0.4, -0.15), 1.25);
                    c.nod = 22 - 62 * q;
                    c.jaw = 1;
                    c.snap = 2;
                } else {                                           // lands on his hands, and his hind end comes round past him
                    double skid = 1 - Gait.ease(p);
                    double over = Math.sin(Math.PI * Math.min(1, p * 2.6));                             // his hind end is still in the air when his hands are down
                    crouch(c, 0.95 * skid);
                    c.fore = 1 - 0.5 * skid;
                    c.pitch = -24 * over;
                    c.arch = 0.4 * over;
                    c.swing = 42 * Math.sin(Math.min(1, p * 2.2) * Math.PI) ;
                    c.glance = -30 * skid;
                    c.tilt = 14 * Math.sin(t * 1.3) * skid;
                    c.jaw = 0.7 * skid;
                    c.lash = -5 * skid;
                    c.snap = 1.7;
                }
            }
            case "rake" -> rake(c, stage, t, in);
            case "chomp" -> {                                      // right up on his hind feet, everything open, and then all of him behind two teeth
                if (stage == 0) {
                    double up = Gait.ease(t / 9), draws = Gait.ease((t - n + 5) / 5);
                    c.rear = 0.98 * up;
                    c.hind = 1 + 0.1 * up;
                    c.head = new Vec3(0.12 * Math.sin(t * 0.8) * up, 0.55 * up, 0.7 - 0.45 * draws);
                    c.nod = 30 * up + 16 * draws;
                    c.jaw = 0.35 * up + 1.0 * draws;
                    c.tilt = 9 * Math.sin(t * 0.8) * up;
                    arms(c, up, 0, 0.12 * Math.sin(t * 1.4) + 0.0 * draws);
                    c.lash = 5 * Math.sin(t * 0.9) * up;
                    c.snap = 1.7;
                } else {
                    double down = stage == 1 ? Gait.ease(t / CHOMP) : 1, tugs = stage == 1 && t > CHOMP + 1 || stage == 2 && p < 0.55 ? 1 : 0;       // and there his teeth are, in the floor
                    c.rear = stage == 1 ? 0.98 * (1 - down) : 0;
                    c.fore = 1 - 0.55 * down * (stage == 2 ? in : 1);
                    c.hind = 1 + 0.12 * down * (stage == 2 ? in : 1);
                    c.head = new Vec3(0.14 * Math.sin(t * 2.3) * tugs, Mth.lerp(down, 0.55, -0.95) * (stage == 2 ? in : 1), 1.15);
                    c.nod = Mth.lerp(down, 46, -58) * (stage == 2 ? in : 1);
                    c.jaw = stage == 1 && t < CHOMP - 1 ? 1.35 : 0.02;
                    if (stage == 1) arms(c, 1 - Gait.ease((t - 2) / 3), down, 0);
                    c.tilt = 20 * Math.sin(t * 2.3) * tugs;
                    c.swing = -16 * Math.sin(t * 2.3) * tugs;
                    c.lash = 6 * Math.sin(t * 1.6);
                    c.snap = stage == 1 ? 3 : 1.6;
                }
            }
            case "furrow" -> {
                if (stage == 0) {
                    c.head = new Vec3(0, 0.95 * in, 0.75);
                    c.nod = 42 * in;
                    c.fore = 1 + 0.18 * in;
                    c.hind = 1 - 0.16 * in;
                } else {
                    c.head = new Vec3(0, -0.8 * in, 1.0);
                    c.nod = -44 * in;
                    c.fore = 1 - 0.34 * in;
                    c.snap = t < 6 && stage == 1 ? 2.6 : 1;
                }
                c.jaw = 0.8 * in;
            }
            case "scream" -> {
                if (stage == 0) {                                  // fills himself up with it
                    c.head = new Vec3(0, 0.35 * in, 0.75);
                    c.nod = 18 * in;
                    c.fore = 1 + 0.14 * in;
                    c.hind = 1 - 0.14 * in;
                    c.tilt = Math.sin(age * 2.4) * 4 * in;
                    c.jaw = 0.2 * in;
                } else if (stage == 1) {
                    c.head = new Vec3(0, 0, 1.2);
                    c.jaw = 1.1;
                    c.fore = 0.9;
                    c.snap = 2.4;
                } else pant(c, in, age);
            }
            case "lash" -> lash(c, stage, t, in, side);
            case "sniff" -> {
                double nose = stage == 0 ? Gait.ease(t / 12) : 0.25;
                c.fore = stage == 0 ? 1 + 0.3 * Gait.ease((t - 6) / 12) * (1 - Gait.ease((t - 34) / 10)) : 1;
                c.head = new Vec3(0, 0.45 * nose, 0.95);
                c.nod = (24 + 9 * Math.sin(age * 1.1)) * nose;
                c.tilt = 12 * Math.sin(age * 0.12) * nose;
                c.jaw = 0.04;
                c.lash = Math.sin(age * 0.06);
            }
            case "eat" -> {
                c.fore = 1 - 0.18 * in;
                c.hind = 1 - 0.3 * in;
                c.head = new Vec3(Math.sin(age * 0.2) * 0.06, (-0.6 + 0.16 * Math.abs(Math.sin(age * 0.5))) * in, 1.0);
                c.nod = -34 * in;
                c.jaw = stage == 1 ? 0.15 + 0.35 * Math.abs(Math.sin(age * 0.5)) : 0.05;
                c.lash = Math.sin(age * 0.15) * 1.5 * in;
            }
            case "zigzag" -> zigzag(c, stage, t, p, in, side);
            case "cuff" -> {                                      // the whole front goes round, one paw out
                double turn = (stage == 0 ? -80 * in : stage == 1 ? -80 + 165 * Gait.ease(t / 4) : 85 * in) * side;
                c.glance = turn;
                c.tilt = -turn * 0.4;
                c.fore = stage == 1 ? 0.9 : 1 + 0.22 * in;
                c.head = new Vec3(-turn / 80 * 0.4, -0.1, 1.05);
                c.jaw = 0.8 * in;
                arms(c, 0, 0, 0);
                c.paw[side > 0 ? 0 : 1] = stage == 2 ? 0 : in;
                c.rear = stage == 0 ? 0.55 * Gait.ease(t / 4) : stage == 1 ? 0.55 * (1 - Gait.ease(t / 3)) : 0;
                c.swing = stage == 0 ? 30 * in * side : 0;
                c.lash = -turn / 12;
                c.snap = 2.3;
            }
            case "dazed" -> {                                      // sits down on it, and his head goes round
                double w = Math.sin(age * 0.17) * in;
                c.fore = 1 - 0.14 * in;
                c.hind = 1 - 0.52 * in;
                c.roll = 7 * w;
                c.head = new Vec3(0.28 * w, 0.12 * Math.cos(age * 0.17) * in, 0.95);
                c.tilt = 22 * w;
                c.nod = -14 * in + 8 * Math.cos(age * 0.17) * in;
                c.jaw = 0.4 * in;
                c.lash = w;
            }
            case "death" -> {
                double d = stage == 0 ? 0 : stage == 1 ? Gait.ease(p) : 1;
                if (stage == 0) shriek(c, 0.7 * in, age);
                c.fore = 1 - 0.76 * d;
                c.hind = 1 - 0.8 * Math.min(1, d * 1.5);
                if (stage > 0) {
                    c.head = new Vec3(0, -0.75 * d, 1.0);
                    c.nod = -8 * d;
                    c.tilt = 24 * d;
                }
            }
            default -> {
            }
        }
        elbows(c);
    }

    /** Low down there is no room for his arms under him: the lower his shoulders, the wider his hands stand and the further out his elbows go. */
    private static void elbows(Gait.Cues c) {
        if (c.curl > 0) return;
        double sag = c.air ? 0.65 : Mth.clamp((1 - c.fore) / 0.4 + Math.max(0, -c.pitch) / 40, 0, 1);
        c.wide = Math.max(c.wide, 1 + 0.8 * sag);
        for (int h = 0; h < 2; h++) if (c.elbow[h] == null) c.elbow[h] = v(0.45 + 0.85 * sag, 0.4 * sag, -0.8);
    }

    /** Both arms up and out wide, palms to the front, fingers up: this far up (0 to 1), this much of it thrown forward and down. */
    private static void arms(Gait.Cues c, double up, double over, double shake) {
        c.level = true;
        for (int h = 0; h < 2; h++) {
            c.paw[h] = up;
            c.reach[h] = v(1.55, 0.35 + shake * (h == 0 ? 1 : -1), 0.75).lerp(v(0.95, -0.9, 1.5), over);
            c.elbow[h] = v(1, -0.35, -0.3);
            c.point[h] = v(0.35, 0.85, 0.35).lerp(v(0.1, -0.5, 1), over);
            c.palm[h] = v(-0.1, -0.2, 1).lerp(v(0, -1, -0.4), over);
        }
    }

    /** Where the tail is in a lash, so many ticks after it lets go: degrees round from straight behind him, from one side to the other. */
    public static double tailAt(double t) {
        return -115 + 235 * Gait.ease(t / 8);
    }

    /** Coils up to one side, looks back at you over his shoulder, and all of his hind end goes across with the tail after it. */
    private static void lash(Gait.Cues c, int stage, double t, double in, int side) {
        double back = stage == 0 ? Gait.ease(t / 10) : 0, go = stage == 1 ? Mth.clamp(t / 8, 0, 1) : stage == 2 ? 1 : 0;
        double a = stage == 0 ? -back : stage == 1 ? -1 + 2 * Gait.ease(t / 8) : in;
        c.snap = stage == 1 ? 2.6 : 1.5;
        c.jaw = 0.35 * in;
        c.swing = 52 * a * side;
        c.fore = 1 - 0.16 * in;
        c.hind = 1 + (stage == 1 ? 0.14 * Math.sin(Math.PI * go) : -0.2 * in);
        c.roll = -10 * a * side * in;
        c.glance = -70 * a * side;
        c.tilt = 10 * a * side;
        c.taut = stage == 2 ? Gait.ease(in * 1.5) : in;
        c.sweep = (stage == 0 ? tailAt(0) * back : stage == 1 ? tailAt(t) : tailAt(8)) * side;
        c.hoist = stage == 0 ? 14 * back : -9 + 6 * go;
        c.head = v(0, 0.1, 0.95);
    }

    /** Up on his hind feet with his arms out, a moment to enjoy it, and then all of his weight; and then there is getting up again. */
    private static void flop(Gait.Cues c, int stage, double t, double p, double in, double age) {
        if (stage == 0) {
            double up = Gait.ease((t - 3) / 10), sink = Gait.ease((t - 18) / 5);
            c.rear = 0.95 * up * (1 - 0.35 * sink);
            c.hind = 1 - 0.3 * sink;
            c.head = new Vec3(Math.sin(t * 0.5) * 0.15 * up, 0.5 * up, 0.8);
            c.nod = 34 * up;
            c.tilt = 12 * Math.sin(t * 0.5) * up;
            c.jaw = 0.5 * up;
            arms(c, up, 0, 0.16 * Math.sin(t * 0.9));
            c.lash = 2.5 * Math.sin(t * 0.6);
            c.pitch = 12 * sink;
            c.arch = 0.35 * sink;
            c.snap = 1.5;
        } else if (stage == 1) {
            double q = t / FLIES[FLOP];
            c.air = true;
            c.stretch = c.heels = q < 0.75 ? 1.5 : 1.7;             // everything out to all sides, all the way down
            c.pitch = q < 0.45 ? 46 * (1 - Gait.ease(q / 0.45)) - 6 : -6 - 8 * Gait.ease((q - 0.45) / 0.3) + 14 * Gait.ease((q - 0.8) / 0.2);      // flat as a board by the time he comes down
            c.arch = -0.4 * Gait.ease(q / 0.4);
            c.roll = 9 * Math.sin(t * 0.8);
            c.level = true;
            for (int h = 0; h < 2; h++) {
                c.paw[h] = 1;
                c.reach[h] = v(1.75, 0.1, 0.55);
                c.elbow[h] = v(1, 0.2, -0.4);
                c.point[h] = v(1, 0.1, 0.45);
                c.palm[h] = v(0, -1, 0.1);
            }
            c.head = new Vec3(0, 0.45 - 0.5 * q, 1.1);
            c.nod = 30 - 50 * q;
            c.jaw = 1.1;
            c.lash = 5 * Math.sin(t * 0.7);
            c.snap = 1.6;
        } else {
            double flat = 1 - Gait.ease((t - 8) / 6), shakes = Mth.clamp((t - 12) / 3, 0, 1) * (1 - Mth.clamp((t - 17) / 3, 0, 1));
            c.fore = 1 - 0.72 * flat;
            c.hind = 1 - 0.74 * flat;
            c.head = new Vec3(0, -0.55 * flat, 1.15);
            c.nod = -10 * flat;
            c.roll = 15 * Math.sin(age * 1.5) * shakes;             // like a wet dog
            c.tilt = 30 * Math.sin(age * 1.5 + 1) * shakes;
            c.lash = 5 * Math.sin(age * 1.5 + 2) * shakes;
            c.jaw = 0.5 * flat;
            c.snap = 2.6;
        }
    }

    /** Where something is at t, given where it is at a few moments. */
    private static Vec3 way(double t, double[] when, Vec3... at) {
        if (t <= when[0]) return at[0];
        for (int i = 1; i < at.length; i++) if (t < when[i]) return at[i - 1].lerp(at[i], (t - when[i - 1]) / (when[i] - when[i - 1]));
        return at[at.length - 1];
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    /** One stroke of a hand, in ticks from the moment it lands: at rest, drawn back out wide, coming round, there, through, and at rest again. */
    private static final double[] STROKE = {-7, -3, -1, 0.5, 2.5, 7};

    /** Up on his hind legs, and a wide hook from outside, one hand and then the other: palm first, claws bent after it. */
    private static void rake(Gait.Cues c, int stage, double t, double in) {
        double up = stage == 0 ? Gait.ease((t - 2) / 10) : in, draws = Gait.ease((t - 7) / 6);
        c.level = true;
        for (int h = 0; h < 2; h++) {
            double s = stage == 1 ? t - (h == 0 ? CUT_ONE : CUT_TWO) : stage == 2 ? 20 : h == 0 ? -7 + 4 * draws : -20;
            c.paw[h] = up;
            c.reach[h] = way(s, STROKE, v(1.0, -0.55, 0.75), v(1.7, 0.35, 0.05), v(1.7, -0.25, 0.95), v(0.75, -0.85, 1.6), v(0.12, -1.05, 1.5), v(1.0, -0.55, 0.75));
            c.elbow[h] = v(0.9, stage == 1 && s > -8 && s < 1 ? 0.5 : -0.5, -0.5);
            c.point[h] = way(s, STROKE, v(0.1, -0.5, 1), v(0.55, 0.45, 0.8), v(0.35, 0.1, 1), v(-0.45, -0.1, 0.9), v(-0.9, -0.3, 0.45), v(0.1, -0.5, 1));
            c.palm[h] = way(s, STROKE, v(-0.1, -1, -0.4), v(-0.75, -0.35, 0.6), v(-1, -0.2, 0.3), v(-0.95, -0.25, -0.4), v(-0.45, -0.5, -0.8), v(-0.1, -1, -0.4));
        }
        // his weight goes with the hand that strikes: 1 = over his left, -1 = over the other
        double first = stage == 0 ? draws : stage == 1 ? 1 - 2 * Gait.ease((t - CUT_ONE + 3) / 5) : -1, second = stage == 1 ? Gait.ease((t - CUT_TWO + 3) / 5) : stage == 2 ? 1 : 0;
        double w = (first + 1.7 * second) * up, dip = stage == 1 ? Math.max(bump(t, CUT_ONE), bump(t, CUT_TWO)) : 0;
        c.rear = (0.62 - 0.1 * dip) * up;
        c.hind = 1 - 0.1 * up;
        c.head = v(0, 0.6 * up, Mth.lerp(up, 0.95, 0.5));
        c.nod = -14 * up;
        c.roll = -8 * w;
        c.swing = 10 * w;
        c.jaw = (0.15 + 0.6 * dip) * up;
        c.lash = -w * 4;
        c.snap = stage == 1 ? 2 : 1.4;
    }

    /** 0, up to 1 at this moment, and back. */
    private static double bump(double t, double at) {
        return Math.pow(Math.max(0, 1 - Math.abs(t - at) / 4), 0.7);
    }

    /**
     * One side, the other side, you: three long bounds, his nose half the way he goes. Between them he is down on all four for a moment, low and
     * with his elbows out, and one sees where he is and that there is another to come; the last is on you, both hands first.
     */
    private static void zigzag(Gait.Cues c, int stage, double t, double p, double in, int side) {
        double low = stage == 0 ? Gait.ease(t / 8) : stage == 2 ? 1 - Gait.ease((p - 0.3) / 0.7) : 1;
        c.swivel = stage == 1 ? 0.8 : 0.5;
        c.level = true;
        c.wide = 1 + 0.75 * low;
        c.elbow[0] = c.elbow[1] = v(1.3 * low, 0.35 * low, -0.7);     // low as he goes, there is no room for his elbows under him
        if (stage == 0) {                                          // down, weight over to the far side, tail going
            double off = Gait.ease((t - 11) / 3);
            c.fore = 1 - 0.25 * low;
            c.hind = 1 - 0.36 * low;
            c.head = v(0, -0.2 * low, 1.0);
            c.nod = 4 * low;
            c.roll = side * 10 * low;
            c.swing = side * 6 * Math.sin(t * 1.3) * low * (1 - off);
            c.lash = 2.5 * Math.sin(t * 1.3) * low;
            c.jaw = 0.15 * low;
            c.snap = 1.6;
            return;
        }
        if (stage == 2) {                                          // down on his hands, and then the rest of him
            double skid = 1 - Gait.ease((p - 0.25) / 0.75), after = Math.sin(Math.PI * Math.min(1, p * 2.4));
            c.fore = 1 - 0.34 * skid;
            c.hind = 1 - 0.25 * skid;
            c.pitch = -13 * after;
            c.arch = 0.22 * after;
            c.head = v(0, -0.1 * skid, 1.05);
            c.nod = -8 * skid;
            c.jaw = 0.5 * skid;
            c.snap = 1.8;
            return;
        }
        int k = t < ZIG[2] ? 0 : t < ZIG[4] ? 1 : 2;
        double q = (t - ZIG[k * 2]) / (ZIG[k * 2 + 1] - ZIG[k * 2]), way = k == 0 ? side : -side;      // + = to his left
        c.snap = 2.2;
        if (k < 2 && q > 1) {
            double s = (t - ZIG[k * 2 + 1]) / (ZIG[k * 2 + 2] - ZIG[k * 2 + 1]), sinks = Math.sin(Math.PI * Mth.clamp(s, 0, 1));
            c.fore = 0.82 - 0.12 * sinks;
            c.hind = 0.78 - 0.14 * sinks;
            c.arch = 0.1 * sinks;
            c.roll = -way * 12 * (1 - Gait.ease(s * 1.4)) + (k == 0 ? way * 10 * Gait.ease(s * 1.4 - 0.4) : 0);
            c.head = v(0, -0.15, 1.0);
            c.jaw = 0.2 + (k == 1 ? 0.5 * Gait.ease(s) : 0);
            c.lash = way * 3;
            return;
        }
        c.air = true;
        if (k < 2) {
            double hang = Math.sin(Math.PI * q);
            jumps(c, q, 18);
            c.arch = 0.3 * hang;
            c.roll = -way * 16 * hang;
            c.head = v(0, 0.1 + 0.15 * hang, 1.05);
            c.jaw = 0.25;
            c.lash = -way * 4 * hang;
            return;
        }
        double up = 1 - Gait.ease(q / 0.45), down = Gait.ease((q - 0.5) / 0.35);
        for (int h = 0; h < 2; h++) {
            c.paw[h] = Gait.ease(q / 0.25) * (1 - Gait.ease((q - 0.93) / 0.1));
            c.elbow[h] = v(0.9, -0.1, -0.4);
            c.reach[h] = v(0.8, -0.4, 1.0).lerp(v(1.15, 0.0, 1.35), Gait.ease(q / 0.5)).lerp(v(0.7, -0.75, 1.55), down);
            c.point[h] = v(0.15, 0.25, 1).lerp(v(0, -0.35, 1), down);
            c.palm[h] = v(0, -1, 0.25).lerp(v(0, -1, -0.35), down);
        }
        c.heels = 1.3 * up + 0.5 - 1.1 * down;
        c.pitch = 24 * up - 20 * down;
        c.arch = -0.1 * up + 0.2 * down;
        c.head = v(0, Mth.lerp(down, 0.45, 0.15), Mth.lerp(down, 1.0, 1.05));
        c.nod = Mth.lerp(down, 12, -16);
        c.jaw = Mth.lerp(down, 0.5, 1);
        c.lash = 2 * Math.sin(q * 6);
    }

    /**
     * A jump, q = 0 to 1 of it: nose up and hind legs long behind him, drawn together at the top, then nose down with his hands far out in front and
     * his feet already under him. How steep is up to how high it goes.
     */
    private static void jumps(Gait.Cues c, double q, double steep) {
        double up = 1 - Gait.ease(q / 0.5), down = Gait.ease((q - 0.45) / 0.45);
        c.pitch = steep * (up - 1.05 * down);
        c.stretch = 0.7 * up + 1.45 * down - 0.2;
        c.heels = 1.7 * up - 1.15 * down;
        c.arch = -0.15 * up + 0.5 * Math.sin(Math.PI * Mth.clamp((q - 0.2) / 0.8, 0, 1));
    }

    /** Asleep it is a heap: everyone tucked in, noses under tails. */
    private static void lie(Gait.Cues c, double in, double age) {
        double breath = Math.sin(age * 0.045) * 0.02;
        c.fore = 1 - (0.72 - breath) * in;
        c.hind = 1 - (0.74 - breath) * in;
        c.curl = in;
        c.glance = 88 * in;
        c.head = new Vec3(0.55 * in, -0.1 * in + 0.1, 1 - 0.35 * in);
        c.nod = -20 * in;
        c.jaw = 0;
        c.lash = 1.6 * in;
    }

    private static void shriek(Gait.Cues c, double in, double age) {
        c.head = new Vec3(0, 0.2 + 0.75 * in, 1 - 0.3 * in);
        c.nod = 58 * in;
        c.jaw = (0.75 + 0.1 * Math.sin(age * 1.7)) * in;
        c.fore = 1 + 0.12 * in;
        c.hind = 1 - 0.2 * in;
        c.tilt = Math.sin(age * 0.2) * 5 * in;
    }

    private static void crouch(Gait.Cues c, double in) {
        c.fore = 1 - 0.38 * in;
        c.hind = 1 - 0.24 * in;
        c.head = new Vec3(0, -0.15 * in, 1.05);
        c.jaw = 0.25 * in;
    }

    private static void pant(Gait.Cues c, double in, double age) {
        c.head = new Vec3(Math.sin(age * 0.13) * 0.12, -0.5 * in, 1.0);
        c.nod = -26 * in;
        c.jaw = (0.45 + 0.2 * Math.sin(age * 0.7)) * in;
        c.fore = 1 - 0.2 * in + 0.03 * Math.sin(age * 0.7);
    }
}
