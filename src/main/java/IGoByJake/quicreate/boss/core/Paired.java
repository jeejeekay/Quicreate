package IGoByJake.quicreate.boss.core;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A boss with two bodies and one life. The first has the health, the acts, the bar and the prize, and is all that is ever
 * saved. The second is the same kind of thing, made by the first when it wants one ({@link #two}) and gone when it does not.
 * Each picks its own moves; {@link #act()} is the act of the fight for both.
 */
public abstract class Paired extends Quarry {
    private static final EntityDataAccessor<Integer> OTHER = SynchedEntityData.defineId(Paired.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SECOND = SynchedEntityData.defineId(Paired.class, EntityDataSerializers.BOOLEAN);
    @Nullable
    private Paired other;

    protected Paired(EntityType<? extends Paired> type, Level level, int glow) {
        super(type, level, glow);
    }

    /** Should there be two of it now? Asked of the first. */
    protected abstract boolean two();

    /** Where the second one is put when it is made. */
    protected Vec3 beside() {
        return position().add(forward().yRot(1.6F).scale(1.5));
    }

    /** The second has just been made. */
    protected void joined(Paired second) {
    }

    public final boolean second() {
        return entityData.get(SECOND);
    }

    @Override
    public final boolean leads() {
        return !second();
    }

    /** The other body; null if there is none. */
    @Nullable
    public final Paired other() {
        if (level().isClientSide) return level().getEntity(entityData.get(OTHER)) instanceof Paired p ? p : null;
        return other == null || other.isRemoved() ? null : other;
    }

    /** The one with the health. */
    public final Paired first() {
        return second() && other() != null ? other() : this;
    }

    public final int act() {
        return first().phaseIndex();
    }

    private void bind(@Nullable Paired p) {
        other = p;
        entityData.set(OTHER, p == null ? -1 : p.getId());
    }

    private void summon() {
        if (!(getType().create(level()) instanceof Paired p)) return;
        p.home = home;
        p.entityData.set(SECOND, true);
        Vec3 at = beside();
        p.moveTo(at.x, at.y, at.z, getYRot(), 0);
        p.face(getYRot());
        p.showBar(false);
        p.asleep(asleep());
        p.bind(this);
        bind(p);
        level().addFreshEntity(p);
        p.setTarget(getTarget());
        joined(p);
    }

    @Override
    protected void customServerAiStep() {
        if (second()) {
            Paired p = other();
            if (p == null || !p.two() && !p.dying()) {
                flare(position().add(0, 0.6, 0), 20, 0.8, 0.5);
                discard();
                return;
            }
            setTarget(p.getTarget());
            if (asleep() != p.asleep()) asleep(p.asleep());
        } else if (home != null && other() == null && two()) summon();
        super.customServerAiStep();
    }

    @Override
    public void rouse() {
        if (second()) {
            if (first() != this) first().rouse();
            return;
        }
        super.rouse();
        if (other() != null) {
            other().phase();                                     // makes its moves, if it has never ticked yet
            other().asleep(false);
            other().startMove(other().waking());
        }
    }

    @Override
    protected void settle() {
        if (second()) return;                                    // it goes when the first does
        Paired p = other();
        super.settle();
        if (p == null) return;
        if (!two()) {
            p.discard();
            bind(null);
        } else {
            p.endMove();
            p.stopFlying();
            p.settled();
            p.asleep(true);
            Vec3 at = beside();
            p.moveTo(at.x, at.y, at.z, getYRot(), 0);
        }
    }

    @Override
    public void end() {
        if (other() != null) other().discard();
        super.end();
    }

    /** Takes a blow for both of them: shows it here, takes the life there. */
    protected final void bleeds(DamageSource source, float amount) {
        level().broadcastDamageEvent(this, source);
        invulnerableTime = 20;
        felt(amount);
        first().take(amount, source.getEntity() instanceof net.minecraft.world.entity.LivingEntity l ? l : null, first() == this);
    }

    @Override
    public boolean canCollideWith(Entity e) {
        return !(e instanceof Paired) && super.canCollideWith(e);
    }

    @Override
    public boolean shouldBeSaved() {
        return !second() && super.shouldBeSaved();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OTHER, -1);
        entityData.define(SECOND, false);
    }
}
