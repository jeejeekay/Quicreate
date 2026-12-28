package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.Bosses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * One rat of the hide, shaken off. Dazed at first; then it hunts with the others, circling and taking turns to dart in;
 * and when it has had enough it runs back and climbs onto its old place. Killed, its echo goes to a hoard.
 * One keeps watch up on the Moon by the hole that leads to him: it noses about there until somebody comes, squeals, and dives.
 */
public class SculkRat extends Monster {
    public static final int DAZED = 0, CIRCLING = 1, DARTING = 2, RETURNING = 3, PANIC = 4, MOUNTING = 5, WATCHING = 6, STARTLED = 7, DIVING = 8;
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SculkRat.class, EntityDataSerializers.INT);
    /** How long it stays off before it makes for the King again. */
    private static final int STAYS_OFF = 300;
    @Nullable
    private RatKing boss;
    private int seat = -1, since, off;
    private double angle;

    public SculkRat(EntityType<? extends SculkRat> type, Level level) {
        super(type, level);
        xpReward = 4;
        setMaxUpStep(1.1F);
        angle = random.nextDouble() * Math.PI * 2;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 48);
    }

    void belongs(RatKing boss, int seat) {
        this.boss = boss;
        this.seat = seat;
        setPersistenceRequired();
    }

    public int seat() {
        return seat;
    }

    public boolean isOf(RatKing b) {
        return boss == b;
    }

    public int state() {
        return entityData.get(STATE);
    }

    void state(int s) {
        entityData.set(STATE, s);
        since = 0;
    }

    /** The fight is over; everyone goes home. */
    void atPeace() {
        setTarget(null);
        state(RETURNING);
    }

    /** A leap of so much, in the Overworld's numbers. They live on the Moon: there it would carry them clean over whoever they are after. */
    private void hops(Vec3 way) {
        setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(this, way));
    }

    @Override
    protected float getJumpPower() {
        return (float) IGoByJake.quicreate.boss.core.Toss.up(super.getJumpPower(), IGoByJake.quicreate.boss.entity.Pack.gravity(this));
    }

    void dart() {
        if (state() == CIRCLING) state(DARTING);
    }

    /** It has lost its head: round and round the King, as fast as it can, and it bites nobody. */
    void panics() {
        state(PANIC);
        flying = 0;
    }

    private void runs() {
        if (boss == null) {
            state(CIRCLING);
            return;
        }
        angle += (getId() % 2 == 0 ? 0.17 : 0.13) * (getId() % 5 == 0 ? -1 : 1);
        double r = 4.2 + getId() % 4 * 0.9;
        Vec3 to = boss.position().add(Math.cos(angle + 0.6) * r, 0, Math.sin(angle + 0.6) * r);
        if (tickCount % 3 == 0) getNavigation().moveTo(to.x, boss.getY(), to.z, 1.9);
        if (onGround() && random.nextInt(14) == 0) hops(getDeltaMovement().add(0, 0.3, 0));
        if (tickCount % 17 == getId() % 17) playSound(SoundEvents.SCULK_CLICKING, 1.2F, 1.8F);
    }

    /** Thrown at someone: bites the first it touches on the way, and is on its feet at once. */
    void thrown() {
        state(DAZED);
        flying = 30;
    }

    private int flying;

    void comeBack() {
        state(RETURNING);
    }

    // ------------------------------------------------------------------ the lookout

    /** The foot of the hole it dives down; from there it is this far north to the King's gate. Null: it is no lookout. */
    @Nullable
    private BlockPos hole;
    private static final int GATE = 16;
    private int stands = 30;

    /** Where it keeps watch: near the hole, at this height or thereabouts. */
    public static BlockPos post(BlockPos hole, int sky) {
        return new BlockPos(hole.getX() + 16, sky + 1, hole.getZ() + 2);
    }

    /** Puts one up there. */
    public static void lookout(ServerLevelAccessor level, BlockPos post, BlockPos hole) {
        SculkRat rat = Bosses.SCULK_RAT.get().create(level.getLevel());
        if (rat == null) return;
        rat.hole = hole.immutable();
        rat.state(WATCHING);
        rat.setPersistenceRequired();
        rat.moveTo(post.getX() + 0.5, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, post.getX(), post.getZ()), post.getZ() + 0.5, 0, 0);
        level.addFreshEntity(rat);
    }

    private double away(double x, double z) {
        return Math.hypot(x - hole.getX() - 0.5, z - hole.getZ() - 0.5);
    }

    /** Noses about round the hole, stops, digs a little, sits up and looks round. */
    private void watches() {
        Player near = tickCount % 5 == 0 ? level().getNearestPlayer(getX(), getY(), getZ(), 18, e -> !e.isSpectator()) : null;
        if (near != null && (distanceTo(near) < 7 || hasLineOfSight(near))) {
            startles(near);
            return;
        }
        if (stands > 0) {
            stands--;
            if (stands % 26 == 9) getLookControl().setLookAt(getX() + random.nextGaussian() * 6, getEyeY() + random.nextDouble() * 2, getZ() + random.nextGaussian() * 6);
            if (stands < 16 && stands % 4 == 0 && getId() % 2 == stands / 16 % 2) {
                playSound(SoundEvents.SAND_HIT, 0.5F, 1.2F);
                ((ServerLevel) level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1, getZ(), 5, 0.2, 0.05, 0.2, 0.1);
            }
            return;
        }
        if (getNavigation().isDone()) {
            double a = Math.atan2(getZ() - hole.getZ(), getX() - hole.getX()) + (random.nextDouble() - 0.5) * 1.8, r = 13 + random.nextDouble() * 6;
            int x = Mth.floor(hole.getX() + Math.cos(a) * r), z = Mth.floor(hole.getZ() + Math.sin(a) * r);
            if (getNavigation().moveTo(x + 0.5, level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5, 0.65)) stands = 0;
            if (random.nextInt(2) == 0) stands = 30 + random.nextInt(70);
        }
    }

    private void startles(LivingEntity by) {
        state(STARTLED);
        getNavigation().stop();
        getLookControl().setLookAt(by, 90, 90);
        playSound(SoundEvents.SCULK_SHRIEKER_PLACE, 2, 1.7F);
        playSound(SoundEvents.BAT_HURT, 1.4F, 0.6F);
        hops(new Vec3(0, 0.22, 0));
    }

    /** To the hole, over its edge in one leap, down, and off to the King. It leaves enough behind it to be followed. */
    private void dives() {
        double off = away(getX(), getZ());
        Vec3 in = new Vec3(hole.getX() + 0.5 - getX(), 0, hole.getZ() + 0.5 - getZ()).scale(1 / Math.max(0.1, off));
        if (since % 3 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.5, getZ(), 1, 0.1, 0.1, 0.1, 0.02);
        if (getY() > hole.getY() + 5) {
            if (onGround() && off > 8.5) {
                getNavigation().moveTo(getX() + in.x * 4, getY(), getZ() + in.z * 4, 1.7);
                if (since % 10 == 9) hops(new Vec3(in.x * 0.4, 0.3, in.z * 0.4));          // over whatever is in the way
            } else if (onGround()) {
                getNavigation().stop();
                hops(new Vec3(in.x * 0.5, 0.36, in.z * 0.5));
                playSound(SoundEvents.SCULK_CLICKING, 2, 1.8F);
            } else setDeltaMovement(getDeltaMovement().multiply(0.9, 1, 0.9).add(in.scale(Math.min(0.05, off * 0.02))));
            if (since > (onGround() && off <= 8.5 ? 160 : 600)) away();                       // on a ledge half way down: from there it knows a way of its own
            return;
        }
        if (since % 10 == 0) getNavigation().moveTo(hole.getX() + 0.5, hole.getY(), hole.getZ() - GATE - 8, 1.6);
        if (getZ() < hole.getZ() - GATE - 3 || since > 600) away();
    }

    /** It is with him. He sends it up again when all is quiet. */
    private void away() {
        for (RatKing king : level().getEntitiesOfClass(RatKing.class, new AABB(hole).inflate(70))) king.posts(hole);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SCULK_CHARGE_POP, getX(), getY() + 0.4, getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean felt = super.hurt(source, amount);
        if (felt && state() == WATCHING && isAlive()) startles(source.getEntity() instanceof LivingEntity e ? e : this);
        return felt;
    }

    @Override
    public boolean causeFallDamage(float fall, float times, DamageSource source) {
        return hole == null && super.causeFallDamage(fall, times, source);
    }

    // ------------------------------------------------------------------

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        since++;
        off++;
        if (hole != null) {
            if (state() == WATCHING) watches();
            else if (state() != STARTLED) dives();
            else if (since > 15) state(DIVING);
            return;
        }
        if (flying > 0 && boss != null) {
            flying--;
            for (LivingEntity e : boss.challengers()) if (e.getBoundingBox().inflate(0.4).intersects(getBoundingBox())) {
                boss.strike(e, 5, getDeltaMovement().multiply(0.6, 0, 0.6).add(0, 0.25, 0));
                flying = 0;
                break;
            }
            if (flying < 26 && onGround()) {
                flying = 0;
                state(DARTING);
            }
        }
        if (boss == null && seat >= 0 && tickCount % 20 == 1) {               // after a reload: finds its beast again
            List<RatKing> all = level().getEntitiesOfClass(RatKing.class, getBoundingBox().inflate(64));
            if (!all.isEmpty()) boss = all.get(0);
        }
        if (boss != null && boss.isRemoved()) boss = null;
        LivingEntity prey = boss == null ? getTarget() : boss.dying() || boss.friend() ? null : boss.nearest();       // when he falls they lose heart, and go with him
        switch (state()) {
            case DAZED -> {
                if (since > 22) state(CIRCLING);
            }
            case CIRCLING -> circle(prey);
            case DARTING -> dartAt(prey);
            case PANIC -> {                                          // it looks for itself whether he is still down: nobody has to remember to tell it
                if (boss != null && !boss.stunned()) state(RETURNING);
                else runs();
            }
            case MOUNTING -> mounts();
            default -> goBack();
        }
        if (boss != null && state() == CIRCLING && off > STAYS_OFF && boss.takesBack()) state(RETURNING);
        if (boss == null && state() == CIRCLING && since > 30 + random.nextInt(50)) state(DARTING);
    }

    /** Round the prey at a distance, each at its own bearing. */
    private void circle(@Nullable LivingEntity prey) {
        if (prey == null) return;
        angle += 0.045 * (getId() % 2 == 0 ? 1 : -1);
        double r = 5.5 + (getId() % 3);
        Vec3 to = prey.position().add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
        if (tickCount % 5 == 0) getNavigation().moveTo(to.x, to.y, to.z, 1.05);
        getLookControl().setLookAt(prey, 30, 30);
        if (since > 90 + getId() % 7 * 14) state(DARTING);
    }

    /** Straight in with a leap at the end, one bite, and out again. */
    private void dartAt(@Nullable LivingEntity prey) {
        if (prey == null || since > 60) {
            state(CIRCLING);
            return;
        }
        getLookControl().setLookAt(prey, 40, 40);
        double far = distanceTo(prey);
        if (tickCount % 3 == 0) getNavigation().moveTo(prey, 1.5);
        if (far < 4 && far > 1.8 && onGround()) {
            Vec3 d = prey.position().subtract(position()).multiply(1, 0, 1).normalize();
            hops(new Vec3(d.x * 0.5, 0.32, d.z * 0.5));
        }
        if (far < 1.7) {
            doHurtTarget(prey);
            state(CIRCLING);
            Vec3 d = position().subtract(prey.position()).multiply(1, 0, 1).normalize();
            hops(new Vec3(d.x * 0.45, 0.25, d.z * 0.45));
        }
    }

    private void goBack() {
        if (boss == null) {
            state(CIRCLING);
            return;
        }
        if (boss.dying()) return;
        Vec3 to = boss.seatAt(seat);
        if (tickCount % 4 == 0) getNavigation().moveTo(to.x, boss.getY(), to.z, 1.55);
        double far = position().subtract(to).horizontalDistance();
        if (boss.takesBack() && (far < 6 && since > 4 + getId() % 9 || since > 50)) {       // from anywhere, if he will not keep still
            from = position();
            state(MOUNTING);
            playSound(SoundEvents.SCULK_CLICKING, 1.4F, 1.6F);
        }
    }

    private Vec3 from = Vec3.ZERO;
    private static final int LEAPS = 11;

    /** One long jump that ends on its own place on his back, wherever he takes that meanwhile. */
    private void mounts() {
        if (boss == null || !boss.takesBack()) {
            state(boss == null ? CIRCLING : PANIC);
            return;
        }
        double p = Math.min(1, since / (double) LEAPS);
        Vec3 to = boss.seatAt(seat), at = from.lerp(to, p).add(0, Math.sin(Math.PI * p) * (1.2 + from.distanceTo(to) * 0.16), 0);
        getNavigation().stop();
        setPos(at.x, at.y, at.z);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        if (p >= 1) boss.take(this);
    }

    /** Which way it last went, and for how many ticks yet it sees to it that its body points there. */
    private float heading;
    private int turning;

    /**
     * Its body goes round to the way it really runs, leaps or slides, and all the way round, also when it has stopped again meanwhile. Left to
     * itself it points where its legs last wanted to go, and in a leap or a bend that is not where it is going.
     */
    @Override
    protected float tickHeadTurn(float to, float run) {
        double x = getX() - xo, z = getZ() - zo;
        boolean back = state() == CIRCLING && !onGround() && since < 20;       // off whoever it has bitten, with its eyes on them
        if (x * x + z * z > 0.0012 && !back && state() != STARTLED) {
            heading = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90;
            turning = 10;
        }
        if (turning <= 0) return super.tickHeadTurn(to, run);
        turning--;
        yBodyRot = Mth.approachDegrees(yBodyRot, heading, 32);
        yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, 70);
        return run;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && (state() == RETURNING || state() == MOUNTING || random.nextInt(6) == 0) && state() < WATCHING) level().addParticle(ParticleTypes.SCULK_CHARGE_POP, getRandomX(0.4), getY() + 0.6, getRandomZ(0.4), 0, 0.02, 0);
        if (level().isClientSide && state() == DAZED && tickCount % 6 == 0) level().addParticle(ParticleTypes.CRIT, getX(), getY() + 1.1, getZ(), Mth.sin(tickCount) * 0.1, 0.02, Mth.cos(tickCount) * 0.1);
    }

    @Override
    public boolean canAttack(LivingEntity e) {
        return !(e instanceof RatKing) && !(e instanceof SculkRat) && super.canAttack(e);
    }

    @Override
    protected void pushEntities() {
    }


    @Override
    public boolean isAlliedTo(Entity e) {
        return e instanceof RatKing || e instanceof SculkRat || super.isAlliedTo(e);
    }


    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SCULK_CLICKING;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SCULK_SENSOR_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SCULK_SHRIEKER_BREAK;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, DAZED);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Seat", seat);
        if (hole != null) tag.put("Hole", NbtUtils.writeBlockPos(hole));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        seat = tag.contains("Seat") ? tag.getInt("Seat") : -1;
        if (!tag.contains("Hole")) return;
        hole = NbtUtils.readBlockPos(tag.getCompound("Hole"));
        state(getY() > hole.getY() + 14 ? WATCHING : DIVING);
    }
}
