package IGoByJake.quicreate.boss.dredge;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.entity.Mote;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Dredge: a foundry machine grown into a snake, living in the lava under a basalt crust. It sleeps until someone
 * walks out over it. Ordinary health, any weapon; the art is reaching it. The moves are in {@link DredgeMoves}.
 */
public class Dredge extends PhasedBoss {
    /** What it spits over its old holes: hard enough to stop its own drill. */
    public static final net.minecraft.world.level.block.Block SLAG = Blocks.POLISHED_BLACKSTONE;
    public static final int NO_BEAM = 0, AIMING = 1, FIRING = 2;
    private static final EntityDataAccessor<Integer> BEAM = SynchedEntityData.defineId(Dredge.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> BEAM_AT = SynchedEntityData.defineId(Dredge.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> EYES = SynchedEntityData.defineId(Dredge.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(Dredge.class, EntityDataSerializers.BOOLEAN);
    /** How far from the middle it fights. */
    public static final double ARENA = 26, WAKES_AT = 13;
    /** The deepest its head goes under the floor. The lava below the crust need only be six blocks deep. */
    public static final double DEEPEST = 4.6;

    public final SerpentBody body = new SerpentBody();
    private final SerpentPart[] parts = new SerpentPart[SerpentBody.SEGMENTS];

    private BlockPos home;
    /** What was there before it broke or plugged it, to be put back. */
    private final Map<BlockPos, BlockState> changed = new LinkedHashMap<>();
    /** Middles of open holes. */
    final List<Vec3> holes = new ArrayList<>();
    Vec3 heading = new Vec3(0, 1, 0);
    /** Where it is going to come down or up. */
    public Vec3 spot = Vec3.ZERO;
    Vec3 looking = new Vec3(0, 0, 1);
    @Nullable
    Vec3 lookAt;
    /** Where its nose points while it only follows its way, and how much of that shows: all of it, unless its eyes are on something. Now and a tick ago, on both sides. */
    private Vec3 nose = new Vec3(0, 1, 0), noseO = nose, noseAt;
    private float follows = 1, followsO = 1;
    private double pace;
    private int alone, sinceHole;
    /** Dives since it last flew. */
    int dives;
    DredgeMoves moves;

    public Dredge(EntityType<? extends Dredge> type, Level level) {
        super(type, level);
        for (int i = 0; i < parts.length; i++) parts[i] = new SerpentPart(this, i == parts.length - 1 ? 1.1F : 1.45F);
        setId(getId());
        noPhysics = true;
        setNoGravity(true);
        xpReward = 400;
        barColour(net.minecraft.world.BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 6);
    }

    /** Puts it to sleep under this floor (the block just above the crust, in the middle). */
    public static Dredge lay(ServerLevelAccessor level, BlockPos home) {
        Dredge boss = Bosses.DREDGE.get().create(level.getLevel());
        boss.home = home.immutable();
        boss.moveTo(home.getX() + 0.5, home.getY() - DEEPEST - 1, home.getZ() + 0.5, 0, 0);
        level.addFreshEntity(boss);
        return boss;
    }

    // ------------------------------------------------------------------ what it is made of

    @Override
    protected List<BossPhase<?>> createPhases() {
        moves = new DredgeMoves(this);
        breakers("snap");
        return List.of(new Stretch("hunt", 0.8), new Stretch("overheat", 0.55), new Stretch("meltdown", -1));
    }

    @Override
    protected List<BossMove<?>> createScripted() {
        return moves.all();
    }

    @Override
    protected boolean flanked() {
        return false;
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return asleep() || under() || centre().y > floor() + 7 ? null : moves.lash;
    }

    /** All three stretches share the moves; what changes is the order, the numbers and which ones are in it. */
    private final class Stretch extends BossPhase<Dredge> {
        private final double until;

        Stretch(String id, double until) {
            super(Dredge.this, id);
            this.until = until;
        }

        @Override
        public double until() {
            return until;
        }

        @Override
        public void enter() {
            if (!asleep() && !id.equals("hunt") && !under()) startMove(moves.overheat);
        }

        @Override
        public BossMove<?> choose() {
            return asleep() ? null : moves.after(lastMove());
        }

        @Override
        public void idle() {
            if (!asleep()) {
                coasts();
                return;
            }
            Vec3 c = middle();                                     // turning over in its sleep, now and then a sign of it above
            double a = tickCount * 0.05;
            swim(c.add(Math.cos(a) * 5, -6.5, Math.sin(a) * 5), 0.22, 6, 0.2);
            if (tickCount % 12 == 0) burst(ParticleTypes.LAVA, at(centre(), 0.1), 1, 0.4, 0);
        }
    }

    /** Has what it was charging gone off in its own mouth yet? It learns from that. */
    boolean choked;
    private int outside;

    // ------------------------------------------------------------------ ticking

    @Override
    protected void customServerAiStep() {
        phase();                                                 // makes its moves, the first time
        if (home == null) home = blockPosition();
        if (sinceHole > 0) sinceHole--;
        List<LivingEntity> near = rivals();
        if (asleep()) {
            showBar(false);
            for (LivingEntity e : near) {
                Vec3 d = e.position().subtract(middle());
                if (d.horizontalDistance() < WAKES_AT && Math.abs(d.y) < 8) {
                    rouse();
                    break;
                }
            }
        } else if (near.isEmpty() && !dying()) {
            if (++alone > 200) settle();
        } else {
            alone = 0;
            boolean here = near.stream().anyMatch(e -> e.position().subtract(middle()).horizontalDistance() < ARENA + 3);
            outside = here || dying() ? 0 : outside + 1;           // they stand on the bank and shoot: back into the lava with it
            if (outside > 240 && (under() || outside > 400)) settle();
        }
        Vec3 was = centre();
        steered = false;
        super.customServerAiStep();
        if (!asleep() && !dying() && !doing("thrash") && !isRemoved()) {      // it never stops between two things, and goes into the next as fast as it came out of the last
            double gone = centre().distanceTo(was);
            if (gone < 0.01 && !steered) coasts();
            else if (!steered) pace = Math.min(gone, 1.2);
        }
        if (!asleep() && !dying()) spitsOut();
        cools(false);
        if (!asleep() && !dying() && under() && !doing("breach") && tickCount % 2 == 0) wake(centre(), 1, tickCount % 4 == 0);          // you see where it is, always and only there
        entityData.set(EYES, lookAt != null);
        Vec3 want = lookAt != null ? lookAt.subtract(centre()) : heading;
        looking = turned(looking, want, doing("death") ? 30 : 16);
        setYRot((float) (Mth.atan2(-looking.x, looking.z) * Mth.RAD_TO_DEG));
        setXRot((float) (-Math.asin(Mth.clamp(looking.y, -1, 1)) * Mth.RAD_TO_DEG));
        yBodyRot = yHeadRot = getYRot();
    }

    /** A sleeper's bar is never shown, not even from so far away that it does not tick there. */
    @Override
    public void startSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
        showBar(!asleep());
        super.startSeenByPlayer(player);
    }

    public void rouse() {
        phase();                                                 // makes its moves, the first time
        entityData.set(ASLEEP, false);
        showBar(true);
        showProgress();
        dives = 0;
        island = null;
        startMove(moves.rise);
    }

    /** Everyone is gone: heals, mends the crust and goes back to sleep. */
    private void settle() {
        alone = outside = 0;
        choked = false;
        endMove();
        beam(NO_BEAM, null);
        entityData.set(ASLEEP, true);
        mend();
        setHealth(getMaxHealth());
        setPhase(0);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 c = centre();
        noseO = nose;
        followsO = follows;
        if (noseAt != null && c.distanceToSqr(noseAt) > 0.003) nose = turned(nose, c.subtract(noseAt), 48);
        noseAt = c;
        follows = Mth.clamp(follows + (entityData.get(EYES) || doing("thrash") || doing("death") ? -0.2F : 0.25F), 0, 1);
        if (level().isClientSide && doing("rise") && IGoByJake.quicreate.boss.client.Fanfare.stands(middle(), ARENA)) IGoByJake.quicreate.boss.client.Fanfare.begins(this, IGoByJake.quicreate.boss.client.Looks.CRUST, stage().ordinal(), stageTicks(), ROARS, this::centre);
        if (level().isClientSide) {
            aims = beam() == AIMING ? aims + 1 : 0;
            if (aims > 0) {
                Vec3 end = beamEnd();
                aimO = aims == 1 ? end : aimN;
                aimN = end;
            }
        }
        if (doing("thrash") && stage() == BossMove.Stage.ACTIVE) body.coil(c, c, floorHere(), tickCount, 1);
        else body.follow(c);
        for (int i = 0; i < parts.length; i++) {
            Vec3 p = body.at(i);
            parts[i].xo = parts[i].xOld = parts[i].getX();
            parts[i].yo = parts[i].yOld = parts[i].getY();
            parts[i].zo = parts[i].zOld = parts[i].getZ();
            parts[i].setPos(p.x, p.y - parts[i].getBbHeight() / 2, p.z);
        }
    }

    // ------------------------------------------------------------------ moving

    public Vec3 centre() {
        return position().add(0, 1, 0);
    }

    @Override
    protected Vec3 roomMiddle() {
        return middle();
    }

    @Override
    protected double roomSize() {
        return ARENA;
    }

    @Override
    protected boolean helpless() {
        return doing("thrash");
    }

    @Override
    protected double rim() {
        return ARENA - 0.5;
    }

    public Vec3 middle() {
        return home == null ? position() : Vec3.atBottomCenterOf(home);
    }

    /** The height one stands at. */
    public double floor() {
        return home == null ? getY() : home.getY();
    }

    private double floorHere() {
        return home != null ? floor() : getY();
    }

    /** As it comes in, in ticks after the crust breaks: its claws open; it turns to the nearest of you; roars; shuts them again, and is off. */
    public static final int OPENS = 11, TURNS = 20, ROARS = 27, SHUTS = 57;

    /** How long its head is in the air at the very end, on its own. */
    public static final int FALLS = 36;

    /** How far its head has gone over backwards by then, in degrees: from straight ahead, mouth first up, to thirty off straight down. */
    public static float flip(float ticks) {
        float u = Mth.clamp(ticks / FALLS, 0, 1);
        return 300 * (0.5F * u + 0.5F * u * u * (3 - 2 * u));
    }

    /** Below the crust, where nothing reaches it. */
    public boolean under() {
        return centre().y < floor() - 0.8;
    }

    public boolean asleep() {
        return entityData.get(ASLEEP);
    }

    /** a turned toward b by at most so many degrees. */
    static Vec3 turned(Vec3 a, Vec3 b, double most) {
        if (b.lengthSqr() < 1.0E-6) return a;
        a = a.normalize();
        b = b.normalize();
        double angle = Math.acos(Mth.clamp(a.dot(b), -1, 1)), step = Math.toRadians(most);
        if (angle <= step) return b;
        if (angle > 3.0) b = b.add(0.3, 0.2, 0.25).normalize();       // straight behind: any way round will do
        double s = Math.sin(angle);
        if (s < 1.0E-4) return b;
        return a.scale(Math.sin(angle - step) / s).add(b.scale(Math.sin(step) / s)).normalize();
    }

    /** Has it swum this tick, or was it put somewhere? */
    private boolean steered;

    /** Straight on as it was going, a little slower and slower. */
    private void coasts() {
        swim(centre().add(heading.scale(4)), Math.max(0.3, pace * 0.95), 6, 0);
    }

    /** Swims toward a point: gathers speed, turns only so tightly, and weaves as it goes. Returns how far is left. */
    double swim(Vec3 to, double speed, double turn, double weave) {
        steered = true;
        double bed = floor() - DEEPEST;
        if (!asleep() && under() && to.y < bed) to = new Vec3(to.x, bed, to.z);
        Vec3 way = to.subtract(centre());
        double left = way.length();
        if (left > 1.0E-3) {
            way = way.scale(1 / left);
            Vec3 side = way.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() > 1.0E-3) way = way.add(side.normalize().scale(Math.sin(tickCount * 0.24) * weave)).add(0, Math.sin(tickCount * 0.17) * weave * 0.35, 0);
            heading = turned(heading, way, turn);
        }
        heading = body.clear(centre(), heading, left, turn);
        pace = Mth.lerp(0.16, pace, speed);
        Vec3 step = heading.scale(pace);
        if (!asleep() && centre().y + step.y < bed) {                                    // along the bottom as fast as it came down
            Vec3 flat = heading.multiply(1, 0, 1);
            if (flat.length() < 0.2) flat = to.subtract(centre()).multiply(1, 0, 1);
            double down = bed - centre().y, on = Math.sqrt(Math.max(0, pace * pace - down * down));
            if (flat.length() > 0.2) step = flat.normalize().scale(on).add(0, down, 0);
        }
        glide(centre().add(step));
        return left;
    }

    /** Moves the head here. Going through the crust breaks it, wherever and whichever way. */
    void glide(Vec3 to) {
        Vec3 was = centre();
        double crust = floor() - 0.5, bed = floor() - DEEPEST;
        if (to.y < bed) {                                                               // it levels out along the bottom
            to = new Vec3(to.x, bed, to.z);
            if (heading.y < 0) heading = heading.add(0, -heading.y * 0.35, 0).normalize();
        }
        if (!asleep() && was.y < crust != to.y < crust && sinceHole == 0) {
            sinceHole = 6;
            burst(new Vec3(to.x, floor(), to.z), to.y > was.y);
        }
        setPos(to.x, to.y - 1, to.z);
        setDeltaMovement(Vec3.ZERO);
    }

    /** Over (or under) this point, at a height above the floor. */
    Vec3 at(Vec3 p, double up) {
        return new Vec3(p.x, floor() + up, p.z);
    }

    void pace(double p) {
        pace = p;
    }

    // ------------------------------------------------------------------ the crust

    private void set(BlockPos p, BlockState s) {
        changed.putIfAbsent(p.immutable(), level().getBlockState(p));
        level().setBlockAndUpdate(p, s);
    }

    /** Through the crust: a hole, flying stone, and pain for anyone on top of it. */
    private void burst(Vec3 at, boolean up) {
        double r = 1.9 + phaseIndex() * 0.25;
        drill(at, r, false);
        holes.add(at);
        say(SoundEvents.GENERIC_EXPLODE, 2F, 0.7F);
        say(SoundEvents.LAVA_POP, 3F, 0.5F);
        shake(true);
        burst(stone(), at.add(0, 0.4, 0), 90, 1.4, 0.4);
        burst(ParticleTypes.LAVA, at.add(0, 0.4, 0), 30, 1.2, 0);
        streaks(at.add(0, 0.5, 0), 18, 0.9, 0.55);
        boolean clears = up && !doing("stitch");                   // when it comes up to stay, it makes room for itself
        for (LivingEntity e : challengers()) {
            Vec3 d = e.position().subtract(at);
            if (Math.abs(d.y) > 3) continue;
            if (d.horizontalDistance() < r + 0.7) strike(e, up ? 12 : 8, outward(d).scale(0.7).add(0, up ? 0.95 : 0.5, 0));
            if (clears && d.horizontalDistance() < 8) shove(e, 0.7);
        }
    }

    /** What it has eaten away, and when that sets again. */
    private final Map<BlockPos, Integer> eaten = new LinkedHashMap<>();
    /** The middle of the rock it has left standing; null = there is none. */
    @Nullable
    Vec3 island;

    /** Eats the ground it goes over. It sets again, but not for a good while. */
    void eats(Vec3 at, double r) {
        int reach = Mth.ceil(r), y0 = Mth.floor(floor()) - 1;
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            BlockPos c = BlockPos.containing(at.x + x, y0, at.z + z);
            if (Vec3.atCenterOf(c).subtract(at).horizontalDistance() > r + (((c.getX() * 7 + c.getZ() * 13) & 3) - 1) * 0.25) continue;
            for (int y = 0; y <= 8; y++) {
                BlockPos p = c.above(y);
                if (!level().getBlockState(p).is(Bosses.DREDGE_BREAKS)) continue;
                if (random.nextInt(4) == 0) burst(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(p)), Vec3.atCenterOf(p).add(0, 0.6, 0), 5, 0.3, 0.3);
                set(p, Blocks.AIR.defaultBlockState());
                if (y == 0) eaten.put(p.immutable(), tickCount + 420 + random.nextInt(260));
            }
        }
    }

    /** The rock here is whole, whatever it did to it before. */
    void stands(Vec3 at, double r) {
        for (BlockPos p : List.copyOf(eaten.keySet())) {
            if (Vec3.atCenterOf(p).subtract(at).horizontalDistance() > r) continue;
            eaten.put(p, 0);
        }
        island = at;
        lasts = tickCount + 520;
    }

    private int lasts;

    private void cools(boolean all) {
        if (tickCount > lasts) island = null;
        if (eaten.isEmpty() || !all && tickCount % 3 != 0) return;
        eaten.entrySet().removeIf(e -> {
            if (!all && tickCount < e.getValue()) return false;
            BlockPos p = e.getKey();
            BlockState was = changed.get(p);
            if (was == null || !level().getBlockState(p).isAir()) return true;
            if (!all && centre().distanceToSqr(Vec3.atCenterOf(p)) < 9) return false;
            level().setBlockAndUpdate(p, was);
            changed.remove(p);
            if (!all && random.nextInt(3) == 0) burst(new Mote(0x4A4450, 2.2F, 18), Vec3.atCenterOf(p).add(0, 0.7, 0), 1, 0.2, 0.02);
            return true;
        });
    }

    /** Breaks what it can in a circle: the crust, or (above) only what stands on it. */
    void drill(Vec3 at, double r, boolean above) {
        int y0 = Mth.floor(floor()) + (above ? 0 : -1), y1 = Mth.floor(floor()) + 7, reach = Mth.ceil(r);
        BlockPos c = BlockPos.containing(at.x, y0, at.z);
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) {
            double far = Math.sqrt(x * x + z * z);
            if (far > r + (((x * 7 + z * 13) & 3) - 1) * 0.2) continue;          // a ragged edge
            for (int y = y0; y <= y1; y++) {
                BlockPos p = new BlockPos(c.getX() + x, y, c.getZ() + z);
                if (!level().getBlockState(p).is(Bosses.DREDGE_BREAKS)) continue;
                set(p, Blocks.AIR.defaultBlockState());
                if (y == Mth.floor(floor()) - 1) eaten.put(p, tickCount + 760 + random.nextInt(160));          // it does not stay a sieve for ever
            }
        }
    }

    /** Slag sets over open lava here. */
    void plug(Vec3 at) {
        BlockPos c = BlockPos.containing(at.x, floor() - 1, at.z);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            BlockPos p = c.offset(x, 0, z);
            if (x * x + z * z <= 10 && level().getBlockState(p).isAir() && Vec3.atCenterOf(p).subtract(middle()).horizontalDistance() < ARENA + 2) set(p, SLAG.defaultBlockState());
        }
        holes.removeIf(h -> h.subtract(at).horizontalDistance() < 2.5);
    }

    void mend() {
        changed.forEach((p, s) -> {
            if (level().isLoaded(p)) level().setBlockAndUpdate(p, s);
        });
        changed.clear();
        holes.clear();
        eaten.clear();
        island = null;
    }

    /** Kept on the crust, away from the rim. */
    Vec3 inside(Vec3 at) {
        Vec3 d = at.subtract(middle()).multiply(1, 0, 1);
        if (d.length() > ARENA - 3) d = d.normalize().scale(ARENA - 3);
        return new Vec3(middle().x + d.x, floor(), middle().z + d.z);
    }

    // ------------------------------------------------------------------ beam and effects

    void beam(int state, @Nullable Vec3 at) {
        entityData.set(BEAM, state);
        if (at != null) entityData.set(BEAM_AT, at.toVector3f());
    }

    public int beam() {
        return entityData.get(BEAM);
    }

    private Vec3 beamStart() {
        return centre().add(getLookAngle().scale(1.5));
    }

    /** Where the beam ends: the first thing in its way. */
    public Vec3 beamEnd() {
        Vec3 from = beamStart(), to = new Vec3(entityData.get(BEAM_AT)), way = to.subtract(from);
        if (way.lengthSqr() < 1.0E-4) return to;
        return level().clip(new ClipContext(from, to.add(way.normalize().scale(2)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getLocation();
    }

    /** So many ticks it aims before the beam comes; the strands that warn of it are pulled tight by then. */
    static final int AIMS = 17;
    /** Client: how long it has been aiming, and where at a tick ago. */
    private int aims;
    private Vec3 aimO = Vec3.ZERO, aimN = Vec3.ZERO;

    /** How far along with its aim, 0 to 1; below 0 when it is not aiming. */
    public float aimed(float partial) {
        return beam() != AIMING || aims == 0 ? -1 : Math.min(1, (aims - 1 + partial) / AIMS);
    }

    public Vec3 aimsAt(float partial) {
        return aimO.lerp(aimN, partial);
    }

    /** Hurts whoever is in the beam. */
    void scorch(float damage) {
        Vec3 from = beamStart(), end = beamEnd();
        for (LivingEntity e : challengers()) if (e.getBoundingBox().inflate(0.25).clip(from, end).isPresent() && e.hurt(damageSources().mobAttack(this), damage)) e.setSecondsOnFire(2);
        burst(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), end, 3, 0.1, 0.35);
        burst(ParticleTypes.LAVA, end, 1, 0.1, 0);
    }

    /** What is gathering in its mouth while it takes aim. */
    public Vec3 orb() {
        return centre().add(getLookAngle().scale(1.7));
    }

    /** The way its head points, for drawing it: along the way it goes, or at whatever it has its eyes on. */
    public Vec3 nose(float partial) {
        Vec3 eyes = getViewVector(partial);
        float k = Mth.lerp(partial, followsO, follows);
        if (k <= 0) return eyes;
        Vec3 way = noseO.lerp(nose, partial);
        way = way.lengthSqr() < 1.0E-3 ? nose : way.normalize();
        return k >= 1 ? way : turned(eyes, way, k * Math.toDegrees(Math.acos(Mth.clamp(eyes.dot(way), -1, 1))));
    }

    public Vec3 heading() {
        return heading;
    }

    /** How big that is, 0 to 1. Also for drawing it. */
    public double orbSize(float partial) {
        return doing("ball") && stage() == BossMove.Stage.WINDUP ? Mth.clamp((stageTicks() + partial - 6) / 40, 0, 1) : 0;
    }

    /** Has somebody just put something into it? */
    boolean popped() {
        return orbSize(0) > 0.1 && pops(orb(), 0.6 + orbSize(0) * 0.9) != null;
    }

    /** It goes off where it is, in its own face: that leaves it lying there. */
    void chokes() {
        Vec3 at = orb();
        say(SoundEvents.GENERIC_EXPLODE, 4F, 1.1F);
        say(SoundEvents.IRON_GOLEM_HURT, 3F, 0.6F);
        shake(true);
        burst(ParticleTypes.EXPLOSION, at, 4, 0.6, 0);
        burst(new Mote(0xFF6A20, 4F, 16), at, 60, 0.4, 0.5);
        streaks(at, 34, 1.1, 0.6);
        for (LivingEntity e : challengers()) if (e.position().distanceTo(at) < 3.4) strike(e, 6, outward(e.position().subtract(at)).scale(0.9).add(0, 0.4, 0));
        choked = true;
        spot = inside(position());
        beam(NO_BEAM, null);
        invulnerableTime = 0;
        super.hurt(damageSources().generic(), getMaxHealth() * 0.05F);
        if (!dying() && !isRemoved()) startMove(moves.thrash);
    }

    /** What it fired has come down here. */
    void crater(Vec3 at) {
        Vec3 on = at(at, 0);
        say(SoundEvents.GENERIC_EXPLODE, 5F, 0.6F);
        shake(true);
        burst(ParticleTypes.EXPLOSION, at, 6, 1.2, 0);
        burst(new Mote(0xFF6A20, 3.4F, 18), at, 60, 1, 0.4);
        burst(stone(), on.add(0, 0.5, 0), 120, 1.6, 0.5);
        streaks(on.add(0, 0.4, 0), 30, 1.1, 0.4);
        IGoByJake.quicreate.boss.entity.Field.ripple(this, on, 8, 18, 0xFF7A2A, 0);
        if (Math.abs(at.y - floor()) < 2.5 && at.subtract(middle()).horizontalDistance() < ARENA) {
            drill(on, 2.4, false);
            holes.add(on);
        }
        for (LivingEntity e : challengers()) {
            Vec3 d = e.position().subtract(at);
            if (d.length() < 4.4) strike(e, d.length() < 2.4 ? 13 : 8, outward(d).scale(1.1).add(0, 0.55, 0));
        }
    }

    static ParticleOptions stone() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState());
    }

    /** Darts of light flying out in a ring; lift is how much of it goes up. */
    void streaks(Vec3 at, int count, double speed, double lift) {
        if (!(level() instanceof ServerLevel l)) return;
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * (i + random.nextDouble() * 0.7) / count, up = lift * (0.3 + random.nextDouble());
            double s = speed * (0.7 + random.nextDouble() * 0.6);
            l.sendParticles(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), at.x, at.y, at.z, 0, Math.cos(a), up, Math.sin(a), s);
        }
    }

    /** Heat coming up through the crust over it, like bubbles over a fish. Embers only when it is the real thing. */
    void wake(Vec3 below, int strength, boolean embers) {
        Vec3 at = new Vec3(below.x, floor() + 0.05, below.z);
        if (at.subtract(middle()).horizontalDistance() > ARENA + 1) return;
        burst(new Mote(0x4A4450, 2.4F, 16), at.add(0, 0.3, 0), 1 + strength / 2, 0.35, 0.05);
        burst(new Mote(0xFF7A2A, 2.6F, 14), at.add(0, 0.2, 0), 3 + strength, 0.45, 0.06);
        burst(stone(), at, 3, 0.4, 0.05);                          // the crust jumps a little as it passes
        if (embers) {
            burst(new Mote(0xFFC05A, 2F, 18), at.add(0, 0.4, 0), 3 + strength, 0.35, 0.12);
        }
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return (doing("thrash")) && stage() == BossMove.Stage.ACTIVE ? centre().add(0, 1.9, 0) : null;
    }

    /** Whoever falls down a hole comes straight up again, hurt, and beside it. */
    private void spitsOut() {
        for (LivingEntity e : rivals()) {
            if (e.getY() > floor() - 0.7 || e.getY() < floor() - 9 || e.getDeltaMovement().y > 0.3 || e.position().subtract(middle()).horizontalDistance() > ARENA + 4) continue;
            Vec3 hole = middle();
            double best = 1.0E9;
            for (Vec3 h : holes) if (h.subtract(e.position()).horizontalDistance() < best) {
                best = h.subtract(e.position()).horizontalDistance();
                hole = h;
            }
            Vec3 off = e.position().subtract(hole).multiply(1, 0, 1), in = middle().subtract(hole).multiply(1, 0, 1);
            Vec3 way = island != null && e.position().subtract(island).horizontalDistance() < 16 ? outward(island.subtract(e.position())) : off.length() > 0.6 ? off.normalize() : outward(in);
            e.hurt(damageSources().lava(), 5);
            e.clearFire();
            e.setSecondsOnFire(2);
            e.fallDistance = 0;
            e.teleportTo(e.getX(), floor() - 0.4, e.getZ());
            IGoByJake.quicreate.boss.entity.Harm.shove(e, way.scale(0.5).add(0, 1.05, 0));
            burst(ParticleTypes.LAVA, at(e.position(), 0.2), 14, 0.5, 0);
            say(SoundEvents.LAVA_POP, 2F, 0.6F);
        }
    }

    void roar() {
        say(SoundEvents.ENDER_DRAGON_GROWL, 3.5F, 0.6F);
        say(SoundEvents.WARDEN_ROAR, 2.5F, 0.7F);
        shake(true);
    }

    static Vec3 outward(Vec3 d) {
        Vec3 f = d.multiply(1, 0, 1);
        return f.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : f.normalize();
    }

    // ------------------------------------------------------------------ being hurt


    @Override
    protected boolean sheltered() {
        if (asleep()) return true;
        if (!under()) return false;
        for (SerpentPart p : parts) if (p.getBoundingBox().maxY > floor() + 0.1) return false;      // whatever of it is out of the ground can be hurt
        return true;
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean shot = !level().isClientSide && orbSize(0) > 0.1 && source.getEntity() instanceof LivingEntity && source.getDirectEntity() != null && source.getDirectEntity().getBoundingBox().getCenter().distanceTo(orb()) < 4.5;
        boolean hit = super.hurt(source, amount);
        if (shot && !dying() && !isRemoved() && doing("ball")) {
            invulnerableTime = 0;
            chokes();
        }
        return hit;
    }

    @Override
    public boolean touches(AABB box) {
        if (super.touches(box)) return true;
        for (SerpentPart p : parts) if (p.getBoundingBox().intersects(box)) return true;
        return false;
    }

    @Override
    protected void beaten() {
        beam(NO_BEAM, null);
        startMove(moves.death);
    }

    /** That was all of it. What it had in it lies here. */
    void end(Vec3 leaves) {
        setPos(leaves.x, leaves.y, leaves.z);
        finish();
    }

    @Override
    protected double roomWide() {
        return ARENA + 2;
    }

    @Override
    protected boolean fights() {
        return !asleep();
    }

    @Override
    public List<LivingEntity> rivals() {
        Vec3 c = middle();
        List<LivingEntity> all = new ArrayList<>();
        for (Player p : level().players()) if (p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(c) < (ARENA + 16) * (ARENA + 16)) all.add(p);
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && !target.isRemoved() && !all.contains(target)) all.add(target);
        return all;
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
    public void travel(Vec3 input) {
        // it goes where its moves put it
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(40);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BEAM, NO_BEAM);
        entityData.define(BEAM_AT, new Vector3f());
        entityData.define(ASLEEP, true);
        entityData.define(EYES, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putBoolean("Asleep", asleep());
        ListTag list = new ListTag();
        changed.forEach((p, s) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("P", p.asLong());
            t.put("S", NbtUtils.writeBlockState(s));
            list.add(t);
        });
        tag.put("Changed", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Home")) home = NbtUtils.readBlockPos(tag.getCompound("Home"));
        entityData.set(ASLEEP, !tag.contains("Asleep") || tag.getBoolean("Asleep"));
        changed.clear();
        for (Tag t : tag.getList("Changed", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            changed.put(BlockPos.of(c.getLong("P")), NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), c.getCompound("S")));
        }
    }
}
