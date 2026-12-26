package IGoByJake.quicreate.boss.body;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A body carried on any number of legs, with arms and a head, simulated on both sides every tick. Feet that are down stay
 * put; a foot steps when the body has left it behind, never next to one that is in the air; the body hangs between them,
 * dips on every landing, leans into a turn and over the leg that carries it. Arms are weights on springs that go where a
 * move wants them. Everything is in blocks, in the world.
 */
public final class Strider {
    /**
     * One leg. Hip and resting place from the middle of the body: left, up, forward.
     *
     * @param a      upper bone; b lower bone; c how high the ankle stands over the foot
     * @param kneeUp the knee sticks up and out like an insect's; otherwise it bends backward like a bird's
     */
    public record Leg(Vec3 hip, Vec3 rest, double a, double b, double c, boolean kneeUp) {
        Leg other() {
            return new Leg(hip.multiply(-1, 1, 1), rest.multiply(-1, 1, 1), a, b, c, kneeUp);
        }
    }

    /** An arm: its shoulder, its two bones, and where the hand hangs when nothing is asked of it (from the shoulder: left, up, forward). */
    public record Arm(Vec3 root, double a, double b, Vec3 rest, boolean elbowUp) {
        Arm other() {
            return new Arm(root.multiply(-1, 1, 1), a, b, rest.multiply(-1, 1, 1), elbowUp);
        }
    }

    /**
     * @param stand height of the body; stride how far a foot may be left behind
     * @param slow  ticks a step takes at a walk, and in a hurry; lift how high a foot comes up
     * @param sway  how far it leans over the leg that carries it, 0 to 1; lean into turns, in degrees for each degree a tick
     * @param head  root of the neck, from the middle of the body
     */
    public record Build(List<Leg> legs, List<Arm> arms, double stand, double stride, double slow, double fast, double lift, double sway, double lean, Vec3 head) {
        /** Legs and arms are given for the left; the right ones are made. */
        static Build both(List<Leg> left, List<Arm> arms, double stand, double stride, double slow, double fast, double lift, double sway, double lean, Vec3 head) {
            List<Leg> l = new java.util.ArrayList<>();
            for (Leg g : left) {
                l.add(g);
                l.add(g.other());
            }
            List<Arm> a = new java.util.ArrayList<>();
            for (Arm g : arms) {
                a.add(g);
                if (g.root.x != 0) a.add(g.other());
            }
            return new Build(l, a, stand, stride, slow, fast, lift, sway, lean, head);
        }

        public static final Build CRAB = both(List.of(
                new Leg(new Vec3(1.35, -0.1, 0.9), new Vec3(3.9, 0, 2.2), 2.1, 2.55, 0.1, true), new Leg(new Vec3(1.45, -0.1, 0), new Vec3(4.4, 0, 0.1), 2.2, 2.65, 0.1, true), new Leg(new Vec3(1.3, -0.1, -0.9), new Vec3(3.8, 0, -2.1), 2.1, 2.55, 0.1, true)),
                List.of(new Arm(new Vec3(1.3, 0, 1.5), 1.7, 1.5, new Vec3(1.0, 0.2, 1.6), true)), 1.75, 1.15, 6, 3, 0.85, 0, 1.2, new Vec3(0, 0.25, 1.9));
    }

    public static final class Cues {
        /** How high the body rides, 1 = standing; moved from there (left, up, forward). */
        public double height;
        public Vec3 shift;
        /** Nose up, rolled to its right, twisted to its right, in degrees. */
        public double pitch, roll, twist;
        /** How the head is held, from the root of the neck, and turned. */
        public Vec3 head;
        public double nod, tilt, glance, jaw;
        /** Where each hand should be, from its shoulder (left, up, forward); null = at rest. Which way it points; null = along the arm. */
        public final Vec3[] hand, point;
        /** Feet held off the ground, and where (from the hip); null = on it. */
        public final Vec3[] foot;
        public double snap, handSnap;
        public boolean air;

        Cues(Build b) {
            hand = new Vec3[b.arms.size()];
            point = new Vec3[b.arms.size()];
            foot = new Vec3[b.legs.size()];
        }

        public void rest() {
            height = snap = handSnap = 1;
            shift = Vec3.ZERO;
            pitch = roll = twist = nod = tilt = glance = 0;
            jaw = 0.05;
            head = new Vec3(0, 0.3, 0.6);
            java.util.Arrays.fill(hand, null);
            java.util.Arrays.fill(point, null);
            java.util.Arrays.fill(foot, null);
            air = false;
        }
    }

    public static final class Frame {
        public Vec3 body = Vec3.ZERO, way = new Vec3(0, 0, 1), up = new Vec3(0, 1, 0), neck = Vec3.ZERO, head = Vec3.ZERO, headWay = way, headUp = up;
        public final Vec3[] hip, knee, ankle, foot, root, elbow, hand, point;
        public double jaw;

        public Frame(Build b) {
            int n = b.legs.size(), m = b.arms.size();
            hip = new Vec3[n];
            knee = new Vec3[n];
            ankle = new Vec3[n];
            foot = new Vec3[n];
            root = new Vec3[m];
            elbow = new Vec3[m];
            hand = new Vec3[m];
            point = new Vec3[m];
        }

        public Vec3 left() {
            return up.cross(way).normalize();
        }

        /** A place on the body: left, up, forward of its middle. */
        public Vec3 at(double left, double high, double ahead) {
            return body.add(left().scale(left)).add(up.scale(high)).add(way.scale(ahead));
        }

        public Vec3 at(Vec3 p) {
            return at(p.x, p.y, p.z);
        }

        public void between(Frame a, Frame b, double t) {
            body = a.body.lerp(b.body, t);
            neck = a.neck.lerp(b.neck, t);
            head = a.head.lerp(b.head, t);
            way = Turning.mid(a.way, b.way, t);
            up = Turning.mid(a.up, b.up, t);
            headWay = Turning.mid(a.headWay, b.headWay, t);
            headUp = Turning.mid(a.headUp, b.headUp, t);
            jaw = Mth.lerp(t, a.jaw, b.jaw);
            Vec3[][] x = {hip, knee, ankle, foot, root, elbow, hand}, p = {a.hip, a.knee, a.ankle, a.foot, a.root, a.elbow, a.hand}, q = {b.hip, b.knee, b.ankle, b.foot, b.root, b.elbow, b.hand};
            for (int i = 0; i < x.length; i++) Turning.mid(x[i], p[i], q[i], t);
            for (int i = 0; i < point.length; i++) point[i] = a.point[i] == null ? b.point[i] : Turning.mid(a.point[i], b.point[i], t);
        }
    }

    public final Build build;
    public final Frame now, before;
    public final Cues cues;
    public Gait.Landing landing = (leg, at, force) -> { };
    /** Its legs, longer or shorter than built; a leg that is lame drags and carries nothing. */
    public double tall = 1;
    public final boolean[] lame;
    private double tallNow = 1;
    private final Vec3[] foot, from, to, home, run, handV;
    private final double[] t, length, lift;
    private final boolean[] down;
    private boolean started;
    private Vec3 pos = Vec3.ZERO, going = Vec3.ZERO, shift = Vec3.ZERO, over = Vec3.ZERO, headAt = Vec3.ZERO, headWay = new Vec3(0, 0, 1);
    private double yaw, turning, high, highV, pitch, roll, twist, jaw, tilt, floor;

    public Strider(Build build) {
        this.build = build;
        now = new Frame(build);
        before = new Frame(build);
        cues = new Cues(build);
        cues.rest();
        int n = build.legs.size();
        foot = new Vec3[n];
        from = new Vec3[n];
        to = new Vec3[n];
        home = new Vec3[n];
        run = new Vec3[n];
        t = new double[n];
        length = new double[n];
        lift = new double[n];
        down = new boolean[n];
        lame = new boolean[n];
        handV = new Vec3[build.arms.size()];
    }

    public boolean ready() {
        return started && before.hip[0] != null;
    }

    public boolean down(int leg) {
        return down[leg];
    }

    public Vec3 foot(int leg) {
        return foot[leg];
    }

    private static Vec3 local(Vec3 v, double yaw) {
        return Gait.left(yaw).scale(v.x).add(0, v.y, 0).add(Gait.forward(yaw).scale(v.z));
    }

    public void tick(Vec3 at, float face, float look, Gait.Ground ground) {
        boolean fresh = !started || at.distanceToSqr(pos) > 100;
        if (fresh) {
            started = true;
            pos = at;
            yaw = face;
            going = shift = over = Vec3.ZERO;
            high = build.stand * tall;
            tallNow = tall;
            highV = pitch = roll = twist = 0;
            floor = at.y;
        } else before.between(now, now, 0);
        Vec3 moved = at.subtract(pos);
        going = going.lerp(moved, 0.5);
        turning = Mth.lerp(0.45, turning, Mth.wrapDegrees(face - yaw));
        pos = at;
        yaw = face;
        tallNow = Mth.lerp(0.12, tallNow, tall);
        step(ground, fresh);
        double k = Math.min(0.9, 0.2 * cues.snap);
        shift = shift.lerp(cues.shift, k);
        pitch = Mth.lerp(k, pitch, cues.pitch);
        roll = Mth.lerp(k, roll, cues.roll + Mth.clamp(turning * build.lean, -16, 16));
        twist = Mth.lerp(k, twist, cues.twist);
        jaw = Mth.lerp(0.45, jaw, cues.jaw);
        double y = 0, n = 0;
        Vec3 stance = Vec3.ZERO;
        int held = 0;
        for (int i = 0; i < foot.length; i++) {
            y += down[i] ? foot[i].y : Math.min(from[i].y, to[i].y);
            n++;
            if (down[i] && !lame[i]) {
                stance = stance.add(foot[i].subtract(at).multiply(1, 0, 1));
                held++;
            }
        }
        floor = cues.air ? at.y : Mth.lerp(0.4, floor, y / n);
        over = over.lerp(held == 0 || cues.air ? Vec3.ZERO : stance.scale(build.sway / held), 0.2);
        highV = highV * 0.6 + (build.stand * tallNow * cues.height - high) * 0.17 * cues.snap;
        high += highV;
        double p = Math.toRadians(pitch);
        Vec3 f = Gait.forward(yaw + twist).scale(Math.cos(p)).add(0, Math.sin(p), 0), up = Turning.tilted(f, Math.toRadians(roll));
        now.way = f;
        now.up = up;
        now.body = new Vec3(at.x, floor + high, at.z).add(over).add(local(shift, yaw));
        legs();
        head(f, up, look, fresh);
        arms(fresh);
        if (fresh) before.between(now, now, 0);
    }

    private void step(Gait.Ground ground, boolean fresh) {
        int up = 0;
        for (boolean d : down) if (!d) up++;
        double size = build.stride * Math.max(0.6, tallNow);
        for (int i = 0; i < foot.length; i++) {
            Vec3 h = pos.add(local(build.legs.get(i).rest.multiply(1, 0, 1), yaw));
            run[i] = fresh ? Vec3.ZERO : run[i].lerp(h.subtract(home[i]).multiply(1, 0, 1), 0.5);
            home[i] = h;
            if (fresh) {
                foot[i] = from[i] = to[i] = new Vec3(h.x, ground.at(h.x, h.z, pos.y), h.z);
                down[i] = true;
                t[i] = 1;
                continue;
            }
            double fast = Gait.flat(run[i]);
            Vec3 held = cues.foot[i];
            if (cues.air && held == null) held = build.legs.get(i).rest.multiply(0.75, 0, 0.8).add(0, -0.62 * build.stand * tallNow, 0);
            if (held != null) {
                down[i] = false;
                t[i] = 0.5;
                length[i] = 5;
                foot[i] = foot[i].add(going).lerp(now.hip[i].add(local(held, yaw)), Math.min(0.9, 0.35 * cues.snap));
                from[i] = foot[i];
                to[i] = new Vec3(h.x, ground.at(h.x, h.z, pos.y), h.z);
                continue;
            }
            if (lame[i] && down[i]) {                                // comes along behind, scraping
                if (Gait.flat(foot[i].subtract(h)) > size * 1.5) {
                    Vec3 d = foot[i].subtract(h).multiply(1, 0, 1).normalize().scale(size * 1.5).add(h);
                    foot[i] = new Vec3(d.x, ground.at(d.x, d.z, pos.y), d.z);
                }
                continue;
            }
            if (down[i]) {
                double err = Gait.flat(foot[i].subtract(h)) / (size * (0.5 + 0.6 * Math.min(1, fast * 2)));
                boolean beside = down[i ^ 1] || foot.length > 4 && fast > 0.35, along = (i < 2 || down[i - 2]) && (i + 2 >= foot.length || down[i + 2]);
                if (err > 1 && beside && along && up < Math.max(1, foot.length / 2) || err > 2.3 && beside) {
                    down[i] = false;
                    t[i] = 0;
                    from[i] = foot[i];
                    length[i] = Mth.clamp(build.slow - fast * 7, build.fast, build.slow);
                    lift[i] = build.lift * Mth.clamp(0.7 + fast, 0.7, 1.2);
                    up++;
                }
            }
            if (!down[i]) {
                if (t[i] < 0.75) {
                    Vec3 ahead = run[i].scale((1 - t[i]) * length[i] + Math.min(5, 0.75 * size / Math.max(0.05, fast)));
                    if (Gait.flat(ahead) > size * 1.4) ahead = ahead.scale(size * 1.4 / Gait.flat(ahead));
                    Vec3 w = h.add(ahead);
                    to[i] = new Vec3(w.x, ground.at(w.x, w.z, pos.y), w.z);
                }
                t[i] = Math.min(1, t[i] + 1 / length[i]);
                foot[i] = from[i].lerp(to[i], Gait.ease(t[i])).add(0, Math.sin(Math.PI * t[i]) * lift[i], 0);
                if (t[i] >= 1) {
                    foot[i] = to[i];
                    down[i] = true;
                    up--;
                    highV -= (0.05 + 0.1 * Math.min(1, fast)) / Math.sqrt(foot.length) * Math.sqrt(build.stand);
                    landing.paw(i, foot[i], Mth.clamp(0.3 + fast, 0, 1));
                }
            }
        }
    }

    private void legs() {
        for (int i = 0; i < foot.length; i++) {
            Leg g = build.legs.get(i);
            Vec3 hip = now.at(g.hip), f = foot[i], ankle = f.add(0, g.c * tallNow, 0), d = ankle.subtract(hip);
            double a = g.a * tallNow, b = g.b * tallNow, most = (a + b) * 0.985;
            if (d.length() > most) {
                Vec3 by = hip.add(d.normalize().scale(most)).subtract(ankle);
                ankle = ankle.add(by);
                f = f.add(by);
            }
            Vec3 out = f.subtract(now.body).multiply(1, 0, 1);
            out = out.lengthSqr() < 0.01 ? now.left() : out.normalize();
            now.hip[i] = hip;
            now.foot[i] = f;
            now.ankle[i] = ankle;
            now.knee[i] = Gait.joint(hip, ankle, a, b, g.kneeUp ? out.scale(0.45).add(0, 1, 0) : now.way.multiply(-1, 0, -1));
        }
    }

    private void head(Vec3 f, Vec3 up, float look, boolean fresh) {
        now.neck = now.at(build.head);
        double hy = yaw + twist + Mth.clamp(look + cues.glance, -110, 110);
        Vec3 want = now.neck.add(local(cues.head, yaw + twist + Mth.clamp(look, -60, 60) * 0.6));
        headAt = fresh || headAt.distanceToSqr(want) > 36 ? want : headAt.add(going).lerp(want, Math.min(0.9, 0.36 * cues.snap));
        double p = Math.toRadians(cues.nod);
        Vec3 w = Gait.forward(hy).scale(Math.cos(p)).add(0, Math.sin(p), 0);
        headWay = fresh ? w : Turning.mid(headWay, w, Math.min(0.9, 0.36 * cues.snap));
        tilt = Mth.lerp(Math.min(0.9, 0.35 * cues.snap), tilt, cues.tilt);
        now.head = headAt;
        now.headWay = headWay;
        now.headUp = Turning.tilted(headWay, Math.toRadians(tilt + roll * 0.5));
        now.jaw = jaw;
    }

    private void arms(boolean fresh) {
        for (int i = 0; i < handV.length; i++) {
            Arm g = build.arms.get(i);
            Vec3 root = now.at(g.root), want = cues.hand[i] == null ? g.rest : cues.hand[i];
            Vec3 at = root.add(now.left().scale(want.x)).add(now.up.scale(want.y)).add(now.way.scale(want.z));
            if (fresh || now.hand[i] == null) {
                now.hand[i] = at;
                handV[i] = Vec3.ZERO;
            }
            double snap = 0.13 * cues.handSnap;                    // a weight on a spring: it swings past and comes back
            handV[i] = handV[i].scale(0.62).add(at.subtract(now.hand[i].add(going)).scale(snap));
            Vec3 hand = now.hand[i].add(going).add(handV[i]), d = hand.subtract(root);
            double most = (g.a + g.b) * 0.985, least = Math.abs(g.a - g.b) + 0.15;
            if (d.length() > most) hand = root.add(d.normalize().scale(most));
            else if (d.length() < least) hand = root.add((d.lengthSqr() < 1.0E-4 ? now.way : d.normalize()).scale(least));
            now.root[i] = root;
            now.hand[i] = hand;
            Vec3 side = now.left().scale(g.root.x > 0 ? 1 : g.root.x < 0 ? -1 : 0);
            now.elbow[i] = Gait.joint(root, hand, g.a, g.b, g.elbowUp ? now.up.add(side.scale(0.5)).subtract(now.way.scale(g.root.x == 0 ? 0.9 : 0)) : side.scale(0.6).subtract(now.up).subtract(now.way.scale(0.2)));
            Vec3 p = cues.point[i] == null ? hand.subtract(now.elbow[i]).normalize() : local(cues.point[i], yaw + twist).normalize();
            now.point[i] = now.point[i] == null || fresh ? p : Turning.mid(now.point[i], p, Math.min(0.9, 0.35 * cues.handSnap));
        }
    }
}
