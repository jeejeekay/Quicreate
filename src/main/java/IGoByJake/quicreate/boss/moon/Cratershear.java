package IGoByJake.quicreate.boss.moon;

import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.Act;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.LairMove;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.core.Quarry;
import IGoByJake.quicreate.boss.entity.Field;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Pack;
import IGoByJake.quicreate.boss.entity.Prop;
import IGoByJake.quicreate.boss.entity.Shot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Cratershear: an antlion as long as a dune worm, in a crater on the Moon, that has been living on crabs. It never leaves the
 * ground altogether: it is wherever its hole is. Close by it throws you off, again and again, and steel does little to it, so you
 * keep your distance: arrows, and the little moon it makes between the points of its jaws. The first time it leaves them open: an
 * arrow into it and it goes off in its face, and down it comes. After that it keeps them shut over it. Strike the moon when it
 * comes for you and it goes back to it, with the same end; and after the first time it parries it once.
 *
 * It is pearl, whatever it does. The small lights along it are what to watch: before anything big every colour there is runs down
 * them, faster and faster; before anything small they flash.
 */
public class Cratershear extends Quarry {
    /** Where the move under way is aimed, from the middle of the crater. */
    private static final EntityDataAccessor<Vector3f> SPOT = SynchedEntityData.defineId(Cratershear.class, EntityDataSerializers.VECTOR3);
    /** Where its hole is, and how high above that whoever it is after stands. */
    private static final EntityDataAccessor<Float> HIGH = SynchedEntityData.defineId(Cratershear.class, EntityDataSerializers.FLOAT);
    /** The whole crater, up to the rim. */
    public static final double ARENA = 20;
    /** What it is fed on. The crab is Cataclysm's own; where that is not there, there is none. */
    public static String meal = "cataclysm:amethyst_crab";
    private static final String MEAL = "quicreate.meal";
    /** How near is too near, and how long before it does it again. */
    private static final double CLOSE = 5.4;
    private static final int AGAIN = 40;
    /** Its moon leaves slowly, and is this much faster every tick it flies, up to so much; and it bends after you by this much a tick. */
    private static final double SETS_OFF = 0.4, GAINS = 0.04, FASTEST = 1.6;
    private static final double BENDS = 5;
    /** What the crab it eats is made of, light to dark. */
    private static final int[] AMETHYST = {0xE6D2FF, 0xB07CFF, 0x8A5CD0};

    public final ShearBody body = new ShearBody();
    private final ShearBody.Frame frame = new ShearBody.Frame();
    /** How high the sand is heaped round its hole. */
    private double heap, heapO;
    @Nullable
    private Shot orb;
    private double quick;
    /** It has had one of them back already: from now on it returns each one this often. */
    private boolean learned;
    /** It has had one shot out of its jaws: from now on it keeps them shut. */
    private boolean wary, parried;
    private int returns, since, flung = -99;

    public Cratershear(EntityType<? extends Cratershear> type, Level level) {
        super(type, level, 0xDDEBFF);
        barColour(BossEvent.BossBarColor.WHITE);
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.ARMOR, 2);
    }

    // ------------------------------------------------------------------ body

    @Override
    protected boolean reachesUp() {
        return false;                                              // it gets up there itself
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SPOT, new Vector3f(0, 0, 6));
        entityData.define(HIGH, 0F);
    }

    /** Where it aims, from its hole. Told from the middle of the crater, not from the hole: that is somewhere else at once when it comes out of another. */
    public final Vec3 spot() {
        return new Vec3(entityData.get(SPOT)).add(middle()).subtract(position());
    }

    /** Aims at this place, on the ground there. */
    private void spot(Vec3 at) {
        entityData.set(SPOT, floor(at).subtract(middle()).toVector3f());
    }

    /** The floor and the slope round it. The spires that stand on them are not ground. */
    @Override
    public double ground(double x, double z, double near) {
        double base = home == null ? getY() : home.getY();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(base) + 8, low = Mth.floor(base) - 6; y >= low; y--) {
            BlockState s = level().getBlockState(p.set(Mth.floor(x), y, Mth.floor(z)));
            if (s.isAir() || s.is(Blocks.AMETHYST_BLOCK) && level().getBlockState(p.below()).is(Blocks.AMETHYST_BLOCK)) continue;
            VoxelShape shape = s.getCollisionShape(level(), p);
            if (!shape.isEmpty()) return y + shape.max(Direction.Axis.Y);
        }
        return near;
    }

    /** A direction, along the floor. */
    private Vec3 flat(Vec3 d) {
        Vec3 f = d.multiply(1, 0, 1);
        return f.lengthSqr() < 0.01 ? forward() : f.normalize();
    }

    private static final int HEAD = 0;
    private static final int[] BITS = {1, 2, 3, 4, 5, 6, 8};

    @Override
    protected BossPart[] createParts() {
        BossPart[] all = new BossPart[BITS.length + 1];
        all[HEAD] = new BossPart(this, 2.4F, 1.5F);
        for (int i = 0; i < BITS.length; i++) all[i + 1] = new BossPart(this, 1.7F, 1.6F);
        return all;
    }

    @Override
    protected void placeParts(BossPart[] parts) {
        if (!body.ready()) return;
        parts[HEAD].middle(body.now.head().add(body.now.way.scale(0.4)));
        for (int i = 0; i < BITS.length; i++) parts[i + 1].middle(body.now.spine[BITS[i]]);
    }

    /** One tick of its leap is two to three blocks: where frames come unevenly, 3 is too few, and it would stop and then jump. */
    @Override
    protected int ahead() {
        return 4;
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        body.floor = (x, z) -> ground(getX() + x, getZ() + z, getY()) - getY();
        body.pose(move, stage, t, n, asleep(), spot(), forward().scale(8).add(0, entityData.get(HIGH), 0), side(), tickCount);
        body.tick(position());
        heapO = heap;
        boolean away = move.equals("erupt") && (stage == 0 && t > 14 || stage == 1 && t < ShearBody.SHOWS);
        heap = Mth.lerp(0.2, heap, asleep() ? 0.12 : away ? 0 : move.equals("wake") && stage == 0 ? 0.2 : 0.5);
        if (level().isClientSide && !asleep() && random.nextInt(3) == 0) {
            Vec3 at = body.now.spine[1 + random.nextInt(6)];
            if (at.y > getY()) level().addParticle(new Mote(0xF4F0FF, 1.3F, 16), at.x + (random.nextDouble() - 0.5) * 1.8, at.y - 0.3, at.z + (random.nextDouble() - 0.5) * 1.8, 0, -0.03, 0);
        }
    }

    @Override
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready()) return;
        frame.between(body.before, body.now, partial);
        ShearBody.place(frame, age, out);
        double high = Mth.lerp(partial, heapO, heap);
        if (high > 0.05) Pieces.lifts(getPosition(partial), 0, 2.9, d -> high * Mth.clamp((2.9 - d) / 1.4, 0, 1), out);
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return body.ready() && doing("daze") && stage() == BossMove.Stage.ACTIVE ? body.now.head().add(0, 1.5, 0) : null;
    }

    @Override
    public ParticleOptions soil() {
        return new BlockParticleOption(ParticleTypes.BLOCK, StillCrater.other("ad_astra:moon_sand", Blocks.LIGHT_GRAY_CONCRETE_POWDER));
    }

    /** From one hole to another it goes under the ground: seen it is there at once, and not on its way through the sand to it. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
        if (new Vec3(lerpX, lerpY, lerpZ).distanceToSqr(position()) > 2) setPos(lerpX, lerpY, lerpZ);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(18);
    }

    @Override
    protected int turnWeight() {
        return 3;
    }

    @Override
    protected double arena() {
        return ARENA;
    }

    @Override
    protected double rim() {
        return 16.5;
    }

    @Override
    protected boolean helpless() {
        return doing("daze");
    }

    @Override
    protected boolean oneThing() {
        return true;
    }

    @Override
    protected double wakesAt() {
        return 9;
    }

    /** It is out of its reach that it throws people, and into the reach of its orb. */
    @Override
    protected double likes() {
        return 13.5;
    }

    @Override
    protected boolean flanked() {
        return false;                                              // it has no flank: see crowds()
    }

    @Override
    protected BossMove<?> waking() {
        return wake;
    }

    @Override
    protected BossMove<?> dies() {
        return death;
    }

    // ------------------------------------------------------------------ what it lives on

    /** Puts a crab over it, that minds its own business. */
    public void serve() {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel l)) return;
        meals().forEach(Mob::discard);
        Mob crab = Pack.creature(meal, l);
        if (crab == null) return;
        Vec3 at = middle();
        crab.moveTo(at.x, at.y, at.z, 200, 0);
        crab.yBodyRot = crab.yHeadRot = 200;
        crab.setNoAi(true);
        crab.setInvulnerable(true);
        crab.setPersistenceRequired();
        crab.addTag(MEAL);
        l.addFreshEntity(crab);
    }

    /** How far from the middle it goes: no further than what lives under it can see to. */
    private static final double STRAYS = 4;
    /** Where that is going, and how long it stands about first. */
    @Nullable
    private Vec3 amble;
    private int stands = 40;

    /** Until it is eaten it lives there: goes from one spot of the crater to another in its own time, stops, looks round. */
    private void grazes() {
        for (Mob crab : meals()) {
            if (stands > 0) {
                stands--;
                if (stands % 34 == 5) crab.yHeadRot = crab.yBodyRot + (random.nextFloat() - 0.5F) * 50;
                continue;
            }
            if (amble == null) amble = middle().add(new Vec3(STRAYS * Math.sqrt(random.nextDouble()), 0, 0).yRot(random.nextFloat() * 6.283F));
            if (scuttles(crab, amble, 0.075, 3.5F) < 0.6) {
                amble = null;
                stands = 50 + random.nextInt(110);
            }
        }
    }

    /** One tick of its way there, round and not on the spot. Returns how far there is left. */
    private double scuttles(Mob crab, Vec3 to, double speed, float turn) {
        Vec3 d = to.subtract(crab.position()).multiply(1, 0, 1);
        double far = d.length();
        if (far < 0.05) return 0;
        float by = Mth.wrapDegrees((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90 - crab.getYRot());
        crab.setYRot(crab.getYRot() + Mth.clamp(by, -turn, turn));
        crab.yBodyRot = crab.yHeadRot = crab.getYRot();
        double go = Math.min(far, speed * Mth.clamp(1.3 - Math.abs(by) / 70, 0.1, 1));
        Vec3 at = crab.position().add(Vec3.directionFromRotation(0, crab.getYRot()).scale(go));
        crab.setPos(at.x, ground(at.x, at.z, crab.getY()), at.z);
        return far;
    }

    public List<Mob> meals() {
        return level().getEntitiesOfClass(Mob.class, AABB.ofSize(middle(), 30, 20, 30), m -> m.getTags().contains(MEAL));
    }

    @Override
    protected void settled() {
        learned = wary = false;
        returns = since = 0;
        orb = null;
        if (cage != null) cage.over();
        caged = -999;
        amble = null;
        serve();
    }

    // ------------------------------------------------------------------ ticking

    @Override
    protected void customServerAiStep() {
        setNoGravity(true);
        noPhysics = true;
        if (!asleep()) rally();
        super.customServerAiStep();
        if (isRemoved()) return;
        setDeltaMovement(Vec3.ZERO);
        if (asleep()) grazes();
        if (asleep() || dying()) return;
        if (tickCount % 2 == 0) {
            Vec3 to = prey().subtract(position());
            entityData.set(HIGH, (float) Mth.clamp(to.y * 8 / Math.max(5, to.horizontalDistance()), -5, 8));
        }
        if (move() == null || doing("orb") || doing("watch") || doing("spray") && stage() == BossMove.Stage.WINDUP && stageTicks() < 11 || doing("wake") || stage() == BossMove.Stage.RECOVER && !doing("fling")) turnTo(prey(), 9);
        if (cage != null) cage.tick();
        crowds();
    }

    /** Somebody has come too close, and it is doing nothing that matters: off with them. */
    private void crowds() {
        if (tickCount < flung + AGAIN || !(move() == null || doing("watch") || doing("spray") || doing("orb") && stage() != BossMove.Stage.WINDUP || stage() == BossMove.Stage.RECOVER && !doing("daze") && !move().whole() && !doing("fling"))) return;
        for (LivingEntity e : rivals()) if (e.position().subtract(position()).horizontalDistance() < CLOSE && e.getY() > getY() - 4 && e.getY() < getY() + OVER - 0.4) {
            startMove(fling);
            return;
        }
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return asleep() ? null : fling;
    }

    // ------------------------------------------------------------------ the little moon

    /** Where it is held while it is being made: between the points of its jaws, or, if it does not trust anybody any more, right behind them. */
    public Vec3 cradle() {
        return side() > 0 ? body.now.tips() : body.now.mouth().lerp(body.now.tips(), 0.4);
    }

    /** Is there one being made just now? */
    public boolean cradles() {
        return doing("orb") && stage() == BossMove.Stage.WINDUP && body.ready();
    }

    /** While it is in the air. */
    private void rally() {
        if (orb == null) return;
        if (orb.isRemoved() || dying()) {
            orb = null;
            return;
        }
        boolean its = orb.owner() == this;
        if (its && doing("orb") && stage() == BossMove.Stage.WINDUP) return;
        quick = Math.min(its ? FASTEST : FASTEST * 1.25, quick + GAINS);
        if (its) {
            Vec3 v = orb.getDeltaMovement();
            if (v.lengthSqr() > 0.01) orb.steer(v.normalize().scale(quick));
            return;
        }
        Vec3 to = body.now.mouth().subtract(orb.middle());
        double far = to.length();
        if (far > 0.1) orb.steer(to.scale(quick / far));
        if (doing("bat") && !parried) {
            if (far < 3 || stage() == BossMove.Stage.ACTIVE && stageTicks() >= 3) parries();
        } else if (returns > 0 && !doing("daze") && !under() && far < quick * 7 + 3.5) {
            returns--;
            startMove(bat);
        } else if (far < 1.7) home();
    }

    /** Is it on its way from one hole to another? It cannot parry anything then. */
    private boolean under() {
        return (doing("leap") || doing("erupt")) && stage() == BossMove.Stage.ACTIVE;
    }

    /** Off the flat of its jaws, without a stop. */
    private void parries() {
        parried = true;
        quick = SETS_OFF * 1.6 + 0.06 * act();                     // that takes the speed out of it, but not all
        LivingEntity e = nearest();
        orb.turned(this, (e == null ? forward() : e.getBoundingBox().getCenter().subtract(orb.middle()).normalize()).scale(quick));
        orb.homes(e, BENDS);
        burst(new Mote(0xDDEBFF, 1.8F, 10, Mote.BLOOM), orb.middle(), 1, 0, 0);
        say(SoundEvents.SHIELD_BLOCK, 4F, 0.7F);
        say(SoundEvents.AMETHYST_BLOCK_RESONATE, 4F, 1.7F);
        shake(false);
    }

    /** An arrow has gone into it before it was done, right between its open jaws. It will not leave them open again. */
    private void chokes(@Nullable LivingEntity by) {
        if (orb == null) return;
        Vec3 at = orb.middle();
        Shot was = orb;
        orb = null;
        was.end(null);
        wary = true;
        goesOff(at, by);
    }

    /** What it has between its jaws goes off, and down it comes. */
    private void goesOff(Vec3 at, @Nullable LivingEntity by) {
        burst(ParticleTypes.FLASH, at, 1, 0, 0);                    // the rainbow is its own: see Shot.end
        say(SoundEvents.GENERIC_EXPLODE, 3F, 1.3F);
        shake(true);
        if (dying()) return;
        take(getMaxHealth() * 0.05F, by);
        if (!dying() && !isRemoved()) startMove(daze);
    }

    /** It lies there: its crystals go dark, and no blow comes any more where there is a mark for one. */
    @Override
    protected void drops() {
        super.drops();
        if (cage != null) cage.over();
    }

    /** Someone has struck it: back it goes. */
    @Override
    public boolean returned(Shot shot, LivingEntity by) {
        if (shot != orb) return false;
        if (shot.owner() != this) return true;
        if (doing("orb") && stage() == BossMove.Stage.WINDUP) {    // still in the making
            if (side() > 0 && stageTicks() > 8) chokes(by);
            return true;
        }
        quick = Math.max(0.9, quick * 1.2);                        // with all the speed it came with
        shot.turned(by, body.now.mouth().subtract(shot.middle()).normalize().scale(quick));
        burst(new Mote(0xFFFFFF, 3F, 7), shot.middle(), 14, 0.3, 0.3);
        level().playSound(null, shot.getX(), shot.getY(), shot.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, getSoundSource(), 2F, 0.7F);
        level().playSound(null, shot.getX(), shot.getY(), shot.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, getSoundSource(), 3F, 1.4F);
        return true;
    }

    /** It has it back, right between the jaws. */
    private void home() {
        if (orb == null) return;
        LivingEntity by = orb.owner();
        Vec3 at = body.now.mouth();
        Shot was = orb;
        orb = null;
        was.end(null);
        learned = true;
        goesOff(at, by);
    }

    // ------------------------------------------------------------------ being hurt

    /** Arrows do what they do anywhere; steel does half of it, until it lies there. */
    @Override
    protected float suffers(DamageSource source, float amount, @Nullable Vec3 from) {
        if (doing("wake")) return 0;
        if (doing("daze")) return amount * 1.6F;
        if (!shot(source)) return amount * 0.5F;
        if (doing("orb") && stage() == BossMove.Stage.WINDUP && side() > 0 && stageTicks() > 8 && orb != null && meets(source, orb.middle(), 1.5)) {
            chokes(source.getEntity() instanceof LivingEntity l ? l : null);
            return amount;
        }
        if (doing("erupt") && stage() == BossMove.Stage.ACTIVE && stageTicks() >= ShearBody.SHOWS && stageTicks() < ShearBody.UP && meets(source, body.now.mouth(), 1.6)) {
            burst(soil(), position(), 40, 0.8, 0.3);                // right down its throat: it thinks better of it
            say(SoundEvents.RAVAGER_HURT, 3F, 0.5F);
            nextStage();
            return amount * 2;
        }
        return amount;
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected List<BossPhase<?>> createPhases() {
        breakers("snip");
        leads("fling", "orb", "spray", "gate");
        leads("gate", "snip", "leap");
        leads("snip", "gate", "spray");
        leads("erupt", "spray", "snip");
        leads("leap", "snip", "fling");
        leads("spray", "gate", "erupt");
        return List.of(new Act<>(this, "calm", 0.8, this::choose, () -> { }, () -> { }), new Act<>(this, "stirred", 0.55, this::choose, () -> { }, () -> { }), new Act<>(this, "wild", -1, this::choose, () -> { }, () -> { }));
    }

    private int act() {
        return phaseIndex();
    }

    /** It never goes long without the orb: that is what the fight is about. */
    private BossMove<?> choose() {
        boolean clear = rivals().stream().noneMatch(e -> e.position().subtract(position()).horizontalDistance() < CLOSE);
        if (!clear && tickCount >= flung + AGAIN) return fling;
        if (since >= (act() == 0 ? 2 : 3) && clear && orb == null) {
            since = 0;
            return ball;
        }
        since++;
        may(snip, 3);
        may(gate, 3);
        may(erupt, 2.5);
        may(leap, 2.5);
        may(spray, 4);
        BossMove<?> m = pick();
        return m == null ? erupt : m;
    }

    private void sand(Vec3 at, int much) {
        burst(soil(), at.add(0, 0.2, 0), much, 0.8, 0.25);
    }

    /** It wakes, hungry: the sand heaps up over it all the way from the middle of the crater to its crab, two points come up on either side of that, and shut. */
    private final LairMove<Cratershear> wake = new LairMove<>(this, "wake", ShearBody.FINDS + 20, 66, 12, 6) {
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
        @Nullable
        private Field heap;

        @Override
        public void start() {
            super.start();
            learned = wary = false;
            since = 9;                                             // the orb is the first thing you see
            from = to = boss.position();
            heap = null;
            for (Mob m : boss.meals()) to = boss.floor(m.position());
        }

        @Override
        public void windup(int t) {                                // the floor begins to slide
            if (t % 5 == 0) {
                boss.say(SoundEvents.SAND_BREAK, 2.4F, 0.5F);
                boss.shake(false);
            }
            Vec3 at = boss.floor(from.lerp(to, IGoByJake.quicreate.boss.body.Gait.ease(Mth.clamp((t - 7.0) / (ShearBody.FINDS - 7), 0, 1))));
            if (t == 4) heap = Field.heap(boss, at, 2.2, ShearBody.FINDS - 2);
            if (heap != null && !heap.isRemoved()) heap.setPos(at.x, at.y, at.z);
            if (t % 4 == 0) boss.level().playSound(null, at.x, at.y, at.z, SoundEvents.SNIFFER_DIGGING, boss.getSoundSource(), 2.6F, 0.45F);
            for (int i = 0; i < 3; i++) {
                double a = boss.random.nextDouble() * Math.PI * 2, r = t < ShearBody.FINDS ? 1.4 * boss.random.nextDouble() : 1.5 + boss.random.nextDouble() * 2;
                boss.burst(boss.soil(), at.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 4, 0.3, 0.05);
            }
            if (t < ShearBody.FINDS) for (Mob m : boss.meals()) to = boss.floor(m.position());          // it may have been pushed about meanwhile
            if (t == ShearBody.FINDS) {
                boss.setPos(to.x, to.y, to.z);
                boss.sand(to, 40);
            }
            for (Mob m : boss.meals()) {                           // it feels that coming, and does not know where to go
                if (t == 6 || t == 18) m.yHeadRot = m.yBodyRot + (t == 6 ? 40 : -40);
                if (t < ShearBody.FINDS - 4) continue;
                if (t >= ShearBody.FINDS) m.setPos(to.x, to.y - 0.03 * (t - ShearBody.FINDS), to.z);         // caught between the points
                m.setYRot(m.getYRot() + (t % 4 < 2 ? 5 : -5));
                m.yBodyRot = m.yHeadRot = m.getYRot();
            }
        }

        @Override
        public void stop() {
            if (heap != null) heap.discard();
            boss.setPos(to.x, to.y, to.z);
        }

        @Override
        public void active(int t) {
            if (t == 3) boss.say(SoundEvents.SHEEP_SHEAR, 5F, 0.4F);
            if (t == 5) {
                Vec3 at = boss.position().add(0, 1, 0);
                List<Mob> all = boss.meals();
                all.forEach(Mob::discard);
                if (!all.isEmpty()) {
                    for (int c : AMETHYST) boss.burst(new Mote(c, 3F, 24, Mote.CRUMB), at, 26, 0.8, 0.45);
                    boss.say(SoundEvents.AMETHYST_CLUSTER_BREAK, 5F, 0.6F);
                    boss.say(SoundEvents.TURTLE_EGG_CRACK, 4F, 0.4F);
                    boss.say(SoundEvents.GENERIC_EXPLODE, 2F, 1.6F);
                }
                boss.sand(boss.position(), 80);
                boss.shake(true);
                for (LivingEntity e : near(boss.position(), 4, -1)) boss.shove(e, 0.5);
            }
            if (t > 14 && t < 34 && t % 7 == 0) {                  // and down it goes
                boss.say(SoundEvents.GENERIC_EAT, 4F, 0.4F);
                boss.say(SoundEvents.AMETHYST_CLUSTER_BREAK, 3F, 0.7F);
                for (int c : AMETHYST) boss.burst(new Mote(c, 2.8F, 22, Mote.CRUMB), boss.body.now.mouth(), 10, 0.45, 0.28);
            }
            if (t > 8 && t < 36 && t % 2 == 0) {                   // crumbs, all the way down
                boss.burst(new Mote(AMETHYST[t / 2 % 3], 2F, 26, Mote.CRUMB), boss.body.now.mouth(), 6, 0.5, 0.1);
            }
            if (t == 38) {
                boss.say(SoundEvents.RAVAGER_ROAR, 4F, 0.5F);
                boss.say(SoundEvents.AMETHYST_BLOCK_RESONATE, 4F, 0.5F);
                boss.shake(true);
            }
        }
    };

    /** The one that matters: a little moon between the points of its jaws, and then at you. */
    private final LairMove<Cratershear> ball = new LairMove<>(this, "orb", 46, 100, 8, 6) {
        private boolean off;

        @Override
        public void start() {
            super.start();
            since = 0;
            off = false;
            boss.side(wary ? -1 : 1);                              // open, or shut
        }

        @Override
        public void windup(int t) {
            if (t == 4) {
                orb = Shot.fire(boss, Shot.Kind.MOON, boss.body.now.tips(), Vec3.ZERO, 8).waits(44).lives(170).lands((s, on) -> {
                    if (on == boss) home();
                    else if (off && s.owner() == boss) Field.ring(boss, boss.floor(s.position()), 4, 9, glow, 4);
                });
                quick = SETS_OFF + 0.04 * act();
                returns = learned ? 1 : 0;
            }
            if (t % 6 == 4) boss.say(SoundEvents.AMETHYST_BLOCK_CHIME, 4F, 0.5F + t * 0.03F);
            if (orb == null || orb.isRemoved()) return;
            Vec3 at = boss.cradle();
            orb.setPos(at.x, at.y - orb.getBbHeight() / 2, at.z);
            if (boss.level() instanceof net.minecraft.server.level.ServerLevel l) for (int i = 0; i < 3; i++) {
                Vec3 o = new Vec3(boss.random.nextGaussian(), boss.random.nextGaussian(), boss.random.nextGaussian()).normalize().scale(1.9);
                l.sendParticles(new Mote(0xDDEBFF, 1.6F, 9), at.x + o.x, at.y + o.y, at.z + o.z, 0, -o.x, -o.y, -o.z, 0.12);
            }
        }

        @Override
        public void active(int t) {
            off = true;
            if (t == 0 && orb != null && !orb.isRemoved()) {
                Vec3 way = boss.ahead(8).add(0, 1, 0).subtract(orb.middle()).normalize().scale(quick);
                orb.waits(0);
                orb.steer(way);
                orb.homes(boss.nearest(), BENDS);
                boss.say(SoundEvents.SHULKER_SHOOT, 4F, 0.5F);
                boss.say(SoundEvents.AMETHYST_BLOCK_RESONATE, 4F, 0.8F);
            }
            if (t > 8 && orb == null) boss.nextStage();
        }

        @Override
        public void stop() {
            if (off || orb == null) return;                         // broken off: it is gone, but not for long
            orb.end(null);
            orb = null;
            since = 9;
        }
    };

    /** Keeps its eyes on it, after it has sent it back. */
    private final LairMove<Cratershear> watch = new LairMove<>(this, "watch", 1, 90, 6, 6) {
        @Override
        public void active(int t) {
            if (orb == null) boss.nextStage();
        }
    };

    /** It has seen that before. */
    private final LairMove<Cratershear> bat = new LairMove<>(this, "bat", 4, 6, 1, 0) {
        @Override
        public void start() {
            super.start();
            parried = false;
            boss.side(boss.random.nextBoolean() ? 1 : -1);
        }

        @Override
        public void active(int t) {
            if (t == 0) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.6F);
        }

        @Override
        public void recover(int t) {
            if (t == 0) boss.startMove(watch);
        }
    };

    private final LairMove<Cratershear> daze = new LairMove<>(this, "daze", 9, STUN - 20, 12, 4) {
        @Override
        public void start() {
            super.start();
            boss.drops();
            boss.side(boss.random.nextBoolean() ? 1 : -1);
            boss.say(SoundEvents.RAVAGER_STUNNED, 4F, 0.5F);
        }

        @Override
        public void active(int t) {
            if (t == 5) {
                boss.say(SoundEvents.GENERIC_EXPLODE, 2F, 0.6F);
                boss.sand(boss.floor(boss.body.now.head()), 60);
                boss.shake(true);
            }
            if (t > 12 && boss.comesRound()) boss.nextStage();
        }
    };

    /** How far from its hole that reaches, and how high: nobody jumps over it, not even here. */
    public static final double SWEEPS = 7, OVER = 8.4;

    /**
     * Once round itself, from the floor to well over anybody's head: it hurts nobody, and nobody is left there, on the ground or off it. Its
     * crystals go with them. Whoever its head has gone past is thrown, just as it goes past.
     */
    private final LairMove<Cratershear> fling = new LairMove<>(this, "fling", 9, 20, 11, 3) {
        private final Set<LivingEntity> gone = new HashSet<>();
        /** Which way its head was a tick ago, in degrees. */
        private double was;

        /** Seen from its hole, in degrees, the way it goes round. */
        private double angle(Vec3 at) {
            Vec3 d = at.subtract(boss.position()), f = boss.forward();
            return Math.toDegrees(Math.atan2(d.x * f.z - d.z * f.x, d.x * f.x + d.z * f.z)) * boss.side();
        }

        private boolean reaches(LivingEntity e) {
            double up = e.getY() - boss.getY(), head = boss.body.now.head().y - boss.getY();
            if (e.position().subtract(boss.position()).horizontalDistance() - e.getBbWidth() / 2 > SWEEPS || up > OVER || up < -3.4) return false;
            return up < head + 2.2;                                  // where its head goes over them, its neck comes after it
        }

        @Override
        public void start() {
            super.start();
            gone.clear();
            flung = boss.tickCount;
            boss.side(boss.random.nextBoolean() ? 1 : -1);
            boss.say(SoundEvents.SNIFFER_SNIFFING, 3F, 0.5F);
        }

        @Override
        public void active(int t) {
            if (t == 0) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.4F);
            if (t % 2 == 0) boss.sand(boss.floor(boss.body.now.head()), 16);
            if (t >= ShearBody.WHIPS) {
                boss.nextStage();
                return;
            }
            double now = angle(boss.body.now.head()), step = t == 0 ? 0 : Math.max(0, Mth.wrapDegrees(now - was));
            was = now;
            for (LivingEntity e : boss.challengers()) {
                double past = Mth.positiveModulo(now + 12 - angle(e.position()), 360);          // how far it has gone past them, or is just about to
                if (!reaches(e) || past > step + 24 || !gone.add(e)) continue;
                Vec3 lands = boss.landing(e, 17, 5.6);             // flat and hard, right across the crater
                boss.hurls(e, lands, 0.36);
                if (cage == null && boss.tickCount > caged + 160) {      // and they do not go alone
                    caged = boss.tickCount;
                    cage = new Cage(e, lands);
                }
            }
        }

        @Override
        public void recover(int t) {
            if (!gone.isEmpty()) since = 9;                        // while they are busy with that: the little moon
        }

        @Override
        public void stop() {
            flung = boss.tickCount;
        }
    };

    /** Darts out and closes on where you were going. */
    private final LairMove<Cratershear> snip = snips();

    private LairMove<Cratershear> snips() {
        LairMove<Cratershear> m = new LairMove<>(this, "snip", 14, 9, 9, 7) {
            private boolean bitten;

            @Override
            public void start() {
                super.start();
                bitten = false;
                boss.side(boss.random.nextBoolean() ? 1 : -1);
                aims();
            }

            private void aims() {
                Vec3 d = boss.ahead(7).subtract(boss.position()).multiply(1, 0, 1);
                boss.spot(boss.position().add(d.length() < 5 ? (d.lengthSqr() < 0.1 ? boss.forward() : d.normalize()).scale(5) : d.length() > 14 ? d.normalize().scale(14) : d));
            }

            @Override
            public void windup(int t) {
                if (t < 4) aims();
                boss.turnTo(boss.position().add(boss.spot()), 16);
                if (t == 4) warn(boss.position().add(boss.spot()), 2.3, 13).breaks();
                if (t > 4 && t % 2 == 0) boss.say(SoundEvents.CHAIN_HIT, 2.4F, 0.6F + t * 0.03F);          // its jaws rattle
                if (t == 2) boss.say(SoundEvents.SHEEP_SHEAR, 3F, 0.7F);
            }

            @Override
            public void active(int t) {
                if (t == 4) {
                    boss.say(SoundEvents.IRON_TRAPDOOR_CLOSE, 3F, 0.6F);
                    boss.sand(boss.floor(boss.position().add(boss.spot())), 30);
                }
                if (bitten || t < 3 || t > 6) return;
                Vec3 at = boss.position().add(boss.spot());
                for (LivingEntity e : at(at.add(0, 0.9, 0), 2.3)) {
                    bitten = true;
                    boss.smashes(e, 10, away(e, 0.8, 0.4));
                }
            }
        };
        m.suits(CLOSE, 15, 0, 180);
        return m;
    }

    /** Down on the floor with its jaws spread as wide as they go, and across the room. Over it, or out of its way. */
    private final LairMove<Cratershear> gate = gates();

    private LairMove<Cratershear> gates() {
        LairMove<Cratershear> m = new LairMove<>(this, "gate", 20, 20, 11, 8) {
            private final Set<LivingEntity> cut = new HashSet<>();

            @Override
            public void start() {
                super.start();
                cut.clear();
                aims();
            }

            private void aims() {
                Vec3 d = boss.ahead(12).subtract(boss.position()).multiply(1, 0, 1), way = d.lengthSqr() < 0.1 ? boss.forward() : d.normalize(), from = boss.position().subtract(boss.middle()).multiply(1, 0, 1);
                double b = from.dot(way), far = -b + Math.sqrt(Math.max(0, b * b - from.lengthSqr() + 19 * 19));
                boss.spot(boss.position().add(way.scale(Mth.clamp(far, 7, 19))));
            }

            @Override
            public void windup(int t) {
                if (t < 5) aims();
                boss.turnTo(boss.position().add(boss.spot()), 16);
                if (t == 5) {
                    Vec3 way = boss.flat(boss.spot());
                    lane(boss.position(), boss.position().add(boss.spot()).add(way.scale(3)), 7.4, 15, 1.4);
                    boss.say(SoundEvents.SHEEP_SHEAR, 4F, 0.4F);
                }
                if (t == 13) {                                     // flat on the floor with it
                    Vec3 way = boss.flat(boss.spot()), left = new Vec3(way.z, 0, -way.x), h = boss.body.now.head();
                    for (int i = -1; i <= 1; i++) boss.sand(boss.floor(h.add(left.scale(i * 3)).add(way.scale(2))), 30);
                    boss.say(SoundEvents.GENERIC_EXPLODE, 2F, 1.4F);
                    boss.shake(false);
                }
            }

            @Override
            public void active(int t) {
                if (t == 0) boss.say(SoundEvents.RAVAGER_ROAR, 3F, 0.7F);
                Vec3 h = boss.body.now.head(), way = boss.flat(boss.spot()), left = new Vec3(way.z, 0, -way.x);
                if (t < 15) {
                    boss.sand(boss.floor(h.add(left.scale(3.4)).add(way.scale(2))), 9);
                    boss.sand(boss.floor(h.add(left.scale(-3.4)).add(way.scale(2))), 9);
                }
                if (t == 14) {
                    boss.say(SoundEvents.IRON_TRAPDOOR_CLOSE, 4F, 0.4F);
                    boss.shake(false);
                }
                if (t > 16) return;
                for (LivingEntity e : boss.challengers()) {
                    Vec3 d = e.position().subtract(h);
                    double on = d.dot(way), off = Math.abs(d.dot(left));
                    if (on < -1.4 || on > 4.2 || off > 3.7 || e.getY() > boss.floor(h).y + 1.2 || e.getY() < h.y - 3 || cut.contains(e)) continue;
                    cut.add(e);
                    boss.strike(e, 9, way.scale(0.9).add(left.scale(Math.signum(d.dot(left)) * 0.5)).add(0, 0.45, 0));
                }
            }
        };
        m.suits(4, 99, 0, 180);
        return m;
    }

    /** Goes under, and the sand heaps up over it on its way to you. Then its two points show; and then the rest. An arrow down there stops it. */
    private final LairMove<Cratershear> erupt = erupts();

    private LairMove<Cratershear> erupts() {
        LairMove<Cratershear> m = new LairMove<>(this, "erupt", 20, 38, 10, 7) {
            @Nullable
            private Field heap;
            private Vec3 at = Vec3.ZERO, goes = Vec3.ZERO;
            private boolean snapped;

            @Override
            public void start() {
                super.start();
                snapped = false;
                heap = null;
                at = boss.position();
                goes = Vec3.ZERO;
                boss.say(SoundEvents.SNIFFER_DIGGING, 3F, 0.5F);
            }

            @Override
            public void windup(int t) {
                if (t % 3 == 0) boss.sand(boss.position(), 20);
                if (t == 14) heap = Field.heap(boss, at, 2.2, 24);
            }

            @Override
            public void active(int t) {
                if (t < 13) {                                      // it comes on, but it cannot turn on the spot either
                    Vec3 d = boss.inside(boss.ahead(8), 2).subtract(at).multiply(1, 0, 1);
                    goes = goes.lerp(d.length() < 0.3 ? Vec3.ZERO : d.normalize().scale(Math.min(2, d.length() * 0.4)), 0.45);
                    at = boss.floor(boss.inside(at.add(goes), 2));
                    if (heap != null && !heap.isRemoved()) heap.setPos(at.x, at.y, at.z);
                    if (t % 2 == 0) boss.sand(at, 12);
                    if (t % 4 == 0) boss.level().playSound(null, at.x, at.y, at.z, SoundEvents.SNIFFER_DIGGING, boss.getSoundSource(), 2.4F, 0.5F);
                    return;
                }
                if (t == 13) {
                    boss.setPos(at.x, at.y, at.z);
                    if (heap != null) heap.discard();
                    warn(at, 2.9, ShearBody.UP - 13);
                }
                if (t == ShearBody.SHOWS) boss.say(SoundEvents.SHEEP_SHEAR, 4F, 0.5F);
                if (t == ShearBody.UP - 1) {
                    boss.say(SoundEvents.IRON_TRAPDOOR_CLOSE, 4F, 0.5F);
                    boss.sand(at, 90);
                    boss.shake(true);
                }
                if (snapped || t < ShearBody.UP - 1 || t > ShearBody.UP + 2) return;
                List<LivingEntity> all = near(at.add(0, 1.2, 0), 2.7, -1);
                snapped = !all.isEmpty();
                for (LivingEntity e : all) if (boss.strike(e, 12, Vec3.ZERO)) boss.sends(e, boss.landing(e), 0.8);
            }

            @Override
            public void stop() {
                if (heap != null) heap.discard();
                if (boss.stage() == BossMove.Stage.WINDUP) return;
                boss.setPos(at.x, at.y, at.z);
            }
        };
        m.suits(4, 99, 0, 180);
        return m;
    }

    /**
     * Straight at you out of the air, head first, and all the rest of it after that into the hole it makes. The sand boils somewhere else;
     * there it comes out, high over the crater, and down on you once more. Two marks, one after the other.
     */
    private final LairMove<Cratershear> leap = leaps();

    private LairMove<Cratershear> leaps() {
        LairMove<Cratershear> m = new LairMove<>(this, "leap", 22, ShearBody.LEAPS, 10, 8) {
            private Vec3 to = Vec3.ZERO, out = Vec3.ZERO;
            private boolean landed;

            @Override
            public void start() {
                super.start();
                landed = false;
                boss.side(boss.random.nextBoolean() ? 1 : -1);
                aims(14, 6);
            }

            private void aims(double ticks, double least) {
                Vec3 d = boss.ahead(ticks).subtract(boss.position()).multiply(1, 0, 1), way = d.lengthSqr() < 0.1 ? boss.forward() : d.normalize();
                to = boss.floor(boss.inside(boss.position().add(way.scale(Mth.clamp(d.length(), least, 24))), 2.5));
                boss.spot(to);
            }

            /** Some way round from where they are, wherever there is room for it. */
            private Vec3 elsewhere() {
                Vec3 p = prey(), way = boss.flat(p.subtract(boss.position())), best = null;
                double most = -99;
                for (int k = 0; k < 8; k++) {
                    Vec3 at = boss.inside(p.add(way.yRot((float) Math.toRadians((k % 2 == 0 ? 1 : -1) * boss.side() * (75 + 12 * k))).scale(10)), 3);
                    double off = at.subtract(p).horizontalDistance(), score = Math.min(9, off) + Math.min(6, at.subtract(to).horizontalDistance()) - k * 0.4;
                    if (score <= most) continue;
                    most = score;
                    best = at;
                }
                return boss.floor(best);
            }

            private void strikes(Vec3 at) {
                for (LivingEntity e : near(at.add(0, 1.2, 0), 3, -1)) boss.strike(e, 11, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.1).add(0, 0.5, 0));
                boss.quake(at, 8, 5);
                boss.say(SoundEvents.IRON_TRAPDOOR_CLOSE, 3F, 0.4F);
                boss.sand(at, 60);
            }

            @Override
            public void windup(int t) {
                if (t < 9) aims(14, 6);
                boss.turnTo(to, 16);
                if (t == 9) {
                    warn(to, 3, 22 - 9 + ShearBody.DIVES);
                    boss.say(SoundEvents.RAVAGER_ROAR, 3F, 0.6F);
                }
                if (t % 4 == 0) boss.sand(boss.position(), 14);
            }

            @Override
            public void active(int t) {
                if (t == 0) {
                    boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.4F);
                    boss.sand(boss.position(), 40);
                }
                if (t == ShearBody.DIVES) strikes(to);
                if (t > ShearBody.DIVES && t < ShearBody.GONE) boss.sand(to, 10);
                if (t < ShearBody.GONE && t % 3 == 0) boss.sand(boss.position(), 8);
                if (t == ShearBody.GONE - 6) out = elsewhere();
                if (t >= ShearBody.GONE - 6 && t < ShearBody.RISES + 6) {      // there it will come out
                    boss.sand(out, 6 + (t - ShearBody.GONE + 6) * 2);
                    if (t % 4 == 0) boss.level().playSound(null, out.x, out.y, out.z, SoundEvents.SNIFFER_DIGGING, boss.getSoundSource(), 3F, 0.45F);
                }
                if (t == ShearBody.GONE) boss.setPos(out.x, out.y, out.z);
                if (t >= ShearBody.GONE && t <= ShearBody.RISES - 5) {
                    aims(16, 7);
                    boss.turnTo(to, 30);
                    if (t == ShearBody.RISES - 5) warn(to, 3, 5 + ShearBody.lands(boss.spot()));
                }
                if (t == ShearBody.RISES + 1) {
                    boss.say(SoundEvents.RAVAGER_ROAR, 3F, 0.7F);
                    boss.sand(out, 90);
                    boss.shake(false);
                }
                if (!landed && t >= ShearBody.RISES + ShearBody.lands(boss.spot())) {
                    landed = true;
                    strikes(to);
                }
                if (landed) boss.sand(to, 10);
                for (int i = 1; i < 6; i += 2) if (boss.body.now.spine[i].y > boss.getY() + 1.5) boss.burst(boss.soil(), boss.body.now.spine[i], 3, 0.5, 0.02);          // it rains off it
            }

            @Override
            public void recover(int t) {
                if (t == 0) boss.setPos(to.x, to.y, to.z);
            }

            @Override
            public void stop() {
                if (landed) boss.setPos(to.x, to.y, to.z);
            }
        };
        m.suits(5, 99, 0, 180);
        return m;
    }

    /**
     * Its jaws go into the ground like a shovel, and what comes up it throws at you all at once: sand and crystals in one wide blast over the
     * floor. The slice shows how wide. Out of it to the side, or be a long way off. It throws you as far as it throws the sand.
     */
    private final LairMove<Cratershear> spray = sprays();

    private LairMove<Cratershear> sprays() {
        LairMove<Cratershear> m = new LairMove<>(this, "spray", 30, 15, 12, 8) {
            private static final int LOCKS = 11;
            private static final double WIDE = 27, FAR = 18, FAST = 1.35;
            private final Set<LivingEntity> hit = new HashSet<>();
            private Vec3 way = new Vec3(0, 0, 1);

            @Override
            public void windup(int t) {
                if (t == 0) hit.clear();
                if (t == 3) boss.say(SoundEvents.SNIFFER_DIGGING, 4F, 0.5F);
                if (t > 3 && t < 18 && t % 2 == 0) {
                    boss.sand(boss.floor(boss.body.now.tips()), 16);
                    boss.burst(new Mote(0xC89CFF, 2.2F, 14, Mote.CRUMB), boss.floor(boss.body.now.tips()).add(0, 0.3, 0), 4, 0.4, 0.25);
                }
                if (t == LOCKS) {
                    Vec3 d = ahead(12).subtract(boss.position()).multiply(1, 0, 1);
                    way = d.lengthSqr() < 0.1 ? boss.forward() : d.normalize();
                    fan(boss.position().add(way.scale(0.8)), way, WIDE, FAR, 30 - LOCKS + 2);
                }
                if (t == 19) boss.say(SoundEvents.AMETHYST_BLOCK_RESONATE, 5F, 1.4F);
                if (t > LOCKS) boss.turnTo(boss.position().add(way.scale(9)), 9);
            }

            @Override
            public void active(int t) {
                if (t == 0) {
                    Vec3 from = boss.body.now.tips();
                    boss.say(SoundEvents.LLAMA_SPIT, 5F, 0.4F);
                    boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.9F);
                    boss.say(SoundEvents.AMETHYST_CLUSTER_BREAK, 4F, 0.6F);
                    boss.shake(true);
                    boss.sand(from, 40);
                    for (int i = 0; i < 17; i++) {
                        boolean sand = i % 2 == 0;
                        Shot.Kind kind = sand ? Shot.Kind.CLOD : Shot.Kind.CRYSTAL;
                        Vec3 d = way.yRot((float) Math.toRadians((i / 16.0 * 2 - 1) * (WIDE - 3) + boss.random.nextGaussian() * 2));
                        Vec3 to = boss.floor(boss.position().add(d.scale(8 + boss.random.nextInt(10))));
                        Shot.fire(boss, kind, from, Shot.lob(kind, from, to, FAST), 0).pierces().big(sand ? 0.7F + boss.random.nextFloat() * 0.5F : 1.1F).lands((s, on) -> {
                            if (sand) boss.sand(boss.floor(s.middle()), 10);
                        });
                    }
                }
                double front = 1.5 + t * FAST;                       // it hurts once, as it goes by
                for (LivingEntity e : boss.challengers()) {
                    Vec3 d = e.position().subtract(boss.position());
                    double far = d.horizontalDistance();
                    if (far > front + 0.8 || far < front - 2.6 || d.y > 3.4 || far > FAR + 0.5) continue;
                    if (far > 1.5 && Math.toDegrees(Math.acos(Mth.clamp(d.multiply(1, 0, 1).normalize().dot(way), -1, 1))) > WIDE || !hit.add(e)) continue;
                    boss.strike(e, 12, way.scale(2.1).add(0, 0.5, 0));
                }
            }
        };
        m.suits(4, 19, 0, 180);
        return m;
    }

    /**
     * Six crystals that go with whoever it throws, all the way, and are round them when they come down: three just over the ground, and three
     * more higher up, between those, that rise and sink. Then light reaches out from each to the next of its three, and they go round and
     * round the middle of that. The light hurts, and it throws you back in. The lower three keep you from walking out, the upper three from
     * simply jumping over that, as one can where so little pulls one down: wait for the right moment, or break a crystal.
     */
    private final class Cage {
        private static final int FLIES = 10, LIT = 20, SHUT = 106;
        private static final double WIDE = 5.2, TURNS = 3.7;
        private static final int EACH = 3;
        private final Prop[] all = new Prop[EACH * 2];
        private final LivingEntity whom;
        private final Vec3 from, lands;
        private final double first = random.nextDouble() * Math.PI * 2, way = random.nextBoolean() ? 1 : -1;
        private Vec3 mid, last;
        private double round;
        private int t;

        Cage(LivingEntity whom, Vec3 lands) {
            this.whom = whom;
            this.lands = mid = inside(lands, WIDE + 0.4);
            last = whom.position();
            from = body.now.tips();
            for (int i = 0; i < all.length; i++) all[i] = Prop.put(Cratershear.this, Prop.Kind.PRISM, from, i * 120).floats();
            burst(new Mote(0xC79BF7, 2F, 11, Mote.BLOOM), from, 1, 0, 0);
            say(SoundEvents.AMETHYST_CLUSTER_BREAK, 4F, 0.7F);
        }

        private boolean stands() {
            for (Prop p : all) if (p == null || p.isRemoved()) return false;
            return cage == this && !dying() && !asleep();
        }

        private Vec3 lamp(int i) {
            return all[i].position().add(0, 0.8, 0);
        }

        /** Where this one stands, or bobs, now. */
        private Vec3 place(int i) {
            boolean upper = i >= EACH;
            double a = first + round + (i + (upper ? 0.5 : 0)) * Math.PI * 2 / EACH, x = mid.x + Math.cos(a) * WIDE, z = mid.z + Math.sin(a) * WIDE;
            return new Vec3(x, ground(x, z, mid.y) + (upper ? 3.9 + 1.6 * Math.sin(t * 0.13 + i * 2.1) : 0.55 + 0.45 * Math.sin(t * 0.17 + i * 2.1)), z);
        }

        /** Until its light is on it goes where they go: they do not always come down where they were meant to. */
        private void follows() {
            Vec3 now = whom.position(), goes = now.subtract(last).multiply(1, 0, 1);
            last = now;
            if (t > LIT || !whom.isAlive()) return;
            Vec3 want = inside(now.add(goes.scale(Math.max(1, FLIES - t))), WIDE + 0.4);
            mid = mid.lerp(want, t < 4 ? 0.1 : t <= FLIES ? 0.45 : 0.2);
        }

        void tick() {
            t++;
            if (!stands()) {                                       // somebody has broken one
                over();
                return;
            }
            follows();
            if (t > FLIES) round += way * Math.toRadians(TURNS) * Mth.clamp((t - LIT) / 14.0, 0, 1);
            double p = Math.min(1, t / (double) FLIES), on = 1 - (1 - p) * (1 - p);
            for (int i = 0; i < all.length; i++) {
                Vec3 to = place(i), at = p < 1 ? from.lerp(to, on).add(0, 5 * p * (1 - p), 0) : new Vec3(to.x, Mth.lerp(0.5, all[i].getY(), to.y), to.z);
                all[i].setPos(at);
                if (t == FLIES) {
                    burst(new Mote(0xC79BF7, 1.4F, 10, Mote.BLOOM), at.add(0, 0.5, 0), 1, 0, 0);
                    sand(floor(at), 14);
                } else if (i < EACH && t > FLIES && t % 5 == 0) sand(floor(at), 3);
            }
            if (t == FLIES) {
                say(SoundEvents.BEACON_ACTIVATE, 3F, 1.6F);
                for (int i = 0; i < all.length; i++) {
                    int a = i, b = i / EACH * EACH + (i + 1) % EACH;
                    IGoByJake.quicreate.boss.entity.Ray.cast(Cratershear.this, () -> !stands() ? null : new Vec3[]{lamp(a), lamp(b)}, 0.4, LIT - FLIES, SHUT - LIT, new int[]{0x46D8FF, 0xFF6ACB, 0xFFD24A}[i % EACH], 5).plain().through().touches(e -> sends(e, mid, 0.4));
                }
            }
            if (t % 8 == 0) level().playSound(null, mid.x, mid.y, mid.z, SoundEvents.AMETHYST_BLOCK_RESONATE, getSoundSource(), 2F, 0.7F + t * 0.008F);
            if (t >= SHUT) over();
        }

        void over() {
            cage = null;
            for (Prop p : all) if (p != null && !p.isRemoved()) p.crumble(null);
        }
    }

    @Nullable
    private Cage cage;
    private int caged = -999;

    /** For checks: are its crystals out? */
    public boolean caging() {
        return cage != null;
    }

    /** For checks: its crystals, the lower three first; none if they are not out. */
    public Prop[] crystals() {
        return cage == null ? new Prop[0] : cage.all;
    }

    @Override
    public void broken(Prop prop, @Nullable LivingEntity by) {
        if (by == null || cage == null) return;
        burst(new Mote(0xC79BF7, 2.6F, 13, Mote.BLOOM), body.now.tips(), 1, 0, 0);
        burst(ParticleTypes.FLASH, body.now.tips(), 1, 0, 0);
        say(SoundEvents.RAVAGER_HURT, 4F, 0.6F);
        take(getMaxHealth() * 0.025F, by);
    }

    private final LairMove<Cratershear> death = new LairMove<>(this, "death", 64, 54, 1, 0) {
        @Override
        public void windup(int t) {
            if (t % 12 == 0) {
                boss.say(SoundEvents.RAVAGER_HURT, 4F, 0.5F - t * 0.003F);
                boss.shake(false);
            }
            boss.sand(boss.position(), 8);
        }

        @Override
        public void active(int t) {
            if (t == 7) {
                boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.5F);
                boss.sand(boss.floor(boss.body.now.head()), 90);
                boss.shake(true);
            }
            if (t > 20 && t % 3 == 0) for (int i = 0; i < 6; i++) boss.burst(new Mote(Mth.hsvToRgb((t * 0.03F + i * 0.13F) % 1, 0.6F, 1), 2.4F, 24), boss.body.now.spine[i], 4, 0.6, 0.04);
            if (t == 53) boss.end();
        }
    };

    @Override
    protected void clear() {
        super.clear();
        orb = null;
        if (cage != null) cage.over();
    }

    /** For checks: does it keep its jaws shut? */
    public boolean wary() {
        return wary;
    }

    /** For checks: does it know the trick by now? */
    public boolean learned() {
        return learned;
    }

    @Nullable
    public Shot orb() {
        return orb;
    }
}
