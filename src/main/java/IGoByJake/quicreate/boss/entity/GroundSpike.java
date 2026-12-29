package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Something sharp breaking out of the ground, leaning the way it was sent, and sinking again. */
public class GroundSpike extends Entity {
    /** What it is made of: a spur of sculk, a rib. */
    public static final int SCULK = 0, RIB = 1;
    private static final EntityDataAccessor<Integer> WAIT = SynchedEntityData.defineId(GroundSpike.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(GroundSpike.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GroundSpike.class, EntityDataSerializers.INT);
    private static final int STAYS = 14, SINKS = 8;
    @Nullable
    private LivingEntity owner;
    private Vec3 way = Vec3.ZERO;

    public GroundSpike(EntityType<? extends GroundSpike> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static void raise(LivingEntity owner, int kind, Vec3 at, Vec3 way, int wait, float size) {
        GroundSpike s = new GroundSpike(Bosses.GROUND_SPIKE.get(), owner.level());
        s.owner = owner;
        s.way = way;
        s.entityData.set(WAIT, owner instanceof LairBoss ? Math.max(14, wait) : wait);           // nothing of a boss's comes up without having been seen
        s.entityData.set(SIZE, size);
        s.entityData.set(KIND, kind);
        s.moveTo(at.x, LairBoss.ground(owner.level(), at.x, at.z, owner.getY()), at.z, (float) Gait.yawOf(way), 0);
        Enters.soon(s);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    /** How far along the warning is that shows before it breaks through: 0 to 1. */
    public float warns(float partial) {
        return Math.min(1, (tickCount + partial) / Math.max(1, entityData.get(WAIT)));
    }

    /** How far out of the ground, 0 to 1 and a little over as it breaks through. */
    public float out(float partial) {
        float t = tickCount + partial - entityData.get(WAIT);
        if (t < 0) return 0;
        if (t < 3) return 1.15F * Mth.sin(t / 3 * Mth.HALF_PI);
        return t < STAYS ? 1 : Math.max(0, 1 - (t - STAYS) / SINKS);
    }

    @Override
    public void tick() {
        super.tick();
        int t = tickCount - entityData.get(WAIT);
        if (level().isClientSide) {
            if (t < 1 && t > -12) for (int i = 0; i < 2; i++) level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(blockPosition().below())), getRandomX(0.6), getY() + 0.05, getRandomZ(0.6), 0, 0.18, 0);
            return;
        }
        if (t == 1) {
            if (level() instanceof ServerLevel l && kind() == SCULK) l.sendParticles(IGoByJake.quicreate.boss.entity.Mote.dart(0x29DFEB), getX(), getY() + 0.2, getZ(), 0, (random.nextDouble() - 0.5) * 0.4, 1, (random.nextDouble() - 0.5) * 0.4, 0.35);
            if (kind() == SCULK) playSound(SoundEvents.SCULK_CATALYST_BLOOM, 1.6F, 0.6F + random.nextFloat() * 0.3F);
            else if (random.nextInt(3) == 0) playSound(SoundEvents.BONE_BLOCK_BREAK, 1.1F, 0.55F + random.nextFloat() * 0.3F);
            AABB box = getBoundingBox().inflate(0.15, 0.7, 0.15);
            Vec3 push = way.scale(0.35).add(0, 0.6, 0);
            if (owner instanceof LairBoss boss) {
                if (boss.isAlive()) try (var raised = IGoByJake.quicreate.boss.core.Sunk.raise(boss)) {
                    for (LivingEntity e : boss.challengers()) if (e.getBoundingBox().intersects(box)) boss.strike(e, 7, push);
                }
            } else if (owner instanceof Player player) for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> foe(player, e))) {
                if (e.hurt(damageSources().playerAttack(player), 7)) e.push(push.x, push.y * 0.7, push.z);
            }
        }
        if (t > STAYS + SINKS) discard();
    }

    /** Whom a player's own weapon of this kind may hurt. */
    public static boolean foe(Player player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isAlliedTo(player) && !(e instanceof OwnableEntity o && o.getOwner() == player);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(WAIT, 8);
        entityData.define(SIZE, 1F);
        entityData.define(KIND, SCULK);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
