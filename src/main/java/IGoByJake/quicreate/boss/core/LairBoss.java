package IGoByJake.quicreate.boss.core;

import IGoByJake.quicreate.boss.body.Pieces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.entity.PartEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A boss with a lair: a home it sleeps in and goes back to, a room it may break and that is put right again, extra boxes
 * to be hit in, and running or flying with weight. It wakes when someone comes close and settles again when everyone has
 * gone. Whatever body it has is simulated on both sides every tick, in {@link #live}.
 */
public abstract class LairBoss extends PhasedBoss {
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(LairBoss.class, EntityDataSerializers.BOOLEAN);
    /** Which way round a move goes: 1 or -1. */
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(LairBoss.class, EntityDataSerializers.INT);

    protected final Mess mess = new Mess();
    private final BossPart[] parts;
    protected BlockPos home;
    /** The same, for the other side. */
    private static final EntityDataAccessor<java.util.Optional<BlockPos>> HOME = SynchedEntityData.defineId(LairBoss.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private int alone;
    private Vec3 slide = Vec3.ZERO, dash = Vec3.ZERO, wind = Vec3.ZERO;
    private boolean aloft;
    private double pace;
    private float glance;
    private boolean ran;
    /** A move is carrying it: nothing else shifts it this tick. */
    public boolean held;
    /** Where its head should turn this tick. */
    @Nullable
    public Vec3 lookAt;
    /** The box a blow has just landed on, while it is being dealt with; null = the middle one. */
    @Nullable
    BossPart struck;
    /** Damage taken since the move under way began. */
    public float pain;

    protected LairBoss(EntityType<? extends LairBoss> type, Level level) {
        super(type, level);
        parts = createParts();
        setId(getId());
    }

    // ------------------------------------------------------------------ what each one says for itself

    /** Its extra boxes; {@link #placeParts} puts them where they belong every tick. */
    protected abstract BossPart[] createParts();

    protected abstract void placeParts(BossPart[] parts);

    /** One tick of its body, in the pose for the move under way: which move ("" for none), which stage, how far into it, how long that is. */
    protected abstract void live(String move, int stage, double t, double n);

    /** How far from home it goes, and how close someone has to come to wake it. */
    protected abstract double arena();

    protected abstract double wakesAt();

    protected abstract BossMove<?> waking();

    /** The sound of one foot. */
    protected SoundEvent footfall() {
        return net.minecraft.sounds.SoundEvents.RAVAGER_STEP;
    }

    /** How big its feet are, against a horse-sized animal's. */
    protected double heavy() {
        return 1;
    }

    /** It has just woken; it has just gone back to sleep and is whole again. */
    protected void roused() {
    }

    protected void settled() {
    }

    /** True while it is at peace: awake, but not in a fight. */
    protected boolean peaceful() {
        return false;
    }

    /** Where every piece of its model goes now, in the world. Only for bosses drawn by LairRenderer. */
    public void draw(float partial, float age, Pieces.Sink out) {
    }

    /** Is its skin painted so that one can see through some of it? */
    public boolean glassy() {
        return false;
    }

    /** How much of it can be seen, 0 to 1. */
    public float solid(float partial) {
        return 1;
    }

    /** Someone has struck something it threw. True if that did more than break it. */
    public boolean returned(IGoByJake.quicreate.boss.entity.Shot shot, LivingEntity by) {
        return false;
    }

    /** A thing of its own in the room was broken or used ({@link IGoByJake.quicreate.boss.entity.Prop}). */
    public void broken(IGoByJake.quicreate.boss.entity.Prop prop, @Nullable LivingEntity by) {
    }

    /** Someone has struck or used a thing of its own. True if that is all there is to it: it does not wear. */
    public boolean touched(IGoByJake.quicreate.boss.entity.Prop prop, LivingEntity by) {
        return false;
    }

    /** One of the small ones that came with it has died. */
    public void lost(IGoByJake.quicreate.boss.entity.Critter c) {
    }

    /** One of them has burst. */
    public void bursts(IGoByJake.quicreate.boss.entity.Critter c) {
    }

    /** Which of its textures it wears: "" or an ending of the file name, such as "_cracked". */
    public String skin() {
        return "";
    }

    /** Which of its boxes ({@link #createParts}) the blow being dealt with landed on; -1 = the middle one. */
    protected final int struck() {
        for (int i = 0; i < parts.length; i++) if (parts[i] == struck) return i;
        return -1;
    }

    /** Its boxes, for whoever wants to be carried by one or stand on it. */
    public final BossPart[] boxes() {
        return parts;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    protected void customServerAiStep() {
        phase();                                                 // makes its moves, the first time
        if (home == null) home = blockPosition();
        List<LivingEntity> near = rivals();
        if (peaceful()) alone = 0;
        else if (asleep()) {
            showBar(false);
            if (tickCount % 40 == 7 && !(this instanceof Paired) && !level().getEntitiesOfClass(getClass(), getBoundingBox().inflate(50), b -> b != this && home.equals(((LairBoss) b).home) && (!b.asleep() || b.getId() > getId())).isEmpty()) {
                discard();                                           // its room has been built again since, with a new one in it
                return;
            }
            for (LivingEntity e : near) if (e.position().distanceToSqr(position()) < wakesAt() * wakesAt()) {
                rouse();
                break;
            }
        } else if (near.isEmpty() && !dying()) {
            if (++alone > 200) settle();
        } else {
            alone = 0;
            strays(near);
        }
        if (tickCount % 4 == 0) fades(false);
        ran = held = false;
        lookAt = null;
        super.customServerAiStep();
        if (isRemoved()) return;
        if (homing > 0) trots();
        float want = lookAt == null ? 0 : Mth.clamp(gap(lookAt), -85, 85);
        glance += Mth.clamp((want - glance) * 0.28F, -11, 11);
        yHeadRot = getYRot() + glance;
        if (held) {
            slide = dash = Vec3.ZERO;
            return;
        }
        if (!ran) {
            pace *= 0.8;
            slide = slide.scale(0.8);
        }
        if (aloft) {
            glide();
            return;
        }
        Vec3 all = slide.add(dash);
        dash = dash.scale(0.78);
        Vec3 out = position().add(all).subtract(middle()).multiply(1, 0, 1);
        double over = out.length() - reach();
        if (over > 0) all = all.subtract(out.normalize().scale(Math.min(over, all.length())));
        go(all);
    }

    // ---- people who stay outside

    /** Ticks since there was last somebody in its room; since it gave up on them and turned for home. */
    private int outside, homing;

    /** How far past the edge of its room it goes after somebody who stands out there. 0 = it cannot. */
    protected double chases() {
        return 0;
    }

    /** Does it walk back, when it has had enough? Otherwise it just goes to sleep where it lives. */
    protected boolean trotsHome() {
        return false;
    }

    /** How far from the middle it can go now. */
    public final double reach() {
        return arena() + (outside > 30 ? chases() : 0);
    }

    /** Somebody who stands outside and shoots: it goes after them if it can. Out of its reach, or for too long, and it goes home and heals. */
    private void strays(List<LivingEntity> near) {
        double least = 99;
        for (LivingEntity e : near) least = Math.min(least, e.position().subtract(middle()).horizontalDistance());
        if (least < (rim() > 0 ? rim() + 1.5 : arena() + 3) || dying()) {
            outside = Math.max(0, outside - 6);
            if (outside == 0 || homing > 0 && least < arena()) outside = homing = 0;
            return;
        }
        outside++;
        if (homing == 0 && outside > (chases() > 0 && least < arena() + chases() + 3 ? 400 : 200)) homing = 1;
    }

    private void trots() {
        if (!trotsHome() || aloft || ++homing > 160 || position().subtract(bed()).horizontalDistance() < 2) {
            settle();
            return;
        }
        endMove();
        waits(5);
        run(bed(), 0.5, 9);
    }

    /** A sleeper's bar is never shown, not even from so far away that it does not tick there. */
    @Override
    public void startSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
        showBar(!asleep() && !peaceful());
        super.startSeenByPlayer(player);
    }

    @Override
    public void tick() {
        try (Sunk raised = Sunk.raise(this)) {
            super.tick();
        }
        if (isRemoved()) return;
        if (!level().isClientSide && home != null && !home.equals(entityData.get(HOME).orElse(null))) entityData.set(HOME, java.util.Optional.of(home));
        BossMove<?> m = move();
        int n = m == null ? 1 : m.length(stage());
        live(m == null ? "" : m.id, stage().ordinal(), Math.min(stageTicks(), n), n);
        placeParts(parts);
    }

    public double ground(double x, double z, double near) {
        return ground(level(), x, z, near);
    }

    /** Did this blow meet that spot? Arrows by the line they fly, a player's weapon by where they look, anyone else by how close they are. */
    public final boolean meets(DamageSource source, Vec3 spot, double radius) {
        Entity direct = source.getDirectEntity();
        if (direct == null) return false;
        if (direct instanceof Projectile || direct != source.getEntity()) {
            Vec3 v = direct.getDeltaMovement(), at = direct.getBoundingBox().getCenter();
            return v.lengthSqr() < 0.01 ? at.distanceTo(spot) < radius + 0.4 : off(at.subtract(v), at.add(v.normalize().scale(4)), spot) < radius;
        }
        if (!(direct instanceof LivingEntity by)) return false;
        Vec3 eye = by.getEyePosition();
        double far = eye.distanceTo(spot);
        if (far > 5.5 + radius) return false;
        return by instanceof Player ? off(eye, eye.add(by.getViewVector(1).scale(far + 1)), spot) < radius : far < 3.6 + radius;
    }

    /** How far this point is from the line between two others. */
    public static double off(Vec3 a, Vec3 b, Vec3 p) {
        Vec3 d = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(d) / Math.max(1.0E-6, d.lengthSqr()), 0, 1);
        return a.add(d.scale(t)).distanceTo(p);
    }

    /** Whether its blows go up a tower somebody has built themselves. Not for those who get up there anyway, or do not care. */
    protected boolean reachesUp() {
        return true;
    }

    /** How high the tower under these feet is, 0 = none. */
    protected double tower(Vec3 feet) {
        return Sunk.tower(level(), feet);
    }

    /** The moves that go for people where they really are, however high up that is. */
    protected java.util.Set<String> high() {
        return java.util.Set.of();
    }

    /** Is it doing one of those? */
    public final boolean aimsUp() {
        return move() != null && high().contains(move().id);
    }

    /** Has this one built a tower, and stands on it? Asked while a move is chosen, when they count as standing at its foot. */
    public final boolean towers(@Nullable LivingEntity e) {
        return e != null && reachesUp() && (lofty.contains(e.getId()) || tower(e.position()) > 0);
    }

    final java.util.Set<Integer> lofty = new java.util.HashSet<>();

    /** The top of what can be stood on here, looking from a little above to a few blocks below. */
    public static double ground(Level level, double x, double z, double near) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(near + 1.4), low = Mth.floor(near) - 4; y >= low; y--) {
            BlockState s = level.getBlockState(p.set(Mth.floor(x), y, Mth.floor(z)));
            if (s.isAir()) continue;
            VoxelShape shape = s.getCollisionShape(level, p);
            if (!shape.isEmpty()) return y + shape.max(Direction.Axis.Y);
        }
        return near;
    }

    /** A foot has come down here: dust and a thud. */
    protected final void foot(int leg, Vec3 at, double force) {
        if (!level().isClientSide) return;
        BlockState s = level().getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z));
        double heavy = heavy();
        if (!s.isAir()) for (int i = 0; i < 1 + (int) (force * 6 * heavy); i++)
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y + 0.1, at.z, (random.nextDouble() - 0.5) * 0.3 * heavy, 0.12, (random.nextDouble() - 0.5) * 0.3 * heavy);
        level().playLocalSound(at.x, at.y, at.z, footfall(), getSoundSource(), (0.5F + (float) force * 0.9F) * (float) heavy, (0.62F + random.nextFloat() * 0.12F) / (float) Math.sqrt(heavy) * 0.8F, false);
    }

    public void rouse() {
        phase();                                                 // makes its moves, the first time
        entityData.set(ASLEEP, false);
        showBar(true);
        showProgress();
        roused();
        startMove(waking());
    }

    /** Everyone is gone: whole again, the room as it was, asleep at home. */
    protected void settle() {
        alone = outside = homing = 0;
        endMove();
        stopFlying();
        fades(true);
        mess.restore(level());
        setHealth(getMaxHealth());
        settled();
        entityData.set(ASLEEP, true);
        Vec3 m = bed();
        moveTo(m.x, m.y, m.z, getYRot(), 0);
        setPhase(0);
    }

    /** Where it sleeps, if not in the very middle. */
    protected Vec3 bed() {
        return middle();
    }

    // ------------------------------------------------------------------ moving

    /**
     * Runs toward a point. It gathers speed, cannot turn tightly at a gallop, and when the point is far round to the side
     * it digs in and slides on the way it was going while the body comes about. Returns how far there is left.
     */
    public double run(Vec3 to, double speed, double turn) {
        ran = true;
        Vec3 goal = to;
        to = round(to);
        float gap = Math.abs(gap(to));
        double fast = Math.min(1, pace / 0.65);
        turnTo(to, (float) (turn * (1 - 0.4 * fast)));
        pace = Mth.lerp(speed > pace ? 0.1 : 0.16, pace, speed * (gap > 100 ? 0.3 : gap > 50 ? 0.65 : 1));
        boolean skids = gap > 55 && slide.length() > 0.28;
        slide = slide.lerp(forward().scale(pace), skids ? 0.1 : 0.3);
        if (skids && tickCount % 2 == 0) burst(soil(), position().add(0, 0.1, 0), 8, 0.7, 0.1);
        return goal.subtract(position()).horizontalDistance();
    }

    /** How wide it is where it might catch on something, for finding its way; 0 = it goes through things or never meets any. */
    protected double girth() {
        return 0;
    }

    private int dodge;

    /** If something solid stands between it and where it is going, a point past the nearer side of that instead. */
    private Vec3 round(Vec3 to) {
        double wide = girth();
        if (wide <= 0) return to;
        Vec3 d = to.subtract(position()).multiply(1, 0, 1);
        double far = d.length();
        if (far < 1.5) return to;
        d = d.scale(1 / far);
        double look = Math.min(far, 5 + 9 * pace);
        if (free(d, look, wide)) {
            if (dodge != 0 && tickCount % 10 == 0) dodge = 0;
            return to;
        }
        for (int k = 1; k <= 7; k++) for (int s : dodge >= 0 ? new int[]{1, -1} : new int[]{-1, 1}) {
            Vec3 way = d.yRot((float) (s * k * 0.21));
            if (!free(way, look, wide)) continue;
            dodge = s;
            return position().add(way.scale(look + 2));
        }
        return to;
    }

    private boolean free(Vec3 way, double look, double wide) {
        Vec3 left = new Vec3(way.z, 0, -way.x);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (double at = 1; at <= look; at += 0.9) for (int s = -1; s <= 1; s++) {
            Vec3 q = position().add(way.scale(at)).add(left.scale(s * wide * 0.5));
            for (int up = 1; up <= 2; up++) if (!level().getBlockState(p.set(Mth.floor(q.x), Mth.floor(getY() + up + 0.2), Mth.floor(q.z))).getCollisionShape(level(), p).isEmpty()) return false;
        }
        return true;
    }

    /** Goes backward, or backward and to one side, with its face to this: for making room. Returns how far off it is. */
    public double back(Vec3 from, double speed, double turn) {
        ran = true;
        turnTo(from, (float) turn);
        lookAt = from;
        Vec3 way = forward().scale(-1), out = position().subtract(middle()).multiply(1, 0, 1);
        if (out.length() > reach() - 4 && out.dot(way) > 0) {     // the wall is behind it: along that instead
            Vec3 along = new Vec3(-out.z, 0, out.x).normalize();
            way = along.scale(along.dot(way) >= 0 ? 1 : -1).add(out.normalize().scale(-0.25)).normalize();
        }
        pace = Mth.lerp(0.16, pace, speed);
        slide = slide.lerp(way.scale(pace), 0.25);
        return from.subtract(position()).horizontalDistance();
    }

    private int crowded;

    // ------------------------------------------------------------------ ground that changes for a while

    private record Brief(BlockState was, BlockState now, int until) { }

    private final java.util.Map<BlockPos, Brief> brief = new java.util.HashMap<>();

    /** Turns one block into another for so many ticks. Longer if it is one already. */
    public final void brief(BlockPos at, BlockState to, int ticks) {
        BlockPos p = at.immutable();
        Brief b = brief.get(p);
        if (b == null || level().getBlockState(p) != b.now) {          // new, or something else has been put there since
            b = new Brief(level().getBlockState(p), to, tickCount + ticks);
            mess.quiet(level(), p, to);
        }
        brief.put(p, new Brief(b.was, b.now, tickCount + ticks));
    }

    /** The top of the floor for this far round here, for so many ticks. Only whole blocks, and only those one could stand on. */
    public final void spreads(Vec3 at, double r, BlockState to, int ticks) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -Mth.ceil(r); x <= Mth.ceil(r); x++) for (int z = -Mth.ceil(r); z <= Mth.ceil(r); z++) {
            if (Math.hypot(Mth.floor(at.x) + x + 0.5 - at.x, Mth.floor(at.z) + z + 0.5 - at.z) > r + (random.nextDouble() - 0.5) * 0.7) continue;
            p.set(Mth.floor(at.x) + x, Mth.floor(ground(Mth.floor(at.x) + x + 0.5, Mth.floor(at.z) + z + 0.5, at.y + 0.2) - 0.01), Mth.floor(at.z) + z);
            BlockState s = level().getBlockState(p);
            if (spares(s) || s == to && !brief.containsKey(p)) continue;            // somebody else's, who will take it away again
            if (brief.containsKey(p) || s.isCollisionShapeFullBlock(level(), p) && !s.hasBlockEntity() && level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()) brief(p, to, ticks + random.nextInt(20));
        }
    }

    /** One of those comes apart before its time, and what was there is there again. False if this is none of them. */
    public final boolean breaks(BlockPos at) {
        Brief b = brief.get(at);
        if (b == null || level().getBlockState(at) != b.now) return false;
        brief.remove(at);
        level().levelEvent(2001, at, net.minecraft.world.level.block.Block.getId(b.now));
        level().setBlock(at, b.was, 2 | 16);
        return true;
    }

    /** What stands on the floor and is not a part of it. */
    protected boolean spares(BlockState s) {
        return false;
    }

    private void fades(boolean all) {
        if (!brief.isEmpty()) brief.entrySet().removeIf(e -> {
            Brief b = e.getValue();
            if (!all && tickCount < b.until) return false;
            if (level().getBlockState(e.getKey()) == b.now) level().setBlock(e.getKey(), b.was, 2 | 16);
            return true;
        });
    }


    /** Is someone right in its face? Then it backs off to this distance before it does anything else. */
    protected final boolean givesGround(Vec3 prey, double near, double to, double speed) {
        double far = prey.subtract(position()).horizontalDistance();
        if (far < near) crowded = Math.max(crowded, 26);
        if (crowded <= 0) return false;
        crowded--;
        if (far > to) crowded = 0;
        back(prey, speed, 7);
        return true;
    }

    /** Round this point at a distance, body along the circle, eyes on the middle; the other way round now and then. */
    public void prowl(Vec3 prey, double radius, double speed, double turn) {
        if (givesGround(prey, radius * 0.55, radius * 0.95, Math.max(0.24, speed))) return;
        Vec3 out = position().subtract(prey).multiply(1, 0, 1);
        double far = out.length();
        out = far < 0.1 ? forward() : out.scale(1 / far);
        int way = tickCount / 160 % 2 == 0 ? 1 : -1;
        double a = Math.atan2(out.z, out.x) + way * 0.75, r = Mth.clamp(far + (radius - far) * 0.6, 3, 18);
        run(inside(prey.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.5), far > radius * 1.8 ? speed * 1.8 : speed, turn);
        lookAt = prey;
    }

    /** Off the ground, or back on it. In the air it goes only where {@link #fly} takes it and keeps the way it has. */
    public void aloft(boolean up) {
        aloft = up;
        noPhysics = up;
        setNoGravity(up);
        if (!up) wind = Vec3.ZERO;
        else slide = dash = Vec3.ZERO;
    }

    public boolean aloft() {
        return aloft;
    }

    /** The way it has in the air. */
    public Vec3 wind() {
        return wind;
    }

    public void wind(Vec3 to) {
        wind = to;
    }

    /**
     * Flies toward a point. It keeps the way it has and bends it round, no tighter than turn (degrees a tick), so it comes
     * round in a curve and overshoots like something with mass. Returns how far there is left.
     */
    public double fly(Vec3 to, double speed, double turn) {
        ran = true;
        Vec3 want = to.subtract(position());
        double far = want.length(), now = wind.length();
        if (far < 0.05) return far;
        want = want.scale(1 / far);
        double pace = Mth.lerp(0.09, now, Math.min(speed, 0.1 + far * 0.2));
        if (now < 0.03) wind = want.scale(pace);
        else {
            Vec3 way = wind.scale(1 / now);
            double off = Math.acos(Mth.clamp(way.dot(want), -1, 1)), most = Math.toRadians(turn * (1 + 0.8 * Math.max(0, 0.4 - now)));
            if (off > most) {
                Vec3 side = want.subtract(way.scale(want.dot(way)));
                side = side.lengthSqr() < 1.0E-5 ? new Vec3(-way.z, 0, way.x) : side.normalize();
                want = way.scale(Math.cos(most)).add(side.scale(Math.sin(most)));
            }
            wind = want.normalize().scale(pace);
        }
        return far;
    }

    /** Stays about here in the air, drifting. */
    public void hover(Vec3 at) {
        ran = true;
        wind = wind.scale(0.86).add(at.subtract(position()).scale(0.022));
        if (wind.length() > 0.5) wind = wind.scale(0.5 / wind.length());
    }

    private void glide() {
        if (!ran) wind = wind.scale(0.94);
        Vec3 out = position().add(wind).subtract(middle()).multiply(1, 0, 1);
        double over = out.length() - reach();
        if (over > 0) wind = wind.subtract(out.normalize().scale(Math.min(over, 0.5)));
        if (getY() + wind.y < middle().y + 0.2) wind = new Vec3(wind.x, Math.max(wind.y, middle().y + 0.2 - getY()), wind.z);
        setPos(position().add(wind));
        setDeltaMovement(Vec3.ZERO);
    }

    public void dash(Vec3 flat) {
        dash = flat;
    }

    public double pace() {
        return pace;
    }

    public void stopFlying() {
        aloft(false);
    }

    /** Carries it along an arc, for a leap: call every tick with p from 0 to 1, and {@link #lands} when it is over or broken off. */
    public final void arc(Vec3 from, Vec3 to, double p, double high) {
        held = true;
        setNoGravity(true);
        Vec3 at = from.lerp(to, p);
        setPos(at.x, Mth.lerp(p, from.y, middle().y) + high * 4 * p * (1 - p), at.z);
        setDeltaMovement(Vec3.ZERO);
    }

    public final void lands() {
        setNoGravity(false);
    }

    /** How far it still has to turn to face this, in degrees; + is to its right. */
    public float gap(Vec3 at) {
        return Mth.wrapDegrees((float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90F - getYRot());
    }

    /** How far its head is turned from its body. */
    protected float glance() {
        return glance;
    }

    /** Does somebody who stands here stand in its arena? The same on both sides. */
    public final boolean within(Vec3 feet) {
        Vec3 d = feet.subtract(middle());
        return d.horizontalDistance() < arena() + 1 && Math.abs(d.y) < 16;
    }

    public Vec3 middle() {
        BlockPos h = home != null || !level().isClientSide ? home : entityData.get(HOME).orElse(null);
        return h == null ? position() : Vec3.atBottomCenterOf(h);
    }

    @Override
    protected Vec3 roomMiddle() {
        return middle();
    }

    @Override
    protected double roomSize() {
        return arena();
    }

    public Vec3 inside(Vec3 at, double edge) {
        Vec3 d = at.subtract(middle()).multiply(1, 0, 1);
        if (d.length() > reach() - edge) d = d.normalize().scale(reach() - edge);
        return new Vec3(middle().x + d.x, middle().y, middle().z + d.z);
    }

    // ------------------------------------------------------------------ state

    public boolean asleep() {
        return entityData.get(ASLEEP);
    }

    protected final void asleep(boolean on) {
        entityData.set(ASLEEP, on);
    }

    /** False for the lesser of two bodies ({@link Paired}). */
    public boolean leads() {
        return true;
    }

    public int side() {
        return entityData.get(SIDE);
    }

    public void side(int side) {
        entityData.set(SIDE, side);
    }

    @Override
    protected boolean sheltered() {
        return asleep();
    }

    @Override
    public boolean touches(AABB box) {
        if (super.touches(box)) return true;
        for (BossPart p : parts) if (p.getBoundingBox().intersects(box)) return true;
        return false;
    }

    @Override
    protected double roomWide() {
        return arena() + 2;
    }

    @Override
    protected boolean fights() {
        return !asleep() && !peaceful();
    }

    @Override
    public List<LivingEntity> rivals() {
        Vec3 c = middle();
        List<LivingEntity> all = new ArrayList<>();
        for (Player p : level().players()) if (p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(c) < (arena() + 14) * (arena() + 14)) all.add(p);
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && !target.isRemoved() && !all.contains(target)) all.add(target);
        return all;
    }

    /** What flies up from under its feet. */
    public ParticleOptions soil() {
        BlockState s = level().getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ()));
        return new BlockParticleOption(ParticleTypes.BLOCK, s.isAir() ? net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState() : s);
    }

    /** Darts of light in a ring; lift is how much of it goes up. */
    public void darts(ParticleOptions kind, Vec3 at, int count, double speed, double lift) {
        if (!(level() instanceof ServerLevel l)) return;
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * (i + random.nextDouble() * 0.7) / count;
            IGoByJake.quicreate.boss.entity.Harm.puffs(l, kind, at, 0, new Vec3(Math.cos(a), lift * (0.3 + random.nextDouble()), Math.sin(a)), speed * (0.7 + random.nextDouble() * 0.6));
        }
    }

    /**
     * Pulls at people a little, this tick. Call it on both sides: a player's own game moves the player, so that they can still
     * walk against it; the server moves everybody else.
     */
    protected final void tugs(java.util.function.Function<LivingEntity, Vec3> how) {
        for (LivingEntity e : level().isClientSide ? level().players() : challengers()) {
            if (level().isClientSide ? !((Player) e).isLocalPlayer() || e.isSpectator() || ((Player) e).getAbilities().flying : e instanceof Player) continue;
            Vec3 by = how.apply(e);
            if (by != null) e.setDeltaMovement(e.getDeltaMovement().add(by));
        }
    }

    /**
     * Whoever it has hold of goes where its hand goes. Call it on both sides every tick: a player's own game moves the player, so that it
     * is smooth; the server moves everybody else.
     */
    protected final void carries(LivingEntity e, Vec3 at) {
        if (!e.isAlive()) return;
        e.fallDistance = 0;
        Toss.forget(e);
        if (level().isClientSide ? !(e instanceof Player p && p.isLocalPlayer()) : e instanceof Player) return;
        e.setPos(at.x, Math.max(getY() + 0.05, at.y - e.getBbHeight() * 0.35), at.z);
        e.setDeltaMovement(Vec3.ZERO);
    }

    // ------------------------------------------------------------------ entity plumbing

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) for (int i = 0; i < parts.length; i++) if (parts[i] != null) parts[i].setId(id + i + 1);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(7);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ASLEEP, true);
        entityData.define(HOME, java.util.Optional.empty());
        entityData.define(SIDE, 1);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putBoolean("Asleep", asleep());
        tag.put("Changed", mess.save());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) home = NbtUtils.readBlockPos(tag.getCompound("Home"));
        entityData.set(ASLEEP, !tag.contains("Asleep") || tag.getBoolean("Asleep"));
        mess.load(level(), tag.getList("Changed", Tag.TAG_COMPOUND));
        stopFlying();
    }
}
