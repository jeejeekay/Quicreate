package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** A thing of its own that a boss has standing in the room, struck till it breaks. Its boss is told ({@link LairBoss#broken}). */
public class Prop extends Entity {
    public enum Kind {
        /** Light runs from one crystal to the next. A blow or two breaks it. */
        PRISM("prism", 1.0F, 1.9F, 5, 0xC79BF7, SoundEvents.AMETHYST_BLOCK_HIT, SoundEvents.AMETHYST_CLUSTER_BREAK);

        public final String piece;
        final float wide, high, tough;
        public final int colour;
        final SoundEvent touched, broken;

        Kind(String piece, float wide, float high, float tough, int colour, SoundEvent touched, SoundEvent broken) {
            this.piece = piece;
            this.wide = wide;
            this.high = high;
            this.tough = tough;
            this.colour = colour;
            this.touched = touched;
            this.broken = broken;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WORN = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURN = SynchedEntityData.defineId(Prop.class, EntityDataSerializers.FLOAT);
    @Nullable
    private LairBoss boss;
    private int shook;
    private float turn, turnO;
    private boolean hangs;

    public Prop(EntityType<? extends Prop> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    public static Prop put(LairBoss boss, Kind kind, Vec3 at, double yaw) {
        Prop p = new Prop(Bosses.PROP.get(), boss.level());
        p.boss = boss;
        p.entityData.set(KIND, kind.ordinal());
        p.entityData.set(TURN, (float) yaw);
        p.setPos(at);
        Enters.soon(p);
        return p;
    }

    /** Stays in the air where it is put. */
    public Prop floats() {
        hangs = true;
        return this;
    }

    public float yaw() {
        return entityData.get(TURN);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public boolean of(LairBoss b, Kind k) {
        return boss == b && kind() == k && isAlive();
    }

    public Vec3 middle() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (shook > 0) shook--;
        turnO = turn;
        turn += Mth.wrapDegrees(yaw() - turn) * 0.35F;
        if (level().isClientSide) return;
        if (boss == null || boss.isRemoved() || boss.asleep()) {
            discard();
            return;
        }
        if (!hangs && tickCount % 4 == 0) {
            double floor = LairBoss.ground(level(), getX(), getZ(), getY());
            if (floor < getY() - 0.02) setPos(getX(), Math.max(floor, getY() - 0.8), getZ());
        }
    }

    /** Broken, by someone or by nobody. */
    public void crumble(@Nullable LivingEntity by) {
        if (isRemoved()) return;
        Harm.burst(level(), IGoByJake.quicreate.boss.entity.Mote.dart(kind().colour), middle(), 26, getBbWidth() * 0.3, 0.4);
        playSound(kind().broken, 1.6F, 0.8F);
        discard();
        if (boss != null && !boss.isRemoved()) boss.broken(this, by);
    }

    /** Wears it down; true if that broke it. */
    public boolean wear(float amount, @Nullable LivingEntity by) {
        entityData.set(WORN, entityData.get(WORN) + amount);
        shook = 8;
        level().broadcastEntityEvent(this, (byte) 60);
        playSound(kind().touched, 1.4F, 0.8F);
        Harm.burst(level(), IGoByJake.quicreate.boss.entity.Mote.dart(kind().colour), middle(), 5, getBbWidth() * 0.3, 0.2);
        if (entityData.get(WORN) < kind().tough) return false;
        crumble(by);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || source.getEntity() instanceof LairBoss) return false;
        if (boss != null && source.getEntity() instanceof LivingEntity l && boss.touched(this, l)) return true;
        wear(Math.max(1, amount), source.getEntity() instanceof LivingEntity l ? l : null);
        return true;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 60) shook = 8;
        else super.handleEntityEvent(id);
    }

    public void draw(float partial, float age, Pieces.Sink out) {
        Kind k = kind();
        double grow = Gait.ease(Math.min(1, age / 9));
        double shake = shook > 0 ? 0.12 * Math.sin(age * 2.7) * (shook - partial) / 8 : 0, worn = entityData.get(WORN) / k.tough;
        Vec3 f = Gait.forward(turnO + Mth.wrapDegrees(turn - turnO) * partial + age * 2.4), l = new Vec3(f.z, 0, -f.x), up = new Vec3(0, 1, 0).add(l.scale(shake)).add(f.scale(0.12 * worn)).normalize(), at = getPosition(partial);
        // these are modelled standing: their length is their height, so up is the way they point
        out.piece(k.piece, at, up, Pieces.square(up, f.scale(-1)), grow, grow, 0.7 + 0.3 * Math.sin(age * 0.1));
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(kind().wide, kind().high);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) refreshDimensions();
        if (TURN.equals(key) && tickCount == 0) turn = turnO = yaw();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(WORN, 0F);
        entityData.define(TURN, 0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
