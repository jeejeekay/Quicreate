package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.body.Gait;

import net.minecraft.world.phys.Vec3;

/**
 * Where the twelve rats of his hide hold on, and what each part of the hide is good for. While a part has anyone left
 * in it he can do what that part does; when it is stripped he has to fight another way.
 */
public final class Hide {
    public static final int SEATS = 12, ALL = (1 << SEATS) - 1;
    /** Shoulders: the battering charge. Ribs: snapping at whoever stands beside it. Haunches: the long leap. Mane: the shriek. */
    public static final int MANE = bits(0, 3), SHOULDERS = bits(1, 2), LEFT = bits(4, 7), RIGHT = bits(5, 8), HAUNCHES = bits(9, 10, 11);

    /** part of the body (0 neck, 1 chest, 2 back, 3 hips), left, up, forward, degrees turned out from the spine */
    private static final double[][] SEAT = {
            {0, 0, 0.42, 0.15, 0}, {1, 0.78, 0.12, 0.1, 16}, {1, -0.78, 0.12, 0.1, -16}, {1, 0, 0.62, -0.25, 0},
            {1, 0.78, -0.24, -0.75, 10}, {1, -0.78, -0.28, -0.75, -10}, {2, 0, 0.55, -0.2, 0}, {2, 0.78, -0.08, -0.45, -8},
            {2, -0.78, -0.08, -0.45, 8}, {3, 0.78, 0.05, -0.1, 14}, {3, -0.78, 0.05, -0.1, -14}, {3, 0, 0.5, -0.25, 0}};

    /** One seat at one moment: where, the way the rat's nose points, and which way is out from him. */
    public record Seat(Vec3 at, Vec3 way, Vec3 out) {
    }

    private Hide() {
    }

    private static int bits(int... seats) {
        int b = 0;
        for (int s : seats) b |= 1 << s;
        return b;
    }

    public static Seat seat(Gait.Frame f, int i) {
        double[] s = SEAT[i];
        Vec3 at, way, up;
        switch ((int) s[0]) {
            case 0 -> {
                at = f.neck.lerp(f.head, 0.45);
                way = f.head.subtract(f.neck).normalize();
                up = f.foreUp;
            }
            case 1 -> {
                at = f.chest;
                way = f.foreWay;
                up = f.foreUp;
            }
            case 2 -> {
                at = f.back;
                way = f.foreWay.add(f.hindWay).normalize();
                up = f.foreUp.add(f.hindUp).normalize();
            }
            default -> {
                at = f.hips;
                way = f.hindWay;
                up = f.hindUp;
            }
        }
        Vec3 left = up.cross(way).normalize();
        up = way.cross(left);
        Vec3 out = left.scale(s[1]).add(up.scale(Math.max(0.12, s[2] + 0.2))).normalize();
        double turn = Math.toRadians(s[4]);
        return new Seat(at.add(left.scale(s[1])).add(up.scale(s[2])).add(way.scale(s[3])), way.scale(Math.cos(turn)).add(left.scale(Math.sin(turn) * 0.6)).normalize(), out);
    }
}
