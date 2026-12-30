package IGoByJake.quicreate.boss.mars;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.Act;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.LairMove;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.core.Quarry;
import IGoByJake.quicreate.boss.entity.Critter;
import IGoByJake.quicreate.boss.entity.Field;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Pack;
import IGoByJake.quicreate.boss.entity.Ray;
import IGoByJake.quicreate.boss.entity.Shot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.VanillaGameEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The dire mole: what the underzealots pray to. It stands in the ground to its waist, goes through it as others go through
 * water, and has no eyes in its face.
 * <p>
 * It feels footsteps, and its hands go where it last felt some: sneak, or stand still, and it digs in the wrong place. Until they
 * have prayed the dark down over the room: then the star on its nose stands open round the one eye it has, it knows where you are
 * whatever you do, and it is no longer an animal that digs. That lasts as long as the storm does, or until someone strikes the eye:
 * that puts it on its hands.
 */
public class DireMole extends Quarry {
    public static final double ARENA = 20;
    /** Ticks it remembers where it felt something. */
    private static final int REMEMBERS = 90;
    private static final int HEAD = 0, CHEST = 1, BELLY = 2, HAND = 3, NOSE = 5, STORM = 6;
    /** How high the eye of the storm stands, how far under it the clouds go round (over it, so that it looks down out of the middle of them), and how large it is. */
    private static final double HANGS = 9.6, CLOUDS = -0.7, BIG = 2.6;
    /** Once it has been struck it does not stay where it is any more: so far out it goes round the room. */
    private static final double ROUNDS = 9.5;
    /** How much of the storm there is, 0 to 1; and how far round it has got. */
    private double drift, driftO, round, roundO;
    /** How hard a blow to either of the two eyes has to be, in one or in several. */
    private static final float SORE = 7;
    private static final EntityDataAccessor<Boolean> ROAMS = SynchedEntityData.defineId(DireMole.class, EntityDataSerializers.BOOLEAN);
    /** The dark hangs over the room, and the eye in it. */
    private static final EntityDataAccessor<Boolean> CLOUD = SynchedEntityData.defineId(DireMole.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SEES = SynchedEntityData.defineId(DireMole.class, EntityDataSerializers.BOOLEAN);

    public final MoleBody body = new MoleBody();
    private final MoleBody.Frame frame = new MoleBody.Frame();
    @Nullable
    private Vec3 trace;
    private int tracedAt = -9999, called = -9999, storm;
    /** Whom everything looks at from the roof just now; see client/Spy. */
    private static final EntityDataAccessor<Integer> SPIED = SynchedEntityData.defineId(DireMole.class, EntityDataSerializers.INT);

    /** Whom it has in its hands; -1 = nobody. */
    private static final EntityDataAccessor<Integer> CAUGHT = SynchedEntityData.defineId(DireMole.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<org.joml.Vector3f> ROOF = SynchedEntityData.defineId(DireMole.class, EntityDataSerializers.VECTOR3);

    private float sore;
    /** Those who have come up to pray to it. */
    private final List<Mob> flock = new ArrayList<>();
    /** The one its eye is on. */
    @Nullable
    private LivingEntity marked;

    public DireMole(EntityType<? extends DireMole> type, Level level) {
        super(type, level, 0xEE7C84);
        barColour(BossEvent.BossBarColor.PINK);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected java.util.Set<String> high() {
        return java.util.Set.of("maelstrom", "rite");
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return under() || peaceful() ? null : cuff;
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 4);
    }

    // ------------------------------------------------------------------ what it knows

    /** Every step and blow the game itself tells of comes to it through the ground. */
    public static void trodden(VanillaGameEvent event) {
        if (event.getLevel().isClientSide) return;
        Entity by = event.getCause();
        if (by == null || by.isSpectator() || by instanceof Quarry || by instanceof Critter) return;
        Entity who = by instanceof Projectile p && p.getOwner() != null ? p.getOwner() : by;
        if (who instanceof Quarry || by instanceof Projectile) return;
        if (event.getVanillaEvent() == GameEvent.STEP && by.isDiscrete()) return;
        for (DireMole m : event.getLevel().getEntitiesOfClass(DireMole.class, by.getBoundingBox().inflate(44))) m.feels(event.getEventPosition(), who);
    }

    /** Something trod there. With several people about it keeps to the one it is after, unless that one has gone quiet. */
    public void feels(Vec3 at, @Nullable Entity who) {
        if (asleep() || dying() || at.subtract(middle()).horizontalDistance() > ARENA + 6) return;
        if (who != null && !lost() && who != nearest()) return;
        trace = at;
        tracedAt = tickCount;
    }

    /** Nothing has moved for so long that it has no idea. */
    public boolean lost() {
        return trace == null || tickCount - tracedAt > REMEMBERS;
    }

    /** Where it felt someone last. Where they are, once its eye is open. */
    @Override
    public Vec3 prey() {
        if (sees() && marked != null) return quarry();
        return trace == null ? middle() : trace;
    }

    /** The one its eye is on, wherever they have got to; if they are gone, where they were. */
    private Vec3 quarry() {
        if (marked != null && marked.isAlive() && challengers().contains(marked)) {
            trace = marked.position();
            tracedAt = tickCount;
        }
        return trace == null ? middle() : trace;
    }

    /** The eye in the star is open: only while the storm is up, and from the prayer that brings it. The same on both sides. */
    public boolean sees() {
        return entityData.get(SEES);
    }

    /** Opens it, on one of those who are here. */
    private void opens() {
        List<LivingEntity> all = rivals();
        if (all.isEmpty()) return;
        marked = all.get(random.nextInt(all.size()));
        sore = 0;
        entityData.set(SEES, true);
        say(Pack.sound("alexscaves:beholder_enter", SoundEvents.WARDEN_SONIC_CHARGE), 3F, 1F);
        darts(new Mote(0xE81C0C, 3.4F, 14), nose(), 36, 0.55, 0.5);
    }

    /** It is shut again. */
    private void shuts() {
        entityData.set(SPIED, -1);
        entityData.set(SEES, false);
        marked = null;
        sore = 0;
    }

    /** Does the dark hang over the room? They have prayed for it, and it stays until its own eye is struck. The same on both sides. */
    public boolean clouded() {
        return entityData.get(CLOUD);
    }

    /** When its eye was last struck, and how much of a blow it has had. */
    private int calmed = -9999;
    /** How often somebody has put that eye out. After the second time it is done lurking. */
    private int broken;
    private float dimmed;

    /** Its eye is struck: the clouds go, and whatever has come out of them, and the one in the star falls shut. The mole itself is none the worse for it. */
    private void clears() {
        for (int i = 0; i < 3; i++) burst(new Mote(i == 0 ? 0xE81C0C : 0x0A0608, 3.6F, 30), eye(), 50, 1.4 + i * 0.6, 0.3);
        say(Pack.sound("alexscaves:forsaken_screech", SoundEvents.WITHER_HURT), 4F, 1.2F);
        parts(false);
        shuts();                                                   // it saw by that dark
        entityData.set(ROAMS, true);                               // the next one does not stay where it can be reached so easily
        calmed = tickCount;
        broken++;
    }

    private void parts(boolean comes) {
        if (!comes) {
            hunters.forEach(h -> h.end(null));
            hunters.clear();
        }
        if (clouded() == comes || !(level() instanceof ServerLevel l)) return;
        entityData.set(CLOUD, comes);
        dimmed = 0;
        Vec3 o = hangs();
        l.playSound(null, o.x, o.y, o.z, comes ? Pack.sound("alexscaves:dark_cloud_appear", SoundEvents.WITHER_SPAWN) : Pack.sound("alexscaves:dark_cloud_disappear", SoundEvents.WITHER_HURT), getSoundSource(), 4F, 0.8F);
        burst(new Mote(comes ? 0x0A0608 : 0x9C1108, 5F, 24), o, 90, 2.6, comes ? 0.05 : 0.4);
        storm = 0;
    }

    /** The storm: a wide wheel of cloud up under the roof, and the eye over it. */
    private void looms() {
        if (drift < 0.2 || spied() >= 0 || !(level() instanceof ServerLevel l)) return;
        Vec3 o = eye().add(0, -CLOUDS, 0);
        int many = (int) (34 * drift);
        for (int i = 0; i < many; i++) {
            double a = random.nextDouble() * 6.283, d = 1.7 + Math.sqrt(random.nextDouble()) * 5.6, fast = 0.22 + 0.075 * d;
            boolean red = random.nextInt(9) == 0;
            l.sendParticles(new Mote(red ? 0x8A1208 : random.nextInt(4) == 0 ? 0x1E1216 : 0x0A0608, red ? 3.2F : 4.8F, 17), o.x + Math.cos(a) * d, o.y + random.nextGaussian() * 0.35 + d * 0.09, o.z + Math.sin(a) * d, 0, -Math.sin(a) * fast - Math.cos(a) * 0.03 * d, 0.01, Math.cos(a) * fast - Math.sin(a) * 0.03 * d, 1);
        }
        if (tickCount % 3 == 0) {                                  // fire round the eye itself
            double a = random.nextDouble() * 6.283;
            l.sendParticles(new Mote(0xE81C0C, 2.8F, 12), o.x + Math.cos(a) * BIG * 0.75, o.y + CLOUDS + Math.sin(a) * BIG * 0.4, o.z + Math.sin(a) * BIG * 0.75, 0, 0, 0.05, 0, 1);
        }
        if (tickCount % 70 == 0) l.playSound(null, o.x, o.y, o.z, Pack.sound("alexscaves:beholder_idle", SoundEvents.WARDEN_HEARTBEAT), getSoundSource(), 3F, 0.6F);
    }

    /** Where the storm stands: over the altar, until it has been struck once; from then on it goes round and round the room. */
    private Vec3 hangs() {
        return hangs(round);
    }

    private Vec3 hangs(double a) {
        double far = ROUNDS * Mth.clamp(a / 1.2, 0, 1);
        return middle().add(Math.cos(a) * far, HANGS, Math.sin(a) * far);
    }

    /** The eye in the star on its nose. It stays there. */
    public Vec3 nose() {
        return body.now.nose();
    }

    /** The other one, over the storm: a blow to it is the end of the clouds. It belongs to them, not to the mole. The same on both sides. */
    public Vec3 eye() {
        return eye(drift, round, tickCount);
    }

    private Vec3 eye(double d, double a, double age) {
        return hangs(a).add(0, 0.25 * Math.sin(age * 0.07) - 1.5 * (1 - Gait.ease(d)), 0);
    }

    public boolean roams() {
        return entityData.get(ROAMS);
    }

    /** Did this land on the eye in its star? */
    private boolean blinds(DamageSource source) {
        if (!sees() || body.now.head == null) return false;
        return !under() && (struck() == NOSE || meets(source, nose(), 1.0));
    }

    /** Or on the one over the storm? */
    private boolean dims(DamageSource source) {
        return clouded() && drift > 0.5 && (struck() == STORM || meets(source, eye(), BIG * 0.62));
    }

    @Nullable
    public LivingEntity marked() {
        return marked;
    }

    /** The id of whoever sees themselves from the roof just now; -1 = nobody. The same on both sides. */
    public int spied() {
        return entityData.get(SPIED);
    }

    /** Just under the eye that hangs in the middle of the roof. */
    public Vec3 eyeInRoof() {
        return new Vec3(entityData.get(ROOF));
    }

    // ------------------------------------------------------------------ body

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 2.3F, 1.7F), new BossPart(this, 3.2F, 1.9F), new BossPart(this, 3.5F, 1.8F), new BossPart(this, 1.5F, 1.3F), new BossPart(this, 1.5F, 1.3F), new BossPart(this, 1.3F, 1.3F), new BossPart(this, 2.8F, 2.8F)};
    }

    @Override
    protected void placeParts(BossPart[] parts) {
        if (body.now.head == null) return;
        parts[HEAD].middle(body.now.head);
        parts[CHEST].middle(body.now.chest.add(body.now.chestUp.scale(0.5)));
        parts[BELLY].middle(body.now.waist.add(body.now.waistUp.scale(0.7)));
        for (int i = 0; i < 2; i++) parts[HAND + i].middle(body.now.blade(i));
        parts[NOSE].middle(nose());
        parts[STORM].middle(clouded() && drift > 0.5 ? eye() : position().add(0, -6, 0));      // out of everyone's way
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        MoleBody.pose(body, move, stage, t, n, asleep(), sees(), side(), tickCount);
        driftO = drift;
        drift = Mth.clamp(drift + (clouded() && !dying() ? 0.035 : -0.12), 0, 1);
        roundO = round;
        if (!roams()) round = roundO = 0;
        else if (drift > 0) round += 0.0125 * drift;
        body.tick(position(), getYRot(), asleep() ? 0 : Mth.wrapDegrees(yHeadRot - getYRot()), this::ground);
        for (int i = 0; i < 2; i++) if ((body.dug >> i & 1) != 0) foot(i, body.now.blade(i), 0.6);
        if (caught() >= 0 && doing("grab") && level().getEntity(caught()) instanceof LivingEntity e) {
            Vec3 held = body.now.hand[0].add(body.now.hand[1]).scale(0.5).add(body.now.chestWay).add(0, -0.3, 0);
            carries(e, stage() == BossMove.Stage.ACTIVE && stageTicks() < 5 ? e.position().add(0, e.getBbHeight() * 0.35, 0).lerp(held, 0.45) : held);      // swept in, not there at once
        }
    }

    @Override
    protected SoundEvent footfall() {
        return SoundEvents.ROOTED_DIRT_BREAK;
    }

    /** The more it has been hurt, the more eyes open in its fur. */
    @Override
    public String skin() {
        return asleep() || phaseIndex() == 0 ? "" : "_" + Math.min(2, phaseIndex());
    }

    /** Nothing of it is out of the ground. The same on both sides. */
    public boolean under() {
        return !asleep() && body.ready() && body.now.rise < 0.3;
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !under();
    }

    @Override
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready()) return;
        frame.between(body.before, body.now, partial);
        MoleBody.place(frame, age, 0.6, true, out);
        double d = Mth.lerp(partial, driftO, drift);
        if (d <= 0 || spied() >= 0) return;                        // whoever looks out of it does not see it
        Vec3 at = eye(d, Mth.lerp(partial, roundO, round), age);
        net.minecraft.world.entity.player.Player p = level().getNearestPlayer(getX(), getY(), getZ(), 48, false);
        Vec3 way = p == null ? new Vec3(0, -0.5, 1).normalize() : p.getEyePosition(partial).subtract(at).normalize();
        double big = MoleBody.SIZE * BIG * 1.9 * Gait.ease(d) * (1 + 0.03 * Math.sin(age * 0.4)), blink = Math.sin(age * 0.083) > 0.985 ? 0.15 : 1;
        out.piece("eye", at, way, Pieces.square(way, new Vec3(0, 1, 0)), big * (0.9 + 0.1 * blink), big, blink);
    }

    @Override
    protected double arena() {
        return ARENA;
    }

    @Override
    protected double wakesAt() {
        return 10;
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
    protected int turnWeight() {
        return 8;
    }

    /** It is in the ground, not on it: nothing holds it up and nothing stops it. */
    @Override
    public void tick() {
        noPhysics = true;
        setNoGravity(true);
        super.tick();
        if (doing("maelstrom") && stage() == BossMove.Stage.ACTIVE && stageTicks() < 88) tugs(e -> {
            Vec3 d = position().subtract(e.position()).multiply(1, 0, 1);
            double far = d.length();
            if (far > 19 || far < 2.4) return null;
            d = d.scale(1 / far);
            return d.scale(e.onGround() ? 0.05 : 0.028).add(new Vec3(-d.z, 0, d.x).scale(0.014));
        });
        if (!level().isClientSide && !isRemoved() && home != null && Math.abs(getY() - middle().y) > 0.01) setPos(getX(), middle().y, getZ());
    }

    @Override
    protected void settled() {
        trace = null;
        shuts();
        called = -9999;
        parts(false);
        calmed = -9999;
        broken = 0;
        entityData.set(ROAMS, false);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (asleep() || isRemoved()) return;
        if (sees()) {
            if (marked == null || !marked.isAlive() || !challengers().contains(marked)) opens();                // that one is gone: the next
            if (tickCount % 90 == 0) say(Pack.sound("alexscaves:beholder_idle", SoundEvents.SNIFFER_SNIFFING), 2F, 0.8F);
        }
        storms();
        if (spied() >= 0 && !doing("bore") && !doing("grab")) entityData.set(SPIED, -1);
        looms();
        haunts();
        flock.removeIf(m -> !m.isAlive());
        Vec3 v = getDeltaMovement();
        setDeltaMovement(v.x, 0, v.z);
        if (v.horizontalDistance() < 0.07 || tickCount % 3 != 0) return;
        burst(soil(), position().add(0, 0.2, 0), 5, under() ? 0.7 : 1.5, 0.1);
        if (tickCount % 12 == 0) say(SoundEvents.ROOTED_DIRT_STEP, 2.4F, 0.5F);
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected List<BossPhase<?>> createPhases() {
        breakers("slam", "bore", "grab");
        leads("cuff", "bore", "slam");
        leads("rake", "slam", "toss");
        leads("grab", "maelstrom", "rake");
        leads("maelstrom", "slam", "bore");
        leads("slam", "rake", "toss");
        return List.of(new Act<>(this, "topsoil", 0.8, this::choose, this::range, () -> { }), new Act<>(this, "clay", 0.55, this::choose, this::range, () -> startMove(rite)),
                new Act<>(this, "bedrock", -1, this::choose, this::range, () -> startMove(rite)));
    }

    /** Between blows it comes round through the ground at a little distance, pulling itself along. */
    private void range() {
        double wild = broken >= 2 ? 3 : 1;                           // the last of it: three times as fast, all over the place
        if (sees()) prowl(prey(), 5, (0.27 + 0.03 * phaseIndex()) * wild, 10 * Math.min(2, wild));          // it never lets go of you now
        else prowl(prey(), 6.5, (0.16 + 0.03 * phaseIndex()) * wild, 6 * wild);
    }

    private BossMove<?> choose() {
        int act = phaseIndex();
        boolean has = sees();
        Vec3 at = prey();
        double far = at.subtract(position()).horizontalDistance();
        if (!has && possessed == null && flock.size() < 2 && tickCount - called > 420 - 60 * act) return call;
        if (has) {
            may(maelstrom, 6);
            may(bore, 5);
            may(rake, 4);
            may(slam, 4);
            return pick();
        }
        may(rake, far < 6.5 ? 7 : 1);
        may(slam, far < 9 ? 6 : 1);
        may(toss, far < 5 ? 4 : 0);
        may(bore, far > 9 ? 7 : 2 + act);
        may(rite, act > 0 && !clouded() && tickCount - calmed > 400 ? 6 : 0);
        return pick();
    }

    public boolean open() {
        return doing("stunned") && stage() != BossMove.Stage.RECOVER;
    }

    @Override
    protected float suffers(DamageSource source, float amount, @Nullable Vec3 from) {
        if (doing("wake")) return 0;
        if (dims(source)) {
            dimmed += amount;
            burst(new Mote(0xE81C0C, 3F, 12), eye(), 24, 0.5, 0.3);
            say(SoundEvents.SLIME_BLOCK_BREAK, 2F, 0.7F);
            if (dimmed >= SORE) clears();
            return amount;
        }
        if (under()) return 0;
        if (source.getEntity() != null) {                          // that it felt, wherever it came from
            trace = source.getEntity().position();
            tracedAt = tickCount;
        }
        if (blinds(source)) {
            sore += amount;
            if (sore >= SORE) say(Pack.sound("alexscaves:forsaken_screech", SoundEvents.SNIFFER_DEATH), 3F, 0.9F);
            burst(new Mote(0xE81C0C, 3F, 12), nose(), 24, 0.5, 0.3);
            say(SoundEvents.SLIME_BLOCK_BREAK, 2F, 0.7F);
            if (sore >= SORE) {
                shuts();
                if (!open()) startMove(stunned);
            }
            return amount * 1.5F;
        }
        double soft = open() ? 1.6 : doing("grab") && stage() == BossMove.Stage.RECOVER ? 1.3 : 1;
        return (float) (amount * soft * (struck() == HAND || struck() == HAND + 1 ? 0.8 : struck() == HEAD ? 1.15 : 1));
    }

    @Override
    protected void wounded(DamageSource source, float amount) {
        if (tickCount % 4 == 0) say(SoundEvents.SNIFFER_HURT, 2F, 0.6F);
    }

    /** Always what this place is built of, whatever happens to lie under it. */
    private static BlockState stone(int i) {
        return i % 3 == 0 ? SunkenShrine.other("alexscaves:guanostone_bricks", Blocks.CUT_RED_SANDSTONE) : SunkenShrine.other("alexscaves:guanostone", Blocks.RED_SANDSTONE);
    }

    private void spray(Vec3 at, int count, double wide, double speed) {
        burst(soil(), at, count, wide, speed);
        burst(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, stone(0)), at, count, wide, speed);
    }

    /** Hurts everyone round this spot and throws them outward. */
    private void lands(Vec3 spot, double wide, float damage, double push, double up) {
        for (LivingEntity e : challengers()) {
            Vec3 d = e.position().subtract(spot);
            if (d.horizontalDistance() < wide && Math.abs(d.y) < 2.6) strike(e, damage, (d.horizontalDistance() < 0.1 ? forward() : d.multiply(1, 0, 1).normalize()).scale(push).add(0, up, 0));
        }
    }

    private final LairMove<DireMole> wake = new LairMove<>(this, "wake", 28, 40, 26, 14) {
        @Override
        public void windup(int t) {
            if (t % 7 == 0) boss.say(SoundEvents.SNIFFER_SNIFFING, 3F, 0.6F);
            if (t > 14) boss.spray(boss.position(), 6, 1.2, 0.15);
        }

        @Override
        public void active(int t) {
            boss.heralds(t - 7, boss.body.now.head.add(boss.body.now.headWay.scale(0.9)), boss.position(), glow);
            if (t != 2) return;
            boss.say(SoundEvents.RAVAGER_ROAR, 4F, 1.25F);
            boss.say(SoundEvents.GENERIC_EXPLODE, 2F, 0.7F);
            boss.spray(boss.position().add(0, 1, 0), 120, 1.8, 0.4);
            boss.shake(true);
            LivingEntity e = boss.nearest();
            if (e != null) boss.feels(e.position(), e);
        }

        @Override
        public void recover(int t) {
            boss.turnTo(prey(), 6);
        }
    };

    // ---- by feel

    /** One spade, flat across the front, and then the other one back. */
    private final LairMove<DireMole> rake = new LairMove<>(this, "rake", 14, 11, 7, 5) {
        private int swings;
        private boolean again;

        @Override
        public void start() {
            super.start();
            if (!again) {
                swings = boss.phaseIndex() > 0 ? 3 : 2;
                boss.side(boss.random.nextBoolean() ? 1 : -1);
            }
            again = false;
        }

        @Override
        public void windup(int t) {
            if (t < 6) {
                boss.turnTo(prey(), 10);
                if (far() > 4) boss.dash(boss.forward().scale(Math.min(0.5, (far() - 4) * 0.2)));
            }
            if (t != 6) return;
            Vec3 way = boss.forward();
            fan(boss.position(), way, 72, 5.5, 11).turns(boss.side());
            boss.say(SoundEvents.RAVAGER_AMBIENT, 2F, 1.3F);
        }

        @Override
        public void active(int t) {
            if (t == 1) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.5F);
            if (t > 6 || t < 1) return;
            Vec3 left = Gait.left(boss.getYRot());
            boss.spray(boss.floor(boss.body.now.blade(boss.side() > 0 ? 0 : 1)).add(0, 0.2, 0), 8, 0.5, 0.2);
            if (t == 3) for (LivingEntity e : near(boss.position().add(0, 1, 0), 5.5, 0.35)) boss.strike(e, 9, left.scale(-boss.side() * 1.3).add(boss.forward().scale(0.35)).add(0, 0.35, 0));
        }

        @Override
        public void recover(int t) {
            if (t != 4 || --swings <= 0) return;
            boss.side(-boss.side());
            again = true;
            boss.startMove(rake);
        }
    }.suits(0, 7, 0, 100);

    /** Both spades down in front of it, and the ground jumps. They are stuck for a moment. */
    private final LairMove<DireMole> slam = new LairMove<>(this, "slam", 20, 8, 14, 6) {
        private Vec3 at = Vec3.ZERO;

        @Override
        public void windup(int t) {
            if (t < 8) {
                boss.turnTo(prey(), 9);
                if (far() > 3.8) boss.dash(boss.forward().scale(Math.min(0.42, (far() - 3.8) * 0.16)));
                else if (far() < 2.4) boss.dash(boss.forward().scale(-0.22));
            }
            if (t == 8) {
                at = boss.floor(boss.position().add(boss.forward().scale(4.2)));
                warn(at, 2.7, 17).breaks();
                boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 0.7F);
            }
        }

        @Override
        public void active(int t) {
            if (t != 3) return;
            boss.spray(at.add(0, 0.4, 0), 70, 1.3, 0.35);
            boss.quake(at, 13 + boss.phaseIndex() * 3, 6);
            for (LivingEntity e : at(at.add(0, 0.8, 0), 2.8)) boss.smashes(e, 12, away(e, 1.3, 0.55));
        }
    }.suits(0, 9.5, 0, 80);

    /** Right up against it: in under your feet with both, and over its shoulder. */
    private final LairMove<DireMole> toss = new LairMove<>(this, "toss", 14, 12, 8, 6) {
        private Vec3 at = Vec3.ZERO;

        @Override
        public void windup(int t) {
            if (t < 5) boss.turnTo(prey(), 11);
            if (t == 5) {
                boss.side(boss.random.nextBoolean() ? 1 : -1);
                at = boss.floor(boss.position().add(boss.forward().scale(3)));
                warn(at, 2.2, 13);
            }
            if (t > 5) boss.spray(at, 4, 0.8, 0.1);
        }

        @Override
        public void active(int t) {
            if (t == 1) boss.say(SoundEvents.SHOVEL_FLATTEN, 4F, 0.6F);
            if (t != 3) return;
            boss.spray(at.add(0, 0.6, 0), 60, 0.9, 0.45);
            for (LivingEntity e : at(at.add(0, 0.8, 0), 2.4)) boss.strike(e, 7, boss.forward().scale(-0.45).add(0, 1.15, 0));
        }
    }.suits(0, 5, 0, 60);

    /** Both hands together and apart. It hurts nobody; it is alone again. */
    private final LairMove<DireMole> cuff = new LairMove<>(this, "cuff", 7, 7, 7, 2) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 10);
        }

        @Override
        public void active(int t) {
            if (t != 1) return;
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.4F);
            boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 1.3F);
            boss.spray(boss.position().add(0, 0.6, 0), 50, 2.2, 0.35);
            shove(7.5, -1, 0.42);
        }
    };

    private void dives(int t) {
        if (t < 19) turnTo(prey(), 6);
        if (t % 5 == 1 && t < 15) say(SoundEvents.ROOTED_DIRT_STEP, 2F, 0.7F + (t % 10) * 0.04F);          // pat, pat
        if (t == 16) say(SoundEvents.SNIFFER_SNIFFING, 3F, 0.6F);
        if (t == 20) say(Pack.sound("alexscaves:underzealot_dig", SoundEvents.SNIFFER_DIGGING), 4F, 0.6F);
        if (t > 21) {
            spray(position(), 14, 1.4, 0.25);
            shake(false);
        }
    }

    /** Along under the floor, a heap of earth with something in it. It cannot turn tightly down there. */
    private void tunnel(int t, Vec3 to, double speed, int least) {
        double left = to.subtract(fingers()).multiply(1, 0, 1).length();
        run(to, t > least ? Math.min(speed, 0.1 + left * 0.075) : speed, left < 3 ? 14 : 8);      // it slows down as it gets there, or it goes by
        if (t % 8 == 0) say(SoundEvents.SNIFFER_DIGGING, 3F, 0.5F);
        if (t > least - 10) clutches(3);
        if (left < 1 && t > least || t >= (sees() ? 108 : 84)) nextStage();
    }

    /** Between its two hands, on the floor. */
    private Vec3 fingers() {
        return position().add(forward().scale(REACHES));
    }

    private static final double REACHES = 1.9;

    /** Whoever the fingers already touch does not get away so quickly; and when it comes up out of the ground, not at all. */
    private void clutches(int strong) {
        for (LivingEntity e : challengers()) if (Math.abs(e.getY() - middle().y) < 1.2 && e.position().subtract(fingers()).horizontalDistance() < 2.9)
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 10, strong, false, false));
    }

    /** For checks: whom it has in its hands. -1 = nobody. */
    public int caught() {
        return entityData.get(CAUGHT);
    }

    /**
     * The end of every dig: both hands wide open round where you are, and shut. If you are in them you stay where you were looking from,
     * and watch it have three good bites of you before it throws you at the wall; only then are you behind your own eyes again. Enough
     * blows meanwhile, yours or a friend's, and it drops you. If you are not in them it stands there with its whole belly out.
     */
    private final LairMove<DireMole> grab = new LairMove<>(this, "grab", 16, 54, 18, 6) {
        private static final float ENOUGH_TO_LET_GO = 22;
        /** How far round the mark its hands sweep up whoever is there, and how far ahead of itself it can come up. */
        private static final double WIDE = 3.5, FARTHEST = 4.8;
        @Nullable
        private LivingEntity has;
        private Vec3 at = Vec3.ZERO;

        @Override
        public void start() {
            super.start();
            has = null;
            boss.side(1);
        }

        @Override
        public void windup(int t) {
            clutches(t < 4 ? 4 : 6);                               // the closer it is to coming up, the less they get away
            if (t < 6) {                                           // where they will be if they just keep going: one has to turn away from it
                LivingEntity e = marked != null && sees() ? marked : boss.nearest();
                Vec3 off = (e == null ? prey() : boss.inside(boss.ahead(e, 11), 0.5)).subtract(fingers()).multiply(1, 0, 1);
                at = boss.floor(fingers().add(off.length() > FARTHEST ? off.normalize().scale(FARTHEST) : off));
            }
            if (t == 5) warn(at, WIDE, 13).breaks();
            // the hands close where the mark is, not somewhere past it
            boss.turnTo(at, 12);
            Vec3 left = at.subtract(fingers()).multiply(1, 0, 1);
            boss.dash(left.scale(0.3).length() > 0.45 ? left.normalize().scale(0.45) : left.scale(0.3));
            boss.spray(boss.position().add(boss.forward()), 8, 1.4, 0.2 + t * 0.01);
            if (t % 5 == 0) boss.say(SoundEvents.ROOTED_DIRT_BREAK, 4F, 0.4F + t * 0.03F);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.say(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.8F);
                boss.shake(true);
                boss.spray(at.add(0, 1, 0), 90, 1.4, 0.45);
                for (LivingEntity e : near(at.add(0, 1, 0), WIDE, -1)) if (has == null) {
                    boss.disables(e, 60);                          // no shield keeps two hands off
                    e.invulnerableTime = 0;
                    if (boss.strike(e, 4, Vec3.ZERO)) has = e;
                }
                if (has == null) {
                    entityData.set(SPIED, -1);
                    return;
                }
                has.stopRiding();
                boss.side(-1);
                entityData.set(CAUGHT, has.getId());
                boss.say(Pack.sound("alexscaves:beholder_enter", SoundEvents.WARDEN_ROAR), 3F, 1.2F);
            }
            if (has == null) {
                if (t > 9) boss.nextStage();
                return;
            }
            if (t < 47 && (!has.isAlive() || has.isRemoved() || boss.pain >= ENOUGH_TO_LET_GO || has.distanceTo(boss) > 12)) {
                if (boss.pain >= ENOUGH_TO_LET_GO) boss.say(SoundEvents.SNIFFER_HURT, 4F, 0.6F);
                boss.nextStage();
                return;
            }
            if (t == 12 || t == 24 || t == 36) {
                boss.strike(has, 4, Vec3.ZERO);
                boss.say(SoundEvents.GENERIC_EAT, 4F, 0.5F);
                boss.say(SoundEvents.TURTLE_EGG_CRACK, 3F, 0.5F);
                boss.burst(new Mote(0x9C1108, 2.4F, 14, Mote.CRUMB), has.getBoundingBox().getCenter(), 14, 0.35, 0.25);
            }
            if (t < 40) boss.turnTo(boss.middle(), 4);
            if (t == 47) entityData.set(CAUGHT, -1);
            if (t != 49) return;
            Vec3 way = boss.forward();
            boss.sends(has, boss.middle().add(way.scale(ARENA - 2)), 0.85);
            entityData.set(SPIED, -1);
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 5F, 0.4F);
            boss.say(SoundEvents.RAVAGER_ROAR, 3F, 1.4F);
        }

        @Override
        public void stop() {
            entityData.set(CAUGHT, -1);
            entityData.set(SPIED, -1);
            boss.side(1);
            has = null;
        }
    };

    // ---- through the earth, and with it

    /**
     * Under the floor and after you, and when its hands are round you it takes hold. It goes to where it felt you last. With its
     * eye open it goes wherever you go, faster than you run, and you see yourself through the eye that hangs in the dark.
     */
    private final LairMove<DireMole> bore = new LairMove<>(this, "bore", MoleBody.DIVES, 110, 1, 0) {
        @Override
        public void windup(int t) {
            dives(t);
            if (t == MoleBody.DIVES - 1 && marked != null && sees() && clouded()) {
                entityData.set(ROOF, boss.middle().add(0, SunkenShrine.EYE - 0.6, 0).toVector3f());
                entityData.set(SPIED, marked.getId());
            }                    // and from now on you see yourself as something up there does
        }

        @Override
        public void active(int t) {
            boolean has = marked != null && sees();
            tunnel(t, !has ? prey() : spied() >= 0 && t % 50 >= 30 && t < 50 ? ahead(14) : quarry(), (has ? 0.4 : 0.36) + 0.03 * boss.phaseIndex(), spied() >= 0 ? 60 : 16);
            if (has && t % 2 == 0) boss.burst(new Mote(0xE81C0C, 2.4F, 12), boss.position().add(0, 0.9, 0), 2, 0.5, 0.05);
        }

        @Override
        public void recover(int t) {
            boss.startMove(grab);
        }
    };

    /**
     * Draws a circle in the air, and the room begins to turn: pieces of the floor come loose and go round it, and everybody is
     * pulled in, more so whoever has left the ground. One after another the stones let go. Then all of it is thrown outward.
     */
    private final LairMove<DireMole> maelstrom = new LairMove<>(this, "maelstrom", 20, 104, 14, 6) {
        private final List<Shot> stones = new ArrayList<>();

        @Override
        public void start() {
            super.start();
            stones.clear();
        }

        private Vec3 place(int i, int t) {
            double a = i * Math.PI * 2 / 8 + t * 0.085, r = 5.6 + 0.6 * Math.sin(i * 2.1 + t * 0.05);
            return boss.position().add(Math.cos(a) * r, 0.6 + Math.min(1, t / 24.0) * (1.6 + 1.2 * Math.sin(i * 1.7 + t * 0.06)), Math.sin(a) * r);
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 6);
            if (t == 2) boss.say(Pack.sound("alexscaves:dark_cloud_appear", SoundEvents.WITHER_SPAWN), 3F, 0.7F);
            if (t % 2 == 0) boss.spray(boss.floor(place(t / 2 % 8, 0)), 10, 0.6, 0.2);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 3);
            if (t == 0) for (int i = 0; i < 8; i++) stones.add(Shot.fire(boss, Shot.Kind.CLOD, place(i, 0), Vec3.ZERO, 8).of(stone(i)).big(1.1F).waits(400).lives(500));
            for (int i = 0; i < stones.size(); i++) {
                Shot s = stones.get(i);
                if (s == null || s.isRemoved()) continue;
                Vec3 at = place(i, t);
                if (t >= 34 && t < 90 && (t - 34) % 7 == 0 && (t - 34) / 7 == i) {
                    Vec3 to = (i % 2 == 0 ? prey() : ahead(12)).add(0, 0.9, 0), from = s.position();
                    s.discard();
                    Shot.fire(boss, Shot.Kind.CLOD, from, to.subtract(from).normalize().scale(1.15).add(0, 0.05 * to.subtract(from).horizontalDistance() / 2.3, 0), 8).of(stone(i)).big(1.1F).lands((shot, on) -> boss.spray(shot.position(), 24, 0.5, 0.3));
                    boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.6F);
                    stones.set(i, null);
                    continue;
                }
                s.setPos(at.x, at.y, at.z);
            }
            if (t % 14 == 0) boss.say(SoundEvents.PHANTOM_FLAP, 4F, 0.4F);
            if (t < 88) {
                for (int i = 0; i < 7; i++) {                       // everything small goes round and in as well
                    double a = boss.random.nextDouble() * 6.28, r = 4 + boss.random.nextDouble() * 12;
                    Vec3 p = boss.position().add(Math.cos(a) * r, 0.3 + boss.random.nextDouble() * 3, Math.sin(a) * r);
                    if (boss.level() instanceof ServerLevel l) l.sendParticles(new Mote(i % 3 == 0 ? 0xE81C0C : 0x1A0A0C, 2.6F, 14), p.x, p.y, p.z, 0, -Math.cos(a) * 0.3 - Math.sin(a) * 0.45, 0.04, -Math.sin(a) * 0.3 + Math.cos(a) * 0.45, 1);
                }
            }
            if (t == 84) warn(boss.position(), 6, 16);
            if (t != 100) return;
            boss.say(SoundEvents.GENERIC_EXPLODE, 4F, 0.6F);
            boss.say(SoundEvents.WARDEN_SONIC_BOOM, 3F, 0.7F);
            boss.shake(true);
            lands(boss.position(), 6.2, 9, 1.7, 0.6);
            Field.ripple(boss, boss.floor(boss.position()), 17, 30, glow, 6);
        }

        @Override
        public void stop() {
            stones.forEach(s -> {
                if (s != null) s.discard();
            });
            stones.clear();
        }
    };

    /** How long one of those takes to come out and be seen before it dives. */
    private static final int DIVES = 52;
    /** What has come out of the storm and is after somebody. */
    private final List<Shot> hunters = new ArrayList<>();

    /** While the dark hangs there it keeps letting something out, two of them at the most. They go for whoever its eye is on, otherwise for whoever is nearest. */
    private void storms() {
        hunters.removeIf(Entity::isRemoved);
        for (Shot h : hunters) hunts(h);
        if (dying() || doing("rite") || spied() >= 0 || !clouded() || drift < 1 || ++storm < 74 - 10 * phaseIndex() || hunters.size() >= 2) return;
        storm = 0;
        Vec3 from = eye().add(0, -CLOUDS, 0);
        hunters.add(Shot.fire(this, Shot.Kind.GLOOM, from, Vec3.ZERO, 6).big(1.7F).lives(220).lands((h, on) -> {
            burst(new Mote(0x0A0608, 3.8F, 26), h.middle(), 34, 0.5, 0.14);
            burst(new Mote(0x2A0608, 3F, 32), h.middle(), 16, 0.6, 0.06);
            burst(new Mote(0xE81C0C, 2.4F, 14), h.middle(), 16, 0.3, 0.25);
            level().playSound(null, h.getX(), h.getY(), h.getZ(), Pack.sound("alexscaves:forsaken_screech", SoundEvents.WARDEN_SONIC_BOOM), getSoundSource(), 2F, 1.3F);
            if (on != null) on.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 20, 0, false, false));
        }));
        level().playSound(null, from.x, from.y, from.z, Pack.sound("alexscaves:watcher_scare", SoundEvents.WITHER_AMBIENT), getSoundSource(), 4F, 0.8F);
        burst(new Mote(0xE81C0C, 3F, 14), from, 24, 0.6, 0.3);
    }

    /** It comes well out from under the cloud, glowing, and hangs there for a moment, so that everyone has seen it, and then it goes for its prey. It is quick, but it turns like something heavy: let it come, and step aside. An arrow or a blade is the end of it. */
    private void hunts(Shot h) {
        int t = h.tickCount;
        Vec3 at = h.middle(), v = h.getDeltaMovement();
        if (t < DIVES) {
            double a = h.getId() * 2.4 + t * 0.045, wide = 1 + 5.6 * Gait.ease(t / 34.0);
            Vec3 to = eye().add(0, -CLOUDS, 0).add(Math.cos(a) * wide, 0.4 - 2.4 * Gait.ease(t / 30.0) + 0.25 * Math.sin(t * 0.3), Math.sin(a) * wide).subtract(at);
            h.steer(to.length() > 0.5 ? to.normalize().scale(0.5) : to);
            if (t % 2 == 0) burst(new Mote(0xE81C0C, 2.2F, 12), at, 2, 0.35, 0.02);
            if (t == DIVES - 12) level().playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_CHARGE, getSoundSource(), 3F, 1.8F);
            return;
        }
        LivingEntity e = marked != null ? marked : nearest();
        if (e == null) return;
        Vec3 want = e.getBoundingBox().getCenter().subtract(at).normalize(), now = v.lengthSqr() < 1.0E-4 ? want : v.normalize();
        double off = Math.acos(Mth.clamp(now.dot(want), -1, 1)), most = Math.toRadians(5.2 + 0.6 * phaseIndex());
        if (off > 1.0E-3) now = now.lerp(want, Math.min(1, most / off)).normalize();
        now = now.yRot((float) (Math.sin(t * 0.55) * 0.05));
        h.steer(now.scale(Math.min(0.62 + 0.03 * phaseIndex(), 0.32 + (t - DIVES) * 0.02)));
        if (tickCount % 12 == 0) level().playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE, getSoundSource(), 3F, 0.5F);
    }

    // ---- by those who pray to it

    /** One of them, up out of the ground and on its knees. They are the real ones, from Alex's Caves; without that mod nobody comes. */
    private void kneels(Vec3 at) {
        Mob m = Pack.creature("alexscaves:underzealot", level());
        if (m == null) return;
        CompoundTag t = m.saveWithoutId(new CompoundTag());
        t.putString("DeathLootTable", "minecraft:empty");          // nobody is to farm them here
        m.load(t);
        Vec3 d = middle().subtract(at);
        m.moveTo(at.x, at.y, at.z, (float) Gait.yawOf(d), 0);
        m.setYBodyRot(m.getYRot());
        m.setYHeadRot(m.getYRot());
        m.setHealth(1);                                            // one blow, and that is that
        level().addFreshEntity(m);
        flock.add(m);
        spray(at.add(0, 0.2, 0), 14, 0.4, 0.2);
    }

    /**
     * And up to fight for it: it pulls them out of the ground under its fingers, limp as puppets, and lets them all loose on you at once. One of
     * them has something else looking out of it: faster, burning red, and when its time is up, or it is killed, what was in it gets out.
     */
    private final LairMove<DireMole> call = new LairMove<>(this, "call", 12, 32, 8, 4) {
        /** Those that hang there, each in its place: under the one hand, under the other, and one more outside of each. */
        private final List<Mob> hung = new ArrayList<>();
        private static final double[][] PLACES = {{1.7, 5.3}, {-1.7, 5.3}, {3.4, 4.9}, {-3.4, 4.9}};

        @Override
        public void start() {
            super.start();
            hung.clear();
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 6);
            if (t == 2) boss.say(Pack.sound("alexscaves:underzealot_chant", SoundEvents.EVOKER_PREPARE_SUMMON), 4F, 0.9F);
        }

        private Vec3 place(int i) {
            float yaw = boss.getYRot();
            return boss.floor(boss.inside(boss.position().add(Gait.left(yaw).scale(PLACES[i][0])).add(Gait.forward(yaw).scale(PLACES[i][1])), 1));
        }

        @Override
        public void active(int t) {
            if (t < MoleBody.LOOSE) boss.turnTo(prey(), 1.5F);
            if (t == 0) {
                called = boss.tickCount;
                for (int i = 0; i < 2 + Math.min(2, boss.phaseIndex()); i++) {
                    int before = flock.size();
                    boss.kneels(place(i).add(0, -1.7, 0));
                    if (flock.size() == before) return;            // there is nobody
                    Mob m = flock.get(before);
                    m.setNoAi(true);
                    m.noPhysics = true;                            // nobody chokes on the way up
                    hung.add(m);
                }
            }
            if (t < MoleBody.LOOSE) {
                boolean pulls = t == 1 || t == 8 || t == 15;
                if (pulls) boss.say(SoundEvents.ROOTED_DIRT_BREAK, 4F, 0.6F + t * 0.02F);
                double up = -1.7 + 2.5 * MoleBody.strung(t);
                for (int i = 0; i < hung.size(); i++) {
                    Mob m = hung.get(i);
                    if (!m.isAlive()) continue;
                    Vec3 at = place(i), d = prey().subtract(at);
                    m.setPos(at.x + 0.12 * Math.sin(t * 0.45 + i * 1.7), at.y + up, at.z);
                    m.setDeltaMovement(Vec3.ZERO);
                    m.setYRot((float) Gait.yawOf(d));
                    m.setYBodyRot(m.getYRot());
                    m.setYHeadRot(m.getYRot());
                    if (pulls) boss.spray(at.add(0, 0.2, 0), 10 + t, 0.4, 0.12 + t * 0.006);
                }
            } else if (t == MoleBody.LOOSE) {
                boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.5F);
                boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 1.2F);
                List<Mob> go = hung.stream().filter(Mob::isAlive).toList();
                loose();
                for (Mob m : go) {                                 // all at once, and down just short of you
                    Vec3 d = prey().subtract(m.position()).multiply(1, 0, 1);
                    double far = d.length();
                    m.setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(m, d.scale(net.minecraft.util.Mth.clamp((far - 2) / 7, 0.15, 1) / Math.max(0.1, far)).add(0, 0.42, 0)));
                }
                if (!go.isEmpty()) boss.possesses(go.get(0));
            }
        }

        /** Nobody stays hanging there, whatever becomes of it. */
        private void loose() {
            LivingEntity e = boss.nearest();
            for (Mob m : hung) if (m.isAlive()) {
                if (m.noPhysics) {
                    Vec3 floor = boss.floor(m.position().add(0, 2, 0));
                    if (m.getY() < floor.y) m.setPos(m.getX(), floor.y, m.getZ());
                }
                m.noPhysics = false;
                m.setNoAi(false);
                if (e != null) m.setTarget(e);
            }
            hung.clear();
        }

        @Override
        public void stop() {
            loose();
        }
    };

    private void possesses(Mob m) {
        m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 400, 1, false, false));
        m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 400, 1, false, false));
        possessed = m;
        possessedFor = 130;
        level().playSound(null, m.blockPosition(), Pack.sound("alexscaves:watcher_scare", SoundEvents.WITHER_AMBIENT), getSoundSource(), 3F, 1F);
    }

    @Nullable
    private Mob possessed;
    private int possessedFor;

    private void haunts() {
        if (possessed == null) return;
        Mob m = possessed;
        Vec3 at = m.position();
        burst(new Mote(0xE81C0C, 2F, 7), m.getEyePosition(), 2, 0.12, 0.01);
        burst(new Mote(0x0A0608, 3F, 12), at.add(0, 0.9, 0), 3, 0.35, 0.03);
        LivingEntity e = nearest();
        if (e != null && possessedFor % 30 == 10 && m.onGround()) {      // comes at you in leaps
            Vec3 d = ahead(e, 10).subtract(at).multiply(1, 0, 1);
            m.setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(m, d.scale(Math.min(1.1, d.length() * 0.12) / Math.max(0.1, d.length())).add(0, 0.42, 0)));
        }
        if (--possessedFor > 0 && m.isAlive()) return;
        possessed = null;
        level().playSound(null, m.blockPosition(), Pack.sound("alexscaves:forsaken_screech", SoundEvents.WITHER_HURT), getSoundSource(), 3F, 1.2F);
        burst(new Mote(0x0A0608, 2.8F, 22), at.add(0, 0.8, 0), 34, 0.5, 0.12);
        if (m.isAlive()) m.kill();
    }

    /** Gone the way they came. */
    private void dismiss() {
        for (Mob m : flock) if (m.isAlive()) {
            spray(m.position().add(0, 0.4, 0), 20, 0.4, 0.2);
            m.discard();
        }
        flock.clear();
        possessed = null;
    }

    @Override
    protected void clear() {
        dismiss();
        super.clear();
    }

    /** Off their knees and at you. */
    private void rises() {
        LivingEntity e = nearest();
        for (Mob m : flock) if (m.isAlive()) {
            Pack.tell(m, "setPraying", boolean.class, false);
            m.setNoAi(false);
            if (e != null) m.setTarget(e);
        }
    }

    /** How long they pray, once they are all there. */
    private static final int PRAYS = 70 - MoleBody.WARDS;

    /**
     * They come up in a ring round their altar and kneel, and it stands over them and lets nobody near. Kill them all before they
     * are done and nothing comes of it. Otherwise the dark comes down over the room, and stays, until you have struck the eye; and they get
     * up off their knees, and it goes on with everything else it can do.
     */
    private final LairMove<DireMole> rite = new LairMove<>(this, "rite", 26, PRAYS, 8, 4) {
        private int came;

        @Override
        public void start() {
            super.start();
            dismiss();
            came = 0;
            opens();                                               // they show it who has come
        }

        /** Nobody stands at it while they pray: both hands, right round, and it hurts a little as well. */
        private void wards() {
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.4F);
            boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 1.3F);
            boss.spray(boss.position().add(0, 0.6, 0), 40, 2.2, 0.35);
            for (LivingEntity e : near(boss.position().add(0, 1.2, 0), 8, -1)) {
                boss.strike(e, 3, Vec3.ZERO);
                boss.shove(e, 0.6);
            }
        }

        private Vec3 over() {
            return hangs();
        }

        @Override
        public void windup(int t) {
            Vec3 off = boss.middle().subtract(boss.position());
            if (off.horizontalDistance() > 1) boss.dash(off.multiply(1, 0, 1).normalize().scale(Math.min(0.6, off.horizontalDistance() * 0.14)));     // to its own altar
            boss.turnTo(prey(), 6);
            if (t == 2) boss.say(Pack.sound("alexscaves:underzealot_chant", SoundEvents.EVOKER_PREPARE_SUMMON), 4F, 0.8F);
            if (t == MoleBody.FIRST) wards();
            int n = 3 + boss.phaseIndex();
            if (t < 6 || t % 3 != 0 || (t - 6) / 3 >= n) return;
            int i = (t - 6) / 3;
            kneels(boss.floor(boss.middle().add(Gait.forward(i * 360.0 / n + 20).scale(SunkenShrine.RING))));
            came = flock.size();
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 2);
            flock.removeIf(m -> !m.isAlive());
            if (came > 0 && flock.isEmpty()) {                     // nobody left to call it
                boss.say(SoundEvents.SNIFFER_HURT, 4F, 0.6F);
                boss.endMove();
                return;
            }
            for (Mob m : flock) {
                if (t == 4) {
                    m.setNoAi(true);
                    Pack.tell(m, "setPraying", boolean.class, true);
                    Pack.tell(m, "setParticlePos", BlockPos.class, BlockPos.containing(over()));
                }
                if (t > 4 && (t + m.getId()) % 5 == 0) boss.level().broadcastEntityEvent(m, (byte) 61);
            }
            boss.burst(new Mote(0x0A0608, 3.8F, 20), over().add(0, -CLOUDS, 0), 3 + t / 3, 0.6 + t * 0.068, 0.04);            // it gathers: that is how long there is
            if (t % 24 == 10) boss.say(Pack.sound("alexscaves:underzealot_chant", SoundEvents.EVOKER_CAST_SPELL), 3F, 0.8F + t * 0.005F);
            if (t % MoleBody.WARDS == MoleBody.WARDED && t < PRAYS - 8) wards();
            if (t != PRAYS - 2) return;
            parts(true);
            boss.shake(true);
            boss.say(SoundEvents.RAVAGER_ROAR, 4F, 0.7F);
        }

        @Override
        public void stop() {
            rises();
            if (clouded()) return;                                 // nothing has come of it: the eye falls shut, and they try again after a while
            shuts();
            calmed = boss.tickCount - 150;
        }
    };

    @Override
    @Nullable
    public Vec3 dizzy() {
        return body.ready() && doing("stunned") && stage() == BossMove.Stage.ACTIVE ? body.now.head.add(0, 1.7, 0) : null;
    }

    private final LairMove<DireMole> stunned = new LairMove<>(this, "stunned", 16, STUN, 22, 14) {
        @Override
        public void active(int t) {
            if (t % 30 == 0) boss.say(SoundEvents.SNIFFER_IDLE, 3F, 0.5F);
            if (boss.comesRound()) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            if (t == 6) boss.say(SoundEvents.RAVAGER_ROAR, 3F, 1.2F);
            tracedAt = boss.tickCount;
        }
    };

    /** Clawing at the air for something to hold on to, and nothing there. It goes down a hole of its own digging. */
    private final LairMove<DireMole> death = new LairMove<>(this, "death", 14, 70, 34, 0) {
        @Override
        public void windup(int t) {
            if (t == 0) {
                boss.say(SoundEvents.SNIFFER_DEATH, 4F, 0.6F);
                boss.shake(true);
            }
        }

        @Override
        public void active(int t) {
            if (t % 7 == 0) {
                boss.say(SoundEvents.ROOTED_DIRT_BREAK, 4F, 0.4F);
                boss.shake(false);
            }
            if (t % 4 == 0) boss.spray(boss.position().add(0, 0.6, 0), 24, 1.8, 0.35);
            if (t % 18 == 0) boss.say(SoundEvents.RAVAGER_ROAR, 3F, 1.4F - t * 0.007F);
        }

        @Override
        public void recover(int t) {
            if (t < 24) boss.spray(boss.position(), 16, 1.6, 0.2);
            if (t != 32) return;
            boss.say(SoundEvents.GENERIC_EXPLODE, 4F, 0.5F);
            boss.shake(true);
            for (int i = 0; i < 6; i++) boss.spray(boss.position().add(0, i, 0), 70, 0.7 + i * 0.12, 0.55);
            boss.flare(boss.position().add(0, 1.2, 0), 40, 0.8, 1.2);
            boss.end();
        }
    };

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SEES, false);
        entityData.define(ROAMS, false);
        entityData.define(CLOUD, false);
        entityData.define(SPIED, -1);
        entityData.define(CAUGHT, -1);
        entityData.define(ROOF, new org.joml.Vector3f());
    }

    static DireMole lay(net.minecraft.world.level.ServerLevelAccessor level, BlockPos home) {
        return lay(Bosses.DIRE_MOLE.get(), level, home);
    }
}
