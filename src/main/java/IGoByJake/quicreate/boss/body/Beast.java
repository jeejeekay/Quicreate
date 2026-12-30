package IGoByJake.quicreate.boss.body;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Hangs a set of pieces on a {@link Gait.Frame}, for any four-legged thing: "chest", "hips", "spine" along the back, "neck",
 * "head", "jaw", "arm", "forearm", "thigh", "shin", "hock", "hoof", "hind_hoof", "tail", "tail_tip". What only one animal has
 * (antlers, tusks, a trunk) it adds itself.
 *
 * @param spine  how many pieces between chest and hips, and how long each was made (in blocks)
 * @param neck   how many in the neck, and how long; arch how far its middle is pushed up
 * @param hock   how long the ankle piece was made
 * @param jaw    how far the hinge of the jaw is under the middle of the head, and behind it
 * @param tail   how long a tail bone was made
 */
public record Beast(Gait.Build build, int spine, double spineLong, int neck, double neckLong, double arch, double hock, double jaw, double hinge, double tail) {

    public void place(Gait.Frame f, double age, double glow, Pieces.Sink out) {
        place(f, 1, age, glow, out);
    }

    /** @param k how big it is, against the build these pieces were made for; the frame must come from a gait of that size */
    public void place(Gait.Frame f, double k, double age, double glow, Pieces.Sink all) {
        Pieces.Sink out = k == 1 ? all : (name, at, way, up, wide, along, light) -> all.piece(name, at, way, up, wide * k, along, light);
        double breath = 1 + 0.015 * Math.sin(age * 0.1), s = build.step() * k;
        out.piece("chest", f.chest, f.foreWay, f.foreUp, breath, k, glow);
        out.piece("hips", f.hips, f.hindWay, f.hindUp, breath, k, glow);
        Vec3 a = f.chest.add(f.foreWay.scale(-0.3 * s)), b = f.hips.add(f.hindWay.scale(0.3 * s)), m = f.back.scale(2).subtract(a.add(b).scale(0.5));
        for (int i = 0; i < spine; i++) {
            Vec3 p = Pieces.curve(a, m, b, (i + 0.5) / spine), way = Pieces.curve(a, m, b, i / (double) spine).subtract(Pieces.curve(a, m, b, (i + 1.0) / spine));
            double l = way.length();
            way = l < 1.0E-4 ? f.foreWay : way.scale(1 / l);
            out.piece("spine", p, way, Pieces.square(way, f.foreUp.lerp(f.hindUp, (i + 0.5) / spine)), breath, Mth.clamp(l / spineLong, 0.7 * k, 1.5 * k), glow);
        }
        Vec3 up = f.foreUp.add(f.headUp).normalize(), bow = f.neck.lerp(f.head, 0.5).add(Pieces.square(f.head.subtract(f.neck).normalize(), up).scale(arch * k));
        for (int i = 0; i < neck; i++) {
            Vec3 p = Pieces.curve(f.neck, bow, f.head, i / (double) neck), q = Pieces.curve(f.neck, bow, f.head, (i + 1.0) / neck), way = q.subtract(p);
            double l = Math.max(0.05, way.length());
            way = way.scale(1 / l);
            out.piece("neck", p, way, Pieces.square(way, up), 1 - 0.09 * i, l / neckLong * 1.12, glow);
        }
        Vec3 w = f.headWay, u = f.headUp;
        out.piece("head", f.head, w, u, 1, k, glow);
        double open = f.jaw * 0.7;
        out.piece("jaw", f.head.add(u.scale(-jaw * k)).add(w.scale(-hinge * k)), w.scale(Math.cos(open)).subtract(u.scale(Math.sin(open))), u.scale(Math.cos(open)).add(w.scale(Math.sin(open))), 1, k, glow);
        for (int i = 0; i < Gait.LEGS; i++) {
            boolean front = i < 2;
            Vec3 way = front ? f.foreWay : f.hindWay, flat = way.multiply(1, 0, 1).normalize();
            Pieces.bone(front ? "arm" : "thigh", f.top[i], f.bend[i], f.front(i, 0), front ? build.arm() : build.thigh(), 1, glow, out);
            Pieces.bone(front ? "forearm" : "shin", f.bend[i], f.ankle[i], f.front(i, 1), front ? build.forearm() : build.shin(), 1, glow, out);
            if (!front && hock > 0) Pieces.bone("hock", f.ankle[i], f.foot[i].add(0, 0.12 * k, 0), f.front(i, 2), hock, 1, glow, out);
            double lift = Mth.clamp((f.foot[i].y - Math.min(f.foot[i ^ 1].y, f.foot[(i + 2) % 4].y)) * 0.9, 0, 0.9);
            Vec3 toe = f.toe[i] != null ? f.toe[i] : flat.scale(Math.cos(lift)).add(0, -Math.sin(lift), 0);
            out.piece(front ? "hoof" : "hind_hoof", f.foot[i], toe, Pieces.square(toe, new Vec3(0, 1, 0)), 1, k, glow);
        }
        int n = f.tail.length - 1;
        for (int i = 0; i < n; i++) {
            Vec3 d = f.tail[i + 1].subtract(f.tail[i]).normalize();
            out.piece(i == n - 1 ? "tail_tip" : "tail", f.tail[i], d, Pieces.square(d, f.tailUp(i)), 1 - 0.55 * i / n, build.tailBone() * k / tail * 1.06, glow);
        }
    }
}
