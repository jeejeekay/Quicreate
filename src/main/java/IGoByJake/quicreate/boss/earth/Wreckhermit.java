package IGoByJake.quicreate.boss.earth;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.body.Strider;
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
import IGoByJake.quicreate.boss.entity.Harm;
import IGoByJake.quicreate.boss.entity.Ray;
import IGoByJake.quicreate.boss.entity.Shot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * The Wreckhermit: a hermit crab that has outgrown shells.
 * <p>
 * It wears half a warship and uses the guns. Break that off it and it runs, soft end showing, for the next wreck along the
 * shore, and fights with whatever that one had aboard: a whaler's harpoon and anchor, then a lightship's lamp and horn.
 * When there is nothing left to wear it stops being careful.
 */
public class Wreckhermit extends Quarry {
    private static final EntityDataAccessor<Integer> HULL = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.INT);
    /** The first of the wrecks along the shore that it has not worn yet; which claw is out; what is on the end of the line. */
    private static final EntityDataAccessor<Integer> NEXT = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.INT);
    /** While its big claw is out there: when in that move it began to snip with the long one, -1 = it does not. */
    private static final EntityDataAccessor<Integer> SNIP = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOST = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.INT);
    /** How far out the thrown claw goes, as an arrow from where it was thrown. */
    private static final EntityDataAccessor<org.joml.Vector3f> THROWN = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.VECTOR3);
    /** Whom the thrown claw has got hold of; -1 = nobody. */
    private static final EntityDataAccessor<Integer> CAUGHT = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HOOK = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> HUB = SynchedEntityData.defineId(Wreckhermit.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    public static final double ARENA = 21;
    private static final int FACE = 0, SHELL = 2, BULWARK = 3, LAMP = 5, SEA = 0x9FE0F0;

    public final Strider body = new Strider(Strider.Build.CRAB);
    private final Strider.Frame frame = new Strider.Frame(Strider.Build.CRAB);
    private boolean caught;
    private double toppled, toppledO;
    private int parried;
    /** How many of the things this wreck can do it still has to show; and when the lamp may be lit again. */
    private int shows, relit;

    public Wreckhermit(EntityType<? extends Wreckhermit> type, Level level) {
        super(type, level, 0x58E0B0);
        barColour(BossEvent.BossBarColor.RED);
        body.landing = this::foot;
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 480).add(Attributes.ARMOR, 6);
    }

    // ------------------------------------------------------------------ body

    @Override
    protected java.util.Set<String> high() {
        return java.util.Set.of("harpoon");
    }

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 1.6F, 1.6F), new BossPart(this, 3.1F, 1.5F), new BossPart(this, 4.4F, 3.4F), new BossPart(this, 2.2F, 2.0F), new BossPart(this, 1.5F, 1.2F), new BossPart(this, 1.7F, 1.7F)};
    }

    @Override
    protected void placeParts(BossPart[] parts) {
        if (body.now.hip[0] == null) return;
        parts[FACE].middle(body.now.head);
        parts[1].middle(body.now.at(0, 0, 0.2));
        parts[SHELL].middle(hull() == CrabBody.NAKED ? body.now.at(0, 0.3, -2.3) : CrabBody.onHull(body.now, 0, 0.6, -0.2));
        parts[LAMP].middle(hull() == CrabBody.LIGHTSHIP && doing("lamp") ? CrabBody.lantern(body.now) : body.now.at(0, 0, 0.2));
        for (int i = 0; i < 2; i++) parts[3 + i].middle(body.now.hand[i].add(body.now.point[i].scale(i == CrabBody.CRUSHER ? 1.1 : 1.9)));
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        toppledO = toppled;                                        // the ship goes back up in its own time, whatever the crab does next
        toppled = move.equals("tower") ? CrabBody.topples(stage, t, n) : Mth.approach((float) toppled, 0, 13);
        double snips = move.equals("boomerang") && stage == 1 && entityData.get(SNIP) >= 0 ? t - entityData.get(SNIP) : -1;
        if (snips >= 0 && snips < CrabBody.PINCH) CrabBody.pose(body, "pinch", 1, snips, CrabBody.PINCH, asleep(), hull(), side(), tickCount);      // the first blow of that one is the long claw's
        else CrabBody.pose(body, move, stage, t, n, asleep(), hull(), side(), tickCount);
        body.tick(position(), getYRot(), Mth.wrapDegrees(yHeadRot - getYRot()), this::ground);
        comesHome();
        carries();
        if (level().isClientSide && move.equals("wake")) IGoByJake.quicreate.boss.client.Fanfare.wakes(this, IGoByJake.quicreate.boss.client.Looks.WRECK, stage, t, 12, () -> body.now.head);
    }

    private void carries() {
        if (entityData.get(CAUGHT) >= 0 && doing("crush") && level().getEntity(entityData.get(CAUGHT)) instanceof LivingEntity e) carries(e, grip(0).add(0, e.getBbHeight() * 0.4, 0));
    }

    /** Between the halves of the big claw, on its way home and then on the end of its arm. */
    private Vec3 grip(float partial) {
        Vec3 hand = body.now.hand[CrabBody.CRUSHER].add(body.now.point[CrabBody.CRUSHER].scale(1.7));
        if (stage() != BossMove.Stage.WINDUP) return hand;
        double p = Gait.ease(Mth.clamp((stageTicks() + partial) / HOME, 0, 1));
        return position().add(new Vec3(entityData.get(THROWN))).lerp(hand, p).add(0, (entityData.get(HOOK) >= 0 ? 4.2 : 0.7) * Math.sin(Math.PI * p), 0);          // on the harpoon it is a long way up
    }

    /** How long it takes the claw to get back to its arm with somebody in it. */
    private static final int HOME = 14;

    @Override
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready()) return;
        frame.between(body.before, body.now, partial);
        boolean home = homes > 0 && entityData.get(LOST) < 0;
        CrabBody.place(frame, age, asleep() ? 0.1 : 0.85, hull(), home ? CrabBody.CRUSHER : entityData.get(LOST), Mth.lerp(partial, toppledO, toppled), out);
        BlockPos hub = entityData.get(HUB).orElse(null);
        if (hub != null) for (int i = Math.max(1, entityData.get(NEXT)); i < CrabBody.NAKED; i++) {       // the others, lying where the sea left them
            Vec3 at = Vec3.atBottomCenterOf(hub).add(berth(i)), way = berth(i).normalize().yRot(0.5F), up = new Vec3(0, 1, 0).add(way.yRot(1.57F).scale(0.3)).normalize();
            CrabBody.hull(i, at.add(0, 1.3, 0), Pieces.square(up, way), up, out);
        }
        if (doing("anchor") && stage() == BossMove.Stage.ACTIVE) {
            double t = stageTicks() + partial;
            Vec3 a = swung(t), hand = frame.hand[CrabBody.CRUSHER].add(frame.point[CrabBody.CRUSHER].scale(1.2)), w = a.subtract(hand).normalize();
            CrabBody.chain(hand, a, 0.1, out);
            out.piece("anchor", a, w, new Vec3(0, 1, 0), 1.2, 1.2, 0);
        }
        if (entityData.get(LOST) >= 0 && doing("crush")) CrabBody.grips(entityData.get(LOST), grip(partial), new Vec3(entityData.get(THROWN)).multiply(1, 0, 1).normalize(), out);
        else if (entityData.get(LOST) >= 0) {
            double t = stageTicks() + partial - THROW;
            Vec3 hand = frame.hand[CrabBody.CRUSHER].add(frame.point[CrabBody.CRUSHER].scale(1.2));      // out of its hand, and back into it
            CrabBody.boomerang(entityData.get(LOST), hand.lerp(flown(t), Gait.ease(Math.min(t, AWAY - t) / 6)), t * 0.85, out);
        } else if (home) {
            Vec3 hand = frame.hand[CrabBody.CRUSHER].add(frame.point[CrabBody.CRUSHER].scale(1.2));
            CrabBody.boomerang(CrabBody.CRUSHER, flew.lerp(hand, Gait.ease(1 - (homes - partial) / HOMES)), age * 0.85, out);
        }
        Entity e = entityData.get(HOOK) < 0 ? null : level().getEntity(entityData.get(HOOK));
        if (e != null) CrabBody.chain(CrabBody.harpoon(frame), e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0), e instanceof Shot ? 0.3 : 0.05, out);
    }

    /** Broken off while its claw was out there: the claw comes home all the same, and does not simply sit on its arm again. */
    private static final int HOMES = 10;
    private Vec3 flew = Vec3.ZERO;
    private int homes;
    private boolean away;

    private void comesHome() {
        if (homes > 0) homes--;
        Vec3 hand = body.now.hand[CrabBody.CRUSHER].add(body.now.point[CrabBody.CRUSHER].scale(1.2));
        if (entityData.get(LOST) >= 0 && (doing("crush") || doing("boomerang") && stage() == BossMove.Stage.ACTIVE)) {
            double t = stageTicks() - THROW;
            flew = doing("crush") ? grip(0) : hand.lerp(flown(t), Gait.ease(Math.min(t, AWAY - t) / 6));
            away = true;
            homes = 0;
        } else if (away && entityData.get(LOST) < 0) {
            away = false;
            if (flew.distanceTo(hand) > 2.2) homes = HOMES;
        }
    }

    /** Where the anchor is, so many ticks into its swing. */
    private Vec3 swung(double t) {
        double a = Math.toRadians(getYRot() + 90) + CrabBody.anchor(t), r = CrabBody.CHAIN * Math.min(1, 0.45 + t / 9);
        return position().add(Math.cos(a) * r, 0.7 + 1.3 * Math.max(0, 1 - t / 5), Math.sin(a) * r);
    }

    /** The thrown claw: when it goes, and how long it is away. */
    private static final int THROW = 5, AWAY = 46;
    /** How near somebody has to come for it to snip at them in the meantime: about as far as the long claw reaches. */
    private static final double NEAR = 7;

    /** Where it is, so many ticks after it was thrown: out along one side of a long ellipse and home along the other. */
    private Vec3 flown(double t) {
        double a = Mth.clamp(t / AWAY, 0, 1) * Math.PI * 2;
        Vec3 d = new Vec3(entityData.get(THROWN)), side = new Vec3(d.z, 0, -d.x).scale(entityData.get(LOST) == 0 ? 0.42 : -0.42);
        return position().add(d.scale((1 - Math.cos(a)) / 2)).add(side.scale(Math.sin(a))).add(0, 1.0 + 0.5 * Math.cos(a), 0);
    }

    /** Where a wreck lies, from the middle. */
    private static Vec3 berth(int i) {
        double a = i == 1 ? 2.5 : 4.0;
        return new Vec3(Math.cos(a) * 18.5, 0, Math.sin(a) * 18.5);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(44);
    }

    @Override
    protected SoundEvent footfall() {
        return SoundEvents.WOOD_STEP;
    }

    @Override
    protected double heavy() {
        return 1.1;
    }

    @Override
    protected int turnWeight() {
        return hull() == CrabBody.NAKED ? 4 : 7;
    }

    @Override
    protected double arena() {
        return ARENA;
    }

    /** Out in the sea, or up on something, nobody is left alone for long. */
    @Override
    protected boolean helpless() {
        return doing("tipped");
    }

    @Override
    protected double rim() {
        return ARENA + 1;
    }

    @Override
    protected boolean perched(LivingEntity e) {
        return e.isInWater() || super.perched(e);
    }

    /** After you into the shallows, and home again. */
    @Override
    protected double chases() {
        return 9;
    }

    @Override
    protected boolean trotsHome() {
        return true;
    }

    @Override
    protected double wakesAt() {
        return 8;
    }

    @Override
    protected BossMove<?> waking() {
        return wake;
    }

    @Override
    protected BossMove<?> dies() {
        return death;
    }

    public int hull() {
        return entityData.get(HULL);
    }

    public boolean naked() {
        return hull() == CrabBody.NAKED;
    }

    @Override
    protected void roused() {
        shows = 2;
        relit = 0;
    }

    @Override
    protected void settled() {
        entityData.set(HULL, CrabBody.GALLEON);
        entityData.set(NEXT, 1);
        entityData.set(LOST, -1);
        entityData.set(HOOK, -1);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home != null && entityData.get(HUB).isEmpty()) entityData.set(HUB, Optional.of(home));
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected List<BossPhase<?>> createPhases() {
        breakers("pinch", "frenzy", "boomerang");
        leads("anchor", "harpoon");
        leads("horn", "flares", "tower");
        leads("flick", "harpoon", "broadside", "boomerang", "flares", "scuttle");
        leads("flares", "tower", "scuttle");
        leads("froth", "scuttle", "harpoon");
        leads("broadside", "mortar", "burrow");
        leads("crush", "boomerang", "scuttle");
        return List.of(new Act<>(this, "man-of-war", 0.8, this::choose, this::sidle, () -> { }), new Act<>(this, "whaler", 0.6, this::choose, this::sidle, () -> stove(house)),
                new Act<>(this, "lightship", 0.42, this::choose, this::sidle, () -> stove(house)), new Act<>(this, "nothing", -1, this::choose, this::sidle, () -> stove(roar)));
    }

    /** That hull is done for. */
    private void stove(BossMove<?> then) {
        Vec3 at = CrabBody.onHull(body.now, 0, 0.5, 0);
        entityData.set(HULL, CrabBody.NAKED);
        entityData.set(HOOK, -1);
        burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), at, 220, 1.7, 0.4);
        burst(ParticleTypes.CLOUD, at, 40, 1.4, 0.1);
        say(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 5F, 0.5F);
        say(SoundEvents.GENERIC_EXPLODE, 3F, 0.8F);
        shake(true);
        startMove(then);
    }

    /** Crabwise, round you. */
    private void sidle() {
        prowl(prey(), naked() ? 7 : 8.5, naked() ? 0.42 : 0.22, naked() ? 11 : 6);
    }

    private BossMove<?> choose() {
        double far = prey().subtract(position()).horizontalDistance();
        if (shows > 0) {                                           // a new wreck: first of all what that one can do
            boolean first = shows-- == 2;
            return switch (hull()) {
                case CrabBody.GALLEON -> first ? broadside : mortar;
                case CrabBody.WHALER -> first ? anchor : harpoon;
                case CrabBody.LIGHTSHIP -> first ? lamp : tower;
                default -> first ? boomerang : frenzy;
            };
        }
        boolean any = List.of("pinch", "bulwark", "scuttle", "burrow", "young", "erupt", "shove").contains(lastMove());          // one of those, and then again something only this hull can do
        if (!any) {
            may(pinch, far < 8 && !naked() ? 3 : 0);
            may(scuttle, far > 5 ? 1.5 : 0.5);
            may(burrow, 1);
            may(young, critters(Critter.Kind.CRABLET).size() < 3 ? 1.5 : 0);
        }
        may(bulwark, far < 10 ? 4 : 1);                            // with a ship or without one
        may(froth, 5);                                             // the ice is what this fight is fought on
        switch (hull()) {
            case CrabBody.GALLEON -> {
                may(broadside, far > 5 ? 9 : 5);
                may(mortar, 8);
            }
            case CrabBody.WHALER -> {
                may(harpoon, far > 4 ? 13 : 4);
                may(anchor, far < 11 ? 13 : 6);
            }
            case CrabBody.LIGHTSHIP -> {
                may(lamp, tickCount > relit ? 7 : 0);
                may(horn, far < 9 ? 4 : 1);
                may(tower, far < 11 ? 9 : 3);
                may(flares, far > 5 ? 7 : 3);
            }
            default -> {
                may(frenzy, far < 9 ? 12 : 5);
                may(boomerang, far > 5 ? 9 : 3);
            }
        }
        return pick();
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return peaceful() ? null : flick;
    }

    public boolean open() {
        return doing("tipped") && stage() != BossMove.Stage.WINDUP || doing("shove") && stage() == BossMove.Stage.RECOVER;
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return body.ready() && doing("tipped") && stage() == BossMove.Stage.ACTIVE ? body.now.head.add(0, 1.9, 0) : null;
    }

    /**
     * Does the big claw stop this one? Only what really goes for the middle of it: the box round it is bigger than that, and what
     * only catches the edge goes past. Held in front of it as a shield it covers a little more, and there is no way in under it.
     */
    private boolean covered(DamageSource source, @Nullable Vec3 from) {
        if (entityData.get(LOST) == CrabBody.CRUSHER) return false;                 // it has thrown it
        if (from == null || open() || doing("wake")) return false;
        Vec3 metal = claw(CrabBody.CRUSHER).lerp(body.now.hand[CrabBody.CRUSHER], 0.4);
        // it stops what comes at the crab from the side the claw is on, wherever it holds it just now, ship or no ship
        if (from.subtract(position()).multiply(1, 0, 1).normalize().dot(metal.subtract(position()).multiply(1, 0, 1).normalize()) < 0.1) return false;
        boolean shield = doing("bulwark") && stage() == BossMove.Stage.ACTIVE;
        if (!shield && !CrabBody.guards(move() == null ? "" : move().id, stage().ordinal(), stageTicks())) return meets(source, metal, 0.6);
        double wide = shield ? 1.25 : 0.95, floor = ground(metal.x, metal.z, position().y);
        for (Vec3 at = metal; ; at = at.add(0, -0.4, 0)) {          // from the claw down to the sand
            if (meets(source, at, wide)) return true;
            if (at.y < floor + 0.3) return false;
        }
    }

    /** The lantern on top of the lightship is a target of its own. */
    private boolean lamped(DamageSource source) {
        return doing("lamp") && stage() != BossMove.Stage.RECOVER && (struck() == LAMP || meets(source, CrabBody.lantern(body.now), 1.0));
    }

    @Override
    protected float suffers(DamageSource source, float amount, @Nullable Vec3 from) {
        if (doing("wake")) return 0;
        if (lamped(source)) {
            Vec3 at = CrabBody.lantern(body.now);
            say(SoundEvents.GLASS_BREAK, 5F, 0.6F);
            say(SoundEvents.BEACON_DEACTIVATE, 5F, 0.9F);
            burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SEA_LANTERN.defaultBlockState()), at, 90, 0.5, 0.4);
            burst(ParticleTypes.FLASH, at, 1, 0, 0);
            flare(at, 40, 1.1, 0.5);
            relit = tickCount + 700;
            nextStage();
            return amount;
        }
        // the hull is a bigger box than the crab under it: a blow that goes for the crab gets to the crab
        boolean crab = meets(source, body.now.head, 0.9) || meets(source, body.now.at(0, 0, 0.2), 1.1), shell = struck() == SHELL && !crab;
        if (!naked() && shell || doing("burrow") && stage() == BossMove.Stage.ACTIVE) {               // a ship, not a crab: nothing gets through
            Vec3 on = CrabBody.onHull(body.now, 0, 0.5, 0);
            say(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.2F, 0.8F);
            burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), on, 12, 1, 0.2);
            return glances(source, on);
        }
        if (covered(source, from)) {
            parried++;
            return glances(source, claw(CrabBody.CRUSHER));
        }
        return amount;
    }

    @Override
    protected void wounded(DamageSource source, float amount) {
        say(SoundEvents.SPIDER_HURT, 1.6F, 0.5F);
        // being shot at while it has nothing else to do: up goes the claw, and it comes on behind it
        if (shot(source) && move() == null && entityData.get(LOST) < 0 && tickCount > raised + 160 && !dying()) {
            raised = tickCount;
            startMove(bulwark);
        }
    }

    private int raised = -999;

    /** Which claw is in the air just now; -1 = neither. */
    public int thrown() {
        return entityData.get(LOST);
    }

    private Vec3 claw(int i) {
        return body.now.hand[i].add(body.now.point[i].scale(i == CrabBody.CRUSHER ? 1.5 : 2.4));
    }

    private final LairMove<Wreckhermit> wake = new LairMove<>(this, "wake", 34, 46, 14, 12) {
        @Override
        public void windup(int t) {
            if (t % 8 == 3) boss.say(SoundEvents.WOOD_BREAK, 3F, 0.5F);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 5);
            if (t != 12) return;
            boss.say(SoundEvents.RAVAGER_ROAR, 4F, 1.2F);
            boss.say(SoundEvents.TURTLE_EGG_CRACK, 4F, 0.4F);
            boss.shake(true);
        }
    };

    /**
     * The long claw twice, the heavy one after it. The long one goes straight out and far: step to the side. The heavy one
     * comes down close by and wide: get back.
     */
    private final LairMove<Wreckhermit> pinch = new LairMove<>(this, "pinch", 12, CrabBody.PINCH * 3, 10, 12) {
        @Override
        public void start() {
            super.start();
            boss.side(1);
            caught = false;
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 9);
            if (far() > 5.5) boss.run(prey(), 0.34, 8);
        }

        @Override
        public void active(int t) {
            blows(t, 1);
        }
    };

    /** One blow after another. It turns to you for the first few ticks of each; then the crosses come up, and it goes there and nowhere else. */
    private void blows(int t, double haste) {
        int q = t % CrabBody.PINCH, w = CrabBody.blow(t / CrabBody.PINCH);
        boolean cut = w == CrabBody.CUTTER;
        double far = prey().subtract(position()).horizontalDistance(), best = cut ? 5.4 : 3.8;
        if (q < 6) {
            if (q == 0) caught = false;
            turnTo(t / CrabBody.PINCH % 3 == 1 ? ahead(10) : prey(), 14);
            if (far > best) dash(forward().scale(Math.min(0.42 * haste, (far - best) * 0.2)));
            else if (far < best - 1.6) dash(forward().scale(-0.24));                                      // makes itself room
        }
        lands(q, cut);
    }

    /** One blow from its warning on, straight ahead of where it looks by then. */
    private void lands(int q, boolean cut) {
        if (q == 6) {
            Vec3 f = forward();
            if (cut) Field.lane(this, floor(position().add(f.scale(2.2))), floor(position().add(f.scale(2.2))).add(f.scale(6)), 1.7, CrabBody.SHUTS - 5, 4);
            else Field.warn(this, floor(position().add(f.scale(4.4))), 2.3, CrabBody.SHUTS - 5).breaks();
        }
        if (q == CrabBody.SHUTS - 3) say(cut ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.RAVAGER_ATTACK, 3F, cut ? 0.9F : 0.7F);
        if (q == CrabBody.SHUTS) {
            say(cut ? SoundEvents.EVOKER_FANGS_ATTACK : SoundEvents.NETHERITE_BLOCK_PLACE, 3F, cut ? 1.2F : 0.5F);
            Vec3 on = floor(position().add(forward().scale(cut ? 6.4 : 4.4)));
            burst(cut ? ParticleTypes.CRIT : soil(), on.add(0, cut ? 1 : 0.3, 0), cut ? 14 : 60, cut ? 0.3 : 1.2, 0.3);
            if (!cut) shake(false);
        }
        if (q < CrabBody.SHUTS || q > CrabBody.SHUTS + 2) return;
        Vec3 f = forward(), l = Gait.left(getYRot());
        for (LivingEntity e : challengers()) {
            Vec3 d = e.position().subtract(position());
            double ahead = d.dot(f), beside = Math.abs(d.dot(l)), half = e.getBbWidth() / 2;
            if (Math.abs(d.y) > 2.6) continue;
            if (cut ? ahead > 1.2 && ahead < 8 + half && beside < 0.95 + half : position().add(f.scale(4.4)).subtract(e.position()).horizontalDistance() < 2.4 + half)
                if (cut ? strike(e, 9, f.scale(0.6).add(0, 0.25, 0)) : smashes(e, 14, f.scale(1.1).add(0, 0.55, 0))) caught = true;
        }
    }

    /** Behind the big claw it cannot be hurt from in front. It comes on like that, and then it shoves. Go round it, or let it shove at nothing. */
    private final LairMove<Wreckhermit> bulwark = new LairMove<>(this, "bulwark", 14, 52, 1, 0) {
        @Override
        public void start() {
            super.start();
            parried = 0;
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 6);
            if (t == 6) boss.say(SoundEvents.ARMOR_EQUIP_TURTLE, 4F, 0.6F);
        }

        @Override
        public void active(int t) {
            if (t >= 51 || parried >= 3) {                          // had enough of that
                boss.startMove(shove);
                return;
            }
            boss.turnTo(prey(), 3.2F);
            if (far() > 4) boss.dash(boss.forward().scale(0.14));
        }
    };

    private final LairMove<Wreckhermit> shove = new LairMove<>(this, "shove", 15, 9, 36, 14) {
        @Override
        public void windup(int t) {
            if (t < 3) boss.turnTo(prey(), 10);
            if (t != 3) return;
            Vec3 f = boss.forward();
            lane(boss.position().add(f.scale(2)), boss.position().add(f.scale(10)), 3.4, 12, 1);
            boss.say(SoundEvents.RAVAGER_ROAR, 3F, 1.4F);
        }

        @Override
        public void active(int t) {
            if (t == 0) boss.say(SoundEvents.NETHERITE_BLOCK_PLACE, 3F, 0.7F);
            if (t > 7) return;
            boss.dash(boss.forward().scale(0.62));
            hit(at(boss.position().add(boss.forward().scale(3.4)).add(0, 1, 0), 2.1), 12, 1.7, 0.5);
        }
    };

    /** Both claws out at once, quick and flat. It hurts nobody and clears the beach. */
    private final LairMove<Wreckhermit> flick = new LairMove<>(this, "flick", 6, 7, 7, 2) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 12);
        }

        @Override
        public void active(int t) {
            if (t != 1) return;
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 4F, 0.5F);
            boss.say(SoundEvents.TURTLE_EGG_CRACK, 3F, 0.5F);
            boss.burst(boss.soil(), boss.position(), 60, 2.4, 0.25);
            shove(7.5, -1, 0.42);
        }
    };

    /** Which way it must stand to run at this sideways: + left foot first. */
    private void sideOn(Vec3 to, float most) {
        Vec3 d = to.subtract(position()).multiply(1, 0, 1).normalize().yRot((float) (side() > 0 ? -Math.PI / 2 : Math.PI / 2));
        turnTo(position().add(d.scale(10)), most);
    }

    private int nearerSide(Vec3 to) {
        return to.subtract(position()).dot(Gait.left(getYRot())) > 0 ? 1 : -1;
    }

    /** Turns side on, and then it is much faster than it looks, once across the sand. Meet it with a shield, top-heavy as it is, and over it goes. */
    private final LairMove<Wreckhermit> scuttle = new LairMove<>(this, "scuttle", 26, 100, 12, 12) {
        private Vec3 way = Vec3.ZERO;

        @Override
        public void start() {
            super.start();
            boss.side(nearerSide(prey()));
            way = Vec3.ZERO;
        }

        /** Makes up its mind where to, and shows it. */
        private void picks(int ticks) {
            way = boss.ahead(ticks).subtract(boss.position()).multiply(1, 0, 1).normalize();
            Vec3 to = boss.position();
            for (int i = 0; i < 40 && to.add(way).subtract(boss.middle()).horizontalDistance() < ARENA; i++) to = to.add(way);
            lane(boss.position().add(way.scale(2.5)), to, 3, ticks, naked() ? 0.82 : 0.66);
        }

        @Override
        public void windup(int t) {
            if (t < 10) sideOn(prey(), 12);
            else sideOn(boss.position().add(way.scale(9)), 12);
            if (t == 9) picks(18);
            if (t % 6 == 2) boss.say(SoundEvents.TURTLE_SHAMBLE, 3F, 0.8F);
        }

        @Override
        public void active(int t) {
            sideOn(boss.position().add(way.scale(9)), 12);
            boss.dash(way.scale(naked() ? 0.82 : 0.66));
            for (LivingEntity e : near(boss.position().add(way.scale(1.4)).add(0, 1, 0), 2.9, -1)) if (guards(e, boss.position())) {
                boss.say(SoundEvents.SHIELD_BLOCK, 4F, 0.6F);
                boss.burst(ParticleTypes.CRIT, e.getEyePosition(), 24, 0.6, 0.5);
                boss.shove(e, 0.3);
                boss.startMove(tipped);
                return;
            }
            hit(near(boss.position().add(way.scale(1.4)).add(0, 1, 0), 2.7, -1), 11, 1.3, 0.4);
            if (t % 5 == 0) boss.burst(boss.soil(), boss.position(), 12, 1.4, 0.15);
            Vec3 out = boss.position().add(way.scale(2)).subtract(boss.middle());
            if (t < 6 || out.horizontalDistance() < ARENA - 0.8 || out.dot(way) < 0) return;
            boss.nextStage();
        }
    };

    private final LairMove<Wreckhermit> tipped = new LairMove<>(this, "tipped", 8, STUN, 16, 14) {
        @Override
        public void active(int t) {
            if (t == 0) {
                boss.say(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 5F, 0.4F);
                boss.shake(false);
                boss.burst(boss.soil(), boss.position(), 60, 1.6, 0.2);
            }
            if (t % 16 == 6) boss.say(SoundEvents.SPIDER_HURT, 2F, 0.6F);
            if (boss.comesRound()) boss.nextStage();
        }
    };

    /** Under the sand. All there is to see is a bit of ship, going the wrong way for the wind. */
    private final LairMove<Wreckhermit> burrow = new LairMove<>(this, "burrow", 24, 84, 1, 0) {
        @Override
        public void windup(int t) {
            boss.burst(boss.soil(), boss.position(), 12, 1.4, 0.2);
            if (t % 6 == 0) boss.say(SoundEvents.SAND_BREAK, 3F, 0.5F);
        }

        @Override
        public void active(int t) {
            double left = boss.run(prey(), 0.34 + 0.04 * boss.phaseIndex(), 7);
            boss.burst(boss.soil(), boss.position(), 6, 0.9, 0.12);
            if (t % 9 == 0) boss.say(SoundEvents.SAND_STEP, 3F, 0.5F);
            if (left < 1.2 && t > 24) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.startMove(erupt);
        }
    };

    private final LairMove<Wreckhermit> erupt = new LairMove<>(this, "erupt", 17, 10, 16, 12) {
        @Override
        public void windup(int t) {
            if (t == 0) warn(boss.position(), 3.8, 18);
            boss.burst(boss.soil(), boss.position(), 10, 1.6, 0.25);
        }

        @Override
        public void active(int t) {
            if (t != 1) return;
            boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.7F);
            boss.shake(true);
            boss.burst(boss.soil(), boss.position(), 160, 2, 0.4);
            for (LivingEntity e : near(boss.position().add(0, 1, 0), 3.7, -1)) boss.strike(e, 13, away(e, 0.5, 1.05));
            Field.ring(boss, boss.floor(boss.position()), 9, 18, SEA, 5);
        }
    };

    /** For checks: how far, in degrees and to its left, its water falls just now from where its head points. */
    public double astray;

    /**
     * Ice water, straight from the bottom, in one heavy jet that draws a Z over the sand: across in front of it, back, and the last stroke
     * at you and past you. Wherever it falls everything freezes over, sand and sea, and lumps of ice are left standing in the way to it.
     */
    private final LairMove<Wreckhermit> froth = new LairMove<>(this, "froth", 24, 50, 9, 12) {
        private static final int STROKE = 14, TURNS = 4, LAST = 2 * (STROKE + TURNS), LASTS = 420;
        private static final int ICY = 0x6FC8FF;
        private final Vec3[] at = new Vec3[4];
        private Vec3 before = Vec3.ZERO;
        private int now;

        private Vec3 mouth() {
            return boss.body.now.head.add(boss.body.now.headWay.scale(0.8));
        }

        /** Where it falls, so many ticks on. */
        private Vec3 falls(int t) {
            int leg = Mth.clamp(t / (STROKE + TURNS), 0, 2);
            double p = Mth.clamp((t - leg * (STROKE + TURNS)) / (double) STROKE, 0, 1);
            return boss.floor(at[leg].lerp(at[leg + 1], p)).add(0, 0.4, 0);
        }

        /** It turns with its own water: the body slowly, on its way to where that will be, and the head points along it. That takes a moment to come round, so it is asked for more the farther it is off. */
        private void faces(Vec3 body, Vec3 head, float most) {
            boss.turnTo(body, most);
            Vec3 to = head.subtract(mouth()), way = boss.body.now.headWay;
            double at = Math.atan2(to.z, to.x), off = Mth.wrapDegrees(Math.toDegrees(at - Math.atan2(way.z, way.x)));
            at += Math.toRadians(Mth.clamp(off * 1.5, -70, 70));
            boss.lookAt = boss.position().add(Math.cos(at) * 10, 0, Math.sin(at) * 10);
        }

        private void stroke(int leg, int ticks) {
            lane(at[leg], at[leg + 1], 2.4, ticks, at[leg].distanceTo(at[leg + 1]) / STROKE);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.random.nextBoolean() ? 1 : -1);
            now = 0;
        }

        @Override
        public void windup(int t) {
            if (t < 8) boss.turnTo(prey(), 12);
            boss.burst(ParticleTypes.SNOWFLAKE, mouth(), 5, 0.5, 0.04);
            boss.burst(new Mote(0xE6F8FF, 2F, 14), mouth(), 2, 0.3, 0.04);
            if (t % 5 == 0) boss.say(SoundEvents.POWDER_SNOW_BREAK, 4F, 0.4F + t * 0.02F);
            if (t > 8) faces(at[0], at[0], 8);                     // round to where the first stroke begins, before it begins
            if (t != 8) return;
            Vec3 f = boss.forward(), l = Gait.left(boss.getYRot()).scale(boss.side()), c = boss.position();
            double far = Mth.clamp(far() * 0.7, 5.5, 8.5);
            at[0] = c.add(f.scale(far)).add(l.scale(7.5));
            at[1] = c.add(f.scale(far + 1)).subtract(l.scale(7.5));
            at[2] = c.add(f.scale(3.6)).add(l.scale(4.5));
            at[3] = at[2].add(f.scale(10));
            before = at[0];
            stroke(0, 16);
            stroke(1, 16 + STROKE + TURNS);
            Ray.cast(boss, () -> !boss.doing("froth") || boss.stage() == BossMove.Stage.RECOVER ? null : new Vec3[]{mouth(), falls(now)}, 1.9, 16, LAST + STROKE + 1, ICY, 5).wet().burns(w -> clears(w.getLocation(), w.getBlockPos())).touches(e -> {
                e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 110, e.getTicksFrozen() + 170));
                Harm.shove(e, e.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.15, 0));
                boss.burst(ParticleTypes.SNOWFLAKE, e.getBoundingBox().getCenter(), 20, 0.5, 0.06);
                e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.PLAYER_HURT_FREEZE, boss.getSoundSource(), 1.5F, 1F);
            });
        }

        @Override
        public void active(int t) {
            now = t;
            if (t == LAST - 12) {                                  // the last one is for you
                Vec3 d = ahead(14).subtract(at[2]).multiply(1, 0, 1);
                at[3] = at[2].add((d.lengthSqr() < 1 ? boss.forward() : d.normalize()).scale(Mth.clamp(d.length() + 4, 8, 18)));
                stroke(2, 12);
            }
            if (t > LAST + STROKE) {
                boss.nextStage();
                return;
            }
            Vec3 on = falls(t);
            for (int i = 0; i < 12; i++) {
                var hit = boss.level().clip(new net.minecraft.world.level.ClipContext(mouth(), on, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, boss));
                if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || !clears(hit.getLocation(), hit.getBlockPos())) break;
            }
            Vec3 way = boss.body.now.headWay, to = on.subtract(mouth());
            astray = Math.toDegrees(Math.atan2(way.z * to.x - way.x * to.z, way.x * to.x + way.z * to.z));
            faces(falls(t + 8), falls(t + 1), 7);
            for (int i = 0; i < 3; i++) freezes(before.lerp(on, i / 3.0), 2.1);
            if (t % 5 == 3 && on.distanceTo(before) > 0.3) lump(boss.floor(on.add((boss.random.nextDouble() - 0.5) * 2.4, 0, (boss.random.nextDouble() - 0.5) * 2.4)));
            before = on;
            boss.burst(ParticleTypes.SNOWFLAKE, on, 16, 0.9, 0.12);
            boss.burst(new Mote(0xE6F8FF, 2.6F, 24), on, 6, 0.8, 0.05);
            boss.burst(new Mote(0x8FD8FF, 2.2F, 16, Mote.CRUMB), on, 6, 0.6, 0.25);
            if (t % 4 == 0) {
                boss.say(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3F, 0.7F);
                boss.level().playSound(null, on.x, on.y, on.z, SoundEvents.GLASS_BREAK, boss.getSoundSource(), 1.6F, 0.6F);
            }
        }

        /** Its own ice does not stop it: what stands between its mouth and where the water is going breaks. */
        private boolean clears(Vec3 hit, BlockPos at) {
            return boss.stage() == BossMove.Stage.ACTIVE && hit.distanceTo(falls(now)) > 0.9 && boss.breaks(at);
        }

        /** The sand under it, and the top of the sea. */
        private void freezes(Vec3 on, double r) {
            boss.spreads(on, r, Blocks.PACKED_ICE.defaultBlockState(), LASTS);
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (x * x + z * z <= r * r + 0.6) for (int y = 1; y >= -2; y--) {
                p.set(Mth.floor(on.x) + x, Mth.floor(on.y) + y, Mth.floor(on.z) + z);
                if (!boss.level().getBlockState(p).is(Blocks.WATER) || !boss.level().getBlockState(p.above()).isAir()) continue;
                boss.brief(p, Blocks.PACKED_ICE.defaultBlockState(), LASTS + boss.random.nextInt(30));
                break;
            }
        }

        /** Something to run into: one, two or three blocks of it, up out of the ice. Never where somebody is. */
        private void lump(Vec3 on) {
            BlockPos p = BlockPos.containing(on.x, on.y + 0.05, on.z);
            if (on.subtract(boss.position()).horizontalDistance() < 3.4) return;
            for (int i = 0; i < 3; i++) {
                BlockPos b = i == 0 ? p : p.relative(net.minecraft.core.Direction.from2DDataValue(boss.random.nextInt(4)));
                int high = i == 0 ? 2 : 1;
                for (int y = 0; y < high; y++) {
                    BlockPos q = b.above(y);
                    if (!boss.level().getBlockState(q).isAir() || boss.level().getBlockState(q.below()).isAir() || !boss.level().getEntitiesOfClass(LivingEntity.class, new AABB(q).inflate(0.4)).isEmpty()) break;
                    boss.brief(q, (y == 1 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState(), LASTS - 120 + boss.random.nextInt(60));
                }
            }
        }
    };

    private final LairMove<Wreckhermit> young = new LairMove<>(this, "young", 12, 26, 10, 14) {
        @Override
        public void active(int t) {
            if (t % 7 != 2) return;
            Critter.spawn(boss, Critter.Kind.CRABLET, CrabBody.onHull(boss.body.now, 0, 0, 1.2), boss.forward().yRot((boss.random.nextFloat() - 0.5F) * 2.4F).scale(0.35).add(0, 0.25, 0));
            boss.say(SoundEvents.TURTLE_EGG_HATCH, 3F, 0.8F);
        }
    };

    // ------------------------------------------------------------------ the warship

    /** Side on, ports open, all four; and once more. */
    private final LairMove<Wreckhermit> broadside = new LairMove<>(this, "broadside", 32, 56, 12, 16) {
        @Override
        public void start() {
            super.start();
            boss.side(nearerSide(prey()));
        }

        @Override
        public void windup(int t) {
            sideOn(prey(), 8);
            if (t % 7 == 4) boss.say(SoundEvents.WOODEN_TRAPDOOR_OPEN, 3F, 0.6F);
            if (t == 26) for (int i = 0; i < 4; i++) boss.burst(new Mote(0xFFB04A, 1.6F, 12), port(i), 5, 0.1, 0.03);
        }

        @Override
        public void active(int t) {
            sideOn(prey(), 4);
            if (t % 26 != 1) return;
            LivingEntity e = boss.nearest();
            // the first in front of you, right across the way to it; the second at you; the third at where you are off to
            Vec3 to = e == null ? prey() : t < 20 ? e.position() : ahead(12), along = boss.forward(), off = prey().subtract(boss.position()).multiply(1, 0, 1);
            boolean bars = t < 20;
            if (bars) to = boss.position().add(off.normalize().scale(Mth.clamp(off.length() - 3.6, 4.2, 14)));
            for (int i = 0; i < 4; i++) {
                Vec3 from = port(i), at = boss.floor(boss.inside(to.add(along.scale((i - 1.5) * (bars ? 2.9 : 3.4))).add(boss.forward().yRot(1.57F).scale((i + t / 26) % 2 == 0 ? 1.1 : -1.1)), 0.6));      // not in one straight row
                int flies = Math.max(12, (int) (at.subtract(from).horizontalDistance() / 0.8)), lies = 20 + i * 3;
                warn(at, 2.3, flies + lies);
                IGoByJake.quicreate.boss.entity.Charge.lob(boss, from, at.add(0, 0.05, 0), flies, lies, where -> {
                    hit(at(where, 2.4), 9, 0.9, 0.5);
                    boss.burst(ParticleTypes.EXPLOSION, where, 3, 0.6, 0);
                    boss.burst(boss.soil(), where, 40, 0.8, 0.35);
                    boss.level().playSound(null, where.x, where.y, where.z, SoundEvents.GENERIC_EXPLODE, boss.getSoundSource(), 3F, 1F);
                });
                boss.burst(ParticleTypes.CLOUD, from, 10, 0.3, 0.12);
                boss.burst(new Mote(0xFF8A2A, 2.4F, 9), from, 8, 0.15, 0.12);
            }
            boss.say(SoundEvents.GENERIC_EXPLODE, 4F, 1.1F);
            boss.shake(false);
        }
    };

    private Vec3 port(int i) {
        return CrabBody.onHull(body.now, side() * 2.3, 0.95, 0.7 - i * 0.92);
    }

    /** The same guns, pointed at the sky. */
    private final LairMove<Wreckhermit> mortar = new LairMove<>(this, "mortar", 18, 90, 12, 14) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 6);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 3);
            if (t % 18 != 1) return;
            LivingEntity e = boss.nearest();
            Vec3 from = CrabBody.onHull(boss.body.now, 0, 2.2, 0), at = boss.floor(boss.inside(t % 36 == 1 && e != null ? ahead(38) : prey().add((boss.random.nextDouble() - 0.5) * 15, 0, (boss.random.nextDouble() - 0.5) * 15), 1));
            warn(at, 2.4, 46);
            IGoByJake.quicreate.boss.entity.Charge.lob(boss, from, at.add(0, 0.05, 0), 40, 6, where -> {
                hit(at(where, 2.5), 9, 0.7, 0.5);
                boss.burst(boss.soil(), where, 40, 0.8, 0.3);
                boss.burst(ParticleTypes.EXPLOSION, where.add(0, 0.6, 0), 4, 0.8, 0);
                boss.burst(new Mote(0xFF8A2A, 2.8F, 14, Mote.CRUMB), where.add(0, 0.6, 0), 20, 0.5, 0.35);
                boss.level().playSound(null, where.x, where.y, where.z, SoundEvents.GENERIC_EXPLODE, boss.getSoundSource(), 3F, 0.9F);
                ripples(where, 5);
            });
            boss.burst(ParticleTypes.CLOUD, from, 14, 0.3, 0.15);
            boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 1.4F);
        }
    };

    // ------------------------------------------------------------------ the whaler

    /**
     * A strip first. Then the harpoon goes down it, and whoever it finds is off their feet and on their way: up in an arc on the end of
     * the chain and down into the big claw, that is open for them ({@link #crush}). A shield does not stop it.
     */
    private final LairMove<Wreckhermit> harpoon = new LairMove<>(this, "harpoon", 22, 28, 8, 8) {
        private static final double FAST = 2.6;
        private Vec3 way = Vec3.ZERO;
        @Nullable
        private LivingEntity on;
        private boolean missed;

        @Override
        public void windup(int t) {
            on = null;
            missed = false;
            if (t < 14) {                                          // where you will be when it gets there
                boss.turnTo(ahead(6), 14);
                LivingEntity e = boss.nearest();
                way = (e == null ? prey() : ahead(8 + far() / FAST).add(0, 0.9, 0)).subtract(CrabBody.harpoon(boss.body.now)).normalize();
            }
            if (t == 14) lane(boss.position().add(way.multiply(1, 0, 1).normalize().scale(3)), boss.position().add(way.multiply(1, 0, 1).normalize().scale(26)), 1.9, 9, FAST);
            if (t == 14) boss.say(SoundEvents.CROSSBOW_LOADING_END, 4F, 0.6F);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.say(SoundEvents.TRIDENT_THROW, 5F, 0.5F);
                Shot s = Shot.fire(boss, Shot.Kind.HARPOON, CrabBody.harpoon(boss.body.now), way.scale(FAST), 6).big(1.9F).lives(18).homes(boss.nearest(), 1.8).lands((shot, who) -> {
                    if (who == null) missed = true;
                    else {
                        tears(who);
                        on = who;
                    }
                });
                entityData.set(HOOK, s.getId());
            }
            if (on != null && on.isAlive()) {
                tears(on);
                prize = on;
                hooked = true;
                entityData.set(THROWN, on.getBoundingBox().getCenter().subtract(boss.position()).toVector3f());
                boss.say(SoundEvents.FISHING_BOBBER_RETRIEVE, 5F, 0.4F);
                boss.startMove(crush);
            } else if (missed && t > 4) boss.nextStage();
        }

        @Override
        public void stop() {
            entityData.set(HOOK, -1);
        }
    };

    /**
     * Out of the big claw, once right round and flat over the sand, quick: whoever is inside of it goes a long way. It hurts a little.
     * And whoever is a long way off is where the harpoon wants them.
     */
    private final LairMove<Wreckhermit> anchor = new LairMove<>(this, "anchor", 22, CrabBody.SWING, 8, 3) {
        private final java.util.Set<LivingEntity> met = new java.util.HashSet<>();

        @Override
        public void start() {
            super.start();
            met.clear();
            boss.side(1);
        }

        @Override
        public void windup(int t) {
            if (t < 9 && far() > 5) boss.run(ahead(6), 0.55, 14);
            else if (t < 14) boss.turnTo(prey(), 12);
            if (t == 9) fan(boss.position().add(boss.getDeltaMovement().multiply(2, 0, 2)), boss.forward().yRot((float) Math.toRadians(-60)), 180, CrabBody.CHAIN + 1.2, 13 + CrabBody.SWING / 3).turns(1);
            if (t % 4 == 1) boss.say(SoundEvents.CHAIN_PLACE, 4F, 0.5F + t * 0.03F);
        }

        @Override
        public void active(int t) {
            Vec3 a = swung(t + 1), was = swung(t);
            if (t % 7 == 1) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 5F, 0.4F);
            if (t % 2 == 0) boss.burst(boss.soil(), boss.floor(a), 8, 0.4, 0.2);
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(boss.position()).multiply(1, 0, 1), h = a.subtract(boss.position()).multiply(1, 0, 1);
                double off = d.length() < 0.5 ? 0 : Math.toDegrees(Math.acos(Mth.clamp(d.normalize().dot(h.normalize()), -1, 1)));
                if (met.contains(e) || d.length() > CrabBody.CHAIN + 1.4 || off > 24 || e.getY() > boss.getY() + 1.7) continue;      // the chain counts as well as what hangs on it
                met.add(e);
                if (boss.strike(e, 6, Vec3.ZERO)) boss.sends(e, boss.landing(e), 0.74);
                boss.say(SoundEvents.NETHERITE_BLOCK_PLACE, 3F, 0.8F);
            }
        }
    };

    // ------------------------------------------------------------------ the lightship

    /**
     * Two beams from the lantern on top of the tower. They go round, and while they do each of them comes in to its feet and goes out to the
     * edge of the shore again, one in while the other is out: there is no place they do not get to. What burns is where they fall. It comes
     * after you meanwhile, claws and all. Shoot the lantern out and they stop at once.
     */
    private static final int LAMPED = CrabBody.PINCH * 7;

    private final LairMove<Wreckhermit> lamp = new LairMove<>(this, "lamp", 34, LAMPED, 14, 8) {
        private static final double WIDE = 1.9;
        private double at, in;

        private Vec3 out(int arm) {
            double r = 10.5 + 8 * Math.sin(in + arm * Math.PI);
            return boss.floor(boss.position().add(new Vec3(1, 0, 0).yRot((float) (at + arm * Math.PI)).scale(r))).add(0, 0.3, 0);
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 4);
            if (t != 2) return;
            Vec3 d = prey().subtract(boss.position());
            at = Math.atan2(-d.z, d.x) + 1.2;                       // not on top of you, to begin with
            in = 0;
            boss.say(SoundEvents.BEACON_ACTIVATE, 5F, 0.7F);
            for (int i = 0; i < 2; i++) {
                int arm = i;
                warn(out(arm), WIDE, 32);
                Ray.cast(boss, () -> !boss.doing("lamp") || boss.stage() == BossMove.Stage.RECOVER ? null : new Vec3[]{CrabBody.lantern(boss.body.now), out(arm)}, 1.3, 32, LAMPED, glow, 7).and(0xFFF3B0).through().strands();
            }
        }

        @Override
        public void active(int t) {
            at += Math.min(1, t / 20.0) * 0.045;
            in += Math.min(1, t / 20.0) * 0.062;
            if (t > 14) blows(t, 1);
            if (far() > 6.5 && t % CrabBody.PINCH > 16) boss.run(prey(), 0.3, 6);
            Vec3 light = CrabBody.lantern(boss.body.now);
            boss.burst(new Mote(0xD8FFF0, 5F, 5), light, 3, 0.35, 0.02);          // that is the thing to shoot
            boss.burst(new Mote(glow, 3F, 8), light, 3, 0.7, 0.05);
            if (t % 26 == 0) boss.say(SoundEvents.BEACON_AMBIENT, 4F, 1.4F);
            for (int i = 0; i < 2; i++) {
                Vec3 p = out(i);
                for (int k = 0; k < 7; k++) {
                    double a = t * 0.5 + k * Math.PI * 2 / 7;
                    boss.burst(new Mote(k % 2 == 0 ? 0xFFF3B0 : glow, 2.4F, 6, Mote.EXACT), p.add(Math.cos(a) * WIDE, 0, Math.sin(a) * WIDE), 1, 0.05, 0.01);
                }
                if (t % 3 == 0) boss.burst(ParticleTypes.CLOUD, p, 1, 0.6, 0.02);
                if (t > 0 && t % 10 == 0) hit(at(p.add(0, 0.8, 0), WIDE), 7, 0.4, 0.3);
            }
        }
    };

    /** Heaves itself up, and throws all of its weight forward: the whole lighthouse comes over its head and down on you. It takes it a moment to get that up again. */
    private final LairMove<Wreckhermit> tower = new LairMove<>(this, "tower", 24, 12, 20, 8) {
        @Override
        public void windup(int t) {
            if (t < 9) {
                boss.turnTo(ahead(12), 12);
                if (far() > 7) boss.run(prey(), 0.42, 10);
            }
            if (t == 3) boss.say(SoundEvents.RAVAGER_ROAR, 3F, 0.5F);
            if (t == 9) lane(boss.position().add(boss.forward().scale(1.5)), boss.position().add(boss.forward().scale(CrabBody.TOPPLES + 1)), 2.2, 15 + CrabBody.FELLED, 99);
            if (t == 14) boss.say(SoundEvents.BEACON_AMBIENT, 4F, 1.6F);
        }

        @Override
        public void active(int t) {
            if (t == 1) boss.say(SoundEvents.TRIDENT_THROW, 5F, 0.4F);
            if (t != CrabBody.FELLED) return;
            Vec3 f = boss.forward(), end = boss.floor(boss.position().add(f.scale(CrabBody.TOPPLES)));
            boss.say(SoundEvents.NETHERITE_BLOCK_PLACE, 5F, 0.4F);
            boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.7F);
            boss.say(SoundEvents.GLASS_BREAK, 4F, 0.6F);
            boss.shake(true);
            boss.burst(boss.soil(), end, 70, 1.2, 0.35);
            boss.burst(new Mote(0xD8FFF0, 2.6F, 14), end.add(0, 1, 0), 24, 0.6, 0.4);
            Vec3 l = Gait.left(boss.getYRot());
            for (LivingEntity e : boss.challengers()) if (Math.abs(e.getY() - boss.getY()) < 3 && off(boss.position().add(f.scale(1.5)), end, new Vec3(e.getX(), end.y, e.getZ())) < 1.7)
                boss.strike(e, 13, l.scale(e.position().subtract(boss.position()).dot(l) >= 0 ? 1.6 : -1.6).add(f.scale(0.6)).add(0, 0.66, 0));
            Field.ripple(boss, end, 9, 22, glow, 5);
        }
    };

    /** Lights up into the sky, one after another; and they come down red where you will be by then. */
    private final LairMove<Wreckhermit> flares = new LairMove<>(this, "flares", 12, 46, 8, 5) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 7);
            if (t == 3) boss.say(SoundEvents.CROSSBOW_LOADING_END, 4F, 0.7F);
        }

        @Override
        public void active(int t) {
            boss.prowl(prey(), 9, 0.2, 5);
            if (t % 9 != 0) return;
            Vec3 from = CrabBody.lantern(boss.body.now).add(0, 0.8, 0), at = boss.floor(boss.inside(t % 18 == 0 ? ahead(34) : prey(), 0.5));
            Field.warn(boss, at, 2, 34);
            Shot.fire(boss, Shot.Kind.FLARE, from, Shot.lob(Shot.Kind.FLARE, from, at, Math.max(0.05, at.subtract(from).horizontalDistance() / 34)), 6).lands((s, on) -> {
                hit(at(s.position(), 2), 7, 1.2, 0.6);
                boss.burst(new Mote(0xFF5A2A, 3F, 16), s.position(), 26, 0.5, 0.3);
                boss.burst(new Mote(0xFFF0C0, 2.6F, 12), s.position(), 10, 0.4, 0.35);
                ripples(s.position(), 4.5);
            });
            boss.say(SoundEvents.FIREWORK_ROCKET_LAUNCH, 5F, 0.7F);
        }
    };

    private final LairMove<Wreckhermit> horn = new LairMove<>(this, "horn", 18, 54, 12, 14) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 8);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 4);
            if (t % 18 != 2) return;
            boss.say(SoundEvents.RAID_HORN.value(), 6F, 0.5F);
            boss.shake(false);
            Vec3 at = boss.floor(boss.position());
            Field.ring(boss, at, 16, 18, glow, 0);
            for (LivingEntity e : near(boss.position().add(0, 1, 0), 15, 0.3)) boss.strike(e, 5, away(e, 1.35, 0.4));
        }
    };

    // ------------------------------------------------------------------ nothing at all

    /** To the next wreck, as fast as it can go without one. */
    private final LairMove<Wreckhermit> house = new LairMove<>(this, "house", 150, 28, 20, 10) {
        private int to;

        @Override
        public void windup(int t) {
            to = Mth.clamp(boss.phaseIndex(), 1, 2);
            Vec3 at = boss.middle().add(berth(to));
            if (t % 10 == 0) boss.say(SoundEvents.SPIDER_STEP, 4F, 0.6F);
            if (boss.run(at, 0.6, 10) < 2.6) boss.nextStage();
        }

        @Override
        public void active(int t) {
            if (t % 7 == 0) boss.say(SoundEvents.WOOD_PLACE, 4F, 0.5F);
            if (t != 14) return;
            entityData.set(HULL, to);
            entityData.set(NEXT, to + 1);
            shows = 2;
            boss.burst(boss.soil(), boss.position(), 80, 2, 0.3);
            boss.say(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 5F, 0.5F);
        }

        @Override
        public void recover(int t) {
            boss.turnTo(prey(), 6);
            if (t != 4) return;
            boss.say(SoundEvents.RAVAGER_ROAR, 4F, 1.2F);
            boss.quake(boss.position(), 10, 5);
        }
    };

    private final LairMove<Wreckhermit> roar = new LairMove<>(this, "roar", 14, 30, 10, 4) {
        @Override
        public void active(int t) {
            boss.turnTo(prey(), 8);
            if (t != 3) return;
            boss.say(SoundEvents.RAVAGER_ROAR, 5F, 1.5F);
            boss.say(SoundEvents.SPIDER_DEATH, 4F, 0.4F);
            boss.flare(boss.body.now.head, 60, 1.4, 0.6);
            boss.quake(boss.position(), 9, 5);
            shows = 2;
        }
    };

    private final LairMove<Wreckhermit> frenzy = new LairMove<>(this, "frenzy", 12, CrabBody.PINCH * 6, 12, 12) {
        @Override
        public void start() {
            super.start();
            boss.side(1);
            caught = false;
        }

        @Override
        public void windup(int t) {
            if (far() > 5) boss.run(prey(), 0.6, 13);
            else boss.turnTo(prey(), 12);
        }

        @Override
        public void active(int t) {
            blows(t, 1.9);
        }
    };

    /**
     * The heavy claw, opened out flat to a right angle, is a boomerang: it goes out along one side of a long loop and comes home
     * along the other. Until it is back there is nothing to hide behind. Whoever it meets it brings along ({@link #crush}), shield
     * and all. The long one never leaves its arm: whoever comes up to its face meanwhile gets that one, again and again.
     */
    private final LairMove<Wreckhermit> boomerang = new LairMove<>(this, "boomerang", 22, THROW + AWAY + 3, 8, 6) {
        private final java.util.Set<LivingEntity> out = new java.util.HashSet<>();
        private final List<Entity> marks = new java.util.ArrayList<>();

        @Override
        public void start() {
            super.start();
            boss.side(1);                                          // the heavy one's arm
            entityData.set(SNIP, -1);
        }

        /** It stays where it is, because the big claw's way is reckoned from there; it only turns. */
        private void snips(int t) {
            int from = entityData.get(SNIP), q = t - from;
            if (from >= 0 && q < CrabBody.PINCH) {
                if (q < 6) boss.turnTo(prey(), 14);
                lands(q, true);
                return;
            }
            if (t >= THROW + 4 && far() < NEAR && t + CrabBody.SHUTS + 2 <= THROW + AWAY) {
                entityData.set(SNIP, t);
                boss.turnTo(prey(), 14);
            } else if (far() < NEAR) boss.turnTo(prey(), 10);
            else boss.turnTo(boss.position().add(new Vec3(entityData.get(THROWN))), 6);
        }

        @Override
        public void windup(int t) {
            if (t < 8) boss.turnTo(prey(), 15);
            if (t != 8) return;
            Vec3 d = boss.ahead(24).subtract(boss.position()).multiply(1, 0, 1);
            double far = Mth.clamp(d.length() + 0.8, 6, 20);        // it turns round where you are, not behind you
            entityData.set(THROWN, (d.lengthSqr() < 0.1 ? boss.forward() : d.normalize()).scale(far).toVector3f());
            entityData.set(LOST, CrabBody.CRUSHER);                 // only to know which way round: it is still in its hand
            for (int i = 3; i < AWAY - 2; i += 3) marks.add(i == 3 ? warn(flown(i), 1.1, 14 + THROW + i).breaks() : warn(flown(i), 1.1, 14 + THROW + i).of(Field.BREAKS));
            entityData.set(LOST, -1);
        }

        @Override
        public void active(int t) {
            if (t > THROW) snips(t);
            else boss.turnTo(boss.position().add(new Vec3(entityData.get(THROWN))), 6);
            if (t == THROW) {
                entityData.set(LOST, CrabBody.CRUSHER);
                out.clear();
                boss.say(SoundEvents.TRIDENT_THROW, 5F, 0.6F);
            }
            if (t < THROW || t > THROW + AWAY) return;
            Vec3 now = flown(t - THROW);
            if ((t - THROW) % 5 == 0) boss.level().playSound(null, now.x, now.y, now.z, SoundEvents.PLAYER_ATTACK_SWEEP, boss.getSoundSource(), 2F, 0.6F);
            if (t == THROW + AWAY / 2) out.clear();                  // it may meet you once on the way out and once on the way home
            for (LivingEntity e : at(now, 1.7)) if (out.add(e) && tears(e) && boss.strike(e, 5, Vec3.ZERO)) {
                prize = e;
                entityData.set(THROWN, now.subtract(boss.position()).toVector3f());
                boss.startMove(crush);
                return;
            }
            if (t == THROW + AWAY) {
                boss.say(SoundEvents.ARMOR_EQUIP_TURTLE, 5F, 0.5F);
                boss.say(SoundEvents.NETHERITE_BLOCK_PLACE, 1.5F, 1.4F);
                entityData.set(LOST, -1);
            }
        }

        @Override
        public void stop() {
            entityData.set(LOST, -1);
            entityData.set(SNIP, -1);
            marks.forEach(Entity::discard);                        // it is not coming that way any more
            marks.clear();
        }
    };

    /** Whatever they hold up against it is knocked out of the way, for a moment. */
    private boolean tears(LivingEntity e) {
        disables(e, 50);
        return true;
    }

    @Nullable
    private LivingEntity prize;
    /** On the end of the harpoon, not in the claw it threw. */
    private boolean hooked;

    /**
     * The claw has somebody in it. It comes straight home with them, goes up, shuts, and throws them away. Enough blows on the crab
     * meanwhile, theirs or a friend's, and it lets go.
     */
    private final LairMove<Wreckhermit> crush = new LairMove<>(this, "crush", HOME, 24, 11, 6) {
        private static final float ENOUGH_TO_LET_GO = 20;

        @Override
        public void start() {
            super.start();
            boss.side(1);
            if (prize == null) return;
            prize.stopRiding();
            if (hooked) entityData.set(HOOK, prize.getId());
            else entityData.set(LOST, CrabBody.CRUSHER);
            entityData.set(CAUGHT, prize.getId());
            boss.say(SoundEvents.IRON_TRAPDOOR_CLOSE, 5F, 0.5F);
            boss.say(SoundEvents.NETHERITE_BLOCK_PLACE, 1.5F, 1.5F);
            boss.burst(ParticleTypes.CRIT, prize.getBoundingBox().getCenter(), 24, 0.4, 0.3);
        }

        /** Nobody there any more, or it hurts too much. */
        private boolean lost() {
            if (prize != null && prize.isAlive() && !prize.isRemoved() && prize.level() == boss.level() && prize.distanceTo(boss) < 40 && boss.pain < ENOUGH_TO_LET_GO) return false;
            if (prize != null && boss.pain >= ENOUGH_TO_LET_GO) boss.say(SoundEvents.SPIDER_HURT, 4F, 0.4F);
            boss.endMove();
            return true;
        }

        @Override
        public void windup(int t) {
            if (lost()) return;
            if (t % 4 == 1) boss.level().playSound(null, prize.getX(), prize.getY(), prize.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, boss.getSoundSource(), 2F, 0.5F);
        }

        @Override
        public void active(int t) {
            if (t < 16 && lost()) return;
            if (t == 0) {
                entityData.set(LOST, -1);
                entityData.set(HOOK, -1);
                boss.say(SoundEvents.ARMOR_EQUIP_TURTLE, 5F, 0.5F);
            }
            if (t == 10) {
                boss.strike(prize, 10, Vec3.ZERO);
                boss.say(SoundEvents.NETHERITE_BLOCK_PLACE, 3F, 0.5F);
                boss.say(SoundEvents.TURTLE_EGG_CRACK, 5F, 0.4F);
                boss.burst(ParticleTypes.CRIT, prize.getBoundingBox().getCenter(), 40, 0.4, 0.5);
                boss.shake(true);
            }
            if (t < 10) boss.turnTo(boss.middle(), 7);                 // toward where there is room to throw
            if (t == 16) entityData.set(CAUGHT, -1);                 // a moment before, so that nobody's game still holds on
            if (t == 18) {
                boss.sends(prize, boss.landing(prize), 0.75);
                boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 5F, 0.4F);
                boss.say(SoundEvents.TRIDENT_THROW, 4F, 0.5F);
            }
        }

        @Override
        public void stop() {
            entityData.set(LOST, -1);
            entityData.set(HOOK, -1);
            entityData.set(CAUGHT, -1);
            prize = null;
            hooked = false;
        }
    };

    /** For checks: who is in its claw? -1 = nobody. */
    public int caught() {
        return entityData.get(CAUGHT);
    }

    private final LairMove<Wreckhermit> death = new LairMove<>(this, "death", 32, 66, 10, 0) {
        @Override
        public void windup(int t) {
            if (t == 3) boss.say(SoundEvents.SPIDER_DEATH, 5F, 0.3F);
            if (t % 7 == 0) boss.burst(ParticleTypes.CLOUD, boss.body.now.body, 8, 1, 0.05);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.say(SoundEvents.TURTLE_EGG_BREAK, 5F, 0.4F);
                boss.burst(boss.soil(), boss.position(), 60, 1.5, 0.2);
            }
            if (t % 9 == 0) boss.burst(ParticleTypes.BUBBLE_POP, boss.body.now.head, 10, 0.6, 0.05);
        }

        @Override
        public void recover(int t) {
            if (t != 8) return;
            boss.flare(boss.body.now.body, 80, 1.3, 0.8);
            boss.say(SoundEvents.TURTLE_EGG_CRACK, 5F, 0.3F);
            boss.end();
        }
    };

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HULL, CrabBody.GALLEON);
        entityData.define(NEXT, 1);
        entityData.define(LOST, -1);
        entityData.define(SNIP, -1);
        entityData.define(THROWN, new org.joml.Vector3f(0, 0, 10));
        entityData.define(CAUGHT, -1);
        entityData.define(HOOK, -1);
        entityData.define(HUB, Optional.empty());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(HULL, Mth.clamp(phaseIndex(), 0, 3));
        entityData.set(NEXT, Mth.clamp(phaseIndex() + 1, 1, 3));
    }

    static Wreckhermit lay(net.minecraft.world.level.ServerLevelAccessor level, BlockPos home) {
        return lay(Bosses.WRECKHERMIT.get(), level, home);
    }
}
