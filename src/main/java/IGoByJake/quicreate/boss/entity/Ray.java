package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A straight line that burns. Before it does there is nothing of it to be seen: what warns of it is the red mark on the floor, as with everything
 * else, and for some of them {@link #strands}. Only light between two crystals ({@link #plain}) is seen on its way from one to the other.
 */
public class Ray extends Entity {
    private static final EntityDataAccessor<Vector3f> END = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> WARN = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.FLOAT);
    /** The other of its two colours; -1 = it is a jet, of water or the like; -2 = one plain beam. */
    private static final EntityDataAccessor<Integer> SECOND = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.INT);
    /** Loose strands wind in on it while it warns. */
    private static final EntityDataAccessor<Boolean> STRANDS = SynchedEntityData.defineId(Ray.class, EntityDataSerializers.BOOLEAN);
    @Nullable
    private LivingEntity owner;
    /** Where from and where to, asked again every tick; null when it should go out. */
    @Nullable
    private Supplier<Vec3[]> aim;
    private boolean stops = true;
    private float damage;
    @Nullable
    private Consumer<LivingEntity> touch;
    @Nullable
    private Consumer<BlockHitResult> burns;
    private final Map<Entity, Integer> last = new HashMap<>();
    /** For drawing. */
    public Vec3 endO = Vec3.ZERO, endN = Vec3.ZERO;

    public Ray(EntityType<? extends Ray> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    /** @param warn ticks before it burns; live = ticks it burns after that */
    public static Ray cast(LivingEntity owner, Supplier<Vec3[]> aim, double width, int warn, int live, int colour, float damage) {
        Ray r = new Ray(Bosses.RAY.get(), owner.level());
        r.owner = owner;
        r.aim = aim;
        r.damage = damage;
        r.entityData.set(WARN, warn);
        r.entityData.set(LIFE, warn + live);
        r.entityData.set(COLOUR, colour);
        r.entityData.set(WIDTH, (float) width);
        r.entityData.set(SECOND, paler(colour));
        r.follow();
        return Enters.soon(r);
    }

    private static int paler(int c) {
        return (c >> 16 & 255) / 2 + 127 << 16 | (c >> 8 & 255) / 2 + 100 << 8 | (c & 255) / 2 + 100;
    }

    /** Its second ribbon in this colour. */
    public Ray and(int colour) {
        entityData.set(SECOND, colour);
        return this;
    }

    /** Not light but a heavy jet of something wet. */
    public Ray wet() {
        entityData.set(SECOND, -1);
        return this;
    }

    /** One smooth beam of one colour, with nothing wound round it. While it warns it reaches out from the one end to the other. */
    public Ray plain() {
        entityData.set(SECOND, -2);
        return this;
    }

    /** Before it burns, strands wind in on its line and are pulled tight. */
    public Ray strands() {
        entityData.set(STRANDS, true);
        return this;
    }

    public boolean stranded() {
        return entityData.get(STRANDS);
    }

    public boolean beam() {
        return entityData.get(SECOND) == -2;
    }

    public boolean jet() {
        return entityData.get(SECOND) == -1;
    }

    public int second() {
        return entityData.get(SECOND);
    }

    public int warns() {
        return entityData.get(WARN);
    }

    public boolean by(Entity who) {
        return owner == who;
    }

    /** Goes through walls. */
    public Ray through() {
        stops = false;
        return this;
    }

    public Ray touches(Consumer<LivingEntity> what) {
        touch = what;
        return this;
    }

    /** What it does to the block it ends on, every tick it burns. */
    public Ray burns(Consumer<BlockHitResult> what) {
        burns = what;
        return this;
    }

    public boolean hot() {
        return tickCount > entityData.get(WARN);
    }

    /** 0 to 1 while it shows, then 1 and more. */
    public float warmth(float partial) {
        return (tickCount + partial) / Math.max(1, entityData.get(WARN));
    }

    public float left(float partial) {
        return entityData.get(LIFE) - tickCount - partial;
    }

    public int colour() {
        return entityData.get(COLOUR);
    }

    public float width() {
        return entityData.get(WIDTH);
    }

    public Vec3 end() {
        return new Vec3(entityData.get(END));
    }

    @Nullable
    private BlockHitResult follow() {
        Vec3[] a = aim == null ? null : aim.get();
        if (a == null) {
            discard();
            return null;
        }
        Vec3 to = a[1];
        BlockHitResult wall = null;
        if (stops) {
            wall = level().clip(new ClipContext(a[0], to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
            else wall = null;
        }
        setPos(a[0]);
        entityData.set(END, to.toVector3f());
        return wall;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            endO = tickCount <= 1 ? end() : endN;
            endN = end();
            show();
            return;
        }
        try (var raised = IGoByJake.quicreate.boss.core.Sunk.raise(owner)) {
            meets();
        }
    }

    private void meets() {
        if (owner == null || owner.isRemoved() || owner instanceof LairBoss b && b.asleep() || tickCount > entityData.get(LIFE)) {
            discard();
            return;
        }
        BlockHitResult wall = follow();
        if (isRemoved() || !hot()) return;
        if (wall != null && burns != null) burns.accept(wall);
        Vec3 a = position(), b = end();
        double w = width() / 2;
        for (LivingEntity e : Harm.foes(owner, level(), new AABB(a, b).inflate(w + 0.2))) {
            if (last.getOrDefault(e, -99) + 10 > tickCount || e.getBoundingBox().inflate(w).clip(a, b).isEmpty() && !e.getBoundingBox().inflate(w).contains(a)) continue;
            last.put(e, tickCount);
            if (damage > 0) Harm.hurt(owner, e, damage, b.subtract(a).multiply(1, 0, 1).normalize().scale(0.3).add(0, 0.1, 0));
            if (touch != null) touch.accept(e);
        }
    }

    /** Client: what flies up where it ends, once it burns. */
    private void show() {
        Vec3 a = position(), d = endN.subtract(a);
        double l = d.length();
        if (!hot() || l < 0.1 || beam()) return;
        for (int i = 0; i < 4; i++) {
            double r = random.nextDouble() * Math.PI * 2, s = 0.1 + random.nextDouble() * 0.2;
            if (jet()) level().addParticle(new Mote(i == 0 ? 0xF4FDFF : colour(), 2.4F, 14, i == 0 ? Mote.PLAIN : Mote.CRUMB), true, endN.x, endN.y + 0.2, endN.z, Math.cos(r) * s, 0.12 + s, Math.sin(r) * s);
            else level().addParticle(new Mote(i % 2 == 0 ? colour() : second(), 2F, 12, Mote.CRUMB), true, endN.x, endN.y, endN.z, Math.cos(r) * s, random.nextDouble() * 0.3, Math.sin(r) * s);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(position(), end()).inflate(1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 128 * 128;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(END, new Vector3f());
        entityData.define(WARN, 0);
        entityData.define(LIFE, 20);
        entityData.define(COLOUR, 0xFFFFFF);
        entityData.define(WIDTH, 0.4F);
        entityData.define(SECOND, 0xFFFFFF);
        entityData.define(STRANDS, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
