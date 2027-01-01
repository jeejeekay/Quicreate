package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.item.ChakramItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.network.NetworkHooks;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * The Moon Chakram in the air. It flies straight and far; every wall, floor or roof it glances off gives it more way to go. The
 * little moon between its blades goes off on whatever it hits, or where it has no way left, and the two of them come back through
 * anything. No block is ever hurt.
 */
public class Chakram extends Entity {
    /** Blocks a tick on the way out, how far it goes, what each bounce adds to that, and how far from the thrower it ever gets. */
    private static final double SPEED = 1.4, FAR = 36, MORE = 14, LEASH = 56;
    private static final int BOUNCES = 16;
    /** What the little moon does to whom it hits, and to those round about, from next to it to the edge of it. */
    private static final float HIT = 20, NEAR = 14, EDGE = 6;
    private static final double BLAST = 5;

    private static final EntityDataAccessor<Boolean> MOON = SynchedEntityData.defineId(Chakram.class, EntityDataSerializers.BOOLEAN);
    @Nullable
    private Player owner;
    private Vec3 way = Vec3.ZERO;
    private double left = FAR;
    private int bounces;
    /** On the way home: from how fast, how much faster every tick, and the most. */
    private static final double TURNS_AT = 0.5, GAINS = 0.16, FASTEST = 2.4;
    private double homing = TURNS_AT;
    /** How many ticks it stays at the hand before it is whole again there. */
    private static final int WAITS = 4;
    private int there;

    public Chakram(EntityType<? extends Chakram> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static Chakram fly(Player owner) {
        Chakram c = Bosses.CHAKRAM.get().create(owner.level());
        c.owner = owner;
        c.entityData.set(WHOSE, owner.getId());
        c.way = owner.getLookAngle().scale(SPEED);
        Vec3 at = owner.getEyePosition().add(0, -0.25, 0);
        c.setPos(at.x, at.y - c.getBbHeight() / 2, at.z);
        c.setDeltaMovement(c.way);
        c.faces(c.way);
        owner.level().addFreshEntity(c);
        return c;
    }

    /** For the client: since how many ticks it has been on its way home. */
    private int homeward;

    public int homeward() {
        return homeward;
    }

    /** How far it still has to go to whoever threw it. */
    public double home(float partial) {
        Entity who = level().getEntity(entityData.get(WHOSE));
        return who == null ? 99 : who.getPosition(partial).add(0, who.getBbHeight() * 0.6, 0).distanceTo(getPosition(partial).add(0, getBbHeight() / 2, 0));
    }

    /** The little moon is still in it, so it is on its way out. */
    public boolean moon() {
        return entityData.get(MOON);
    }

    public Vec3 middle() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    private void faces(Vec3 v) {
        setYRot((float) Math.toDegrees(Math.atan2(-v.x, v.z)));
        setXRot((float) -Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            glides();
            if (moon()) trails(middle(), getDeltaMovement());
            else homeward++;
            return;
        }
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level() || tickCount > 380) {
            gone();
            return;
        }
        if (moon()) out();
        else back();
    }

    // ---- as a client sees it ------------------------------------------------------------------------------------------------
    // It flies by itself here, by the same rules as on the server. Going by what the server says, one tick at a time, it stood
    // still whenever word was late and leapt when two came at once.
    /** Where and how fast the server last said it is. */
    @Nullable
    private Vec3 told, toldWay;
    private int astray;
    /** How its blades lie, and how far they have turned, in degrees: now and a tick ago. */
    private final Quaternionf lies = new Quaternionf(), lay = new Quaternionf();
    private float turned, turnedBefore;
    private boolean laid;
    /** How far the blades turn in a tick, and how little once they are nearly home; how much their disc leans to whoever threw it, who would see nothing but its edge. */
    private static final float SPIN = 32, CALM = 18, LEANS = 0.45F;

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        told = new Vec3(x, y + getBbHeight() / 2, z);
    }

    @Override
    public void lerpMotion(double x, double y, double z) {
        toldWay = new Vec3(x, y, z);
        if (tickCount == 0) setDeltaMovement(toldWay);
    }

    private void glides() {
        Vec3 from = middle(), to;
        if (moon()) {
            if (way == Vec3.ZERO) way = getDeltaMovement();
            to = from.add(way);
            BlockHitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) to = off(wall);
            astray = toldWay != null && toldWay.distanceToSqr(way) > 0.02 ? astray + 1 : 0;
            if (astray > 3) way = toldWay;                          // it glanced off something else there than here
        } else {
            Entity who = level().getEntity(entityData.get(WHOSE));
            if (who == null) {
                if (told != null) put(told);
                return;
            }
            way = homewards(from, who);
            to = from.add(way);
        }
        if (told != null) {                                         // a tick more or less is nothing; anything beyond that is made up for bit by bit; on the way home only forwards
            Vec3 wrong = told.subtract(to);
            double much = wrong.length() - 1.6 * way.length() - 0.4;
            Entity who = level().getEntity(entityData.get(WHOSE));
            if (much > 0 && (moon() || who == null || much > 8 || told.distanceTo(hand(who)) < to.distanceTo(hand(who)))) to = to.add(wrong.normalize().scale(much * 0.35));
        }
        put(to);
        setDeltaMovement(way);
        lie();
    }

    /** The blades turn in a disc that lies along the way and leans to whoever threw it; it swings over into every new way instead of leaping. */
    private void lie() {
        Entity who = level().getEntity(entityData.get(WHOSE));
        Vector3f is = lies.transform(new Vector3f(0, 0, 1));
        Vec3 d = way.normalize(), n = new Vec3(0, 1, 0).subtract(d.scale(d.y));
        n = n.lengthSqr() < 0.04 ? new Vec3(is) : n.normalize();
        if (who != null) n = n.add(who.getEyePosition().subtract(middle()).normalize().scale(LEANS)).normalize();
        lay.set(lies);
        turnedBefore = turned;
        Vector3f be = n.toVector3f();
        if (laid) be.sub(is).mul(0.28F).add(is).normalize();
        lies.premul(new Quaternionf().rotationTo(is, be));
        if (!laid) lay.set(lies);
        laid = true;
        turned += moon() ? SPIN : (float) net.minecraft.util.Mth.clampedLerp(CALM, SPIN, (home(1) - 2) / 10);
    }

    /** How its blades lie just now, the disc they turn in facing along z. */
    public Quaternionf lies(float partial) {
        return new Quaternionf(lay).slerp(lies, partial);
    }

    public float turned(float partial) {
        return net.minecraft.util.Mth.lerp(partial, turnedBefore, turned);
    }

    /** The same as behind the Cratershear's own little moon; as big as this one is just there. */
    private void trails(Vec3 m, Vec3 v) {
        for (int i = 0; i < 3; i++) {
            Vec3 p = m.subtract(v.scale(i / 3.0));
            double big = grown(p);
            if (big > 0.2) level().addParticle(new Mote(rainbow(tickCount - i / 3.0), (float) (2.4 * big), 14, Mote.EXACT), true, p.x, p.y, p.z, 0, 0, 0);
        }
    }

    private static final EntityDataAccessor<Integer> WHOSE = SynchedEntityData.defineId(Chakram.class, EntityDataSerializers.INT);
    /** How near to the thrower's eyes the little moon is next to nothing, and from how far on it is all there, in blocks. */
    private static final double TINY = 2, WHOLE = 13;

    /** How big the little moon is here: small by whoever threw it, so that it is not in their eyes, not when it comes back past them off a floor either. */
    private double grown(Vec3 at) {
        Entity who = level().getEntity(entityData.get(WHOSE));
        if (who == null) return 1;
        double p = net.minecraft.util.Mth.clamp((who.getEyePosition().distanceTo(at) - TINY) / (WHOLE - TINY), 0, 1);
        return 0.1 + 0.9 * p * (2 - p);
    }

    /** One colour after another along the way of something that flies: once round in a good second. */
    static int rainbow(double t) {
        return net.minecraft.util.Mth.hsvToRgb((float) (((t * 0.045) % 1 + 1) % 1), 0.55F, 1);
    }

    private void out() {
        Vec3 from = middle(), to = from.add(way);
        BlockHitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean met = wall.getType() != HitResult.Type.MISS;
        if (met) to = wall.getLocation();
        Entity on = null;
        double nearest = Double.MAX_VALUE;
        for (Entity e : level().getEntities(this, new AABB(from, to).inflate(0.8), this::may)) {
            AABB box = e.getBoundingBox().inflate(0.45);
            Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (at == null || at.distanceToSqr(from) >= nearest) continue;
            nearest = at.distanceToSqr(from);
            on = e;
        }
        if (on != null) {
            Vec3 at = from.add(way.normalize().scale(Math.sqrt(nearest)));
            put(at);
            bursts(at, on);
            return;
        }
        left -= to.distanceTo(from);
        if (met) {
            to = off(wall);
            left += MORE;
            Harm.burst(level(), new Mote(0xCFF8FF, 0.9F, 9, Mote.BLOOM), to, 1, 0, 0);
            level().playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.4F, 1 + 0.06F * bounces);
            level().playSound(null, to.x, to.y, to.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.5F, 1.8F);
            bounces++;
        }
        put(to);
        setDeltaMovement(way);
        faces(way);
        if (left <= 0 || bounces > BOUNCES || to.distanceTo(owner.position()) > LEASH) bursts(to, null);
    }

    /** Glances off: its way from now on, and where it is then. */
    private Vec3 off(BlockHitResult wall) {
        Vec3 n = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
        way = way.subtract(n.scale(2 * way.dot(n)));
        return wall.getLocation().add(n.scale(0.15));
    }

    private static Vec3 hand(Entity who) {
        return who.position().add(0, who.getBbHeight() * 0.6, 0);
    }

    /** Its next step to whoever threw it: faster and faster, and slower again over the last blocks, so that one sees it close. */
    private Vec3 homewards(Vec3 m, Entity who) {
        Vec3 d = hand(who).subtract(m);
        double l = d.length();
        homing = Math.min(FASTEST, homing + GAINS);
        return l < 1.0E-3 ? Vec3.ZERO : d.scale(Math.min(l, Math.min(homing, 0.7 + 0.2 * l)) / l);
    }

    /** Through anything. */
    private void back() {
        Vec3 m = middle(), v = homewards(m, owner);
        if (m.distanceTo(hand(owner)) < v.length() + 0.5) {        // there, but for those who look on it has still a few blocks to go
            put(hand(owner));
            if (++there <= WAITS) return;
            level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8F, 1.5F);
            gone();
            return;
        }
        put(m.add(v));
        setDeltaMovement(v);
        faces(v);
    }

    private void put(Vec3 middle) {
        setPos(middle.x, middle.y - getBbHeight() / 2, middle.z);
    }

    private void gone() {
        if (owner != null) ChakramItem.back(owner, getId());
        discard();
    }

    /** Anything that lives, or a part of it, and is not the thrower's own; and a reflection of the ray, which does not. */
    private boolean may(Entity e) {
        if (e instanceof IGoByJake.quicreate.boss.moon.Mirage) return !e.isRemoved();
        return root(e) instanceof LivingEntity l && owner != null && !l.isSpectator() && GroundSpike.foe(owner, l) && !(l instanceof Player p && !owner.canHarmPlayer(p));
    }

    private static Entity root(Entity e) {
        return e instanceof PartEntity<?> p ? p.getParent() : e;
    }

    private void bursts(Vec3 at, @Nullable Entity on) {
        entityData.set(MOON, false);
        Map<Entity, Entity> struck = new HashMap<>();                  // whom, and by which of their parts
        if (on != null) struck.put(root(on), on);
        for (Entity e : level().getEntities(this, AABB.ofSize(at, BLAST * 2, BLAST * 2, BLAST * 2), this::may)) {
            if (away(e, at) > BLAST) continue;
            struck.merge(root(e), e, (a, b) -> a == on || away(a, at) <= away(b, at) ? a : b);
        }
        struck.forEach((who, part) -> {
            double t = away(part, at) / BLAST;
            who.invulnerableTime = 0;
            if (!part.hurt(damageSources().explosion(this, owner), part == on ? HIT : (float) (NEAR + (EDGE - NEAR) * t)) || !(who instanceof LivingEntity l)) return;
            Vec3 push = who.position().add(0, 0.6, 0).subtract(at).normalize();
            l.knockback(0.9 * (1 - 0.6 * t), -push.x, -push.z);
        });
        Harm.burst(level(), new Mote(0, (float) BLAST, 17, Mote.BLOOM), at, 1, 0, 0);          // as wide as it hurts
        level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2F, 1.35F);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2, 0.7F);
    }

    /** From here to the nearest side of its box. */
    private static double away(Entity e, Vec3 at) {
        AABB b = e.getBoundingBox();
        double x = Math.max(0, Math.max(b.minX - at.x, at.x - b.maxX)), y = Math.max(0, Math.max(b.minY - at.y, at.y - b.maxY)), z = Math.max(0, Math.max(b.minZ - at.z, at.z - b.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** Only the little moon; the blades round it are drawn by its renderer. */
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!moon()) return;
        double a = age * 0.2;
        Vec3 f = new Vec3(Math.cos(a), 0, Math.sin(a)), at = getPosition(partial).add(0, getBbHeight() / 2, 0);
        double big = 0.36 * grown(at);
        out.piece("moonorb", at, f, Pieces.square(f, new Vec3(0.2 * Math.sin(age * 0.14), 1, 0)), big, big, 1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160 * 160;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MOON, true);
        entityData.define(WHOSE, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
