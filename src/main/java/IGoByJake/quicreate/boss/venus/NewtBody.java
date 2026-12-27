package IGoByJake.quicreate.boss.venus;

import IGoByJake.quicreate.boss.body.Beast;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** How the Toxolotl holds itself, and where its pieces go. The same on both sides. */
public final class NewtBody {
    public static final Beast PIECES = new Beast(Gait.Build.NEWT, 4, 0.5, 1, 0.75, 0.04, 0, 0.12, 0.35, 0.52);
    /** One half of it, against the whole. */
    public static final double HALF = 0.74;

    /** The flail: how many ticks it takes to go round, and how far out from its shoulders its tail reaches then, whole. */
    public static final int SPINS = 18;
    public static final double FLAIL = 6.7;

    /** How many degrees round it is, so long after it began: quick off the mark, and all of it done a little before the end. */
    public static double spins(double t) {
        double p = Mth.clamp(t / (SPINS - 2), 0, 1);
        return 360 * (0.55 * p + 0.45 * p * p * (3 - 2 * p));
    }

    private NewtBody() {
    }

    public static void pose(Gait g, String move, int stage, double t, double n, boolean asleep, int side, double age) {
        Gait.Cues c = g.cues;
        c.rest();
        double k = g.build.stand() / Gait.Build.NEWT.stand(), p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        c.head = new Vec3(Math.sin(age * 0.06) * 0.1, 0.06 + 0.03 * Math.sin(age * 0.1), 0.75).scale(k);
        c.lash = Math.sin(age * 0.09) * 1.1;
        c.nod = 4;
        c.jaw = 0.03;
        if (asleep) {
            flat(c, 0.55, age, k);
            c.glance = 50;
            c.swing = 38;
            c.lash = 2.4;
            return;
        }
        switch (move) {
            case "wake" -> {
                if (stage == 0) {
                    flat(c, 0.55 * (1 - in), age, k);
                    c.swing = 38 * (1 - in);
                } else gape(c, in, age, k);
            }
            case "spit" -> {
                double b = stage == 1 ? Streamers.shot(t) : 0;
                gape(c, stage == 1 ? 0.6 + 0.4 * b : in * 0.5, age, k);
                c.nod = 22 * in - 14 * b;
                c.snap = 1.5;
            }
            case "snap" -> {
                if (stage == 0) {                                   // back on its haunches, chin up, tail going
                    c.fore = 1 + 0.45 * in;
                    c.hind = 1 - 0.42 * in;
                    c.nod = 20 * in;
                    c.head = new Vec3(0, 0.16 * in, 0.75 - 0.42 * in).scale(k);
                    c.jaw = 0.9 * in;
                    c.lash = Math.sin(age * 0.9) * 2 * in;
                } else {
                    c.head = new Vec3(0, 0.08, 1).scale(k);
                    c.jaw = stage == 1 && t < 6 ? 1.1 : 0.05;
                    c.snap = 2;
                }
            }
            case "tail" -> {                                        // wound up like a spring, its tail drawn round to one side; and then that is out behind it, for the whole of it is going round
                double wound = stage == 0 ? n < 20 ? Gait.ease(p / 0.6) : Gait.ease((p - 0.3) / 0.6) : 0;
                c.swing = side * (stage == 0 ? -46 * wound : 0);          // against the way it is about to go
                c.lash = side * (stage == 0 ? -5 * wound : stage == 1 ? -1.2 : 0);
                c.hind = 1 + 0.3 * in;
                c.fore = 1 - 0.35 * in;
                c.glance = side * 34 * wound;
                c.jaw = 0.4 * in;
                c.snap = stage == 1 ? 2.4 : 1.4;
                c.swivel = stage == 1 ? 0.93 : 0;
            }
            case "slip" -> {
                if (stage == 0 || stage == 1 && side == 2) {        // chest on the floor, hind end up and going from side to side: about to let go
                    double q = stage == 0 ? in : 1;
                    c.head = new Vec3(0, -0.08, 0.75 - 0.24 * q).scale(k);
                    c.fore = 1 - 0.45 * q;
                    c.hind = 1 - 0.1 * q;
                    c.swing = 13 * Math.sin(age * 0.55) * q;
                    c.lash = 4 * Math.sin(age * 0.55 - 1) * q;
                    c.jaw = 0.2 * q;
                    c.snap = 1.5;
                } else if (stage == 1 && side > 0) {               // swims: the stroke begins behind its shoulders and grows all the way to the tip of its tail
                    double w = age * 0.72;
                    c.air = true;
                    c.trail = 1;
                    c.fore = 0.66;
                    c.hind = 0.6;
                    c.head = new Vec3(0.08 * Math.sin(w + 2.4), -0.1, 1.02).scale(k);
                    c.nod = 2;
                    c.glance = 7 * Math.sin(w + 2.2);
                    c.swing = 21 * Math.sin(w);
                    c.lash = 4.6 * Math.sin(w - 1.2);
                    c.jaw = 0.32;
                    c.snap = 2.2;
                } else if (stage == 1) {                           // comes round with all four feet out
                    c.air = true;
                    c.trail = -1;
                    c.fore = c.hind = 0.66;
                    c.head = new Vec3(0, 0.12, 0.85).scale(k);
                    c.nod = 12;
                    c.jaw = 0.8;
                    c.lash = 2.5 * Math.sin(age * 0.5);
                    c.snap = 1.7;
                } else {                                           // and up again, shaking itself
                    c.fore = 1 - 0.3 * in;
                    c.hind = 1 - 0.3 * in;
                    c.nod = 10 * in;
                    c.jaw = 0.5 * in;
                    c.lash = Math.sin(age * 0.8) * 3 * in;
                }
            }
            case "pulse", "meltdown", "split" -> {
                double b = move.equals("pulse") ? Math.max(0, Math.sin(t / 18 * Math.PI * 2)) : 0.5 + 0.5 * Math.sin(age * (0.4 + 0.6 * p));
                c.fore = 1 + (0.6 + 0.2 * b) * in;
                c.hind = 1 + (0.5 + 0.2 * b) * in;
                c.head = new Vec3(0, 0.34 * in, 0.7).scale(k);
                c.nod = 4 + 30 * in;
                c.jaw = 0.7 * in;
                c.lash = Math.sin(age * 1.1) * 3 * in;
            }
            case "bond" -> {
                c.fore = 1 + 0.35 * in;
                c.hind = 1 + 0.2 * in;
                c.jaw = 0.9 * in;
                c.nod = 8 * in;
            }
            case "tend" -> {
                c.head = new Vec3(0, stage == 1 ? -0.16 : 0, 0.8).scale(k);
                c.nod = stage == 1 ? -18 : 0;
                c.jaw = stage == 1 ? 0.45 : 0.05;
                c.lash = Math.sin(age * 0.3) * 2;
            }
            case "spray" -> {                                       // hangs its head down and lets go
                gape(c, in, age, k);
                c.head = new Vec3(0.12 * Math.sin(age * 0.3), 0.5 * in, 0.6).scale(k);
                c.nod = 62 * in;
                c.jaw = 1.2 * in;
                c.snap = 1.3;
            }
            case "drop" -> {
                if (stage == 0) {                                   // the front of it lets go first
                    double q = Mth.clamp((t - 24) / 22, 0, 1);
                    c.fore = 1 + 0.9 * q * (0.85 + 0.15 * Math.sin(age * 0.5));
                    c.head = new Vec3(0, 0.3 * q, 0.75).scale(k);
                    c.nod = 40 * q;
                    c.jaw = 0.8 * q;
                    c.lash = Math.sin(age * 0.7) * 3 * q;
                } else c.fore = c.hind = 1 - 0.45 * in;
            }
            case "leap" -> {
                if (stage == 0) {
                    c.fore = c.hind = 1 - 0.5 * in;
                    c.nod = 14 * in;
                    c.lash = Math.sin(age * 0.9) * 3 * in;
                    c.swing = 9 * Math.sin(t * 0.8) * in;
                }
                else if (stage == 1) {
                    c.air = true;
                    c.stretch = 1 - 1.6 * p;
                    c.nod = 26 - 60 * p;
                    c.jaw = 0.8;
                } else c.fore = c.hind = 1 - 0.35 * in;
            }
            case "belly" -> {                                       // on its back
                c.roll = side * 168 * (stage == 0 ? in : stage == 1 ? 1 : in);
                c.fore = c.hind = 0.62;
                c.head = new Vec3(Math.sin(age * 0.6) * 0.2, 0, 0.8).scale(k);
                c.lash = Math.sin(age * 0.7) * 4;
                c.jaw = 0.5;
            }
            case "puddle" -> flat(c, in, age, k);
            case "death" -> flat(c, stage == 0 ? 0.6 * in : 1, age * (stage == 0 ? 6 : 1), k);
            default -> {
            }
        }
    }

    private static void gape(Gait.Cues c, double q, double age, double k) {
        c.head = new Vec3(0, 0.06 + 0.3 * q, 0.75).scale(k);
        c.nod = 4 + 24 * q;
        c.jaw = 0.05 + 0.95 * q;
        c.fore = 1 + 0.4 * q;
        c.lash = Math.sin(age * 0.8) * 2.4 * q;
    }

    /** Runs out like something spilt. */
    private static void flat(Gait.Cues c, double q, double age, double k) {
        c.fore = 1 - 0.62 * q;
        c.hind = 1 - 0.62 * q;
        c.curl = q;
        c.head = new Vec3(0, 0.06 - 0.3 * q + 0.02 * Math.sin(age * 0.06), 0.75).scale(k);
        c.nod = 4 - 4 * q;
        c.lash = 0;
        c.jaw = 0;
    }

    /**
     * What is inside it goes first ({@code ~} = solid, {@code !} = solid and bright), then its skin, which hides it above and shows it below.
     *
     * @param size how big it is; full how full its stomach is; melt how far it has run out, 0 to 1;
     *             gulp how far whatever it is about to spit has come up its throat, 0 = nothing on the way
     */
    public static void place(Gait.Frame f, double size, double age, double glow, double full, double melt, double gulp, Pieces.Sink all) {
        Pieces.Sink out = melt < 0.01 ? all : (n, at, w, u, wide, along, g) -> all.piece(n, at, w, u, wide * (1 + 0.35 * melt), along, g);
        Vec3 w = f.headWay, u = f.headUp;
        // bones: along its back, on into its tail, and the skull
        Vec3 a = f.chest.add(f.foreWay.scale(0.62 * size)), b = f.hips.add(f.hindWay.scale(-0.6 * size)), m = f.back.scale(2).subtract(a.add(b).scale(0.5));
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0;
            Vec3 at = Pieces.curve(a, m, b, t), up = f.foreUp.lerp(f.hindUp, t).normalize(), way = Pieces.curve(a, m, b, Math.max(0, t - 0.06)).subtract(Pieces.curve(a, m, b, Math.min(1, t + 0.06))).normalize();
            up = Pieces.square(way, up);
            out.piece("~vert", at.add(up.scale(0.16 * size)), way, up, size, size, 0);
            if (i > 0 && i < 7) out.piece("~ribs", at, way, up, size * (1 - 0.03 * Math.abs(i - 2)) * (1 + 0.02 * Math.sin(age * 0.1)), size, 0);
        }
        for (int i = 1; i < f.tail.length - 1; i++) {
            Vec3 way = f.tail[i - 1].subtract(f.tail[i]).normalize();
            out.piece("~vert", f.tail[i], way, Pieces.square(way, f.tailUp(i - 1)), size * (0.9 - 0.07 * i), size * 0.9, 0);
        }
        out.piece("~skull", f.head, w, u, size, size, 0);
        // its stomach: it is what lights it up from inside, and it fills before anything bad
        for (int i = 0; i < 7; i++) {
            double t = 0.2 + 0.075 * i, r = 0.13 * size;
            Vec3 at = Pieces.curve(a, m, b, t), up = f.foreUp.lerp(f.hindUp, t).normalize(), way = f.foreWay.lerp(f.hindWay, t).normalize(), side = up.cross(way).normalize();
            double k = size * (0.62 + 0.38 * full) * (0.9 + 0.12 * Math.sin(age * (0.12 + 0.3 * full) + i * 1.9));
            Vec3 turned = way.scale(Math.cos(age * 0.02 + i)).add(side.scale(Math.sin(age * 0.02 + i)));
            out.piece("!gut;16777215", at.add(up.scale(-0.13 * size + r * Math.sin(i * 2.3 + age * 0.04))).add(side.scale(r * 1.4 * Math.sin(i * 4.1 + age * 0.05))), turned, up, k, k, 1);
        }
        if (gulp > 0.02) {                                         // and up it comes
            Vec3 from = Pieces.curve(a, m, b, 0.2), at = gulp < 0.55 ? from.lerp(f.neck, gulp / 0.55) : f.neck.lerp(f.head.add(w.scale(0.75 * size)).add(u.scale(-0.12 * size)), (gulp - 0.55) / 0.45);
            double k = size * (0.95 + 0.25 * Math.sin(age * 1.3));
            out.piece("!gut;16777215", at, w, u, k, k, 1);
        }
        PIECES.place(f, size, age, glow, out);
    }
}
