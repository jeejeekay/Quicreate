package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Anything a boss throws. What it looks like and how it flies is its {@link Kind}; who threw it and what happens when it
 * lands is told to it when it is thrown. It hangs in the air for its first ticks if asked to, so it can be seen coming.
 */
public class Shot extends Entity {
    /** How it turns in the air: points the way it goes, tumbles end over end, spins about its own length, stays upright, or spins flat like a top. */
    public enum Turn { POINT, TUMBLE, DRILL, UPRIGHT, SPIN }

    public enum Kind {
        CANNONBALL("cannonball", 0.7F, 0.05, 0.99, Turn.TUMBLE, 0x9FA1A6, SoundEvents.ANVIL_LAND),
        ANCHOR("anchor", 1.0F, 0.045, 0.99, Turn.TUMBLE, 0x9FA1A6, SoundEvents.ANVIL_LAND),
        HARPOON("harpoon", 0.5F, 0.01, 1, Turn.POINT, 0xC3C4C4, SoundEvents.TRIDENT_HIT_GROUND),
        CLAW("claw", 0.9F, 0.0, 0.98, Turn.TUMBLE, 0xD9572E, SoundEvents.TURTLE_EGG_CRACK),
        FROTH("froth", 0.9F, 0.03, 0.99, Turn.UPRIGHT, 0xDDF6FF, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP),
        REEF("reef", 1.6F, 0.05, 0.995, Turn.TUMBLE, 0x8E987C, SoundEvents.DEEPSLATE_BREAK),
        MOTE("mote", 0.5F, 0.0, 0.99, Turn.UPRIGHT, 0xDDE4FF, SoundEvents.AMETHYST_BLOCK_CHIME),
        CLOD("earth", 1.2F, 0.05, 0.995, Turn.TUMBLE, 0x8A6A50, SoundEvents.ROOTED_DIRT_BREAK),
        ACID("acid", 0.6F, 0.05, 0.99, Turn.TUMBLE, 0x9CFF3A, SoundEvents.SLIME_SQUISH),
        /** A little moon. It is meant to be sent back. */
        MOON("moonorb", 1.1F, 0.0, 1, Turn.TUMBLE, 0xDDEBFF, SoundEvents.AMETHYST_CLUSTER_BREAK),
        /** A crescent of light, five blocks across: flat over the floor, or on edge. */
        SLICE("slice", 0.7F, 0.0, 1, Turn.POINT, 0xCFE2FF, SoundEvents.AMETHYST_BLOCK_HIT),
        CRYSTAL("crystal", 0.6F, 0.05, 0.99, Turn.TUMBLE, 0xB08CFF, SoundEvents.AMETHYST_CLUSTER_BREAK),
        /** Two crescents of light back to back, spinning flat over the ground. */
        GLAIVE("glaive", 1.0F, 0.0, 1, Turn.SPIN, 0xBFF6FF, SoundEvents.AMETHYST_BLOCK_HIT),
        /** Off the belly of the ray. It sticks where it falls. */
        STAR("star", 0.7F, 0.05, 1, Turn.SPIN, 0xEAF2FF, SoundEvents.AMETHYST_BLOCK_HIT),
        FILING("filing", 0.6F, 0.0, 1, Turn.POINT, 0xB9C4D8, SoundEvents.CHAIN_HIT),
        /** Something that swims out of the dark, mostly mouth, with smoke for a tail. */
        GLOOM("", 0.8F, 0.0, 1, Turn.POINT, 0x9C1108, SoundEvents.SOUL_ESCAPE),
        /** What the Dredge fires out of its mouth. Nothing stops it but the first thing in its way. */
        COMET("", 1.3F, 0.0, 1, Turn.POINT, 0xFF5A14, SoundEvents.GENERIC_EXPLODE),
        /** A signal light. Nothing but fire and the smoke behind it. */
        FLARE("", 0.6F, 0.045, 0.995, Turn.POINT, 0xFF4A2A, SoundEvents.FIREWORK_ROCKET_BLAST);

        public final String piece;
        public final float size;
        final double gravity, drag;
        public final Turn turn;
        public final int colour;
        final SoundEvent land;

        Kind(String piece, float size, double gravity, double drag, Turn turn, int colour, SoundEvent land) {
            this.piece = piece;
            this.size = size;
            this.gravity = gravity;
            this.drag = drag;
            this.turn = turn;
            this.colour = colour;
            this.land = land;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT);
    /** What a lump of the ground is a lump of: the number of a block. */
    private static final EntityDataAccessor<Integer> STUFF = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BIG = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.FLOAT);
    @Nullable
    private LivingEntity owner, prey;
    private Vec3 way = Vec3.ZERO;
    private double homes, curves, hugs = -1;
    private float damage;
    private int life = 120, bounces;
    private boolean pierces, struck;
    @Nullable
    private BiConsumer<Shot, LivingEntity> landed;
    private final Set<Entity> hit = new HashSet<>();
    /** It was aimed at somebody where they really are, on their tower: then it has to get there. */
    private boolean truly;
    /** For drawing: the way it points. */
    public Vec3 aim = new Vec3(0, 0, 1), aimO = aim;

    public Shot(EntityType<? extends Shot> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static Shot fire(LivingEntity owner, Kind kind, Vec3 from, Vec3 way, float damage) {
        Shot s = new Shot(Bosses.SHOT.get(), owner.level());
        s.owner = owner;
        s.truly = owner instanceof LairBoss b && b.aimsUp();
        s.entityData.set(KIND, kind.ordinal());
        s.way = way;
        s.damage = damage;
        if (kind == Kind.CLOD) s.entityData.set(STUFF, net.minecraft.world.level.block.Block.getId(under(owner)));
        s.setPos(from.x, from.y - kind.size / 2, from.z);
        s.setDeltaMovement(way);
        Enters.soon(s);
        return s;
    }

    /** The ground this one stands on. */
    private static net.minecraft.world.level.block.state.BlockState under(LivingEntity who) {
        net.minecraft.core.BlockPos.MutableBlockPos p = net.minecraft.core.BlockPos.containing(who.getX(), who.getY() + 0.3, who.getZ()).mutable();
        for (int i = 0; i < 5; i++, p.move(0, -1, 0)) {
            net.minecraft.world.level.block.state.BlockState s = who.level().getBlockState(p);
            if (s.isCollisionShapeFullBlock(who.level(), p) && !s.hasBlockEntity()) return s;
        }
        return net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState();
    }

    private net.minecraft.world.level.block.state.BlockState stuff() {
        return net.minecraft.world.level.block.Block.stateById(entityData.get(STUFF));
    }

    /** How to throw something with this much gravity so that it comes down there. */
    public static Vec3 lob(Vec3 from, Vec3 to, double speed, double gravity) {
        Vec3 d = to.subtract(from);
        double t = Math.max(8, d.horizontalDistance() / speed);
        return new Vec3(d.x / t, d.y / t + gravity * t / 2, d.z / t);
    }

    public static Vec3 lob(Kind kind, Vec3 from, Vec3 to, double speed) {
        return lob(from, to, speed, kind.gravity);
    }

    /** A lump of froth, lobbed there: where it bursts the floor turns to blue ice for a while, and whoever stood there is wet through. */
    public static void froth(LairBoss owner, Vec3 from, Vec3 to, double speed, double wide) {
        Vec3 way = lob(Kind.FROTH, from, to, speed);
        Field.warn(owner, to, wide * 0.7, (int) Math.max(8, to.subtract(from).horizontalDistance() / speed) + 2);
        fire(owner, Kind.FROTH, from, way, 4).lands((s, on) -> {
            owner.spreads(to, wide, net.minecraft.world.level.block.Blocks.BLUE_ICE.defaultBlockState(), 170);
            Harm.burst(owner.level(), net.minecraft.core.particles.ParticleTypes.SPLASH, to.add(0, 0.3, 0), 50, wide * 0.4, 0.3);
            Harm.burst(owner.level(), net.minecraft.core.particles.ParticleTypes.BUBBLE_POP, to.add(0, 0.3, 0), 24, wide * 0.4, 0.1);
            Harm.burst(owner.level(), net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, to.add(0, 0.3, 0), 20, wide * 0.4, 0.05);
        });
    }

    /** Hangs where it is for so long before it flies. */
    /** On the players' side: who is making this moon. */
    @Nullable
    private IGoByJake.quicreate.boss.moon.Cratershear maker;

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (maker == null || !maker.cradles() || tickCount >= entityData.get(WAIT)) super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
    }

    public Shot waits(int ticks) {
        entityData.set(WAIT, ticks);
        return this;
    }

    /** Bends toward this one, by so many degrees a tick. */
    public Shot homes(@Nullable LivingEntity at, double degrees) {
        prey = at;
        homes = Math.toRadians(degrees);
        return this;
    }

    /** Goes round in a circle: so far round every tick, in radians. */
    public Shot curves(double by) {
        curves = by;
        return this;
    }

    /** For a lump of the ground: of this. */
    public Shot of(net.minecraft.world.level.block.state.BlockState what) {
        entityData.set(STUFF, net.minecraft.world.level.block.Block.getId(what));
        return this;
    }

    /** Nothing pulls at it. */
    public Shot free() {
        entityData.set(STUFF, 2);
        return this;
    }

    /** Keeps this high over the ground, uphill and down. */
    public Shot hugs(double high) {
        hugs = high;
        return this;
    }

    /** For a slice: on edge. */
    public Shot upright() {
        entityData.set(STUFF, 1);
        return this;
    }

    public Shot lives(int ticks) {
        life = ticks;
        return this;
    }

    public Shot bounces(int times) {
        bounces = times;
        return this;
    }

    public Shot pierces() {
        pierces = true;
        return this;
    }

    public Shot big(float times) {
        entityData.set(BIG, times);
        return this;
    }

    /** What happens where it ends: with whoever it hit, or nobody. */
    public Shot lands(BiConsumer<Shot, LivingEntity> what) {
        landed = what;
        return this;
    }

    /** Aims it afresh, for whoever has knocked it back. */
    public void turned(LivingEntity by, Vec3 to) {
        owner = by;
        prey = null;
        way = to;
        hit.clear();
        life = 80;
        entityData.set(WAIT, 0);
        tickCount = 1;
    }

    /** Bends it another way, for one that steers it itself. */
    public void steer(Vec3 to) {
        way = to;
    }

    @Nullable
    public LivingEntity owner() {
        return owner;
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public float big() {
        return entityData.get(BIG);
    }

    public Vec3 middle() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    public ParticleOptions trail() {
        return kind() == Kind.CLOD ? new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, stuff()) : IGoByJake.quicreate.boss.entity.Mote.dart(kind().colour);
    }

    @Override
    public void tick() {
        super.tick();
        Kind k = kind();
        aimO = aim;
        Vec3 v = getDeltaMovement();
        if (v.lengthSqr() > 1.0E-4) aim = aim.lerp(v.normalize(), 0.6).normalize();
        if (level().isClientSide) {
            int wait = entityData.get(WAIT);
            if (k == Kind.MOON && tickCount < wait) {               // where its maker is seen to hold it, however late that is
                if (tickCount < 3 || maker == null || maker.isRemoved()) for (IGoByJake.quicreate.boss.moon.Cratershear c : level().getEntitiesOfClass(IGoByJake.quicreate.boss.moon.Cratershear.class, getBoundingBox().inflate(24))) maker = c;
                if (maker != null && maker.cradles()) {
                    Vec3 at = maker.cradle();
                    setPos(at.x, at.y - getBbHeight() / 2, at.z);
                }
            }
            if (tickCount < wait && k != Kind.CLOD) {                                // it is being made: light runs together from all round
                Vec3 m = middle();
                for (int i = 0; i < 2; i++) {
                    Vec3 o = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(0.9 + getBbWidth());
                    level().addParticle(new Mote(k.colour, 1.5F, 8), true, m.x + o.x, m.y + o.y, m.z + o.z, -o.x * 0.16, -o.y * 0.16, -o.z * 0.16);
                }
            } else if (k == Kind.GLOOM) {                          // smoke, and nothing but smoke: a round head, two coals in it, and a tail that writhes
                Vec3 m = middle(), l = aim.cross(new Vec3(0, 1, 0));
                l = l.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : l.normalize();
                Vec3 u = l.cross(aim).normalize();
                for (int i = 0; i < 9; i++) level().addParticle(new Mote(i % 4 == 0 ? 0x2A0608 : 0x0A0608, 3.4F - i % 3 * 0.6F, 5), true, m.x + random.nextGaussian() * 0.2, m.y + random.nextGaussian() * 0.2, m.z + random.nextGaussian() * 0.2, v.x * 0.7, v.y * 0.7, v.z * 0.7);
                for (int i = 1; i < 9; i++) {
                    double wag = 0.5 * Math.sin(tickCount * 0.55 - i * 0.7) * Math.min(1, i / 3.0);
                    Vec3 p = m.subtract(aim.scale(0.3 * i)).add(l.scale(wag)).add(u.scale(0.3 * wag));
                    level().addParticle(new Mote(i % 3 == 0 ? 0x5A0E08 : 0x0A0608, 3.2F - i * 0.28F, 7), true, p.x, p.y, p.z, v.x * 0.4, v.y * 0.4, v.z * 0.4);
                }
                for (int i = -1; i <= 1; i += 2) {
                    Vec3 p = m.add(aim.scale(0.42)).add(l.scale(i * 0.24)).add(u.scale(0.12)).add(v);
                    level().addParticle(new Mote(0xFF2A14, 2.2F, 2), true, p.x, p.y, p.z, v.x, v.y, v.z);
                }
                if (tickCount % 2 == 0) level().addParticle(new Mote(0xE81C0C, 2.2F, 16), true, m.x - aim.x * 2, m.y - aim.y * 2, m.z - aim.z * 2, 0, 0.02, 0);
            } else if (k == Kind.COMET) {
                Vec3 m = middle();
                for (int i = 0; i < 9; i++) level().addParticle(new Mote(i % 3 == 0 ? 0xFFE0A0 : i % 3 == 1 ? 0xFF8A2A : 0xC81E10, 4.4F - i * 0.3F, 7 + i), true, m.x - v.x * i / 9 + random.nextGaussian() * 0.2, m.y - v.y * i / 9 + random.nextGaussian() * 0.2, m.z - v.z * i / 9 + random.nextGaussian() * 0.2, 0, 0.01, 0);
                level().addParticle(new Mote(0x3A3540, 2.8F, 26), true, m.x - v.x, m.y - v.y, m.z - v.z, 0, 0.02, 0);
            } else if (k == Kind.FLARE) {
                Vec3 m = middle();
                for (int i = 0; i < 3; i++) level().addParticle(new Mote(i == 0 ? 0xFFF0C0 : 0xFF5A2A, 4F - i, 5), true, m.x - v.x * i * 0.3, m.y - v.y * i * 0.3, m.z - v.z * i * 0.3, 0, 0, 0);
                level().addParticle(new Mote(0xFF8A4A, 1.8F, 20), true, m.x - v.x, m.y - v.y, m.z - v.z, 0, 0.01, 0);
            } else if (k == Kind.CLOD) {                           // it comes to pieces as it flies
                Vec3 m = middle();
                level().addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, stuff()), true, m.x + (random.nextDouble() - 0.5) * getBbWidth(), m.y, m.z + (random.nextDouble() - 0.5) * getBbWidth(), 0, 0, 0);
            } else if (k == Kind.MOON) {
                Vec3 m = middle();
                for (int i = 0; i < 3; i++) level().addParticle(new Mote(Chakram.rainbow(tickCount - i / 3.0), 2.8F * big(), 14, Mote.EXACT), true, m.x - v.x * i / 3, m.y - v.y * i / 3, m.z - v.z * i / 3, 0, 0, 0);
            } else if (k == Kind.CRYSTAL) level().addParticle(new Mote(tickCount % 2 == 0 ? 0xE6D2FF : 0xB07CFF, 1.7F, 9, Mote.EXACT), true, getX(), getY() + getBbHeight() / 2, getZ(), 0, 0, 0);
            else if (tickCount % 2 == 0) level().addParticle(trail(), getX(), getY() + getBbHeight() / 2, getZ(), -v.x * 0.1, -v.y * 0.1 + 0.01, -v.z * 0.1);
            return;
        }
        try (var raised = IGoByJake.quicreate.boss.core.Sunk.raise(owner, truly)) {
            meets(k, raised);
        }
    }

    private void meets(Kind k, IGoByJake.quicreate.boss.core.Sunk raised) {
        if (owner == null || owner.isRemoved() || owner instanceof LairBoss b && b.asleep() || tickCount > life + entityData.get(WAIT)) {
            end(null);
            return;
        }
        if (tickCount < entityData.get(WAIT)) {
            setDeltaMovement(way);                                 // so that it is seen pointing
            return;
        }
        if (homes > 0 && prey != null && prey.isAlive()) {
            Vec3 to = prey.getBoundingBox().getCenter().subtract(middle()).normalize(), now = way.normalize();
            double off = Math.acos(Mth.clamp(now.dot(to), -1, 1));
            if (off > 1.0E-3) way = now.lerp(to, Math.min(1, homes / off)).normalize().scale(way.length());
        }
        if (curves != 0) way = way.yRot((float) curves);
        way = way.scale(k.drag).add(0, k == Kind.STAR && entityData.get(STUFF) == 2 ? 0 : -k.gravity, 0);
        Vec3 from = middle(), to = from.add(way);
        if (hugs >= 0) to = new Vec3(to.x, Mth.lerp(0.6, to.y, LairBoss.ground(level(), to.x, to.z, to.y - hugs) + hugs), to.z);
        BlockHitResult wall = hugs >= 0 ? BlockHitResult.miss(to, net.minecraft.core.Direction.UP, blockPosition()) : level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        for (LivingEntity e : Harm.foes(owner, level(), getBoundingBox().expandTowards(way).inflate(k == Kind.SLICE ? 3 : k == Kind.GLAIVE ? 1.4 : 0.3))) {
            if (k == Kind.GLAIVE ? hit.contains(e) || !mows(e, from) : k == Kind.STAR ? true : k == Kind.MOON ? hit.contains(e) || e.getBoundingBox().inflate(0.12).clip(from, to).isEmpty() && !e.getBoundingBox().inflate(0.12).contains(from) : k == Kind.SLICE ? hit.contains(e) || !cuts(e, from) : hit.contains(e) || e.getBoundingBox().inflate(0.15 + getBbWidth() / 2).clip(from, to).isEmpty() && !e.getBoundingBox().intersects(getBoundingBox())) continue;
            hit.add(e);
            if (damage > 0) Harm.hurt(owner, e, damage, (k == Kind.MOON ? way.normalize().scale(0.8) : way).multiply(0.7, 0, 0.7).add(0, 0.25, 0));   // the moon shoves no harder for being fast
            if (!pierces) {
                end(e);
                return;
            }
        }
        if (owner instanceof net.minecraft.world.entity.player.Player && k != Kind.STAR) for (LairBoss b : level().getEntitiesOfClass(LairBoss.class, getBoundingBox().inflate(8))) if (hit.add(b) && b.touches(getBoundingBox())) {
            b.hurt(damageSources().indirectMagic(this, owner), damage);
            end(b);
            return;
        }
        setPos(to.x, to.y - getBbHeight() / 2, to.z);
        setDeltaMovement(way);
        if (wall.getType() == HitResult.Type.MISS) return;
        LivingEntity up = raised.whose(wall.getBlockPos());        // the foot of their tower: they feel that up there
        if (up != null && k != Kind.STAR && hit.add(up)) {
            if (damage > 0) Harm.hurt(owner, up, damage, way.multiply(0.7, 0, 0.7).add(0, 0.25, 0));
            end(up);
            return;
        }
        if (bounces-- <= 0) {
            end(null);
            return;
        }
        Vec3 n = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
        way = way.subtract(n.scale(1.75 * way.dot(n)));
        setPos(position().add(n.scale(0.1)));
        hit.clear();
        playSound(k.land, 0.9F, 0.8F);
    }

    /** Does this slice go through that one in this tick? It is wide and thin: over a flat one one can jump, past an upright one one can step. */
    private boolean cuts(LivingEntity e, Vec3 from) {
        Vec3 d = e.position().subtract(from), w = way.multiply(1, 0, 1).normalize();
        boolean edge = entityData.get(STUFF) == 1;
        double on = d.x * w.x + d.z * w.z, off = Math.abs(d.x * w.z - d.z * w.x), wide = 2.7 * big(), half = e.getBbWidth() / 2;
        if (on < -0.5 - half || on > way.length() + 0.4 + half || off > (edge ? 0.35 : wide) + half) return false;
        return edge ? d.y < wide && d.y + e.getBbHeight() > -wide : d.y < 0.35 && d.y + e.getBbHeight() > -0.35;
    }

    /** The same for one that spins flat: over it one can jump. */
    private boolean mows(LivingEntity e, Vec3 from) {
        return e.position().subtract(from).horizontalDistance() < 1.2 + e.getBbWidth() / 2 && e.getY() < from.y + 0.2 && e.getY() + e.getBbHeight() > from.y - 0.6;
    }

    /** It is over, here. */
    public void end(@Nullable LivingEntity on) {
        if (struck) return;
        struck = true;
        if (kind() == Kind.MOON) Harm.burst(level(), new Mote(0, 4.5F, 18, Mote.BLOOM), middle(), 1, 0, 0);
        else if (kind() == Kind.CRYSTAL) Harm.burst(level(), new Mote(0xC89CFF, 1, 9, Mote.BLOOM), middle(), 1, 0, 0);
        else Harm.burst(level(), trail(), middle(), 10, 0.3, 0.25);
        playSound(kind().land, 1.2F, 0.7F + random.nextFloat() * 0.3F);
        if (landed != null && owner != null && !owner.isRemoved()) landed.accept(this, on);
        discard();
    }

    public void draw(float partial, float age, Pieces.Sink out) {
        Kind k = kind();
        Vec3 at = getPosition(partial).add(0, getBbHeight() / 2, 0), f = aimO.lerp(aim, partial).normalize(), up = Pieces.square(f, new Vec3(0, 1, 0));
        if (k.piece.isEmpty()) return;
        int wait = entityData.get(WAIT);
        double p = Mth.clamp(age / (k == Kind.CLOD ? 9 : Math.max(5, wait)), 0, 1), grow = (wait > 6 ? p * p * (3 - 2 * p) * (1 + 0.12 * Math.sin(age * 0.9) * (1 - p)) : p) * big();
        if (k == Kind.ACID && age < wait && way.y < 0) {           // a drop, before it lets go
            Vec3 down = new Vec3(0, -1, 0);
            out.piece(k.piece, at.add(0, 0.25 * (1 - p), 0), down, new Vec3(1, 0, 0), grow * (1 - 0.3 * p), grow * (0.6 + 1.1 * p), 1);
            return;
        }
        if (k.turn == Turn.TUMBLE) {
            Vec3 l = up.cross(f);
            double a = age * 0.45;
            Vec3 g = f.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            up = g.cross(l).normalize();
            f = g;
        } else if (k.turn == Turn.DRILL) up = up.scale(Math.cos(age * 0.6)).add(up.cross(f).scale(Math.sin(age * 0.6)));
        else if (k.turn == Turn.UPRIGHT) {
            f = new Vec3(Math.cos(age * 0.08), 0, Math.sin(age * 0.08));
            up = new Vec3(0.15 * Math.sin(age * 0.2), 1, 0).normalize();
            f = Pieces.square(up, f);
        }
        else if (k.turn == Turn.SPIN) {
            f = new Vec3(Math.cos(age * 0.9), 0, Math.sin(age * 0.9));
            up = new Vec3(0, 1, 0);
        }
        if (k == Kind.SLICE) {
            if (entityData.get(STUFF) == 1) up = up.cross(f).normalize();
            out.piece(k.piece, at, f, up, grow, grow, 1);
            return;
        }
        if (k == Kind.CLOD) {                                      // three blocks of it grown together
            String n = "#" + entityData.get(STUFF);
            Vec3 l = up.cross(f).normalize();
            out.piece(n, at, f, up, grow, grow, 0);
            out.piece(n, at.add(f.scale(0.42 * grow)).add(l.scale(0.3 * grow)).add(up.scale(0.2 * grow)), f.add(l.scale(0.5)).normalize(), Pieces.square(f.add(l.scale(0.5)).normalize(), up), grow * 0.62, grow * 0.62, 0);
            out.piece(n, at.subtract(f.scale(0.38 * grow)).subtract(l.scale(0.3 * grow)).add(up.scale(-0.22 * grow)), l.add(f.scale(0.3)).normalize(), Pieces.square(l.add(f.scale(0.3)).normalize(), up), grow * 0.66, grow * 0.66, 0);
            return;
        }
        out.piece(k.piece, at, f, up, grow, grow, 1);
    }

    /** Most of what is thrown can be knocked out of the air. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !(source.getEntity() instanceof LivingEntity by) || by == owner) return false;
        if (owner instanceof LairBoss b && b.returned(this, by)) return true;
        if (kind() == Kind.MOON && !(owner instanceof LairBoss)) return false;              // on its way back already
        if (kind() == Kind.COMET || kind() == Kind.STAR || kind() == Kind.SLICE || kind() == Kind.GLAIVE || kind().size > 0.95F && amount < 6) return false;
        end(null);
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public float getPickRadius() {
        return kind() == Kind.MOON ? 1.1F : 0.4F;                 // it is meant to be struck: near enough is good enough
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = kind().size * big();
        return EntityDimensions.scalable(s, s);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key) || BIG.equals(key)) refreshDimensions();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(WAIT, 0);
        entityData.define(STUFF, 0);
        entityData.define(BIG, 1F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
