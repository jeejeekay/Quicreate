package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.body.Gait;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Turns the move under way into what the {@link Gait} should do with the body. The same on both sides. */
public final class RatPoses {
    /** Ticks into a rake at which each cut lands. */
    public static final int CUT_ONE = 5, CUT_TWO = 15;
    /** The zigzag: when each of its three jumps begins and ends. On his feet between them, a blink the first time, a moment the second. */
    public static final int[] ZIG = {0, 7, 9, 16, 23, 32};
    /** When his teeth come down. */
    public static final int CHOMP = 5;
    /** His three leaps, how long he is in the air for each, and one bound of the last. */
    public static final int POUNCE = 0, FLOP = 1, BOUNDS = 2, HOP = 7;
    public static final int[] FLIES = {12, 21, 26};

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
                    double low = Gait.ease(t / 8), wriggle = Gait.ease((t - 8) / 5) * (side == POUNCE ? 1 : 0.4);
                    crouch(c, 1.35 * low);
                    c.hind = 1 - 0.1 * low + 0.07 * Math.abs(Math.sin(t * 1.5)) * wriggle;
                    c.swing = Math.sin(t * 1.5) * 26 * wriggle;
                    c.roll = Math.sin(t * 1.5 + 0.6) * 9 * wriggle;
                    c.lash = Math.sin(t * 1.5 + 1) * 4.5 * wriggle;
                    c.tilt = Math.sin(t * 0.7) * 10 * low;
                    c.head = new Vec3(0, -0.45 * low, 1.1);
                    if (side == BOUNDS) c.glance = 34 * Math.sin(t * 0.55) * low;      // this way? that way?
                    double off = Gait.ease((t - n + 4) / 4);       // the last moment: chest up, all of him on his hind legs
                    c.pitch = 20 * off;
                    c.arch = 0.3 * low - 0.35 * off;
                    c.head = c.head.add(0, 0.4 * off, 0.1 * off);
                    if (off > 0) c.snap = 2;
                } else if (stage == 1) {
                    boolean hops = side == BOUNDS && t < HOP * 2;
                    double q = hops ? t % HOP / HOP : side == BOUNDS ? (t - HOP * 2) / (FLIES[BOUNDS] - HOP * 2.0) : t / FLIES[POUNCE];
                    c.air = true;
                    jumps(c, q, hops ? 24 : 40);
                    c.lash = 4 * Math.sin(q * 6);
                    c.roll = hops ? (t < HOP ? 24 : -24) * Math.sin(q * Math.PI) : 0;
                    c.swing = hops ? c.roll : 0;
                    c.head = new Vec3(0, Mth.lerp(q, 0.4, -0.15), 1.25);
                    c.nod = 22 - 62 * q;
                    c.jaw = hops ? 0.4 : 1;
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
            case "rake" -> {                                       // with his hands: one hooks across from out wide, and then the other from the other side
                int hand = stage == 0 || t < CUT_ONE + 4 ? 0 : 1;
                double q = stage == 0 ? 0 : hand == 0 ? Gait.ease((t - 1) / (CUT_ONE + 1.0)) : Gait.ease((t - CUT_TWO + 4) / 6), up = stage == 0 ? Gait.ease(t / 12) : in, way = hand == 0 ? 1 : -1;
                c.rear = 0.42 * up * (stage == 1 ? 1 - 0.35 * q : 1);
                c.hind = 1 - 0.16 * up;
                c.paw[hand] = up;
                c.reach[hand] = new Vec3(Mth.lerp(q, 1.75, -0.75), Mth.lerp(q, 0.75, -1.05) + 0.35 * Math.sin(Math.PI * q), Mth.lerp(q, 0.35, 1.0) + 1.15 * Math.sin(Math.PI * q));
                c.paw[1 - hand] = 0.75 * up;
                c.reach[1 - hand] = hand == 0 ? new Vec3(0.7, -0.35, 0.8) : new Vec3(0.2, -0.9, 0.7);
                c.roll = way * (stage == 1 ? 16 - 34 * q : 16 * up);
                c.swing = -way * (stage == 1 ? 20 - 44 * q : 20 * up);
                c.glance = way * 12 * (1 - q) * up;                // his eyes stay on you
                c.head = new Vec3(0, 0.3, 0.75);
                c.nod = -8;
                c.jaw = 0.3 * in;
                c.lash = way * (6 * q - 3) * up;
                c.snap = stage == 1 ? 2.3 : 1.3;
            }
            case "chomp" -> {                                      // right up on his hind feet, everything open, and then all of him behind two teeth
                if (stage == 0) {
                    double up = Gait.ease(t / 9), draws = Gait.ease((t - n + 5) / 5);
                    c.rear = 0.98 * up;
                    c.hind = 1 + 0.1 * up;
                    c.head = new Vec3(0.12 * Math.sin(t * 0.8) * up, 0.55 * up, 0.7 - 0.45 * draws);
                    c.nod = 30 * up + 16 * draws;
                    c.jaw = 0.35 * up + 1.0 * draws;
                    c.tilt = 9 * Math.sin(t * 0.8) * up;
                    c.paw[0] = c.paw[1] = up;
                    for (int h = 0; h < 2; h++) c.reach[h] = new Vec3(0.55 + 0.5 * draws, 0.1 + 0.5 * draws + 0.1 * Math.sin(t * 1.4 + h * 3), 0.95 - 0.3 * draws);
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
            case "lash" -> {
                double a = stage == 0 ? -40 * in : stage == 1 ? -40 + 90 * Gait.ease(t / 8) : 50 * in;
                c.swing = a * side;
                c.lash = (stage == 0 ? -3 * in : stage == 1 ? 6 : 1.5 * in) * side;
                c.glance = -a * side * 0.8;
                c.snap = 1.7;
            }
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
                c.paw[side > 0 ? 0 : 1] = stage == 2 ? 0 : 0.9 * in;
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
            c.paw[0] = c.paw[1] = 0.8 * up + 0.3 * Math.sin(t * 0.9) * up;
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
            c.paw[0] = c.paw[1] = 0.9;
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

    /**
     * One side, the other side, you. Wound up like a spring first, hips down and swinging, looking the wrong way on purpose. The two jumps to
     * the side are flat and quick: he goes shoulder first, laid right over into them, and his hind end comes round behind and passes him. On his
     * feet for a blink; then for a moment low and still, eyes on you; and the third is all of him, stretched out, teeth and hands first.
     */
    private static void zigzag(Gait.Cues c, int stage, double t, double p, double in, int side) {
        if (stage == 0) {
            double low = Gait.ease(t / 7), winds = Math.sin(t * 1.35);
            c.fore = 1 - 0.46 * low;
            c.hind = 1 - 0.3 * low + 0.08 * Math.abs(winds) * low;
            c.head = new Vec3(-side * 0.3 * low, -0.4 * low, 1.0);
            c.glance = -side * 30 * low * (1 - Gait.ease((p - 0.7) / 0.2));       // that way? no
            c.swing = (side * 24 + 14 * winds) * low;
            c.roll = side * 11 * low;
            c.lash = (side * 5 + 3 * winds) * low;
            c.jaw = 0.2 * low;
            c.snap = 1.7;
            return;
        }
        if (stage == 2) {                                          // on his hands, and all the rest of him comes round past them
            double skid = 1 - Gait.ease(p);
            c.fore = 1 - 0.58 * skid;
            c.hind = 1 + 0.1 * Math.sin(Math.PI * Math.min(1, p * 2));
            c.pitch = -26 * Math.sin(Math.PI * Math.min(1, p * 2.6));
            c.arch = 0.45 * Math.sin(Math.PI * Math.min(1, p * 2.6));
            c.swing = side * 58 * Math.sin(Math.min(1, p * 1.9) * Math.PI);
            c.roll = -side * 14 * Math.sin(Math.min(1, p * 1.9) * Math.PI);
            c.glance = -side * 34 * skid;
            c.head = new Vec3(0, -0.45 * skid, 1.1);
            c.nod = -14 * skid;
            c.jaw = 0.8 * skid;
            c.lash = -side * 7 * skid;
            c.snap = 1.9;
            return;
        }
        int k = t < ZIG[2] ? 0 : t < ZIG[4] ? 1 : 2;
        double q = (t - ZIG[k * 2]) / (ZIG[k * 2 + 1] - ZIG[k * 2]), way = k == 0 ? side : -side;      // + = to his left
        if (k < 2 && q > 1) {                                      // down, and wound up for the next one
            double w = k == 0 ? 1 : Gait.ease((t - ZIG[3]) / 3), still = k == 0 ? 0 : 1;
            c.fore = 1 - 0.5 * w;
            c.hind = 1 - (0.2 + 0.16 * still) * w;
            c.arch = 0.35 * w;
            c.pitch = still * 18 * Gait.ease((t - ZIG[4] + 3) / 3);     // up comes his chest
            c.roll = way * 15 * (1 - still);
            c.swing = way * 26 * (1 - 0.7 * still);
            c.head = new Vec3(0, -0.45, 1.05 - 0.25 * still);
            c.glance = -way * 16 * (1 - still);
            c.nod = -6;
            c.jaw = 0.25 + 0.75 * still * w;
            c.lash = way * 7;
            c.snap = 2.6;
            return;
        }
        c.air = true;
        if (k < 2) {
            jumps(c, q, 26);
            c.roll = -way * 30 * Math.sin(Math.PI * Math.min(1, q * 1.15));
            c.swing = -way * 34 * Gait.ease((q - 0.35) / 0.65);        // turns in the air: his hind end is thrown out for the next one
            c.head = new Vec3(way * 0.42 * (1 - q), 0.12, 1.12);
            c.lash = -way * 9 * Math.cos(Math.PI * q);
            c.paw[way > 0 ? 0 : 1] = 0.9 * Math.sin(Math.PI * q);
            c.reach[way > 0 ? 0 : 1] = new Vec3(1.35, 0.05, 0.75);
            c.jaw = 0.45;
        } else {
            double up = Math.sin(Math.PI * Math.min(1, q * 1.5)), dives = Gait.ease((q - 0.45) / 0.5);
            jumps(c, q, 42);
            c.stretch = Math.max(c.stretch, 1);
            c.roll = side * 26 * Math.sin(q * Math.PI * 2);
            c.swing = -side * 14 * Math.sin(q * Math.PI * 2);
            c.head = new Vec3(0, Mth.lerp(dives, 0.5, -0.1), 1.25);
            c.nod = Mth.lerp(dives, 26, -30);
            c.jaw = 1.25;
            c.paw[0] = c.paw[1] = 1;
            for (int h = 0; h < 2; h++) c.reach[h] = new Vec3(Mth.lerp(dives, 1.45, 0.5), Mth.lerp(dives, 0.85, -0.5), Mth.lerp(dives, 0.5, 1.7));      // arms flung wide, and together on you
            c.lash = 8 * up;
        }
        c.snap = 2.8;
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
