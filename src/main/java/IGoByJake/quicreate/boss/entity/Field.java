package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A place where something is happening: a ring running outward along the ground (jump it), a mark that says where
 * something is about to land, a pool that burns. The mark is the same red cross for
 * everybody (client/Warning), on whatever surface it lies; all the rest are particles.
 */
public class Field extends Entity {
    public static final int RING = 0, MARK = 1, POOL = 2, HEAP = 3, RIPPLE = 4, LANE = 5, FAN = 6, WAVE = 7;
    /** What a ring or a pool is made of besides its light: the ground it runs over, spray, flames. */
    public static final int GROUND = 0, SPRAY = 1, FIRE = 2, LIGHT = 3;
    /** Of a warning: what comes here beats a shield aside. It is edged with gold instead of pale red. */
    public static final int BREAKS = 4;
    private static final EntityDataAccessor<Integer> STUFF = SynchedEntityData.defineId(Field.class, EntityDataSerializers.INT);
    /** Which way the surface looks that a mark lies on. */
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(Field.class, EntityDataSerializers.INT);
    /** A wave: which way it runs, and y where along that way the middle of the room is. A lane: where it ends, from where it begins (x, z), and y ticks of its life for whatever runs along it. A fan: x = which way (radians), y = how far to either side. */
    private static final EntityDataAccessor<org.joml.Vector3f> SHAPE = SynchedEntityData.defineId(Field.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Field.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Field.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(Field.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(Field.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(Field.class, EntityDataSerializers.FLOAT);
    @Nullable
    private LivingEntity owner;
    @Nullable
    private Entity follows;
    private float damage;
    private Vec3 drift = Vec3.ZERO;
    @Nullable
    private Consumer<LivingEntity> touch;
    @Nullable
    private Runnable end;
    private int every = 10;
    private final Set<Entity> hit = new HashSet<>();

    public Field(EntityType<? extends Field> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    private static Field make(LivingEntity owner, int kind, Vec3 at, double radius, double height, int life, int colour) {
        Field f = new Field(Bosses.FIELD.get(), owner.level());
        f.owner = owner;
        f.entityData.set(KIND, kind);
        f.entityData.set(LIFE, life);
        f.entityData.set(COLOUR, colour);
        f.entityData.set(RADIUS, (float) radius);
        f.entityData.set(HEIGHT, (float) height);
        f.setPos(at);
        Enters.soon(f);
        return f;
    }

    /** Runs out to this radius in so many ticks. Whoever is off the ground when it passes is spared. */
    public static Field ring(LivingEntity owner, Vec3 at, double radius, int ticks, int colour, float damage) {
        Field f = make(owner, RING, at, radius, 1.1, ticks, colour);
        f.damage = damage;
        return f;
    }

    /** The same, and the ground itself is the wave: every block of it is lifted as it passes. Made of {@link #SPRAY}, it is the crest of a wave of water. */
    public static Field ripple(LivingEntity owner, Vec3 at, double radius, int ticks, int colour, float damage) {
        Field f = make(owner, RIPPLE, at, radius, 1.1, ticks, colour);
        f.damage = damage;
        return f;
    }

    /**
     * A wall of water right across a round floor, on its way in this direction. It rises where it is put and sinks away at the end of its time.
     * Move it by hand; the blow comes from whoever does.
     */
    public static Field wave(LivingEntity owner, Vec3 at, Vec3 way, Vec3 middle, double radius, double high, int ticks) {
        Field f = make(owner, WAVE, at, radius, high, ticks, 0);
        f.entityData.set(SHAPE, new org.joml.Vector3f((float) way.x, (float) middle.dot(way), (float) way.z));
        return f;
    }

    /** Fills up in so many ticks; then whoever is still in it is hurt, and what comes comes. */
    public static Field mark(LivingEntity owner, Vec3 at, double radius, int ticks, int colour, float damage) {
        Field f = make(owner, MARK, at, radius, 2.5, ticks, colour);
        f.damage = damage;
        return f;
    }

    public static Field pool(LivingEntity owner, Vec3 at, double radius, int ticks, int colour, float damage) {
        Field f = make(owner, POOL, at, radius, 0.8, ticks, colour);
        f.damage = damage;
        return f;
    }

    /** Earth heaped up by something that goes along under it: it hurts nobody. Move it by hand. */
    public static Field heap(LivingEntity owner, Vec3 at, double radius, int ticks) {
        return make(owner, HEAP, at, radius, 1, ticks, 0);
    }

    /** Shows and does nothing else: the blow comes from whoever put it there. */
    public static Field warn(LivingEntity owner, Vec3 at, double radius, int ticks) {
        return mark(owner, at, radius, ticks, 0, 0);
    }

    /** A strip along the floor that says: something comes down here. It fills from one end in so many ticks; then whatever it is runs along it, at this speed, and it is gone behind it. */
    public static Field lane(LivingEntity owner, Vec3 from, Vec3 to, double wide, int ticks, double speed) {
        Vec3 d = to.subtract(from);
        int runs = (int) Math.min(60, Math.ceil(d.horizontalDistance() / Math.max(0.1, speed)));
        Field f = make(owner, LANE, from, wide / 2, 1, ticks + runs, 0);
        f.entityData.set(SHAPE, new org.joml.Vector3f((float) d.x, runs, (float) d.z));
        return f;
    }

    /** A slice of the floor in front of something that is about to sweep: this way, so far to either side (degrees). */
    public static Field fan(LivingEntity owner, Vec3 at, Vec3 way, double half, double radius, int ticks) {
        Field f = make(owner, FAN, at, radius, 1, ticks, 0);
        f.entityData.set(SHAPE, new org.joml.Vector3f((float) Math.atan2(way.z, way.x), (float) Math.toRadians(half), 0));
        return f;
    }

    /** Which way the sweep goes, seen from above: 1 = clockwise, to the right of whoever makes it; -1 = the other way. */
    public Field turns(int way) {
        org.joml.Vector3f s = shape();
        entityData.set(SHAPE, new org.joml.Vector3f(s.x, s.y, Integer.signum(way)));
        return this;
    }

    public org.joml.Vector3f shape() {
        return entityData.get(SHAPE);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    /** Lies on a wall or a ceiling that looks this way. */
    public Field onto(Direction side) {
        entityData.set(SIDE, side.ordinal());
        return this;
    }

    public Direction side() {
        return Direction.values()[Mth.clamp(entityData.get(SIDE), 0, 5)];
    }

    public Field of(int stuff) {
        entityData.set(STUFF, stuff);
        return this;
    }

    /** What comes here beats a shield aside: gold teeth, and the sound of something being sharpened. */
    public Field breaks() {
        level().playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.GRINDSTONE_USE, net.minecraft.sounds.SoundSource.HOSTILE, 2F, 1.7F);
        return of(BREAKS);
    }

    public boolean breaking() {
        return entityData.get(STUFF) == BREAKS;
    }

    public boolean by(Entity who) {
        return owner == who;
    }

    public Field follows(Entity who) {
        follows = who;
        return this;
    }

    public boolean on(Entity who) {
        return follows == who;
    }

    public Field drifts(Vec3 a) {
        drift = a;
        return this;
    }

    /** What it does to whoever is in it, on top of the damage. Every so many ticks. */
    public Field touches(int every, Consumer<LivingEntity> what) {
        this.every = every;
        touch = what;
        return this;
    }

    public Field ends(Runnable what) {
        end = what;
        return this;
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public int colour() {
        return entityData.get(COLOUR);
    }

    public float reach() {
        return entityData.get(RADIUS);
    }

    public float height() {
        return entityData.get(HEIGHT);
    }

    /** 0 to 1 over its life. */
    public float done(float partial) {
        return Mth.clamp((tickCount + partial) / entityData.get(LIFE), 0, 1);
    }

    public void over() {
        entityData.set(LIFE, Math.max(1, tickCount));
    }

    private void on(LivingEntity e, Vec3 push) {
        if (damage > 0) Harm.hurt(owner, e, damage, push);
        if (touch != null) touch.accept(e);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            show();
            return;
        }
        try (var raised = IGoByJake.quicreate.boss.core.Sunk.raise(owner)) {
            meets();
        }
    }

    private void meets() {
        if (owner == null || owner.isRemoved() || owner instanceof LairBoss b && b.asleep()) {
            discard();
            return;
        }
        if (follows != null && !follows.isRemoved()) setPos(follows.getX(), kind() == MARK ? LairBoss.ground(level(), follows.getX(), follows.getZ(), follows.getY()) : follows.getY(), follows.getZ());
        else if (drift.lengthSqr() > 0) setPos(position().add(drift));
        float r = reach(), h = height();
        boolean last = tickCount >= entityData.get(LIFE);
        int kind = kind();
        boolean ring = kind == RING || kind == RIPPLE;
        double now = ring ? r * done(0) : r;
        if (kind == MARK && side() != Direction.UP) {              // on a wall or overhead: whoever is up against it
            Vec3 n = Vec3.atLowerCornerOf(side().getNormal());
            if (last && (damage > 0 || touch != null)) for (LivingEntity e : Harm.foes(owner, level(), AABB.ofSize(position(), r * 2 + 1, r * 2 + 1, r * 2 + 1))) if (e.getBoundingBox().getCenter().distanceTo(position()) < r + 0.8) on(e, n.scale(0.5).add(0, 0.2, 0));
        } else if (kind < LANE && kind != HEAP && (kind != MARK || last)) for (LivingEntity e : Harm.foes(owner, level(), new AABB(getX() - now - 1, getY() - (ring ? 3.4 : 1), getZ() - now - 1, getX() + now + 1, getY() + (ring ? 3.4 : h), getZ() + now + 1))) {
            Vec3 d = e.position().subtract(position()).multiply(1, 0, 1);
            double far = d.length();
            Vec3 away = far < 0.01 ? Vec3.ZERO : d.scale(1 / far);
            if (ring) {
                if (Math.abs(far - now) < 0.75 + r / entityData.get(LIFE) && Math.abs(e.getY() - getY()) < 3.4 && e.onGround() && hit.add(e)) on(e, away.scale(0.6).add(0, 0.4, 0));
            } else if (far < now + e.getBbWidth() / 2 && (kind == MARK || tickCount % every == 0)) on(e, kind == MARK ? away.scale(0.5).add(0, 0.5, 0) : away.scale(0.1));
        }
        if (last) {
            if (end != null) end.run();
            discard();
        }
    }

    // ------------------------------------------------------------------ seen

    private void puff(ParticleOptions what, double x, double y, double z, double vx, double vy, double vz) {
        level().addParticle(what, true, x, y, z, vx, vy, vz);
    }

    private ParticleOptions ground(double x, double z) {
        BlockState s = level().getBlockState(BlockPos.containing(x, getY() - 0.3, z));
        return s.isAir() || !s.getFluidState().isEmpty() ? null : new BlockParticleOption(ParticleTypes.BLOCK, s);
    }

    /** Client: throws up this tick's particles. */
    private void show() {
        int kind = kind(), c = colour(), stuff = entityData.get(STUFF);
        float r = reach(), h = height();
        double y = getY() + 0.12;
        if (kind == HEAP) {
            for (int i = 0; i < 2; i++) {
                double a = random.nextDouble() * Math.PI * 2, x = getX() + Math.cos(a) * r, z = getZ() + Math.sin(a) * r;
                ParticleOptions dirt = ground(x, z);
                if (dirt != null) puff(dirt, x, y + 0.3, z, Math.cos(a) * 0.12, 0.25, Math.sin(a) * 0.12);
            }
        } else if (kind == RING || kind == RIPPLE) {
            double now = r * done(0);
            int n = (int) Math.max(8, Math.PI * 2 * now * (kind == RIPPLE ? 0.7 : 1.5));
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * (i + random.nextDouble()) / n, x = getX() + Math.cos(a) * now, z = getZ() + Math.sin(a) * now, out = r / entityData.get(LIFE) * 0.5;
                puff(new Mote(c, 1.7F, 7), x, y + random.nextDouble() * 0.25, z, Math.cos(a) * out, 0.05 + random.nextDouble() * 0.06, Math.sin(a) * out);
                if (stuff == SPRAY) puff(ParticleTypes.SPLASH, x, y + 0.5, z, Math.cos(a) * out, 0.2 + random.nextDouble() * 0.2, Math.sin(a) * out);
                else if (stuff == FIRE && i % 2 == 0) puff(new Mote(0xFFA02A, 2F, 12), x, y, z, Math.cos(a) * out * 0.5, 0.06, Math.sin(a) * out * 0.5);
                else if (stuff == GROUND && i % 2 == 0) {
                    ParticleOptions dirt = ground(x, z);
                    if (dirt != null) puff(dirt, x, y, z, Math.cos(a) * 0.1, 0.3, Math.sin(a) * 0.1);
                }
            }
        } else if (kind == WAVE) {
            Vec3 w = new Vec3(shape().x, 0, shape().z), l = new Vec3(w.z, 0, -w.x);
            double half = half(position(), w);
            for (int i = 0; i < half; i++) {
                Vec3 p = position().add(l.scale((random.nextDouble() * 2 - 1) * half)).add(w.scale(0.5));
                puff(new Mote(0xF4FDFF, 2.6F, 9, Mote.CRUMB), p.x, p.y + h, p.z, w.x * 0.2, 0.1 + random.nextDouble() * 0.12, w.z * 0.2);
                if (i % 2 == 0) puff(ParticleTypes.SPLASH, p.x, p.y + 0.2, p.z, w.x * 0.3, 0.2, w.z * 0.3);
            }
        } else if (kind == POOL) {
            boolean ends = done(0) > 0.92;
            int n = (int) Math.min(16, 1 + r * r * 0.9);
            for (int i = 0; i < n && !ends; i++) {
                double a = random.nextDouble() * Math.PI * 2, d = i % 3 == 0 ? r : r * Math.sqrt(random.nextDouble()), x = getX() + Math.cos(a) * d, z = getZ() + Math.sin(a) * d;
                puff(new Mote(c, i % 3 == 0 ? 1.5F : 2.1F, 16), x, y - 0.04, z, 0, 0.006 + random.nextDouble() * 0.012, 0);
                if (stuff == FIRE && i % 3 == 0) puff(new Mote(0xFFA02A, 1.8F, 14), x, y, z, 0, 0.02 + random.nextDouble() * 0.03, 0);
                if (stuff == SPRAY && i % 3 == 0) puff(ParticleTypes.SPLASH, x, y, z, 0, 0.1, 0);
            }
        }
    }

    /** How far it reaches to either side of here, on a round floor. */
    private double half(Vec3 at, Vec3 way) {
        double off = at.dot(way) - shape().y;
        return Math.sqrt(Math.max(0, reach() * reach() - off * off));
    }

    /** The crest of a wave stands on whatever is under it, solid from every side; this much of it above the ground. How high it is as it was made. */
    private static final double CREST = 0.85;

    private void crest(double x, double z, Vec3 way, double full, double high, IGoByJake.quicreate.boss.body.Pieces.Sink out) {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int y = Mth.floor(getY() - 0.4), low = y - 2; y >= low; y--) {
            if (level().getBlockState(p.set(Mth.floor(x), y, Mth.floor(z))).getCollisionShape(level(), p).isEmpty()) continue;
            out.piece("swell", new Vec3(x, y + 1 - full + high, z), way, new Vec3(0, 1, 0), full / CREST, full / CREST, 0);
            return;
        }                                                          // nothing there but the sea: it has gone over the edge
    }

    /** A heap and a ripple are the blocks of the floor, lifted. */
    public void draw(float partial, float age, IGoByJake.quicreate.boss.body.Pieces.Sink out) {
        Vec3 at = getPosition(partial);
        double r = reach();
        if (kind() == HEAP) {
            double up = Math.min(1, Math.min(age / 5, (1 - done(partial)) * 8));
            IGoByJake.quicreate.boss.body.Pieces.lifts(at, 0, r * 1.7, d -> 0.85 * up * Math.exp(-d * d / (r * r * 0.9)), out);
        } else if (kind() == WAVE) {
            Vec3 w = new Vec3(shape().x, 0, shape().z), l = new Vec3(w.z, 0, -w.x);
            double half = half(at, w), full = height(), up = Mth.clamp(Math.min(age / 8, (life() - age) / 3), 0, 1), wide = 1.18 * full / CREST;
            int n = (int) Math.ceil(half / wide);
            for (int i = -n; i <= n; i++) {
                double off = i * wide, high = full * up * (0.93 + 0.07 * Math.sin(i * 1.3 + age * 0.4));
                if (Math.abs(off) > half) continue;
                Vec3 p = at.add(l.scale(off)).add(w.scale(0.1 * Math.sin(i * 0.9 + age * 0.3)));
                crest(p.x, p.z, w, full, high, out);
            }
        } else if (kind() == RIPPLE && entityData.get(STUFF) == SPRAY) {
            double now = Math.max(0.6, r * done(partial)), full = 0.78, up = Mth.clamp(Math.min(age / 3, (life() - age) / 6), 0, 1);
            int n = (int) Math.max(6, Math.ceil(Math.PI * 2 * now / (1.16 * full / CREST)));
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                Vec3 w = new Vec3(Math.cos(a), 0, Math.sin(a));
                crest(at.x + w.x * now, at.z + w.z * now, w, full, full * up * (0.92 + 0.08 * Math.sin(i * 1.7 + age * 0.35)), out);
            }
        } else if (kind() == RIPPLE) {
            double now = r * done(partial), high = 0.75 * Math.min(1, 2.2 * (1 - done(partial)) + 0.25);
            IGoByJake.quicreate.boss.body.Pieces.lifts(at, Math.max(0, now - 1.5), now + 1.5, d -> high * Math.pow(Math.max(0, Math.cos((d - now) / 1.5 * Math.PI / 2)), 1.5), (x, z) -> LairBoss.ground(level(), x, z, at.y + 1.6), out);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = new AABB(position(), position()).inflate(reach() + 1, height() + 1, reach() + 1);
        return kind() == LANE ? box.expandTowards(shape().x, 0, shape().z) : box;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(LIFE, 20);
        entityData.define(COLOUR, 0xFFFFFF);
        entityData.define(RADIUS, 1F);
        entityData.define(HEIGHT, 1F);
        entityData.define(STUFF, GROUND);
        entityData.define(SHAPE, new org.joml.Vector3f());
        entityData.define(SIDE, Direction.UP.ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
