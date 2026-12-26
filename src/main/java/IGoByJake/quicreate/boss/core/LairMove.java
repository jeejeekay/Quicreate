package IGoByJake.quicreate.boss.core;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A move of a {@link Quarry}, with what most of them need at hand. Making one is enough: its boss knows it from then on. */
public abstract class LairMove<B extends Quarry> extends BossMove<B> {
    private final int rest;

    /** @param rest ticks of quiet after it */
    protected LairMove(B boss, String id, int windup, int active, int recover, int rest) {
        super(boss, id, windup, active, recover);
        this.rest = rest;
        boss.known.add(this);
    }

    @Override
    public void start() {
        boss.pain = 0;
    }

    @Override
    public int rest() {
        return rest;
    }

    /** Where whoever it is after stands; straight ahead if nobody. */
    protected final Vec3 prey() {
        return boss.prey();
    }

    /** Shows where a blow of its own is about to land: the red cross grows for so many ticks. Do the hurting when they are up. */
    protected final IGoByJake.quicreate.boss.entity.Field warn(Vec3 at, double radius, int ticks) {
        return IGoByJake.quicreate.boss.entity.Field.warn(boss, boss.floor(at), radius, ticks);
    }

    /** The same for a run in a straight line: a strip along the floor, and it is off when the strip is full. */
    protected final void lane(Vec3 from, Vec3 to, double wide, int ticks, double speed) {
        Vec3 d = to.subtract(from).multiply(1, 0, 1);
        if (d.length() < 0.5) return;
        IGoByJake.quicreate.boss.entity.Field.lane(boss, boss.floor(from), boss.floor(from).add(d), wide, ticks, speed);
    }

    /** The same for a sweep: a slice of the floor, this way, so many degrees to either side. */
    protected final IGoByJake.quicreate.boss.entity.Field fan(Vec3 from, Vec3 way, double half, double reach, int ticks) {
        return IGoByJake.quicreate.boss.entity.Field.fan(boss, boss.floor(from), way, half, reach, ticks);
    }

    // ---- where it is any good

    private double least = 0, most = 99, from = 0, to = 180;

    /**
     * Where somebody has to be for this to make sense: so far off, and so far round from straight ahead (0 = in front of it, 180 =
     * behind it). {@link Quarry#may} does not pick it otherwise. It reckons with where they are going, by the time the wind-up is over.
     */
    public final LairMove<B> suits(double least, double most, double from, double to) {
        this.least = least;
        this.most = most;
        this.from = from;
        this.to = to;
        return this;
    }

    public final boolean suited() {
        if (most >= 99 && least <= 0 && to >= 180 && from <= 0) return true;
        Vec3 d = boss.ahead(Math.min(12, length(Stage.WINDUP) * 0.5)).subtract(boss.position()).multiply(1, 0, 1);
        double far = d.length(), round = far < 0.1 ? 0 : Math.toDegrees(Math.acos(Mth.clamp(d.scale(1 / far).dot(boss.forward()), -1, 1)));
        return far >= least && far <= most && round >= from && round <= to;
    }

    protected final double far() {
        return prey().subtract(boss.position()).horizontalDistance();
    }

    /** Everyone within reach of this point and this close to the way it faces (1 = dead ahead, -1 = anywhere). */
    protected final List<LivingEntity> near(Vec3 from, double reach, double cone) {
        List<LivingEntity> all = new ArrayList<>();
        for (LivingEntity e : boss.challengers()) {
            Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
            double far = d.length() - e.getBbWidth() / 2;
            if (far < reach && Math.abs(e.getY() + e.getBbHeight() / 2 - from.y) < 3.4 && (cone <= -1 || far < 0.8 || d.normalize().dot(boss.forward()) > cone)) all.add(e);
        }
        return all;
    }

    /** Everyone touching a ball round this point. */
    protected final List<LivingEntity> at(Vec3 middle, double radius) {
        AABB box = AABB.ofSize(middle, radius * 2, radius * 2, radius * 2);
        return boss.challengers().stream().filter(e -> e.getBoundingBox().intersects(box) && e.getBoundingBox().distanceToSqr(middle) < radius * radius).toList();
    }

    protected final Vec3 away(LivingEntity e, double flat, double up) {
        Vec3 d = e.position().subtract(boss.position()).multiply(1, 0, 1);
        return (d.lengthSqr() < 0.01 ? boss.forward() : d.normalize()).scale(flat).add(0, up, 0);
    }

    /** Strikes all of these; true if anyone was. */
    protected final boolean hit(List<LivingEntity> all, float damage, double flat, double up) {
        boolean any = false;
        for (LivingEntity e : all) any |= boss.strike(e, damage, away(e, flat, up));
        return any;
    }

    /** Sends everyone within reach away without hurting them; true if anyone was. */
    protected final boolean shove(double reach, double cone, double up) {
        List<LivingEntity> all = near(boss.position().add(0, 1.2, 0), reach, cone);
        for (LivingEntity e : all) boss.shove(e, up);
        return !all.isEmpty();
    }

    /** 0 to 1 over so many ticks. */
    protected static double part(int t, double of) {
        return Mth.clamp(t / of, 0, 1);
    }
}
