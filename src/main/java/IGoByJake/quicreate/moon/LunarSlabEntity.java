package IGoByJake.quicreate.moon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * Lunar Slab: a floating moon stone platform, {@code Size} blocks across and half a block thick, that you can stand
 * on. It moves by the world clock (so server and client agree without sending positions):
 * <ul>
 *   <li>{@code Mode} 0, bob: up and down {@code Amp} blocks around where it was placed;</li>
 *   <li>{@code Mode} 1, orbit: round a circle of radius {@code Amp} centred where it was placed.</li>
 * </ul>
 * {@code Period} is the ticks for one full trip, {@code Offset} shifts it in time. Whoever stands on it is carried.
 * Hit it in creative to remove it.
 */
public class LunarSlabEntity extends Entity {

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PERIOD = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OFFSET = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AMP = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OX = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OY = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OZ = SynchedEntityData.defineId(LunarSlabEntity.class, EntityDataSerializers.FLOAT);

    public LunarSlabEntity(EntityType<? extends LunarSlabEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MODE, 0);
        entityData.define(SIZE, 3);
        entityData.define(PERIOD, 160);
        entityData.define(OFFSET, 0);
        entityData.define(AMP, 4.0F);
        entityData.define(OX, 0F);
        entityData.define(OY, Float.NaN);
        entityData.define(OZ, 0F);
    }

    public int size() {
        return Mth.clamp(entityData.get(SIZE), 1, 5);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(size(), 0.5F);
    }

    /** Where the slab is at this (partial) game time. */
    public Vec3 positionAt(double time) {
        float oy = entityData.get(OY);
        if (Float.isNaN(oy)) return position();
        double ox = entityData.get(OX), oz = entityData.get(OZ);
        double period = Math.max(20, entityData.get(PERIOD));
        double a = (time + entityData.get(OFFSET)) / period * Math.PI * 2;
        double amp = entityData.get(AMP);
        if (entityData.get(MODE) == 1) return new Vec3(ox + Math.cos(a) * amp, oy, oz + Math.sin(a) * amp);
        return new Vec3(ox, oy + Math.sin(a) * amp, oz);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && Float.isNaN(entityData.get(OY))) {
            // the first tick after it is placed: here is the middle of its path
            entityData.set(OX, (float) getX());
            entityData.set(OY, (float) getY());
            entityData.set(OZ, (float) getZ());
        }
        Vec3 now = position();
        Vec3 next = positionAt(level().getGameTime());
        Vec3 delta = next.subtract(now);
        if (delta.lengthSqr() > 64) {
            // far off (just loaded, or the clock jumped): go straight there, carry nobody
            setPos(next.x, next.y, next.z);
            return;
        }
        // Riders are pushed the way a piston or shulker pushes them (a collision-checked move, on both sides, so
        // the server's idea of where the player is matches the client's and they can still walk around). Going up,
        // riders move first so the slab never rises into them; going down, the slab drops first.
        java.util.List<Entity> riders = riders();
        if (delta.y <= 0) setPos(next.x, next.y, next.z);
        for (Entity e : riders) {
            if (level().isClientSide && !(e instanceof Player p && p.isControlledByLocalInstance())) continue;
            e.move(net.minecraft.world.entity.MoverType.SHULKER, delta);
            e.resetFallDistance();
        }
        if (delta.y > 0) setPos(next.x, next.y, next.z);
    }

    private java.util.List<Entity> riders() {
        AABB top = getBoundingBox();
        AABB zone = new AABB(top.minX + 0.05, top.maxY - 0.2, top.minZ + 0.05, top.maxX - 0.05, top.maxY + 0.5, top.maxZ - 0.05);
        return level().getEntities(this, zone, e -> !(e instanceof LunarSlabEntity) && !e.noPhysics && !e.isPassenger()
                && e.getBoundingBox().minY >= top.maxY - 0.2);
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player p && p.getAbilities().instabuild) {
            discard();
            return true;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Mode")) entityData.set(MODE, tag.getInt("Mode"));
        if (tag.contains("Size")) entityData.set(SIZE, tag.getInt("Size"));
        if (tag.contains("Period")) entityData.set(PERIOD, tag.getInt("Period"));
        if (tag.contains("Offset")) entityData.set(OFFSET, tag.getInt("Offset"));
        if (tag.contains("Amp")) entityData.set(AMP, tag.getFloat("Amp"));
        if (tag.contains("OriginY")) {
            entityData.set(OX, tag.getFloat("OriginX"));
            entityData.set(OY, tag.getFloat("OriginY"));
            entityData.set(OZ, tag.getFloat("OriginZ"));
        }
        refreshDimensions();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Mode", entityData.get(MODE));
        tag.putInt("Size", entityData.get(SIZE));
        tag.putInt("Period", entityData.get(PERIOD));
        tag.putInt("Offset", entityData.get(OFFSET));
        tag.putFloat("Amp", entityData.get(AMP));
        if (!Float.isNaN(entityData.get(OY))) {
            tag.putFloat("OriginX", entityData.get(OX));
            tag.putFloat("OriginY", entityData.get(OY));
            tag.putFloat("OriginZ", entityData.get(OZ));
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
