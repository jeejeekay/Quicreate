package IGoByJake.quicreate.boss.body;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Lets a body that only knows how to walk on level ground walk up a wall and across a ceiling. Its {@link Gait} goes on living
 * in a flat world of its own; this keeps the turn that lays that world against whatever it clings to, and carries places and
 * directions from one to the other. On the floor the two are the same.
 */
public final class Cling {
    /** From its own flat world into the real one, now and a tick ago. */
    public Quaternionf turn = new Quaternionf(), turnO = new Quaternionf();
    /** Where it stands in its flat world, and in the real one. */
    public Vec3 flat = Vec3.ZERO, flatO = Vec3.ZERO, real = Vec3.ZERO;

    /** One tick: it is here now, held like this; the flat place it has moved to is worked out from that. */
    public void tick(Vec3 at, Quaternionf now, boolean level) {
        turnO = turn;
        turn = new Quaternionf(now);
        flatO = flat;
        if (level) flat = at;
        else {
            Vec3 d = back(now, at.subtract(real));
            flat = flat.add(d.x, 0, d.z);
        }
        real = at;
    }

    /** It has just been put down somewhere: there is no halfway between that and where it was. */
    public void snaps() {
        turnO = turn;
        flatO = flat;
    }

    public static Vec3 out(Quaternionf q, Vec3 v) {
        Vector3f r = q.transform(new Vector3f((float) v.x, (float) v.y, (float) v.z));
        return new Vec3(r.x, r.y, r.z);
    }

    public static Vec3 back(Quaternionf q, Vec3 v) {
        return out(new Quaternionf(q).conjugate(), v);
    }

    /** A joint of the body, in the real world. */
    public Vec3 place(Vec3 joint) {
        return real.add(out(turn, joint.subtract(flat)));
    }

    /** The same for drawing, part of a tick on. */
    public Pieces.Sink onto(float partial, Vec3 at, Pieces.Sink out) {
        Quaternionf q = new Quaternionf(turnO).slerp(turn, partial);
        Vec3 from = flatO.lerp(flat, partial);
        return (name, joint, way, up, wide, along, glow) -> out.piece(name, at.add(out(q, joint.subtract(from))), out(q, way), out(q, up), wide, along, glow);
    }

    /** Turns this a little further, so that its up comes nearer to that normal; no more than so many degrees. */
    public static Quaternionf toward(Quaternionf q, Vec3 normal, double most) {
        Vec3 up = out(q, new Vec3(0, 1, 0)), axis = up.cross(normal);
        double a = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, up.dot(normal)))));
        if (a < 0.5) return q;
        if (axis.lengthSqr() < 1.0E-5) axis = out(q, new Vec3(1, 0, 0));
        axis = axis.normalize();
        return new Quaternionf().rotationAxis((float) Math.toRadians(Math.min(most, a)), (float) axis.x, (float) axis.y, (float) axis.z).mul(q).normalize();
    }
}
