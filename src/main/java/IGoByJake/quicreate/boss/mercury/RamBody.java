package IGoByJake.quicreate.boss.mercury;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** How the two rams hold themselves, and where their pieces go. The same on both sides. */
public final class RamBody {
    public static final double SIZE = 0.74;
    public static final Gait.Build BUILD = Gait.Build.RAM.scaled(SIZE);

    private RamBody() {
    }

    private static Vec3 h(double x, double y, double z) {
        return new Vec3(x, y, z).scale(SIZE);
    }

    public static void pose(Gait g, String move, int stage, double t, double n, boolean asleep, int side, double age) {
        Gait.Cues c = g.cues;
        c.rest();
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        c.head = h(Math.sin(age * 0.06) * 0.05, 0.42 + 0.02 * Math.sin(age * 0.11), 0.72);
        c.nod = -16 + 3 * Math.sin(age * 0.08);
        c.lash = Math.sin(age * 0.4) * 1.2 * Math.max(0, Math.sin(age * 0.05));
        if (asleep) {
            bed(c, 1, age);
            return;
        }
        switch (move) {
            case "wake" -> {
                if (stage == 0) bed(c, 1 - in, age);
                else {
                    c.head = h(0, 0.42 + 0.25 * in, 0.62);
                    c.nod = -16 + 40 * in;
                    c.jaw = 0.8 * in;
                    c.paw[(int) (t / 7) % 2] = Math.max(0, Math.sin(t / 7 * Math.PI)) * 0.5;
                }
            }
            case "circuit", "arc" -> {                              // the long way round, head down and looking for its line
                c.head = h(0, 0.02, 1.0);
                c.nod = -30;
                c.fore = 0.92;
            }
            case "perched" -> {                                     // four feet on a rock the size of a table
                c.huddle = 1;
                c.head = h(0, 0.5, 0.65);
                c.nod = stage == 1 ? -30 : -10;
                c.fore = 0.97 - 0.12 * Math.max(0, p - 0.6);
                c.hind = 0.97 - 0.2 * Math.max(0, p - 0.6);
            }
            case "dash", "charge", "pincer" -> {
                c.head = h(0, mix(0.42, -0.22, in), mix(0.72, 0.95, in));
                c.nod = -16 - 34 * in;
                c.fore = 1 - 0.12 * in;
                if (stage == 0 && !move.equals("pincer")) {
                    c.paw[(int) (t / 7) % 2] = Math.max(0, Math.sin(t / 7 * Math.PI)) * 0.5;
                    c.hind = 1 - 0.2 * in;
                }
            }
            case "butt" -> {
                c.rear = stage == 0 ? 0.75 * in : stage == 1 ? Math.max(0, 0.75 - t / 5) : 0;
                c.head = h(0, stage == 0 ? 0.6 : mix(0.42, -0.4, in), stage == 0 ? 0.6 : mix(0.72, 1, in));
                c.nod = stage == 0 ? -8 : -16 - 44 * in;
                c.snap = stage == 1 ? 2 : 1.2;
                c.fore = stage == 1 ? 0.82 : 1;
            }
            case "hop" -> {
                if (stage == 0) c.fore = c.hind = 1 - 0.3 * in;
                else if (stage == 1) {
                    c.air = true;
                    c.stretch = -0.7;
                    c.head = h(0, 0.4, 0.75);
                } else c.fore = c.hind = 1 - 0.34 * in;
            }
            case "filings" -> {
                c.head = h(0, 0.42 + 0.25 * in, 0.6);
                c.nod = -16 + 30 * in;
                c.tilt = stage == 1 ? 9 * Math.sin(t * 0.5) : 0;
                c.fore = 1 + 0.06 * in;
            }
            case "pull", "repel" -> {                               // four feet planted, everything it has
                c.fore = 1 - 0.18 * in;
                c.hind = 1 - 0.14 * in;
                c.head = h(0, mix(0.42, 0.05, in) + (stage == 1 ? 0.03 * Math.sin(age * 1.7) : 0), 0.9);
                c.nod = -16 - 16 * in;
                c.jaw = 0.4 * in;
            }
            case "janus" -> {                                       // one end of the two-headed one, waiting its turn
                c.head = h(0.12 * Math.sin(age * 0.13), 0.12, 0.92);
                c.nod = -30;
                c.fore = 0.93;
            }
            case "trails" -> {                                      // and carried along backwards by the other end
                c.head = h(0.1 * Math.sin(age * 0.5), 0.62, 0.6);
                c.nod = 6;
                c.jaw = 0.6;
            }
            case "whirl" -> {
                c.head = h(0, -0.1, 1);
                c.nod = -36;
                c.fore = 0.9;
                c.snap = 1.6;
            }
            case "clash" -> {
                double w = Math.sin(age * 0.2) * in;
                c.fore = 1 - 0.55 * in;
                c.hind = 1 - 0.4 * in;
                c.roll = side * 16 * in + 3 * w;
                c.head = h(0.18 * w, mix(0.42, -0.3, in), 0.85);
                c.tilt = 26 * w;
                c.nod = -20;
                c.jaw = 0.45 * in;
            }
            case "death" -> {
                double d = stage == 0 ? 0.5 * in : 1;
                c.fore = 1 - 0.7 * d;
                c.hind = 1 - 0.68 * d;
                c.roll = side * 40 * d;
                c.head = h(0.2 * d, mix(0.42, -0.6, d), 0.8);
                c.tilt = side * 40 * d;
                c.jaw = 0.4;
            }
            default -> {
            }
        }
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static void bed(Gait.Cues c, double k, double age) {
        c.fore = 1 - 0.66 * k;
        c.hind = 1 - 0.66 * k;
        c.curl = k;
        c.head = h(0.2 * k, mix(0.42, -0.12, k) + 0.01 * Math.sin(age * 0.06), 0.8);
        c.nod = -16;
        c.glance = 26 * k;
        c.lash = 0;
        c.jaw = 0;
    }

    /** The same thing laid over: turned about the way it runs, until up is this way in. */
    public static Vec3 leans(Vec3 v, Vec3 way, Vec3 in, double k) {
        Vec3 up = new Vec3(0, 1, 0);
        double a = Math.PI / 2 * k, c = Math.cos(a), s = Math.sin(a), side = v.dot(in), high = v.y;
        return v.subtract(in.scale(side)).subtract(0, high, 0).add(up.scale(high * c - side * s)).add(in.scale(high * s + side * c));
    }

    // ------------------------------------------------------------------ what it is put together from

    /** One piece, where it is and how it lies. */
    public record Part(String name, Vec3 at, Vec3 way, Vec3 up) { }

    private static void put(List<Part> all, String name, Vec3 at, Vec3 way, Vec3 up) {
        way = way.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : way.normalize();
        all.add(new Part(name, at, way, Pieces.square(way, up)));
    }

    /** As a ram. Every piece keeps a little way off the next, and none of them is ever quite still. */
    public static List<Part> ram(Gait.Frame f, double age) {
        List<Part> all = new ArrayList<>(40);
        Vec3 l = f.foreLeft(), hl = f.hindLeft(), mid = f.chest.lerp(f.hips, 0.45).add(f.foreUp.scale(-0.05 * SIZE));
        double k = SIZE;
        put(all, "core", mid, new Vec3(Math.sin(age * 0.05), 0.4 * Math.sin(age * 0.031), Math.cos(age * 0.05)), new Vec3(0, 1, 0));
        put(all, "chest", f.chest.add(f.foreUp.scale(0.46 * k)).add(f.foreWay.scale(0.18 * k)), f.foreWay, f.foreUp);
        put(all, "hips", f.hips.add(f.hindUp.scale(0.22 * k)).add(f.hindWay.scale(-0.24 * k)), f.hindWay, f.hindUp);
        for (int s = -1; s <= 1; s += 2) {
            put(all, "plate", f.chest.add(l.scale(s * (0.94 + 0.03 * Math.sin(age * 0.09 + s)) * k)).add(f.foreUp.scale(-0.08 * k)), f.foreWay.scale(s), f.foreUp.add(l.scale(s * 0.22)));
            put(all, "plate", f.hips.add(hl.scale(s * (0.86 + 0.03 * Math.sin(age * 0.09 + 2 + s)) * k)).add(f.hindUp.scale(-0.14 * k)), f.hindWay.scale(s), f.hindUp.add(hl.scale(s * 0.22)));
        }
        for (int i = 0; i < 2; i++) {
            double p = (i + 1) / 3.0;
            put(all, "spine", f.chest.lerp(f.hips, p).add(f.foreUp.lerp(f.hindUp, p).scale((0.72 + 0.04 * Math.sin(age * 0.1 + i * 2)) * k)), f.foreWay.lerp(f.hindWay, p), f.foreUp.lerp(f.hindUp, p));
        }
        Vec3 nape = f.head.subtract(f.neck);
        put(all, "neck", f.neck.lerp(f.head, 0.42), nape, f.foreUp.add(f.headUp));
        Vec3 w = f.headWay, u = f.headUp, hd = u.cross(w).normalize();
        put(all, "head", f.head.add(w.scale(0.1 * k)), w, u);
        double gape = 0.1 + 0.7 * f.jaw;
        put(all, "jaw", f.head.add(u.scale(-0.5 * k)).add(w.scale(-0.05 * k)), w.scale(Math.cos(gape)).subtract(u.scale(Math.sin(gape))), u);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 c = f.head.add(hd.scale(0.62 * s * k)).add(u.scale(0.0 * k)).add(w.scale(-0.42 * k));
            for (int i = 0; i < 5; i++) {
                double a = Math.toRadians(70 + i * 58), r = (0.92 - 0.06 * i) * k;
                Vec3 at = c.add(w.scale(Math.cos(a) * r)).add(u.scale(Math.sin(a) * r)).add(hd.scale(s * (0.09 * i - 0.12) * k)), way = w.scale(-Math.sin(a)).add(u.scale(Math.cos(a))).add(hd.scale(s * 0.18));
                put(all, "horn" + i, at, way, hd.scale(s));
            }
        }
        for (int i = 0; i < Gait.LEGS; i++) {
            Vec3 front = i < 2 ? f.foreWay : f.hindWay, flat = front.multiply(1, 0, 1).normalize();
            put(all, "thigh", f.top[i].lerp(f.bend[i], 0.56), f.bend[i].subtract(f.top[i]), f.front(i, 0));
            put(all, "shin", f.bend[i].lerp(f.ankle[i], 0.62), f.ankle[i].subtract(f.bend[i]), f.front(i, 1));
            put(all, "hoof", f.foot[i].add(0, 0.02, 0), flat, new Vec3(0, 1, 0));
        }
        for (int i = 0; i < 2; i++) put(all, "tail", f.hips.subtract(f.hindWay.scale((0.98 + 0.42 * i) * k)).add(f.hindUp.scale((0.34 + 0.2 * i + 0.05 * Math.sin(age * 0.2 + i)) * k)).add(hl.scale(0.12 * i * Math.sin(age * 0.16))), f.hindWay, f.hindUp);
        return all;
    }

    /** As a wheel, on edge: all of it on two rims that roll the way it goes, the core for an axle. */
    public static Part wheel(Part p, int i, int n, Vec3 middle, Vec3 way, double turned) {
        return wheel(p, i, middle, way, turned, 0.62, 1.18, 0.36);
    }

    private static Part wheel(Part p, int i, Vec3 middle, Vec3 way, double turned, double inner, double outer, double wide) {
        Vec3 up = new Vec3(0, 1, 0), l = up.cross(way).normalize();
        if (p.name.equals("core")) return new Part(p.name, middle.add(l.scale(i % 2 == 0 ? 0.3 : -0.3)), l, Pieces.square(l, up));
        double a = i * 2.399963 % (Math.PI * 2) + turned, r = (i % 3 == 0 ? inner : outer) * SIZE;
        Vec3 out = way.scale(Math.cos(a)).add(up.scale(-Math.sin(a)));
        Vec3 along = way.scale(-Math.sin(a)).subtract(up.scale(Math.cos(a)));
        return new Part(p.name, middle.add(out.scale(r)).add(l.scale((i % 2 == 0 ? wide : -wide) * SIZE)), along, Pieces.square(along, out));
    }

    // ---- a hammer

    /** One blow of it, and when in the course of that it comes down. */
    public static final int BLOW = 26, FALLS = 21;
    /** How far out the head of it is. */
    public static final double HAFT = 5.2;

    /** How high it is raised at this tick of its blows, in degrees. */
    public static double lift(double t) {
        double q = t % BLOW;
        return q < 13 ? 112 * Gait.ease(q / 13) : q < FALLS - 3 ? 112 + (q - 13) * 1.5 : q < FALLS ? Mth.lerp((q - FALLS + 3) / 3, 119, 0) : 0;
    }

    /** As a hammer: the long pieces of it for a haft, the rest a block of iron at the end, the core shining in the middle of that. */
    public static Part hammer(Part p, int i, Vec3 foot, Vec3 way, double lift) {
        double a = Math.toRadians(lift);
        Vec3 up = new Vec3(0, 1, 0), d = way.scale(Math.cos(a)).add(up.scale(Math.sin(a))), top = up.scale(Math.cos(a)).subtract(way.scale(Math.sin(a))), l = up.cross(way).normalize();
        Vec3 from = foot.add(0, 0.7, 0), head = from.add(d.scale(HAFT));
        if (p.name.equals("core")) return new Part(p.name, head, d, top);
        if (i % 3 == 0) return new Part(p.name, from.add(d.scale(0.2 + (i / 3) * 0.37)), d, top);
        int j = i - i / 3 - 1;
        Vec3 at = head.add(l.scale((j % 2 == 0 ? 0.52 : -0.52) * SIZE)).add(d.scale((j / 2 % 2 == 0 ? 0.5 : -0.5) * SIZE)).add(top.scale((j / 4 % 6 - 2.5) * 0.52 * SIZE));
        return new Part(p.name, at, top, d);
    }

    /**
     * One half of the two-headed ram: it stands with its back to the other one. The hips go up into one hump in the middle, the tails
     * stand on that, and the core hangs where they meet. The seam is how far it is being pulled apart there.
     */
    public static Part half(Part p, int i, Vec3 at, Vec3 way, double seam) {
        double k = SIZE;
        Vec3 up = new Vec3(0, 1, 0), l = up.cross(way).normalize(), d = p.at.subtract(at);
        int s = i % 2 == 0 ? 1 : -1;
        double apart = 0.45 * seam * k;
        return switch (p.name) {
            case "hips" -> new Part(p.name, at.add(way.scale(-0.72 * k + apart)).add(0, 2.12 * k + apart, 0), way, up);
            case "tail" -> new Part(p.name, at.add(way.scale(-0.95 * k + apart)).add(l.scale(0.42 * s * k)).add(0, 2.78 * k + apart, 0), up.subtract(way.scale(0.35)).normalize(), way);
            case "core" -> new Part(p.name, at.add(way.scale(-0.5 * k)).add(0, 1.6 * k, 0), p.way, p.up);
            case "thigh", "shin", "hoof" -> p;
            case "chest", "spine", "plate" -> new Part(p.name, p.at.add(0, 0.24 * k, 0).add(way.scale(d.dot(way) < 0 ? apart : apart * 0.4)), p.way, p.up);
            default -> new Part(p.name, p.at.add(0, 0.2 * k, 0), p.way, p.up);
        };
    }

    /** As a swarm: everything going round the core, each at its own height. */
    public static Part swarm(Part p, int i, int n, Vec3 middle, double age) {
        if (p.name.equals("core")) return new Part(p.name, middle, p.way, p.up);
        double a = i * 2.399963 + age * (0.16 + 0.03 * (i % 3)), y = (i % 7 - 3) / 3.0, r = Math.sqrt(Math.max(0.12, 1.15 - y * y)) * 1.35 * SIZE;
        Vec3 at = middle.add(Math.cos(a) * r, y * 1.25 * SIZE, Math.sin(a) * r), way = new Vec3(-Math.sin(a), 0.2 * Math.sin(i), Math.cos(a)).normalize();
        return new Part(p.name, at, way, Pieces.square(way, new Vec3(0, 1, 0)));
    }

    /** From one arrangement to another: every piece lets go, swings out and finds its new place, not all of them at once. */
    public static Part between(Part a, Part b, double t, int i, Vec3 middle) {
        double q = Gait.ease(Mth.clamp(t * 1.35 - (i * 5 % 9) / 8.0 * 0.35, 0, 1));
        if (q <= 0) return a;
        if (q >= 1) return b;
        Vec3 at = a.at.lerp(b.at, q), out = at.subtract(middle);
        out = out.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : out.normalize();
        at = at.add(out.scale(Math.sin(Math.PI * q) * 0.7 * SIZE));
        Vec3 turn = a.up.scale(Math.sin(Math.PI * q) * 0.6), way = a.way.lerp(b.way, q).add(turn);
        way = way.lengthSqr() < 1.0E-3 ? b.way : way.normalize();
        return new Part(b.name, at, way, Pieces.square(way, a.up.lerp(b.up, q).add(0, 0.01, 0.01)));
    }
}
