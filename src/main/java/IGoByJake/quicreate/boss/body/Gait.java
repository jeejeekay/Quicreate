package IGoByJake.quicreate.boss.body;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A big four-legged body, simulated on both sides every tick. The shoulders lead and the hips are towed behind them, so
 * the spine bends through every turn; feet stay planted until the body has left them behind, then step to where they will
 * be needed; slow it walks, faster it trots in diagonals, flat out it bounds and the back arches and stretches.
 * How big and how heavy is a {@link Build}. Everything is in blocks, in the world.
 */
public final class Gait {
    public static final int LEGS = 4;

    /**
     * @param shoulders how far the shoulders are ahead of where the entity stands
     * @param spine     shoulders to hips
     * @param stand     height of both, standing
     * @param arm       upper foreleg, then lower foreleg, thigh and shin
     * @param tail      how many bones in the tail, and how long each is
     * @param feet      how far the feet stand from the middle line; shoulder and hip joints likewise
     * @param heel      how far the ankle is behind and above the hind foot; wrist = above the fore foot
     * @param slow      ticks a step takes at a walk, and flat out; lift scales how high the feet come up
     * @param bob       how much it bounds; lean how far it tips into a turn; bend the sharpest its back goes, in degrees
     * @param hump      how far the back is arched up standing still; nose how low its head may go
     */
    public record Build(double shoulders, double spine, double stand, double arm, double forearm, double thigh, double shin, double neck, int tail, double tailBone,
                        double feet, double joint, double hip, double heelBack, double heelUp, double wrist, double slow, double fast, double lift, double bob, double lean, double bend,
                        double hump, double nose) {
        public static final Build RAT = new Build(1.05, 2.3, 1.62, 0.95, 0.92, 0.98, 1.0, 0.8, 11, 0.44,
                0.62, 0.5, 0.52, 0.46, 0.55, 0.26, 6, 2.6, 0.9, 1, 1, 60, 0.42, 0.4);
        public static final Build TRICERATOPS = new Build(1.6, 3.3, 2.75, 1.45, 1.4, 1.55, 1.35, 1.0, 5, 0.86,
                0.98, 0.86, 0.8, 0.3, 0.62, 0.42, 8.5, 4.2, 0.8, 0.55, 0.6, 44, 0.12, 0.75);
        /** Belly on the ground, legs out sideways, the tail as long as the rest. */
        public static final Build NEWT = new Build(1.2, 2.9, 0.95, 0.75, 0.72, 0.8, 0.75, 0.75, 9, 0.52,
                1.35, 0.62, 0.66, 0.05, 0.22, 0.18, 6, 2.8, 0.7, 0.35, 0.3, 72, 0.02, 0.5);
        /** Shoulders and a neck to hit things with, on four posts. */
        public static final Build RAM = new Build(1.1, 2.15, 1.95, 1.0, 0.95, 0.98, 0.92, 0.95, 2, 0.3,
                0.86, 0.74, 0.66, 0.26, 0.55, 0.32, 7, 3, 1, 0.8, 0.7, 48, 0.1, 0.6);
        /** The same animal, this much bigger or smaller. */
        public Build scaled(double k) {
            return new Build(shoulders * k, spine * k, stand * k, arm * k, forearm * k, thigh * k, shin * k, neck * k, tail, tailBone * k, feet * k, joint * k, hip * k, heelBack * k, heelUp * k, wrist * k,
                    slow * Math.sqrt(k), fast * Math.sqrt(k), lift, bob, lean, bend, hump * k, nose * k);
        }

        double step() {
            return stand / 2.05;
        }
    }

    public interface Ground {
        double at(double x, double z, double near);
    }

    public interface Landing {
        void paw(int leg, Vec3 at, double force);
    }

    /** What a move wants of the body; back to {@link #rest} every tick. */
    public static final class Cues {
        /** Height of the shoulders and of the hips, 1 = standing. */
        public double fore, hind;
        /** Where the head is held, from the root of the neck: left, up, forward; and how it is turned (degrees) and tilted. */
        public Vec3 head;
        public double nod, tilt, glance, jaw;
        /** Off the ground; legs stretched out (1) or drawn up (-1). */
        public boolean air;
        public double stretch;
        /** Off the ground, on its belly: legs laid back along its sides (1), or all four of them out and dragging (-1). */
        public double trail;
        /** How much of its turning all of it goes round with, its hips and its tail as well, 0 to 1. Left alone they come along behind. */
        public double swivel;
        /**
         * The tail as a whip: how far round to its left the root of it points (degrees from straight behind) and how high; how much it does as it is told,
         * 0 to 1 (left alone it only trails along). Every bone does it a moment after the one before.
         */
        public double sweep, hoist, taut;
        /** Sideways lash of the tail, how fast poses are taken, front paw raised (0 left, 1 right). */
        public double lash, snap;
        public final double[] paw = new double[2];
        /** Where a raised front paw is held, from the middle of the shoulders: out to its own side, up, forward. Null = tucked up in front of it. */
        public final Vec3[] reach = new Vec3[2];
        /** The same measured from the ground's level, however far it is tipped back. Which way the elbow of a front leg goes, which way a raised hand points and which way its palm faces (out to its own side, up, forward); null = back, along the forearm, and down. */
        public boolean level;
        public final Vec3[] elbow = new Vec3[2], point = new Vec3[2], palm = new Vec3[2];
        /** How far out to the sides its feet stand, 1 = as always. Low down there is no room for its legs under it. */
        public double wide;
        /** Curled up on the ground, 0 to 1. */
        public double curl;
        /** Tipped nose up (+) or nose down (-) about its middle, in degrees; how much more its back is arched up (+) or hollowed (-), in blocks. For jumps. */
        public double pitch, arch;
        /** Off the ground: legs stretched out and drawn up as {@link #stretch}, but the hind ones alone. NaN = like the front ones. */
        public double heels;
        /** Up on its hind legs, 0 to 1; rolled over to its right, in degrees; hips swung out sideways (+ left). */
        public double rear, roll, swing;
        /** Hind feet thrown out behind, 0 to 1. */
        public double kick;
        /** Flat out it gallops like a horse: hind feet, then fore, then all off the ground. How long a bound is, in blocks; 0 = it trots faster instead. */
        public double bound;
        /** All four feet close together under it, 0 to 1, as on the top of a rock. */
        public double huddle;

        public void rest() {
            fore = hind = snap = 1;
            head = new Vec3(0, 0.25, 0.95);
            sweep = hoist = taut = nod = tilt = glance = stretch = trail = swivel = pitch = arch = lash = curl = rear = roll = swing = kick = bound = huddle = 0;
            jaw = 0.08;
            heels = Double.NaN;
            air = false;
            paw[0] = paw[1] = 0;
            reach[0] = reach[1] = elbow[0] = elbow[1] = point[0] = point[1] = palm[0] = palm[1] = null;
            level = false;
            wide = 1;
        }
    }

    public static final class Leg {
        public final int index, side;
        public final boolean front;
        public Vec3 foot = Vec3.ZERO;
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO, home = Vec3.ZERO, run = Vec3.ZERO;
        private double t = 1, length = 6, lift = 0.4, err, idle;
        public boolean down = true;

        private Leg(int index) {
            this.index = index;
            side = index % 2 == 0 ? 1 : -1;
            front = index < 2;
        }
    }

    /**
     * How its feet go round. STEPS: each when the body has left it behind (rats, and other things that hurry). HOOVES: one
     * clock for all four, and what a horse does with it: a walk of four beats, a trot in diagonals, a gallop, each growing
     * out of the last as it goes faster. SPRAWL: always in diagonals, the back swinging from side to side with them.
     */
    public enum Stride { STEPS, HOOVES, SPRAWL }

    public Stride stride = Stride.STEPS;
    /** How far shoulders and hips swing out in a sprawling walk; 0 if somebody else sees to that ({@link Scurry}). */
    public double sway = 1;
    /** On the clock of a stride: when each foot comes down in a walk, a trot and a gallop (left fore, right fore, left hind, right hind), and what share of it the foot stays down. */
    private static final double[][] CLOCK = {{0.75, 0.25, 0, 0.5}, {0.5, 0, 0, 0.5}, {0.6, 0.45, 0.1, 1.0}};
    private static final double[] STAYS = {0.66, 0.52, 0.36};
    /** Which of them it is at, 0 to 2; how much it is going at all; how far its feet are drawn in under it. */
    private double gear, moving, huddle, wide = 1;

    /** Every joint at one moment. */
    public static final class Frame {
        public Vec3 chest = Vec3.ZERO, hips = Vec3.ZERO, foreWay = new Vec3(0, 0, 1), foreUp = new Vec3(0, 1, 0), hindWay = foreWay, hindUp = foreUp,
                back = Vec3.ZERO, neck = Vec3.ZERO, head = Vec3.ZERO, headWay = foreWay, headUp = foreUp;
        public final Vec3[] top = new Vec3[LEGS], bend = new Vec3[LEGS], ankle = new Vec3[LEGS], foot = new Vec3[LEGS], tail;
        /** Which way the front of each bone of each leg looks (upper, lower, hock, leg by leg), and the back of each of the tail. See {@link Turning#turned}. */
        final Vec3[] front = new Vec3[LEGS * 3], tailUp;
        /** Which way each foot points, if somebody has said so ({@link Scurry}). */
        public final Vec3[] toe = new Vec3[LEGS];
        public double jaw;
        /** How far each front paw is raised; which way its hand points, and the back of it. On the ground too, so that neither ever jumps. */
        public final double[] raised = new double[2];
        public final Vec3[] point = new Vec3[2], backs = new Vec3[2];

        public Vec3 front(int leg, int bone) {
            Vec3 v = front[leg * 3 + bone];
            return v == null ? leg < 2 ? foreWay : hindWay : v;
        }

        public Vec3 tailUp(int i) {
            return tailUp[i] == null ? hindUp : tailUp[i];
        }

        public Frame(Build build) {
            tail = new Vec3[build.tail + 1];
            tailUp = new Vec3[build.tail];
        }

        public Vec3 foreLeft() {
            return foreUp.cross(foreWay).normalize();
        }

        public Vec3 hindLeft() {
            return hindUp.cross(hindWay).normalize();
        }

        void copy(Frame f) {
            between(f, f, 0);
        }

        public void between(Frame a, Frame b, double t) {
            chest = a.chest.lerp(b.chest, t);
            hips = a.hips.lerp(b.hips, t);
            back = a.back.lerp(b.back, t);
            neck = a.neck.lerp(b.neck, t);
            head = a.head.lerp(b.head, t);
            foreWay = way(a.foreWay, b.foreWay, t);
            foreUp = way(a.foreUp, b.foreUp, t);
            hindWay = way(a.hindWay, b.hindWay, t);
            hindUp = way(a.hindUp, b.hindUp, t);
            headWay = way(a.headWay, b.headWay, t);
            headUp = way(a.headUp, b.headUp, t);
            jaw = Mth.lerp(t, a.jaw, b.jaw);
            java.util.Arrays.fill(toe, null);
            for (int i = 0; i < 2; i++) {
                raised[i] = Mth.lerp(t, a.raised[i], b.raised[i]);
                point[i] = a.point[i] == null || b.point[i] == null ? b.point[i] : way(a.point[i], b.point[i], t);
                backs[i] = a.backs[i] == null || b.backs[i] == null ? b.backs[i] : way(a.backs[i], b.backs[i], t);
            }
            Vec3[][] x = {top, bend, ankle, foot, tail}, p = {a.top, a.bend, a.ankle, a.foot, a.tail}, q = {b.top, b.bend, b.ankle, b.foot, b.tail};
            for (int i = 0; i < x.length; i++) for (int j = 0; j < x[i].length; j++) x[i][j] = p[i][j] == null || q[i][j] == null ? q[i][j] : p[i][j].lerp(q[i][j], t);
            for (int i = 0; i < front.length; i++) front[i] = a.front[i] == null || b.front[i] == null ? b.front[i] : way(a.front[i], b.front[i], t);
            for (int i = 0; i < tailUp.length; i++) tailUp[i] = a.tailUp[i] == null || b.tailUp[i] == null ? b.tailUp[i] : way(a.tailUp[i], b.tailUp[i], t);
        }

        private static Vec3 way(Vec3 a, Vec3 b, double t) {
            Vec3 v = a.lerp(b, t);
            return v.lengthSqr() < 1.0E-6 ? b : v.normalize();
        }
    }

    public final Leg[] legs = new Leg[LEGS];
    public final Build build;
    public final Frame now, before;
    public final Cues cues = new Cues();
    public Landing landing = (leg, at, force) -> { };
    private boolean started;
    private Vec3[] hung;
    private int made;
    private Vec3 pos = Vec3.ZERO, going = Vec3.ZERO, hipSpot = Vec3.ZERO, headAt = Vec3.ZERO, headWay = new Vec3(0, 0, 1);
    /** When in the bound each foot comes down, and what share of it the foot stays down. */
    private static final double[] BEAT = {0.6, 0.45, 0.1, 0};
    private static final double DOWN = 0.32;
    private double beat, horse;
    private double yaw, turning, foreY, foreV, hindY, hindV, lean, leanV, bound, gallop, jaw, tilt, floorFore, floorHind, rear, roll, swing, pitch, arch;
    private final Vec3[] tail, held = new Vec3[2];
    private final double[] pawed = new double[2];
    /** What the whip was told in the last few ticks, the latest first; and how taut it is. */
    private final double[][] told = new double[8][2];
    private double taut;
    private final Vec3[] bent = new Vec3[2];

    public Gait(Build build) {
        this.build = build;
        now = new Frame(build);
        before = new Frame(build);
        tail = new Vec3[build.tail + 1];
        for (int i = 0; i < LEGS; i++) legs[i] = new Leg(i);
        cues.rest();
    }

    public static Vec3 forward(double yaw) {
        double a = Math.toRadians(yaw);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    public static Vec3 left(double yaw) {
        double a = Math.toRadians(yaw);
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    public static double flat(Vec3 v) {
        return Math.sqrt(v.x * v.x + v.z * v.z);
    }

    public static double ease(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public boolean ready() {
        return started;
    }

    /** How often it has been put together afresh. */
    public int made() {
        return made;
    }

    /** The next tick puts it together afresh, wherever it is then. */
    public void again() {
        started = false;
        hung = null;
    }

    /** The same, but its tail stays where it is in the air: here. */
    public void again(Vec3[] tail) {
        started = false;
        hung = tail;
    }

    /** How sharply the back is bent, in degrees: + when the head end has gone right. */
    public double bendOfBack() {
        return Mth.wrapDegrees(yaw - yawOf(now.hindWay));
    }

    public static double yawOf(Vec3 v) {
        return Math.toDegrees(Math.atan2(-v.x, v.z));
    }

    public double floor() {
        return floorFore;
    }

    // ------------------------------------------------------------------ one tick

    public void tick(Vec3 at, float face, float look, Ground ground) {
        boolean fresh = !started || at.distanceToSqr(pos) > 100;
        if (fresh) {
            started = true;
            java.util.Arrays.fill(now.front, null);
            java.util.Arrays.fill(now.tailUp, null);
            made++;
            pos = at;
            yaw = face;
            going = Vec3.ZERO;
            hipSpot = at.add(forward(face).scale(build.shoulders - build.spine));
            foreY = hindY = build.stand;
            foreV = hindV = lean = leanV = 0;
            floorFore = floorHind = at.y;
            for (int i = 0; i <= build.tail; i++) tail[i] = hung != null && hung.length > i && hung[i] != null ? hung[i] : hipSpot.add(forward(face).scale(-build.tailBone * i)).add(0, build.stand, 0);
            hung = null;
        }
        if (!fresh && cues.swivel > 0) {                             // it does not walk round, it is swung round, tail and all
            double t = Math.toRadians(Mth.wrapDegrees(face - yaw)) * cues.swivel;
            hipSpot = swung(hipSpot, at, t);
            for (int i = 0; i <= build.tail; i++) tail[i] = swung(tail[i], at, t);
        }
        Vec3 moved = at.subtract(pos);
        going = going.lerp(moved, 0.5);
        turning = Mth.lerp(0.5, turning, Mth.wrapDegrees(face - yaw));
        pos = at;
        yaw = face;
        Vec3 f = forward(yaw), chest = at.add(f.scale(build.shoulders));
        // the hips are towed: they go where the shoulders went, and swing in line again when it stands
        Vec3 tow = chest.subtract(hipSpot).multiply(1, 0, 1);
        tow = tow.lengthSqr() < 0.01 ? f : tow.normalize();
        double behind = Mth.wrapDegrees(yawOf(tow) - yaw), most = build.bend;
        swing = Mth.lerp(Math.min(0.7, 0.25 * cues.snap), swing, cues.swing);
        behind += (swing - behind * 0.2) * Math.min(1, Math.abs(swing) * 0.05);
        behind = Mth.clamp(behind, -most, most) * (0.965 - 0.08 * Math.min(1, flat(going) * 0.5));
        tow = forward(yaw + behind);
        hipSpot = new Vec3(chest.x - tow.x * build.spine, at.y, chest.z - tow.z * build.spine);
        double hipYaw = yaw + behind, speed = flat(going);
        huddle = Mth.lerp(0.25, huddle, cues.huddle);
        wide = Mth.lerp(0.35, wide, cues.wide);
        for (Leg leg : legs) {
            double y = leg.front ? yaw : hipYaw;
            Vec3 h = (leg.front ? chest : hipSpot).add(left(y).scale(leg.side * Mth.lerp(cues.curl, build.feet, build.feet * 1.5) * wide)).add(forward(y).scale((leg.front ? 0.12 : -0.08) + cues.curl * (leg.front ? 0.5 : 0.7)));
            if (huddle > 0.01) {
                Vec3 m = chest.lerp(hipSpot, 0.5).add(forward(y).scale(leg.front ? 0.55 : -0.55)).add(left(y).scale(leg.side * build.feet * 0.6));
                h = h.lerp(m, huddle);
            }
            leg.run = fresh ? Vec3.ZERO : leg.run.lerp(h.subtract(leg.home).multiply(1, 0, 1), 0.5);
            leg.home = h;
            if (fresh) {
                leg.foot = new Vec3(h.x, ground.at(h.x, h.z, at.y), h.z);
                leg.down = true;
                leg.t = 1;
            }
        }
        if (!fresh) before.copy(now);
        if (stride != Stride.STEPS) {
            if (cues.air || rear > 0.25 || cues.kick > 0.15) step(ground, speed);
            else strides(ground);
            horse = Mth.lerp(0.2, horse, cues.air || stride == Stride.SPRAWL ? 0 : Mth.clamp(gear - 1, 0, 1));
        } else {
            if (cues.bound <= 0 && speed > 0.42 && rear < 0.2) cues.bound = build.stand * 1.9;      // in a hurry it gallops, whatever it is about
            horse = Mth.lerp(0.22, horse, cues.bound > 0 && !cues.air && speed > 0.3 ? 1 : 0);
        }
        if (stride != Stride.STEPS) moving = Mth.lerp(0.2, moving, cues.air ? 0 : Math.min(1, speed * 7));
        else if (horse > 0.35 && cues.bound > 0) leap(ground, speed);
        else step(ground, speed);
        gallop = Mth.lerp(0.15, gallop, cues.air ? 0 : Mth.clamp((speed - 0.3) * 4, 0, 1));
        bound += speed * 1.15;
        slopes(ground);
        body(f, chest, hipYaw, speed);
        pose(look, speed, ground);
        if (fresh) before.copy(now);
    }

    private static Vec3 swung(Vec3 p, Vec3 about, double t) {
        double x = p.x - about.x, z = p.z - about.z, c = Math.cos(t), s = Math.sin(t);
        return new Vec3(about.x + x * c - z * s, p.y, about.z + x * s + z * c);
    }

    /** How far a foot can be from under its joint, one way, and still reach the ground. */
    private double reach() {
        double long_ = (build.arm + build.forearm) * 0.97, high = build.stand - build.wrist, wide = build.feet - build.joint;
        return Math.sqrt(Math.max(0.05, long_ * long_ - high * high - wide * wide));
    }

    /** One tick of all four feet on one clock. A foot that is down stays where it was put; one that is up is always on its way to where it will be needed. */
    private void strides(Ground ground) {
        double pace = 0;
        for (Leg leg : legs) pace = Math.max(pace, flat(leg.run));
        double u = pace / build.step(), want = stride == Stride.SPRAWL ? 1 : ease((u - 0.13) / 0.14) + ease((u - 0.36) / 0.22);
        gear = Mth.lerp(0.14, gear, want);
        int k = gear < 1 ? 0 : 1;
        double part = gear - k, stays = Mth.lerp(part, STAYS[k], STAYS[k + 1]), over = reach() * Mth.lerp(gear / 2, 1.3, 1.55), ticks = Math.max(4.5, over / stays / Math.max(0.01, pace));
        boolean going = pace > 0.014;
        if (going) beat += 1 / ticks;
        double n = 0, m = 0;
        int up = 0;
        for (Leg leg : legs) if (!leg.down) up++;
        for (Leg leg : legs) {
            double q = Mth.frac(beat + Mth.lerp(part, CLOCK[k][leg.index], CLOCK[k + 1][leg.index]));
            boolean stand = q < stays;
            Vec3 h = leg.home;
            if (leg.down) {
                leg.err = flat(leg.foot.subtract(h));
                if (going ? !stand && q < 0.94 : leg.err > 0.22 * build.step() && up == 0) {
                    leg.down = false;
                    leg.from = leg.foot;
                    leg.t = 0;
                    up++;
                }
            }
            if (!leg.down) {
                double t = going && !stand ? (q - stays) / (1 - stays) : 0;
                leg.t = Math.min(1, Math.max(leg.t + (going ? stand ? 0.34 : 0.02 : 0.15), t));
                double left = going ? (1 - leg.t) * (1 - stays) * ticks + stays * ticks * 0.5 : 0;
                Vec3 w = h.add(leg.run.scale(left));
                leg.to = new Vec3(w.x, ground.at(w.x, w.z, pos.y), w.z);
                double lift = Mth.lerp(Math.min(1, gear), 0.2, 0.34) + 0.3 * Math.max(0, gear - 1), e = ease(leg.t);
                leg.foot = leg.from.lerp(leg.to, e).add(0, Math.sin(Math.PI * Math.pow(leg.t, 0.8)) * lift * build.step() * (stride == Stride.SPRAWL ? 1.3 : 1), 0);
                if (leg.t >= 1) {
                    leg.foot = leg.to;
                    leg.down = true;
                    up--;
                    double force = Mth.clamp(0.25 + pace, 0, 1);
                    if (leg.front) foreV -= 0.015 + 0.035 * force;
                    else hindV -= 0.015 + 0.035 * force;
                    landing.paw(leg.index, leg.foot, force);
                }
            }
            double y = leg.down ? leg.foot.y : Math.min(leg.from.y, leg.to.y);
            if (leg.front) n += y;
            else m += y;
        }
        floorFore = Mth.lerp(0.4, floorFore, n / 2);
        floorHind = Mth.lerp(0.4, floorHind, m / 2);
    }

    /** One tick of a gallop: every foot has its own moment in the bound, and stays where it was put until the next. */
    private void leap(Ground ground, double speed) {
        double go = speed / cues.bound, ticks = 1 / Math.max(0.02, go);
        beat += go;
        double n = 0, m = 0;
        for (Leg leg : legs) {
            double q = Mth.frac(beat + BEAT[leg.index]);
            Vec3 h = leg.home;
            if (q < DOWN) {
                if (!leg.down) {
                    leg.foot = new Vec3(leg.to.x, ground.at(leg.to.x, leg.to.z, pos.y), leg.to.z);
                    leg.down = true;
                    leg.t = 1;
                    if (leg.front) foreV -= 0.05;
                    else hindV -= 0.05;
                    landing.paw(leg.index, leg.foot, 1);
                }
            } else {
                if (leg.down) {
                    leg.down = false;
                    leg.from = leg.foot;
                }
                double t = (q - DOWN) / (1 - DOWN), left = (1 - t) * (1 - DOWN) * ticks;
                Vec3 want = h.add(leg.run.scale(left + DOWN * ticks * 0.5));
                leg.to = new Vec3(want.x, ground.at(want.x, want.z, pos.y), want.z);
                leg.t = t;
                leg.length = Math.max(2, (1 - DOWN) * ticks);
                leg.foot = leg.from.lerp(leg.to, ease(t)).add(0, Math.sin(Math.PI * t) * 0.78 * build.step(), 0);
            }
            double y = leg.down ? leg.foot.y : Math.min(leg.from.y, leg.to.y);
            if (leg.front) n += y;
            else m += y;
        }
        floorFore = Mth.lerp(0.4, floorFore, n / 2);
        floorHind = Mth.lerp(0.4, floorHind, m / 2);
    }

    private void step(Ground ground, double speed) {
        int up = 0;
        for (Leg leg : legs) if (!leg.down) up++;
        double n = 0, a = 0, m = 0, b = 0;
        for (int i = 0; i < LEGS; i++) {
            Leg leg = legs[i];
            Vec3 h = leg.home;
            double run = flat(leg.run);
            if (cues.air) {
                leg.down = false;
                leg.t = 0.4;
                double way = leg.front ? 1 : -1;
                double out = leg.front || Double.isNaN(cues.heels) ? cues.stretch : cues.heels;
                Vec3 want = h.add(forward(yaw).scale(way * out * 1.1 * build.step())).add(0, (0.55 - 0.25 * Math.abs(out)) * build.step() + way * Math.sin(Math.toRadians(pitch)) * build.spine * 0.6, 0);
                if (cues.trail != 0) {
                    double turn = leg.front ? yaw : yawOf(now.hindWay);
                    want = cues.trail > 0 ? h.add(left(turn).scale(-0.42 * leg.side * build.feet)).add(forward(turn).scale(-0.8 * (build.arm + build.forearm)))
                            : h.add(left(turn).scale(0.2 * leg.side * build.feet)).add(forward(turn).scale(0.25 * build.arm));
                    want = new Vec3(want.x, ground.at(want.x, want.z, pos.y) + (cues.trail > 0 ? 0.24 : 0.04) * build.stand, want.z);
                }
                leg.foot = leg.foot.add(going).lerp(want, 0.4);
                leg.from = leg.foot;
                leg.to = new Vec3(h.x, ground.at(h.x, h.z, pos.y), h.z);
                leg.length = 3;
                continue;
            }
            if (leg.front && rear > 0.25) {                          // off the ground with the shoulders
                leg.down = false;
                leg.t = 0.45;
                leg.length = 5;
                leg.from = leg.foot = leg.foot.lerp(h.add(0, build.stand * 0.6 * rear, 0), 0.45);
                leg.to = new Vec3(h.x, ground.at(h.x, h.z, pos.y), h.z);
                continue;
            }
            if (!leg.front && cues.kick > 0.15) {
                leg.down = false;
                leg.t = 0.4;
                leg.length = 5;
                leg.from = leg.foot = leg.foot.lerp(h.add(forward(yaw).scale(-1.5 * build.step() * cues.kick)).add(0, build.stand * 0.55 * cues.kick, 0), 0.6);
                leg.to = new Vec3(h.x, ground.at(h.x, h.z, pos.y), h.z);
                continue;
            }
            leg.err = flat(leg.foot.subtract(h)) / ((0.4 + 0.8 * Math.min(1, run * 1.5)) * build.step());
            if (leg.down) {
                leg.idle = leg.err > 0.35 && run < 0.02 ? leg.idle + 1 : 0;
                Leg beside = legs[i ^ 1], along = legs[(i + 2) % 4];
                boolean fast = run > 0.42, free = (beside.down || fast) && (along.down || fast);
                if ((leg.err > 1 && free && up < (fast ? 3 : 2)) || leg.err > 2.2 || leg.idle > 8 + i * 3 && up == 0) {
                    leg.down = false;
                    leg.t = 0;
                    leg.idle = 0;
                    leg.from = leg.foot;
                    leg.length = Mth.clamp(build.slow - run * 6, build.fast, build.slow);
                    leg.lift = Mth.clamp(0.28 + run * 0.7, 0.3, 0.75) * build.lift;
                    up++;
                }
            }
            if (!leg.down) {
                if (leg.t < 0.75) {
                    double left = (1 - leg.t) * leg.length, stand = Math.min(4, 0.7 * build.step() / Math.max(0.06, run));
                    Vec3 want = h.add(leg.run.scale(left + stand));
                    Vec3 over = want.subtract(h);
                    double most = 1.5 * build.step();
                    if (flat(over) > most) want = h.add(over.scale(most / flat(over)));
                    leg.to = new Vec3(want.x, ground.at(want.x, want.z, pos.y), want.z);
                }
                leg.t = Math.min(1, leg.t + 1 / leg.length);
                double e = ease(leg.t), arch = Math.sin(Math.PI * leg.t) * leg.lift;
                leg.foot = leg.from.lerp(leg.to, e).add(0, arch, 0);
                if (leg.t >= 1) {
                    leg.foot = leg.to;
                    leg.down = true;
                    up--;
                    double force = Mth.clamp(0.2 + run, 0, 1);
                    if (leg.front) foreV -= 0.02 + 0.05 * force;
                    else hindV -= 0.02 + 0.05 * force;
                    landing.paw(i, leg.foot, force);
                }
            }
        }
        for (Leg leg : legs) {
            double y = leg.down ? leg.foot.y : Math.min(leg.from.y, leg.to.y);
            if (leg.front) {
                n += y;
                a++;
            } else {
                m += y;
                b++;
            }
        }
        floorFore = cues.air ? pos.y : Mth.lerp(0.4, floorFore, n / a);
        floorHind = cues.air ? pos.y : Mth.lerp(0.4, floorHind, m / b);
    }

    /** How far the ground tips it over to its right, in degrees; how far a hump in the ground under its belly lifts it. */
    private double slant, hump;

    /** Uphill and downhill come by themselves, from where its feet are. This is the rest of what uneven ground does to it. */
    private void slopes(Ground ground) {
        double tips = 0, up = 0;
        if (!cues.air && rear < 0.2 && cues.curl <= 0) {
            for (int i = 0; i < LEGS; i += 2) if (legs[i].down && legs[i + 1].down) tips += Math.toDegrees(Math.atan2(legs[i].foot.y - legs[i + 1].foot.y, build.feet * 2.4)) * 0.4;
            Vec3 m = pos.add(forward(yaw).scale(build.shoulders)).lerp(hipSpot, 0.5);
            double feet = (floorFore + floorHind) / 2, g = ground.at(m.x, m.z, feet);
            if (g > feet + 0.3 && g < feet + 1.6) up = (g - feet - 0.3) * 0.7;
        }
        slant = Mth.lerp(0.18, slant, Mth.clamp(tips, -15, 15));
        hump = Mth.lerp(0.2, hump, up);
    }

    /** What is under this, if it is ground it could stand on from here, and not a wall. */
    private static double under(Ground ground, Vec3 p, double floor) {
        double g = ground.at(p.x, p.z, floor + 0.3);
        return g > floor + 1.6 ? floor : g;
    }

    private void body(Vec3 f, Vec3 chest, double hipYaw, double speed) {
        double pull = 0.2 * cues.snap, wave = gallop * 0.3 * build.bob;
        foreV = foreV * 0.58 + (build.stand * cues.fore - foreY) * pull;
        foreY += foreV;
        hindV = hindV * 0.58 + (build.stand * cues.hind - hindY) * pull;
        hindY += hindV;
        double rock = horse * (stride == Stride.STEPS ? 0.5 : 0.4) * build.step(), b = beat * Math.PI * 2;                     // shoulders and hips see-saw, each lowest over its own feet
        wave *= stride == Stride.STEPS ? 1 - horse : 0;
        double fy = floorFore + hump + foreY + Math.sin(bound) * wave - Math.cos(b - 4.1) * rock, hy = floorHind + hump + hindY + Math.sin(bound + 2.4) * wave - Math.cos(b - 0.8) * rock;
        leanV = leanV * 0.6 + (Mth.clamp(turning * (1.2 + speed * 5) * build.lean, -24, 24) - lean) * 0.16;           // into the turn, more the faster
        lean += leanV;
        double walk = stride == Stride.HOOVES ? moving * Math.max(0, 1 - gear) : 0, trot = stride == Stride.HOOVES ? moving * Math.max(0, 1 - Math.abs(gear - 1)) : 0, one = build.step();
        if (stride != Stride.STEPS) {                              // a walk rises over each foot, a trot springs from pair to pair
            fy += Math.sin(b * 2 + 1.2) * (0.035 * walk + 0.075 * trot) * one;
            hy += Math.sin(b * 2 - 0.4) * (0.035 * walk + 0.075 * trot) * one;
        }
        Vec3 c = new Vec3(chest.x, fy, chest.z), h = new Vec3(hipSpot.x, hy, hipSpot.z);
        if (walk > 0.01) {                                         // and the weight goes over to the side that carries it
            c = c.add(left(yaw).scale(Math.sin(b + 3.6) * 0.075 * walk * one));
            h = h.add(left(hipYaw).scale(Math.sin(b + 5.2) * 0.075 * walk * one));
        }
        if (stride == Stride.SPRAWL) {                             // shoulders one way, hips the other
            c = c.add(left(yaw).scale(Math.sin(b + 1.6) * 0.17 * sway * moving));
            h = h.add(left(hipYaw).scale(Math.sin(b + 1.6) * -0.2 * sway * moving));
        }
        // flat out the hips are drawn up under it and thrown back again
        h = h.add(forward(hipYaw).scale(Mth.lerp(horse, Math.max(0, Math.cos(bound + 0.6)) * gallop * 0.4, (stride == Stride.STEPS ? 0.68 : 0.5) * Math.max(0, -Math.cos(b - 2.4)) * build.step())));
        rear += Mth.clamp(cues.rear - rear, -0.3, 0.13 * cues.snap);
        roll = Mth.lerp(0.22 * Math.min(1.5, cues.snap), roll, cues.roll);
        if (rear > 0.01) {                                         // the shoulders swing up round the hips
            Vec3 flat = c.subtract(h).multiply(1, 0, 1).normalize();
            double a = rear * 0.92, l = build.spine * 0.96;
            c = c.lerp(h.add(flat.scale(Math.cos(a) * l)).add(0, Math.sin(a) * l, 0), Math.min(1, rear * 3));
        }
        pitch = Mth.lerp(Math.min(0.8, 0.32 * cues.snap), pitch, cues.pitch);
        arch = Mth.lerp(Math.min(0.8, 0.3 * cues.snap), arch, cues.arch);
        if (Math.abs(pitch) > 0.2) {                               // round its middle, as anything that has left the ground goes
            Vec3 m = c.lerp(h, 0.5), d = c.subtract(m), flat = d.multiply(1, 0, 1);
            double a = Math.atan2(d.y, flat.length()) + Math.toRadians(pitch), l = d.length();
            Vec3 to = flat.normalize().scale(Math.cos(a) * l).add(0, Math.sin(a) * l, 0);
            c = m.add(to);
            h = m.subtract(to);
        }
        Vec3 along = c.subtract(h).normalize();
        double r = Math.toRadians(lean + roll + slant);
        now.chest = c;
        now.hips = h;
        if (stride == Stride.SPRAWL) f = forward(yaw + Math.sin(b + 1.6) * 15 * sway * moving);
        now.foreWay = f.scale(0.72).add(along.scale(0.28)).add(0, (c.y - h.y) * 0.12, 0).normalize().lerp(along, Math.min(1, rear * 1.4 + Math.abs(pitch) / 22)).normalize();
        now.hindWay = along;
        now.foreUp = tilted(now.foreWay, r);
        now.hindUp = tilted(now.hindWay, Math.toRadians(lean * 0.6 + roll + slant));
        now.back = c.lerp(h, 0.5).add(now.foreWay.subtract(along).scale(0.55)).add(0, 0.1 + build.hump + arch + 0.22 * gallop * build.bob * Math.cos(bound + 1.2) + cues.curl * 0.12, 0);
    }

    /** Upright for something pointing this way, tipped over to its right by so much. */
    private static Vec3 tilted(Vec3 way, double r) {
        Vec3 l = new Vec3(0, 1, 0).cross(way);
        l = l.lengthSqr() < 1.0E-5 ? new Vec3(1, 0, 0) : l.normalize();
        Vec3 u = way.cross(l);
        return u.scale(Math.cos(r)).subtract(l.scale(Math.sin(r))).normalize();
    }

    private void pose(float look, double speed, Ground ground) {
        Frame b = now;
        Vec3 l = b.foreLeft();
        b.neck = b.chest.add(b.foreWay.scale(0.62 * build.step())).add(b.foreUp.scale(0.3 * build.step()));
        double hy = yaw + Mth.clamp(look + cues.glance, -95, 95);
        // the head goes on a loose spring, out along the way it looks
        Vec3 out = forward(yaw + (hy - yaw) * 0.55), side = left(yaw + (hy - yaw) * 0.55);
        Vec3 want = b.neck.add(side.scale(cues.head.x)).add(0, cues.head.y + (stride == Stride.HOOVES ? Math.sin(beat * Math.PI * 4 + 2.4) * 0.07 * moving * Math.max(0, 1 - gear) * build.step() + Math.cos(beat * Math.PI * 2 - 4.1) * 0.14 * horse * build.step() : -Math.cos(beat * Math.PI * 2 - 3.3) * 0.2 * horse * build.step()) + Math.sin(bound + 0.8) * gallop * 0.12 * build.bob, 0).add(out.scale(cues.head.z * (1 + 0.15 * gallop)));
        Vec3 reach = want.subtract(b.neck);
        if (reach.length() > build.neck * 1.12) want = b.neck.add(reach.normalize().scale(build.neck * 1.12));
        double low = Mth.clamp(under(ground, want, floorFore), floorFore - 0.8, floorFore + 1.6) + build.nose;      // the ground may come up before its nose, or go down
        if (want.y < low) want = new Vec3(want.x, low, want.z);
        headAt = headAt.distanceToSqr(want) > 25 ? want : headAt.add(going).lerp(want, Math.min(0.9, 0.38 * cues.snap));
        double p = Math.toRadians(cues.nod);
        Vec3 w = forward(hy).scale(Math.cos(p)).add(0, Math.sin(p), 0);
        headWay = headWay.lerp(w, Math.min(0.9, 0.4 * cues.snap));
        headWay = headWay.lengthSqr() < 1.0E-4 ? w : headWay.normalize();
        tilt = Mth.lerp(Math.min(0.9, 0.4 * cues.snap), tilt, cues.tilt);
        jaw = Mth.lerp(0.45, jaw, cues.jaw);
        b.head = headAt;
        b.headWay = headWay;
        b.headUp = tilted(headWay, Math.toRadians(tilt + lean * 0.5));
        b.jaw = jaw;
        Vec3 hl = b.hindLeft();
        for (Leg leg : legs) {
            int i = leg.index;
            Vec3 foot = leg.foot;
            if (leg.front) {
                pawed[i] = Mth.lerp(Math.min(0.85, 0.42 * cues.snap), pawed[i], cues.paw[i]);
                Vec3 to = cues.reach[i] == null ? new Vec3(build.joint * 1.1, -0.35 * build.step(), build.arm * 1.28) : cues.reach[i];
                held[i] = held[i] == null || pawed[i] < 0.05 ? to : held[i].lerp(to, Math.min(0.9, 0.4 * cues.snap));
                if (pawed[i] > 0.02) foot = foot.lerp(b.chest.add(l.scale(leg.side * held[i].x)).add((cues.level ? forward(yaw) : b.foreWay).scale(held[i].z)).add(0, held[i].y, 0), pawed[i]);
            }
            Vec3 top, ankle, toward;
            double one, two;
            if (leg.front) {
                top = b.chest.add(l.scale(leg.side * build.joint)).add(b.foreUp.scale(-0.12)).add(b.foreWay.scale(0.12));
                ankle = foot.add(b.foreWay.scale(-0.1)).add(0, build.wrist, 0);
                toward = b.foreWay.scale(-1);
                Vec3 ahead = forward(yaw), aside = left(yaw).scale(leg.side);
                if (cues.elbow[i] != null || bent[i] != null) {
                    Vec3 e = cues.elbow[i] == null ? toward : aside.scale(cues.elbow[i].x).add(0, cues.elbow[i].y, 0).add(ahead.scale(cues.elbow[i].z)).normalize();
                    bent[i] = bent[i] == null ? toward.lerp(e, 0.4) : bent[i].lerp(e, 0.4);
                    toward = bent[i];
                    if (cues.elbow[i] == null && bent[i].distanceTo(e) < 0.05) bent[i] = null;
                }
                one = build.arm;
                two = build.forearm;
            } else {
                top = b.hips.add(hl.scale(leg.side * build.hip)).add(b.hindUp.scale(-0.08));
                ankle = foot.add(b.hindWay.scale(-build.heelBack)).add(0, build.heelUp, 0);
                toward = b.hindWay;
                one = build.thigh;
                two = build.shin;
            }
            Vec3 d = ankle.subtract(top);
            double most = (one + two) * 0.985;
            if (d.length() > most) {
                Vec3 shift = top.add(d.normalize().scale(most)).subtract(ankle);
                ankle = ankle.add(shift);
                foot = foot.add(shift);
            }
            b.top[i] = top;
            b.ankle[i] = ankle;
            b.foot[i] = foot;
            b.bend[i] = joint(top, ankle, one, two, toward);
            if (leg.front) {
                Vec3 ahead = forward(yaw), aside = left(yaw).scale(leg.side), up = new Vec3(0, 1, 0);
                Vec3 to = cues.point[i] == null ? ankle.subtract(b.bend[i]).normalize() : aside.scale(cues.point[i].x).add(0, cues.point[i].y, 0).add(ahead.scale(cues.point[i].z)).normalize();
                Vec3 back = cues.palm[i] == null ? up.subtract(ahead.scale(0.4)) : aside.scale(-cues.palm[i].x).add(0, -cues.palm[i].y, 0).add(ahead.scale(-cues.palm[i].z));
                double k = ease(pawed[i] * 1.5);
                to = ahead.lerp(to, k).normalize();
                back = up.lerp(back.normalize(), k);
                b.raised[i] = pawed[i];
                b.point[i] = b.point[i] == null ? to : Turning.toward(b.point[i], to, 0.6, 42, up);
                b.backs[i] = b.backs[i] == null ? Pieces.square(b.point[i], back) : Turning.turned(b.backs[i], b.point[i], back, 0.6);
            }
            Vec3 faces = leg.front ? b.foreWay : b.hindWay;
            fronts(b.front, i * 3, b.bend[i].subtract(top), faces);
            fronts(b.front, i * 3 + 1, ankle.subtract(b.bend[i]), faces);
            fronts(b.front, i * 3 + 2, foot.subtract(ankle), faces);
        }
        // the tail: every piece hangs from the one before and comes along late
        Vec3 root = b.hips.add(b.hindWay.scale(-0.55 * build.step())).add(b.hindUp.scale(0.22 * build.step())), way = b.hindWay.scale(-1).add(0, 0.1 - cues.curl * 0.4, 0).normalize();
        b.tail[0] = tail[0] = root;
        double whip = 0.3 + Math.min(0.4, Math.abs(cues.lash) * 0.07);      // lashed, it is all muscle
        taut = Mth.lerp(0.5, taut, cues.taut);
        for (int i = told.length - 1; i > 0; i--) told[i] = cues.taut > 0 && taut < 0.3 ? new double[]{cues.sweep, cues.hoist} : told[i - 1];
        told[0] = new double[]{cues.sweep, cues.hoist};
        Vec3 behind = b.hindWay.multiply(-1, 0, -1).normalize(), beside = hl.multiply(1, 0, 1).normalize(), held = root;
        for (int i = 1; i <= build.tail; i++) {
            way = way.add(hl.scale(cues.lash * 0.2 + Math.sin(bound * 0.7 + pos.x + pos.z - i * 0.7) * 0.04)).add(0, i < 3 ? -0.1 : 0.05 + gallop * 0.05, 0).normalize();
            Vec3 stiff = tail[i - 1].add(way.scale(build.tailBone)), d = tail[i].add(0, -0.02, 0).lerp(stiff, whip).subtract(tail[i - 1]);
            tail[i] = tail[i - 1].add((d.lengthSqr() < 1.0E-5 ? way : d.normalize()).scale(build.tailBone));
            if (taut > 0.01) {
                double past = (i - 1) * 2.6 / build.tail, g = past - (int) past;
                double[] m = told[(int) past], n = told[(int) past + 1];
                double round = Math.toRadians(Mth.lerp(g, m[0], n[0])), high = Math.toRadians(Mth.lerp(g, m[1], n[1]));
                held = held.add(behind.scale(Math.cos(round) * Math.cos(high)).add(beside.scale(Math.sin(round) * Math.cos(high))).add(0, Math.sin(high), 0).scale(build.tailBone));
                tail[i] = tail[i].lerp(held, taut);
            }
            double lies = under(ground, tail[i], floorHind) + 0.15;
            if (tail[i].y < lies) tail[i] = new Vec3(tail[i].x, lies, tail[i].z);
            b.tail[i] = tail[i];
            fronts(b.tailUp, i - 1, tail[i].subtract(tail[i - 1]), b.hindUp);
        }
    }

    private static void fronts(Vec3[] all, int i, Vec3 bone, Vec3 wants) {
        if (bone.lengthSqr() < 1.0E-6) return;
        Vec3 d = bone.normalize();
        all[i] = all[i] == null ? Pieces.square(d, wants) : Turning.turned(all[i], d, wants, 0.3);
    }

    static Vec3 joint(Vec3 a, Vec3 b, double one, double two, Vec3 toward) {
        Vec3 d = b.subtract(a);
        double l = Math.max(0.05, d.length());
        d = d.scale(1 / l);
        double along = Mth.clamp((one * one - two * two + l * l) / (2 * l), -one, one), off = Math.sqrt(Math.max(0, one * one - along * along));
        Vec3 side = toward.subtract(d.scale(toward.dot(d)));
        side = side.lengthSqr() < 1.0E-5 ? new Vec3(0, 1, 0) : side.normalize();
        return a.add(d.scale(along)).add(side.scale(off));
    }
}
