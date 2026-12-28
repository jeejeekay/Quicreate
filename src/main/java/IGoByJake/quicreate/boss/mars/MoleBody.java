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
        /** How fast it takes up a pose. */
        public double snap;
        /** Is this hand held, not in the ground? Where, which way the blades point, and which way the back of the hand looks. Left is outward for both hands. */
        public final boolean[] held = new boolean[2];
        public final Vec3[] hand = new Vec3[2], aim = new Vec3[2], back = new Vec3[2];
        /** The heap of earth round it: 1 = as it is pushed up standing there. */
        public double heap;

        public void rest() {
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
        Vec3 p = at.add(out(new Vec3(2.1, 0, 1.6).scale(SIZE), left, way, side)).add(going);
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
                f.hand[i] = was == null ? want : moves(was.add(going), want, q, 0.7 + 0.55 * snap);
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
        for (int i = 0; i < 2; i++) {
            double s = i == 0 ? 1 : -1;
            f.shoulder[i] = f.chest.add(f.chestUp.scale(0.55 * SIZE)).add(chestLeft.scale(s * 1.34 * SIZE)).add(f.chestWay.scale(0.1 * SIZE));
            Vec3 d = f.hand[i].subtract(f.shoulder[i]);
            double far = d.length(), most = UPPER + FORE, reach = Mth.clamp(far, Math.abs(UPPER - FORE) + 0.1, most * 0.985);
            Vec3 line = d.scale(1 / Math.max(far, 1.0E-4)), pole = chestLeft.scale(s * 1.0).add(0, 0.3, 0).subtract(f.chestWay.scale(0.35));
            pole = f.pole[i] = now.pole[i] == null ? Pieces.square(line, pole) : Turning.turned(now.pole[i], line, pole, 0.3);
            double along = Mth.clamp((UPPER * UPPER - FORE * FORE + reach * reach) / (2 * reach), -UPPER, UPPER), high = Math.sqrt(Math.max(0, UPPER * UPPER - along * along));
            Vec3 elbow = line.scale(along * Math.max(1, far / reach)).add(pole.scale(high));
            if (now.elbow[i] != null) elbow = moves(now.elbow[i].subtract(now.shoulder[i]), elbow, 1, 0.75);
            f.elbow[i] = f.shoulder[i].add(elbow);
            Vec3 bend = f.chestWay.scale(-1), one = elbow.normalize(), two = f.hand[i].subtract(f.elbow[i]).normalize();
            f.upper[i] = now.upper[i] == null ? Pieces.square(one, bend) : Turning.turned(now.upper[i], one, bend, 0.3);
            f.fore[i] = now.fore[i] == null ? Pieces.square(two, bend) : Turning.turned(now.fore[i], two, bend, 0.3);
        }
        before = now.base == null ? f : now;
        now = f;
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
            double big = SIZE * 1.12;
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
        for (int i = 0; i < 2; i++) c.hold(i, v(0.85 * wide + 0.1 * Math.sin(age * 0.7 + i), low + 0.12 * Math.sin(age * 0.9 + i * 2), 2.5 + 0.35 * Math.sin(age * 0.8 + i * Math.PI)), v(-0.12 * wide, 0.12 + 0.1 * Math.sin(age * 1.1 + i), 1), v(0.25, 1, 0));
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
        Vec3 root = v(1.34, -SINK / SIZE + LOW / SIZE * Math.cos(a * 0.3) + MID / SIZE * Math.cos(a * 0.7) + 0.55 * Math.cos(a), 0.1 + LOW / SIZE * Math.sin(a * 0.3) + MID / SIZE * Math.sin(a * 0.7) + 0.55 * Math.sin(a));
        c.hold(side, root.add(to(round, up).scale(far * (UPPER + FORE) / SIZE)), aim, back);
    }

    /** Quickly nearly all the way, and the rest of it slowly: winding up never stands still. */
    private static double creep(double p) {
        p = Mth.clamp(p, 0, 1);
        return 0.86 * (1 - Math.pow(1 - Math.min(1, p * 1.7), 3)) + 0.14 * p;
    }

    /** One hand's swing: drawn back and out with the whole trunk behind it (wind), then through, low in front and out on the other side (hit). The trunk goes first, the wrist comes last. */
    private static void sweep(Cues c, int side, double wind, double hit, double body, double after) {
        double d = side == 0 ? 1 : -1, low = Math.sin(Math.PI * Math.pow(hit, 0.8));
        c.twist = d * Mth.lerp(body, 40 * wind, -44);
        c.sway = d * Mth.lerp(body, 9 * wind, -11);
        c.lean = Mth.lerp(body, -8 * wind, 10) + 12 * Math.sin(Math.PI * body);
        c.rise += 0.1 * wind * (1 - body) - 0.1 * Math.sin(Math.PI * body);
        c.turn = d * Mth.lerp(body, -26 * wind, 30);                 // it keeps its face on you
        double round = Mth.lerp(hit, Mth.lerp(wind, 26, 92), -34) - 8 * after, up = Mth.lerp(hit, Mth.lerp(wind, -38, 16), 2) - 40 * low + 10 * after;
        double lag = round + Mth.lerp(hit, 38 * wind, -30);
        arm(c, side, round, up, 0.9 + 0.09 * low, to(lag, up * 0.5 + 14 * wind * (1 - hit)), to(lag + 90, 12));
    }

    /** Everybody off: both forearms crossed before its chest, and thrown wide. */
    private static void wards(Cues c, double in, double w) {
        c.rise += -0.09 * in * (1 - w) + 0.1 * w;
        c.lean = Mth.lerp(w, 12 * in, -9);
        double round = Mth.lerp(w, -26 * in, 96), up = Mth.lerp(w, -14, 14) + 14 * Math.sin(Math.PI * w);
        for (int i = 0; i < 2; i++) arm(c, i, round, up + (i == 0 ? 1 : -1) * 13 * (1 - w), Mth.lerp(w, 0.78, 0.98), to(Mth.lerp(w, -48, 120), up + 14), to(Mth.lerp(w, 42, 210), 10));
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
                c.snap = stage == 1 ? 2.1 : stage == 0 ? 1.35 : 1;
                if (stage == 0) sweep(c, h, creep(p), 0, 0, 0);
                else if (stage == 1) sweep(c, h, 1, Gait.ease(t / 4.6), Gait.ease((t + 1.4) / 4.6), Gait.ease((t - 4) / 7));
                else {
                    c.twist = (h == 0 ? 1 : -1) * -44 * out;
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
                    else c.hold(i, to(Mth.lerp(down, 34, -13), Mth.lerp(down, 104, -36)).scale(Mth.lerp(down, 2.33, 2.05)).add(1.34, Mth.lerp(down, 2.2, 1.94), Mth.lerp(down, -0.55, 1.2)), to(4, Mth.lerp(down, 128, -52)), to(4, Mth.lerp(down, 215, 40)));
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
                    double lag = stage == 1 ? Gait.ease((t - (i == h ? 0 : 0.7)) / 5.5) : q, up = Mth.lerp(lag, Mth.lerp(stage == 0 ? w : 1, -20, -52), 96);
                    arm(c, i, Mth.lerp(lag, 4, 30), up, 0.97, to(Mth.lerp(lag, -10, 14), up + Mth.lerp(lag, 34, 30)), to(0, up - 70));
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
                    Vec3 wall = v(1.12 + 0.34 * pat, 2.45 + 0.42 * Math.cos(w + i * Math.PI) + 0.8 * bob, 2.0 + 0.24 * press), floor = v(0.85, 0.55, 2.5);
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
                    double shut = stage == 1 ? Gait.ease(t / 3) : 1, flung = stage == 2 ? 1 : has ? Gait.ease((t - 47) / 4) : 0, chew = has && flung <= 0 ? Math.abs(Math.sin((t - 6) * Math.PI / 12)) : 0;
                    c.rise = stage == 1 ? Mth.lerp(Gait.ease(t / 7), 0.15, has ? 1.16 : 1.3) : 1 + 0.2 * out;
                    c.snap = flung > 0 && stage == 1 ? 2.6 : 1.9;
                    c.heap = 1.3;
                    c.lean = has ? Mth.lerp(flung, 12, 30) * (stage == 2 ? out : 1) - 9 * chew : 0;
                    c.nod = has ? -14 + 26 * chew : 20 * out;
                    c.turn = has && flung <= 0 ? 16 * Math.sin(t * 0.5) : 0;
                    c.jaw = has ? 0.25 + 0.85 * chew : 0.6;
                    c.sniff = sees ? 0.9 : 0.3;
                    c.itch = has ? 0.35 : 0;
                    if (stage == 1 || p < 0.4) c.both(has ? v(Mth.lerp(flung, Mth.lerp(shut, 1.6, 0.62), 1.5), Mth.lerp(flung, 2.9, 3.6), Mth.lerp(flung, 1.95, 2.9)) : v(Mth.lerp(shut, 1.6, 0.25), 3.1, 1.6), has ? v(Mth.lerp(flung, -0.75, 0.1), Mth.lerp(flung, 0.35, 0.5), Mth.lerp(flung, 0.6, 1)) : v(-0.3, 0.9, 0.3), v(0.6, 0.6, -0.4));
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
            case "call" -> {                                       // come here, says one long finger after the other
                double w = age * 0.3;
                c.lean = 6 * k;
                c.sway = side * (8 + 3 * Math.sin(w)) * k;
                c.nod = (14 + 6 * Math.sin(w)) * k;
                c.tilt = side * 12 * k;
                c.itch = 0.9 * k;
                c.jaw = k * (0.3 + 0.25 * Math.abs(Math.sin(age * 0.2)));
                if (stage < 2 || p < 0.5) arm(c, h, 34 + 6 * Math.sin(w), 4 + 12 * Math.sin(w), 0.86 - 0.12 * Math.cos(w), to(16, 34 + 16 * Math.sin(w + 0.7)), to(10, -62));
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
                if (stage == 0) c.both(v(0.95, 3.1, 0.9), v(-0.35, 0.75, 0.2), v(0.8, 0.2, 0.7));       // over its ears
            }
            case "rite" -> {                                       // drawn up over those who kneel to it, its hands laid together, and it sways
                c.rise = 1 + 0.3 * k;
                c.lean = -9 * k + 4 * Math.sin(age * 0.07) * k;
                c.sway = 9 * Math.sin(age * 0.055) * k;
                c.nod = 24 * k;
                c.sniff = Math.max(c.sniff, k);
                c.jaw = k * (0.35 + 0.3 * Math.abs(Math.sin(age * 0.1)));
                Vec3 pray = v(0.42, 2.7, 1.75), wide = v(2.3, 4.0, 0.6);
                double u = stage == 1 ? t % WARDS : stage == 0 ? t + WARDED - FIRST : 0, q = stage == 1 && t > n - 10 ? Gait.ease((t - n + 10) / 8) : 0;      // thrown up when it is answered
                if (u > 5 && u < 21 && q <= 0) {                   // nobody comes near while they pray: it sweeps them off, both hands
                    c.snap = 2.4;
                    c.nod = 0;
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
