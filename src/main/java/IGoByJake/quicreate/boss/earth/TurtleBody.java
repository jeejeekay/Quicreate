package IGoByJake.quicreate.boss.earth;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What can be seen of the Driftback round the edge of its own shell: a neck that goes out over the water and comes back with a head
 * as large as a cart on it, four clawed arms and a tail, each a chain or a pair of bones that is pulled where a move wants it and comes along late. All
 * places are from the middle of the deck, its head end toward +z.
 */
public final class TurtleBody {
    public static final int NECK = 10, TAIL = 9;
    /** Everything in here is worked out for a shell of this RIM; it stands so much smaller than that in the world. */
    public static final double SIZE = 0.74;
    /** How far out the edge of the shell is, how low the sea lies, and how long a neck bone and a tail bone are. */
    public static final double RIM = 17, SEA = -2.4, VERTEBRA = 1.95, BONE = 1.75;
    /** An arm of it: five pieces, each shorter than the one before. There is no elbow; it bends all along, like something long and heavy in the water. */
    public static final int FINS = 5;
    private static final double[] FIN = {4.4, 2.7, 2.4, 2.1, 1.8};
    /** How each piece of it lies, in degrees: 0 = straight out from the shell, 90 = up, 180 = in over the deck. Held up with the end hanging back; and down flat. */
    private static final double[] UP = {104, 98, 86, 70, 52}, DOWN = {129, 179, 180, 181, 183};
    /** From the end of its neck to the middle of its head; from there it is as far again to the root of the beak. And how high that is with its chin on the deck. */
    private static final double SKULL = 2.5, CHIN = 2.6;
    private static final Vec3 NAPE = new Vec3(0, -2.6, RIM - 1.5), RUMP = new Vec3(0, -2.4, -RIM + 1);
    private static final Vec3[] SHOULDER = new Vec3[4];

    static {
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(i < 2 ? 42 : 140) * (i % 2 == 0 ? 1 : -1);
            SHOULDER[i] = new Vec3(Math.sin(a) * (RIM - 0.8), -2.7, Math.cos(a) * (RIM - 0.8));
        }
    }

    public static Vec3 nape() {
        return NAPE.scale(SIZE);
    }

    public static Vec3 rump() {
        return RUMP.scale(SIZE);
    }

    public static final class Frame {
        public final Vec3[] neck = new Vec3[NECK + 1], tail = new Vec3[TAIL + 1], tip = new Vec3[4];
        /** The joints of each arm, from the shell to its end; and which way the back of each piece of it looks. */
        public final Vec3[][] fin = new Vec3[4][FINS + 1], over = new Vec3[4][FINS];
        public Vec3 headWay = new Vec3(0, 0, 1), headUp = new Vec3(0, 1, 0);
        public double jaw, shown;
        /** Does each of them lie on the deck? 0 in the water or in the air, 1 stretched out on it. */
        public final double[] flat = new double[4];

        /** The middle of its head; the neck ends a good way behind that. */
        public Vec3 head() {
            return neck[NECK].add(headWay.scale(SKULL * SIZE)).add(headUp.scale(0.34 * SIZE));
        }

        /** The end of its beak, and in between. */
        public Vec3 mouth() {
            return head().add(headWay.scale(3.2 * SIZE)).subtract(headUp.scale(1.1 * SIZE));
        }

        public void between(Frame a, Frame b, double t) {
            Vec3[][] x = {neck, tail, tip, fin[0], fin[1], fin[2], fin[3], over[0], over[1], over[2], over[3]}, p = {a.neck, a.tail, a.tip, a.fin[0], a.fin[1], a.fin[2], a.fin[3], a.over[0], a.over[1], a.over[2], a.over[3]},
                    q = {b.neck, b.tail, b.tip, b.fin[0], b.fin[1], b.fin[2], b.fin[3], b.over[0], b.over[1], b.over[2], b.over[3]};
            for (int i = 0; i < x.length; i++) for (int j = 0; j < x[i].length; j++) x[i][j] = p[i][j].lerp(q[i][j], t);
            headWay = a.headWay.lerp(b.headWay, t).normalize();
            headUp = a.headUp.lerp(b.headUp, t).normalize();
            jaw = Mth.lerp(t, a.jaw, b.jaw);
            shown = Mth.lerp(t, a.shown, b.shown);
            for (int i = 0; i < 4; i++) flat[i] = Mth.lerp(t, a.flat[i], b.flat[i]);
        }
    }

    public final Frame now = new Frame(), before = new Frame();
    private Vec3 headAt, headV = Vec3.ZERO, headWay = new Vec3(0, 0, 1);
    /** How each piece of each arm lies now and how fast it is going; the same for how far the whole arm is swung to its left. */
    private final double[][] bent = new double[4][FINS], bentV = new double[4][FINS];
    private final double[] swung = new double[4], swungV = new double[4];
    private double tailTurn, tailV, tailHigh = -3;
    // what the move wants
    private Vec3 want, look;
    private double jaw, snap, tilt, sweep, high, tailSnap;
    private final double[][] bends = new double[4][FINS];
    private final double[] swings = new double[4], haste = new double[4];

    public boolean ready() {
        return before.neck[0] != null;
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Which flipper is nearest to this place. */
    public static int nearest(Vec3 at) {
        at = at.scale(1 / SIZE);
        int best = 0;
        for (int i = 1; i < 4; i++) if (SHOULDER[i].distanceToSqr(at) < SHOULDER[best].distanceToSqr(at)) best = i;
        return best;
    }

    /** Its lower jaw, wherever that hangs: where it is hinged, the way it points and its upper side. */
    private static Vec3[] jaw(Frame f) {
        double open = f.jaw * 0.62;
        Vec3 w = f.headWay, u = f.headUp;
        return new Vec3[]{f.head().subtract(w.scale(1.1 * SIZE)).subtract(u.scale(0.7 * SIZE)), w.scale(Math.cos(open)).subtract(u.scale(Math.sin(open))), u.scale(Math.cos(open)).add(w.scale(Math.sin(open)))};
    }

    /** The middle of what wriggles on its tongue. */
    public static Vec3 tongue(Frame f) {
        Vec3[] j = jaw(f);
        return j[0].add(j[1].scale(2.4 * SIZE)).add(j[2].scale(0.9 * SIZE));
    }

    /** How far over the water its beak is held while that pours, in radians. */
    private static final double LIFTS = 0.6;

    /** Far back between its jaws, where the water comes from. */
    public static Vec3 throat(Frame f) {
        return f.head().add(f.headWay.scale(1.5 * SIZE)).subtract(f.headUp.scale(1.3 * SIZE));
    }

    /** The upper half of its beak: over the root of the tongue, and the hook of it. Whatever comes from in front of it or from above ends there. */
    public static Vec3 beak(Frame f, boolean hook) {
        return f.head().add(f.headWay.scale((hook ? 4.9 : 2.3) * SIZE)).add(f.headUp.scale((hook ? -1.8 : 0.7) * SIZE));
    }

    /** Where that flipper comes down. */
    public static Vec3 slap(int i) {
        return down(i).scale(SIZE);
    }

    /** How far from the middle its claws are then. */
    private static final double LIES = 4.6;

    private static Vec3 down(int i) {
        return SHOULDER[i].multiply(1, 0, 1).normalize().scale(LIES).add(0, 0.5, 0);
    }

    /** The middle of it, when it lies there. */
    public static Vec3 palm(int i) {
        return SHOULDER[i].multiply(1, 0, 1).normalize().scale(9.6 * SIZE);
    }

    /** A round of slaps: when each of them begins, and how long after that it lands. Never two together, and never quite even. */
    public static final int[] ROLL = {0, 30, 54, 84, 106};
    public static final int LANDS = 15;
    /** Slams come in more than one time: when the first of them lands, and then the others, while that one lies there. */
    private static final int[] FIRST = {3, 3, 16};
    private static final int[][] BEATS = {{34, 64, 94}, {32, 58, 92}, {40, 68, 96}};
    /** Which of the five it is in at this tick. */
    public static int rolls(double t) {
        int k = 0;
        while (k < ROLL.length - 1 && t >= ROLL[k + 1]) k++;
        return k;
    }

    /** side = which flipper, and in what time (times 8). */
    public static int lands(int side) {
        return FIRST[Mth.clamp(side >> 3, 0, 2)];
    }

    public static int beat(int side, int k) {
        return BEATS[Mth.clamp(side >> 3, 0, 2)][Mth.clamp(k, 0, 2)];
    }

    /** Which one that is: one that still can, from the other side first. -1 = none is left. */
    public static int helper(int lost, int i, int k) {
        int[] all = {i ^ 1, i ^ 3, i ^ 2};
        for (int q = 0; q < 3; q++) if ((lost >> all[(k + q) % 3] & 1) == 0) return all[(k + q) % 3];
        return -1;
    }

    public static Vec3 shoulder(int i) {
        return SHOULDER[i].multiply(1, 0, 1).scale(SIZE);
    }

    /** The one whose turn it is in a round of them. */
    public static int drums(int lost, int side, int k) {
        int[] all = {side & 3, side & 3 ^ 1, side & 3 ^ 3, side & 3 ^ 2};
        for (int q = 0; q < 4; q++) if ((lost >> all[(k + q) % 4] & 1) == 0) return all[(k + q) % 4];
        return 0;
    }

    /**
     * @param spot where the move is aimed; prey where the one it is after is; side which way or which flipper; lost what of it has had enough, one bit each: four flippers, tail
     */
    public void pose(String move, int stage, double t, double n, boolean asleep, Vec3 spot, Vec3 prey, int side, int lost, double age) {
        spot = spot.scale(1 / SIZE);
        prey = prey.scale(1 / SIZE);
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        jaw = 0.06;
        snap = 1;
        tilt = 5 * Math.sin(age * 0.03);
        sweep = 24 * Math.sin(age * 0.025);
        high = -3.4;
        tailSnap = 1;
        for (int i = 0; i < 4; i++) sculls(i, age);
        Vec3 way = prey.subtract(v(0, 0, RIM)).multiply(1, 0, 1);
        double lead = Mth.clamp(prey.x * 0.7, -10, 10);
        want = v(lead + 2.4 * Math.sin(age * 0.021), 8.6 + 0.7 * Math.sin(age * 0.05), RIM + 5.6);
        look = prey.add(0, 0.8, 0);
        if (asleep) {
            want = COMES[0];
            look = inward();
            sweep = 0;
            high = -9;
            for (int i = 0; i < 4; i++) hangs(i, -72, age);
            return;
        }
        switch (move) {
            case "wake" -> {
                want = stage == 0 ? COMES[0] : stage == 1 ? comes(t) : COMES[COMES.length - 1];
                look = inward();
                jaw = stage == 1 && t > 16 ? 1 : 0.06;
                snap = stage == 1 && t < WHEN[WHEN.length - 1] ? 1.7 : 0.6;
                high = -4;
            }
            case "snap" -> {
                Vec3 d = NAPE.subtract(spot).multiply(1, 0, 1).normalize();
                if (stage == 0) {
                    want = spot.add(d.scale(10)).add(0, mix(8.6, 9.4, in), 0);
                    look = spot;
                    jaw = 0.75 * in;
                    snap = 1.2;
                } else if (stage == 1) {
                    want = spot.add(d.scale(5)).add(0, CHIN + 0.9, 0);
                    look = spot.add(d.scale(-3)).add(0, CHIN - 0.6, 0);
                    jaw = t < 3 ? 1.1 : 0;
                    snap = 3.4;
                } else {                                            // chin on the deck, working itself loose
                    want = spot.add(d.scale(5.2)).add(0.25 * Math.sin(age * 0.5), CHIN + 0.3 + 0.12 * Math.sin(age * 0.37), 0);
                    look = spot.add(d.scale(-4)).add(0.8 * Math.sin(age * 0.23), CHIN - 0.5, 0);
                    jaw = 0.15 + 0.12 * Math.sin(age * 0.5);
                    if (p > 0.82) want = want.add(d.scale(5)).add(0, 4.4, 0);
                }
            }
            case "daze" -> {                                        // that hurt: up it goes, and down on the deck, and there it lies
                if (stage == 0) {
                    want = v(2, 14, RIM + 1);
                    look = v(6, 22, 0);
                    jaw = 1.1;
                    snap = 2.4;
                } else {
                    double k = stage == 2 ? 1 - in : 0;
                    want = v(1.5 + 0.2 * Math.sin(age * 0.1), CHIN + 5 * k, 10 + 7 * k);
                    look = want.add(-3 + 0.7 * Math.sin(age * 0.08), -0.3 + k, -9);
                    jaw = 0.4 + 0.1 * Math.sin(age * 0.2);
                    tilt = -26 * (1 - k);
                    snap = stage == 1 ? 2.6 : 1;
                }
                high = -5;
            }
            case "flood" -> {                                       // stretches right up over the deck and lets it all out
                want = v(spot.x * 0.55, mix(8.6, 14.5, in), mix(RIM + 5.6, Math.min(14, spot.z * 0.5 + 12), in));
                Vec3 d = spot.subtract(want), flat = d.multiply(1, 0, 1);      // the water goes between its jaws: the beak is lifted off it as far as the lower one hangs under it
                double steep = Math.atan2(d.y, flat.length()) + LIFTS * in;
                look = want.add((flat.length() < 0.5 ? v(0, 0, -1) : flat.normalize()).scale(20 * Math.cos(steep))).add(0, 20 * Math.sin(steep), 0);
                jaw = stage == 1 ? 1.9 : 1.8 * in;
                snap = 1.5;
            }
            case "slam" -> {
                int i = side & 3;
                double q = (stage == 0 ? t - n : t) - lands(side);     // it hangs there a moment longer than you thought
                if (stage < 2 && q < -FALLS) lifts(i, 0.8, t);
                else if (stage < 2) falls(i, age);
                if (stage == 1) for (int k = 0; k < 3; k++) rises(helper(lost, i, k), t - beat(side, k));       // and meanwhile the others
                want = want.add(0, 1, 0);
            }
            case "flinch" -> {                                      // that hurt
                double k = stage == 2 ? 1 - in : in;
                want = want.add(1.6 * Math.sin(age * 0.9) * k, 5.5 * k, -1.5 * k);
                look = v(5 * Math.sin(age * 0.7), 20, 2);
                jaw = 1.2 * k;
                snap = 2.4;
                tilt = 16 * Math.sin(age * 0.8) * k;
            }
            case "pound" -> {                                       // the tail, up over its own back and down the middle of it
                sweep = 180;
                high = stage == 0 ? mix(-3.4, 12, in) : stage == 1 ? 0.75 + 0.1 * Math.max(0, Math.sin(age * 0.4)) : mix(-3.4, 0.75, in);
                tailSnap = stage == 1 ? 3 : 1.6;
                if (stage == 1) for (int k = 0; k < 2; k++) rises(helper(lost, side & 3, k), t - beat(side, k));
                want = want.add(0, 1.5, 0);
            }
            case "drum" -> {                                        // one after the other, round the deck; each lies there a moment before it goes back over the side
                if (stage == 1) for (int k = 0; k < ROLL.length; k++) {
                    double q = t - ROLL[k];
                    int i = drums(lost, side, k);
                    if (q < 0 || q > LANDS + 16 || k + 1 < ROLL.length && t >= ROLL[k + 1] && drums(lost, side, k + 1) == i) continue;
                    if (q < LANDS - FALLS) lifts(i, 1.7, q);
                    else if (q < LANDS + 8) falls(i, age);
                }
                want = want.add(0, 1.5 + 0.8 * Math.sin(t * 0.21), 0);
                jaw = 0.4;
            }
            case "roll" -> {
                double a = stage == 1 ? Math.sin(p * Math.PI * 2) : 0;
                want = want.add(side * 6 * a, 0, 0);
                tilt = side * 24 * a;
                for (int i = 0; i < 4; i++) for (int k = 0; k < FINS; k++) bends[i][k] += (i % 2 == 0 ? 1 : -1) * side * (22 + 5 * k) * a;
            }
            case "death" -> {
                double d = stage == 0 ? 0 : 1;
                want = stage == 0 ? v(3 * Math.sin(t * 0.3), 12, RIM + 3) : v(2 * side, CHIN, 10);
                look = stage == 0 ? v(0, 16, -4) : want.add(side * 3, -0.3, -9);
                jaw = stage == 0 ? 1 : 0.35;
                tilt = side * 34 * d;
                high = -5 * d - 3;
                if (d > 0) for (int i = 0; i < 4; i++) hangs(i, -30, age);
            }
            default -> {
            }
        }
        for (int i = 0; i < 4; i++) if ((lost >> i & 1) != 0) {     // that one has had enough: it hangs in the water
            hangs(i, -44, age);
        }
        if ((lost & 16) != 0) {
            high = -9;
            sweep *= 0.2;
        }
    }

    /** One of the others comes over the side as well, and lands when this is 0. */
    private void rises(int h, double q) {
        if (h < 0 || q < -22 || q > 7) return;
        if (q < -FALLS) lifts(h, 1.3, q + 22);
        else falls(h, 0);
    }

    // ---- what an arm does. Every piece of it has a weight of its own and is late by a little more than the one before it: that is all there is to it

    /** Ticks from letting go to lying flat. */
    private static final int FALLS = 7;

    /** Out in the water, one slow stroke after the other. */
    private void sculls(int i, double age) {
        double a = age * 0.05 + i * 1.7;
        for (int k = 0; k < FINS; k++) bends[i][k] = -13 - 2.5 * k + (7 + 3 * k) * Math.sin(a - 0.55 * k);
        swings[i] = (i % 2 == 0 ? 1 : -1) * ((i < 2 ? -16 : 14) + 17 * Math.cos(a));
        haste[i] = 0.5;
    }

    /** Hangs down, whatever is left of it. */
    private void hangs(int i, double steep, double age) {
        for (int k = 0; k < FINS; k++) bends[i][k] = steep - 7 * k + (1 + k) * Math.sin(age * 0.025 + i - 0.6 * k);
        swings[i] = 0;
        haste[i] = 0.4;
    }

    /** Swings up over the rim, the end of it hanging back, and is held there; it sways a little. */
    private void lifts(int i, double fast, double t) {
        for (int k = 0; k < FINS; k++) bends[i][k] = UP[k] + (0.8 + 0.7 * k) * Math.sin(t * 0.42 - 0.7 * k);
        swings[i] = 0;
        haste[i] = fast;
    }

    /** And is let go: the whole length of it falls across the deck, and lies there breathing. */
    private void falls(int i, double age) {
        for (int k = 0; k < FINS; k++) bends[i][k] = DOWN[k] + (k == 0 ? 1.5 : 0) * Math.sin(age * 0.11);
        swings[i] = 0;
        haste[i] = 4;
    }

    /** How high the shell is this far out. It goes down to the sea in steps. */
    private static double shell(double r) {
        return r < 10.7 / SIZE ? 0 : r < 12.9 / SIZE ? -1 / SIZE : r < 14.3 / SIZE ? -2 / SIZE : -99;
    }

    /** One tick of one arm: springs on its angles, and then the pieces one after the other, over the shell and not through it. */
    private void arm(int i, Vec3 c, boolean fresh) {
        double h = haste[i], keeps = Mth.clamp(0.79 - 0.11 * h, 0.34, 0.8);
        swungV[i] = fresh ? 0 : swungV[i] * 0.8 + (swings[i] - swung[i]) * 0.03 * Math.max(1, h);
        swung[i] = fresh ? swings[i] : swung[i] + swungV[i];
        Vec3 out = SHOULDER[i].multiply(1, 0, 1).normalize().yRot((float) Math.toRadians(swung[i])), at = SHOULDER[i];
        now.fin[i][0] = c.add(at.scale(SIZE));
        boolean lies = true;
        for (int k = 0; k < FINS; k++) {
            double pull = 0.062 * h * (1 - 0.09 * k), to = bends[i][k];
            if (k > 0 && h < 3) to += Mth.clamp((bent[i][k - 1] - bends[i][k - 1]) * 0.55, -70, 70);         // it cannot be far ahead of the piece it hangs on
            bentV[i][k] = fresh ? 0 : Mth.clamp(bentV[i][k] * keeps + (to - bent[i][k]) * pull, -42, 42);
            bent[i][k] = fresh ? bends[i][k] : bent[i][k] + bentV[i][k];
            double a = Math.toRadians(bent[i][k]);
            Vec3 d = out.scale(Math.cos(a)).add(0, Math.sin(a), 0), end = at.add(d.scale(FIN[k]));
            double least = shell(end.horizontalDistance()) + 0.95 - 0.07 * k;
            if (end.y < least && least > -9 && bent[i][k] > 60) {  // there is the deck
                double up = Mth.clamp((least - at.y) / FIN[k], -1, 1), flat = Math.sqrt(1 - up * up);
                d = out.scale(-flat).add(0, up, 0);
                end = at.add(d.scale(FIN[k]));
                bent[i][k] = 180 - Math.toDegrees(Math.asin(up));
                bentV[i][k] *= 0.2;
            }
            // palm down in the water and palm down on the deck: on the way over it turns once about itself, and that runs down it as well
            double b = Math.toRadians(bent[i][k]), roll = Math.PI * (1 - Gait.ease((bent[i][k] - 4) / 112)) * (i % 2 == 0 ? 1 : -1);
            Vec3 n = out.scale(Math.sin(b)).add(0, -Math.cos(b), 0), s = d.cross(n);
            now.over[i][k] = n.scale(Math.cos(roll)).add(s.scale(Math.sin(roll)));
            now.fin[i][k + 1] = c.add(end.scale(SIZE));
            if (k > 0 && Math.abs(end.y - least) > 0.5) lies = false;
            at = end;
        }
        now.tip[i] = now.fin[i][FINS];
        now.flat[i] = Mth.lerp(fresh ? 1 : 0.45, now.flat[i], lies && at.horizontalDistance() < RIM - 6 ? 1 : 0);
    }

    /** How its head comes, and when: from where it lies out in the water, off to one side, up in a wide bow and in over the deck. Its neck stays under it and behind it all the way. */
    private static final Vec3[] COMES = {v(-7, -7, RIM + 13), v(-8, 3, RIM + 13.5), v(-5, 13, RIM + 12), v(0, 14, RIM + 6), v(0, 12, RIM + 6)};
    private static final double[] WHEN = {0, 6, 12, 18, 26};

    private static Vec3 comes(double t) {
        int i = 0;
        while (i < WHEN.length - 2 && t > WHEN[i + 1]) i++;
        return COMES[i].lerp(COMES[i + 1], Mth.clamp((t - WHEN[i]) / (WHEN[i + 1] - WHEN[i]), 0, 1));
    }

    /** Over its own deck, a little down: it lies like that under water and comes up like that, so that its head need not turn round on its neck. */
    private Vec3 inward() {
        Vec3 at = headAt == null ? want : headAt;
        return at.add(-at.x, -5, -at.z);
    }

    /** One tick of it, round this middle. */
    public void tick(Vec3 c, boolean shown) {
        boolean fresh = now.neck[0] == null;
        if (!fresh) before.between(now, now, 0);
        if (fresh) headAt = want;
        double k = 0.045 * snap;                                    // a head that weighs as much as a house, on a spring
        headV = headV.scale(Mth.clamp(0.8 - 0.09 * snap, 0.4, 0.8)).add(want.subtract(headAt).scale(k));
        if (headV.length() > 0.9 * snap + 0.35) headV = headV.normalize().scale(0.9 * snap + 0.35);
        headAt = headAt.add(headV);
        Vec3 reach = headAt.subtract(NAPE);
        double most = VERTEBRA * NECK * 0.97;
        if (reach.length() > most) headAt = NAPE.add(reach.normalize().scale(most));
        Vec3 w = look.subtract(headAt);
        w = w.lengthSqr() < 0.01 ? v(0, 0, -1) : w.normalize();
        headWay = fresh ? w : headWay.lerp(w, Math.min(0.8, 0.12 * snap));
        headWay = headWay.lengthSqr() < 1.0E-3 ? w : headWay.normalize();
        // the neck: up out of the water, over, and down behind the head
        double under = Mth.clamp((9 - headAt.y) / 9, 0, 1) * Mth.clamp((headAt.z - RIM - 2) / 6, 0, 1);          // low out there over the water it hangs under its head, or that would come up through it
        Vec3 out = v(0, 0.35, 1), back = headAt.subtract(headWay.scale(5)).add(0, 0.6, 0), one = NAPE.add(out.scale(Mth.clamp(11 - reach.length() * 0.3, 4, 9))).add(0, Math.max(1.2, 5 - reach.length() * 0.1) - 18 * under, 0);
        for (int i = 0; i <= NECK; i++) {
            double q = i / (double) NECK, r = 1 - q;
            now.neck[i] = c.add(NAPE.scale(r * r * r).add(one.scale(3 * r * r * q)).add(back.scale(3 * r * q * q)).add(headAt.scale(q * q * q)).scale(SIZE));
        }
        now.headWay = headWay;
        Vec3 l = v(0, 1, 0).cross(headWay);
        l = l.lengthSqr() < 1.0E-3 ? v(1, 0, 0) : l.normalize();
        Vec3 u = headWay.cross(l).normalize();
        double a = Math.toRadians(tilt);
        now.headUp = u.scale(Math.cos(a)).add(l.scale(Math.sin(a))).normalize();
        now.jaw = fresh ? jaw : Mth.lerp(0.4, now.jaw, jaw);
        now.shown = fresh ? shown ? 1 : 0 : Mth.lerp(0.06, now.shown, shown ? 1 : 0);
        for (int i = 0; i < 4; i++) arm(i, c, fresh);
        tailV = tailV * 0.72 + Mth.wrapDegrees(sweep - tailTurn) * 0.055 * tailSnap;
        tailTurn = fresh ? sweep : tailTurn + tailV;
        tailHigh = fresh ? high : Mth.lerp(0.14 * tailSnap, tailHigh, high);
        for (int i = 0; i <= TAIL; i++) {                           // a whip: the end of it still going the old way
            double q = i / (double) TAIL, b = Math.toRadians(180 + tailTurn - tailV * 3.4 * q * q);
            now.tail[i] = c.add(RUMP.add(-Math.sin(b) * BONE * i, mix(0, tailHigh - RUMP.y, Math.min(1, q * 2.6)) + 0.25 * Math.sin(q * 5 + tailTurn * 0.06), Math.cos(b) * BONE * i).scale(SIZE));
        }
        if (fresh) before.between(now, now, 0);
    }

    /** How big its pieces are drawn, against how they were made. */
    private static final double BIG = 2, K = BIG * SIZE;
    private static final String[] ARM = {"arm_0", "arm_1", "arm_2", "arm_3", "arm_4"}, SOFT = {"", "soft_1", "soft_2", "soft_3", ""};

    public static void place(Frame f, Vec3 c, double age, double glow, Pieces.Sink out) {
        Vec3 back = v(0, -1, 0.35);                                  // starts under water with its keel up, comes over, and so has it on top at the head
        for (int i = 0; i < NECK; i++) {
            Vec3 a = f.neck[i], d = f.neck[i + 1].subtract(a);
            double l = Math.max(0.1, d.length());
            d = d.scale(1 / l);
            back = Pieces.square(d, back);
            Vec3 up = Pieces.square(d, back.lerp(f.headUp, 0.6 * Gait.ease((i + 0.5) / NECK - 0.3)));
            double wide = K * (1.06 - 0.026 * i);
            out.piece("neck", a, d, up, wide, BIG * l / VERTEBRA * 1.1, glow);
            if (i % 2 == 1 && i < NECK - 1) out.piece("neck_scute", a, d, up, wide, wide, glow);
        }
        Vec3 w = f.headWay, u = f.headUp, h = f.head();
        out.piece("head", h, w, u, K, K, glow);
        Vec3[] j = jaw(f);
        Vec3 jw = j[1], ju = j[2], root = j[0].add(jw.scale(1.1 * SIZE)).add(ju.scale(0.7 * SIZE));
        out.piece("jaw", root, jw, ju, K, K, glow);
        double out_ = Mth.clamp((f.jaw - 0.75) / 0.25, 0, 1);         // its mouth is wide open: there it stands, and beats, and that is where to aim
        for (int i = 0; i < 4; i++) {                               // and on its tongue something that anyone would take for a worm
            Vec3 at = root.add(jw.scale((1.4 + 0.72 * i) * SIZE)).subtract(ju.scale((0.72 - 0.26 * Math.abs(Math.sin(age * 0.17 - i))) * SIZE)).add(ju.cross(jw).scale(0.36 * Math.sin(age * 0.25 - i * 0.9) * (i + 1) / 4 * SIZE));
            at = at.add(ju.scale(out_ * (0.35 + 0.3 * i) * SIZE));
            out.piece("worm", at, jw, ju, K * (1 - 0.1 * i) * (1 + out_ * (0.75 + 0.2 * Math.sin(age * 0.6))), K, 0.9 + 0.1 * out_);
        }
        for (int i = 0; i < 4; i++) for (int k = 0; k < FINS; k++) {
            Vec3 a = f.fin[i][k], b = f.fin[i][k + 1];
            Pieces.bone(ARM[k], a, b, f.over[i][k], FIN[k] / BIG, K, glow, out);
            if (f.flat[i] > 0.6 && k > 0 && k < 4) {               // where it is soft: it shows as long as one can get at it
                double beat = 0.5 + 0.5 * Math.sin(age * 0.32 - k * 0.6);
                Pieces.bone(SOFT[k], a.add(f.over[i][k].scale(0.05 * beat * SIZE)), b.add(f.over[i][k].scale(0.05 * beat * SIZE)), f.over[i][k], FIN[k] / BIG, K * (1 + 0.03 * beat), 0.45 + 0.55 * beat, out);
            }
        }
        for (int i = 0; i < TAIL; i++) {
            Vec3 a = f.tail[i], d = f.tail[i + 1].subtract(a);
            double l = Math.max(0.1, d.length());
            d = d.scale(1 / l);
            out.piece(i == TAIL - 1 ? "tail_tip" : "tail", a, d, Pieces.square(d, v(0, 1, 0)), K * (1 - 0.075 * i), BIG * l / BONE * 1.08, glow);
        }
        // the edge of the shell, once it has stopped pretending
        if (f.shown > 0.02) for (int i = 0; i < 18; i++) {
            double a = Math.PI * 2 * (i + 0.5) / 18, rise = Math.min(1, f.shown * 1.6 - 0.03 * (i % 6));
            if (rise <= 0) continue;
            Vec3 o = v(Math.sin(a), 0, Math.cos(a));
            Vec3 up = v(0, 1, 0), at = c.add(0, -2.4 * (1 - rise) * SIZE, 0);              // two rows like roof tiles, one on each step of the ground: whoever climbs up there walks on them, not in them
            String horn = i % 2 == 1 ? "_horn" : "";
            out.piece("scute" + horn, at, o, up, K, K, glow);
            out.piece("scute_low" + horn, at, v(Math.sin(a + Math.PI / 18), 0, Math.cos(a + Math.PI / 18)), up, K, K, glow);
        }
    }
}
