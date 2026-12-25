package IGoByJake.quicreate.entity;

import IGoByJake.quicreate.QuicreateContent;
import IGoByJake.quicreate.client.BeamParticles;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.DistExecutor;

/**
 * The master sword's beam: a crescent of light that spins away like a chakram (drawn by SwordBeamRenderer).
 * 2 damage that ignores and grants no hit invulnerability.
 */
public class SwordBeamEntity extends Projectile {

    /** Blocks per tick. LIFETIME keeps the range near 26 blocks. */
    public static final float SPEED = 2.2F;
    public static final int LIFETIME = 12;
    /** How far the blade reaches past its centre line, sideways and up/down. */
    private static final double REACH_SIDE = 0.8D;
    private static final double REACH_UP = 0.4D;
    private static final float DAMAGE = 3.0F;

    public SwordBeamEntity(EntityType<? extends SwordBeamEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public SwordBeamEntity(Level level, LivingEntity owner) {
        this(QuicreateContent.SWORD_BEAM.get(), level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.2D, owner.getZ());
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > LIFETIME) {
            this.discard();
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        HitResult hit = this.findHit(motion);
        if (hit.getType() != HitResult.Type.MISS && !ForgeEventFactory.onProjectileImpact(this, hit)) {
            this.onHit(hit);
            if (this.level().isClientSide) {
                // Shatter where it struck, and don't draw it flying on until the server's removal arrives.
                Vec3 at = hit.getLocation();
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BeamParticles.burst(at.x, at.y, at.z));
                this.discard();
            }
            return;
        }
        if (this.level().isClientSide) {
            double x = this.getX(), y = this.getY(), z = this.getZ();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BeamParticles.trail(x, y, z, motion));
        }
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        ProjectileUtil.rotateTowardsMovement(this, 1.0F);
    }

    /** Walls stop the centre line; mobs are hit anywhere the blade sweeps, so it is wider than a plain projectile. */
    private HitResult findHit(Vec3 motion) {
        Vec3 from = this.position(), to = from.add(motion);
        HitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double nearest = hit.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : from.distanceToSqr(hit.getLocation());
        AABB sweep = new AABB(from, to).inflate(REACH_SIDE, REACH_UP, REACH_SIDE);
        for (Entity target : this.level().getEntities(this, sweep, this::canHitEntity)) {
            if (target == this.getOwner()) {
                continue;
            }
            AABB box = target.getBoundingBox().inflate(REACH_SIDE, REACH_UP, REACH_SIDE);
            Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (at != null && from.distanceToSqr(at) < nearest) {
                nearest = from.distanceToSqr(at);
                hit = new EntityHitResult(target, at);
            }
        }
        return hit;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        // Ignore the target's current invulnerability, and give it none afterwards.
        int invulnerable = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurt(this.damageSources().mobProjectile(this, owner instanceof LivingEntity living ? living : null), DAMAGE);
        target.invulnerableTime = invulnerable;
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.discard();
        }
    }
}
