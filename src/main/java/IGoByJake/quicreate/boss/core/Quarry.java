package IGoByJake.quicreate.boss.core;

import IGoByJake.quicreate.boss.entity.Critter;
import IGoByJake.quicreate.boss.entity.Hue;
import IGoByJake.quicreate.boss.entity.Prop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A {@link LairBoss} with the usual rules round it, so that a new one is mostly its moves: every {@link LairMove} made as
 * a field is known to it; blows go through {@link #suffers}; it picks moves by weight; it falls, and its room is put right.
 */
public abstract class Quarry extends LairBoss {
    final List<BossMove<?>> known = new ArrayList<>();
    private final List<BossMove<?>> bag = new ArrayList<>();
    /** The colour of the light in it. */
    public final int glow;

    protected Quarry(EntityType<? extends Quarry> type, Level level, int glow) {
        super(type, level);
        this.glow = glow;
        setMaxUpStep(1.6F);
        xpReward = 400;
    }

    /** Puts one of these to sleep here. */
    public static <T extends Quarry> T lay(EntityType<T> type, ServerLevelAccessor level, BlockPos home) {
        T boss = type.create(level.getLevel());
        boss.home = home.immutable();
        Vec3 bed = ((Quarry) boss).bed();
        boss.moveTo(bed.x, bed.y, bed.z, 0, 0);
        boss.face(0);
        level.addFreshEntity(boss);
        return boss;
    }

    @Override
    protected List<BossMove<?>> createScripted() {
        return known;
    }

    // ------------------------------------------------------------------ choosing

    /** Puts a move into the bag so many times: fewer the less long ago it did it, so that it goes through all it can do. */
    protected final void may(BossMove<?> move, double times) {
        if (move.id.equals(lastMove())) return;                              // never twice running
        times *= 3 * fresh(move.id);
        if (move instanceof LairMove<?> m && !m.suited()) return;            // nobody there to do it to
        for (int i = 0; i < times; i++) bag.add(move);
    }

    /** Takes one out, and empties the bag. */
    @Nullable
    protected final BossMove<?> pick() {
        BossMove<?> m = bag.isEmpty() ? null : bag.get(random.nextInt(bag.size()));
        bag.clear();
        return m;
    }

    /** Where whoever it is after will be in so many ticks, on the floor and inside the arena. */
    public Vec3 ahead(double ticks) {
        LivingEntity e = nearest();
        return e == null ? prey() : inside(ahead(e, ticks), 0.5);
    }

    /** Where it thinks whoever it is after is. */
    public Vec3 prey() {
        LivingEntity e = nearest();
        return e == null ? position().add(forward().scale(6)) : e.position();
    }

    /** What to tell those who throw things: the one it is after, or nobody. */
    @Nullable
    public LivingEntity mark() {
        return nearest();
    }

    /** Flies there nose first, or, close by, with its eyes on this. Returns how far there is left. */
    public final double wing(Vec3 to, double speed, double turn, @Nullable Vec3 eyes) {
        double far = fly(to, speed, turn);
        Vec3 w = wind();
        if (eyes != null && (w.horizontalDistance() < 0.16 || far < 3)) turnTo(eyes, 8);
        else if (w.horizontalDistance() > 0.05) turnTo(position().add(w.scale(20)), 11);
        lookAt = eyes;
        return far;
    }

    /** Round this point in the air. */
    public final void circle(Vec3 round, double radius, double high, double speed, double turn, @Nullable Vec3 eyes) {
        Vec3 d = position().subtract(round);
        double a = Math.atan2(d.z, d.x) + (tickCount / 300 % 2 == 0 ? 0.6 : -0.6);
        wing(new Vec3(round.x + Math.cos(a) * radius, round.y + high + Math.sin(tickCount * 0.06) * 0.5, round.z + Math.sin(a) * radius), speed, turn, eyes);
    }

    /** Its own things do not stand in its way. */
    @Override
    public boolean canCollideWith(Entity e) {
        return !(e instanceof Prop) && super.canCollideWith(e);
    }

    /** The ground trembles: a ring runs out from here. */
    public final void quake(Vec3 at, double reach, float damage) {
        IGoByJake.quicreate.boss.entity.Field.ripple(this, at, reach, (int) (reach * 2.2), glow, damage);
        burst(soil(), at, 50, 0.9, 0.3);
        say(SoundEvents.GENERIC_EXPLODE, 1.6F, 0.7F);
        shake(false);
    }

    /** The floor heaves away from here, and no more than that: where something heavy lands, or keeps landing. */
    public final void ripples(Vec3 at, double reach) {
        IGoByJake.quicreate.boss.entity.Field.ripple(this, floor(at), reach, (int) (6 + reach * 2.2), glow, 0);
    }

    /** The spot on the floor under this one. */
    public final Vec3 floor(Vec3 at) {
        return new Vec3(at.x, ground(at.x, at.z, middle().y + 0.5), at.z);
    }

    /** Somewhere in the arena, this far or less from its middle. */
    public final Vec3 anywhere(double within) {
        double a = random.nextDouble() * Math.PI * 2, r = within * Math.sqrt(random.nextDouble());
        return floor(middle().add(Math.cos(a) * r, 0, Math.sin(a) * r));
    }

    // ------------------------------------------------------------------ being hurt

    /**
     * How much of a blow gets through.
     *
     * @param from where it came from; null if from nowhere
     * @return 0 or less if it does nothing
     */
    protected abstract float suffers(DamageSource source, float amount, @Nullable Vec3 from);

    /** It has been hurt this much. */
    protected void wounded(DamageSource source, float amount) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide) return false;
        if (dying()) return super.hurt(source, amount);
        if (peaceful() || source.getEntity() == this || source.getEntity() instanceof Critter) return false;
        if (asleep()) {
            if (counts(source.getEntity())) rouse();                      // a skeleton's stray arrow is no challenge
            return false;
        }
        Entity by = source.getDirectEntity();
        Vec3 from = by instanceof Projectile ? by.position() : source.getSourcePosition();
        float much = suffers(source, amount, from == null || by instanceof Projectile ? from : from.add(0, 1.2, 0));
        if (much <= 0 || !super.hurt(source, much)) return false;
        pain += much;
        wounded(source, much);
        return true;
    }

    /** A blow that did nothing. */
    protected final float glances(DamageSource source, Vec3 on) {
        turnsAside(source, on);
        return 0;
    }

    /** Was it shot or thrown, not struck by hand? Only these are ever turned aside, save by the few whose armour is the fight. */
    public static boolean shot(DamageSource source) {
        return source.getDirectEntity() != source.getEntity();
    }

    /** Did this blow meet that spot? Arrows by the line they fly, a player's weapon by where they look, anyone else by how close they are. */
    public final boolean meets(DamageSource source, Vec3 spot, double radius) {
        Entity direct = source.getDirectEntity();
        if (direct == null) return false;
        if (direct instanceof Projectile || direct != source.getEntity()) {
            Vec3 v = direct.getDeltaMovement(), at = direct.getBoundingBox().getCenter();
            return v.lengthSqr() < 0.01 ? at.distanceTo(spot) < radius + 0.4 : off(at.subtract(v), at.add(v.normalize().scale(4)), spot) < radius;
        }
        if (!(direct instanceof LivingEntity by)) return false;
        Vec3 eye = by.getEyePosition();
        double far = eye.distanceTo(spot);
        if (far > 5.5 + radius) return false;
        return by instanceof Player ? off(eye, eye.add(by.getViewVector(1).scale(far + 1)), spot) < radius : far < 3.6 + radius;
    }

    /** How far this point is from the line between two others. */
    public static double off(Vec3 a, Vec3 b, Vec3 p) {
        Vec3 d = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(d) / Math.max(1.0E-6, d.lengthSqr()), 0, 1);
        return a.add(d.scale(t)).distanceTo(p);
    }

    // ------------------------------------------------------------------ its things

    public final ParticleOptions light() {
        return new Hue(glow);
    }

    /** Darts of its own light in a ring. */
    public final void flare(Vec3 at, int count, double speed, double lift) {
        darts(light(), at, count, speed, lift);
    }

    public final List<Prop> props(Prop.Kind kind) {
        return level().getEntitiesOfClass(Prop.class, room(), p -> p.of(this, kind));
    }

    public final List<Critter> critters(Critter.Kind kind) {
        return level().getEntitiesOfClass(Critter.class, room(), c -> c.of(this, kind));
    }

    protected AABB room() {
        return AABB.ofSize(middle(), arena() * 2 + 24, 90, arena() * 2 + 24);
    }

    // ------------------------------------------------------------------ the end

    protected abstract BossMove<?> dies();

    @Override
    protected void beaten() {
        startMove(dies());
    }

    /** For the last tick of its last move: everything of its own goes, the room is as it was, and it leaves what it leaves. */
    public void end() {
        clear();
        mess.restore(level());
        finish();
    }

    /** Takes away whatever it has put about the place. */
    protected void clear() {
        for (Entity e : level().getEntitiesOfClass(Entity.class, room(), e -> e instanceof Prop || e instanceof Critter || e instanceof IGoByJake.quicreate.boss.entity.Shot || e instanceof IGoByJake.quicreate.boss.entity.Field || e instanceof IGoByJake.quicreate.boss.entity.Ray)) e.discard();
    }

    /** Everything it has under way ends with it: marks for blows that will not come now, light that still burns, whatever is in the air. For when it is struck down in the middle of something. */
    protected void drops() {
        for (Entity e : level().getEntitiesOfClass(Entity.class, room(), e -> e instanceof IGoByJake.quicreate.boss.entity.Field f && f.by(this) || e instanceof IGoByJake.quicreate.boss.entity.Ray r && r.by(this) || e instanceof IGoByJake.quicreate.boss.entity.Shot s && s.owner() == this)) e.discard();
    }

    @Override
    protected void settle() {
        clear();
        super.settle();
    }
}
