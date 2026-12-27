package IGoByJake.quicreate.boss.moon;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Shot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A reflection of the Crescent Ray. It does what the ray does and it hurts as much, but one arrow is the end of it. It is a mirror image:
 * the stars in it run the wrong way, from its tail to its head, and it throws no shadow.
 */
public class Mirage extends Entity {
    /** What it is doing: hangs there; it is its turn, and it shows; it comes; it has been sent back and flies at another; it is being mixed up with the rest; it is just about to come. */
    public static final int HANGS = 0, LIT = 1, DIVES = 2, FLUNG = 3, VEILED = 4, DRAWS = 5;
    static final String[] POSES = {"hang", "lit", "dive", "flung", "veil", "draw"};
    private static final double MIDDLE = 0.8;
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Mirage.class, EntityDataSerializers.INT);
    public final RayBody body = new RayBody();
    private final RayBody.Frame frame = new RayBody.Frame();
    @Nullable
    private CrescentRay owner;
    /** Whom it flies at, once it has been sent back. */
    @Nullable
    private Entity at;
    private int since;

    public Mirage(EntityType<? extends Mirage> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    static Mirage of(CrescentRay ray, Vec3 centre) {
        Mirage m = new Mirage(Bosses.MIRAGE.get(), ray.level());
        m.owner = ray;
        m.puts(centre, HANGS);
        m.setYRot(ray.getYRot());
        IGoByJake.quicreate.boss.entity.Enters.soon(m);
        return m;
    }

    public int act() {
        return entityData.get(ACT);
    }

    public Vec3 centre() {
        return position().add(0, MIDDLE, 0);
    }

    void puts(Vec3 centre, int act) {
        setPos(centre.x, centre.y - MIDDLE, centre.z);
        act(act);
    }

    void act(int to) {
        if (act() == to) return;
        entityData.set(ACT, to);
        since = 0;
    }

    void faces(Vec3 spot) {
        Vec3 d = spot.subtract(position());
        setYRot((float) IGoByJake.quicreate.boss.body.Gait.yawOf(d));
    }

    /** Struck, not shot: it goes back, and into another of them. */
    void flung(Entity into) {
        at = into;
        act(FLUNG);
        playSound(SoundEvents.SHIELD_BLOCK, 3F, 1.3F);
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 4F, 1.6F);
    }

    /** To pieces, like a mirror. */
    public void shatters() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel l) for (int s = 0; s < 3; s++) {
            Vec3 c = s == 0 || !body.ready() ? centre() : centre().lerp(body.tip(s - 1), 0.6);
            l.sendParticles(new Mote(0xDDF4FF, 2.4F, 20, Mote.CRUMB), c.x, c.y, c.z, 16, 0.7, 0.2, 0.7, 0.22);
            l.sendParticles(new Mote(0xF4F8FF, 2.6F, 26, Mote.STAR), c.x, c.y, c.z, 10, 0.7, 0.2, 0.7, 0.12);
        }
        playSound(SoundEvents.GLASS_BREAK, 2.4F, 0.8F + random.nextFloat() * 0.3F);
        playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.4F, 1.2F);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        since++;
        if (level().isClientSide) {
            body.pose(POSES[Math.min(act(), 5)], 1, Math.min(since, 20), 20, false, RayBody.FULL, 1, tickCount);
            if (tickCount < 12) body.fades(1 - tickCount / 12.0);
            body.tick(centre(), getYRot());
            return;
        }
        body.pose(POSES[Math.min(act(), 5)], 1, Math.min(since, 20), 20, false, RayBody.FULL, 1, tickCount);
        body.tick(centre(), getYRot());
        if (owner == null || owner.isRemoved() || owner.asleep() || owner.isDeadOrDying()) {
            discard();
            return;
        }
        for (Shot s : level().getEntitiesOfClass(Shot.class, getBoundingBox().inflate(1))) if (s.owner() != null && s.owner() != owner) {
            s.end(null);
            owner.broke(this);
            return;
        }
        if (act() != FLUNG) return;
        if (at == null || at.isRemoved() || since > 40) {
            owner.broke(this);
            return;
        }
        Vec3 to = at.position().subtract(position());
        if (to.length() < 1.7) {
            if (at instanceof Mirage m) owner.broke(m);
            else if (at == owner) owner.found();
            owner.broke(this);
            return;
        }
        Vec3 step = to.normalize().scale(1.3);
        setPos(position().add(step));
        setYRot(getYRot() + 40);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || owner == null || source.getEntity() == null || source.getEntity() == owner || act() == FLUNG) return false;
        owner.strikes(this, source);
        return true;
    }

    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready()) return;
        frame.between(body.before, body.now, partial);
        RayBody.place(frame, age, true, out);
    }

    public float solid(float partial) {
        return body.solid(partial, tickCount);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public float getPickRadius() {
        return 0.4F;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(8);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ACT, HANGS);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
