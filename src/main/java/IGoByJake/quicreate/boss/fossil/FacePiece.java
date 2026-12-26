package IGoByJake.quicreate.boss.fossil;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.entity.Field;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** A great shard of its broken face, turning over in the air. Where it comes down it goes to pieces, and that is the end of it. */
public class FacePiece extends Entity {
    public static final int KINDS = 5;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(FacePiece.class, EntityDataSerializers.INT);
    private static final int FLIES = 26;
    @Nullable
    private FossilBoss boss;
    /** For drawing: how far it has turned over. */
    public float spin, spinO;

    public FacePiece(EntityType<? extends FacePiece> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    static void fly(FossilBoss boss, int kind, Vec3 from, Vec3 to) {
        FacePiece p = new FacePiece(Bosses.FACE_PIECE.get(), boss.level());
        p.boss = boss;
        p.entityData.set(KIND, kind);
        p.setPos(from);
        p.setYRot((float) Gait.yawOf(boss.middle().subtract(to)));
        Vec3 d = to.subtract(from);
        p.setDeltaMovement(d.x / FLIES, d.y / FLIES + 0.03 * FLIES, d.z / FLIES);
        IGoByJake.quicreate.boss.entity.Enters.soon(p);
        Field.warn(boss, to, 1.5, FLIES);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    boolean isOf(FossilBoss b) {
        return boss == b;
    }

    @Override
    public void tick() {
        super.tick();
        spinO = spin;
        spin += 0.32F + 0.05F * kind();
        setDeltaMovement(getDeltaMovement().add(0, -0.06, 0));
        setPos(position().add(getDeltaMovement()));
        if (level().isClientSide) return;
        if (boss == null || boss.isRemoved() || boss.asleep()) discard();
        else if (tickCount >= FLIES) {
            for (LivingEntity e : boss.challengers()) if (e.position().subtract(position()).horizontalDistance() < 1.8 && Math.abs(e.getY() - getY()) < 3) boss.strike(e, 6, new Vec3(0, 0.4, 0));
            crumble();
        }
    }

    void crumble() {
        if (level() instanceof ServerLevel l) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), getX(), getY() + 0.6, getZ(), 90, 0.6, 0.5, 0.6, 0.18);
        playSound(SoundEvents.DEEPSLATE_BREAK, 2F, 0.6F);
        discard();
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
