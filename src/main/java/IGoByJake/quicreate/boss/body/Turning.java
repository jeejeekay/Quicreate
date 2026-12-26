package IGoByJake.quicreate.boss.body;

import net.minecraft.world.phys.Vec3;

/** Directions: halfway between two of them, and which way is up for something that points somewhere. */
public final class Turning {
    private Turning() {
    }

    public static Vec3 mid(Vec3 a, Vec3 b, double t) {
        Vec3 v = a.lerp(b, t);
        return v.lengthSqr() < 1.0E-6 ? b : v.normalize();
    }

    /**
     * Some of the way from one direction to another, and never farther than so many degrees: right round if need be, but not from one tick to the
     * next. For two that point away from each other it goes by way of the third.
     */
    public static Vec3 toward(Vec3 a, Vec3 b, double part, double most, Vec3 over) {
        double angle = Math.acos(Math.max(-1, Math.min(1, a.dot(b)))), step = Math.min(angle * part, Math.toRadians(most));
        if (step < 1.0E-4) return a;
        Vec3 side = b.subtract(a.scale(a.dot(b)));
        if (side.lengthSqr() < 1.0E-4) side = over.subtract(a.scale(a.dot(over)));
        if (side.lengthSqr() < 1.0E-6) return b;
        return a.scale(Math.cos(step)).add(side.normalize().scale(Math.sin(step))).normalize();
    }

    /**
     * The back of a bone that points this way now: what it was a tick ago, brought round a little to where it ought to be. However the bone goes,
     * straight through the way its back should face as well, it never turns over from one tick to the next.
     */
    public static Vec3 turned(Vec3 was, Vec3 way, Vec3 wants, double part) {
        Vec3 is = Pieces.square(way, was);
        return Pieces.square(way, toward(is, Pieces.square(way, wants), part, 32, way.cross(is)));
    }

    static void mid(Vec3[] to, Vec3[] a, Vec3[] b, double t) {
        for (int i = 0; i < to.length; i++) to[i] = a[i] == null || b[i] == null ? b[i] : a[i].lerp(b[i], t);
    }

    /** Upright for something pointing this way, tipped over to its right by so much. */
    public static Vec3 tilted(Vec3 way, double r) {
        Vec3 l = new Vec3(0, 1, 0).cross(way);
        l = l.lengthSqr() < 1.0E-5 ? new Vec3(1, 0, 0) : l.normalize();
        Vec3 u = way.cross(l);
        return u.scale(Math.cos(r)).subtract(l.scale(Math.sin(r))).normalize();
    }

    /** Turned about an axis. */
    public static Vec3 about(Vec3 v, Vec3 axis, double a) {
        return v.scale(Math.cos(a)).add(axis.cross(v).scale(Math.sin(a))).add(axis.scale(axis.dot(v) * (1 - Math.cos(a))));
    }
}
