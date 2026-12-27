package IGoByJake.quicreate.boss.dredge;

import IGoByJake.quicreate.boss.Bosses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Spat out molten; over open lava it sets into a hard plug. */
public class SlagGlob extends ThrowableItemProjectile {
    public SlagGlob(EntityType<? extends SlagGlob> type, Level level) {
        super(type, level);
    }

    /** Thrown so that it comes down on this spot after so many ticks. */
    public static void fling(Dredge from, Vec3 at, int ticks) {
        SlagGlob glob = new SlagGlob(Bosses.SLAG_GLOB.get(), from.level());
        glob.setOwner(from);
        glob.setPos(from.centre());
        Vec3 way = at.subtract(from.centre()).scale(1.0 / ticks);
        glob.setDeltaMovement(way.x, way.y + 0.5 * glob.getGravity() * ticks, way.z);
        IGoByJake.quicreate.boss.entity.Enters.soon(glob);
    }

    @Override
    protected Item getDefaultItem() {
        return Dredge.SLAG.asItem();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(new IGoByJake.quicreate.boss.entity.Mote(tickCount % 2 == 0 ? 0xFFC05A : 0xFF6A20, 2.2F, 12), getX(), getY() + 0.3, getZ(), 0, 0, 0);
            return;
        }
        // thrown with no drag, so it lands where it was aimed
        setDeltaMovement(getDeltaMovement().scale(1 / (isInWater() ? 0.8 : 0.99)));
        if (getOwner() instanceof Dredge boss && getDeltaMovement().y < 0 && getY() <= boss.floor()) land(boss);
        else if (tickCount > 200) discard();
    }

    private void land(Dredge boss) {
        boss.plug(position());
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.LAVA, getX(), boss.floor() + 0.2, getZ(), 12, 0.8, 0.1, 0.8, 0);
        playSound(SoundEvents.LAVA_EXTINGUISH, 1F, 0.7F);
        discard();
    }

    @Override
    protected boolean canHitEntity(net.minecraft.world.entity.Entity e) {
        return super.canHitEntity(e) && !(e instanceof Dredge) && !(e instanceof SerpentPart) && !(e instanceof SlagGlob);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), 5);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide && hit.getType() == HitResult.Type.BLOCK) {
            if (getOwner() instanceof Dredge boss && BlockPos.containing(hit.getLocation()).getY() <= boss.floor()) land(boss);
            else discard();
        }
    }
}
