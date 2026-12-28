package IGoByJake.quicreate.boss.mercury;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.Act;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.LairMove;
import IGoByJake.quicreate.boss.core.Paired;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.entity.Field;
import IGoByJake.quicreate.boss.entity.Harm;
import IGoByJake.quicreate.boss.entity.Hue;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Pack;
import IGoByJake.quicreate.boss.entity.Shot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ferrox and Azur: twin rams, one the north of a magnet and one the south. The first of the pair is Ferrox.
 * <p>
 * There is nothing in them but iron and what holds it: every plate, every length of horn hangs in the air by itself round a core
 * that shines. So a ram that runs into a wall does not turn round. It comes apart, goes together again the other way about, and is
 * already on its way back. The same iron can be a wheel, a hammer, a thunderstorm; and the two of them together one ram with a
 * head at either end. The blue one has the outside of the yard, where the wall throws it back: it rolls, and it storms. The red one has
 * the red spire in the middle: it throws you out to the wall from up there and comes after you head first. If all it finds is the
 * wall, which is blue, it sticks. That, and each other, is all that ever stops them.
 */
public class Ram extends Paired {
    /** How often it has gone together the other way about, and which way it faced after the last time. */
    private static final EntityDataAccessor<Integer> FLIPS = SynchedEntityData.defineId(Ram.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FACED = SynchedEntityData.defineId(Ram.class, EntityDataSerializers.FLOAT);
    /** While the two of them are one: is it stuck, and pulling at itself so that the light shows in the middle? */
    private static final EntityDataAccessor<Boolean> SEAM = SynchedEntityData.defineId(Ram.class, EntityDataSerializers.BOOLEAN);
    /** Ticks that takes. */
    private static final int REFORMS = 8;
    public static final int RED = 0xFF4A3A, BLUE = 0x3484FF;
    public static final double ARENA = 16.5;

    public final Gait body = new Gait(RamBody.BUILD);
    private final Gait.Frame frame = new Gait.Frame(RamBody.BUILD);
    private final Gait.Frame last = new Gait.Frame(RamBody.BUILD);
    private int flips, flippedAt = -99, sat;
    /** How far it has laid itself over onto the wall, 0 to 1, and which way is up for it there. */
    private double cling, clingO;
    private Vec3 inward = new Vec3(0, 0, 1);
    private double wheel, wheelO, swarm, swarmO, joined, joinedO, seam, seamO, asHammer, asHammerO, turned, turnedO, lift, liftO;
    /** One leap onto the spire, how much of it is looking; how long it takes up there to throw everyone off, and to take aim. */
    private static final int LEAP = 34, LOOKS = 20, THROWS = 26, AIMS = 34, LOCKED = 14;

    public Ram(EntityType<? extends Ram> type, Level level) {
        super(type, level, RED);
        barColour(BossEvent.BossBarColor.PURPLE);
        body.landing = this::foot;
        body.stride = Gait.Stride.HOOVES;
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.ARMOR, 4);
    }

    // ------------------------------------------------------------------ body

    @Override
    protected double tower(Vec3 feet) {                            // the spire is not theirs, and it knows what to do about somebody up there
        return feet.subtract(middle()).horizontalDistance() < 4 ? 0 : super.tower(feet);
    }

    @Override
    protected java.util.Set<String> high() {
        return java.util.Set.of("volley");
    }

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 1.1F, 1.0F), new BossPart(this, 1.5F, 1.5F), new BossPart(this, 1.35F, 1.35F)};
    }

    @Override
    protected void placeParts(BossPart[] parts) {
        Vec3 a = body.now.head, b = body.now.chest, c = body.now.hips;
        if (asHammer > 0.6) {
            double up = Math.toRadians(lift);
            Vec3 d = forward().scale(Math.cos(up)).add(0, Math.sin(up), 0), from = position().add(0, 0.7, 0);
            a = from.add(d.scale(RamBody.HAFT));
            b = from.add(d.scale(RamBody.HAFT * 0.55));
            c = from.add(d.scale(RamBody.HAFT * 0.2));
        }
        if (cling > 0) {
            Vec3 way = forward();
            a = position().add(RamBody.leans(a.subtract(position()), way, inward, cling));
            b = position().add(RamBody.leans(b.subtract(position()), way, inward, cling));
            c = position().add(RamBody.leans(c.subtract(position()), way, inward, cling));
        }
        parts[0].middle(a);
        parts[1].middle(b);
        parts[2].middle(c);
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        boolean up = move.equals("perch") && stage == 1;
        double goes = position().subtract(xo, yo, zo).dot(forward());
        String how = move.equals("volley") ? "filings" : move.equals("janus") ? stage != 1 ? "charge" : goes > 0.2 ? "dash" : goes < -0.2 ? "trails" : "janus" : !move.equals("perch") ? move : stage == 0 || up && t < LOOKS ? "charge" : stage == 2 || up && t < LEAP ? "hop" : t < LEAP + THROWS ? "pull" : t < LEAP + THROWS + AIMS ? "perched" : "dash";
        double begins = !up ? 0 : t < LOOKS ? 0 : t < LEAP ? LOOKS : t < LEAP + THROWS ? LEAP : t < LEAP + THROWS + AIMS ? LEAP + THROWS : 0;
        double lasts = !up ? n : t < LOOKS ? LOOKS : t < LEAP ? LEAP - LOOKS : t < LEAP + THROWS ? THROWS : AIMS;
        RamBody.pose(body, how.equals("dazed") ? "clash" : how, up && t < LOOKS ? 0 : stage, t - begins, lasts, asleep(), side(), tickCount + (second() ? 57 : 0));
        if (flips != entityData.get(FLIPS)) {                        // the other way about, all at once: what it looks like in between is for draw
            flips = entityData.get(FLIPS);
            if (body.ready()) {                                       // nobody has seen it yet, so there is nothing to change from: it just is that way round
                last.between(body.now, body.now, 0);
                flippedAt = tickCount;
            }
            if (level().isClientSide) face(entityData.get(FACED));
            yRotO = getYRot();
            body.again();
        }
        boolean walls = move.equals("arc") && stage == 1, table = up && t >= LEAP;
        clingO = cling;
        cling = Mth.clamp(cling + (walls ? 0.12 : -0.2), 0, 1);
        Vec3 in = middle().subtract(position()).multiply(1, 0, 1);
        if (cling > 0 && in.lengthSqr() > 1) inward = in.normalize();
        body.tick(position(), getYRot(), Mth.wrapDegrees(yHeadRot - getYRot()), walls || table ? (x, z, near) -> getY() : this::ground);      // on the wall the wall is its floor
        boolean on = stage < 2;
        wheelO = wheel;
        wheel = Mth.clamp(wheel + (on && (move.equals("roll") || move.equals("circuit")) ? 0.1 : -0.12), 0, 1);
        swarmO = swarm;
        swarm = Mth.clamp(swarm + (on && move.equals("storm") ? 0.08 : -0.11), 0, 1);
        asHammerO = asHammer;
        asHammer = Mth.clamp(asHammer + (on && move.equals("hammer") ? 0.09 : -0.12), 0, 1);
        joinedO = joined;
        joined = Mth.clamp(joined + (stage == 1 && move.equals("janus") ? 0.1 : -0.12), 0, 1);
        seamO = seam;
        seam = Mth.clamp(seam + (entityData.get(SEAM) && stage == 1 && move.equals("janus") ? 0.14 : -0.2), 0, 1);
        liftO = lift;
        lift = move.equals("hammer") && stage == 1 ? RamBody.lift(t) : Math.max(0, lift - 9);
        turnedO = turned;
        turned += move.equals("roll") || move.equals("circuit") ? 0.2 + position().subtract(xo, yo, zo).horizontalDistance() / 1.1 : 0;
        if (move.isEmpty() && wheel <= 0) turned = turnedO = 0;
        if (level().isClientSide && !asleep() && random.nextInt(3) == 0) {
            Vec3 at = body.now.head.add((random.nextDouble() - 0.5) * 1.2, 0.4, (random.nextDouble() - 0.5) * 1.2);
            level().addParticle(new Mote(colour(), 1.6F, 12), at.x, at.y, at.z, 0, 0.02, 0);
        }
    }

    @Override
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready()) return;
        frame.between(body.before, body.now, partial);
        List<RamBody.Part> now = RamBody.ram(frame, age), was = tickCount - flippedAt < REFORMS ? RamBody.ram(last, age) : null;
        double back = (tickCount - flippedAt + partial) / REFORMS, w = Mth.lerp(partial, wheelO, wheel), s = Mth.lerp(partial, swarmO, swarm), h = Mth.lerp(partial, asHammerO, asHammer), j = Mth.lerp(partial, joinedO, joined), large = RamBody.SIZE * (1 + 0.12 * j), turn = Mth.lerp(partial, turnedO, turned), glow = asleep() ? 0.15 : 0.9;
        Vec3 at = getPosition(partial), mid = at.add(0, 1.3 * RamBody.SIZE, 0), way = Gait.forward(Mth.rotLerp(partial, yRotO, getYRot()));
        for (int i = 0; i < now.size(); i++) {
            RamBody.Part p = now.get(i);
            if (was != null) p = RamBody.between(was.get(i), p, back, i, mid);
            if (w > 0) p = RamBody.between(p, RamBody.wheel(p, i, now.size(), mid, way, turn), w, i, mid);
            if (s > 0) p = RamBody.between(p, RamBody.swarm(p, i, now.size(), mid, age), s, i, mid);
            if (h > 0) p = RamBody.between(p, RamBody.hammer(p, i, at, way, Mth.lerp(partial, liftO, lift)), h, i, mid);
            if (j > 0) p = RamBody.between(p, RamBody.half(p, i, at, way, Mth.lerp(partial, seamO, seam)), j, i, mid);
            double lean = Mth.lerp(partial, clingO, cling);
            if (lean > 0) p = new RamBody.Part(p.name(), at.add(RamBody.leans(p.at().subtract(at), way, inward, lean)), RamBody.leans(p.way(), way, inward, lean), RamBody.leans(p.up(), way, inward, lean));
            out.piece(p.name(), p.at(), p.way(), p.up(), large, large, glow);
        }
    }

    /** They come one after the other: none of them is that hard. */
    @Override
    protected float eased() {
        return 0.85F;
    }

    /** The light of the storm: it grows over its back, and all through the storm it burns in the middle of it. That is what to shoot, at any time. */
    @Override
    @Nullable
    public Orb brews(float partial) {
        if (doing("janus")) {                                       // where the two of them meet: one light, and the first of them has it
            double open = Mth.lerp(partial, seamO, seam);
            return second() || open <= 0.02 ? null : new Orb(getPosition(partial).subtract(Gait.forward(Mth.rotLerp(partial, yRotO, getYRot())).scale(HALF)).add(0, 1.6 * RamBody.SIZE, 0), 0.2 + (0.95 + 0.08 * Math.sin((tickCount + partial) * 0.7)) * open, VIOLET, 0xFFFFFF);
        }
        if (!doing("storm") || stage() == BossMove.Stage.RECOVER) return null;
        double t = stageTicks() + partial;
        boolean up = stage() == BossMove.Stage.ACTIVE;
        double size = up ? 1 + 0.07 * Math.sin(t * 0.5) : Mth.clamp((t - 3) / (BREWS - 6.0), 0, 1), over = up ? Mth.clamp(1 - t / 14, 0, 1) : 1;
        return size <= 0.02 ? null : new Orb(getPosition(partial).add(0, 1.3 * RamBody.SIZE + over * (0.3 * RamBody.SIZE + 0.7 + 1.5 * size), 0), 0.25 + 1.75 * size, colour(), 0xBFE4FF);
    }

    /** How long it takes to get going. */
    private static final int BREWS = 26;

    /** Goes together again facing this way, at once. */
    private void flips(Vec3 way) {
        float yaw = (float) Gait.yawOf(way);
        face(yaw);
        entityData.set(FACED, yaw);
        entityData.set(FLIPS, entityData.get(FLIPS) + 1);
        burst(new Mote(colour(), 2.2F, 12), chest(), 26, 0.7, 0.35);
        burst(ParticleTypes.ELECTRIC_SPARK, chest(), 14, 0.8, 0.4);
        say(Pack.sound("alexscaves:magnetron_assemble", SoundEvents.CHAIN_PLACE), 2.5F, 1.5F);
    }

    /** Is this one the red pole? It always was, and always will be. */
    public boolean red() {
        return !second();
    }

    public int colour() {
        return red() ? RED : BLUE;
    }

    @Override
    public String skin() {
        return red() ? "" : "_azur";
    }

    @Override
    protected SoundEvent footfall() {
        return SoundEvents.IRON_GOLEM_STEP;
    }

    @Override
    protected double heavy() {
        return 1;
    }

    @Override
    protected int turnWeight() {
        return 5;
    }

    @Override
    protected double arena() {
        return ARENA;
    }

    @Override
    protected double wakesAt() {
        return 15;
    }

    @Override
    protected BossMove<?> waking() {
        return wake;
    }

    @Override
    protected BossMove<?> dies() {
        return death;
    }

    // ------------------------------------------------------------------ two of them

    @Override
    protected boolean two() {
        return true;
    }

    @Override
    protected Vec3 beside() {
        return bed().add(7, 0, 0);
    }

    @Override
    protected Vec3 bed() {
        return middle().add(-3.5, 0, -8);
    }

    @Nullable
    private Ram twin() {
        return other() instanceof Ram r ? r : null;
    }

    @Override
    protected void settled() {
    }

    /** Finds its way round the spires, except when it is running something down. */
    @Override
    protected double girth() {
        return doing("pincer") || doing("dash") || doing("roll") || doing("circuit") || doing("storm") || doing("perch") || doing("janus") || doing("arc") && stage() == BossMove.Stage.ACTIVE ? 0 : 1.8;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (asleep() && !tidied && !second() && level() instanceof net.minecraft.server.level.ServerLevel l) {
            tidied = true;
            LodeYard.tidies(l, BlockPos.containing(middle()));
        }
        if (asleep() || isRemoved() || dying() || first().dying() || second()) return;
        dethrones();
        Ram t = twin();
        if (t != null && rushing() && t.rushing() && meet(t)) clash(t);
    }

    /** Did they run into each other in the course of this tick? They are fast: it is the way they came that counts. */
    private boolean meet(Ram t) {
        Vec3 a = position().subtract(t.position()), v = getDeltaMovement().subtract(t.getDeltaMovement());
        double p = v.lengthSqr() < 1.0E-4 ? 0 : Mth.clamp(-a.dot(v) / v.lengthSqr(), -0.2, 1);
        return a.add(v.scale(p)).horizontalDistance() < 2.1;
    }

    /** Nobody sits out this fight on top of the spire: it hums, and then it throws them off. */
    private void dethrones() {
        Vec3 top = LodeYard.top(middle());
        boolean any = false;
        for (LivingEntity e : rivals()) any |= e.getY() > top.y - 0.6 && e.position().subtract(top).horizontalDistance() < 3;
        if (!any) {
            sat = 0;
            return;
        }
        if (++sat == 24) {
            Field.warn(this, top, 1.6, 22);
            level().playSound(null, top.x, top.y, top.z, SoundEvents.LODESTONE_COMPASS_LOCK, getSoundSource(), 3F, 0.6F);
        }
        if (sat < 46) return;
        sat = 0;
        burst(new Mote(RED, 2.6F, 16), top.add(0, 0.5, 0), 60, 0.8, 0.5);
        level().playSound(null, top.x, top.y, top.z, SoundEvents.TRIDENT_RIPTIDE_2, getSoundSource(), 3F, 0.7F);
        for (LivingEntity e : challengers()) {
            Vec3 d = e.position().subtract(top).multiply(1, 0, 1);
            if (e.getY() > top.y - 0.6 && d.length() < 3) strike(e, 4, (d.length() < 0.1 ? new Vec3(0, 0, 1) : d.normalize()).scale(1.3).add(0, 0.4, 0));
        }
    }

    private Vec3 chest() {
        return body.now.chest;
    }

    private boolean rushing() {
        return (doing("pincer") || doing("dash") || doing("roll")) && stage() == BossMove.Stage.ACTIVE;
    }

    private boolean attacking() {
        return move() != null && !open() && !doing("wake");
    }

    /** Head on. */
    private void clash(Ram t) {
        Vec3 at = chest().lerp(t.chest(), 0.5);
        burst(new Mote(RED, 2.4F, 14), at, 40, 0.6, 0.5);
        burst(new Mote(BLUE, 2.4F, 14), at, 40, 0.6, 0.5);
        say(SoundEvents.ANVIL_LAND, 5F, 0.4F);
        shake(true);
        for (Ram r : List.of(this, t)) {
            r.dash(r.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.7));
            r.side(r.random.nextBoolean() ? 1 : -1);
            r.startMove(r.clash);
        }
        take(getMaxHealth() * 0.05F, null);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isRemoved() && doing("pull") && stage() == BossMove.Stage.ACTIVE) tugs(e -> {
            Vec3 d = position().subtract(e.position()).multiply(1, 0, 1);
            return d.length() > 17 || d.length() < 2.2 ? null : d.normalize().scale(e.onGround() ? 0.062 : 0.03);
        });
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected List<BossPhase<?>> createPhases() {
        breakers("hammer");
        leads("pull", "butt", "hammer");
        leads("repel", "roll", "hammer", "dash", "volley");
        leads("circuit", "storm");
        leads("roll", "storm", "butt");
        leads("hop", "hammer", "butt");
        leads("volley", "dash", "perch");
        return List.of(new Act<>(this, "apart", 0.8, this::choose, this::circle, () -> { }), new Act<>(this, "together", 0.55, this::choose, this::circle, () -> both(true)),
                new Act<>(this, "reversal", -1, this::choose, this::circle, () -> both(false)));
    }

    /** A new act opens with both of them. */
    private void both(boolean run) {
        if (!second()) startMove(run ? arc : whirl);
    }

    /**
     * Neither of them ever turns tail. The red one is the bully: always close, always coming on, right round you. The blue one bides its time:
     * it keeps a few lengths off on your other side, never far, and comes in now and then.
     */
    private void circle() {
        Vec3 p = prey();
        lookAt = p;
        Ram t = twin();
        if (red()) {
            stalks(p, 4.6, 0.4, 0.55 * side());
            return;
        }
        double off = tickCount % 130 < 40 ? 5 : 8.5;                 // a feint, and back out to where it was
        if (t == null || t.position().subtract(p).horizontalDistance() < 1) {
            stalks(p, off, 0.34, 0.5 * side());
            return;
        }
        // across from the other one, so that you have one of them behind you
        Vec3 out = p.subtract(t.position()).multiply(1, 0, 1).normalize(), at = position().subtract(p).multiply(1, 0, 1);
        double a = Math.atan2(out.z, out.x), now = Math.atan2(at.z, at.x), gap = Math.toRadians(Mth.wrapDegrees(Math.toDegrees(a - now)));
        stalks(p, off, 0.36, Math.abs(gap) < 0.25 ? 0.25 * side() : Mth.clamp(gap, -0.7, 0.7));
    }

    /** Round this spot at so great a distance, so far on along the ring each time. */
    private void stalks(Vec3 p, double off, double speed, double by) {
        Vec3 out = position().subtract(p).multiply(1, 0, 1);
        double a = Math.atan2(out.z, out.x) + by, far = out.length();
        Vec3 to = inside(p.add(Math.cos(a) * off, 0, Math.sin(a) * off), 2);
        run(to, far > off * 1.8 ? speed * 1.6 : speed, 9);
        lookAt = p;
    }

    private static final double OUTSIDE = 13.2;

    /** How often the red one has had its turn since the blue one had, kept by the first of them; and how long this one has left it to the other. */
    private int reds, passes;

    private BossMove<?> choose() {
        Ram t = twin(), one = (Ram) first();
        boolean busy = t != null && t.attacking();
        if (t != null && act() > 0 && one.singles >= 4) {           // every so often it is both of them together, whatever else has been going on
            if (busy) return null;
            if (second()) return null;
            one.singles = 0;
            return together();
        }
        if (busy) return fills(t);
        if (second() && t != null && t.move() == null && one.reds < 2 && ++passes < 24) return null;      // two for the red one, then one for the blue one; nobody waits long
        passes = 0;
        one.reds = second() ? 0 : one.reds + 1;
        if (red() && one.reds > 2 && t != null && t.move() == null && random.nextInt(3) > 0) return null;
        one.singles++;
        LivingEntity e = nearest();
        if (e != null && e.invulnerableTime > 0 && random.nextInt(10) < 8) return null;            // they let you get up first
        int act = act();
        boolean free = t != null && t.move() == null;
        if (red()) {                                                // the spire
            may(perch, act > 0 ? 8 : 6);
            may(hammer, 7);
            may(stomp, 5);
            may(dash, 6);
            may(volley, 4);
        } else {                                                    // the wall
            may(circuit, 7);
            may(roll, 6);
            may(storm, bothered() ? 0 : 6);
        }
        may(pull, 3);
        may(butt, 7);
        may(pincer, free ? 3 : 0);
        return pick();
    }

    /** Has it looked round its yard yet, since it was loaded? */
    private boolean tidied;
    /** When it was last struck. */
    private int struck = -99;

    /** Somebody stands on it, or has only just hit it: no time to light anything over its own back, it would go off at once. */
    private boolean bothered() {
        if (tickCount < struck + 50) return true;
        for (LivingEntity e : rivals()) if (e.getY() > getY() + 0.9 && e.getY() < getY() + 5 && e.position().subtract(position()).horizontalDistance() < 2.6) return true;
        return false;
    }

    /** Moves of either of them since they last did something together; and what that was. */
    private int singles, joint;

    /** One after another, so that all of them come round: none of them waits for something else to have happened first. */
    private BossMove<?> together() {
        List<BossMove<?>> all = act() > 1 ? List.of(janus, arc, whirl) : List.of(janus, arc);
        return all.get(joint++ % all.size());
    }

    /**
     * The other one is at something: what this one does meanwhile. Never two heavy things at once, and never two that land together. While
     * the storm hangs over the yard the red one has the floor to itself; otherwise it puts in something small between the other one's blows.
     */
    @Nullable
    private BossMove<?> fills(Ram t) {
        if (t.doing("janus") || t.doing("arc") || t.doing("whirl") || t.doing("pincer") || t.doing("repel") || ++waited < (t.doing("storm") ? 14 : red() ? 24 : 48)) return null;
        waited = 0;
        ((Ram) first()).singles++;
        LivingEntity e = nearest();
        if (e != null && e.invulnerableTime > 0) return null;
        may(butt, 7);
        if (red()) {
            may(volley, 4);
            if (t.doing("storm")) {
                may(stomp, 5);
                may(dash, 5);
                may(hammer, 3);
            }
        } else if (!t.doing("perch")) may(roll, t.doing("volley") ? 5 : 0);
        return pick();
    }

    private int waited;

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return peaceful() || aloft() ? null : repel;
    }

    @Override
    protected BossMove<?> punishes() {
        return red() ? hammer : roll;
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return body.ready() && (doing("clash") || doing("dazed")) && stage() == BossMove.Stage.ACTIVE ? body.now.head.add(0, 1.7, 0) : null;
    }

    public boolean open() {
        return (doing("clash") || doing("dazed")) && stage() != BossMove.Stage.WINDUP;
    }

    @Override
    protected float suffers(DamageSource source, float amount, @Nullable Vec3 from) {
        if (doing("wake")) return 0;
        if (!IGoByJake.quicreate.boss.core.Quarry.shot(source)) struck = tickCount;
        float much = amount * (open() ? 1.7F : 0.75F);
        if (doing("janus") && ((Ram) first()).entityData.get(SEAM)) ((Ram) first()).strain += much;
        if (!second()) return much;
        if (invulnerableTime > 10) return 0;
        pain += much;
        wounded(source, much);
        bleeds(source, much);
        return 0;
    }

    @Override
    protected void wounded(DamageSource source, float amount) {
        say(SoundEvents.IRON_GOLEM_HURT, 1.4F, 0.7F);
        burst(ParticleTypes.CRIT, chest(), 7, 0.5, 0.2);
    }

    private void hits(List<LivingEntity> all, float damage, double flat, double up) {
        for (LivingEntity e : all) if (strike(e, damage, e.position().subtract(position()).multiply(1, 0, 1).normalize().scale(flat).add(0, up, 0))) say(SoundEvents.GOAT_RAM_IMPACT, 4F, 0.6F);
    }

    private final LairMove<Ram> wake = new LairMove<>(this, "wake", 34, 28, 14, 12) {
        @Override
        public void windup(int t) {
            if (t == 20) boss.say(SoundEvents.CHAIN_PLACE, 3F, 0.5F);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 5);
            if (t != (second() ? 12 : 3)) return;
            boss.say(SoundEvents.GOAT_SCREAMING_AMBIENT, 4F, second() ? 0.8F : 0.5F);
            boss.say(SoundEvents.IRON_GOLEM_REPAIR, 3F, 0.5F);
            boss.darts(new Hue(colour()), chest(), 40, 1.1, 0.5);
            boss.shake(false);
        }
    };

    /** Has the run under way met anyone? */
    private boolean found;

    /** What a run came to this tick. */
    private enum Met { NOTHING, WALL }

    /** Straight on, striking whoever is before its horns; says what else was. */
    private Met rush(Vec3 way, double speed, float damage) {
        return rush(way, speed, damage, 1.2);
    }

    private Met rush(Vec3 way, double speed, float damage, double wide) {
        turnTo(position().add(way.scale(8)), 16);
        dash(way.scale(speed));
        Vec3 nose = position().add(way.scale(doing("roll") ? 1.1 : 1.7)), tail = position().subtract(way.scale(Math.max(0.5, speed)));
        Vec3 going = way.scale(speed);
        List<LivingEntity> met = challengers().stream().filter(e -> Math.abs(e.getY() - getY()) < 2.6 && off(shown(e, tail, going), shown(e, nose, going), e.position()) < wide).toList();
        for (LivingEntity e : met) {                                 // thrown to the side it was already on, not carried along
            Vec3 d = e.position().subtract(position()), l = new Vec3(way.z, 0, -way.x);
            if (strike(e, damage, way.scale(1.3).add(l.scale(d.dot(l) >= 0 ? 1.7 : -1.7)).add(0, 0.66, 0))) {
                say(SoundEvents.GOAT_RAM_IMPACT, 4F, 0.6F);
                found = true;
            }
        }
        if (tickCount % 2 == 0) burst(new Mote(colour(), 2F, 12), position().add(0, 0.5, 0), 4, 0.4, 0.02);
        // it is thrown back when its rim, or its horns, are at the magnet: seen from outside there is no gap between the two
        Vec3 tip = position().add(way.scale((doing("roll") ? 1.15 : 1.7) + speed * 0.5)).subtract(middle());
        double r = tip.horizontalDistance();
        return (r < LodeYard.SPIRE || r > LodeYard.WALL + 0.8) && way.dot(LodeYard.off(tip)) < 0 ? Met.WALL : Met.NOTHING;
    }

    /** Round and round along the wall as a wheel, gathering speed, and then in at you. */
    private final LairMove<Ram> circuit = new LairMove<>(this, "circuit", 14, 170, 1, 0) {
        @Override
        public void start() {
            super.start();
            boss.side(boss.random.nextBoolean() ? 1 : -1);
        }

        @Override
        public void windup(int t) {
            if (t == 2) boss.say(SoundEvents.GOAT_SCREAMING_AMBIENT, 4F, 0.6F);
            rounds(0.45);
        }

        private void rounds(double speed) {
            Vec3 out = boss.position().subtract(boss.middle()).multiply(1, 0, 1);
            double a = Math.atan2(out.z, out.x) + boss.side() * 0.42;
            boss.run(boss.middle().add(Math.cos(a) * OUTSIDE, 0, Math.sin(a) * OUTSIDE), speed, 11);
            boss.lookAt = prey();
            if (boss.tickCount % 2 == 0) boss.burst(new Mote(colour(), 2F, 12), boss.position().add(0, 0.5, 0), 3, 0.4, 0.02);
        }

        @Override
        public void active(int t) {
            rounds(0.8);
            Vec3 going = boss.position().subtract(boss.xo, boss.yo, boss.zo);
            for (LivingEntity e : boss.challengers()) if (shown(e, boss.position(), going).subtract(e.position()).horizontalDistance() < 1.15 && Math.abs(e.getY() - boss.getY()) < 2) strike(e, 8, e.position().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(1.8).add(0, 0.6, 0));
            if (t > 34 + 12 * (boss.getId() % 3)) boss.startMove(roll);
        }

        @Override
        public void recover(int t) {
            boss.endMove();
        }
    };

    /**
     * Straight at you, or at where you will be, to the wall behind you. There it goes together again the other way about and comes
     * straight back; and again, and again. Every time the strip on the floor shows first, but not for long.
     */
    private final LairMove<Ram> dash = new LairMove<>(this, "dash", 20, 320, 10, 8) {
        private static final double SPEED = 1.45;
        private static final int COIL = 10;
        private Vec3 way = Vec3.ZERO;
        private int coil, legs, ran;

        private void aims(int wait) {
            LivingEntity e = boss.nearest();
            Vec3 to = e == null || legs % 2 == 0 ? prey() : ahead(wait + far() / SPEED);
            way = to.subtract(boss.position()).multiply(1, 0, 1).normalize();
            coil = wait;
            ran = 0;
            found = false;
            legs++;
            Vec3 from = boss.position(), end = boss.middle().add(LodeYard.line(from.subtract(boss.middle()), way)).add(0, 1.2, 0);
            lane(from.add(way.scale(1.6)), end, 2, wait, SPEED);
            boss.level().playSound(null, end.x, end.y, end.z, SoundEvents.BEACON_POWER_SELECT, boss.getSoundSource(), 4F, 1.7F);
        }

        @Override
        public void start() {
            super.start();
            legs = 0;
            boss.say(SoundEvents.GOAT_PREPARE_RAM, 5F, 0.6F);
        }

        @Override
        public void windup(int t) {
            if (t < 6) boss.turnTo(prey(), 16);
            if (t == 6) aims(14);
            if (t > 6) boss.turnTo(boss.position().add(way.scale(5)), 16);
            if (t < 12) boss.burst(boss.soil(), boss.position(), 8, 0.8, 0.12);
            if (t == 19) coil = 0;
        }

        @Override
        public void active(int t) {
            if (coil > 0) {
                boss.turnTo(boss.position().add(way.scale(5)), 20);
                if (--coil == 0) boss.say(SoundEvents.TRIDENT_RIPTIDE_3, 4F, 0.9F);
                return;
            }
            Met met = rush(way, SPEED, 12);
            if (++ran < 3 || met == Met.NOTHING && ran < 34) return;
            Vec3 at = boss.position().add(way.scale(1.6));
            boss.dash(Vec3.ZERO);
            boss.say(SoundEvents.ANVIL_LAND, 4F, 0.9F);
            boss.say(Pack.sound("alexscaves:magnetron_attack", SoundEvents.IRON_GOLEM_REPAIR), 2F, 1.2F);
            boss.shake(false);
            boss.burst(new Mote(colour(), 2.4F, 16), at.add(0, 1, 0), 36, 0.6, 0.5);
            if (legs >= 2 + act()) {
                flips(boss.middle().subtract(boss.position()));
                boss.nextStage();
                return;
            }
            aims(Math.max(6, COIL - act()));
            flips(way);                                              // it does not turn round: it is the other way round
        }
    };

    /**
     * Folds up into a wheel and comes at you. It is quick, it is heavy, and it cannot take a corner. The wall is as blue as it is,
     * and throws it straight back: more or less at you.
     */
    private final LairMove<Ram> roll = new LairMove<>(this, "roll", 14, 150, 9, 8) {
        private Vec3 way = Vec3.ZERO;
        private double fast;
        private int off, thrown;

        @Override
        public void start() {
            super.start();
            fast = Math.max(0.1, boss.getDeltaMovement().horizontalDistance());
            thrown = 0;
            off = 0;
        }

        private void strip() {
            Vec3 from = boss.position(), end = boss.middle().add(LodeYard.line(from.subtract(boss.middle()), way));
            lane(from.add(way.scale(1.2)), from.add(way.scale(Math.min(11, end.subtract(from).horizontalDistance()))), 2.1, 7, Math.max(0.5, fast));
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 14);
            if (t == 1) boss.say(Pack.sound("alexscaves:magnetron_unassemble", SoundEvents.CHAIN_BREAK), 3F, 1F);
            way = boss.forward();
            if (t == 7) strip();
        }

        @Override
        public void active(int t) {
            Vec3 to = (thrown % 2 == 0 ? prey() : ahead(10)).subtract(boss.position()).multiply(1, 0, 1);
            double turn = Mth.wrapDegrees(Gait.yawOf(to) - Gait.yawOf(way)), most = 1.2 + 0.25 * act();
            if (Math.abs(turn) < 50) way = Gait.forward(Gait.yawOf(way) + Mth.clamp(turn, -most, most));       // once past you it goes on to the wall
            fast = Math.min(0.95 + 0.07 * act(), fast + 0.06);
            if (t % 9 == 0) boss.say(SoundEvents.GRINDSTONE_USE, 2.5F, 0.6F + (float) fast * 0.5F);
            if (t % 2 == 0) boss.burst(boss.soil(), boss.position(), 8, 0.4, 0.15);
            if (rush(way, fast, 10) != Met.WALL || t < off) return;
            Vec3 n = LodeYard.off(boss.position().subtract(boss.middle())), back = way.subtract(n.scale(2 * way.dot(n))).multiply(1, 0, 1).normalize();
            way = back.lerp(to.normalize(), to.normalize().dot(n) > 0 ? 0.5 : 0).normalize();
            off = t + 5;
            thrown++;
            boss.face((float) Gait.yawOf(way));
            boss.dash(way.scale(fast));
            boss.say(SoundEvents.ANVIL_LAND, 3F, 1.2F);
            boss.say(SoundEvents.TRIDENT_RIPTIDE_1, 2F, 1.6F);
            boss.burst(new Mote(colour(), 2.4F, 14), boss.position().add(0, 1, 0), 24, 0.5, 0.4);
            if (thrown > 4 + act()) boss.nextStage();
            else strip();
        }
    };

    /** All of it one hammer, that stands up on end and comes down along the strip. Three times; the floor feels every one. */
    private final LairMove<Ram> hammer = new LairMove<>(this, "hammer", 12, RamBody.BLOW * 3, 8, 6) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 10);
            if (t == 1) boss.say(Pack.sound("alexscaves:magnetron_unassemble", SoundEvents.CHAIN_BREAK), 3F, 0.6F);
        }

        @Override
        public void active(int t) {
            int q = t % RamBody.BLOW;
            Vec3 to = ahead(q < 9 ? 12 : 0);
            if (q < 9) {
                boss.turnTo(to, 16);
                double off = to.subtract(boss.position()).horizontalDistance() - RamBody.HAFT;
                if (Math.abs(off) > 0.8) boss.dash(to.subtract(boss.position()).multiply(1, 0, 1).normalize().scale(Mth.clamp(off * 0.16, -0.4, 0.75)));      // it wants you under the head of it
            } else boss.dash(Vec3.ZERO);
            Vec3 way = boss.forward(), from = boss.position(), head = from.add(way.scale(RamBody.HAFT));
            if (q == 9) Field.lane(boss, boss.floor(from.add(way)), boss.floor(from.add(way)).add(way.scale(RamBody.HAFT + 0.2)), 2.5, RamBody.FALLS - 9, 99).breaks();
            if (q == RamBody.FALLS - 4) boss.say(SoundEvents.TRIDENT_THROW, 4F, 0.4F);
            if (q != RamBody.FALLS) return;
            boss.say(SoundEvents.ANVIL_LAND, 5F, 0.4F);
            boss.shake(true);
            boss.burst(boss.soil(), head, 40, 1, 0.25);
            boss.burst(new Mote(colour(), 2.6F, 16), head.add(0, 0.4, 0), 34, 0.8, 0.45);
            Vec3 l = new Vec3(way.z, 0, -way.x);
            for (LivingEntity e : boss.challengers()) if (Math.abs(e.getY() - boss.getY()) < 2.5 && off(from.add(way), head.add(way.scale(1.2)), e.position()) < 1.5) {
                double d = e.position().subtract(from).dot(l);
                smashes(e, 12, l.scale(d >= 0 ? 1.9 : -1.9).add(way.scale(0.7)).add(0, 0.66, 0));
            }
            Field.ripple(boss, boss.floor(head), 8 + act(), 18, colour(), 5);
        }
    };

    /**
     * Comes apart, goes up over the spire and hangs there, a thundercloud of iron with a great blue light in the middle of it: one bolt after
     * another, and whole rows of them. Then it comes down. An arrow into the light, whenever, and that is the end of it.
     */
    private final LairMove<Ram> storm = new LairMove<>(this, "storm", BREWS, 176, 9, 8) {
        private static final int THUNDERS = 128, FLIES = 18, LOCKS = 18, FALLS = THUNDERS + FLIES + LOCKS;
        private Vec3 from = Vec3.ZERO, at = Vec3.ZERO;

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 5);
            from = boss.position();
            if (t < 12 && bothered()) {                            // they have come up on it, or at it, in the meantime: it throws them off instead
                boss.startMove(repel);
                return;
            }
            Orb o = boss.brews(0);
            if (t == 2) boss.say(SoundEvents.BEACON_ACTIVATE, 5F, 1.6F);
            if (o == null) return;
            if (t % 6 == 0) boss.say(SoundEvents.BEACON_POWER_SELECT, 2.5F, 0.6F + t * 0.02F);
            if (boss.level() instanceof net.minecraft.server.level.ServerLevel l) for (int i = 0; i < 4; i++) {
                Vec3 d = new Vec3(boss.random.nextGaussian(), boss.random.nextGaussian(), boss.random.nextGaussian()).normalize().scale(3.4);
                l.sendParticles(new Mote(i % 2 == 0 ? colour() : 0xFFFFFF, 2.2F, 10, Mote.BOLT), o.at().x + d.x, o.at().y + d.y, o.at().z + d.z, 0, -d.x, -d.y, -d.z, 0.1);
            }
            struck();
        }

        private boolean struck() {
            Orb o = boss.brews(0);
            net.minecraft.world.entity.projectile.Projectile by = o == null ? null : boss.pops(o.at(), o.size() + 0.4);
            if (by == null) return false;
            bursts(o.at(), by.getOwner() instanceof LivingEntity e ? e : null);
            return true;
        }

        @Override
        public void active(int t) {
            boss.held = true;
            boss.setNoGravity(true);
            boss.setDeltaMovement(Vec3.ZERO);
            if (t < FALLS && struck()) return;
            if (t % 3 == 0) boss.burst(new Mote(i(t), 2.4F, 9, Mote.BOLT), boss.position().add(0, 1.3 * RamBody.SIZE, 0), 5, 1.3, 0.2);
            Vec3 over = LodeYard.top(boss.middle()).add(0, 2.6, 0), p;
            if (t < THUNDERS) {
                p = from.lerp(over, Gait.ease(Math.min(1, t / 24.0))).add(0, 0.25 * Math.sin(t * 0.12), 0);
                int each = 15 - 2 * act();
                if (t > 22 && t % 46 == 30) {                        // a row of them, out from the middle and through you
                    Vec3 way = prey().subtract(boss.middle()).multiply(1, 0, 1).normalize(), foot = boss.middle().add(way.scale(3.6));
                    lane(foot, boss.middle().add(way.scale(ARENA - 1)), 2.6, 18, 0.9);
                    row = way;
                    rows = t + 18;
                } else if (t > 22 && t % each == 0) bolt(boss.floor(t / each % 2 == 0 ? prey() : ahead(16)));
                if (t >= rows && t < rows + 20 && t % 3 == 0) flash(boss.floor(boss.middle().add(row.scale(4 + (t - rows) * 0.9))), 1.5);
                if (t % 12 == 0) boss.say(SoundEvents.BEACON_AMBIENT, 4F, 1.7F);
            } else if (t < THUNDERS + FLIES) {
                if (t == THUNDERS) {
                    at = LodeYard.beside(boss.middle(), boss.inside(ahead(20), 1.5));
                    warn(at, 3.2, FLIES + LOCKS + 3);
                    boss.say(SoundEvents.BEACON_POWER_SELECT, 5F, 0.7F);
                }
                p = over.lerp(boss.floor(at).add(0, 7.5, 0), Gait.ease((t - THUNDERS) / (double) FLIES));
            } else p = boss.floor(at).add(0, t < FALLS ? 7.5 + Math.min(1, (t - THUNDERS - FLIES) / 10.0) : Math.max(0, 8.5 * (1 - (t - FALLS + 1) / 4.0)), 0);
            boss.setPos(p.x, p.y, p.z);
            if (t != FALLS + 3) return;
            boss.lands();
            boss.say(SoundEvents.ANVIL_LAND, 5F, 0.4F);
            boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.7F);
            boss.shake(true);
            boss.burst(new Mote(colour(), 2.6F, 18), at.add(0, 0.4, 0), 60, 1.2, 0.5);
            hits(near(boss.position().add(0, 1, 0), 3.4, -1), 13, 2.2, 0.7);
            Field.ripple(boss, boss.floor(at), 13 + 2 * act(), 26, colour(), 6);
            boss.nextStage();
        }

        private int i(int t) {
            return t % 2 == 0 ? 0xFFFFFF : colour();
        }

        private Vec3 row = Vec3.ZERO;
        private int rows = 9999;

        @Override
        public void start() {
            super.start();
            rows = 9999;
        }

        @Override
        public void stop() {
            boss.lands();
        }
    };

    /** Somebody has shot what it was charging: it goes off over its back, and flat on the floor it lies. */
    private void bursts(Vec3 at, @Nullable LivingEntity by) {
        burst(new Mote(BLUE, 5F, 16), at, 40, 0.7, 0.6);
        burst(new Mote(0xFFFFFF, 3F, 14, Mote.BOLT), at, 40, 0.7, 0.7);
        burst(ParticleTypes.EXPLOSION, at, 4, 0.8, 0);
        say(SoundEvents.GENERIC_EXPLODE, 4F, 1F);
        say(SoundEvents.GOAT_SCREAMING_AMBIENT, 4F, 0.7F);
        shake(true);
        take(getMaxHealth() * 0.05F, by);
        if (!dying() && !isRemoved()) startMove(dazed);
    }

    /** A spark from it to the floor. */
    private void bolt(Vec3 to) {
        Field.warn(this, to, 1.5, 17).ends(() -> flash(to, 1.8));
    }

    private void flash(Vec3 to, double wide) {
            Vec3 a = position().add(0, 1.3 * RamBody.SIZE, 0), d = to.subtract(a);
            for (int i = 0; i <= 26; i++) burst(new Mote(i % 3 == 0 ? 0xFFFFFF : colour(), 1.8F, 6), a.add(d.scale(i / 26.0)).add((random.nextDouble() - 0.5) * 0.5, 0, (random.nextDouble() - 0.5) * 0.5), 1, 0.02, 0);
            level().playSound(null, to.x, to.y, to.z, Pack.sound("alexscaves:tesla_fire", SoundEvents.TRIDENT_THUNDER), getSoundSource(), 1F, 1.5F);
            for (LivingEntity e : challengers()) if (e.position().subtract(to).horizontalDistance() < wide && Math.abs(e.getY() - to.y) < 3.5) strike(e, 6, new Vec3(0, 0.35, 0));
    }

    /** Four feet down, and everything that is not is on its way to it. Then the other pole. */
    private final LairMove<Ram> pull = new LairMove<>(this, "pull", 14, 40, 10, 8) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 8);
            if (t == 2) boss.say(SoundEvents.LODESTONE_COMPASS_LOCK, 5F, 0.5F);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 5);
            if (t % 3 == 0) for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.05, from = 13 - t % 12;
                Vec3 at = boss.position().add(Math.cos(a) * from, 0.3, Math.sin(a) * from);
                if (boss.level() instanceof net.minecraft.server.level.ServerLevel l) l.sendParticles(new Mote(colour(), 2F, 8), at.x, at.y, at.z, 0, -Math.cos(a) * 0.6, 0.02, -Math.sin(a) * 0.6, 1);
            }
            if (t % 8 == 0) boss.say(SoundEvents.BEACON_AMBIENT, 4F, 1.4F + t * 0.01F);
            if (t == 24) warn(boss.position(), 5, 15);
            if (t != 39) return;
            boss.say(SoundEvents.WARDEN_SONIC_BOOM, 3F, 1.2F);
            boss.shake(true);
            boss.darts(new Hue(colour()), chest(), 50, 1.3, 0.2);
            hits(near(boss.position().add(0, 1, 0), 5.2, -1), 8, 2.6, 0.7);
        }
    };

    /** Like poles, for a moment. It hurts nobody; it is just not possible to stand there. */
    private final LairMove<Ram> repel = new LairMove<>(this, "repel", 6, 6, 6, 2) {
        @Override
        public void active(int t) {
            if (t != 0) return;
            boss.say(SoundEvents.LODESTONE_COMPASS_LOCK, 5F, 1.4F);
            boss.say(SoundEvents.TRIDENT_RIPTIDE_1, 3F, 1.3F);
            for (int i = 0; i < 3; i++) boss.darts(new Mote(colour(), 2.2F, 9), boss.position().add(0, 0.5 + i * 0.7, 0), 24, 0.9, 0.02);
            shove(7, -1, 0.42);
        }
    };

    /** For the line: how far round the first of them is, how high each of them is going, and when they think again. */
    private double spins;
    private boolean lows = true, lowsO = true;

    /**
     * Up onto the wall with them, one opposite the other, and round it at a run, a line of sparks between them. Now one of them is down by the
     * floor and now up under the roof, and so the line leans: low enough to jump on one side, high enough to walk under on the other.
     * Look which of them is coming, and stand accordingly.
     */
    private final LairMove<Ram> arc = new LairMove<>(this, "arc", 60, 168, 8, 8) {
        private static final double LOW = 0.6, HIGH = 5.6;
        private static final int STAYS = 26;
        private int way;
        private Vec3 from = Vec3.ZERO;
        private double high;

        @Override
        public void start() {
            super.start();
            high = 0;
            way = 2;
            lows = lowsO = true;
            Ram t = twin();
            if (t != null && !t.doing("arc") && !t.open()) {
                t.side(boss.side());
                t.startMove(t.arc);
            }
        }

        private void rounds(double speed) {
            Vec3 out = boss.position().subtract(boss.middle()).multiply(1, 0, 1);
            double a = Math.atan2(out.z, out.x) + boss.side() * 0.42;
            boss.run(boss.middle().add(Math.cos(a) * 13.5, 0, Math.sin(a) * 13.5), speed, 12);
            boss.lookAt = boss.middle();
        }

        /** How far it is from being opposite the other one. */
        private double across() {
            Ram o = twin();
            if (o == null) return 0;
            Vec3 a = boss.position().subtract(boss.middle()), b = o.position().subtract(boss.middle());
            return Mth.wrapDegrees(Math.toDegrees(Math.atan2(b.z, b.x) - Math.atan2(a.z, a.x)) - 180);
        }

        @Override
        public void windup(int t) {
            Ram o = twin();
            if (o == null || !o.doing("arc") && t > 2) {
                boss.endMove();
                return;
            }
            double off = across();
            rounds(second() ? 0.5 : 0.5 + Mth.clamp(off * boss.side() * 0.01, -0.3, 0.3));
            if (!second() && t > 20 && Math.abs(off) < 16) {
                boss.nextStage();
                if (o.stage() == BossMove.Stage.WINDUP) o.nextStage();
            }
        }

        @Override
        public void active(int t) {
            Ram o = twin();
            if (o == null || !o.doing("arc")) {
                boss.endMove();
                return;
            }
            if (t == 0) {
                from = boss.position();
                Vec3 d = from.subtract(boss.middle());
                if (!second()) spins = Math.atan2(d.z, d.x);
                boss.say(SoundEvents.GOAT_LONG_JUMP, 4F, 0.7F);
            }
            if (!second()) {
                spins += boss.side() * Math.min(1, (t + 4) / 24.0) * (0.044 + 0.005 * act());
                if (t % STAYS == 14) {                             // one up and one down, the other way about, or both of them down: never the same again
                    int now = (way + 1 + boss.random.nextInt(2)) % 3;
                    way = now;
                    lows = now != 1;
                    lowsO = now != 0;
                    boss.say(SoundEvents.LODESTONE_COMPASS_LOCK, 3F, lows ? 0.7F : 1.3F);
                }
            }
            Ram first = second() ? o : boss;
            double a = first.spins + (second() ? Math.PI : 0), goal = t < 14 ? LOW : (second() ? first.lowsO : first.lows) ? LOW : HIGH;
            high += Mth.clamp(goal - high, -0.55, 0.55);
            boss.held = true;
            boss.setNoGravity(true);
            boss.setDeltaMovement(Vec3.ZERO);
            Vec3 wall = boss.middle().add(Math.cos(a) * (LodeYard.WALL + 0.25), high, Math.sin(a) * (LodeYard.WALL + 0.25)), p = from.lerp(wall, Gait.ease(Math.min(1, (t + 1) / 9.0)));
            boss.setPos(p.x, p.y, p.z);
            boss.face((float) Gait.yawOf(new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(boss.side())));
            boss.lookAt = null;
            if (t % 4 == 0) boss.burst(ParticleTypes.ELECTRIC_SPARK, boss.position(), 4, 0.4, 0.1);
            if (second()) return;
            if (t == 6) {
                boss.say(SoundEvents.BEACON_ACTIVATE, 5F, 1.4F);
                double on = spins;                                  // where the two of them will be when it burns
                for (int k = t + 1; k <= t + 25; k++) on += boss.side() * Math.min(1, (k + 4) / 24.0) * (0.044 + 0.005 * act());
                Vec3 across = new Vec3(Math.cos(on), 0, Math.sin(on)).scale(LodeYard.WALL);
                lane(boss.middle().add(across), boss.middle().subtract(across), 1.6, 24, 9);
                IGoByJake.quicreate.boss.entity.Ray.cast(boss, () -> !boss.doing("arc") || !o.doing("arc") || boss.stage() != BossMove.Stage.ACTIVE ? null : new Vec3[]{boss.heart(), o.heart()}, 0.6, 24, 170, RED, 6).and(BLUE).through();
            }
            if (t % 12 == 0 && t > 20) boss.say(Pack.sound("alexscaves:tesla_fire", SoundEvents.TRIDENT_HIT), 1.4F, 1.3F);
        }

        @Override
        public void stop() {
            boss.lands();
            Vec3 d = boss.position().subtract(boss.middle()).multiply(1, 0, 1);
            if (d.length() < LodeYard.WALL - 2.4) return;
            Vec3 in = boss.middle().add(d.normalize().scale(LodeYard.WALL - 2.4));
            boss.setPos(in.x, Math.max(boss.getY(), boss.ground(in.x, in.z, boss.middle().y)), in.z);
        }
    };

    /** Its core, on the wall. */
    public Vec3 heart() {
        Vec3 in = middle().subtract(position()).multiply(1, 0, 1);
        return position().add(in.lengthSqr() < 1 ? Vec3.ZERO : in.normalize().scale(1.1));
    }

    /** Both at once from two sides, at whatever is in the middle. If that is nothing any more, so much the worse for them. */
    private final LairMove<Ram> pincer = new LairMove<>(this, "pincer", 48, 46, 10, 8) {
        private Vec3 way = Vec3.ZERO;

        @Override
        public void start() {
            super.start();
            Ram t = twin();
            if (t != null && !t.doing("pincer") && !t.open()) t.startMove(t.pincer);
        }

        @Override
        public void windup(int t) {
            Ram o = twin();
            Vec3 p = prey();
            if (t < 30 && o != null) {                              // to its own side of you
                Vec3 d = boss.position().subtract(o.position()).multiply(1, 0, 1).normalize();
                boss.run(boss.inside(p.add(d.scale(10)), 1), 0.55, 9);
                boss.lookAt = p;
            } else boss.turnTo(boss.position().add(way.lengthSqr() < 0.1 ? boss.forward() : way.scale(5)), 13);
            if (t != 30) return;
            boss.say(SoundEvents.GOAT_PREPARE_RAM, 5F, second() ? 0.8F : 0.5F);
            way = p.subtract(boss.position()).multiply(1, 0, 1).normalize();
            lane(boss.position().add(way.scale(1.5)), p.add(way.scale(3)), 2.6, 16, 1.2);
        }

        @Override
        public void active(int t) {
            Ram o = twin();
            if (o != null && o.doing("pincer") && t >= 5) {         // and here they begin to feel each other
                Vec3 to = o.position().subtract(boss.position()).multiply(1, 0, 1);
                if (to.length() < 9 && to.normalize().dot(way) > 0.4) way = way.lerp(to.normalize(), 0.25).normalize();
            }
            Met met = rush(way, 1.2, 12);
            if (t > 4 && met != Met.NOTHING) {                       // nobody there, neither you nor the other one: on with it
                flips(prey().subtract(boss.position()));
                boss.nextStage();
            }
        }
    };

    private final LairMove<Ram> butt = new LairMove<>(this, "butt", 14, 9, 9, 8) {
        private Vec3 at = Vec3.ZERO;

        @Override
        public void windup(int t) {
            if (t < 6) {
                boss.turnTo(prey(), 9);
                if (far() > 4) boss.run(prey(), 0.3, 9);
            }
            if (t != 6) return;
            at = boss.position().add(boss.forward().scale(2.7));
            warn(at, 1.8, 11);
        }

        @Override
        public void active(int t) {
            if (t != 3) return;
            boss.say(SoundEvents.GOAT_RAM_IMPACT, 4F, 0.5F);
            hits(near(at.add(0, 1, 0), 2.0, -1), 10, 2.2, 0.6);
            boss.burst(boss.soil(), at, 30, 0.7, 0.2);
        }
    }.suits(0, 5, 0, 70);

    /** Ferrox: up, and down with all four where the cross is, and the floor jumps. So should you. */
    private final LairMove<Ram> stomp = new LairMove<>(this, "hop", 22, 14, 16, 16) {
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

        @Override
        public void windup(int t) {
            if (t < 6) boss.turnTo(prey(), 10);
            if (t != 6) return;
            from = boss.position();
            to = LodeYard.beside(boss.middle(), boss.inside(prey(), 1.5));
            warn(to, 2.7, 30);
            boss.say(SoundEvents.GOAT_LONG_JUMP, 4F, 0.5F);
        }

        @Override
        public void active(int t) {
            if (t == 0) from = boss.position();
            boss.arc(from, to, (t + 1) / 14.0, 3.4);
        }

        @Override
        public void recover(int t) {
            boss.lands();
            if (t != 0) return;
            boss.say(SoundEvents.ANVIL_LAND, 4F, 0.5F);
            boss.shake(false);
            hits(near(boss.position().add(0, 1, 0), 2.9, -1), 10, 2, 0.66);
            Field.ripple(boss, boss.floor(boss.position()), 11 + 2 * act(), 24, colour(), 5);
        }

        @Override
        public void stop() {
            boss.lands();
        }
    };

    /**
     * Onto the top of the red spire. There it is red on red: a blow of it throws everyone out to the wall, whatever they do. Then it
     * takes aim, and comes down head first, faster than anything else here. If all it finds is the wall, that is blue, and holds it.
     */
    private final LairMove<Ram> perch = new LairMove<>(this, "perch", 8, LEAP + THROWS + AIMS + 24, 10, 10) {
        private Vec3 from = Vec3.ZERO, way = Vec3.ZERO;
        private double gone;
        private int stops;

        @Override
        public void windup(int t) {
            boss.turnTo(boss.middle(), 12);
            if (boss.position().subtract(boss.middle()).horizontalDistance() < 5) boss.back(boss.middle(), 0.3, 12);      // makes itself room for the leap
        }

        @Override
        public void active(int t) {
            Vec3 top = LodeYard.top(boss.middle());
            if (t < LOOKS) {
                boss.turnTo(top, 14);
                from = boss.position();
                stops = 0;
                gone = 0;
                return;
            }
            boss.held = true;
            boss.setNoGravity(true);
            boss.setDeltaMovement(Vec3.ZERO);
            if (t < LEAP) {
                if (t == LOOKS) boss.say(SoundEvents.GOAT_LONG_JUMP, 4F, 0.7F);
                double p = (t - LOOKS + 1) / (double) (LEAP - LOOKS);
                boss.setPos(from.x + (top.x - from.x) * p, Mth.lerp(p, from.y, top.y) + 9 * p * (1 - p), from.z + (top.z - from.z) * p);
                if (t == LEAP - 1) {
                    boss.say(SoundEvents.CHAIN_FALL, 4F, 0.8F);
                    boss.burst(new Mote(RED, 2F, 12), top, 30, 0.8, 0.2);
                }
                return;
            }
            int q = t - LEAP;
            if (q < THROWS + AIMS) boss.setPos(top.x, top.y, top.z);
            if (q < THROWS) {
                boss.turnTo(prey(), 9);
                if (q == 1) boss.say(SoundEvents.LODESTONE_COMPASS_LOCK, 5F, 0.6F);
                if (q < 14 && q % 2 == 0) for (int i = 0; i < 16; i++) {                  // it draws in
                    Vec3 d = Gait.forward(i * 22.5 + q * 6);
                    if (boss.level() instanceof net.minecraft.server.level.ServerLevel l) {
                        Vec3 at = boss.middle().add(d.scale(11 - q * 0.6)).add(0, 0.4 + q * 0.25, 0);
                        l.sendParticles(new Mote(RED, 2F, 8), at.x, at.y, at.z, 0, -d.x * 0.7, 0.15, -d.z * 0.7, 1);
                    }
                }
                if (q == 14) {
                    boss.say(SoundEvents.WARDEN_SONIC_BOOM, 3F, 1.4F);
                    boss.shake(true);
                    for (int i = 0; i < 3; i++) boss.darts(new Mote(RED, 2.4F, 12), boss.middle().add(0, 0.5 + i, 0), 34, 1.5, 0.03);
                    for (LivingEntity e : boss.challengers()) {
                        Vec3 d = e.position().subtract(boss.middle()).multiply(1, 0, 1);
                        boss.sends(e, boss.middle().add((d.length() < 0.3 ? boss.forward() : d.normalize()).scale(LodeYard.WALL - 4)), 0.62);
                    }
                }
                return;
            }
            q -= THROWS;
            if (q < AIMS) {
                if (q < AIMS - LOCKED) {
                    boss.turnTo(prey(), 14);
                    way = ahead(8).subtract(boss.middle()).multiply(1, 0, 1).normalize();
                }
                boss.turnTo(boss.position().add(way.scale(6)), 14);
                if (q == 2) boss.say(SoundEvents.GOAT_PREPARE_RAM, 5F, 0.5F);
                if (q == AIMS - LOCKED) lane(boss.middle().add(way.scale(3)), boss.middle().add(way.scale(LodeYard.WALL - 1)), 2.4, LOCKED, 2.6);
                if (q % 3 == 0) boss.burst(new Mote(RED, 2.4F, 10), boss.body.now.head, 6, 0.4, 0.1);
                return;
            }
            if (q == AIMS) {
                boss.say(SoundEvents.TRIDENT_RIPTIDE_3, 5F, 0.7F);
                boss.say(SoundEvents.GOAT_SCREAMING_AMBIENT, 4F, 0.6F);
            }
            Vec3 a = boss.middle().add(way.scale(gone));
            gone += stops > 0 ? 2.6 / (1 + stops) : 2.6;
            Vec3 b = boss.middle().add(way.scale(Math.min(gone, LodeYard.WALL - 2.2)));
            double down = Mth.clamp(1 - gone / 8, 0, 1);
            boss.setPos(b.x, boss.ground(b.x, b.z, boss.middle().y) + LodeYard.TALL * down, b.z);
            boss.face((float) Gait.yawOf(way));
            boss.burst(new Mote(RED, 2.4F, 12), boss.position().add(0, 1, 0), 8, 0.5, 0.05);
            if (stops == 0) for (LivingEntity e : boss.challengers()) if (Math.abs(e.getY() - boss.getY()) < 3 && off(a, b.add(way.scale(1.5)), e.position()) < 1.5 && strike(e, 15, way.scale(2).add(0, 0.7, 0))) {
                boss.say(SoundEvents.GOAT_RAM_IMPACT, 5F, 0.4F);
                stops = 1;
            }
            if (stops > 0 && ++stops > 5) {
                boss.lands();
                boss.nextStage();
            } else if (gone >= LodeYard.WALL - 2.2) {
                boss.lands();
                boss.say(SoundEvents.ANVIL_LAND, 5F, 0.4F);
                boss.say(SoundEvents.LODESTONE_COMPASS_LOCK, 5F, 0.8F);
                boss.shake(true);
                Vec3 at = boss.position().add(way.scale(1.6)).add(0, 1.2, 0);
                boss.burst(new Mote(RED, 2.4F, 14), at, 40, 0.6, 0.5);
                boss.burst(new Mote(BLUE, 2.4F, 14), at, 40, 0.6, 0.5);
                boss.startMove(dazed);
            }
        }

        @Override
        public void stop() {
            boss.lands();
        }
    };

    /** Red iron on blue: it takes it a while to get itself off again. */
    private final LairMove<Ram> dazed = new LairMove<>(this, "dazed", 5, STUN, 9, 8) {
        @Override
        public void active(int t) {
            if (t % 24 == 8) boss.say(SoundEvents.GOAT_HURT, 3F, 0.4F);
            if (t % 5 == 0) boss.burst(ParticleTypes.ELECTRIC_SPARK, boss.body.now.head, 4, 0.5, 0.1);
            if (boss.comesRound()) boss.nextStage();
        }
    };

    /** Tears blocks out of the floor, has them go round over its head, and sends them one after the other: at you, and at where you are going. */
    private final LairMove<Ram> volley = new LairMove<>(this, "volley", 16, 76, 8, 8) {
        private final java.util.List<Shot> blocks = new java.util.ArrayList<>();

        @Override
        public void start() {
            super.start();
            blocks.clear();
        }

        private Vec3 place(int i, int t) {
            double a = i * Math.PI * 2 / 6 + t * 0.11;
            return boss.position().add(Math.cos(a) * 2.5, 1.2 + Math.min(1, t / 14.0) * 2.4 + 0.2 * Math.sin(t * 0.2 + i), Math.sin(a) * 2.5);
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 7);
            if (t == 4) boss.say(Pack.sound("alexscaves:teletor_teleport", SoundEvents.CHAIN_BREAK), 3F, 0.8F);
            if (t > 6) boss.burst(boss.soil(), boss.position(), 10, 1.6, 0.3);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 6);
            if (t == 0) for (int i = 0; i < 6; i++) blocks.add(Shot.fire(boss, Shot.Kind.CLOD, place(i, 0), Vec3.ZERO, 7).big(0.8F).waits(400).lives(500));
            for (int i = 0; i < blocks.size(); i++) {
                Shot s = blocks.get(i);
                if (s == null || s.isRemoved()) continue;
                if (t == 22 + i * 8) {
                    Vec3 from = s.position(), to = (i % 2 == 0 ? prey() : ahead(from.distanceTo(prey()) / 1.3)).add(0, 0.8, 0), d = to.subtract(from);
                    s.discard();
                    blocks.set(i, null);
                    Shot.fire(boss, Shot.Kind.CLOD, from, d.normalize().scale(1.3).add(0, 0.05 * d.length() / 1.3 / 2, 0), 7).big(0.8F).lands((shot, on) -> boss.burst(new Mote(colour(), 2.2F, 10), shot.position(), 16, 0.4, 0.3));
                    boss.say(SoundEvents.TRIDENT_THROW, 3F, 0.7F);
                    continue;
                }
                Vec3 at = place(i, t);
                s.setPos(at.x, at.y, at.z);
                if ((t + i) % 3 == 0) boss.burst(new Mote(colour(), 1.6F, 6), at.add(0, 0.4, 0), 1, 0.2, 0);
            }
        }

        @Override
        public void stop() {
            blocks.forEach(s -> {
                if (s != null) s.discard();
            });
            blocks.clear();
        }
    };

    /** How far from the middle of the two of them each one stands, and how far it is to a nose. */
    private static final double HALF = 0.95, NOSE = HALF + 1.7;
    private static final int VIOLET = 0xC86AFF;
    /** What it has had to take since it got stuck. */
    private float strain;

    /**
     * Tail to tail they go together into one ram with a head at either end. It never turns round: whichever end is nearer goes first,
     * along the strip, from one side of the yard to the other. And it is still a magnet. The red head sticks to the blue wall, the blue
     * one to the red spire, and while it pulls to get loose it comes apart in the middle: a shot into the light there, or a few good
     * blows, and there are two of them again, on their backs. Head on to its own colour it is thrown straight back at you, with no more than
     * a blink in between, and faster every time.
     */
    private final LairMove<Ram> janus = new LairMove<>(this, "janus", 46, 640, 8, 8) {
        private static final int AIMS = 0, RUNS = 1, STUCK = 2, LOCKS = 13;
        /** How fast it runs, in blocks a tick, and how much faster after each time it has been thrown back; how long it takes to come round then. */
        private static final double FAST = 2.0, FASTER = 0.15;
        private static final int AGAIN = 5;
        /** It has just been thrown back; and how often in a row. */
        private boolean swift;
        private int thrown;
        private Vec3 mid = Vec3.ZERO, axis = new Vec3(0, 0, 1), way = Vec3.ZERO, slide = Vec3.ZERO, off = Vec3.ZERO;
        private int state, clock, waits, lead, legs, late;
        private double spin, speed;

        @Override
        public void start() {
            super.start();
            strain = 0;
            entityData.set(SEAM, false);
            Ram t = twin();
            if (!second() && t != null) t.startMove(t.janus);
        }

        @Override
        public void stop() {
            entityData.set(SEAM, false);
        }

        private Vec3 flat(Vec3 v, Vec3 or) {
            v = v.multiply(1, 0, 1);
            return v.lengthSqr() < 0.01 ? or : v.normalize();
        }

        @Override
        public void windup(int t) {
            Ram o = twin();
            if (o == null) {
                boss.endMove();
                return;
            }
            if (t == 2) boss.say(SoundEvents.GOAT_SCREAMING_AMBIENT, 4F, second() ? 0.8F : 0.5F);
            mid = LodeYard.beside(boss.middle(), boss.inside(boss.position().lerp(o.position(), 0.5), 4));
            axis = flat(prey().subtract(mid), new Vec3(0, 0, 1));
            Vec3 out = axis.scale(second() ? -1 : 1), to = mid.add(out.scale(HALF + 0.5));
            double left = to.subtract(boss.position()).horizontalDistance();
            if (left > 1.2) boss.run(to, 0.6, 12);
            else boss.turnTo(boss.position().add(out.scale(6)), 16);
            if (t % 3 == 0) boss.burst(new Mote(colour(), 2F, 10, Mote.BOLT), chest().lerp(o.chest(), boss.random.nextDouble()), 2, 0.2, 0.05);
            if (!second() && t > 20 && left < 1.3 && o.position().subtract(boss.position()).horizontalDistance() < 5) {
                boss.nextStage();
                o.nextStage();
            }
        }

        private void aims(int ticks) {
            state = AIMS;
            clock = late = 0;
            waits = ticks;
            spin = 0;
            swift = false;
        }

        /** How long before it is off it knows where to. */
        private int locks() {
            return swift ? 2 : LOCKS;
        }

        private double fast() {
            return FAST + FASTER * Math.min(3, thrown);
        }

        @Override
        public void active(int t) {
            Ram o = twin();
            if (o == null || !o.doing("janus")) {
                boss.endMove();
                return;
            }
            if (second()) return;                                    // the first moves them both
            if (t == 0) {
                mid = LodeYard.beside(boss.middle(), boss.position().lerp(o.position(), 0.5));
                axis = flat(boss.position().subtract(o.position()), axis);
                off = slide = Vec3.ZERO;
                lead = 1;
                legs = thrown = 0;
                aims(LOCKS + 14);
                boss.say(Pack.sound("alexscaves:magnetron_assemble", SoundEvents.CHAIN_PLACE), 4F, 0.7F);
                boss.burst(new Mote(VIOLET, 3F, 16), mid.add(0, 1.4, 0), 40, 0.8, 0.4);
                boss.shake(false);
            }
            switch (state) {
                case AIMS -> aiming();
                case RUNS -> running();
                default -> straining();
            }
            if (!boss.doing("janus") || !o.doing("janus")) return;
            for (Ram r : List.of(boss, o)) {
                Vec3 out = axis.scale(r == boss ? 1 : -1), at = mid.add(out.scale(HALF));
                if (t < 9) at = r.position().lerp(at, 0.25 + t * 0.08);
                r.held = true;
                r.setDeltaMovement(Vec3.ZERO);
                r.setPos(at.x, r.ground(at.x, at.z, boss.middle().y), at.z);
                r.setYRot((float) Gait.yawOf(out));
                r.yBodyRot = r.yHeadRot = r.getYRot();
            }
        }

        /** Swings about the end it is standing at, slowly, then faster, and settles; and the strip is where it really looks. */
        private void aiming() {
            Vec3 dir = axis.scale(lead);
            int locks = locks();
            if (clock < waits - locks) {
                Vec3 p = legs % 2 == 0 ? prey() : boss.ahead(locks + prey().subtract(mid).horizontalDistance() / fast());
                way = flat(p.subtract(mid), dir);
                if (off.lengthSqr() > 0 && way.dot(off) < 0.25) way = flat(way.add(off.scale(0.25 - way.dot(off) + 0.1)), off);      // not back into what it has just run into
                double gap = Math.toDegrees(Math.atan2(dir.z * way.x - dir.x * way.z, dir.dot(way)));
                if (swift) spin = gap / Math.max(1, waits - locks - clock);
                else spin += Mth.clamp(Mth.clamp(gap * 0.2, -9, 9) - spin, -1.5, 1.5);
                Vec3 end = mid.subtract(dir.scale(1.5));
                double a = Math.toRadians(spin);
                dir = new Vec3(dir.x * Math.cos(a) + dir.z * Math.sin(a), 0, dir.z * Math.cos(a) - dir.x * Math.sin(a)).normalize();
                axis = dir.scale(lead);
                mid = end.add(dir.scale(1.5)).add(slide);
                slide = slide.scale(0.78);
                if (!swift && clock == waits - locks - 1 && Math.abs(gap) > 5 && ++late < 24) return;
            } else if (clock == waits - locks) {
                way = dir;
                Vec3 from = mid.add(way.scale(1.2)), to = boss.middle().add(LodeYard.line(mid.subtract(boss.middle()), way));
                lane(from, to, 3, locks, fast());
                boss.say(SoundEvents.GOAT_PREPARE_RAM, 5F, lead > 0 ? 0.5F : 0.8F);
            } else mid = mid.subtract(way.scale(0.03));               // gathers itself
            if (++clock >= waits) {
                state = RUNS;
                clock = 0;
                speed = swift ? fast() : 0.8;
                boss.say(SoundEvents.GOAT_SCREAMING_LONG_JUMP, 4F, lead > 0 ? 0.6F : 0.9F);
            }
        }

        private void running() {
            clock++;
            speed = Math.min(fast(), speed + 0.5);
            mid = mid.add(way.scale(speed));
            Vec3 tail = mid.subtract(way.scale(NOSE)), nose = mid.add(way.scale(NOSE)), left = new Vec3(way.z, 0, -way.x);
            for (LivingEntity e : boss.challengers()) if (Math.abs(e.getY() - boss.getY()) < 2.6 && off(shown(e, tail, way.scale(speed)), shown(e, nose, way.scale(speed)), e.position()) < 1.4)
                if (strike(e, 12, way.scale(1.3).add(left.scale(e.position().subtract(mid).dot(left) >= 0 ? 1.7 : -1.7)).add(0, 0.66, 0))) boss.say(SoundEvents.GOAT_RAM_IMPACT, 4F, 0.5F);
            boss.burst(new Mote(RED, 2.2F, 13), mid.add(axis.scale(HALF)).add(0, 0.4, 0), 3, 0.4, 0.02);
            boss.burst(new Mote(BLUE, 2.2F, 13), mid.subtract(axis.scale(HALF)).add(0, 0.4, 0), 3, 0.4, 0.02);
            Vec3 ahead = mid.add(way.scale(NOSE - 0.2 + speed * 0.5)).subtract(boss.middle());
            int pole = LodeYard.pole(ahead);
            if (pole == 0 || way.dot(LodeYard.off(ahead)) >= 0) {
                if (clock > 60) parts();                        // nothing there, which cannot be
                return;
            }
            off = LodeYard.off(ahead).multiply(1, 0, 1).normalize();
            legs++;
            boss.shake(true);
            boss.say(SoundEvents.ANVIL_LAND, 5F, 0.5F);
            boss.burst(new Mote(lead > 0 ? RED : BLUE, 2.6F, 16), mid.add(way.scale(NOSE)).add(0, 1.2, 0), 34, 0.7, 0.4);
            if (pole != lead) {                                      // the other pole: that holds it
                state = STUCK;
                clock = 0;
                strain = 0;
                thrown = 0;
                entityData.set(SEAM, true);
                boss.say(Pack.sound("alexscaves:magnetron_attack", SoundEvents.CHAIN_FALL), 4F, 0.6F);
                return;
            }
            boss.say(SoundEvents.TRIDENT_RIPTIDE_2, 4F, 0.8F);        // its own: that throws it back
            boss.burst(ParticleTypes.ELECTRIC_SPARK, mid.add(way.scale(NOSE)).add(0, 1.2, 0), 24, 0.8, 0.6);
            if (legs >= 5 + act()) {
                parts();
                return;
            }
            slide = way.scale(-0.3);
            lead = -lead;
            aims(AGAIN);
            swift = true;
            thrown++;
        }

        /** Held by the nose. It pulls, and what holds the two of them together begins to give. */
        private void straining() {
            clock++;
            mid = mid.subtract(way.scale(0.09 * Math.sin(clock * 0.9)));
            if (clock % 9 == 0) boss.say(SoundEvents.CHAIN_FALL, 3F, 0.6F + clock * 0.01F);
            if (clock % 2 == 0) boss.burst(new Mote(clock % 4 == 0 ? VIOLET : 0xFFFFFF, 2F, 9, Mote.BOLT), mid.add(0, 1.3, 0), 2, 0.5, 0.15);
            Orb o = boss.brews(0);
            boolean shot = clock > 4 && o != null && boss.pops(o.at(), o.size() + 0.35) != null;
            if (shot || strain >= 14) {
                boss.burst(new Mote(VIOLET, 4.5F, 16), mid.add(0, 1.3, 0), 40, 0.7, 0.6);
                boss.burst(ParticleTypes.EXPLOSION, mid.add(0, 1.3, 0), 4, 0.8, 0);
                boss.say(SoundEvents.GENERIC_EXPLODE, 4F, 1F);
                Ram t = twin();
                if (t != null) clash(t);
                return;
            }
            if (clock < 46 - 4 * act()) return;
            entityData.set(SEAM, false);
            boss.say(SoundEvents.CHAIN_BREAK, 4F, 0.6F);
            if (legs >= 5 + act()) {
                parts();
                return;
            }
            slide = way.scale(-0.2);
            lead = -lead;
            aims(LOCKS + 12);
        }

        /** Two of them again, each off its own way. */
        private void parts() {
            boss.burst(new Mote(VIOLET, 3F, 14), mid.add(0, 1.3, 0), 30, 0.7, 0.4);
            boss.say(Pack.sound("alexscaves:magnetron_assemble", SoundEvents.CHAIN_PLACE), 3F, 1.3F);
            Ram t = twin();
            Vec3 side = new Vec3(axis.z, 0, -axis.x);
            boss.dash(side.scale(0.9));
            boss.endMove();
            if (t == null) return;
            t.dash(side.scale(-0.9));
            t.endMove();
        }
    };

    /** Horns locked, round and round each other, and across the floor after you. */
    private final LairMove<Ram> whirl = new LairMove<>(this, "whirl", 44, 128, 8, 8) {
        private Vec3 mid = Vec3.ZERO;
        private double turn, fast;

        @Override
        public void start() {
            super.start();
            Ram t = twin();
            if (!second() && t != null) t.startMove(t.whirl);
        }

        @Override
        public void windup(int t) {
            Ram o = twin();
            if (o == null) {
                boss.endMove();
                return;
            }
            if (t % 14 == 0 && !second()) Field.warn(boss, boss.floor(boss.position().lerp(o.position(), 0.5)), 3.7, 14);
            mid = boss.position().lerp(o.position(), 0.5);
            double left = boss.run(mid.add(boss.position().subtract(mid).multiply(1, 0, 1).normalize().scale(2.1)), 0.6, 11);
            boss.lookAt = mid;
            Vec3 d = boss.position().subtract(mid);
            turn = Math.atan2(d.z, d.x);
            fast = 0.05;
            if (!second() && left < 0.8 && o.position().distanceTo(boss.position()) < 6.6 && t > 12) {
                boss.nextStage();
                o.nextStage();
            }
        }

        @Override
        public void active(int t) {
            Ram o = twin();
            if (o == null || !o.doing("whirl")) {
                boss.endMove();
                return;
            }
            if (second()) return;                                    // the first moves them both
            fast = Math.min(0.34, fast + 0.007);
            turn += fast;
            mid = LodeYard.beside(boss.middle(), boss.inside(mid.add(prey().subtract(mid).multiply(1, 0, 1).normalize().scale(Math.min(0.3, t * 0.006))), 4));
            for (Ram r : List.of(boss, o)) {
                double a = turn + (r == boss ? 0 : Math.PI);
                Vec3 at = mid.add(Math.cos(a) * 2.2, 0, Math.sin(a) * 2.2);
                r.held = true;
                r.setPos(at.x, r.ground(at.x, at.z, boss.middle().y), at.z);
                r.setYRot((float) Gait.yawOf(mid.subtract(at)));
                r.yBodyRot = r.yHeadRot = r.getYRot();
                if (t % 3 == 0) for (LivingEntity e : at(at.add(0, 1, 0), 1.9)) if (r.strike(e, 8, new Vec3(-Math.sin(a) * 1.9, 0.66, Math.cos(a) * 1.9))) r.say(SoundEvents.GOAT_RAM_IMPACT, 3F, 0.7F);
                if (t % 4 == 0) r.burst(new Hue(r.colour()), at.add(0, 1, 0), 3, 0.5, 0.1);
            }
            if (t % 9 == 0) boss.say(SoundEvents.GRINDSTONE_USE, 3F, 0.6F + (float) fast);
            if (t == 127) {                                      // and lets go
                for (Ram r : List.of(boss, o)) r.dash(new Vec3(-Math.sin(turn), 0, Math.cos(turn)).scale(r == boss ? 1.2 : -1.2));
                Field.ripple(boss, boss.floor(mid), 15, 28, 0xC86AFF, 7);
                boss.shake(true);
                boss.endMove();
                o.endMove();
            }
        }
    };

    private final LairMove<Ram> clash = new LairMove<>(this, "clash", 7, STUN, 18, 14) {
        @Override
        public void active(int t) {
            if (t % 24 == 8) boss.say(SoundEvents.GOAT_HURT, 3F, 0.4F);
            Ram o = twin();
            if (boss.comesRound() || o != null && o.doing("clash") && boss.felt() + o.felt() > boss.getMaxHealth() * ENOUGH) {      // one life: enough is enough for both
                boss.nextStage();
                if (o != null && o.doing("clash") && o.stage() == BossMove.Stage.ACTIVE) o.nextStage();
            }
        }
    };

    private final LairMove<Ram> death = new LairMove<>(this, "death", 30, 66, 10, 0) {
        @Override
        public void start() {
            super.start();
            Ram t = twin();
            if (!second() && t != null) t.startMove(t.death);
            boss.side(second() ? -1 : 1);
        }

        @Override
        public void windup(int t) {
            if (t == 4) boss.say(SoundEvents.GOAT_SCREAMING_DEATH, 4F, second() ? 0.6F : 0.4F);
            if (t % 5 == 0) boss.burst(new Mote(colour(), 2.2F, 14), chest(), 8, 0.6, 0.2);
        }

        @Override
        public void active(int t) {
            if (t == 0) boss.say(SoundEvents.ANVIL_LAND, 4F, 0.4F);
        }

        @Override
        public void recover(int t) {
            if (t != 8 || second()) return;
            for (Ram r : twin() == null ? List.of(boss) : List.of(boss, twin())) r.darts(new Hue(r.colour()), r.chest(), 70, 1.4, 0.8);
            boss.say(SoundEvents.ANVIL_DESTROY, 5F, 0.4F);
            boss.end();
        }
    };

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FLIPS, 0);
        entityData.define(FACED, 0F);
        entityData.define(SEAM, false);
    }

    static Ram lay(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.core.BlockPos home) {
        return lay(Bosses.FERROX_AZUR.get(), level, home);
    }
}
