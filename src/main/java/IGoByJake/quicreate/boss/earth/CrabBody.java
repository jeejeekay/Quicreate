package IGoByJake.quicreate.boss.earth;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.body.Strider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** How the Wreckhermit holds itself, and where its pieces go. The same on both sides. */
public final class CrabBody {
    /** What it lives in: a warship's bow, a whaler, a lightship, nothing. */
    public static final int GALLEON = 0, WHALER = 1, LIGHTSHIP = 2, NAKED = 3;
    public static final String[] HULLS = {"galleon", "whaler", "lightship"};
    /** Ticks of one blow with a claw, and into each at which it lands. The cutter reaches far and narrow, the crusher comes down close by and wide. */
    public static final int PINCH = 26, SHUTS = 14;
    /** Which claw is which. */
    public static final int CRUSHER = 0, CUTTER = 1;
    /** How far out the anchor swings. */
    public static final double CHAIN = 7.6;
    /** How long the anchor takes to go round; how far out the top of the lighthouse comes down, and when. */
    public static final int SWING = 19, FELLED = 5;
    public static final double TOPPLES = 6.8;

    private CrabBody() {
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double sg(int hand) {
        return hand == 0 ? 1 : -1;
    }

    public static void pose(Strider s, String move, int stage, double t, double n, boolean asleep, int hull, int side, double age) {
        Strider.Cues c = s.cues;
        c.rest();
        double p = Mth.clamp(t / Math.max(1, n), 0, 1), in = stage == 0 ? Gait.ease(p) : stage == 1 ? 1 : 1 - Gait.ease(p);
        c.head = v(0, 0.25 + 0.03 * Math.sin(age * 0.13), 0.55);
        c.shift = v(0, 0.05 * Math.sin(age * 0.1), 0);
        c.jaw = 0.25 + 0.2 * Math.sin(age * 0.4);
        // the big claw carried in front, the small one busy
        c.hand[0] = v(0.35, 0.15 + 0.06 * Math.sin(age * 0.08), 1.7);
        c.hand[1] = v(-0.9 + 0.1 * Math.sin(age * 0.11), 0.5 + 0.22 * Math.max(0, Math.sin(age * 0.19)), 1.2);
        // held level, whatever the arm behind them does; only a blow lets them follow through
        if (!(stage == 1 && (move.equals("lamp") || move.equals("anchor") || move.equals("pinch") || move.equals("frenzy") || move.equals("boomerang") || move.equals("crush")) || move.equals("pinch") || move.equals("frenzy") || move.equals("bulwark") || move.equals("shove"))) c.point[0] = c.point[1] = v(0, asleep ? -0.35 : move.equals("wake") || move.equals("roar") || move.equals("horn") || move.equals("young") ? 0.9 : -0.1, 1);
        if (hull == NAKED) {
            c.height = 0.82;
            c.pitch = -5;
        }
        if (asleep) {
            shut(c, 1);
            return;
        }
        int a = side > 0 ? 0 : 1;
        if (move.equals("lamp") && stage == 1 && t > 14) move = "pinch";                                   // it goes on with that while its light goes round
        switch (move) {
            case "wake" -> {
                if (stage == 0) shut(c, 1);
                else {
                    shut(c, stage == 1 ? 1 - Gait.ease(t / 14) : 0);
                    threat(c, stage == 1 ? Gait.ease((t - 8) / 12) : in, age);
                }
            }
            case "roar", "horn", "young" -> threat(c, in, age);
            case "pinch", "frenzy" -> {
                int w = stage == 1 ? blow((int) (t / PINCH)) : CUTTER;
                double q = stage == 1 ? t % PINCH : stage == 0 ? 4 * in : PINCH, s2 = sg(w);
                boolean cut = w == CUTTER;
                double back = Gait.ease(Math.min(1, q / (SHUTS - 3))), hit = q < SHUTS - 2 ? 0 : 1, off = Gait.ease(Mth.clamp((q - SHUTS - 5) / (PINCH - SHUTS - 5.0), 0, 1));
                if (stage < 2) {
                    if (cut) {                                      // drawn back beside its head like an arrow, then straight out
                        c.hand[w] = hit == 0 ? v(1.5 * s2 * back + 0.9 * s2 * (1 - back), 0.5 + 0.35 * back, mix(1.2, -0.7, back)) : v(mix(-0.1, 0.9, off) * s2, mix(-0.15, 0.4, off), mix(3.0, 1.3, off));
                        c.point[w] = v(hit == 0 ? 0 : -0.06 * s2, hit == 0 ? 0.1 : mix(-0.16, 0, off), 1);
                        c.twist = s2 * (hit == 0 ? -22 * back : mix(20, 0, off));
                    } else {                                        // hauled right up over its back, and dropped
                        c.hand[w] = hit == 0 ? v(0.5 * s2, mix(0.3, 2.5, back), mix(1.6, 0.6, back)) : v(mix(-0.15, 0.4, off) * s2, mix(-0.3, 0.2, off), mix(2.6, 1.7, off));
                        c.point[w] = v(0, hit == 0 ? mix(0, 1.1, back) : mix(-0.12, 0, off), 1);
                        c.pitch = hit == 0 ? 11 * back : mix(-7, 0, off);
                    }
                    c.hand[1 - w] = v(1.3 * sg(1 - w), 0.6, 0.9);
                    c.point[1 - w] = v(0, 0.1, 1);
                    c.handSnap = hit == 0 ? 1.5 : 3.4;
                    c.snap = 1.5;
                }
                c.jaw = 1;
            }
            case "bulwark", "shove" -> {                            // all anyone sees of it is that claw
                boolean shove = move.equals("shove");
                double k = shove ? stage == 0 ? 1 : 0 : in, back = shove && stage == 0 ? in : 0;
                c.hand[0] = shove && stage > 0 ? v(-0.3, 0.1, 3.0) : v(mix(0.35, -0.75, k), mix(0.15, 0.0, k), mix(1.7, 2.1, k) - 0.9 * back);
                c.point[0] = shove && stage > 0 ? v(0, 0.05, 1) : v(-1.1 * k, 0.12, mix(1, 0.35, k));
                c.hand[1] = v(-1.6, 0.9 + 0.15 * Math.sin(age * 0.3), -0.2);
                c.point[1] = v(-0.1, 0.35, 1);
                c.height = 1 - 0.14 * k;
                c.shift = v(0, 0, -0.5 * back);
                c.handSnap = shove && stage == 1 ? 3.4 : 1.6;
            }
            case "flick" -> {                                       // in, and out
                double q = stage == 0 ? 0 : stage == 1 ? Gait.ease(t / 3) : in;
                both(c, stage == 0 ? v(mix(0.6, -0.1, in), 0.3, mix(1.5, 1.0, in)) : v(mix(0.6, 2.7, q), 0.35, mix(1.4, 0.8, q)));
                c.height = stage == 0 ? 1 - 0.15 * in : 1 + 0.1 * q;
                c.pitch = 7 * q;
                c.handSnap = 3.4;
                c.snap = 2;
            }
            case "scuttle" -> {
                c.height = 1 - 0.16 * in;
                c.roll = side * 7 * in;
                both(c, v(1.35, 0.7, 0.9));
                c.snap = 1.3;
            }
            case "burrow" -> {
                double d = stage == 0 ? in : stage == 1 ? 1 : 0;
                c.height = 1 - 2.15 * d;                            // all but the wreck on its back
                both(c, v(0.8, -0.3 - 0.4 * d, 1.3 - 0.5 * d));
                if (d > 0.35) for (int i = 0; i < 6; i++) c.foot[i] = v((i % 2 == 0 ? 1 : -1) * 1.9, -0.6, 1.1 - 0.55 * (i / 2 * 2));
                c.shift = v(0.2 * Math.sin(age * 1.3) * d, 0, 0);
                c.snap = 1.4;
            }
            case "erupt" -> {
                c.height = stage == 0 ? -1.1 : stage == 1 ? 1.5 : 1 + 0.2 * in;
                c.pitch = stage == 1 ? 12 : 12 * in;
                both(c, stage == 0 ? v(0.8, 0.2, 1) : v(0.7, 2.1, 1.1));
                c.handSnap = 3;
                c.snap = 2.4;
            }
            case "froth" -> {
                c.height = 1 + 0.1 * in;
                c.pitch = 9 * in;
                c.jaw = 1.3;
                both(c, v(1.5, 0.6 + 0.2 * Math.sin(age * 0.5), 0.8));
            }
            case "broadside" -> {                                   // side on, braced
                c.height = 1 - 0.12 * in;
                double kick = stage == 1 ? Math.max(0, 1 - t % 26 / 7) : 0;
                c.roll = side * (3 * in - 11 * kick);
                c.shift = v(-side * 0.35 * kick, 0, 0);
                both(c, v(1.1, -0.5, 1.2));
            }
            case "mortar" -> {
                double kick = stage == 1 ? Math.max(0, 1 - t % 12 / 6) : 0;
                c.pitch = 15 * in + 5 * kick;
                c.height = 1 - 0.1 * in - 0.12 * kick;
                both(c, v(1, -0.6, 1.1));
            }
            case "harpoon" -> {
                double kick = stage == 1 ? Math.max(0, 1 - t / 7) : 0;
                c.height = 1 - 0.14 * in;
                c.pitch = -4 * in + 9 * kick;
                both(c, v(1.35, -0.3, 0.9));
                if (stage == 1 && t > 8) c.hand[a] = v(0.3 * sg(a), 0.7 + 0.4 * Math.sin(t * 0.9), 1.4 + 0.5 * Math.cos(t * 0.9));       // hand over hand
            }
            case "anchor" -> {                                      // the big claw has the chain, and all of it goes round after that
                double q = stage == 1 ? anchor(t) : -2.1, x = -Math.sin(q), z = Math.cos(q);
                c.hand[0] = stage == 0 ? v(mix(0.35, 1.7, in), mix(0.15, 1.0, in), mix(1.7, -0.5, in)) : stage == 1 ? v(1.7 * x + 0.2, 0.7, Math.max(0.2, 1.3 + 1.3 * z)) : v(0.8, 0.3, 1.8);
                c.point[0] = stage == 1 ? v(x, 0.05, Math.max(0.1, z)) : v(0.5 * in, 0.2, 1);
                c.hand[1] = v(-1.3, 0.1, 0.6);
                c.twist = stage == 0 ? 26 * in : stage == 1 ? mix(26, -30, Mth.clamp(t / 9, 0, 1)) : -30 * in;
                c.roll = stage == 1 ? 9 * x : 0;
                c.height = 1 - 0.12 * in;
                c.handSnap = 3;
                c.snap = 2;
            }
            case "tower" -> {
                double over = topples(stage, t, n);
                c.pitch = stage == 0 ? 16 * in : over > 60 ? -13 : 0;
                c.height = stage == 0 ? 1 + 0.25 * in : over > 60 ? 0.7 : 1;
                c.shift = v(0, 0, stage == 0 ? -0.5 * in : over > 60 ? 0.4 : 0);
                both(c, stage == 0 ? v(1.5, 1.2 * in, 0.7) : v(1.7, -0.2, 0.9));
                c.jaw = 1.1 * in;
                c.snap = 2.2;
            }
            case "flares" -> {
                c.height = 1 + 0.1 * in + 0.12 * (stage == 1 ? Math.max(0, 1 - t % 9 / 4) : 0);
                c.pitch = 10 * in;
                both(c, v(1.4, 0.8, 0.9));
            }
            case "lamp" -> {
                c.height = 1 + 0.12 * in;
                c.pitch = 7 * in;
                both(c, v(1.25, 0.5, 0.8));
            }
            case "boomerang" -> {
                c.hand[a] = stage == 0 ? v(1.7 * sg(a), 1.3 * in, 1 - 1.5 * in) : stage == 1 && t < 8 ? v(0.2 * sg(a), 0.5, 2.8) : v(1.3 * sg(a), 0.9, 0.9);
                c.twist = -sg(a) * (stage == 0 ? 30 * in : stage == 1 && t < 8 ? -30 : 0);
                c.handSnap = 2.6;
                c.snap = 1.6;
            }
            case "crush" -> {                                       // reaches for it, holds it up, shuts it, and swings
                c.hand[0] = stage == 0 ? v(0.25, 0.5, 1.7 + 1.1 * in) : stage == 2 ? v(mix(0.35, -0.5, in), mix(0.15, 0.4, in), mix(1.7, 2.9, in))
                        : t < 10 ? v(0.35, mix(0.5, 1.9, Gait.ease(t / 8)), 1.9) : t < 13 ? v(0.3, 1.35, 2.1) : t < 17 ? v(1.5, 1.7, 0.6) : v(-0.6, 0.7, 3.0);
                if (stage == 1) c.point[0] = v(0, t < 10 ? 0.45 : t < 17 ? 0.5 : 0, 1);
                c.hand[1] = v(-1.3, 0.8, 1.1);
                c.twist = stage == 1 ? t < 13 ? 0 : t < 17 ? 24 : -26 : 0;
                c.pitch = stage == 1 && t < 13 ? 9 : 0;
                c.jaw = 1;
                c.handSnap = stage == 1 && t >= 9 ? 3.2 : 1.8;
                c.snap = 1.6;
            }
            case "house" -> {
                if (stage == 0) {                                   // running for it, bare behind
                    c.height = 0.8;
                    c.pitch = -7;
                    both(c, v(1.2, 0.2, 0.7));
                    c.snap = 1.3;
                } else {
                    c.height = stage == 1 ? 0.35 : mix(1, 1.15, in);
                    c.shift = stage == 1 ? v(0.25 * Math.sin(t * 0.9), 0, 0) : Vec3.ZERO;
                    both(c, v(0.7, -0.6, 1));
                }
            }
            case "tipped" -> {
                double w = Math.sin(age * 0.3);
                c.height = 1 - 0.1 * in;
                c.roll = side * 24 * in;
                c.pitch = -6 * in;
                both(c, v(1.1 + 0.3 * w, 0.4 * w, 1.1));
                for (int i = 0; i < 6; i++) if ((i % 2 == 0) == side < 0) c.foot[i] = v((i % 2 == 0 ? 1 : -1) * 2.2, 0.3 + 0.5 * Math.sin(age * 0.6 + i * 1.7), 1.1 - 0.55 * i);
            }
            case "death" -> {
                double d = stage == 0 ? 0.4 * in : 1;
                c.height = 1 - 0.52 * d;
                c.roll = side * 12 * d;
                both(c, v(1.2, -0.1 * d, 1.1));
                c.jaw = 0.1;
                for (int i = 0; i < 6; i++) if (stage > 0) c.foot[i] = v((i % 2 == 0 ? 1 : -1) * 1.5, -0.3, 1 - 0.5 * i);
            }
            default -> {
            }
        }
        if (!move.equals("bulwark") && guards(move, stage, t)) {           // across in front of its face, the flat of it to you
            c.hand[0] = v(-0.3, -0.12 + 0.05 * Math.sin(age * 0.08), 1.95);
            c.point[0] = v(-0.95, 0.12, 0.5);
        }
    }

    /** While it does this, does it hold the big claw up in front of it? Whenever it has no other use for it, with a ship or without. */
    public static boolean guards(String move, int stage, double t) {
        return switch (move) {
            case "", "mortar", "harpoon", "flares", "froth", "bulwark", "horn" -> true;
            case "lamp" -> stage == 0 || t <= 14;
            case "boomerang" -> stage == 2;
            case "pinch", "frenzy" -> stage == 2;
            default -> false;
        };
    }

    /** Which claw the so-many-eth blow is with: twice the long one, then the heavy one. */
    public static int blow(int k) {
        return k % 3 == 2 ? CRUSHER : CUTTER;
    }

    /** How far round the anchor is, so many ticks into its swing. */
    public static double anchor(double t) {
        return -2.1 + (Math.PI * 2 + 0.5) * Gait.ease(Mth.clamp(t / SWING, 0, 1) * 0.86 + 0.07);
    }

    /** How far the ship on its back has gone over, in degrees: a little back first, then all the way over its head. */
    public static double topples(int stage, double t, double n) {
        if (stage == 0) return -24 * Gait.ease(Mth.clamp((t - 6) / 14, 0, 1));
        if (stage == 1) return t < FELLED ? mix(-24, 122, (t / FELLED) * (t / FELLED)) : 122 - 5 * Math.sin(Math.min(1, (t - FELLED) / 5) * Math.PI);
        return t < 6 ? 122 : 122 * (1 - Gait.ease((t - 6) / Math.max(1, n - 6)));
    }

    private static void both(Strider.Cues c, Vec3 at) {
        c.hand[0] = at;
        c.hand[1] = at.multiply(-1, 1, 1);
    }

    private static void shut(Strider.Cues c, double k) {
        c.height = mix(1, -0.35, k);
        c.head = v(0, 0.25 - 0.2 * k, mix(0.55, -0.2, k));
        c.shift = v(0, 0, -0.5 * k);
        both(c, v(mix(0.75, 0.15, k), mix(0.1, 0.05, k), mix(1.5, 0.5, k)));
    }

    private static void threat(Strider.Cues c, double k, double age) {
        if (k <= 0) return;
        c.height = Math.max(c.height, 0) + 0.2 * k;
        c.pitch = 13 * k;
        c.jaw = 1.2 * k;
        both(c, v(1.55, 1.7 * k + 0.12 * Math.sin(age * 0.6), 0.8));
    }

    /** From the middle of the hull, which sits so far up and back on it: left, up, forward. */
    public static Vec3 onHull(Strider.Frame f, double left, double up, double ahead) {
        return f.at(left, 1.75 + up, -1.7 + ahead);
    }

    public static Vec3 lantern(Strider.Frame f) {
        return onHull(f, 0, 4.1, -0.7);
    }

    public static Vec3 harpoon(Strider.Frame f) {
        return onHull(f, 0, 2.3, 1.7);
    }

    public static void place(Strider.Frame f, double age, double glow, int hull, int lost, double topples, Pieces.Sink out) {
        Vec3 w = f.way, u = f.up, l = f.left();
        double breath = 1 + 0.015 * Math.sin(age * 0.12);
        out.piece("carapace", f.body, w, u, breath, 1, glow);
        // behind: a soft coil that nobody was meant to see
        Vec3 at = f.at(0, 0.05, -1.4), way = w.scale(-1).add(u.scale(0.12)).normalize();
        for (int i = 0; i < 4; i++) {
            Vec3 q = Pieces.square(way, u);
            out.piece(i == 3 ? "coil_tip" : "coil", at, way, q, (1 - 0.15 * i) * breath, 1, glow);
            at = at.add(way.scale(0.82));
            way = way.add(l.scale(0.36 + 0.05 * Math.sin(age * 0.2 + i))).add(u.scale(0.08)).normalize();
        }
        Vec3 h = f.head, hw = f.headWay, hu = f.headUp, hl = hu.cross(hw).normalize();
        out.piece("face", h, hw, hu, 1, 1, glow);
        for (int s = -1; s <= 1; s += 2) {
            double sway = 0.12 * Math.sin(age * 0.14 + s);
            Vec3 stalk = hu.add(hl.scale(s * (0.42 + sway))).add(hw.scale(0.25)).normalize();
            out.piece("stalk", h.add(hl.scale(0.42 * s)).add(hu.scale(0.4)), stalk, Pieces.square(stalk, hw.scale(-1)), 1, 1, glow);
            Vec3 feel = hw.add(hl.scale(s * (0.5 + 0.2 * Math.sin(age * 0.1 + s)))).add(hu.scale(0.35 + 0.2 * Math.sin(age * 0.16 + s * 2))).normalize();
            out.piece("feeler", h.add(hl.scale(0.25 * s)).add(hw.scale(0.55)), feel, Pieces.square(feel, hu), 1, 1, glow);
            double chew = 0.3 + 0.35 * f.jaw * (1 + Math.sin(age * 0.7 + s));
            Vec3 m = hw.scale(0.5).subtract(hu.scale(0.7)).add(hl.scale(s * chew)).normalize();
            out.piece("palp", h.add(hl.scale(0.28 * s)).add(hw.scale(0.6)).add(hu.scale(-0.2)), m, Pieces.square(m, hw), 1, 1, glow);
        }
        for (int i = 0; i < f.hip.length; i++) {
            Strider.Leg g = Strider.Build.CRAB.legs().get(i);
            Vec3 o = f.foot[i].subtract(f.body).multiply(1, 0, 1).normalize();
            Pieces.leg("femur", f.hip[i], f.knee[i], o, g.a(), 1, glow, out);
            Pieces.leg("tibia", f.knee[i], f.ankle[i].add(0, -0.1, 0), o, g.b() + 0.1, 1, glow, out);
        }
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "_l" : "_r";
            Pieces.bone("arm", f.root[i], f.elbow[i], u, 1.7, 1, glow, out);
            Pieces.bone("wrist", f.elbow[i], f.hand[i], u, 1.5, 1, glow, out);
            if (i == lost) continue;                                // it has thrown that one
            Vec3 d = f.point[i], up = Pieces.square(d, u);
            out.piece("claw" + n, f.hand[i], d, up, 1, 1, glow);
            double open = i == 0 ? 0.3 + 0.08 * Math.sin(age * 0.1) : 0.2 + 0.12 * Math.max(0, Math.sin(age * 0.4));
            open *= 0.4 + Math.min(1.6, Math.max(0, f.hand[i].subtract(f.root[i]).y + 0.7));
            Vec3 side = up.cross(d).normalize().scale(i == 0 ? -1 : 1), finger = d.scale(Math.cos(open)).add(side.scale(Math.sin(open)));
            out.piece("finger" + n, f.hand[i].add(d.scale(i == 0 ? 1.2 : 1.15)).add(side.scale(i == 0 ? 0.62 : 0.3)), finger, Pieces.square(finger, up), 1, 1, glow);
        }
        if (hull >= NAKED) return;
        double a = Math.toRadians(topples), cos = Math.cos(a), sin = Math.sin(a);
        Vec3 hinge = onHull(f, 0, -0.6, 1.6), w2 = w.scale(cos).subtract(u.scale(sin)), u2 = u.scale(cos).add(w.scale(sin));      // over the edge in front of it
        hull(hull, hinge.add(u2.scale(0.6)).subtract(w2.scale(1.6)), w2, u2, out);
    }

    /** A claw on its own in the air, its two halves opened out flat to a right angle, spinning. */
    public static void boomerang(int i, Vec3 at, double turn, Pieces.Sink out) {
        String n = i == 0 ? "_l" : "_r";
        Vec3 up = v(0.12 * Math.sin(turn * 0.5), 1, 0.12 * Math.cos(turn * 0.5)).normalize(), d = Pieces.square(up, v(Math.cos(turn), 0, Math.sin(turn))), side = up.cross(d).normalize().scale(i == 0 ? -1 : 1);
        Vec3 a = d.scale(0.72).subtract(side.scale(0.72)).normalize(), b = d.scale(0.72).add(side.scale(0.72)).normalize(), hub = at.subtract(d.scale(0.9));
        out.piece("claw" + n, hub, a, up, 1.05, 1.05, 0.8);
        out.piece("finger" + n, hub.add(b.scale(0.5)), b, up, 1.1, 1.35, 0.8);
    }

    /** The same on its way home, shut on something. */
    public static void grips(int i, Vec3 at, Vec3 way, Pieces.Sink out) {
        String n = i == 0 ? "_l" : "_r";
        Vec3 up = v(0, 1, 0), side = up.cross(way).normalize().scale(i == 0 ? -1 : 1), hub = at.subtract(way.scale(1.7)), finger = way.scale(Math.cos(0.4)).add(side.scale(Math.sin(0.4)));
        out.piece("claw" + n, hub, way, up, 1, 1, 0.8);
        out.piece("finger" + n, hub.add(way.scale(1.2)).add(side.scale(0.62)), finger, up, 1, 1, 0.8);
    }

    /** Links from here to there, sagging a little. */
    public static void chain(Vec3 a, Vec3 b, double sag, Pieces.Sink out) {
        double l = a.distanceTo(b);
        int n = Math.max(1, (int) Math.round(l / 0.6));
        for (int i = 0; i < n; i++) {
            double p = i / (double) n, q = (i + 1.0) / n;
            Vec3 x = a.lerp(b, p).add(0, -sag * 4 * p * (1 - p), 0), y = a.lerp(b, q).add(0, -sag * 4 * q * (1 - q), 0), d = y.subtract(x);
            if (d.lengthSqr() < 1.0E-6) continue;
            d = d.normalize();
            out.piece("link", x, d, Pieces.square(d, new Vec3(0, 1, 0)), 1, l / n / 0.5, 0);
        }
    }

    /** One of the wrecks, worn or lying about. It is built of blocks: see {@link Wrecks}. */
    public static void hull(int hull, Vec3 at, Vec3 way, Vec3 up, Pieces.Sink out) {
        out.piece("@" + HULLS[hull], at, way, up, 1, 1, 0);
    }
}
