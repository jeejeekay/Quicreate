package IGoByJake.quicreate.boss.moon;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.Act;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.LairMove;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.core.Quarry;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Pack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Crescent Ray: what a phantom becomes if it lives long enough. It is as clear as glass and comes and goes, and the only solid thing
 * about it are the stars that run through it from its head to its tail. It has no lair: now and then one of them goes by, high over the
 * plains of the Moon, and it leaves you alone unless you come too close or shoot at it.
 *
 * It fights with its own reflections ({@link Mirage}). They stand round you, and one after another each of them has its turn: it lights up,
 * and then it comes. An arrow breaks one; a blow, or a shield, sends it into the next one. When all of them are gone, or when you have
 * picked the real one out of them, it falls. The real one: its stars run backwards along it as it flies, theirs run the wrong way, and it
 * is the only one with a shadow on the dust.
 *
 * It lets everyone be who lets it be. It is one for the bow, high up over the dust; and it still cannot bear cats.
 */
public class CrescentRay extends Quarry {
    /** What it does among its reflections, in their terms ({@link Mirage#POSES}); FADED = nothing to be seen of it; -1 = as its own move has it. */
    private static final EntityDataAccessor<Integer> AS = SynchedEntityData.defineId(CrescentRay.class, EntityDataSerializers.INT);
    private static final int FADED = 7;
    private static final EntityDataAccessor<Float> ROLL = SynchedEntityData.defineId(CrescentRay.class, EntityDataSerializers.FLOAT);
    private static final String YOUNG = "quicreate.young";
    /** From the bottom of its box to its middle. */
    private static final double MIDDLE = 0.8;

    public final RayBody body = new RayBody();
    private final RayBody.Frame frame = new RayBody.Frame();
    private final List<Mirage> images = new ArrayList<>();
    /** Every one of its young, however far it has flown. */
    private final List<Mob> brooded = new ArrayList<>();
    /** What brought it down was no more than a shield: it does not take so long over it. */
    private boolean brief;
    /** Moves since it last stood among its reflections. */
    private int since = 9;
    private float heading;

    public CrescentRay(EntityType<? extends CrescentRay> type, Level level) {
        super(type, level, 0xCFE2FF);
        barColour(BossEvent.BossBarColor.BLUE);
        heading = random.nextFloat() * 360;
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ARMOR, 2);
    }

    // ------------------------------------------------------------------ where they come from

    /** When the next one may go by. */
    private static final class Passing extends SavedData {
        private long next;

        private static Passing of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(tag -> {
                Passing p = new Passing();
                p.next = tag.getLong("Next");
                return p;
            }, () -> {
                Passing p = new Passing();
                p.next = level.getGameTime() + 3000 + level.random.nextInt(9000);
                p.setDirty();
                return p;
            }, "quicreate_rays");
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putLong("Next", next);
            return tag;
        }
    }

    /** Out in the open, one at a time, and not often: a quarter of an hour or more lies between two of them. */
    public static boolean mayCome(EntityType<CrescentRay> type, ServerLevelAccessor level, MobSpawnType why, BlockPos at, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (why != MobSpawnType.NATURAL) return true;
        return random.nextInt(20) == 0 && level.canSeeSky(at) && level.getLevel().getGameTime() >= Passing.of(level.getLevel()).next
                && level.getEntitiesOfClass(CrescentRay.class, AABB.ofSize(Vec3.atCenterOf(at), 300, 300, 300)).isEmpty();
    }

    @Override
    protected boolean reachesUp() {
        return false;                                              // it gets up there itself
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType why) {
        return true;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType why, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (why == MobSpawnType.NATURAL || why == MobSpawnType.CHUNK_GENERATION) {
            setPos(getX(), getY() + 14, getZ());
            Passing p = Passing.of(level.getLevel());
            p.next = level.getLevel().getGameTime() + 18000 + random.nextInt(12000);
            p.setDirty();
        }
        return super.finalizeSpawn(level, difficulty, why, data, tag);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return asleep() && distance > 100 * 100;
    }

    // ------------------------------------------------------------------ body

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(AS, -1);
        entityData.define(ROLL, 0F);
    }

    private void rolls(double by) {
        entityData.set(ROLL, (float) by);
    }

    /** Round to face this, at most so many degrees a tick; without weight, as its reflections do it. */
    private void heads(Vec3 spot, float most) {
        Vec3 d = spot.subtract(position());
        face(Mth.approachDegrees(getYRot(), (float) Gait.yawOf(d), most));
    }

    private void as(int what) {
        entityData.set(AS, what);
    }

    public final int as() {
        return entityData.get(AS);
    }

    public final Vec3 centre() {
        return position().add(0, MIDDLE, 0);
    }

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 2.0F, 1.1F), new BossPart(this, 2.0F, 1.1F), new BossPart(this, 1.8F, 0.9F), new BossPart(this, 1.8F, 0.9F), new BossPart(this, 1.2F, 1.0F), new BossPart(this, 1.2F, 0.8F)};
    }

    @Override
    protected void placeParts(BossPart[] parts) {
        if (!body.ready()) return;
        for (int s = 0; s < 2; s++) {
            Vec3 half = body.half(s), tip = body.tip(s);
            parts[s].middle(half);
            parts[2 + s].middle(half.lerp(tip, 0.62));
        }
        parts[4].middle(body.now.at.add(body.now.way.scale(1.7)));
        parts[5].middle(body.now.tail[3]);
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        int as = as();
        body.roll = entityData.get(ROLL);
        if (as < 0) body.pose(move, stage, t, n, asleep(), RayBody.FULL, side(), tickCount);
        else body.pose(as == FADED ? "fades" : Mirage.POSES[Math.min(as, 6)], 1, 20, 20, false, RayBody.FULL, 1, tickCount);
        body.tick(centre(), getYRot());
        if (level().isClientSide && move.equals("wake")) IGoByJake.quicreate.boss.client.Fanfare.wakes(this, IGoByJake.quicreate.boss.client.Looks.WINGS, stage, t, 6, () -> centre());
        if (!level().isClientSide || body.now.gone > 0.6 || random.nextInt(2) == 0) return;
        Vec3 at = body.tip(random.nextInt(2));                      // light comes off the edge of its wings
        level().addParticle(new Mote(0xEAF2FF, 1.5F, 18), at.x, at.y, at.z, 0, -0.01, 0);
    }

    @Override
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready()) return;
        frame.between(body.before, body.now, partial);
        RayBody.place(frame, age, false, out);
    }

    @Override
    public float solid(float partial) {
        return body.solid(partial, tickCount);
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return body.ready() && doing("daze") && stage() == BossMove.Stage.ACTIVE ? body.now.at.add(body.now.way.scale(1.4)).add(0, 1.3, 0) : null;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(12);
    }

    @Override
    protected int turnWeight() {
        return 4;
    }

    /** It has no room of its own: this far round whoever it is after. */
    @Override
    protected double arena() {
        return 24;
    }

    /** With nobody left it stays where they were, and does not run after its own nose. */
    @Override
    public Vec3 prey() {
        return nearest() == null ? middle() : super.prey();
    }

    /** It minds its own business, until somebody shoots at it. */
    @Override
    protected double wakesAt() {
        return 0;
    }

    @Override
    protected boolean flanked() {
        return getY() < middle().y + 1.6;
    }

    @Override
    protected BossMove<?> waking() {
        return wake;
    }

    @Override
    protected BossMove<?> dies() {
        return death;
    }

    @Override
    protected void roused() {
        since = 9;
        follows(true);
        aloft(true);
    }

    @Override
    protected Vec3 bed() {
        return position();
    }

    @Override
    protected void settled() {
        plunges();
        as(-1);
        floats();
    }

    private void floats() {
        setNoGravity(true);
        noPhysics = true;
    }

    // ------------------------------------------------------------------ ticking

    /** How high the ground is here. Under a roof, or over a pit, as high as where it all goes on; a hill in the open is flown over, not into. */
    private double land(double x, double z) {
        int h = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        double off = h - middle().y;
        return asleep() || Math.abs(off) < 5 || off > 0 && off < 20 && level().canSeeSky(home.above(2)) ? h : middle().y;
    }

    /** All of it goes on round whoever it is after, wherever they go. */
    private void follows(boolean now) {
        LivingEntity e = nearest();
        if (e == null || !now && (tickCount % 5 != 0 || as() == Mirage.DIVES || doing("daze") || e.distanceToSqr(this) > 48 * 48)) return;
        double y = e.onGround() || e.isNoGravity() || now || Math.abs(e.getY() - home.getY()) > 3 ? e.getY() + 0.01 : home.getY();
        home = BlockPos.containing(e.getX(), y, e.getZ());
    }

    @Override
    protected void customServerAiStep() {
        if (asleep()) floats();
        super.customServerAiStep();
        if (isRemoved()) return;
        if (asleep()) {
            if (tickCount % 20 == 0) young().forEach(Mob::discard);      // one that comes back after all is over
            roams();
            return;
        }
        if (!aloft()) aloft(true);
        follows(false);
        images.removeIf(Entity::isRemoved);
        for (Mob m : young()) {
            m.clearFire();                                           // the sun does nothing to these
            if (m.getTarget() == null || !m.getTarget().isAlive()) m.setTarget(nearest());
        }
    }

    /** On its way over the plain, wherever that goes. */
    private void roams() {
        setDeltaMovement(Vec3.ZERO);
        heading += (float) (Math.sin(tickCount * 0.011) * 0.35);
        Vec3 way = IGoByJake.quicreate.boss.body.Gait.forward(heading), at = position().add(way.scale(0.16));
        if (!level().hasChunkAt(BlockPos.containing(at.add(way.scale(20))))) {
            heading += 4;                                            // not out of the world it is in
            at = position();
        }
        setPos(at.x, Mth.lerp(0.02, getY(), land(at.x, at.z) + 9.5 + Math.sin(tickCount * 0.02) * 1.5), at.z);
        turnTo(position().add(way.scale(20)), 3);
        home = BlockPos.containing(getX(), land(getX(), getZ()), getZ());
    }

    /** Its place is given to it: nothing else moves it this tick. */
    private void puts(Vec3 centre) {
        held = true;
        setDeltaMovement(Vec3.ZERO);
        setPos(centre.x, centre.y - MIDDLE, centre.z);
        wind(Vec3.ZERO);
    }

    private Vec3 over(Vec3 at, double high) {
        return new Vec3(at.x, Math.max(middle().y + high, land(at.x, at.z) + Math.min(high, 1.5)) - MIDDLE, at.z);
    }

    // ------------------------------------------------------------------ its young

    public List<Mob> young() {
        return level().getEntitiesOfClass(Mob.class, room(), m -> m.getTags().contains(YOUNG));
    }

    /** Is there a cat with this one? Nothing that was ever a phantom goes near one. */
    private boolean cat(LivingEntity e) {
        return e != null && !level().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, e.getBoundingBox().inflate(6), a -> a instanceof Cat || a instanceof Ocelot).isEmpty();
    }

    /** Veers off with a hiss. True if it had to. */
    private boolean shies() {
        if (!cat(nearest())) return false;
        say(SoundEvents.CAT_HISS, 4F, 0.5F);
        say(SoundEvents.PHANTOM_HURT, 4F, 0.6F);
        burst(ParticleTypes.POOF, centre(), 20, 1, 0.1);
        wind(prey().subtract(position()).multiply(-1, 0, -1).normalize().scale(0.6).add(0, 0.6, 0));
        return true;
    }

    @Override
    protected void clear() {
        super.clear();
        plunges();
        young().forEach(Mob::discard);
        brooded.forEach(Mob::discard);
        brooded.clear();
    }

    // ------------------------------------------------------------------ its reflections

    public List<Mirage> images() {
        return images;
    }

    private Mirage image(Vec3 centre) {
        Mirage m = Mirage.of(this, centre);
        images.add(m);
        return m;
    }

    /** It lets go of all of them. */
    private void plunges() {
        List<Mirage> all = List.copyOf(images);
        images.clear();
        all.forEach(Mirage::shatters);
    }

    /** One of them has been broken, by somebody. */
    void broke(Mirage m) {
        if (m.isRemoved()) return;
        images.remove(m);
        m.shatters();
        if (move() instanceof Flock f) f.broken(m);
    }

    /** Somebody has got at one of them: an arrow breaks it, a blow sends it into another. */
    void strikes(Mirage m, DamageSource source) {
        if (shot(source)) broke(m);
        else sent(m);
    }

    private void sent(Mirage m) {
        m.flung(next(m));
    }

    /** The nearest of the others for this one to fly into; if there is none left, the ray itself. */
    Entity next(Mirage m) {
        Entity into = images.stream().filter(o -> o != m && !o.isRemoved() && o.act() != Mirage.FLUNG).min(java.util.Comparator.comparingDouble(o -> o.distanceToSqr(m))).orElse(null);
        return into == null ? this : into;
    }

    /** There it is, the real one: down it comes, and none of the others is left. */
    void found() {
        if (dying() || asleep() || doing("daze")) return;
        plunges();
        burst(new Mote(0xF4F8FF, 4F, 14, Mote.STAR), centre(), 24, 1, 0.4);
        say(SoundEvents.GLASS_BREAK, 5F, 0.5F);
        shake(true);
        falls(false);
    }

    /** Down it comes. */
    private void falls(boolean shield) {
        brief = shield;
        startMove(daze);
    }

    // ------------------------------------------------------------------ being hurt

    @Override
    protected float suffers(DamageSource source, float amount, @Nullable Vec3 from) {
        if (doing("wake") && stage() == BossMove.Stage.WINDUP) return 0;
        if (!images.isEmpty() && (doing("ring") || doing("swoop") && shot(source))) {       // picked out from among them
            found();
            return amount;
        }
        if (doing("hunt") && (as() == Mirage.LIT || as() == Mirage.DRAWS) && shot(source)) {
            burst(new Mote(0xC9FF6A, 3F, 10), body.now.at, 20, 0.5, 0.3);        // right between the eyes, before it set off
            say(SoundEvents.PHANTOM_HURT, 4F, 0.5F);
            endMove();
            return amount;
        }
        return amount;
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected List<BossPhase<?>> createPhases() {
        leads("ring", "swoop", "hunt");
        leads("swoop", "hunt", "brood");
        leads("hunt", "swoop", "brood");
        leads("buffet", "swoop");
        leads("brood", "hunt");
        return List.of(new Act<>(this, "first", 0.8, this::choose, this::soars, this::waxes), new Act<>(this, "second", 0.5, this::choose, this::soars, this::waxes), new Act<>(this, "third", -1, this::choose, this::soars, this::waxes));
    }

    /** How high over the ground it stays. Nothing but an arrow gets there. */
    private static final double FLIES = 8.5;

    private int act() {
        return phaseIndex();
    }

    /** Round you, high up: it can be shot at any time, when there is anything of it to be seen. */
    private void soars() {
        as(-1);
        circle(prey(), 10, FLIES, 0.42 + 0.05 * act(), 7, null);
    }

    private void waxes() {
        if (act() == 0) return;
        since = 9;
        say(SoundEvents.AMETHYST_BLOCK_RESONATE, 5F, 0.6F + 0.2F * act());
        shine(centre(), 60, 1.6);
    }

    private BossMove<?> choose() {
        if (since++ >= 2) return ring;
        may(swoop, 4);
        may(hunt, 3);
        may(brood, young().isEmpty() && !cat(nearest()) ? 2 : 0);
        return pick();
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return asleep() || getY() > middle().y + 5 ? null : buffet;
    }

    private void shine(Vec3 at, int much, double wide) {
        burst(new Mote(0xEAF2FF, 2.6F, 12), at, much, wide, 0.12);
    }

    private final LairMove<CrescentRay> wake = new LairMove<>(this, "wake", 24, 42, 8, 4) {
        @Override
        public void windup(int t) {
            boss.wing(over(boss.position(), 10), 0.3, 9, boss.prey());
            boss.turnTo(boss.prey(), 6);
            if (t == 2) boss.say(SoundEvents.PHANTOM_FLAP, 6F, 0.35F);
        }

        @Override
        public void active(int t) {
            boss.wing(over(boss.position(), 9), 0.3, 9, boss.prey());
            boss.turnTo(boss.prey(), 8);
            if (t != 6) return;
            boss.say(SoundEvents.PHANTOM_AMBIENT, 6F, 0.3F);
            boss.say(SoundEvents.PHANTOM_BITE, 5F, 0.4F);
            boss.shake(true);
        }
    };

    // ---- it and its reflections, diving at people

    /** One of those that dive: a reflection, or the ray itself. */
    private final class Flier {
        /** Null: it is the ray. */
        @Nullable
        final Mirage image;
        /** Ticks since its turn came; less than 0 = not yet. */
        int clock = -1;
        boolean done, up;
        /** Ticks until it is where they will be; and how high the ground is under it. */
        int there = 9;
        double low;
        Vec3 from = Vec3.ZERO, way = new Vec3(0, 0, 1);
        final Set<LivingEntity> hit = new HashSet<>();

        Flier(@Nullable Mirage image) {
            this.image = image;
        }

        Vec3 centre() {
            return image == null ? CrescentRay.this.centre() : image.centre();
        }

        void act(int to) {
            if (image == null) as(to);
            else image.act(to);
        }

        void puts(Vec3 centre) {
            if (image == null) CrescentRay.this.puts(centre);
            else image.puts(centre, image.act());
        }

        void faces(Vec3 spot, float most) {
            if (image == null) heads(spot, most);
            else image.setYRot(Mth.approachDegrees(image.getYRot(), (float) Gait.yawOf(spot.subtract(image.position())), most));
        }

        void rolls(double by) {
            if (image == null) CrescentRay.this.rolls(by);
            else image.rolls(by);
        }

        boolean gone() {
            return done || image != null && (image.isRemoved() || image.act() == Mirage.FLUNG);
        }
    }

    /**
     * Any number of them, each with its turn. When it comes it lights up and stays where it is; the line it will take is drawn; and then
     * down through where you will be and up again on the far side. A reflection hurts less and that is the end of it.
     */
    private abstract class Flock extends LairMove<CrescentRay> {
        private static final int SHOWN = 14;
        protected final List<Flier> all = new ArrayList<>();
        private int broken, were;

        Flock(String id, int windup, int recover, int rest) {
            super(CrescentRay.this, id, windup, 420, recover, rest);
        }

        /** How fast they come, in blocks a tick. */
        protected double fast() {
            return 1.15;
        }

        /** Does it come down as soon as none of them is left, if at least one was broken, however the others went? If not, every one has to be broken. */
        protected boolean bare() {
            return false;
        }

        /** How long each is lit before it comes. */
        protected int lit() {
            return 26 - 4 * boss.act();
        }

        protected void sets(List<Flier> who) {
            all.clear();
            all.addAll(who);
            broken = 0;
            were = who.size() - 1;
        }

        @Override
        public void start() {
            super.start();
            boss.plunges();
            all.clear();
            broken = were = 0;
        }

        @Override
        public void stop() {
            boss.as(-1);
            boss.plunges();
        }

        /** One was broken, by somebody. Once there is nobody left for it to hide behind, down it comes. */
        void broken(Mirage m) {
            broken++;
            if (bare() ? boss.images.isEmpty() : broken >= were && were > 0) boss.found();
        }

        /** This one is gone by itself: it has missed, or it has hit. True if the ray has come down for it: in whatever order they went, it is the same. */
        private boolean spent(Flier f) {
            boss.images.remove(f.image);
            f.image.shatters();
            if (!bare() || broken == 0 || !boss.images.isEmpty()) return false;
            boss.found();
            return true;
        }

        /** Its turn, one tick of it. True if the ray itself has come down and this is over. */
        protected boolean flies(Flier f) {
            int t = ++f.clock, lit = Math.max(SHOWN, lit());
            if (t == 0) {
                f.act(Mirage.LIT);
                boss.level().playSound(null, BlockPos.containing(f.centre()), SoundEvents.AMETHYST_BLOCK_CHIME, boss.getSoundSource(), 5F, 1.4F);
                boss.shine(f.centre(), 14, 1);
            }
            if (t == lit - SHOWN) {
                f.from = f.centre();
                Vec3 d = boss.ahead(SHOWN + 5).subtract(f.from).multiply(1, 0, 1);
                f.way = d.lengthSqr() < 0.1 ? boss.forward() : d.normalize();
                f.there = (int) Math.max(9, d.length() / fast());
                Vec3 a = new Vec3(f.from.x, boss.middle().y, f.from.z);
                lane(a, a.add(f.way.scale(d.length() + 9)), 3.2, SHOWN, fast());
            }
            if (t == lit - 9) f.act(Mirage.DRAWS);                    // until now it was hardly more than its stars
            if (t < lit) {
                f.puts(f.centre());
                f.faces(t < lit - SHOWN ? boss.prey() : f.centre().add(f.way.scale(9)), 24);
                return false;
            }
            int q = t - lit;
            if (q == 0) {
                f.act(Mirage.DIVES);
                boss.level().playSound(null, BlockPos.containing(f.centre()), SoundEvents.PHANTOM_SWOOP, boss.getSoundSource(), 4F, f.image == null ? 0.5F : 0.8F);
            }
            if (q >= f.there + 13) {
                f.done = true;
                f.act(Mirage.HANGS);
                if (f.image == null) boss.wind(f.way.scale(0.5));
                else return spent(f);                                // it has missed, and that is the end of it
                return false;
            }
            Vec3 e = f.from.add(f.way.scale((q + 1) * fast()));
            double now = land(e.x, e.z), soon = land(e.x + f.way.x * 4, e.z + f.way.z * 4);
            f.low = q == 0 ? now : f.low + Mth.clamp(Math.max(now, soon) - f.low, -0.5, 1.3);          // up a slope before it is in it
            double low = f.low + 1.35, down = Mth.clamp((q + 1.0) / (f.there - 1), 0, 1), up = Mth.clamp((q - f.there - 4) / 9.0, 0, 1);
            f.puts(new Vec3(e.x, Mth.lerp(up * up, Mth.lerp(down * (2 - down), f.from.y, low), low + 6.5), e.z));
            f.faces(f.centre().add(f.way.scale(9)), 30);
            Vec3 nose = f.centre().add(f.way.scale(0.8));
            for (LivingEntity p : boss.challengers()) if (p.getBoundingBox().distanceToSqr(shown(p, nose, f.way.scale(fast()))) < 1.9 * 1.9 && f.hit.add(p)) {
                if (guards(p, f.centre().subtract(f.way))) {
                    boss.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, boss.getSoundSource(), 4F, 0.7F);
                    boss.burst(ParticleTypes.CRIT, p.getEyePosition(), 24, 0.4, 0.4);
                    if (f.image != null) {
                        boss.sent(f.image);                          // off it, and into another
                        return false;
                    }
                    p.push(f.way.x * 0.6, 0.15, f.way.z * 0.6);       // nose first into a shield
                    p.hurtMarked = true;
                    boss.take(boss.getMaxHealth() * 0.025F, p);
                    if (!boss.dying()) falls(true);
                    return true;
                }
                boss.level().playSound(null, p.blockPosition(), SoundEvents.PHANTOM_BITE, boss.getSoundSource(), 3F, 0.6F);
                if (boss.strike(p, f.image == null ? 9 : 5, f.way.scale(f.image == null ? 1.1 : 0.6).add(0, 0.45, 0))) boss.shine(p.position().add(0, 1, 0), 14, 0.4);
                if (f.image == null) continue;
                return spent(f);
            }
            return false;
        }
    }

    /** From wherever it is, and later on from two and from three sides at once: only one of them is real. */
    private final Flock swoop = new Flock("swoop", 14, 8, 5) {
        @Override
        public void windup(int t) {
            if (t == 0 && boss.shies()) {
                boss.endMove();
                return;
            }
            boss.wing(over(boss.prey().add(boss.position().subtract(boss.prey()).multiply(1, 0, 1).normalize().scale(15)), FLIES), 0.7, 14, boss.prey());
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                List<Flier> who = new ArrayList<>(List.of(new Flier(null)));
                Vec3 d = boss.centre().subtract(boss.prey());
                for (int i = 1; i <= boss.act(); i++) who.add(new Flier(boss.image(boss.prey().add(d.yRot((float) (Math.PI * 2 * i / (boss.act() + 1)))))));
                sets(who);
            }
            boolean any = false;
            for (int i = 0; i < all.size(); i++) {
                Flier f = all.get(i);
                if (f.gone()) continue;
                any = true;
                if (t >= i * 5 && flies(f)) return;
                if (!boss.doing("swoop")) return;
            }
            if (!any) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.as(-1);
            boss.wing(boss.position().add(boss.forward().scale(6)).add(0, 1.6, 0), 0.5, 8, null);
        }
    };

    /** The ring, in ticks: off it goes, away from you; round, and straight back in over your head, spinning; all of them out again; and they hang there. */
    private static final int AWAY = 16, COMES = 40, APART = 26;
    /** On the way in: when it has come about and begins to spin; when there are more of it. */
    private static final int SPINS = 10, MORE = 17;
    /** How far from the middle each of them flies while they spin, and how fast they do at last, in degrees a tick. */
    private static final double WHEEL = 2.1, ROLLS = 27;
    /** How far from you they hang: far enough apart that there is a lot of sky between any two, and time to pick one. */
    private static final double WIDE = 19;

    /**
     * It flies off, comes about, and then straight in over your head, rolling round the way it flies; and as it rolls it opens like a flower
     * and there are four of it, five, six, wing to wing round one middle, every one of them turning like the next. Over you all of them let go at
     * once, each its own way, and level out where they stay. It is the same every time, but for the way the real one takes. Watching does
     * not tell you which that is; its stars and its shadow do.
     */
    private final Flock ring = new Flock("ring", AWAY + COMES + APART + 6, 10, 10) {
        private final List<Flier> order = new ArrayList<>();
        private Vec3 mid = Vec3.ZERO, from = Vec3.ZERO, hub = Vec3.ZERO, along = new Vec3(0, 0, 1);
        private double turned, rolled, axis;
        private int next, shift, self;

        @Override
        public void start() {
            super.start();
            order.clear();
            boss.since = 0;
            boss.say(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 6F, 0.7F);
        }

        @Override
        protected double fast() {
            return 1.5;
        }

        @Override
        protected boolean bare() {
            return true;
        }

        private boolean flown(Flier f) {
            return f.image != null && (f.image.isRemoved() || f.image.act() == Mirage.FLUNG);
        }

        /** Where the one on this place hangs. */
        private Vec3 place(int i) {
            double a = turned + Math.PI * 2 * Math.floorMod(i + shift, all.size()) / all.size();
            return over(mid.add(Math.cos(a) * WIDE, 0, Math.sin(a) * WIDE), 7.6 + 0.5 * Math.sin(turned * 5 + Math.floorMod(i + shift, all.size()) * 2)).add(0, MIDDLE, 0);
        }

        /** Out from the middle of the wheel, for this one of them. */
        private Vec3 spoke(int i) {
            double a = Math.toRadians(roll(i));
            return new Vec3(0, Math.cos(a), 0).add(new Vec3(along.z, 0, -along.x).scale(Math.sin(a)));
        }

        /** How far over it is, its back to the outside; the real one goes on as it was. */
        private double roll(int i) {
            return rolled + 360.0 * (i - self) / Math.max(1, all.size());
        }

        /** They hang there, and go slowly round. */
        private void hangs() {
            mid = mid.lerp(boss.prey(), 0.1);
            turned += 0.009 + 0.002 * boss.act();
            for (int i = 0; i < all.size(); i++) {
                Flier f = all.get(i);
                if (flown(f) || f.up && !f.done) continue;
                Vec3 to = place(i);
                f.puts(f.done ? f.centre().lerp(to, 0.2) : to);
                f.faces(boss.prey(), 18);
                if (f.image == null && boss.tickCount % 2 == 0) boss.burst(new Mote(0x14141E, 3.4F, 9), new Vec3(to.x, land(to.x, to.z) + 0.1, to.z), 5, 0.7, 0);        // the only shadow there is
            }
        }

        private void comes(int t) {
            if (t == 0) {
                from = boss.centre();
                mid = boss.prey();
            }
            mid = mid.lerp(boss.prey(), 0.15);
            hub = over(mid, 8.2).add(0, MIDDLE, 0);
            Vec3 d = hub.subtract(from).multiply(1, 0, 1);
            if (d.lengthSqr() > 1) along = d.normalize();
            double q = (t + 1.0) / COMES, on = 0.3 * q + 0.7 * q * q, wide = WHEEL * Gait.ease((t - MORE) / 13.0);
            Vec3 at = from.lerp(hub, on);
            if (t >= SPINS) rolled += ROLLS * Math.min(1, (t - SPINS + 1) / 9.0);
            if (t == SPINS) {
                rolled = 0;
                boss.as(Mirage.SPINS);
                boss.say(SoundEvents.PHANTOM_SWOOP, 6F, 0.6F);
            }
            if (t == MORE) {
                int n = 4 + boss.act();
                self = boss.random.nextInt(n);
                shift = boss.random.nextInt(n);
                List<Flier> who = new ArrayList<>();
                for (int i = 0; i < n; i++) who.add(new Flier(i == self ? null : boss.image(at)));
                sets(who);
                boss.say(SoundEvents.ILLUSIONER_MIRROR_MOVE, 6F, 0.9F);
                boss.say(SoundEvents.AMETHYST_BLOCK_RESONATE, 6F, 0.7F);
            }
            Vec3 nose = at.add(along.scale(20));
            if (t < MORE) {
                boss.puts(at);
                boss.heads(nose, 24);
                boss.rolls(rolled);
                return;
            }
            for (int i = 0; i < all.size(); i++) {
                Flier f = all.get(i);
                if (flown(f)) continue;
                f.act(Mirage.SPINS);
                f.puts(at.add(spoke(i).scale(wide)));
                f.faces(nose, 30);
                f.rolls(roll(i));
                sparkles(f, 2);
            }
        }

        private void sparkles(Flier f, int every) {
            if (boss.tickCount % every == 0) boss.burst(new Mote(0xDDF4FF, 2.2F, 12, Mote.STAR), f.centre(), 2, 0.5, 0.05);
        }

        private void parts(int t) {
            if (t == 0) {
                axis = Math.atan2(along.z, along.x);
                turned = axis;
                boss.say(SoundEvents.ILLUSIONER_MIRROR_MOVE, 6F, 1.3F);
                boss.say(SoundEvents.PHANTOM_FLAP, 6F, 0.5F);
                boss.shine(hub, 40, 1.4);
            }
            mid = mid.lerp(boss.prey(), 0.1);
            double q = Math.min(1, (t + 1.0) / APART), out = 1 - Math.pow(1 - q, 2.3), in = (1 - q) * (1 - q), level = Gait.ease(t / 8.0);
            for (int i = 0; i < all.size(); i++) {
                Flier f = all.get(i);
                if (flown(f)) continue;
                Vec3 to = place(i), way = to.subtract(hub).multiply(1, 0, 1).normalize();
                f.act(q < 1 ? Mirage.PARTS : Mirage.HANGS);
                f.puts(hub.lerp(to, out).add(spoke(i).scale(WHEEL * in)));
                f.faces(t < 15 ? f.centre().add(way.scale(20)) : boss.prey(), t < 15 ? 38 : 19);        // away with it, and round at the end of it
                double r = roll(i);
                f.rolls(Mth.lerp(level, r, 360.0 * Math.round(r / 360)));
                if (t < 20) sparkles(f, 1);
            }
        }

        @Override
        public void windup(int t) {
            if (t < AWAY) {                                        // makes itself room
                Vec3 d = boss.position().subtract(boss.prey()).multiply(1, 0, 1);
                boss.wing(over(boss.prey().add((d.lengthSqr() < 1 ? boss.forward() : d.normalize()).scale(23)), 9), 0.95, 16, null);
            } else if (t < AWAY + COMES) comes(t - AWAY);
            else if (t < AWAY + COMES + APART) parts(t - AWAY - COMES);
            else {
                if (order.isEmpty()) {
                    order.addAll(all);
                    do Collections.shuffle(order); while (order.get(0).image == null || order.get(1).image == null);         // not straight away
                    next = 0;
                }
                hangs();
            }
        }

        @Override
        public void active(int t) {
            hangs();
            if (--next <= 0) {
                order.removeIf(Flier::gone);
                if (!order.isEmpty()) {
                    order.remove(0).up = true;
                    next = lit() + 14 - 3 * boss.act();
                }
            }
            boolean any = !order.isEmpty();
            for (Flier f : List.copyOf(all)) {
                if (f.gone() || !f.up) continue;
                any = true;
                if (flies(f) || !boss.doing("ring")) return;
            }
            if (!any) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            if (t == 0) boss.plunges();
            boss.as(-1);
            boss.wing(over(boss.position().add(boss.forward().scale(5)), FLIES), 0.4, 9, null);
        }
    };

    // ---- out of the dark

    /** Nothing to be seen; then it is there, behind you, with a cry. An arrow into it then, and it does not come. */
    private final Flock hunt = new Flock("hunt", 30, 9, 6) {
        @Override
        protected int lit() {
            return 18;
        }

        @Override
        public void windup(int t) {
            boss.as(FADED);
            LivingEntity e = boss.nearest();
            Vec3 look = e == null ? boss.forward() : e.getViewVector(1).multiply(1, 0, 1), behind = look.lengthSqr() < 0.01 ? boss.forward() : look.normalize().scale(-1);
            boss.wing(over(boss.prey().add(behind.scale(11)), 7), 1.0, 26, null);
            if (t % 9 == 0) boss.level().playSound(null, boss.blockPosition(), SoundEvents.PHANTOM_FLAP, boss.getSoundSource(), 1.6F, 0.5F);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                if (boss.shies()) {
                    boss.endMove();
                    return;
                }
                sets(List.of(new Flier(null)));
                boss.say(SoundEvents.PHANTOM_AMBIENT, 6F, 0.4F);
            }
            if (all.get(0).done) boss.nextStage();
            else flies(all.get(0));
        }

        @Override
        public void recover(int t) {
            boss.as(-1);
            boss.wing(boss.position().add(boss.forward().scale(6)).add(0, 1.6, 0), 0.5, 8, null);
        }
    };

    private final LairMove<CrescentRay> brood = new LairMove<>(this, "brood", 14, 16, 8, 6) {
        @Override
        public void windup(int t) {
            boss.hover(over(boss.position(), FLIES));
            if (t == 6) boss.say(SoundEvents.PHANTOM_AMBIENT, 6F, 0.3F);
        }

        @Override
        public void active(int t) {
            boss.hover(over(boss.position(), FLIES));
            if (t % 5 != 0 || t / 5 >= 2 + act() / 2 || !(boss.level() instanceof net.minecraft.server.level.ServerLevel l)) return;
            Mob m = Pack.creature("minecraft:phantom", l);
            if (m == null) return;
            Vec3 at = boss.body.now.tail[6];
            m.moveTo(at.x, at.y, at.z, boss.getYRot() + 180, 0);
            m.addTag(YOUNG);
            m.setPersistenceRequired();
            m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 12000, 0, false, false));
            m.setTarget(boss.nearest());
            l.addFreshEntity(m);
            brooded.add(m);
            boss.burst(new Mote(0x2A3266, 3F, 16), at, 24, 0.5, 0.08);
            boss.say(SoundEvents.PHANTOM_FLAP, 3F, 1.2F);
        }
    };

    private final LairMove<CrescentRay> daze = new LairMove<>(this, "daze", 9, STUN - 20, 14, 6) {
        @Override
        public void start() {
            super.start();
            boss.as(-1);
            boss.plunges();
            boss.side(boss.random.nextBoolean() ? 1 : -1);
            boss.say(SoundEvents.PHANTOM_HURT, 6F, 0.4F);
            boss.shine(boss.centre(), 60, 1.6);
        }

        private void lies() {
            Vec3 c = boss.centre();
            puts(new Vec3(c.x, Mth.lerp(0.3, c.y, land(c.x, c.z) + 0.85), c.z));
        }

        @Override
        public void windup(int t) {
            lies();
        }

        @Override
        public void active(int t) {
            lies();
            if (t > 12 && boss.comesRound() || brief && t > 54) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            if (t == 0) boss.say(SoundEvents.PHANTOM_FLAP, 5F, 0.4F);
            boss.wing(over(boss.position(), FLIES), 0.5, 10, boss.prey());
        }
    };
    private final LairMove<CrescentRay> buffet = new LairMove<>(this, "buffet", 8, 6, 8, 3) {
        @Override
        public void windup(int t) {
            boss.hover(over(boss.position(), 2.6));
            boss.turnTo(boss.prey(), 20);
        }

        @Override
        public void active(int t) {
            boss.hover(over(boss.position(), 3.4));
            if (t != 1) return;
            boss.say(SoundEvents.PHANTOM_FLAP, 6F, 0.4F);
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.4F);
            for (LivingEntity e : near(new Vec3(boss.getX(), boss.middle().y + 1.2, boss.getZ()), 6.5, -1)) boss.shove(e, 0.5);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                boss.burst(ParticleTypes.CLOUD, boss.middle().add(boss.getX() - boss.middle().x + Math.cos(a) * 3, 0.4, boss.getZ() - boss.middle().z + Math.sin(a) * 3), 3, 0.4, 0.08);
            }
        }
    };

    /** All of it lit once more; then it comes down, and its stars go home. */
    private final LairMove<CrescentRay> death = new LairMove<>(this, "death", 40, 48, 1, 0) {
        private Vec3 c = Vec3.ZERO;

        @Override
        public void start() {
            super.start();
            c = boss.centre();
            boss.as(-1);
            boss.plunges();
            boss.young().forEach(Mob::discard);
            boss.say(SoundEvents.PHANTOM_DEATH, 6F, 0.4F);
        }

        @Override
        public void windup(int t) {
            c = c.lerp(new Vec3(boss.middle().x, boss.middle().y + 5.5, boss.middle().z), 0.07);
            puts(c);
            if (t % 10 == 5) boss.shine(c, 24, 1.4);
        }

        @Override
        public void active(int t) {
            c = new Vec3(c.x, Math.max(boss.middle().y + 0.5, c.y - 0.02 - 0.006 * t), c.z);
            puts(c);
            if (t % 9 == 0) boss.say(SoundEvents.AMETHYST_BLOCK_RESONATE, 5F, 0.8F + t * 0.015F);
            if (t == 34) {
                boss.say(SoundEvents.PHANTOM_FLAP, 5F, 0.3F);
                boss.ripples(c, 7);
            }
            if (boss.level() instanceof net.minecraft.server.level.ServerLevel l) for (int k = 0; k < 2; k++) {
                Vec3 at = boss.centre().lerp(boss.body.tip(boss.random.nextInt(2)), boss.random.nextDouble());
                l.sendParticles(new Mote(0xF4F8FF, 2.4F, 34, Mote.STAR), at.x, at.y, at.z, 0, 0, 1, 0, 0.28);
            }
            if (t == 47) {
                boss.shine(boss.centre(), 90, 1.8);
                boss.burst(new Mote(0xF4F8FF, 3.4F, 30, Mote.STAR), boss.centre(), 50, 1.8, 0.4);
                boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.5F);
                boss.end();
            }
        }
    };
}
