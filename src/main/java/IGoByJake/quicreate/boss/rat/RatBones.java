package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where every piece of the Rat King goes for a {@link Gait.Frame}. The names are those in tools/make_models.py. */
public final class RatBones {
    private RatBones() {
    }

    public static void place(Gait.Frame f, double age, double glow, Pieces.Sink out) {
        glow *= 0.8 + 0.2 * Math.sin(age * 0.16);
        double breath = 1 + 0.018 * Math.sin(age * 0.12);
        out.piece("chest", f.chest, f.foreWay, f.foreUp, breath, 1, glow);
        out.piece("hips", f.hips, f.hindWay, f.hindUp, breath, 1, glow);
        // the hunched back between them, along a curve through its middle
        Vec3 a = f.chest.add(f.foreWay.scale(-0.5)), b = f.hips.add(f.hindWay.scale(0.5)), m = f.back.scale(2).subtract(a.add(b).scale(0.5));
        for (int i = 0; i < 3; i++) {
            Vec3 p = Pieces.curve(a, m, b, (i + 0.5) / 3), way = Pieces.curve(a, m, b, i / 3.0).subtract(Pieces.curve(a, m, b, (i + 1) / 3.0));
            double l = way.length();
            way = l < 1.0E-4 ? f.foreWay : way.scale(1 / l);
            out.piece("vertebra", p, way, Pieces.square(way, f.foreUp.lerp(f.hindUp, (i + 0.5) / 3)), breath, Mth.clamp(l / 0.55, 0.7, 1.5), glow);
        }
        Vec3 nape = f.head.subtract(f.neck);
        double nl = Math.max(0.2, nape.length());
        nape = nape.scale(1 / nl);
        Vec3 up = Pieces.square(nape, f.foreUp.add(f.headUp));
        out.piece("neck", f.neck.subtract(nape.scale(0.1)), nape, up, 1, (nl + 0.1) / 0.8, glow);
        out.piece("ruff", f.neck.add(nape.scale(nl * 0.35)), nape, up, 1, 1, glow);
        Vec3 w = f.headWay, u = f.headUp, l = u.cross(w).normalize();
        double sniff = 0.02 * Math.sin(age * 1.4) * Math.max(0, Math.sin(age * 0.07));
        out.piece("head", f.head.add(u.scale(sniff)), w, u, 1, 1 + sniff, glow);
        double open = f.jaw * 0.85;
        out.piece("jaw", f.head.add(u.scale(-0.26)).add(w.scale(-0.05)), w.scale(Math.cos(open)).subtract(u.scale(Math.sin(open))), u.scale(Math.cos(open)).add(w.scale(Math.sin(open))), 1, 1, glow);
        out.piece("crown", f.head.add(u.scale(0.5)).add(w.scale(0.12)), Pieces.square(u.scale(0.97).subtract(w.scale(0.24)).normalize(), w), u.scale(0.97).subtract(w.scale(0.24)).normalize(), 1, 1, glow * 1.1);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 way = tooth(f), root = f.head.add(w.scale(1.18)).add(l.scale(0.135 * s)).add(u.scale(-0.12));
            out.piece("incisor", root, way, Pieces.square(way, w), 1, 1, glow);
        }
        for (int i = 0; i < Gait.LEGS; i++) {
            boolean front = i < 2;
            Vec3 way = front ? f.foreWay : f.hindWay, flat = way.multiply(1, 0, 1).normalize();
            Pieces.bone(front ? "humerus" : "thigh", f.top[i], f.bend[i], f.front(i, 0), front ? 0.95 : 0.98, 1, glow, out);
            Pieces.bone(front ? "ulna" : "shin", f.bend[i], f.ankle[i], f.front(i, 1), front ? 0.92 : 1.0, 1, glow, out);
            if (!front) Pieces.bone("hock", f.ankle[i], f.foot[i].add(0, 0.1, 0), f.front(i, 2), 0.72, 1, glow, out);
            double lift = Mth.clamp((f.foot[i].y - Math.min(f.foot[i ^ 1].y, f.foot[(i + 2) % 4].y)) * 1.2, 0, 0.8);
            Vec3 toe = flat.scale(Math.cos(lift)).add(0, -Math.sin(lift), 0);
            Vec3 back = new Vec3(0, 1, 0);
            if (front && f.point[i] != null && f.raised[i] > 0.02) {   // a raised hand is turned the way the move wants it; on the ground it lies flat
                double k = Gait.ease(f.raised[i] * 3);
                toe = toe.lerp(f.point[i], k).normalize();
                back = back.lerp(f.backs[i], k);
            }
            out.piece(front ? "hand" : "foot", f.foot[i], toe, Pieces.square(toe, back), 1, 1, glow);
        }
        int n = f.tail.length - 1;
        for (int i = 0; i < n; i++) {
            Vec3 d = f.tail[i + 1].subtract(f.tail[i]).normalize();
            out.piece(i == n - 1 ? "tailtip" : i % 3 == 1 ? "tailmoss" : "tailbone", f.tail[i], d, Pieces.square(d, f.tailUp(i)), i == n - 1 ? 1.1 : 1.45 - 0.08 * i, 1.06, glow);
        }
    }

    /** Two long chisels; they swing out as he opens his mouth, and never go into the floor. */
    private static Vec3 tooth(Gait.Frame f) {
        Vec3 w = f.headWay, u = f.headUp;
        double a = 1.75 - 0.5 * Mth.clamp(f.jaw, 0, 1);
        return w.scale(Math.cos(a)).subtract(u.scale(Math.sin(a))).normalize();
    }
}
