package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.LairBoss;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** The small fry of these fights: each boss's own young, guests and hangers-on. They come with it and go with it. */
public class Critter extends Monster {
    public enum Kind {
        CRABLET("crablet", 0.7F, 0.5F, 8, 3, 0.30, 6, 0xD9572E, SoundEvents.TURTLE_EGG_CRACK),
        NEWT("newt", 0.8F, 0.5F, 8, 4, 0.37, 4, 0x9CFF3A, SoundEvents.SLIME_SQUISH_SMALL);

        public final String piece;
        final float wide, high;
        final double health, bite, speed;
        final int limbs;
        final int colour;
        final SoundEvent cry;

        Kind(String piece, float wide, float high, double health, double bite, double speed, int limbs, int colour, SoundEvent cry) {
            this.piece = piece;
            this.wide = wide;
            this.high = high;
            this.health = health;
            this.bite = bite;
            this.speed = speed;
            this.limbs = limbs;
            this.colour = colour;
            this.cry = cry;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Critter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOSS = SynchedEntityData.defineId(Critter.class, EntityDataSerializers.INT);
    @Nullable
    private LairBoss boss;
    /** Ticks until this one bursts; 0 = not about to. */
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(Critter.class, EntityDataSerializers.INT);
    private boolean tumbles;
    /** How long one that has been beaten bounces about before it goes off. */
    private static final int BOUNCES = 28;
    private int wait = 20, life = Integer.MAX_VALUE;
    /** Where it plays about while its boss sleeps; null: it is one of those that belong to a fight. */
    @Nullable
    private Vec3 home;

    public Critter(EntityType<? extends Critter> type, Level level) {
        super(type, level);
        noCulling = true;
        xpReward = 1;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 40);
    }

    public static Critter spawn(LairBoss boss, Kind kind, Vec3 at, Vec3 way) {
        Critter c = Bosses.CRITTER.get().create(boss.level());
        c.boss = boss;
        c.entityData.set(BOSS, boss.getId());
        c.kind(kind);
        c.moveTo(at.x, at.y, at.z, way.lengthSqr() < 0.01 ? boss.getRandom().nextFloat() * 360 : (float) Gait.yawOf(way), 0);
        c.setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(c, way));
        c.setTarget(boss.nearest());
        Enters.soon(c);
        return c;
    }

    public void kind(Kind k) {
        entityData.set(KIND, k.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(k.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(k.bite);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(k.speed);
        setHealth((float) k.health);
    }

    public Critter lives(int ticks) {
        life = ticks;
        return this;
    }

    /** One that is about while the boss is asleep, round this place, and does not go off after people farther than a stone's throw. */
    public Critter roams(Vec3 round) {
        home = round;
        setTarget(null);
        return this;
    }

    public boolean roams() {
        return home != null;
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public boolean of(LairBoss b, Kind k) {
        return boss == b && kind() == k && isAlive();
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    protected float getJumpPower() {
        return (float) IGoByJake.quicreate.boss.core.Toss.up(super.getJumpPower(), Pack.gravity(this));
    }

    @Override
    protected net.minecraft.network.chat.Component getTypeName() {
        return kind() == Kind.CRABLET ? net.minecraft.network.chat.Component.translatable("entity.quicreate.boss_critter.crab") : super.getTypeName();
    }

    @Override
    public net.minecraft.world.entity.MobType getMobType() {
        return kind() == Kind.CRABLET ? net.minecraft.world.entity.MobType.ARTHROPOD : super.getMobType();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (boss == null && entityData.get(BOSS) >= 0 || boss != null && (boss.isRemoved() || boss.asleep() && home == null || boss.dying()) || tickCount > life) {
            Harm.burst(level(), IGoByJake.quicreate.boss.entity.Mote.dart(kind().colour), position().add(0, 0.4, 0), 8, 0.3, 0.1);
            discard();
            return;
        }
        if (entityData.get(FUSE) > 0) {
            int left = entityData.get(FUSE) - 1;
            entityData.set(FUSE, left);
            getNavigation().stop();
            if (tumbles && onGround() && left > 3) setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(this, getDeltaMovement().multiply(1.5, 0, 1.5).add(0, 0.34, 0)));      // and off it bounces
            if (left % 4 == 0) playSound(SoundEvents.SLIME_SQUISH_SMALL, 1.4F, 1.9F - left * 0.03F);
            if (left > 0) return;
            if (boss != null) boss.bursts(this);
            discard();
            return;
        }
        LivingEntity e = home != null ? strolls() : boss instanceof IGoByJake.quicreate.boss.core.Quarry q ? q.mark() : boss != null ? boss.nearest() : level().getNearestPlayer(this, 24);
        setTarget(e);
        if (e == null || isNoAi()) return;
        if (wait > 0) wait--;
        Vec3 to = e.getBoundingBox().getCenter();
        Vec3 d = to.subtract(position().add(0, getBbHeight() / 2, 0));
        if (tickCount % 5 == getId() % 5) getNavigation().moveTo(to.x, e.getY(), to.z, 1);
        getLookControl().setLookAt(e, 30, 30);
        boolean near = getBoundingBox().inflate(0.35).intersects(e.getBoundingBox());
        if (kind() == Kind.NEWT && wait <= 0 && onGround() && !near && distanceToSqr(e) < 3.4 * 3.4) {              // the last bit of it in a hop, mouth first
            setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(this, d.multiply(1, 0, 1).normalize().scale(0.42).add(0, 0.26, 0)));
            bites();
            wait = 5;
            return;
        }
        if (wait > 0 || !near) return;
        if (kind() == Kind.NEWT) bites();
        wait = 22;
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        playSound(kind().cry, 1, 1.4F);
        if (boss != null) boss.strike(e, (float) kind().bite, d.multiply(1, 0, 1).normalize().scale(0.3).add(0, 0.15, 0));
        else doHurtTarget(e);
    }

    /** Somebody close to its place, or nobody: then it runs about there. */
    @Nullable
    private LivingEntity strolls() {
        var p = level().getNearestPlayer(home.x, home.y, home.z, 18, q -> q instanceof LivingEntity l && l.isAlive() && !q.isSpectator() && !(q instanceof net.minecraft.world.entity.player.Player one && one.isCreative()));
        if (p != null && p.distanceToSqr(this) < 14 * 14) return p;
        if (tickCount % 50 == getId() % 50) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble() * 6;
            getNavigation().moveTo(home.x + Math.cos(a) * r, home.y, home.z + Math.sin(a) * r, 0.7);
        }
        return null;
    }

    /** Which way it last went, and for how many ticks yet it sees to it that its body points there. */
    private float heading;
    private int turning;

    /**
     * Its body goes round to the way it really runs or hops, and all the way round, also when it has stopped again meanwhile. Left to itself it
     * points where its legs last wanted to go, and looks at you out of the corner of its eye.
     */
    @Override
    protected float tickHeadTurn(float to, float run) {
        double x = getX() - xo, z = getZ() - zo;
        if (x * x + z * z > 0.0012 && entityData.get(FUSE) <= 0) {
            heading = (float) (net.minecraft.util.Mth.atan2(z, x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
            turning = 10;
        }
        if (turning <= 0) return super.tickHeadTurn(to, run);
        turning--;
        yBodyRot = net.minecraft.util.Mth.approachDegrees(yBodyRot, heading, 32);
        yHeadRot = net.minecraft.util.Mth.rotateIfNecessary(yHeadRot, yBodyRot, 60);
        return run;
    }

    /** Until when its mouth is open. */
    private int gape;

    private void bites() {
        level().broadcastEntityEvent(this, (byte) 71);
    }

    @Override
    public void handleEntityEvent(byte what) {
        if (what == 71) gape = tickCount + 9;
        else super.handleEntityEvent(what);
    }

    private void lights(int ticks) {
        if (entityData.get(FUSE) > 0) return;
        entityData.set(FUSE, ticks);
        playSound(SoundEvents.CREEPER_PRIMED, 1, 1.6F);
    }

    public void draw(float partial, float age, Pieces.Sink out) {
        Kind k = kind();
        Vec3 at = getPosition(partial), f = Gait.forward(Mth.rotLerp(partial, yBodyRotO, yBodyRot)), up = new Vec3(0, 1, 0), l = new Vec3(f.z, 0, -f.x);
        float walk = walkAnimation.position(partial), much = Math.min(1, walkAnimation.speed(partial) * 1.4F);
        double bob = 0.05 * Math.abs(Math.sin(walk * 1.1)) * much, die = deathTime > 0 ? Math.min(1, (deathTime + partial) / 9) : 0;
        up = up.add(l.scale(0.12 * Math.sin(walk * 1.1) * much)).normalize();
        f = Pieces.square(up, f);
        if (k == Kind.NEWT && entityData.get(FUSE) > 0) {           // beaten: tail over head, and it ends up on its back
            double q = Mth.clamp((BOUNCES - entityData.get(FUSE) + partial) / (BOUNCES - 6.0), 0, 1), turn = -Math.PI * 5 * (1 - (1 - q) * (1 - q)), wriggle = q < 1 ? 0 : 0.2 * Math.sin(age * 1.6);
            Vec3 f2 = f.scale(Math.cos(turn)).subtract(up.scale(Math.sin(turn))), up2 = up.scale(Math.cos(turn)).add(f.scale(Math.sin(turn))).add(l.scale(wriggle)).normalize();
            at = at.add(0, 0.25, 0).subtract(up2.scale(0.25));
            f = f2;
            up = Pieces.square(f, up2);
        }
        if (die > 0) {                                             // over it goes, on its back, legs and all
            double turn = Math.PI * die * die * (3 - 2 * die), middle = k == Kind.CRABLET ? 0.28 : 0.2;
            Vec3 side = up.cross(f);
            up = up.scale(Math.cos(turn)).add(side.scale(Math.sin(turn))).normalize();
            at = at.add(0, middle + 0.3 * Math.sin(Math.PI * die), 0).subtract(up.scale(middle));
        }
        l = up.cross(f);                                           // from here on all of it goes by how the body lies
        Vec3 b = at.add(0, bob, 0);
        String look = k.piece;
        int fuse = entityData.get(FUSE);
        double big = fuse > 0 ? 1 + 0.6 * Math.max(0, 1 - fuse / 18.0) + 0.12 * Math.sin(age * 1.8) : 1;
        out.piece(look, b, f, up, big, fuse > 0 ? 1 / Math.sqrt(big) + 0.1 : 1, fuse > 0 ? 2 : 1);
        if (k == Kind.NEWT) {                                      // a head too large for it, a tail that is never still
            double open = Mth.clamp((gape - tickCount - partial) / 5.0, 0, 1), sway = 0.35 * Math.sin(walk * 1.1) * much + 0.06 * Math.sin(age * 0.13 + getId()), lift = 0.1 + 0.3 * open;
            Vec3 w = f.add(l.scale(-sway * 0.5)).add(up.scale(lift)).normalize(), at2 = b.add(f.scale(0.24)).add(up.scale(0.24)), u2 = Pieces.square(w, up);
            out.piece("newt_head", at2, w, u2, Math.sqrt(big), Math.sqrt(big), fuse > 0 ? 2 : 1);
            Vec3 jw = w.scale(Math.cos(open * 0.9 + 0.06)).subtract(u2.scale(Math.sin(open * 0.9 + 0.06)));
            out.piece("newt_jaw", at2.subtract(u2.scale(0.05)), jw, Pieces.square(jw, u2), Math.sqrt(big), Math.sqrt(big), 1);
            Vec3 from = b.subtract(f.scale(0.3)).add(up.scale(0.2));
            for (int i = 0; i < 3; i++) {
                double a = (i + 1) * 0.42 * Math.sin(walk * 1.1 - i * 0.9) * much + 0.16 * (i + 1) * Math.sin(age * 0.12 - i * 0.8 + getId());
                Vec3 t = f.scale(-Math.cos(a)).add(l.scale(Math.sin(a))).add(up.scale(-0.08 + 0.1 * i)).normalize();
                out.piece("newt_tail", from, t, Pieces.square(t, up), 1 - 0.24 * i, 1, 1);
                from = from.add(t.scale(0.27));
            }
        }
        for (int i = 0; i < k.limbs; i++) {
            int s = i % 2 == 0 ? 1 : -1, row = i / 2, rows = k.limbs / 2;
            boolean crab = k == Kind.CRABLET;
            double z = rows == 1 ? 0 : (row / (rows - 1.0) - 0.5) * getBbWidth() * (crab ? 0.5 : 1.1), a = 0.8 * Math.sin(walk * 1.1 + (s + 1) * 1.57 + row * 2.2) * much + (crab ? z * 2.6 : 0);      // a crab's all come out of its shell and spread from there
            Vec3 hip = b.add(l.scale(s * getBbWidth() * (crab ? 0.42 : 0.26))).add(f.scale(z)).add(up.scale(k == Kind.NEWT ? 0.2 : crab ? 0.25 : getBbHeight() * 0.42));
            Vec3 way = crab || k == Kind.NEWT ? l.scale(s).add(f.scale(a)).add(up.scale(-0.7 - 0.9 * die + (die > 0 ? 0.25 * Math.sin(age * 1.9 + i * 2.1) : 0))).normalize() : up.scale(-1).add(f.scale(a)).normalize();
            out.piece(look + "_limb", hip, way, Pieces.square(way, f), 1, 1, 1);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof PhasedBoss) return false;
        if (kind() == Kind.NEWT && boss != null && !level().isClientSide && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (tumbles) return false;
            if (amount > 0) {                                      // whatever hits it, off it goes, and there it goes off
                tumbles = true;
                Vec3 from = source.getSourcePosition(), d = from == null ? Vec3.ZERO : position().subtract(from).multiply(1, 0, 1);
                if (source.getEntity() instanceof LivingEntity l && l.getLookAngle().horizontalDistance() > 0.2) d = l.getLookAngle().multiply(1, 0, 1);
                setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(this, d.normalize().scale(1.05).add(0, 0.5, 0)));
                hasImpulse = true;
                setHealth(1);
                entityData.set(FUSE, 0);
                setYRot((float) Gait.yawOf(d));                      // it goes the way it is looking, upside down by the end
                yBodyRot = yHeadRot = getYRot();
                lights(BOUNCES);
                boss.lost(this);
                return true;
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (boss != null && !level().isClientSide) boss.lost(this);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind().cry;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind().cry;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return boss == null;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(kind().wide, kind().high);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) refreshDimensions();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(KIND, 0);
        entityData.define(BOSS, -1);
        entityData.define(FUSE, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", entityData.get(KIND));
        tag.putBoolean("Fighting", boss != null);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind(Kind.values()[Mth.clamp(tag.getInt("Kind"), 0, Kind.values().length - 1)]);
        if (tag.getBoolean("Fighting")) life = 1;                      // its fight is over; so is it
    }
}
