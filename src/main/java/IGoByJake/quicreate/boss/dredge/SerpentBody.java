package IGoByJake.quicreate.boss.dredge;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A long body behind a head. Swimming, every segment goes exactly where the head went (so it follows it down its own
 * hole); thrashing, the segments are pulled into a writhing coil. Runs the same on server and client.
 */
public final class SerpentBody {
    public static final int SEGMENTS = 17;
    public static final double SPACING = 1.42;
    private final Vec3[] now = new Vec3[SEGMENTS], before = new Vec3[SEGMENTS], shown = new Vec3[SEGMENTS];
    /** Where the head has been, newest first. */
    private final List<Vec3> trail = new ArrayList<>();
    private boolean coiled;

    public boolean ready() {
        return now[0] != null;
    }

    public Vec3 at(int i) {
        return shown[i];
    }

    public Vec3 at(int i, float partial) {
        return before[i].lerp(shown[i], partial);
    }

    private void begin(Vec3 head) {
        for (int i = 0; i < SEGMENTS; i++) now[i] = before[i] = shown[i] = head.add(0, -SPACING * (i + 1), 0);
        rebuild(head);
    }

    private void rebuild(Vec3 head) {
        trail.clear();
        trail.add(head);
        trail.addAll(List.of(now));
    }

    public void follow(Vec3 head) {
        if (!ready() || head.distanceToSqr(trail.get(0)) > 400) begin(head);
        if (coiled) {
            coiled = false;
            rebuild(head);
        }
        System.arraycopy(shown, 0, before, 0, SEGMENTS);
        if (trail.get(0).distanceToSqr(head) > 1.0E-4) trail.add(0, head);
        int at = 1;
        double walked = 0;
        for (int i = 0; i < SEGMENTS; i++) {
            double want = SPACING * (i + 1);
            while (at < trail.size() && walked + trail.get(at - 1).distanceTo(trail.get(at)) < want) walked += trail.get(at - 1).distanceTo(trail.get(at++));
            Vec3 to;
            if (at >= trail.size()) {
                Vec3 end = trail.get(trail.size() - 1), prior = trail.size() > 1 ? trail.get(trail.size() - 2) : end.add(0, 1, 0);
                Vec3 on = end.subtract(prior);
                to = end.add((on.lengthSqr() < 1.0E-6 ? new Vec3(0, -1, 0) : on.normalize()).scale(want - walked));
            } else {
                Vec3 a = trail.get(at - 1), b = trail.get(at);
                double length = a.distanceTo(b);
                to = length < 1.0E-6 ? a : a.lerp(b, (want - walked) / length);
            }
            now[i] = now[i].distanceToSqr(to) > 4 ? now[i].lerp(to, 0.5) : now[i].lerp(to, 0.85);       // eases out of a coil
        }
        while (trail.size() > at + 4) trail.remove(trail.size() - 1);
        part(head);
    }

    /**
     * Where to steer so as not to swim through itself: as near this way as it can, but round whatever of it lies ahead.
     *
     * @param left how far it still means to go; turn = how many degrees it may turn aside
     */
    public Vec3 clear(Vec3 head, Vec3 way, double left, double turn) {
        if (!ready() || coiled || room(head, way, left) >= ROOM) return way;
        Vec3 side = way.cross(Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        Vec3 best = way;
        double most = -1;
        for (int ring = 1; ring <= 2; ring++) for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4, off = Math.tan(Math.toRadians(Math.min(38, Math.max(9, turn)) * ring * 0.6));
            Vec3 w = way.add(side.scale(Math.cos(a) * off)).add(up.scale(Math.sin(a) * off)).normalize();
            double score = room(head, w, left) - 0.25 * ring;
            if (score > most) {
                most = score;
                best = w;
            }
        }
        return best;
    }

    private static final double ROOM = 2.7;

    /** How close it comes to its own body in the next few blocks this way. The first pieces behind its head do not count. */
    private double room(Vec3 head, Vec3 way, double left) {
        double least = ROOM;
        for (int i = 3; i < SEGMENTS; i++) {
            Vec3 d = now[i].subtract(head);
            double on = Math.max(0, Math.min(Math.min(7, left), d.dot(way)));
            least = Math.min(least, d.distanceTo(way.scale(on)) + on * 0.08);
        }
        return least;
    }

    /** Pushed out of its own way: no piece of it goes through another. It gives slowly and goes back slowly. */
    private final Vec3[] aside = new Vec3[SEGMENTS];

    private void part(Vec3 head) {
        for (int i = 0; i < SEGMENTS; i++) aside[i] = aside[i] == null ? Vec3.ZERO : aside[i].scale(0.9);
        for (int i = -1; i < SEGMENTS; i++) for (int j = i + 3; j < SEGMENTS; j++) {
            Vec3 a = i < 0 ? head : now[i].add(aside[i]), d = now[j].add(aside[j]).subtract(a);
            double far = d.length(), want = 2.15;
            if (far >= want) continue;
            Vec3 off = far < 0.05 ? new Vec3(0.7, 0.7, 0) : d.scale(1 / far);
            double by = Math.min(0.35, (want - far) * 0.5);
            aside[j] = aside[j].add(off.scale(by));
            if (i >= 0) aside[i] = aside[i].subtract(off.scale(by));
        }
        for (int i = 0; i < SEGMENTS; i++) {
            if (aside[i].lengthSqr() > 4) aside[i] = aside[i].normalize().scale(2);
            Vec3 l = aside[i], n = i > 0 ? aside[i - 1] : l, m = i < SEGMENTS - 1 ? aside[i + 1] : l;
            shown[i] = now[i].add(l.scale(0.5)).add(n.add(m).scale(0.25));
        }
    }

    /** Knots up on the ground round here. {@code wild} is how hard it thrashes, 0 to 1. */
    public void coil(Vec3 head, Vec3 centre, double ground, double time, double wild) {
        if (!ready()) begin(head);
        coiled = true;
        System.arraycopy(shown, 0, before, 0, SEGMENTS);
        for (int i = 0; i < SEGMENTS; i++) {
            double turn = 0.9 + i * 0.52 + Math.sin(time * 0.27 + i * 0.45) * 0.8 * wild + Math.sin(time * 0.11) * 0.7 * wild;
            double out = 1.7 + i * 0.17 + Math.sin(time * 0.41 + i * 0.75) * 1.35 * wild;
            double whip = i > SEGMENTS - 6 ? (i - SEGMENTS + 6) * 0.55 : 0;           // the tail beats the ground
            double up = 0.75 + Math.max(0, Math.sin(time * 0.6 - i * 0.62)) * (1.7 + whip) * wild;
            Vec3 goal = new Vec3(centre.x + Math.cos(turn) * out, ground + up, centre.z + Math.sin(turn) * out);
            Vec3 to = now[i].lerp(goal, 0.3);
            Vec3 lead = i == 0 ? head : now[i - 1];                                    // never lets go of the piece in front
            Vec3 gap = to.subtract(lead);
            double far = gap.length();
            if (far > SPACING * 1.15) to = lead.add(gap.scale(SPACING * 1.15 / far));
            now[i] = to;
        }
        part(head);
    }

    /** The way a segment points: toward the one in front. */
    public Vec3 heading(int i, Vec3 head, float partial) {
        Vec3 front = i == 0 ? head : at(i - 1, partial), back = i == SEGMENTS - 1 ? at(i, partial) : at(i + 1, partial);
        Vec3 d = front.subtract(back);
        return d.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : d.normalize();
    }
}
