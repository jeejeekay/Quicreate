package IGoByJake.quicreate.boss.core;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A boss made of phases, each with its own moves and its own rules for what hurts it. See docs/MAKING-A-BOSS.md.
 */
public abstract class PhasedBoss extends Monster {
    /** Entity events (sent to clients) that shake the screen: small and big. */
    public static final byte SHAKE = 70, BIG_SHAKE = 71;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(PhasedBoss.class, EntityDataSerializers.INT);
    /** serial << 12 | stage << 8 | move index + 1; the serial makes the same move twice in a row look new. */
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(PhasedBoss.class, EntityDataSerializers.INT);
    /** How far into the stage the server is: see {@link #AHEAD}. */
    private static final EntityDataAccessor<Integer> CLOCK = SynchedEntityData.defineId(PhasedBoss.class, EntityDataSerializers.INT);

    private List<BossPhase<?>> phases;
    private List<BossMove<?>> moves;
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);

    @Nullable
    private BossMove<?> move;
    private BossMove.Stage stage = BossMove.Stage.WINDUP;
    private int stageTick, serial, rest = 20;
    private boolean entered, dying, letHurt;
    /** Blows and damage it has taken since the move under way began. */
    private int blows;
    private float felt;
    @Nullable
    private LivingEntity after;
    private int afterFor;
    /** Who has hurt it meanwhile, and gets its attention once it is done with what it is doing. */
    @Nullable
    private LivingEntity next;
    private String lastMove = "";
    /** Client: when the current stage began. */
    private int seenAt;
    // turning: speed in degrees a tick, how far the head is ahead of the body
    private float turnSpeed, headLead;
    private double pace;
    private boolean turned;
    /** Client: its stars are up. */
    private boolean starry;

    protected PhasedBoss(EntityType<? extends PhasedBoss> type, Level level) {
        super(type, level);
        setMaxUpStep(1.1F);
        noCulling = true;                                        // mods that leave out what nobody looks at would stop its ticks on a client, and with them its boxes, its pulls and its warnings
        lookControl = new LookControl(this) {
            @Override
            public void tick() {                                   // the head is turned with the body, in turnTo
            }
        };
        setPersistenceRequired();
        xpReward = 250;
    }

    /** Health and armour that count in the game are in data/quicreate/boss_strength/progression.json ({@link IGoByJake.quicreate.boss.BossStrength}), and so is what every blow is multiplied by. */
    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 10);
    }

    /** Goes with the name on its bar and tells the client whose it is (client/Bars); a name tag does not change it. */
    public static final String BAR = "quicreate:bar/";

    /** Its health bar's colour; yellow unless it says so. */
    protected final void barColour(BossEvent.BossBarColor colour) {
        bar.setColor(colour);
    }

    // ------------------------------------------------------------------ what a boss is made of

    /** The phases in order. Called once. */
    protected abstract List<BossPhase<?>> createPhases();

    /** Moves outside any phase's own list: waking, staggering, changing shape, dying. Called once. */
    protected abstract List<BossMove<?>> createScripted();

    /** The people in this fight. They alone wake it, keep it going and decide what it does. */
    public abstract List<LivingEntity> rivals();

    /** Is a blow from this one a challenge? Only people start a fight. */
    protected final boolean counts(@Nullable Entity by) {
        return by instanceof Player || by instanceof LivingEntity l && rivals().contains(l);
    }

    /** How far from the middle of its room anything else is in the way of its blows. */
    protected abstract double roomWide();

    /** Is it in a fight at all: awake, and not at peace? */
    protected abstract boolean fights();

    /** Everything its blows can meet: its rivals first, then whatever else has strayed in there. */
    public final List<LivingEntity> challengers() {
        List<LivingEntity> all = new ArrayList<>(rivals());
        for (LivingEntity e : bystanders()) if (e.isAlive() && !e.isRemoved() && !all.contains(e)) all.add(e);
        return all;
    }

    private List<LivingEntity> bystanders = List.of();
    private int lookedRound = -1;

    /** Pigs, zombies, somebody's dog: not people, and nothing that belongs to a boss (tag spared_by_bosses). Looked for once a tick, and only by the server. */
    private List<LivingEntity> bystanders() {
        if (level().isClientSide || dying || !fights()) return List.of();
        if (lookedRound == tickCount) return bystanders;
        lookedRound = tickCount;
        Vec3 m = roomMiddle();
        double r = roomWide();
        return bystanders = level().getEntitiesOfClass(LivingEntity.class, new AABB(m.x - r, m.y - 5, m.z - r, m.x + r, m.y + 16, m.z + r),
                e -> e != this && !(e instanceof Player) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && e.isAlive() && !e.isInvulnerable() && !e.getType().is(IGoByJake.quicreate.boss.Bosses.SPARED)
                        && e.position().subtract(m).horizontalDistance() < r);
    }

    /** Its health has run out. Play a death scene and then call {@link #finish()}. */
    protected abstract void beaten();

    /** True while nothing can hurt it (out of reach, asleep). */
    protected boolean sheltered() {
        return false;
    }

    /** Whether this box touches the boss anywhere (long bosses are more than their bounding box). */
    public boolean touches(AABB box) {
        return getBoundingBox().intersects(box);
    }

    // ------------------------------------------------------------------ phases and moves

    private void build() {
        if (phases != null) return;
        phases = createPhases();
        moves = new ArrayList<>(createScripted());
        phases.forEach(p -> moves.addAll(p.moves()));
    }

    public final BossPhase<?> phase() {
        build();
        return phases.get(Mth.clamp(entityData.get(PHASE), 0, phases.size() - 1));
    }

    /** How many phases it has. */
    public final int phases() {
        build();
        return phases.size();
    }

    public final int phaseIndex() {
        return entityData.get(PHASE);
    }

    /** None of them drowns in its own fight. */
    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    public final boolean dying() {
        return dying;
    }

    /** The move under way, on either side; null between moves. */
    @Nullable
    public final BossMove<?> move() {
        if (!level().isClientSide) return move;
        build();
        int i = (entityData.get(MOVE) & 0xFF) - 1;
        return i < 0 || i >= moves.size() ? null : moves.get(i);
    }

    public final boolean doing(String id) {
        BossMove<?> m = move();
        return m != null && m.id.equals(id);
    }

    public final BossMove.Stage stage() {
        return level().isClientSide ? BossMove.Stage.values()[entityData.get(MOVE) >> 8 & 3] : stage;
    }

    /** Client: how far through the current stage it is, 0 to 1. */
    public final float stageProgress(float partial) {
        BossMove<?> m = move();
        return m == null ? 0 : Mth.clamp(Math.min(tickCount - seenAt + partial, latest()) / Math.max(1, m.length(stage())), 0, 1);
    }

    /** Ticks into the current stage, on either side. */
    public final int stageTicks() {
        return level().isClientSide ? Math.min(tickCount - seenAt, latest()) : Math.max(0, stageTick - 1);
    }

    /**
     * A client is told when a stage begins, and counts on by itself. When the server is held up for a moment it must not run ahead: it would
     * show a blow that has not been dealt yet, from where the boss no longer is by the time it is dealt. So it is told the time every other
     * tick, goes no further than this many ticks past what it has heard, and puts its own count right if that is off.
     */
    private static final int AHEAD = 4;                         // with 3 they all stopped for a tick and then jumped two wherever frames came unevenly

    /** Off only in a check, to see what it is good for. */
    private static boolean keepsTime = true;
    private int heard;

    private void tellsTime() {
        if (move != null && stageTick % 2 == 1) entityData.set(CLOCK, (serial & 0x3FF) << 20 | stage.ordinal() << 18 | Math.max(0, stageTick - 1) & 0x3FFFF);
    }

    private int latest() {
        return keepsTime ? heard + AHEAD : Integer.MAX_VALUE;
    }

    private void hearsTime() {
        if (!keepsTime) return;
        int c = entityData.get(CLOCK), m = entityData.get(MOVE), t = c & 0x3FFFF, mine = tickCount - seenAt;
        if ((c >> 20 & 0x3FF) != (m >> 12 & 0x3FF) || (c >> 18 & 3) != (m >> 8 & 3)) return;           // of a stage that is over
        heard = t;
        if (mine < t - 1) seenAt = tickCount - t;
        else if (mine > t + 2) seenAt = tickCount - t - 2;                       // it waits there, and never goes back
    }

    /** The scene it dies in. Once that has begun nothing else does, whatever was still under way. */
    @Nullable
    private BossMove<?> ending;

    public final void startMove(BossMove<?> next) {
        if (dying && ending != null && next != ending) return;
        if (move != null) move.stop();
        reckons();
        move = next;
        lastMove = next.id;
        recent.remove(next.id);
        recent.add(next.id);
        if (recent.size() > 6) recent.remove(0);
        stage = BossMove.Stage.WINDUP;
        stageTick = 0;
        serial++;
        blows = 0;
        felt = 0;
        next.start();
        if (move == next) sync();
    }

    private final List<String> recent = new ArrayList<>();

    /** How often in a row each of its moves has met nobody; and for how many moves nothing at all has. */
    private final java.util.Map<String, Double> whiffs = new java.util.HashMap<>();
    private final java.util.Map<String, List<String>> leads = new java.util.HashMap<>();
    private int dry;
    private boolean met;

    /**
     * How much it feels like doing this again: 1 = has not done it for a long time, next to nothing for the last one. What has met
     * nobody lately it does less and less of, and when nothing does it turns to what it has not tried for longest. What follows
     * well on the move before ({@link #leads}) comes far sooner.
     */
    public final double fresh(String id) {
        int i = recent.lastIndexOf(id);
        double much = i < 0 ? 1.6 + 0.6 * Math.min(4, dry) : new double[]{0.1, 0.3, 0.6, 0.9, 1, 1.2}[Math.min(5, recent.size() - 1 - i)];
        much *= Math.pow(0.55, Math.min(4, whiffs.getOrDefault(id, 0.0)));
        if (leads.getOrDefault(lastMove, List.of()).contains(id)) much *= 4;
        if (breakers.contains(id) && hides()) much *= 5;           // enough of that
        return much;
    }

    /** Whatever of these there is a use for comes next after this one, more often than not. */
    protected final void leads(String from, String... to) {
        leads.put(from, List.of(to));
    }

    /** A blow of its own, or of something it has thrown, has met somebody. */
    private void meets() {
        met = true;
        dry = 0;
        whiffs.remove(lastMove);
    }

    private void reckons() {
        if (!lastMove.isEmpty()) {
            whiffs.replaceAll((k, v) -> v * 0.8);                  // it forgives them in time
            if (!met) {
                whiffs.merge(lastMove, 1.0, Double::sum);
                dry++;
            }
        }
        met = false;
    }

    /** The move under way, or the one before if there is none. */
    public final String lastMove() {
        return lastMove;
    }

    public final void nextStage() {
        if (move == null) return;
        if (stage == BossMove.Stage.RECOVER) {
            endMove();
            return;
        }
        stage = BossMove.Stage.values()[stage.ordinal() + 1];
        stageTick = 0;
        sync();
    }

    public final void endMove() {
        if (move == null) return;
        BossMove<?> old = move;
        rest = Math.min(old.rest(), 7);                          // one thing leads to the next
        move = null;
        old.stop();
        if (move == null) sync();
    }

    private void sync() {
        build();                                                // a twin may be told to do something before its own first tick
        entityData.set(MOVE, move == null ? 0 : (serial & 0x7FFF) << 12 | stage.ordinal() << 8 | moves.indexOf(move) + 1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOVE.equals(key)) {
            seenAt = tickCount;
            heard = 0;
        } else if (CLOCK.equals(key) && level().isClientSide) hearsTime();
    }

    /** Jumps to a phase (also used by /quicreate phase). */
    public final void setPhase(int index) {
        build();
        phase().exit();
        entityData.set(PHASE, index);
        phase().enter();
        entered = true;
        showProgress();
    }

    @Override
    protected void customServerAiStep() {
        think();
        if (isRemoved()) return;
        carries();
        settleTurn();
        tellsTime();
    }

    private void think() {
        build();
        watch();
        rims();
        if (!entered) {
            entered = true;
            phase().enter();
            showProgress();
        }
        BossPhase<?> phase = phase();
        phase.tick();
        if (isRemoved()) return;
        if (dying && ending != null && move != ending) startMove(ending);
        if (move == null) {
            phase.idle();
            if (pressed()) rest = Math.min(rest, 2);
            if (!dying && --rest <= 0 && !rivals().isEmpty() && !(oneThing() && !marks.isEmpty())) pick(phase);
            return;
        }
        BossMove<?> now = move;
        BossMove.Stage at = stage;
        if (at == BossMove.Stage.RECOVER && stageTick > 1 && !now.whole() && !dying && dizzy() == null && pressed()) {          // it does not wait for the end of what it was doing
            BossMove<?> room = makesRoom();
            if (room != null && room != now) {
                makesRoom(room);
                return;
            }
        }
        int t = stageTick++, before = serial;
        if (t < now.length(at)) {
            switch (at) {
                case WINDUP -> now.windup(t);
                case ACTIVE -> now.active(t);
                case RECOVER -> now.recover(t);
            }
        }
        if (move == now && stage == at && serial == before && stageTick >= now.length(at)) nextStage();
    }

    // ---- making room

    private float crowded;

    /** Is it something one can run round, and be behind? */
    protected boolean flanked() {
        return true;
    }

    /** Has someone been standing at it and swinging, or running round it close by where it cannot get at them? */
    public final boolean pressed() {
        return crowded >= 3 && tickCount > madeRoom + 110;
    }

    private int madeRoom = -99;
    private boolean threw;

    /** What it does to someone it has just thrown in front of it. Null = whatever it feels like. */
    @Nullable
    protected BossMove<?> punishes() {
        return null;
    }

    /** The middle and the size of the room it has to throw people about in, and how far in front of it it wants them. */
    protected Vec3 roomMiddle() {
        return position();
    }

    protected double roomSize() {
        return 18;
    }

    protected double likes() {
        return Mth.clamp(roomSize() * 0.85, 12, 17);
    }

    /**
     * Where it would have this one land: a good way off in front of it, on open floor, not against a wall and with nothing in
     * the way. As straight ahead as there is room for.
     */
    public Vec3 landing(LivingEntity e) {
        return landing(e, likes(), 3);
    }

    /** The same, this far off, and no nearer than that to the wall. */
    protected final Vec3 landing(LivingEntity e, double wide, double rim) {
        Vec3 mid = roomMiddle(), best = null;
        double most = -1.0E9;
        for (int k = 0; k < 3; k++) for (int i = 0; i <= 14; i++) {
            double turn = Math.toRadians((i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 14), far = wide * (1 - 0.2 * k);
            Vec3 p = position().add(forward().yRot((float) turn).scale(far)), off = p.subtract(mid).multiply(1, 0, 1);
            double edge = roomSize() - off.length(), score = -Math.abs(turn) * 2 - k * 1.2 + Math.min(0, edge - rim) * 3;
            if (score <= most || !clear(e.position().add(0, 2.1, 0), new Vec3(p.x, e.getY() + 2.1, p.z))) continue;
            most = score;
            best = p;
        }
        if (best != null) return best;
        Vec3 out = e.position().subtract(position()).multiply(1, 0, 1), over = mid.subtract(position()).multiply(1, 0, 1);      // walls on all sides: across the room, or the way they stand
        Vec3 way = over.length() > 4 ? over : out.lengthSqr() < 0.1 ? forward() : out;
        Vec3 far = position().add(way.normalize().scale(wide)), in = far.subtract(mid).multiply(1, 0, 1);
        return in.length() < roomSize() - rim + 1 ? far : mid.add(in.normalize().scale(roomSize() - rim + 1));
    }

    private boolean clear(Vec3 a, Vec3 b) {
        return level().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /** Throws this one so that they come down there: reckons with the air, and with how hard it pulls here. How steeply is in the Overworld's numbers ({@link Toss}). */
    public final void sends(LivingEntity who, Vec3 to, double up) {
        Vec3 d = to.subtract(who.position()).multiply(1, 0, 1);
        double pull = IGoByJake.quicreate.boss.entity.Pack.gravity(who), rises = Toss.up(up, pull);
        Vec3 push = d.lengthSqr() < 0.01 ? Vec3.ZERO : d.scale(1 / Toss.flies(rises, pull, who.onGround()).far());
        if (push.length() > 3.4) push = push.normalize().scale(3.4);
        who.setDeltaMovement(push.x, rises, push.z);
        who.hurtMarked = true;
        who.hasImpulse = true;
        who.fallDistance = 0;                       // the fall counts from this throw on, and coming down from it hurts like any other
        if (push.lengthSqr() > 0.01) hurled.put(who, new Hurled(push, tickCount));
        Toss.falls(who, up);
    }

    /** Whoever is in the air because of it: which way, since when, and whether something stood in their way. */
    private static final class Hurled {
        final Vec3 way;
        final int since;
        boolean blocked;

        Hurled(Vec3 way, int since) {
            this.way = way;
            this.since = since;
        }
    }

    private final java.util.Map<LivingEntity, Hurled> hurled = new java.util.HashMap<>();

    /** Who was thrown against a step or a hillside goes on over it as soon as they are high enough. */
    private void carries() {
        hurled.entrySet().removeIf(t -> {
            LivingEntity e = t.getKey();
            Hurled h = t.getValue();
            int since = tickCount - h.since;
            if (e.isRemoved() || since > 14 || since > 3 && e.onGround()) return true;
            boolean stands = !e.level().noCollision(e, e.getBoundingBox().move(h.way.normalize().scale(0.4)));
            if (stands || !h.blocked) {
                h.blocked |= stands;
                return false;
            }
            e.setDeltaMovement(h.way.x * 0.9, Math.max(e.getDeltaMovement().y * 0.6, 0.1), h.way.z * 0.9);
            e.hurtMarked = true;
            return true;
        });
    }

    /** A blow, or the weight behind one: as high and as far as in the Overworld, wherever this is. */
    private static void knocks(LivingEntity who, Vec3 push) {
        who.setDeltaMovement(Toss.here(who, push));
        who.hurtMarked = true;
        Toss.falls(who, push.y);
    }

    /** The move it throws people off with when it is crowded: quick, harmless, and it sends them a good way back. Null = it has none, or not now. */
    @Nullable
    protected BossMove<?> makesRoom() {
        return null;
    }

    /** Sends someone away without hurting them, to where it wants them ({@link #landing}), at least so steeply. A shield does not help against it. */
    public final void shove(LivingEntity who, double up) {
        hurls(who, landing(who), Math.max(0.66, up));
    }

    /** The same, to this very spot and exactly so steeply: the flatter, the harder. */
    public final void hurls(LivingEntity who, Vec3 to, double up) {
        sends(who, to, up);
        threw = true;
        Vec3 at = who.getBoundingBox().getCenter();
        burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFFFFF, 2.8F, 8), at, 14, 0.35, 0.2);
        burst(ParticleTypes.CLOUD, at, 14, 0.4, 0.2);
        burst(ParticleTypes.EXPLOSION, at, 1, 0, 0);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, getSoundSource(), 3F, 0.55F);
    }

    /** Nothing new for so many ticks. */
    protected final void waits(int ticks) {
        rest = Math.max(rest, ticks);
    }

    // ---- the rim

    /** How far out from the middle nobody is left in peace. 0 = its room has walls, there is no such place. */
    protected double rim() {
        return 0;
    }

    /** Is this one standing where hardly anything of it gets: out on the rim, or up on something? */
    protected boolean perched(LivingEntity e) {
        return e.position().subtract(roomMiddle()).horizontalDistance() > rim() || e.onGround() && e.getY() > roomMiddle().y + 3.4;
    }

    private final java.util.Map<LivingEntity, Integer> perches = new java.util.WeakHashMap<>();
    private final java.util.Map<LivingEntity, Vec3> thrown = new java.util.WeakHashMap<>();
    /** The marks of that which are on the ground now. */
    private final java.util.Map<LivingEntity, IGoByJake.quicreate.boss.entity.Field> marks = new java.util.WeakHashMap<>();
    private static final int PATIENCE = 55, TELLS = 20;

    /** Stunned: it does nothing at all then, not to those on the rim either. */
    protected boolean helpless() {
        return dizzy() != null;
    }

    /** Does it do that only between two attacks, and no attack until it is done? For one that marks the ground itself: one would wait for it to come down in the wrong place. */
    protected boolean oneThing() {
        return false;
    }

    /** Whoever stays on the rim: the ground there is marked, heaves, and throws them back in. It does not hurt. */
    private void rims() {
        if (rim() <= 0 || dying || sheltered() && !doing("stalk")) return;
        if (helpless()) {
            marks.values().forEach(Entity::discard);
            marks.clear();
            thrown.clear();
            perches.clear();
            return;
        }
        for (LivingEntity e : rivals()) {
            if (e instanceof Player p && p.getAbilities().flying) continue;
            int n = perches.getOrDefault(e, 0);
            if (n >= PATIENCE) {
                Vec3 at = thrown.get(e);
                if (n == PATIENCE + TELLS) {
                    if (at != null && e.position().subtract(at).horizontalDistance() < 3) {
                        Vec3 mid = roomMiddle(), out = e.position().subtract(mid).multiply(1, 0, 1);
                        sends(e, mid.add(out.lengthSqr() < 0.1 ? Vec3.ZERO : out.normalize().scale(rim() * 0.4)), 0.95);
                    }
                    if (at != null) heaves(at);
                    marks.remove(e);
                    n = PATIENCE / 2;
                }
                perches.put(e, n + 1);
                continue;
            }
            n = perched(e) ? n + 1 : Math.max(0, n - 3);
            perches.put(e, n);
            if (n < PATIENCE) continue;
            if (oneThing() && move() != null) {
                perches.put(e, PATIENCE - 1);
                continue;
            }
            thrown.put(e, e.position());
            marks.put(e, IGoByJake.quicreate.boss.entity.Field.warn(this, e.position(), 2.4, TELLS));
        }
    }

    /** What that looks like. */
    protected void heaves(Vec3 at) {
        net.minecraft.world.level.block.state.BlockState s = level().getBlockState(net.minecraft.core.BlockPos.containing(at.x, at.y - 0.4, at.z));
        if (!s.isAir() && s.getFluidState().isEmpty()) burst(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, s), at.add(0, 0.4, 0), 90, 1.2, 0.4);
        else burst(ParticleTypes.SPLASH, at.add(0, 0.6, 0), 120, 1.4, 0.5);
        burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFFFFF, 2.4F, 10), at.add(0, 0.5, 0), 16, 0.9, 0.2);
        IGoByJake.quicreate.boss.entity.Field.ripple(this, at, 4, 12, 0xFFFFFF, 0);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, getSoundSource(), 2F, 1.2F);
    }

    // ---- what the others are doing

    private final java.util.Map<LivingEntity, Vec3[]> seen = new java.util.WeakHashMap<>();

    /** Keeps an eye on how everyone moves. A player's own speed is not known on the server, so it is measured. */
    private void watch() {
        crowded = Math.max(0, crowded - 0.022F);
        List<LivingEntity> people = rivals();
        for (LivingEntity e : challengers()) {
            Vec3 off = e.position().subtract(position()).multiply(1, 0, 1);
            if (people.contains(e) && flanked() && off.length() < getBbWidth() / 2 + 4.6 && off.length() > 0.1 && off.normalize().dot(forward()) < 0.35 && Math.abs(e.getY() - getY()) < 3) crowded = Math.min(6, crowded + 0.045F);      // at its flank, or behind it
            hid.merge(e, guards(e, position()) ? 2 : 0, (a, b) -> Mth.clamp(a + (b > 0 ? 1 : tickCount % 3 == 0 ? -1 : 0), 0, 90));
            Vec3[] v = seen.computeIfAbsent(e, k -> new Vec3[]{k.position(), Vec3.ZERO});
            Vec3 by = e.position().subtract(v[0]).multiply(1, 0, 1);
            v[1] = by.length() > 1.5 ? Vec3.ZERO : v[1].lerp(by, 0.3);
            v[0] = e.position();
        }
    }

    /** How fast this one is going over the ground, a tick, smoothed. */
    public final Vec3 speed(LivingEntity e) {
        Vec3[] v = seen.get(e);
        return v == null ? Vec3.ZERO : v[1];
    }

    /** Where this one will be in so many ticks if they keep on as they are. */
    public final Vec3 ahead(LivingEntity e, double ticks) {
        Vec3 by = speed(e).scale(ticks);
        return e.position().add(by.length() > 9 ? by.normalize().scale(9) : by);
    }

    /** Does this one hold something up against a blow from there? A shield, or anything else one can block with: a sword that parries counts from the first moment. */
    public static boolean guards(LivingEntity e, Vec3 from) {
        if (!e.isUsingItem()) return false;
        net.minecraft.world.item.ItemStack held = e.getUseItem();
        if (!held.canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK) && held.getUseAnimation() != net.minecraft.world.item.UseAnim.BLOCK) return false;
        Vec3 d = from.subtract(e.position()).multiply(1, 0, 1), look = e.getViewVector(1).multiply(1, 0, 1);
        return d.lengthSqr() < 0.3 || look.lengthSqr() < 1.0E-4 || look.normalize().dot(d.normalize()) > 0;
    }

    private void makesRoom(BossMove<?> room) {
        crowded = 0;
        madeRoom = tickCount;
        threw = false;
        startMove(room);
    }

    private int stale;

    private void pick(BossPhase<?> phase) {
        BossMove<?> room = pressed() ? makesRoom() : null;
        if (room != null) {
            makesRoom(room);
            return;
        }
        if (threw) {
            threw = false;
            BossMove<?> next = punishes();
            if (next != null) {
                startMove(next);
                return;
            }
        }
        BossMove<?> chosen = phase.choose();
        if (chosen != null && chosen.id.equals(lastMove) && stale++ < 9) {        // never the same thing twice running: it would rather wait for another chance
            rest = 5;
            return;
        }
        stale = 0;
        if (chosen != null) {
            startMove(chosen);
            return;
        }
        int total = 0;
        for (BossMove<?> m : phase.moves()) if (!m.id.equals(lastMove)) total += m.weight();
        if (total <= 0) {
            rest = 5;
            return;
        }
        int roll = random.nextInt(total);
        for (BossMove<?> m : phase.moves()) {
            if (m.id.equals(lastMove)) continue;
            roll -= m.weight();
            if (roll < 0) {
                startMove(m);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ being hit

    /**
     * Takes this much health away whatever armour it has, for blows the fight itself deals (running into a wall). Ends
     * the phase, or starts the death scene, like any other wound.
     */
    public final void take(float amount, @Nullable LivingEntity by) {
        take(amount, by, true);
    }

    /** The same; not shown on this one if it was the other of the two that was struck. */
    protected final void take(float amount, @Nullable LivingEntity by, boolean shows) {
        if (dying) return;
        if (by instanceof Player p) setLastHurtByPlayer(p);
        else if (by != null) setLastHurtByMob(by);
        if (shows) {
            hurtTime = hurtDuration = 10;                      // the red flash
            level().broadcastDamageEvent(this, damageSources().generic());
        }
        setHealth(Math.max(1, getHealth() - amount));
        level().broadcastEntityEvent(this, BIG_SHAKE);
        if (getHealth() <= 1) {
            dying = true;
            beaten();
            ending = move;
        } else passPhases();
        showProgress();
    }

    private void passPhases() {
        while (!dying && phaseIndex() + 1 < phases.size() && getHealth() <= getMaxHealth() * phase().until()) setPhase(phaseIndex() + 1);
    }

    protected final void showProgress() {
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        bar.setName(getDisplayName().copy().withStyle(s -> s.withInsertion(BAR + net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(getType()).getPath())));
    }

    /** Is it the one with the life in it, where there are two of them? */
    public boolean leads() {
        return true;
    }

    protected final void showBar(boolean shown) {
        bar.setVisible(shown && leads());                         // two bodies, one life: one bar
    }

    /** Ends it for real: drops, experience, advancements. */
    protected final void finish() {
        letHurt = true;
        LivingEntity by = getKillCredit();
        invulnerableTime = 0;
        hurt(by instanceof Player p ? damageSources().playerAttack(p) : damageSources().generic(), Float.MAX_VALUE);
        letHurt = false;
        if (isAlive()) kill();
    }

    /**
     * A sword counts what it is good against only when it meets the creature itself. These have boxes of their own, so that
     * is made up for here: bane of arthropods, smite and the like work wherever it is struck.
     */
    public final float edge(DamageSource source, float amount) {
        if (!(source.getEntity() instanceof Player p) || source.getDirectEntity() != p) return amount;
        net.minecraft.world.item.ItemStack held = p.getMainHandItem();
        float more = net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(held, getMobType()) - net.minecraft.world.item.enchantment.EnchantmentHelper.getDamageBonus(held, net.minecraft.world.entity.MobType.UNDEFINED);
        return more <= 0 ? amount : amount + more * Mth.clamp(amount / (float) Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE)), 0.2F, 1);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (letHurt || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        return !level().isClientSide && wound(source, amount);
    }

    private boolean wound(DamageSource source, float amount) {
        if (dying || sheltered() || source.getEntity() == this) return false;
        float was = getHealth();
        if (!super.hurt(source, amount)) return false;
        felt(Math.max(0, was - getHealth()));
        if (source.getDirectEntity() != null && source.getDirectEntity() == source.getEntity()) crowded = Math.min(6, crowded + 1);
        if (source.getEntity() instanceof LivingEntity by && by != after && random.nextInt(4) == 0 && challengers().contains(by)) {
            next = by;                                           // whoever hurts it gets its attention, now and then
        }
        passPhases();
        showProgress();
        return true;
    }

    /** A blow that would kill it starts its death scene instead. */
    @Override
    public void die(DamageSource source) {
        if (!dying && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(1);
            dying = true;
            beaten();
            ending = move;
            return;
        }
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ helpers for moves

    public final Vec3 forward() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    // ---- turning with weight

    private float turnedFrom;

    /** Ticks it takes to get up to full turning speed. More = heavier. */
    protected int turnWeight() {
        return 7;
    }

    /**
     * Call every tick while it should turn to something. The body gathers speed, brakes in time to stop on the mark
     * and follows through if it is told to stop early; the head gets there first. {@code most} is the top speed in
     * degrees a tick.
     */
    public final void turnTo(Vec3 at, float most) {
        double dx = at.x - getX(), dz = at.z - getZ();
        if (dx * dx + dz * dz < 0.01) return;
        if (turned) {                                               // asked twice in one tick: the later word counts, and it still turns only once
            swing(-turnSpeed);
            turnSpeed = turnedFrom;
        }
        turnedFrom = turnSpeed;
        float gap = Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F - getYRot());
        float gain = most / turnWeight();
        if (Math.abs(gap) < gain && Math.abs(turnSpeed) <= gain * 2) turnSpeed = gap;
        else turnSpeed = Mth.approach(turnSpeed, Math.signum(gap) * Math.min(most, (float) Math.sqrt(1.6F * gain * Math.abs(gap))), gain);
        headLead = Mth.approach(headLead, Mth.clamp(gap, -60, 60), 9);
        turned = true;
        swing(turnSpeed);
    }

    private void swing(float by) {
        setYRot(getYRot() + by);
        yBodyRot = getYRot();
        yHeadRot = getYRot() + headLead;
    }

    /** Puts it facing this way at once. For placing it, not for moves: it has no weight. */
    public final void face(float yaw) {
        turnSpeed = turnedFrom = 0;
        headLead = 0;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** Walks the way it faces, easing into and out of the pace, and slowing while it still has far to turn. */
    public final void stride(double speed) {
        double turning = 1 - Math.min(0.75, Math.abs(turnSpeed) / 6);
        pace = Mth.lerp(0.14, pace, speed * turning);
        go(forward().scale(pace));
    }

    private void settleTurn() {
        if (!turned) {
            turnSpeed *= 0.72F;
            if (Math.abs(turnSpeed) < 0.05F) turnSpeed = 0;
            headLead = Mth.approach(headLead, 0, 6);
            swing(turnSpeed);
        }
        turned = false;
    }

    /**
     * A message that says only which way it has turned comes with the place where it is drawn just now, on its way to where it really is, and
     * would leave it there: beside itself, for up to three seconds. It goes on to where it was last said to be.
     */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (x == getX() && y == getY() && z == getZ()) {
            Vec3 at = getPositionCodec().decode(0, 0, 0);
            if (at.distanceToSqr(position()) < 64 * 64) {
                x = at.x;
                y = at.y;
                z = at.z;
            }
        }
        super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        boolean dazed = dizzy() != null;
        if (dazed && !starry) for (int i = 0; i < 4; i++) level().addAlwaysVisibleParticle(new IGoByJake.quicreate.boss.entity.Dizzy(getId(), i), true, getX(), getY(), getZ(), 0, 0, 0);
        starry = dazed;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();                              // no vanilla body swivel
            }
        };
    }

    public final void go(Vec3 flat) {
        setDeltaMovement(flat.x, getDeltaMovement().y, flat.z);
    }

    /**
     * Whom it is after. With several people in the room it keeps to one for a while, then looks round for another, but never in the middle of an attack; nearer ones are likelier.
     * Now and then it is some creature that has got under its feet, for a moment. Never without people there.
     */
    @Nullable
    public final LivingEntity nearest() {
        List<LivingEntity> people = rivals();
        if (people.isEmpty()) return after = null;
        List<LivingEntity> others = bystanders();
        boolean there = after != null && after.isAlive() && !after.isRemoved() && (people.contains(after) || others.contains(after));
        if (there && move != null && stage != BossMove.Stage.RECOVER) return after;      // what it has begun is meant for this one: no change of mind halfway
        if (next != null) {
            LivingEntity by = next;
            next = null;
            if (by.isAlive() && !by.isRemoved() && (people.contains(by) || others.contains(by))) {
                afterFor = tickCount + (people.contains(by) ? 160 : 60);
                return after = by;
            }
        }
        if (there && afterFor > tickCount) return after;
        if (people.size() == 1 && others.isEmpty()) return after = people.get(0);
        LivingEntity best = null;
        double least = 0;
        for (LivingEntity e : people) {
            double d = (e.distanceTo(this) + 4) * (0.5 + random.nextDouble()) * (e == after ? 1.6 : 1);
            if (best == null || d < least) {
                best = e;
                least = d;
            }
        }
        boolean person = true;
        for (LivingEntity e : others) {
            double far = e.distanceTo(this), d = (far + 4) * (0.5 + random.nextDouble()) * 3;
            if (far > 14 || d >= least || !hasLineOfSight(e)) continue;
            best = e;
            least = d;
            person = false;
        }
        after = best;
        afterFor = tickCount + (person ? 120 + random.nextInt(120) : 40 + random.nextInt(30));
        return best;
    }

    /** Hurts a challenger and throws them. */
    public final boolean strike(LivingEntity who, float damage, Vec3 push) {
        net.minecraft.world.damagesource.DamageSource blow = damageSources().mobAttack(this);
        boolean blocked = who.invulnerableTime <= 10 && who.isDamageSourceBlocked(blow);
        if (!who.hurt(blow, damage * eased())) {
            if (!blocked || push.lengthSqr() < 1.0E-4) return false;
            knocks(who, push);                                       // a shield stops the harm, not the weight behind it
            return false;
        }
        meets();
        knocks(who, push);
        return true;
    }

    /**
     * A blow heavy enough to beat a shield aside, the way an axe does: it stops the harm this once, and then it is of no use for five seconds.
     * Only for slow, heavy blows that everyone sees coming, with a mark that says so ({@link IGoByJake.quicreate.boss.entity.Field#breaks}); never
     * for one that is meant to be answered with a shield. Name the move in {@link #breakers}, and the boss will turn to it when somebody hides.
     */
    public final boolean smashes(LivingEntity who, float damage, Vec3 push) {
        boolean up = guards(who, position());
        boolean met = strike(who, damage, push);
        if (up) disables(who, 100);
        return met;
    }

    /** Whatever they hold up is knocked aside and of no use for so many ticks. True if they held anything up. */
    public final boolean disables(LivingEntity who, int ticks) {
        if (!who.isUsingItem()) return false;
        if (who instanceof Player p) for (net.minecraft.world.InteractionHand h : net.minecraft.world.InteractionHand.values()) {      // the one in the other hand as well
            net.minecraft.world.item.ItemStack held = p.getItemInHand(h);
            if (held.canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK) || held == p.getUseItem()) p.getCooldowns().addCooldown(held.getItem(), ticks);
        }
        who.stopUsingItem();
        level().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.SHIELD_BREAK, getSoundSource(), 1.6F, 0.8F);
        burst(ParticleTypes.CRIT, who.getEyePosition(), 16, 0.4, 0.3);
        hid.put(who, 0);
        return true;
    }

    private final java.util.Set<String> breakers = new java.util.HashSet<>();
    /** For how many ticks each of them has been behind a shield lately. */
    private final java.util.Map<LivingEntity, Integer> hid = new java.util.WeakHashMap<>();

    /** Which of its moves beat a shield aside. */
    protected final void breakers(String... moves) {
        breakers.addAll(List.of(moves));
    }

    public final boolean breaks(String move) {
        return breakers.contains(move);
    }

    /** Has the one it is after been behind a shield for most of the last seconds? */
    public final boolean hides() {
        LivingEntity e = nearest();
        return e != null && hid.getOrDefault(e, 0) > 30;
    }

    /**
     * Where this one sees something that is on the move. A player's game draws it a little behind where it really is, so what is
     * fast has to be held against them there, or it hits before it has arrived.
     */
    public static Vec3 shown(LivingEntity e, Vec3 at, Vec3 going) {
        return e instanceof Player ? at.subtract(going.scale(2.5)) : at;
    }

    /** What all its blows are multiplied by. */
    protected float eased() {
        return 1;
    }

    /** Something round that it has in the making: where, how large, and in which two colours. The same on both sides, for drawing it. */
    public record Orb(Vec3 at, double size, int one, int two) { }

    @Nullable
    public Orb brews(float partial) {
        return null;
    }

    /** Has somebody just put an arrow, or anything else that flies, into this ball? */
    @Nullable
    public final net.minecraft.world.entity.projectile.Projectile pops(Vec3 middle, double r) {
        AABB ball = AABB.ofSize(middle, r * 2, r * 2, r * 2);
        for (net.minecraft.world.entity.projectile.Projectile p : level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, ball.inflate(5))) {
            if (p.getOwner() == this || p.getOwner() == null) continue;
            Vec3 at = p.getBoundingBox().getCenter(), on = at.add(p.getDeltaMovement());
            if (!ball.contains(at) && ball.clip(at, on).isEmpty()) continue;
            p.discard();
            return p;
        }
        return null;
    }

    public final void burst(ParticleOptions type, Vec3 at, int count, double spread, double speed) {
        IGoByJake.quicreate.boss.entity.Harm.puffs(level(), type, at, count, new Vec3(spread, spread * 0.5, spread), speed);
    }

    public final void say(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, blockPosition(), sound, getSoundSource(), volume, pitch);
    }

    // ---- helpless

    /** Where the stars go round while it is helpless; null = it is not. The same on both sides: each client draws them itself. */
    @Nullable
    public Vec3 dizzy() {
        return null;
    }

    /** How many ticks a stun lasts if nobody ends it, and how much of its health brings it round sooner. */
    public static final int STUN = 120;
    public static final double ENOUGH = 0.10;

    /** Counts a blow, for {@link #comesRound}. */
    protected final void felt(float amount) {
        blows++;
        felt += amount;
    }

    /** How much it has taken since the move under way began. */
    public final float felt() {
        return felt;
    }

    /** Has it had enough? At least two blows, and together they have to hurt. Ask every tick of a stun. */
    public final boolean comesRound() {
        return blows >= 2 && felt >= getMaxHealth() * ENOUGH;
    }

    /** A blow that did nothing: a ring of sparks where it struck and a clear ring of metal, so that there is no mistaking it. */
    public final void turnsAside(DamageSource source, Vec3 on) {
        Entity by = source.getDirectEntity();
        Vec3 at = by instanceof net.minecraft.world.entity.projectile.Projectile ? by.position() : by == null ? on : by.getEyePosition().lerp(on, 0.75);
        burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFFFFF, 3.2F, 4), at, 1, 0, 0);
        if (level() instanceof ServerLevel l) for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            l.sendParticles(new IGoByJake.quicreate.boss.entity.Mote(i % 2 == 0 ? 0xFFF2C0 : 0xB9C4D8, 1.7F, 8), at.x, at.y, at.z, 0, Math.cos(a), Math.sin(a), Math.sin(a * 2) * 0.5, 0.28);
        }
        burst(ParticleTypes.ELECTRIC_SPARK, at, 6, 0.15, 0.25);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK, getSoundSource(), 1.1F, 1.3F);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, getSoundSource(), 1.6F, 1.7F);
    }

    public final void shake(boolean big) {
        level().broadcastEntityEvent(this, big ? BIG_SHAKE : SHAKE);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SHAKE || id == BIG_SHAKE) IGoByJake.quicreate.boss.client.Shake.add(id == SHAKE ? 0.35F : 1F);
        else super.handleEntityEvent(id);
    }

    // ------------------------------------------------------------------ the rest

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, 0);
        entityData.define(MOVE, 0);
        entityData.define(CLOCK, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phaseIndex());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PHASE, tag.getInt("Phase"));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(5);
    }
}
