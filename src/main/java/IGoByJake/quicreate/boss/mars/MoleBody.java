package IGoByJake.quicreate.boss.mars;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.body.Turning;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The dire mole's body, simulated on both sides every tick: a barrel standing upright in the ground, sunk to the waist. The
 * chest leads and what is under it follows late, so that it winds itself round; it tips into its turns and into its runs and
 * swings back. It pulls itself along by its hands: a hand that is in the ground stays exactly where it is until the body has
 * gone by, then it is lifted out and set down again ahead. Moves take the hands away from that and hold them ({@link Cues}).
 */
public final class MoleBody {
    public static final double SIZE = 1.2;
    /** How far it comes out of the ground in one step of {@link Cues#rise}. */
    private static final double TALL = 4.3 * SIZE;
    private static final double SINK = 1.32 * SIZE, LOW = 1.75 * SIZE, MID = 1.3 * SIZE, TOP = 0.98 * SIZE;
    private static final double UPPER = 1.25 * SIZE, FORE = 1.15 * SIZE;
    /** Where its shoulders are on its chest: so far out, and so far up. */
    private static final double OUT = 1.34, HIGH = 0.55;
    /** A sixteenth as it is drawn; half as thick as the upper arm, the sleeve and the hand are; how much larger its hands are drawn. */
    private static final double PX = SIZE / 16, FAT = 8 * PX, SLEEVE = 8.5 * PX, BIG = 1.12, WIDE = 10 * BIG * PX;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** How far the blades of a hand are from its wrist. */
    public static final double BLADE = 1.9 * SIZE;
    /** How long it takes over going under: its hands feel about, it bobs, and down it goes. */
    static final int DIVES = 32;
    /** While they pray it sweeps everyone off this often, and so far into it. */
    static final int WARDS = 24, WARDED = 13, FIRST = 9;

    /** What the move under way asks of it. Angles in degrees; places as {left, up, forward} in blocks, from where it comes out of the ground, turned with its chest. */
    public static final class Cues {
        /** 1 = out to the waist; 0 = gone; more = reared up. */
        public double rise;
        /** Forward, to its left, and round to its left. */
        public double lean, sway, twist;
        /** Its head: up, round to its left, tipped to its left. */
        public double nod, turn, tilt;
        public double jaw, sniff;
        /** Its fingers: 0 = still, 1 = it cannot wait. */
        public double itch;
        /** Where its elbows would like to be while its hands are held: 0.3 = a little up, less than nothing = down. */
        public double elbows;
        /** How fast it takes up a pose. */
        public double snap;
        /** Is this hand held, not in the ground? Where, which way the blades point, and which way the back of the hand looks. Left is outward for both hands. */
        public final boolean[] held = new boolean[2];
        public final Vec3[] hand = new Vec3[2], aim = new Vec3[2], back = new Vec3[2];
        /** The heap of earth round it: 1 = as it is pushed up standing there. */
        public double heap;

        public void rest() {
            elbows = 0.3;
            rise = snap = heap = 1;
            lean = sway = twist = nod = turn = tilt = jaw = sniff = itch = 0;
            held[0] = held[1] = false;
        }

        public void hold(int side, Vec3 at, Vec3 aim, Vec3 back) {
            held[side] = true;
            hand[side] = at;
            this.aim[side] = aim.normalize();
            this.back[side] = back;
        }

        public void both(Vec3 at, Vec3 aim, Vec3 back) {
            hold(0, at, aim, back);
            hold(1, at, aim, back);
        }
    }

    /** Where everything is. */
    public static final class Frame {
        public Vec3 at = Vec3.ZERO, base, waist, chest, head, baseUp, waistUp, chestUp, baseWay, waistWay, chestWay, headWay, headUp;
        public final Vec3[] shoulder = new Vec3[2], elbow = new Vec3[2], hand = new Vec3[2], point = new Vec3[2], back = new Vec3[2];
        /** Which way each elbow stands out, and the backs of the upper and the lower bone: what they were a tick ago counts, so that no arm ever turns over. */
        final Vec3[] pole = new Vec3[2], upper = new Vec3[2], fore = new Vec3[2];
        public double jaw, sniff, heap, rise, going;
        /** How much its fingers are at it. */
        public double itch;
        /** How far the arms of the star have waved. It only ever goes on: faster or slower, but never back or by a leap. */
        public double wave;

        public void between(Frame a, Frame b, double t) {
            at = a.at.lerp(b.at, t);
            base = a.base.lerp(b.base, t);
            waist = a.waist.lerp(b.waist, t);
            chest = a.chest.lerp(b.chest, t);
            head = a.head.lerp(b.head, t);
            baseUp = Turning.mid(a.baseUp, b.baseUp, t);
            waistUp = Turning.mid(a.waistUp, b.waistUp, t);
            chestUp = Turning.mid(a.chestUp, b.chestUp, t);
            baseWay = Turning.mid(a.baseWay, b.baseWay, t);
            waistWay = Turning.mid(a.waistWay, b.waistWay, t);
            chestWay = Turning.mid(a.chestWay, b.chestWay, t);
            headWay = Turning.mid(a.headWay, b.headWay, t);
            headUp = Turning.mid(a.headUp, b.headUp, t);
            for (int i = 0; i < 2; i++) {
                shoulder[i] = a.shoulder[i].lerp(b.shoulder[i], t);
                elbow[i] = a.elbow[i].lerp(b.elbow[i], t);
                hand[i] = a.hand[i].lerp(b.hand[i], t);
                point[i] = Turning.mid(a.point[i], b.point[i], t);
                back[i] = Turning.mid(a.back[i], b.back[i], t);
                upper[i] = Turning.mid(a.upper[i], b.upper[i], t);
                fore[i] = Turning.mid(a.fore[i], b.fore[i], t);
            }
            jaw = Mth.lerp(t, a.jaw, b.jaw);
            sniff = Mth.lerp(t, a.sniff, b.sniff);
            heap = Mth.lerp(t, a.heap, b.heap);
            rise = Mth.lerp(t, a.rise, b.rise);
            going = Mth.lerp(t, a.going, b.going);
            wave = Mth.lerp(t, a.wave, b.wave);
            itch = Mth.lerp(t, a.itch, b.itch);
        }

        /** Where the star of its nose is. */
        public Vec3 nose() {
            return head.add(headWay.scale(0.78 * SIZE));
        }

        /** The middle of the blades of this hand. */
        public Vec3 blade(int side) {
            return hand[side].add(point[side].scale(BLADE * 0.65));
        }
    }

    public final Cues cues = new Cues();
    public Frame before = new Frame(), now = new Frame();
    private boolean started;
    /** How far ahead of itself it sets its hands down, by how fast it has been going. */
    private Vec3 ahead = Vec3.ZERO;
    private double lowYaw, midYaw, rise, jaw, sniff, heap, nod, turn, tilt, lastYaw;
    private double lean, leanV, sway, swayV, twist, twistV;
    /** A hand in the ground: 0. On its way there: how far along. Held: -1. */
    private final double[] step = {0, 0};
    private final Vec3[] planted = new Vec3[2], from = new Vec3[2];
    /** Which hand has just gone into the ground, for sounds and dust: bit 0 left, bit 1 right. */
    public int dug;

    public boolean ready() {
        return started && before.base != null;
    }

    private static Vec3 out(Vec3 v, Vec3 left, Vec3 way, int side) {
        return left.scale(side == 0 ? v.x : -v.x).add(0, v.y, 0).add(way.scale(v.z));
    }

    private Vec3 home(Vec3 at, Vec3 left, Vec3 way, Vec3 going, int side, Gait.Ground ground) {
        Vec3 p = at.add(out(new Vec3(2.82, 0, 1.75 + Mth.clamp(lean, 0, 40) * 0.045).scale(SIZE), left, way, side)).add(going);
        return new Vec3(p.x, ground.at(p.x, p.z, at.y), p.z);
    }

    public void tick(Vec3 at, double yaw, double look, Gait.Ground ground) {
        Vec3 last = now.at;
        if (!started || last.distanceTo(at) > 3) {                 // put there, not dug there
            started = true;
            last = at;
            lowYaw = midYaw = lastYaw = yaw;
            rise = cues.rise;
            ahead = Vec3.ZERO;
            for (int i = 0; i < 2; i++) {
                planted[i] = null;
                step[i] = 0;
            }
            before = new Frame();
            now = new Frame();
        }
        dug = 0;
        Frame f = new Frame();
        Vec3 going = at.subtract(last).multiply(1, 0, 1);
        ahead = ahead.lerp(going.length() > 0.6 ? going.normalize().scale(4.2) : going.scale(7), 0.25);
        double speed = going.length(), turned = Mth.wrapDegrees(yaw - lastYaw), snap = cues.snap;
        lastYaw = yaw;
        // the chest is where it is told to be; the rest comes after
        midYaw += Mth.wrapDegrees(yaw - midYaw) * 0.3;
        lowYaw += Mth.wrapDegrees(midYaw - lowYaw) * 0.22;
        Vec3 face = Gait.forward(yaw);
        double fore = going.dot(face);
        leanV = leanV * 0.68 + (cues.lean + Mth.clamp(fore * 46, -12, 24) - lean) * 0.13 * snap;
        lean += leanV;
        swayV = swayV * 0.68 + (cues.sway - Mth.clamp(turned * 2.2, -16, 16) - sway) * 0.13 * snap;
        sway += swayV;
        twistV = twistV * 0.62 + (cues.twist - twist) * 0.17 * snap;
        twist += twistV;
        double k = Math.min(0.8, 0.3 * snap);
        rise += Mth.clamp((cues.rise - rise) * Math.min(0.9, 0.34 * snap), -0.3, 0.3);
        jaw += (cues.jaw - jaw) * 0.45;
        sniff += (cues.sniff - sniff) * 0.3;
        heap += (cues.heap - heap) * 0.2;
        nod += (cues.nod - nod) * k;
        turn += (cues.turn + look * -1 - turn) * k;
        tilt += (cues.tilt - tilt) * k;

        double floor = ground.at(at.x, at.z, at.y);
        f.at = new Vec3(at.x, now.base == null ? floor : now.at.y + Mth.clamp(floor - now.at.y, -0.5, 0.5), at.z);          // over a step it goes, and not through it in one go
        f.rise = rise;
        f.jaw = jaw;
        f.sniff = sniff;
        f.heap = heap;
        f.wave = now.wave + 0.07 + 0.09 * sniff;
        f.itch = Mth.lerp(0.25, now.itch, cues.itch);
        f.going = Mth.lerp(0.3, now.going, speed);
        double lift = (rise - 1) * TALL;
        f.base = f.at.add(0, lift - SINK, 0).subtract(going.scale(1.5));
        f.baseUp = tip(lowYaw, lean * 0.3, sway * 0.3);
        f.baseWay = facing(lowYaw, lean * 0.3);
        f.waist = f.base.add(f.baseUp.scale(LOW));
        f.waistUp = tip(midYaw - twist * 0.4, lean * 0.7, sway * 0.7);
        f.waistWay = facing(midYaw - twist * 0.4, lean * 0.7);
        f.chest = f.waist.add(f.waistUp.scale(MID));
        double chestYaw = yaw - twist;
        f.chestUp = tip(chestYaw, lean, sway);
        f.chestWay = facing(chestYaw, lean);
        double headYaw = chestYaw - turn, up = Math.toRadians(nod - lean * 0.35);
        Vec3 flat = Gait.forward(headYaw);
        f.headWay = flat.scale(Math.cos(up)).add(0, Math.sin(up), 0);
        f.headUp = Turning.about(Pieces.square(f.headWay, UP.scale(2).add(f.chestUp)), f.headWay, Math.toRadians(-tilt));
        f.head = f.chest.add(f.chestUp.scale(TOP)).add(f.headWay.scale(0.62 * SIZE)).add(0, 0.12 * SIZE * Math.sin(up), 0);

        Vec3 way = Gait.forward(chestYaw), left = Gait.left(chestYaw), chestLeft = f.chestUp.cross(f.chestWay).normalize();
        boolean under = rise < 0.3;
        for (int i = 0; i < 2; i++) {
            double s = i == 0 ? 1 : -1;
            Vec3 home = home(f.at, left, way, ahead, i, ground), was = now.hand[i];
            boolean held = cues.held[i] || under;
            // blades down and a little ahead, the palm toward its own chest: how it leans on them, and how it pulls
            Vec3 aim = way.scale(0.42).add(left.scale(s * 0.3)).add(0, -0.86, 0).normalize(), back = way.scale(0.9).add(left.scale(s * 0.35)).add(0, 0.5, 0);
            Vec3 wristUp = aim.scale(-1.5 * SIZE);
            if (held) {
                Vec3 to = cues.held[i] ? out(cues.hand[i].scale(SIZE), left, way, i) : out(new Vec3(0.7, 2.6, 2.2).scale(SIZE), left, way, i), want = f.at.add(to).add(0, lift, 0);
                Vec3 a = cues.held[i] ? out(cues.aim[i], left, way, i) : way, b = cues.held[i] ? out(cues.back[i], left, way, i) : UP;
                double q = Math.min(0.85, 0.42 * snap);
                f.hand[i] = was == null ? want : round(was.subtract(now.chest), want.subtract(f.chest), q, 0.7 + 0.55 * snap).add(f.chest);
                f.point[i] = was == null ? a.normalize() : Turning.toward(now.point[i], a.normalize(), q, 48, UP);
                f.back[i] = was == null ? Pieces.square(f.point[i], b) : Turning.turned(now.back[i], f.point[i], b, q);
                step[i] = -1;
                planted[i] = null;
                continue;
            }
            if (planted[i] == null) {
                planted[i] = home;
                from[i] = was == null ? home.add(wristUp) : was;
                step[i] = was == null ? 0 : 0.001;
            }
            if (step[i] == 0) {
                double off = planted[i].subtract(home).horizontalDistance();
                if (off > (0.55 + 1.6 * Math.min(0.5, speed)) * SIZE && step[1 - i] <= 0 || off > 2.6 * SIZE) {
                    step[i] = 0.001;
                    from[i] = was;
                }
            }
            if (step[i] > 0) {
                step[i] = Math.min(1, step[i] + 1 / Mth.clamp(9 - 14 * speed, 4, 9));
                planted[i] = home;
                double p = Gait.ease(step[i]), arc = Math.sin(Math.PI * p);
                Vec3 to = from[i].lerp(home.add(wristUp), p).add(0, arc * 0.95 * SIZE, 0).add(left.scale(s * arc * 0.35 * SIZE));
                f.hand[i] = was == null ? to : moves(was, to, 1, 1 + speed);
                Vec3 a = aim.add(way.scale(arc * 1.1)).add(0, arc * 0.5, 0).normalize();       // the blades come up flat and go in point first
                f.point[i] = was == null ? a : Turning.toward(now.point[i], a, 0.5, 48, UP);
                f.back[i] = was == null ? Pieces.square(f.point[i], back) : Turning.turned(now.back[i], f.point[i], back, 0.5);
                if (step[i] >= 1 && f.hand[i].distanceTo(to) < 0.2) {
                    step[i] = 0;
                    dug |= 1 << i;
                }
            } else {                                               // in the ground: it does not move at all, the wrist only bends over it as the body goes by
                f.hand[i] = was == null ? planted[i].add(wristUp) : was;
                f.point[i] = was == null ? aim : now.point[i];
                f.back[i] = was == null ? Pieces.square(aim, back) : now.back[i];
            }
        }
        clear(f, chestLeft);
        for (int i = 0; i < 2; i++) {
            double s = i == 0 ? 1 : -1;
            f.shoulder[i] = f.chest.add(f.chestUp.scale(HIGH * SIZE)).add(chestLeft.scale(s * OUT * SIZE)).add(f.chestWay.scale(0.1 * SIZE));
            f.shoulder[i] = f.shoulder[i].add(slip(f, i, chestLeft, s));
            if (step[i] != 0) for (int go = 0; go < 4 && sleeve(f, i, chestLeft, s); go++) { }
            if (step[i] != 0 && now.hand[i] != null) f.hand[i] = moves(now.hand[i].add(going), f.hand[i], 1, 1.1 + 0.6 * snap);
            Vec3 d = f.hand[i].subtract(f.shoulder[i]);
            double far = d.length(), most = UPPER + FORE, reach = Mth.clamp(far, Math.abs(UPPER - FORE) + 0.1, most * 0.985);
            Vec3 line = d.scale(1 / Math.max(far, 1.0E-4)), pole = chestLeft.scale(s * 1.0).add(0, cues.elbows, 0).subtract(f.chestWay.scale(0.35));
            pole = bent(f, i, line, reach, pole);
            pole = f.pole[i] = now.pole[i] == null ? Pieces.square(line, pole) : Turning.turned(now.pole[i], line, pole, 0.75);
            double along = Mth.clamp((UPPER * UPPER - FORE * FORE + reach * reach) / (2 * reach), -UPPER, UPPER), high = Math.sqrt(Math.max(0, UPPER * UPPER - along * along));
            Vec3 elbow = line.scale(along * Math.max(1, far / reach)).add(pole.scale(high));
            if (now.elbow[i] != null) elbow = moves(now.elbow[i].subtract(now.shoulder[i]), elbow, 1, 1.5);
            f.elbow[i] = f.shoulder[i].add(elbow);
            Vec3 bend = f.chestWay.scale(-1), one = elbow.normalize(), two = f.hand[i].subtract(f.elbow[i]).normalize();
            f.upper[i] = now.upper[i] == null ? Pieces.square(one, bend) : Turning.turned(now.upper[i], one, bend, 0.3);
            f.fore[i] = now.fore[i] == null ? Pieces.square(two, bend) : Turning.turned(now.fore[i], two, bend, 0.3);
        }
        before = now.base == null ? f : now;
        now = f;
    }

    /** The same for a hand as seen from its chest: round it, and never straight through. */
    private static Vec3 round(Vec3 from, Vec3 to, double part, double most) {
        double a = from.length(), b = to.length();
        if (a < 0.3 || b < 0.3) return moves(from, to, part, most);
        double far = Mth.clamp((b - a) * part, -most, most);
        return Turning.toward(from.scale(1 / a), to.scale(1 / b), part, Math.toDegrees(most / Math.max(a, 1)), UP).scale(a + far);
    }

    // ------------------------------------------------------------------ its arms keep out of the rest of it

    /** One box of its trunk or head: where its middle is, its three directions, and half its size along each. */
    private record Block(Vec3 at, Vec3 x, Vec3 y, Vec3 z, double a, double b, double c) {
        static Block of(Vec3 joint, Vec3 way, Vec3 up, double fore, double high, double a, double b, double c) {
            return new Block(joint.add(way.scale(fore * PX)).add(up.scale(high * PX)), up.cross(way).normalize(), up, way, a * PX, b * PX, c * PX);
        }

        /** How a ball of this size has to be moved to be outside, or null. */
        Vec3 out(Vec3 p, double r) {
            Vec3 d = p.subtract(at);
            double u = d.dot(x), v = d.dot(y), w = d.dot(z), du = Math.abs(u) - a, dv = Math.abs(v) - b, dw = Math.abs(w) - c;
            if (du >= r || dv >= r || dw >= r) return null;
            if (du > 0 || dv > 0 || dw > 0) {
                double pu = Math.max(du, 0), pv = Math.max(dv, 0), pw = Math.max(dw, 0), l = Math.sqrt(pu * pu + pv * pv + pw * pw);
                if (l >= r) return null;
                double k = (r - l) / Math.max(l, 1.0E-6);
                return x.scale(Math.signum(u) * pu * k).add(y.scale(Math.signum(v) * pv * k)).add(z.scale(Math.signum(w) * pw * k));
            }
            return du > dv && du > dw ? x.scale(Math.signum(u) * (r - du)) : dw > dv ? z.scale(Math.signum(w) * (r - dw)) : y.scale(Math.signum(v) * (r - dv));
        }
    }

    /** The boxes it is made of, a little rounder than they are drawn: the first two are its head, the third its star. */
    private static Block[] blocks(Frame f) {
        Vec3 b1 = Pieces.square(f.baseUp, f.baseWay), b2 = Pieces.square(f.waistUp, f.waistWay), b3 = Pieces.square(f.chestUp, f.chestWay);
        double gape = Math.toRadians(34 * f.jaw);
        Vec3 jaw = f.headWay.scale(Math.cos(gape)).subtract(f.headUp.scale(Math.sin(gape))), ju = Pieces.square(jaw, f.headUp);
        return new Block[]{Block.of(f.head, f.headWay, f.headUp, -1, 2, 18.5, 11.5, 11), Block.of(f.head.subtract(f.headUp.scale(0.48 * SIZE)), jaw, ju, 3, -3, 11, 3.5, 7),
                Block.of(f.head.add(f.headWay.scale(0.66 * SIZE)), f.headWay, f.headUp, 5, -4 * (1 - f.sniff), 7 + 5 * f.sniff, 8, 5),
                Block.of(f.chest, b3, f.chestUp, 1, 5.5, 21, 10.5, 16), Block.of(f.waist, b2, f.waistUp, 0.5, 9.5, 24, 13.5, 20.5), Block.of(f.base, b1, f.baseUp, 0, 13.5, 26, 16.5, 23)};
    }

    /** Those of this tick. */
    private Block[] room;

    private static Vec3 farthest(Block[] all, int from, int to, Vec3 p, double r) {
        Vec3 most = null;
        for (int k = from; k < to; k++) {
            Vec3 o = all[k].out(p, r);
            if (o != null && (most == null || o.lengthSqr() > most.lengthSqr())) most = o;
        }
        return most;
    }

    /** The balls a hand is made of: across its palm and out along its hooks. {along, across, back, size}, in sixteenths. */
    private static final double[][] BALLS = {{0, -1, 0, 5.5}, {0, 0, 0, 5.5}, {0, 1, 0, 5.5}, {14, -1.05, 5, 3.2}, {14, 0, 5, 3.2}, {14, 1.05, 5, 3.2}, {25, -1.15, 8, 3}, {25, 0, 8, 3}, {25, 1.15, 8, 3}, {36, -1.2, 5, 2.4}, {36, 0, 5, 2.4}, {36, 1.2, 5, 2.4}};

    private static Vec3 ball(Frame f, int i, double[] b) {
        Vec3 x = f.back[i].cross(f.point[i]).normalize();
        return f.hand[i].add(f.point[i].scale(b[0] * PX)).add(x.scale(b[1] * (WIDE - 4.5 * PX))).add(f.back[i].scale(b[2] * PX));
    }

    /** Hands that are held are moved out of its head, its trunk and each other. */
    private void clear(Frame f, Vec3 left) {
        room = blocks(f);
        Vec3[] wants = {f.hand[0], f.hand[1]};
        clear(f, left, wants);
        for (int i = 0; i < 2; i++) {                                    // it gives way steadily, not all at once
            pushed[i] = step[i] == 0 ? Vec3.ZERO : moves(pushed[i], f.hand[i].subtract(wants[i]), 0.8, 0.7);
            f.hand[i] = wants[i].add(pushed[i]);
        }
    }

    /** How far each hand is out of the way at the moment. */
    private final Vec3[] pushed = {Vec3.ZERO, Vec3.ZERO};

    private void clear(Frame f, Vec3 left, Vec3[] wants) {
        for (int go = 0; go < 6; go++) {
            boolean moved = false;
            for (int i = 0; i < 2; i++) {
                if (step[i] == 0) continue;                                  // in the ground
                Vec3 most = null;
                for (double[] b : BALLS) {
                    Vec3 o = farthest(room, 0, room.length, ball(f, i, b), b[3] * PX);
                    if (o != null && (most == null || o.lengthSqr() > most.lengthSqr())) most = o;
                }
                if (most != null && most.lengthSqr() > 1.0E-4) {
                    f.hand[i] = f.hand[i].add(most);
                    moved = true;
                }
            }
            boolean crossed = f.hand[0].subtract(f.hand[1]).dot(left) < 0.6;          // one over the other, not side by side
            Vec3 way = crossed ? UP.scale(f.hand[0].y >= f.hand[1].y ? 1 : -1) : left, apart = null;
            for (double[] a : BALLS) for (double[] b : BALLS) {
                Vec3 d = ball(f, 0, a).subtract(ball(f, 1, b));
                double r = (a[3] + b[3] + 1.5) * PX, l = d.length();
                if (l < r && (apart == null || r - l > apart.length())) apart = way.scale(r - l);
            }
            if (apart != null && apart.lengthSqr() > 1.0E-4) {
                for (int i = 0; i < 2; i++) if (step[i] != 0) f.hand[i] = f.hand[i].add(apart.scale(i == 0 ? 0.5 : -0.5));
                moved = true;
            }
            if (!moved) break;
        }
    }

    /** How far each shoulder has slid: out, up, forward. */
    private final Vec3[] slid = {Vec3.ZERO, Vec3.ZERO};

    /** A shoulder is not a hinge in a wall: it goes a little with its arm, out from under the head. */
    private Vec3 slip(Frame f, int i, Vec3 left, double s) {
        Vec3 line = f.hand[i].subtract(f.shoulder[i]).normalize(), best = Vec3.ZERO;
        double least = 1.0E9;
        for (int o = 0; o <= 5; o++) for (int u = -4; u <= 1; u++) for (int w = -2; w <= 2; w++) {
            Vec3 to = left.scale(s * o * 0.07).add(f.chestUp.scale(u * 0.08)).add(f.chestWay.scale(w * 0.07)), at = f.shoulder[i].add(to);
            Vec3 d = f.hand[i].subtract(at), dir = d.normalize(), wants = left.scale(s).add(0, cues.elbows, 0).subtract(f.chestWay.scale(0.35)), p = now.pole[i] == null ? Pieces.square(dir, wants) : Pieces.square(dir, now.pole[i]);
            double reach = Mth.clamp(d.length(), 0.3, (UPPER + FORE) * 0.985), along = Mth.clamp((UPPER * UPPER - FORE * FORE + reach * reach) / (2 * reach), -UPPER, UPPER), high = Math.sqrt(Math.max(0, UPPER * UPPER - along * along));
            Vec3 elbow = at.add(dir.scale(along)).add(p.scale(high));
            double cost = 0.10 * to.length() + 0.15 * to.subtract(slid[i]).length();
            for (int q = 0; q <= 3; q++) {
                Vec3 in = room[0].out(at.lerp(elbow, q / 3.0), FAT);
                if (in != null) cost += in.length();
            }
            if (cost < least) {
                least = cost;
                best = to;
            }
        }
        return slid[i] = slid[i].lerp(best, 0.5);
    }

    /** If its forearm is inside something wherever its elbow goes, the hand has to give way. */
    private boolean sleeve(Frame f, int i, Vec3 left, double s) {
        Vec3 d = f.hand[i].subtract(f.shoulder[i]);
        double far = d.length(), reach = Mth.clamp(far, Math.abs(UPPER - FORE) + 0.1, (UPPER + FORE) * 0.985);
        Vec3 line = d.scale(1 / Math.max(far, 1.0E-4)), p = bent(f, i, line, reach, left.scale(s).add(0, cues.elbows, 0).subtract(f.chestWay.scale(0.35)));
        double along = Mth.clamp((UPPER * UPPER - FORE * FORE + reach * reach) / (2 * reach), -UPPER, UPPER), high = Math.sqrt(Math.max(0, UPPER * UPPER - along * along));
        Vec3 elbow = f.shoulder[i].add(line.scale(along * Math.max(1, far / reach))).add(p.scale(high)), most = null;
        for (double q : new double[]{0.35, 0.6, 0.85}) {
            Vec3 o = farthest(room, 0, 6, elbow.lerp(f.hand[i], q), SLEEVE);
            if (o != null && (most == null || o.lengthSqr() > most.lengthSqr())) most = o;
        }
        if (most == null || most.lengthSqr() < 4.0E-4) return false;
        f.hand[i] = f.hand[i].add(most.scale(1.2));
        return true;
    }

    /** Which way the elbow stands out so that neither bone goes through anything: as near as can be to where it would like to be, and to where it was. */
    private Vec3 bent(Frame f, int i, Vec3 line, double reach, Vec3 wants) {
        Vec3 w = Pieces.square(line, wants), was = now.pole[i] == null ? w : Pieces.square(line, now.pole[i]), best = w;
        double along = Mth.clamp((UPPER * UPPER - FORE * FORE + reach * reach) / (2 * reach), -UPPER, UPPER), high = Math.sqrt(Math.max(0, UPPER * UPPER - along * along)), least = 1.0E9;
        for (int k = -9; k <= 9; k++) {
            Vec3 p = Turning.about(w, line, Math.toRadians(k * 14)), elbow = f.shoulder[i].add(line.scale(along)).add(p.scale(high));
            double cost = Math.abs(k) * 0.016 + (1 - p.dot(was)) * 0.12;
            for (int q = 1; q <= 4; q++) {
                Vec3 o = farthest(room, 0, q < 3 ? 3 : 6, f.shoulder[i].lerp(elbow, q / 4.0), FAT);
                if (o != null) cost += o.length();
                o = farthest(room, 0, 6, elbow.lerp(f.hand[i], q / 5.0), SLEEVE);
                if (o != null) cost += o.length();
            }
            if (cost < least) {
                least = cost;
                best = p;
            }
        }
        return best;
    }

    /** So much of the way there, but no farther than this in one tick: an arm is heavy, it does not just appear somewhere else. */
    private static Vec3 moves(Vec3 from, Vec3 to, double part, double most) {
        Vec3 d = to.subtract(from).scale(part);
        return d.length() > most ? from.add(d.normalize().scale(most)) : from.add(d);
    }

    /** Which way "up its back" runs for something facing this way, tipped forward and to its left by so much. */
    private static Vec3 tip(double yaw, double fore, double side) {
        double a = Math.toRadians(fore), b = Math.toRadians(side);
        return UP.scale(Math.cos(a) * Math.cos(b)).add(Gait.forward(yaw).scale(Math.sin(a))).add(Gait.left(yaw).scale(Math.sin(b))).normalize();
    }

    private static Vec3 facing(double yaw, double fore) {
        double a = Math.toRadians(fore);
        return Gait.forward(yaw).scale(Math.cos(a)).subtract(0, Math.sin(a), 0);
    }

    // ------------------------------------------------------------------ drawing

    private static final int ARMS = 8;

    /** The eye in the star is out this far: 0 = the arms are closed over it. */
    public static double open(Frame f) {
        return Mth.clamp((f.sniff - 0.35) / 0.45, 0, 1);
    }

    public static void place(Frame f, double age, double glow, boolean eye, Pieces.Sink out) {
        out.piece("base", f.base, f.baseUp, Pieces.square(f.baseUp, f.baseWay.scale(-1)), SIZE, SIZE, glow);
        out.piece("belly", f.waist, f.waistUp, Pieces.square(f.waistUp, f.waistWay.scale(-1)), SIZE, SIZE, glow);
        out.piece("chest", f.chest, f.chestUp, Pieces.square(f.chestUp, f.chestWay.scale(-1)), SIZE, SIZE, glow);
        out.piece("head", f.head, f.headWay, f.headUp, SIZE, SIZE, glow);
        Vec3 l = f.headUp.cross(f.headWay).normalize();
        double gape = Math.toRadians(34 * f.jaw);
        Vec3 jaw = f.headWay.scale(Math.cos(gape)).subtract(f.headUp.scale(Math.sin(gape)));
        out.piece("jaw", f.head.subtract(f.headUp.scale(0.48 * SIZE)).add(f.headWay.scale(0.02 * SIZE)), jaw, Pieces.square(jaw, f.headUp), SIZE, SIZE, glow);
        // the star: arms that hang over its mouth and feel about; when it sees you they stand wide, and there is an eye between them
        Vec3 nose = f.head.add(f.headWay.scale(0.66 * SIZE)).add(f.headUp.scale(0.06 * SIZE));
        double wide = f.sniff, open = open(f), blink = Math.sin(age * 0.083) > 0.985 ? 0.15 : 1;
        out.piece("nose", nose, f.headWay, f.headUp, SIZE, SIZE, glow);
        if (eye && open > 0.02) out.piece("eye", nose.add(f.headWay.scale((0.02 + 0.16 * open) * SIZE)), f.headWay, Pieces.square(f.headWay, f.headUp), SIZE * (0.5 + 0.7 * open) * (0.9 + 0.1 * blink), SIZE, open * blink * (0.85 + 0.15 * Math.sin(age * 0.4)));
        for (int i = 0; i < ARMS; i++) {
            double a = Math.PI * 2 * (i + 0.5) / ARMS, w = f.wave + i * 2.3, sag = 1 - wide;
            Vec3 ray = l.scale(Math.cos(a)).add(f.headUp.scale(Math.sin(a))), round = l.scale(-Math.sin(a)).add(f.headUp.scale(Math.cos(a)));
            Vec3 one = f.headWay.scale(0.42 - 0.12 * wide).add(ray.scale(0.5 + 0.5 * wide)).add(0, -0.85 * sag, 0).add(round.scale(0.16 * Math.sin(w))).normalize();
            Vec3 two = one.scale(0.55).add(f.headWay.scale(0.25 + 0.35 * wide * Math.sin(w + 1))).add(0, -0.9 * sag, 0).add(round.scale(0.34 * Math.sin(w - 1.1))).normalize();
            Vec3 at = nose.add(ray.scale(0.27 * SIZE)), joint = at.add(one.scale(0.66 * SIZE));
            out.piece("feeler", at, one, Pieces.square(one, f.headWay), SIZE, SIZE, glow);
            out.piece("feeler_tip", joint, two, Pieces.square(two, f.headWay), SIZE, SIZE * (0.8 + 0.25 * wide), glow);
        }
        for (int i = 0; i < 2; i++) {
            Pieces.bone("upper", f.shoulder[i], f.elbow[i], f.upper[i], UPPER, SIZE, glow, out);
            Pieces.bone("fore", f.elbow[i], f.hand[i], f.fore[i], FORE, SIZE, glow, out);
            double big = SIZE * BIG;
            out.piece("hand", f.hand[i], f.point[i], f.back[i], big, big, glow);
            Vec3 w = f.point[i], b = f.back[i], x = b.cross(w).normalize();
            for (int k = 0; k < 4; k++) {                           // its hooks; when it is after somebody they go like the legs of a spider
                double at = (k - 1.5) * 5.3 / 16, wiggle = f.itch * Math.sin(age * 1.5 + k * 1.35 + i * 2.1), lift = Math.toRadians(20 + 26 * f.itch + 30 * wiggle), turn = Math.toRadians((k - 1.5) * (9.5 + 5 * f.itch) + 6 * f.itch * Math.sin(age * 1.1 + k * 2.4));
                Vec3 way = w.scale(Math.cos(lift) * Math.cos(turn)).add(b.scale(Math.sin(lift))).add(x.scale(Math.sin(turn))).normalize();
                out.piece("finger", f.hand[i].add(x.scale(at * big)).add(b.scale(big / 16)).add(w.scale(7 * big / 16)), way, Pieces.square(way, b), big, big * (k == 0 || k == 3 ? 0.86 : 1), glow);
            }
        }
        // the ground it has pushed up round itself: the very blocks it stands in, leaning away from it; when it is all under, one mound with nothing to see in it
        double under = Mth.clamp(1.2 - f.rise, 0, 1), ring = 1.95 * SIZE, lift = Mth.clamp(f.heap, 0, 1.6);
        Pieces.lifts(f.at, 0, ring + 1.6, d -> lift * (0.42 * (1 - under) * Math.exp(-Math.pow((d - ring) / 0.62, 2)) + 0.72 * under * Math.exp(-d * d / 3.4)), out);
    }

    // ------------------------------------------------------------------ poses

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    /** Both hands out over the ground in front of it, claws first; wide = how far apart. */
    private static void reaching(Cues c, double age, double wide) {
        double low = (0.62 - (c.rise - 1) * TALL) / SIZE;             // just over the ground, however deep the rest of it is
        for (int i = 0; i < 2; i++) c.hold(i, v(1.15 * wide + 0.1 * Math.sin(age * 0.7 + i), low + 0.12 * Math.sin(age * 0.9 + i * 2), 2.5 + 0.35 * Math.sin(age * 0.8 + i * Math.PI)), v(-0.12 * wide, 0.12 + 0.1 * Math.sin(age * 1.1 + i), 1), v(0.25, 1, 0));
        c.itch = 1;
    }

    /** Which way: so many degrees out from straight ahead (less than nothing: across its chest), and so many up. {outward, up, forward}. */
    private static Vec3 to(double round, double up) {
        double a = Math.toRadians(round), b = Math.toRadians(up);
        return new Vec3(Math.sin(a) * Math.cos(b), Math.sin(b), Math.cos(a) * Math.cos(b));
    }

    /**
     * A hand at the end of its own arm, so that whatever the arm does goes round the shoulder and never through the trunk or the head.
     *
     * @param far how much of its length: 1 = stretched out
     */
    private static void arm(Cues c, int side, double round, double up, double far, Vec3 aim, Vec3 back) {
        double a = Math.toRadians(c.lean);
        Vec3 root = v(OUT, -SINK / SIZE + LOW / SIZE * Math.cos(a * 0.3) + MID / SIZE * Math.cos(a * 0.7) + HIGH * Math.cos(a), 0.1 + LOW / SIZE * Math.sin(a * 0.3) + MID / SIZE * Math.sin(a * 0.7) + HIGH * Math.sin(a));
        c.hold(side, root.add(to(round, up).scale(far * (UPPER + FORE) / SIZE)), aim, back);
    }

    /** Quickly nearly all the way, and the rest of it slowly: winding up never stands still. */
    private static double creep(double p) {
        p = Mth.clamp(p, 0, 1);
        return 0.86 * (1 - Math.pow(1 - Math.min(1, p * 1.7), 3)) + 0.14 * p;
    }

    /** When it lets go of those it has pulled up. */
    static final int LOOSE = 26;

    /** How far up they are on its fingers: a pull, a harder one, and all the way. */
    static double strung(double t) {
        return 0.27 * Gait.ease((t - 1) / 4) + 0.27 * Gait.ease((t - 8) / 4) + 0.46 * Gait.ease((t - 15) / 5);
    }

    /**
     * One hand's swing. The arm stays in front of its own shoulder all the way, so that it never goes through the face: it is the trunk that carries
     * it across. Drawn back over that hip (wind), then the trunk whips round (body) and the arm trails after it and is thrown past, low (hit).
     */
    private static void sweep(Cues c, int side, double wind, double hit, double body, double after) {
        double d = side == 0 ? 1 : -1, low = Math.sin(Math.PI * Math.pow(hit, 1.5)), roll = Math.sin(Math.PI * body);
        c.twist = d * Mth.lerp(body, 42 * wind, -60 - 16 * after);
        c.sway = d * (Mth.lerp(body, 10 * wind, -10) + 6 * roll);
        c.lean = Mth.lerp(body, -10 * wind, 13) + 12 * roll;
        c.rise += 0.12 * wind * (1 - body) - 0.12 * roll;
        c.turn = d * Mth.lerp(body, -20 * wind, 20);                 // it keeps its face on you, as far as its shoulder lets it
        c.tilt = d * Mth.lerp(body, 8 * wind, -10);
        double round = Mth.lerp(hit, Mth.lerp(wind, 30, 98), 20) - 16 * after, up = Mth.lerp(hit, Mth.lerp(wind, -38, 14), -14) - 14 * low + 8 * after;
        double lag = round + Mth.lerp(hit, 34 * wind, -34) + 26 * low;
        arm(c, side, round, up, 0.88 + 0.1 * low, to(lag, up * 0.5 + 16 * wind * (1 - hit)), to(lag + 90, 12));
        if (body > 0) {                                              // the other hand comes out of the ground and is thrown back against it
            double other = Mth.lerp(body, 24, 104) + 6 * after, high = Mth.lerp(body, -46, -12) + 16 * roll;
            arm(c, 1 - side, other, high, 0.9, to(other - 24, high * 0.4 - 16), to(other - 60, 78));
        }
    }

    /** Everybody off: both forearms crossed before its chest, and thrown wide. */
    private static void wards(Cues c, double in, double w) {
        c.rise += -0.09 * in * (1 - w) + 0.1 * w;
        c.lean = Mth.lerp(w, 12 * in, -9);
        double round = Mth.lerp(w, -13 * in, 96), up = Mth.lerp(w, -24, 14) + 14 * Math.sin(Math.PI * w);
        for (int i = 0; i < 2; i++) arm(c, i, round, up + (i == 0 ? 1 : -1) * 17 * (1 - w), Mth.lerp(w, 0.87, 0.98), to(Mth.lerp(w, -48, 120), up + 14), to(Mth.lerp(w, 42, 210), 10));
    }

    /**
     * @param stage 0 winding up, 1 at it, 2 getting over it
     * @param side  1: with the left hand, -1: with the right
     */
    static void pose(MoleBody b, String move, int stage, double t, double n, boolean asleep, boolean sees, int side, double age) {
        Cues c = b.cues;
        c.rest();
        double p = n <= 1 ? 1 : Mth.clamp(t / n, 0, 1), in = Gait.ease(p * 1.5), out = 1 - Gait.ease(p), k = stage == 0 ? in : stage == 1 ? 1 : out;
        int h = side > 0 ? 0 : 1;
        // breathing, and the star feels about a little; with the eye in it open it stands wide
        c.rise = 1 + 0.018 * Math.sin(age * 0.07);
        c.nod = 2 + 3 * Math.sin(age * 0.09);
        c.turn = 7 * Math.sin(age * 0.043);
        c.sniff = sees ? 0.86 + 0.1 * Math.sin(age * 0.13) : 0.08 + 0.12 * Math.max(0, Math.sin(age * 0.034));
        if (asleep) {                                              // a heap of earth with a nose in it
            c.rise = 0.36 + 0.02 * Math.sin(age * 0.05);
            c.nod = 58;
            c.turn = 0;
            c.sniff = 0.05;
            c.heap = 1.5;
            c.both(v(1.0, 1.2, 0.9), v(0, 0.2, 1), v(0, 1, 0));
            return;
        }
        switch (move) {
            case "wake" -> {
                c.rise = stage == 0 ? 0.36 + 0.06 * Math.sin(age * 2) * in : stage == 1 ? 0.36 + 1.02 * Gait.ease(t / 9) : 1 + 0.38 * out;
                c.nod = stage == 0 ? 58 : 34 * (stage == 1 ? 1 : out);
                c.snap = 1.4;
                c.heap = 1.5;
                if (stage != 2 || p < 0.4) c.both(stage == 0 ? v(1.0, 1.2, 0.9) : v(2.3, 3.6, 0.7), stage == 0 ? v(0, 0.2, 1) : v(0.5, 1, 0.1), v(0.3, 0.2, -1));
                c.jaw = stage == 0 ? 0 : k;
            }
            case "rake" -> {
                c.snap = stage == 1 ? Math.max(0.8, 2.6 - 0.55 * Math.max(0, t - 4)) : stage == 0 ? 1.35 : 1;
                if (stage == 0) sweep(c, h, creep(p), 0, 0, 0);
                else if (stage == 1) sweep(c, h, 1, Gait.ease(t / 4.6), Gait.ease((t + 0.5) / 4.6), Gait.ease((t - 3) / 8.0));
                else {
                    c.twist = (h == 0 ? 1 : -1) * -76 * out;
                    c.sway = (h == 0 ? 1 : -1) * -11 * out;
                    c.lean = 10 * out;
                }
                c.jaw = stage == 0 ? 0.35 * in : stage == 1 ? 0.9 * Math.sin(Math.PI * Math.min(1, t / 7)) : 0;
            }
            case "slam", "heave" -> {                              // out to the sides, up and over, and both down at once
                double up = creep(p), down = stage == 0 ? 0 : stage == 1 ? Gait.ease(t / 3.6) : 1, shiver = stage == 0 && p > 0.6 ? Math.sin(age * 2.6) : 0, sunk = stage == 1 ? Math.max(0, t - 3) : 0;
                c.snap = stage == 1 ? 2.6 : 1.25;
                c.rise = stage == 0 ? 1 + 0.34 * up : stage == 1 ? Mth.lerp(down, 1.34, 0.84) + 0.1 * Math.sin(Math.min(Math.PI, sunk * 0.75)) : 0.9 + 0.1 * p;
                c.lean = stage == 0 ? -22 * up + shiver : Mth.lerp(down, -22, 42) * (stage == 2 ? out : 1);
                c.nod = stage == 0 ? 24 * up : Mth.lerp(down, 24, 4) * k;
                c.jaw = stage == 0 ? up : stage == 1 ? 1 - 0.7 * down : 0.3 * out;
                for (int i = 0; i < 2; i++) {
                    if (stage == 2 && p > (i == h ? 0.4 : 0.72)) continue;       // one comes loose, and then the other
                    if (stage == 0) arm(c, i, Mth.lerp(up, 64, 34), Mth.lerp(up, -34, 104) + 2 * shiver, 0.97, to(30 - 20 * up, Mth.lerp(up, 0, 128)), to(20, Mth.lerp(up, 70, 215)));
                    else c.hold(i, to(Mth.lerp(down, 34, 5), Mth.lerp(down, 104, -36)).scale(Mth.lerp(down, 2.33, 2.3)).add(1.34, Mth.lerp(down, 2.2, 1.94), Mth.lerp(down, -0.55, 1.2)), to(4, Mth.lerp(down, 128, -52)), to(4, Mth.lerp(down, 215, 40)));
                }
            }
            case "shovel", "toss" -> {                             // down on one side, in under you, and up and over the other shoulder
                double w = creep(p), q = stage == 0 ? 0 : stage == 1 ? Gait.ease(t / 5.5) : 1, body = stage == 0 ? 0 : stage == 1 ? Gait.ease((t + 1) / 5.5) : 1, tw = side * (stage == 0 ? -34 * w : Mth.lerp(body, -34, 36) * k);
                c.snap = stage == 1 ? 2.3 : 1.2;
                c.lean = stage == 0 ? 25 * w + Math.sin(age * 0.5) : Mth.lerp(body, 25, -22) * k;
                c.rise = stage == 0 ? 1 - 0.1 * w : 1 + Mth.lerp(body, -0.1, 0.26) * k;
                c.nod = stage == 0 ? 10 * w : Mth.lerp(q, 10, 26) * k;
                c.twist = tw;
                c.sway = -tw * 0.4;
                c.jaw = stage == 1 ? q : 0.4 * k;
                if (stage < 2 || p < 0.45) for (int i = 0; i < 2; i++) {
                    double lag = stage == 1 ? Gait.ease((t - (i == h ? 0 : 0.7)) / 5.5) : q, up = Mth.lerp(lag, Mth.lerp(stage == 0 ? w : 1, -20, -52), 68);
                    arm(c, i, Mth.lerp(lag, 26, 74), up, 0.97, to(Mth.lerp(lag, -10, 14), up + Mth.lerp(lag, 34, 30)), to(0, up - 70));
                }
            }
            case "bore" -> {                    // its hands feel along a wall that is not there; a bob, and it goes straight down. Then those hands are all there is to see, and they cannot wait
                boolean up = stage == 2;
                c.heap = stage == 0 ? 1.1 + 0.5 * Gait.ease(t / 10 - 2) : 1.7;
                c.snap = 1.5;
                if (stage != 0) {
                    c.rise = up ? 0 : -0.1;
                    c.nod = -10;
                    reaching(c, age, 1);
                    break;
                }
                double in1 = Gait.ease(t / 6), bob = Gait.ease((t - 15) / 4) - Gait.ease((t - 19) / 3), dip = Math.sin(Math.PI * Mth.clamp((t - 11.5) / 5, 0, 1)), sink = Mth.clamp((t - 20) / 9, 0, 1);
                sink = sink * sink * (1.7 - 0.7 * sink);
                c.rise = 1 + 0.08 * in1 + 0.3 * bob - 0.12 * dip - 1.2 * sink;
                double w = age * 0.42;
                c.sway = 7 * Math.sin(w) * in1 * (1 - sink);
                c.tilt = 13 * Math.sin(w + 0.6) * in1 * (1 - sink);
                c.turn = 9 * Math.sin(w + 0.3) * in1;
                c.lean = 9 * in1 * (1 - sink);
                c.nod = -6 * in1 + 20 * bob;
                c.itch = Math.max(0.5 * in1, sink);
                double lift = (c.rise - 1) * TALL / SIZE;
                for (int i = 0; i < 2; i++) {
                    double pat = Math.sin(w + i * Math.PI), press = Math.max(0, Math.cos(w * 2 + i * Math.PI));
                    // over the ground, not over its waist: they stay up there while the rest of it goes
                    Vec3 wall = v(1.4 + 0.34 * pat, 2.45 + 0.42 * Math.cos(w + i * Math.PI) + 0.8 * bob, 2.65 + 0.24 * press), floor = v(1.15, 0.55, 2.5);
                    double fall = Gait.ease((t - 21.5) / 9);
                    c.hold(i, wall.lerp(floor, fall).add(0, -lift, 0), to(Mth.lerp(fall, 6 + 10 * pat, -7), Mth.lerp(fall, 82, 7)), to(4, Mth.lerp(fall, 172, 97)));
                }
            }
            case "grab" -> {
                if (stage == 0) {                                   // wide open, one on either side of you
                    c.rise = -0.1 + 0.25 * in;
                    c.heap = 1.7;
                    reaching(c, age, 1 + 0.9 * in);
                    c.jaw = 1;
                } else {
                    boolean has = side < 0;                          // somebody in them, or nobody
                    double shut = stage == 1 ? Gait.ease(t / 3) : 1, flung = stage == 2 ? 1 : has ? Gait.ease((t - 47) / 4) : 0, chew = has && flung <= 0 ? Math.abs(Math.sin((t - 4.2) * Math.PI / 12)) : 0;
                    c.rise = stage == 1 ? Mth.lerp(Gait.ease(t / 7), 0.15, has ? 1.16 : 1.3) : 1 + 0.2 * out;
                    c.snap = flung > 0 && stage == 1 ? 2.6 : 1.9;
                    c.heap = 1.3;
                    c.lean = has ? Mth.lerp(flung, 12, 30) * (stage == 2 ? out : 1) - 9 * chew : 0;
                    c.nod = 20 * out;
                    c.turn = has && flung <= 0 ? 9.6 * Math.sin(t * 0.5) : 0;
                    c.jaw = has ? 0.25 + 0.85 * chew : 0.6;
                    if (has) {
                        c.elbows = Mth.lerp(flung, -0.3, 0.3);
                        c.nod = Mth.lerp(flung, 12 - 30 * chew, 6);
                        if (flung <= 0) c.lean = 2 + 27 * chew * chew;                 // down onto whoever it holds, and up again to chew
                    }
                    c.sniff = sees ? 0.9 : 0.3;
                    c.itch = has ? 0.15 : 0;
                    if (has) {                              // clasped from both sides under its chin, and its face comes down to it
                        if (stage == 1 || p < 0.4) c.both(v(Mth.lerp(flung, Mth.lerp(shut, 1.8, 1.35), 1.8), Mth.lerp(flung, 1.4 + 0.12 * chew, 3.4), Mth.lerp(flung, 2.15, 2.9)), v(Mth.lerp(flung, -0.42, 0.1), Mth.lerp(flung, 0.05, 0.5), 1), v(Mth.lerp(flung, 0.8, 1), Mth.lerp(flung, -0.6, 0.6), Mth.lerp(flung, 0.2, -0.4)));
                    } else if (stage == 1 || p < 0.4) c.both(v(Mth.lerp(shut, 1.6, 1.0), 3.1, 2.3), v(-0.3, 0.9, 0.3), v(0.6, 0.6, -0.4));
                }
            }
            case "cuff" -> {
                c.snap = 2.5;
                wards(c, stage == 0 ? in : 1, stage == 0 ? 0 : stage == 1 ? Gait.ease(t / 3.4) : 1);
                if (stage == 2) {
                    c.lean *= out;
                    c.rise = 1 + 0.1 * out;
                    if (p > 0.4) c.held[0] = c.held[1] = false;
                }
                c.jaw = 0.8 * k;
            }
            case "maelstrom" -> {                         // drawn up tall, one hand drawing a circle in the air and the other following it round
                double w = t * 0.16 * (stage == 1 ? 1 : 0.5);
                c.rise = 1 + 0.34 * k;
                c.lean = -10 * k;
                c.nod = 26 * k;
                c.sniff = 1;
                c.jaw = k * (0.6 + 0.3 * Math.sin(age * 0.4));
                c.sway = 10 * Math.sin(w) * k;
                c.turn = 12 * Math.sin(w + 0.5) * k;
                c.itch = 0.3 * k;
                for (int i = 0; i < 2; i++) {
                    double a = w + i * Math.PI, round = 58 + 34 * Math.cos(a), up = 34 + 34 * Math.sin(a);
                    arm(c, i, round, up, 0.95, to(round - 14 * Math.sin(a), up + 34), to(round + 180, 40));
                }
            }
            case "call" -> {                                    // fingers hanging over the ground, and up they come on them; then it lets them loose on you
                double up = stage == 0 ? 0 : stage == 1 ? strung(t) : 1, loose = stage == 0 ? 0 : stage == 1 ? Gait.ease((t - LOOSE + 1) / 3.5) : 1, w = stage == 0 ? creep(p) : 1, strain = stage == 1 && t < LOOSE - 2 ? Math.sin(age * 2.3) * up * (1 - up) * 4 : 0;
                c.snap = loose > 0 ? 2.4 : 1.5;
                c.lean = (Mth.lerp(loose, Mth.lerp(up, 30 * w, -20), 27) + 0.8 * strain) * (stage == 2 ? out : 1);
                c.rise = 1 + (Mth.lerp(loose, Mth.lerp(up, -0.14 * w, 0.32), -0.03)) * (stage == 2 ? out : 1);
                c.nod = Mth.lerp(loose, Mth.lerp(up, -8 * w, 24), 0) * k;
                c.jaw = Mth.lerp(loose, 0.15 + 0.45 * up, 1) * k;
                c.sway = 5 * Math.sin(age * 0.45) * (1 - loose) * k;
                c.itch = (1 - 0.35 * up) * (1 - loose) * k;
                c.sniff = Math.max(c.sniff, 0.6 * up * (1 - loose));
                if (stage < 2 || p < 0.4) for (int i = 0; i < 2; i++) {
                    double bob = 3 * Math.sin(age * 0.9 + i * 2.6) * (1 - loose), round = Mth.lerp(loose, Mth.lerp(up, 14, 30), 12), high = Mth.lerp(loose, Mth.lerp(up, Mth.lerp(w, -40, -14), 72), 6) + bob;
                    arm(c, i, round, high, 0.96, to(6, Mth.lerp(loose, Mth.lerp(up, -40, -28), 16)), to(4, Mth.lerp(loose, Mth.lerp(up, 50, 62), 106)));
                }
            }
            case "stunned" -> {                                    // over on its hands, its head going round
                double s = stage == 0 ? in : stage == 1 ? 1 : out;
                c.rise = 1 - 0.13 * s + (stage == 0 ? 0.2 * Math.sin(Math.PI * p) : 0);
                c.lean = stage == 0 ? -24 * Math.sin(Math.PI * p) + 24 * in : 26 * s + 3 * Math.sin(age * 0.12) * s;
                c.sway = 9 * Math.sin(age * 0.16) * s;
                c.nod = -16 * s + 9 * Math.sin(age * 0.19) * s;
                c.turn = 20 * Math.sin(age * 0.16 + 1) * s;
                c.tilt = 20 * Math.sin(age * 0.16) * s;
                c.jaw = 0.55 * s;
                c.sniff = 0;
                if (stage == 0) c.both(v(1.75, 3.1, 0.9), v(-0.2, 0.75, 0.2), v(0.8, 0.2, 0.7));       // over its ears
            }
            case "rite" -> {                                       // drawn up over those who kneel to it, its hands laid together, and it sways
                c.rise = 1 + 0.3 * k;
                c.lean = -9 * k + 4 * Math.sin(age * 0.07) * k;
                c.sway = 9 * Math.sin(age * 0.055) * k;
                c.nod = 24 * k;
                c.sniff = Math.max(c.sniff, k);
                c.jaw = k * (0.35 + 0.3 * Math.abs(Math.sin(age * 0.1)));
                c.elbows = -0.6;
                Vec3 pray = v(0.95, 2.35, 2.45), wide = v(2.3, 4.0, 0.6);
                double u = stage == 1 ? t % WARDS : stage == 0 ? t + WARDED - FIRST : 0, q = stage == 1 && t > n - 10 ? Gait.ease((t - n + 10) / 8) : 0;      // thrown up when it is answered
                if (u > 5 && u < 21 && q <= 0) {                   // nobody comes near while they pray: it sweeps them off, both hands
                    c.snap = 2.4;
                    c.nod = 0;
                    c.sniff = 0.5;
                    c.jaw = 0.8;
                    wards(c, Gait.ease((u - 5) / 4), u < WARDED - 1 ? 0 : Gait.ease((u - WARDED + 1) / 3.4));
                } else c.both(pray.lerp(wide, q).add(0, 0, 0.5 * (1 - k)), v(-0.12 + 0.6 * q, 1, 0.15), v(1 - q, 0, -q));
            }
            case "death" -> {
                double s = stage == 0 ? in : 1;
                c.rise = stage == 0 ? 1 + 0.3 * in : stage == 1 ? 1.3 - 0.1 * Gait.ease(p) + 0.05 * Math.sin(age * 1.3) : 1.2 - 1.5 * Gait.ease(p * 1.3);
                c.lean = stage == 1 ? -14 + 10 * Math.sin(age * 0.33) : -14 * s;
                c.sway = 12 * Math.sin(age * 0.27) * s;
                c.nod = 50 * s;
                c.turn = 24 * Math.sin(age * 0.4) * s;
                c.jaw = s;
                c.sniff = s;
                c.heap = 1.4;
                c.snap = 1.3;
                double w = age * 0.5;
                c.hold(0, v(2.0, 3.4 + 0.9 * Math.sin(w), 0.9 + 0.8 * Math.cos(w)), v(0.4, 0.8, 0.4), v(0.3, 0, -1));
                c.hold(1, v(2.0, 3.4 - 0.9 * Math.sin(w), 0.9 - 0.8 * Math.cos(w)), v(0.4, 0.8, 0.4), v(0.3, 0, -1));
            }
            default -> {
            }
        }
    }
}
