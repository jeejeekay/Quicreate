package IGoByJake.quicreate.boss.venus;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Bend;
import IGoByJake.quicreate.boss.body.Cling;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.body.Scurry;
import IGoByJake.quicreate.boss.core.Act;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.LairMove;
import IGoByJake.quicreate.boss.core.Paired;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.entity.Critter;
import IGoByJake.quicreate.boss.entity.Field;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Pack;
import IGoByJake.quicreate.boss.entity.Shot;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.List;


/**
 * The Toxolotl (its own name for itself is not known):
 * a salamander that has lived in the wrong pool, and goes where it likes: over the floor, up the wall, across the ceiling
 * and down again on top of you.
 * <p>
 * It is never up there for long. From two thirds of its health there are two of it, one low and one high, with one life
 * between them; from one third it sheds young ones that run at you and burst. The heaps of waste that lie about do the same, and
 * more so: whatever goes off beside it throws it on its back. A few live loose in the caves of Venus, half the size, and
 * stay on the floor.
 */
public class Toxolotl extends Paired {
    private static final EntityDataAccessor<Boolean> HALF = SynchedEntityData.defineId(Toxolotl.class, EntityDataSerializers.BOOLEAN);
    /** How it is laid against whatever it clings to, and whether that is anything but the floor. */
    private static final EntityDataAccessor<Quaternionf> HELD = SynchedEntityData.defineId(Toxolotl.class, EntityDataSerializers.QUATERNION);
    private static final EntityDataAccessor<Integer> GRIP = SynchedEntityData.defineId(Toxolotl.class, EntityDataSerializers.INT);
    public static final int FLOOR = 0, WALL = 1, CEILING = 2, AIR = 3;
    public static final double ARENA = 15.2;

    public Gait body = new Gait(Gait.Build.NEWT);
    /** It in the last tick, and at the moment it is drawn, both with the running laid over it. */
    private Gait.Frame shown = new Gait.Frame(Gait.Build.NEWT), frame = new Gait.Frame(Gait.Build.NEWT);
    /** How it runs: low, winding, belly just off the ground. */
    private static final Scurry.Style LOW = new Scurry.Style(3, 5.2, 0.62, 0.58, 0.4, 36, 44, 0.46, 0.5, 1.12, 0.66, 10, 0.04, 0.55);
    private Scurry run = new Scurry(Gait.Build.NEWT, LOW);
    private Gait.Ground under = (x, z, near) -> near;
    public final Cling cling = new Cling();
    private boolean small, high;
    private int since, shed;
    /** On the wall: how far round, how far up. */
    private double round, up;
    private double swell, swellO, melt, meltO;
    private Streamers gills = new Streamers();
    private Vec3 roam = Vec3.ZERO;

    public Toxolotl(EntityType<? extends Toxolotl> type, Level level) {
        super(type, level, 0x9CFF3A);
        barColour(BossEvent.BossBarColor.GREEN);
        body.landing = this::pad;
        body.stride = Gait.Stride.SPRAWL;
        body.sway = 0;
        if (loose()) {
            entityData.set(HALF, true);
            xpReward = 30;
        }
    }

    /** One of those that live in the caves, not the one in the pit. */
    public final boolean loose() {
        return getType() == Bosses.YOUNG_TOXOLOTL.get();
    }

    public static AttributeSupplier.Builder looseAttributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 70).add(Attributes.ARMOR, 2);
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 560).add(Attributes.ARMOR, 2);
    }

    // ------------------------------------------------------------------ body

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 1.5F, 1.3F), new BossPart(this, 1.7F, 1.4F), new BossPart(this, 1.6F, 1.4F), new BossPart(this, 1.1F, 0.9F)};
    }

    @Override
    protected void placeParts(BossPart[] parts) {
        parts[0].middle(cling.place(shown.head));
        parts[1].middle(cling.place(shown.chest));
        parts[2].middle(cling.place(shown.hips));
        parts[3].middle(cling.place(shown.tail[4]));
    }

    /** Wet feet: a mark, and hardly a sound. */
    private void pad(int leg, Vec3 at, double force) {
        if (!level().isClientSide || random.nextInt(3) != 0) return;
        Vec3 p = cling.place(at);
        level().addParticle(new Mote(glow, 1.4F, 20), p.x, p.y, p.z, 0, 0, 0);
    }

    public boolean half() {
        return entityData.get(HALF);
    }

    public int grip() {
        return entityData.get(GRIP);
    }

    public double size() {
        return half() ? NewtBody.HALF : 1;
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        if (small != half()) {
            small = half();
            Gait.Build b = Gait.Build.NEWT.scaled(size());
            body = new Gait(b);
            body.landing = this::pad;
            body.stride = Gait.Stride.SPRAWL;
            body.sway = 0;
            run = new Scurry(b, LOW);
            frame = new Gait.Frame(b);
            shown = new Gait.Frame(b);
            gills = new Streamers();
        }
        boolean air = grip() == AIR;
        String does = air ? "leap" : switch (move) {
            case "stunned" -> "belly";
            case "swat", "flail" -> "tail";
            default -> move;
        };
        NewtBody.pose(body, does, air ? 1 : stage, t, n, asleep(), side(), tickCount + (second() ? 40 : 0));
        if (level().isClientSide && move.equals("wake") && !second() && !loose()) IGoByJake.quicreate.boss.client.Fanfare.wakes(this, IGoByJake.quicreate.boss.client.Looks.WASTE, stage, t, 3, () -> body.now.head);
        if (run.much() > 0 && does.isEmpty()) {                      // runs with its neck out and its mouth a little open
            Gait.Cues c = body.cues;
            double k = run.much();
            c.head = c.head.lerp(new Vec3(0, 0.02, 0.92).scale(size()), k);
            c.lash *= 1 - k;
            c.jaw = Mth.lerp(k, c.jaw, 0.22);
        }
        boolean level = grip() == FLOOR;
        if (!loose() && (cling.bend == null || cling.bend.middle.distanceToSqr(middle()) > 0.01)) cling.bend = home == null && !level().isClientSide ? null : new Bend(middle(), GlowPit.WALL, GlowPit.ROOF);
        boolean anew = level && Math.abs(cling.turn.w) < 0.999F && cling.flat.distanceToSqr(position()) > 0.01;         // down again: its flat world is the real one once more
        if (anew) {
            Vec3[] hangs = new Vec3[body.now.tail.length];
            for (int i = 0; i < hangs.length; i++) if (body.now.tail[i] != null) hangs[i] = cling.place(shown.tail[i]);
            body.again(hangs);
        }
        cling.tick(position(), entityData.get(HELD), level);
        Vec3 moved = cling.flat.subtract(cling.flatO);
        if (anew) cling.snaps();
        if (anew || moved.lengthSqr() > 9) {
            run.again();
            moved = Vec3.ZERO;
        }
        double floor = cling.flat.y;
        Gait.Ground plain = level ? this::ground : (x, z, near) -> floor;
        under = cling.bend == null || air ? plain : (x, z, near) -> {
            double s = cling.bend.along(cling.real, Cling.out(cling.turn, new Vec3(x - cling.flat.x, 0, z - cling.flat.z)));
            return s <= -Bend.ROUND ? plain.at(x, z, near) : floor - cling.bend.dip(s);
        };
        body.tick(cling.flat, getYRot() + (stage == 1 && (move.equals("tail") || move.equals("flail")) ? (float) (side() * NewtBody.spins(t)) : 0), Mth.wrapDegrees(yHeadRot - getYRot()), under);
        run.tick(body, moved, !air && !asleep() && switch (does) {
            case "tail", "belly", "puddle", "death", "slip", "leap" -> false;
            default -> true;
        }, under);
        shown.between(body.before, body.now, 1);
        run.pose(body, shown, 1, under);
        if (level().isClientSide) gills.tick(shown, size(), does, air ? 1 : stage, t, n, side(), asleep(), 1 - getHealth() / getMaxHealth(), Cling.back(cling.turn, new Vec3(0, -1, 0)), floor, tickCount);
        swellO = swell;
        swell = Mth.lerp(0.14, swell, move.equals("pulse") || move.equals("split") || move.equals("spit") && stage == 0 ? 1 : act() > 1 ? 0.45 : 0.1);
        meltO = melt;
        melt = Mth.lerp(0.1, melt, move.equals("death") ? 1 : 0);
        if (level().isClientSide && !asleep() && random.nextInt(4) == 0) {
            Vec3 at = cling.place(shown.back);
            level().addParticle(new Mote(glow, 1.6F, 18), at.x + (random.nextDouble() - 0.5) * 1.6, at.y + 0.2, at.z + (random.nextDouble() - 0.5) * 1.6, 0, -0.03, 0);
        }
    }

    @Override
    public void draw(float partial, float age, Pieces.Sink out) {
        if (!body.ready() || small != half()) return;
        frame.between(body.before, body.now, partial);
        run.pose(body, frame, partial, under);
        Pieces.Sink to = cling.onto(partial, getPosition(partial), out);
        NewtBody.place(frame, size(), age, asleep() ? 0.25 : 0.8, Mth.lerp(partial, swellO, swell), Mth.lerp(partial, meltO, melt), gills.arrives(partial), to);
        gills.place(frame, size(), partial, to);
    }

    /** One can see into it. */
    @Override
    public boolean glassy() {
        return true;
    }

    @Override
    protected SoundEvent footfall() {
        return SoundEvents.SLIME_SQUISH_SMALL;
    }

    @Override
    protected int turnWeight() {
        return half() ? 4 : 5;
    }

    @Override
    protected double arena() {
        return ARENA;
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

    // ------------------------------------------------------------------ two of it

    @Override
    protected boolean two() {
        return half() && !loose();
    }

    @Override
    protected void joined(Paired second) {
        if (!(second instanceof Toxolotl h)) return;
        h.entityData.set(HALF, true);
        h.dash(forward().yRot(1.6F).scale(0.8));
        dash(forward().yRot(-1.6F).scale(0.8));
        h.high = true;                                             // one low, one high
    }

    @Nullable
    private Toxolotl mate() {
        return other() instanceof Toxolotl h ? h : null;
    }

    @Override
    protected void settled() {
        entityData.set(HALF, loose());
        lets();
        high = false;
        foot = Double.NaN;
        since = shed = 0;
    }

    // ------------------------------------------------------------------ holding on

    private void grip(int to) {
        entityData.set(GRIP, to);
        boolean off = to != FLOOR;
        noPhysics = off;
        setNoGravity(off);
    }

    /** Falls, wherever it is. */
    private void lets() {
        if (grip() != FLOOR) lands(position());
    }

    /** Down on its feet here: its heading is what it was, seen from above. */
    private void lands(Vec3 at) {
        Vec3 way = Cling.out(entityData.get(HELD), forward()).multiply(1, 0, 1);
        entityData.set(HELD, new Quaternionf());
        grip(FLOOR);
        setPos(at.x, middle().y, at.z);
        if (way.lengthSqr() > 0.01) face((float) Gait.yawOf(way));
        since = 0;
        high = false;
        foot = Double.NaN;
    }

    private Bend edges;

    private Bend edges() {
        if (edges == null || edges.middle.distanceToSqr(middle()) > 0.01) edges = new Bend(middle(), GlowPit.WALL, GlowPit.ROOF);
        return edges;
    }

    /** Where it means to go up the wall, how far round, and to which side it swings on the way there. */
    private double foot = Double.NaN;
    private int bank = 1;

    /** Somewhere near, but not through its door and not over a heap of waste. */
    private double picks() {
        Vec3 out = position().subtract(middle()).multiply(1, 0, 1);
        double a = out.lengthSqr() < 1 ? Math.toRadians(getYRot() + 90) : Math.atan2(out.z, out.x);
        for (int i = 0; i < 24; i++) {
            double b = a + (i % 2 == 0 ? 1 : -1) * (0.35 + 0.12 * i);
            if (Math.abs(Mth.wrapDegrees(Math.toDegrees(b) - 90)) < 24) continue;
            bank = i % 2 == 0 ? 1 : -1;
            boolean free = true;
            for (int k = 0; k < 3 && free; k++) free = waste(ring(b - bank * 0.12 * k, GlowPit.WALL - 2.6 - 1.4 * k).add(0, 0.5, 0), 2.4) == null;
            if (free) return b;
        }
        return a;
    }

    /** On the floor, this far round and this far from the middle. */
    private Vec3 ring(double a, double r) {
        return middle().add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private Vec3 normal() {
        return switch (grip()) {
            case WALL -> edges().off(round, edges().along(up));
            case CEILING -> new Vec3(0, -1, 0);
            default -> new Vec3(0, 1, 0);
        };
    }

    /** Where it holds on, this far round the wall and this high. */
    private Vec3 wall(double a, double h) {
        return middle().add(Math.cos(a) * GlowPit.WALL, h, Math.sin(a) * GlowPit.WALL);
    }

    /** Along whatever it is on, toward this point; over the edge from one to the next by itself. True once it is there. */
    private boolean crawl(Vec3 to, double speed) {
        Vec3 m = middle(), d;
        int on = grip();
        if (on == FLOOR) {
            climbs(speed);
            return false;
        }
        held = true;
        setDeltaMovement(Vec3.ZERO);
        Bend edge = edges();
        if (on == WALL) {
            Vec3 out = to.subtract(m), side = new Vec3(-Math.sin(round), 0, Math.cos(round)), rises = edge.on(round, edge.along(up));
            boolean above = to.y > m.y + GlowPit.ROOF - 0.6;
            double a = Math.atan2(out.z, out.x), across = Mth.wrapDegrees(Math.toDegrees(a - round)) * Math.PI / 180 * GlowPit.WALL, rise = (above ? edge.highest() + 1 : Mth.clamp(to.y - m.y, Bend.ROUND, GlowPit.ROOF - Bend.ROUND)) - up;
            if (above) across = Mth.clamp(across, -4, 4);           // up first: the rest of the way it goes along the ceiling
            if (up < Bend.ROUND * 0.6) {                            // still sweeping up sideways
                rise = 4;
                across = bank * 4.4;
            }
            d = side.scale(across).add(rises.scale(rise));
            if (d.length() < 0.8) return true;
            Vec3 step = step(d, speed);
            round += step.dot(side) / GlowPit.WALL;
            up = Math.max(up < Bend.ROUND ? Bend.lowest() : Bend.ROUND, up + step.dot(rises));
            if (up >= edge.highest()) {
                grip(CEILING);
                up = edge.highest();
            }
            setPos(edge.point(round, edge.along(up), 0));
        } else {
            d = to.subtract(position()).multiply(1, 0, 1);
            if (d.length() < 0.8) return true;
            Vec3 at = position().add(step(d, speed).multiply(1, 0, 1)), out = at.subtract(m).multiply(1, 0, 1);
            if (out.length() > GlowPit.WALL - Bend.ROUND) {
                out = out.normalize().scale(GlowPit.WALL - Bend.ROUND);
                setPos(m.x + out.x, m.y + GlowPit.ROOF, m.z + out.z);
                return to.subtract(m).horizontalDistance() > GlowPit.WALL - Bend.ROUND - 0.5 && d.length() < 3.5;
            }
            setPos(m.x + out.x, m.y + GlowPit.ROOF, m.z + out.z);
        }
        return false;
    }

    /** To the foot of the wall in a curve, and without stopping up it, sideways first: its body bends over the edge as it goes ({@link Bend}). */
    private void climbs(double speed) {
        if (foot != foot) foot = picks();
        Vec3 m = middle(), p = position().subtract(m).multiply(1, 0, 1);
        double r = p.length(), a = Math.atan2(p.z, p.x);
        if (r < GlowPit.WALL - 5.2) {
            Vec3 at = ring(foot - bank * 0.3, GlowPit.WALL - 4.4);
            run(at, speed, 14);
            return;
        }
        held = true;
        setDeltaMovement(Vec3.ZERO);
        double lean = Mth.clamp((GlowPit.WALL - 2 - r) / 3, 0, 1);
        Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)).yRot((float) (-bank * (1.05 - 0.35 * lean)));
        turnTo(position().add(way.scale(5)), 13);
        double off = Math.abs(gap(position().add(way.scale(5))));
        Vec3 at = p.add(forward().scale(speed * Mth.clamp(1.15 - off / 70, 0.15, 1)));
        double far = at.length();
        if (far < GlowPit.WALL - Bend.ROUND) {
            setPos(m.x + at.x, m.y, m.z + at.z);
            return;
        }
        round = Math.atan2(at.z, at.x);
        up = Bend.lowest() + far - (GlowPit.WALL - Bend.ROUND);
        since = 0;
        foot = Double.NaN;
        grip(WALL);
        setPos(edges().point(round, edges().along(up), 0));
        say(SoundEvents.SLIME_BLOCK_FALL, 3F, 0.6F);
    }

    /** One tick of walking that way on what it clings to: it turns first, and goes the way it faces. */
    private Vec3 step(Vec3 way, double speed) {
        Quaternionf q = entityData.get(HELD);
        Vec3 own = Cling.back(q, way).multiply(1, 0, 1);
        if (own.lengthSqr() < 1.0E-4) return Vec3.ZERO;
        turnTo(position().add(own.normalize().scale(4)), 13);
        double off = Math.abs(gap(position().add(own.normalize().scale(4))));
        return Cling.out(q, forward()).scale(speed * Mth.clamp(1.15 - off / 70, 0.12, 1));
    }

    @Override
    protected void customServerAiStep() {
        if (!loose() && getMaxHealth() < 100) {                     // one of the small ones out of a world from before they had a name of their own
            discard();
            return;
        }
        since++;
        if (asleep() || doing("wake")) since = 0;                   // it fights first, and goes up the wall later
        if (high && grip() == FLOOR && since > 700) {               // it did not get there
            high = false;
            since = 0;
            foot = Double.NaN;
        }
        if (shed > 0) shed--;
        if (!loose() && asleep() && tickCount % 60 == 0) litter();
        if (loose()) {                                             // its arena is wherever it is
            showBar(false);
            if (tickCount % 10 == 0 && onGround() || home == null) home = blockPosition();
        } else if (grip() == FLOOR && since > (half() ? 300 : 240) && !asleep() && !dying() && !doing("stunned") && (mate() == null || !mate().high)) high = true;
        super.customServerAiStep();
        if (isRemoved() || asleep()) return;
        if (!loose() && !second() && act() > 0 && !half() && move() == null && !asleep() && !dying()) startMove(split);      // something came between
        if (loose()) showBar(false);
        if (grip() == WALL || grip() == CEILING) {
            held = true;
            setDeltaMovement(Vec3.ZERO);
            entityData.set(HELD, Cling.toward(entityData.get(HELD), normal(), 22));
            if (tickCount % 6 == 0) sounds(SoundEvents.SLIME_SQUISH, 1.6F, 0.6F);                 // you can hear where it is
            if (tickCount % 47 == 0) sounds(SoundEvents.FROG_AMBIENT, 3.5F, 0.4F);
        }
        if (!loose() && !dying() && shed <= 0 && grip() == FLOOR && !second() && critters(Critter.Kind.NEWT).stream().filter(c -> !c.roams()).count() < 4 && (act() > 1 || GlowPit.heaps(level(), BlockPos.containing(middle())) == 0)) {           // it leaves them behind as it goes: from its last act on, or as soon as there is no waste left
            shed = 320;
            Vec3 at = cling.place(shown.hips);
            Critter.spawn(this, Critter.Kind.NEWT, at, forward().scale(-0.35).add(0, 0.25, 0));
            burst(new Mote(glow, 2, 14), at, 24, 0.5, 0.15);
            say(SoundEvents.SLIME_BLOCK_BREAK, 2F, 1.4F);
        }
    }

    /** How many of the little ones that burst play about before its gate while it sleeps, and how far from it. */
    private static final int LITTER = 5, NEAR = 4, OFF = 20;
    private int bare = 60;

    /** Little ones before its gate, so that one knows whose it is. When they are gone it takes a good while until there are more. */
    private void litter() {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel l) || l.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        Vec3 m = middle();
        if (l.getNearestPlayer(m.x, m.y, m.z, 96, p -> !p.isSpectator()) == null) return;
        int there = l.getEntitiesOfClass(Critter.class, new net.minecraft.world.phys.AABB(m, m).inflate(60, 40, 60), c -> c.of(this, Critter.Kind.NEWT)).size();
        if (there == 0) bare++;
        if (there >= LITTER || bare < 60) return;                  // it looks every three seconds
        if (scatters(l, LITTER - there) > 0) bare = 0;
    }

    /** So many of them, on the ground before its gate; how many found a place. */
    public int scatters(net.minecraft.server.level.ServerLevel l, int many) {
        Vec3 m = middle();
        int there = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 40 && there < many; i++) {
            double off = NEAR + random.nextDouble() * (OFF - NEAR);
            p.set(m.x + (random.nextDouble() - 0.5) * (4 + off), m.y + 6, m.z + 22 + off);
            if (!l.isLoaded(p)) continue;
            for (int k = 0; k < 14 && !(l.getBlockState(p).isAir() && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), net.minecraft.core.Direction.UP)); k++) p.move(0, -1, 0);
            if (!l.getBlockState(p).isAir() || !l.getBlockState(p.below()).isFaceSturdy(l, p.below(), net.minecraft.core.Direction.UP) || l.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 9, false) != null) continue;
            Vec3 at = Vec3.atBottomCenterOf(p);
            Critter.spawn(this, Critter.Kind.NEWT, at, Vec3.ZERO).roams(at);
            there++;
        }
        return there;
    }

    /** Heard from wherever it hangs. */
    private void sounds(net.minecraft.sounds.SoundEvent what, float volume, float pitch) {
        Vec3 at = position().lerp(prey(), 0.25);                     // a hollow room carries it down to you
        level().playSound(null, at.x, at.y, at.z, what, getSoundSource(), volume, pitch);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return loose() && distance > 96 * 96;
    }

    // ------------------------------------------------------------------ what goes off

    @Override
    public void bursts(Critter c) {
        blast(c.position().add(0, 0.3, 0), 2.6, 7);
    }

    /** Acid, all round this spot. Takes the waste near it along, and lays any of its own kind on its back. */
    private void blast(Vec3 at, double r, float damage) {
        burst(new Mote(glow, 3F, 18), at, (int) (r * 22), r * 0.3, 0.35);
        burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, at, (int) (r * 20), r * 0.35, 0.3);
        burst(net.minecraft.core.particles.ParticleTypes.EXPLOSION, at, (int) r, r * 0.4, 0);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, getSoundSource(), 2.5F, r > 4 ? 0.7F : 1.3F);
        // while it sleeps this is one of the little ones before its gate, and whoever is there is not in its room
        List<? extends LivingEntity> near = asleep() ? level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new net.minecraft.world.phys.AABB(at, at).inflate(r + 1), p -> !p.isSpectator() && !p.isCreative()) : challengers();
        for (LivingEntity e : near) {
            Vec3 d = e.position().subtract(at);
            if (d.length() < r + 0.4 && strike(e, damage, d.multiply(1, 0, 1).normalize().scale(0.7).add(0, 0.45, 0))) taints(e);
        }
        if (asleep()) return;
        if (r < 4) pool(at, r * 0.6, 60);
        for (Toxolotl h : mate() == null ? List.of(this) : List.of(this, mate())) if (h.touches(new net.minecraft.world.phys.AABB(at, at).inflate(r))) h.upset();
        if (loose()) return;
        BlockPos c = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-3, -2, -3), c.offset(3, 2, 3))) if (level().getBlockState(p).is(GlowPit.waste().getBlock()) && Vec3.atCenterOf(p).distanceTo(at) < r + 1) {
            detonate(p);
            return;
        }
    }

    /** A heap of waste, from the top down. It is gone for the rest of the fight: later on its young do what that did. */
    private void detonate(BlockPos at) {
        BlockPos p = at.immutable();
        while (level().getBlockState(p.below()).is(GlowPit.waste().getBlock())) p = p.below();
        Vec3 m = Vec3.atCenterOf(p);
        for (int i = 2; i >= 0; i--) if (level().getBlockState(p.above(i)).is(GlowPit.waste().getBlock())) mess.set(level(), p.above(i).immutable(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        shake(true);
        burst(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, m, 1, 0, 0);
        burst(net.minecraft.core.particles.ParticleTypes.LAVA, m, 24, 0.6, 0.3);
        Field.ring(this, floor(m), 6, 9, glow, 0);
        spreads(m, 3.2, GlowPit.wet(), 160);                        // and what was in it is all over the floor
        pool(m, 2.8, 140);
        blast(m, 5, 12);
    }

    @Override
    protected boolean spares(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(GlowPit.waste().getBlock());
    }

    /** Is there waste here? */
    @Nullable
    private BlockPos waste(Vec3 at, double r) {
        BlockPos c = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, 0, -2), c.offset(2, 1, 2))) if (level().getBlockState(p).is(GlowPit.waste().getBlock()) && Vec3.atCenterOf(p).distanceTo(at) < r) return p.immutable();
        return null;
    }

    /** Is there room to set off that way? Not from beside a heap of waste, or with one right before its nose: it would go up at once, and nobody would know why. */
    private boolean clear(Vec3 way) {
        if (loose()) return true;
        Vec3 to = way.multiply(1, 0, 1);
        to = to.lengthSqr() < 0.01 ? forward() : to.normalize();
        for (double d = -2.5; d <= 5.1; d += 1.25) if (waste(position().add(to.scale(d)).add(0, 0.5, 0), 2.6) != null) return false;
        for (Vec3 p : new Vec3[]{body.now.chest, body.now.hips, body.now.tail[4]}) if (p != null && waste(new Vec3(p.x, getY() + 0.5, p.z), 2.6) != null) return false;
        return true;
    }

    /** On its back. That does it no harm by itself: it is the moment to hit it. */
    private void upset() {
        if (dying() || doing("split") || doing("wake")) return;
        if (dying() || isRemoved() || doing("stunned") || doing("death") || doing("split") || first().dying()) return;
        startMove(stunned);
    }

    private final LairMove<Toxolotl> stunned = new LairMove<>(this, "stunned", 10, STUN - 20, 12, 12) {
        @Override
        public void start() {
            super.start();
            lets();
            boss.side(boss.random.nextBoolean() ? 1 : -1);
            boss.say(SoundEvents.AXOLOTL_HURT, 4F, 0.4F);
        }

        @Override
        public void active(int t) {
            if (t % 20 == 5) boss.say(SoundEvents.SLIME_SQUISH, 2F, 0.8F);
            if (boss.comesRound()) boss.nextStage();
        }
    };

    @Override
    @Nullable
    public Vec3 dizzy() {
        return body.ready() && doing("stunned") && stage() == BossMove.Stage.ACTIVE ? cling.place(shown.head).add(0, 1.4, 0) : null;
    }

    // ------------------------------------------------------------------ the fight

    @Override
    protected List<BossPhase<?>> createPhases() {
        breakers("tail", "flail");
        leads("swat", "slip", "snap");
        leads("slip", "tail", "snap");
        leads("snap", "tail");
        leads("spit", "slip", "pulse");
        return List.of(new Act<>(this, "whole", loose() ? -1 : 0.8, this::choose, this::slink, () -> { }), new Act<>(this, "halves", 0.5, this::choose, this::slink, () -> {
            if (!second()) startMove(split);
        }), new Act<>(this, "brood", -1, this::choose, this::slink, () -> shed = 0));
    }

    /** Always going somewhere: round you on the floor, or up and over. */
    private void slink() {
        if (grip() == FLOOR && !high) {
            prowl(prey(), 6.5, 0.32 + 0.03 * act(), 9);
            return;
        }
        if (roam.equals(Vec3.ZERO) || tickCount % 60 == 0) {
            double a = random.nextDouble() * Math.PI * 2;
            roam = since < 90 && random.nextInt(3) == 0 ? wall(a, 3 + random.nextDouble() * 4) : middle().add(Math.cos(a) * 8.5, GlowPit.ROOF, Math.sin(a) * 8.5);
        }
        if (crawl(roam, 0.46 + 0.03 * act())) roam = Vec3.ZERO;
    }

    private BossMove<?> choose() {
        double far = prey().subtract(position()).horizontalDistance();
        if (grip() != FLOOR) {
            if (since < (grip() == WALL ? 70 : 30)) return null;     // it was on its way up
            boolean tired = since > 130;                           // it cannot stay up there for ever
            may(drop, grip() == CEILING ? tired ? 90 : 6 : 0);
            may(spray, grip() == CEILING && !tired ? 9 : 0);
            may(spit, tired ? 1 : 3);
            return pick();
        }
        if (high) return null;                                     // on its way up
        boolean behind = Math.abs(gap(prey())) > 80;
        may(tail, behind ? 12 : 6);
        may(snap, far < 8 && !behind ? 8 : 1);
        may(spit, far > 5 ? 4 : 1);
        may(slip, !clear(prey().subtract(position())) ? 0 : far > 5 ? 7 : 3);
        may(pulse, 4);
        return pick();
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return peaceful() || grip() != FLOOR ? null : swat;
    }

    /** Its tail right round, quick, before it has thought about it. It hurts nobody. */
    private final LairMove<Toxolotl> swat = new LairMove<>(this, "swat", 6, 8, 6, 2) {
        @Override
        public void start() {
            super.start();
            boss.side(boss.gap(prey()) > 0 ? 1 : -1);
        }

        @Override
        public void active(int t) {
            if (t != 2) return;
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.5F);
            boss.say(SoundEvents.SLIME_BLOCK_BREAK, 2F, 0.6F);
            boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, boss.position().add(0, 0.4, 0), 50, 1.8, 0.3);
            shove(6.5 * Math.max(0.8, size()), -1, 0.42);
        }
    };

    @Override
    protected float suffers(DamageSource source, float amount, @Nullable Vec3 from) {
        if (doing("wake") || doing("split")) return 0;
        if (!second()) return amount;
        if (invulnerableTime > 10) return 0;
        pain += amount;
        wounded(source, amount);
        bleeds(source, amount);
        return 0;
    }

    @Override
    protected void wounded(DamageSource source, float amount) {
        if (tickCount % 3 == 0) say(SoundEvents.SLIME_SQUISH, 1.2F, 0.5F);
        burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, cling.place(shown.chest), 8, 0.5, 0.1);
    }

    /** What everything of its own does to you: the more often, the worse, and it lasts. */
    private void taints(LivingEntity e) {
        net.minecraft.world.effect.MobEffect sick = Pack.effect("alexscaves:irradiated", MobEffects.WITHER);
        MobEffectInstance had = e.getEffect(sick);
        e.addEffect(new MobEffectInstance(sick, 200, had == null || sick == MobEffects.WITHER ? 0 : Math.min(3, had.getAmplifier() + 1), false, true));
        e.addEffect(new MobEffectInstance(MobEffects.POISON, 40, 0, false, true));
    }

    private void pool(Vec3 at, double r, int ticks) {
        Field.pool(this, floor(at), r, ticks, glow, 0).touches(10, e -> {
            strike(e, 2, Vec3.ZERO);
            taints(e);
        });
    }

    private Vec3 mouth() {
        return cling.place(shown.head.add(shown.headWay.scale(0.8 * size())));
    }

    private Vec3 soon(double ticks) {
        LivingEntity e = nearest();
        return inside(e == null ? prey() : ahead(e, ticks), 1);
    }

    private final LairMove<Toxolotl> wake = new LairMove<>(this, "wake", 26, 36, 14, 10) {
        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 4);
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 5);
            if (t != 3) return;
            boss.say(SoundEvents.RAVAGER_ROAR, 3F, 1.3F);
            boss.shake(true);
        }
    };

    /** Three gobs of it, quick, from wherever it happens to be: two that come down somewhere round you, and one that does not miss. What they hit stays wet. */
    private final LairMove<Toxolotl> spit = new LairMove<>(this, "spit", 12, 22, 7, 8) {
        @Override
        public void windup(int t) {
            if (grip() == FLOOR) boss.turnTo(prey(), 12);
            else slink();
        }

        @Override
        public void active(int t) {
            if (grip() == FLOOR) boss.turnTo(prey(), 9);
            else slink();
            if (t != 0 && t != 6 && t != 13) return;
            Vec3 from = mouth(), at = t == 13 ? soon(8) : prey().add(new Vec3(2.6 + 2.6 * boss.random.nextDouble(), 0, 0).yRot((float) (boss.random.nextDouble() * Math.PI * 2)));
            Vec3 to = boss.floor(boss.inside(at, 0.6));
            double pace = 0.8, flies = Math.max(9, to.subtract(from).horizontalDistance() / pace);
            warn(to, 1.9, (int) flies + 2);
            Shot.fire(boss, Shot.Kind.ACID, from, Shot.lob(Shot.Kind.ACID, from, to, pace), 8).big(2.2F).lands((s, on) -> {
                for (LivingEntity e : near(s.position(), 2, -1)) if (e != on && boss.strike(e, 6, away(e, 0.4, 0.3))) taints(e);
                if (on != null) taints(on);
                boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, s.position(), 40, 1, 0.3);
                pool(s.position(), 2, 80);
            });
            boss.say(SoundEvents.LLAMA_SPIT, 2F, t == 13 ? 0.4F : 0.6F);
        }
    };

    /** A lunge onto the cross; then another, then another. */
    private final LairMove<Toxolotl> snap = new LairMove<>(this, "snap", 13, 11, 6, 5) {
        private int more;

        @Override
        public void start() {
            super.start();
            if (!boss.lastMove().equals("snap") || more <= 0) more = 1 + act();
        }

        @Override
        public void windup(int t) {
            if (t < 5) boss.turnTo(more % 2 == 0 ? soon(10) : prey(), 22);
            else boss.dash(boss.forward().scale(-0.13));             // draws itself back first
            if (t == 5) {
                lane(boss.position().add(boss.forward().scale(1.4)), boss.position().add(boss.forward().scale(7.5 * size() + 1)), 2, 9, 1.7);
                boss.say(SoundEvents.FROG_AMBIENT, 3F, 0.5F);
            }
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.dash(boss.forward().scale(1.75));
                boss.say(SoundEvents.FROG_EAT, 2F, 0.5F);
            }
            if (t < 7) for (LivingEntity e : at(mouth(), 1.6 * size())) if (boss.strike(e, half() ? 7 : 10, away(e, 1.5, 0.5))) taints(e);
            if (t == 10 && --more > 0) boss.startMove(this);
        }
    }.suits(0, 9.5, 0, 75);

    /**
     * In at you, stops there, winds itself up with its tail drawn round to one side; and then all of it goes round once, the tail out behind it like
     * a flail. And once more, the other way about. It hits where its tail is seen, which is a moment after it was there, and nowhere else: be well off, or over it when it comes by.
     *
     * Where it looks does not change meanwhile: how far round it is comes from the clock ({@link NewtBody#spins}), the same for whoever sees it.
     */
    private final class Flail extends LairMove<Toxolotl> {
        /** How long its mark is on the floor. The first time it has to come close before that; the second time it stands there already. */
        private static final int SHOWN = 17, COMES = 13;
        private final boolean again;
        private final java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
        /** Its tail in the last few ticks, the oldest first. */
        private final List<Vec3[]> was = new java.util.ArrayList<>();

        Flail(String id, boolean again) {
            super(Toxolotl.this, id, again ? SHOWN : COMES + SHOWN, NewtBody.SPINS, again ? 6 : 4, again ? 6 : 0);
            this.again = again;
        }

        @Override
        public void start() {
            super.start();
            hit.clear();
            was.clear();
            boss.side(again ? -boss.side() : boss.gap(prey()) > 0 ? 1 : -1);
        }

        @Override
        public void windup(int t) {
            if (!again && t < COMES) {
                Vec3 to = ahead(8);
                double off = to.subtract(boss.position()).horizontalDistance() - 2.4 * size();
                if (off > 0) boss.dash(to.subtract(boss.position()).multiply(1, 0, 1).normalize().scale(Math.min(0.6, off * 0.24)));       // it wants you well inside of it
                boss.turnTo(prey(), 9);
            } else boss.dash(Vec3.ZERO);
            if (t != (again ? 0 : COMES)) return;
            boss.say(SoundEvents.AXOLOTL_ATTACK, 3F, again ? 0.7F : 0.5F);
            fan(boss.position(), boss.forward(), 180, NewtBody.FLAIL * size(), SHOWN).turns(boss.side()).breaks();
        }

        @Override
        public void active(int t) {
            boss.dash(Vec3.ZERO);
            if (t % 6 == 1) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.6F);
            was.add(boss.body.now.tail.clone());
            if (was.size() > 3) was.remove(0);
            Vec3[] bones = boss.body.now.tail;
            boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, bones[bones.length - 1], 5, 0.3, 0.15);
            for (LivingEntity e : boss.challengers()) if (!hit.contains(e)) for (int k = 0; k < Math.max(1, was.size() - 1) && !hit.contains(e); k++) for (int i = 1; i < bones.length; i++) {
                bones = was.get(k);
                if (!e.getBoundingBox().inflate(0.55 * size()).clip(bones[i - 1], bones[i]).isPresent() && !e.getBoundingBox().inflate(0.55 * size()).contains(bones[i])) continue;
                hit.add(e);
                Vec3 d = e.position().subtract(boss.position()).multiply(1, 0, 1), out = d.lengthSqr() < 0.01 ? boss.forward() : d.normalize(), on = new Vec3(-out.z, 0, out.x).scale(boss.side());
                if (boss.smashes(e, half() ? 7 : 11, out.scale(1.3).add(on.scale(1.3)).add(0, 0.62, 0))) taints(e);         // along with it, and out
                break;
            }
        }

        @Override
        public void recover(int t) {
            if (!again && t == 2) boss.startMove(back);
        }
    }

    private final LairMove<Toxolotl> tail = new Flail("tail", false).suits(0, 8, 0, 180), back = new Flail("flail", true);

    /**
     * What an axolotl does in the water. It gathers itself with its chest on the floor, folds its legs back along its sides, and is off:
     * flat on its belly over its own slime, in long strokes of the tail, right across the pit. Toward the end it lets its hind end come
     * round, slides until it lies across its own way and throws its streamers open; and then it comes back, the older it gets the more
     * often. Where it has been the floor stays acid. It does not steer, so it can be led into a heap of waste, and that lays it on its back.
     */
    private final LairMove<Toxolotl> slip = new LairMove<>(this, "slip", 22, 220, 12, 8) {
        /** What it is at: gliding, coming round, or gathering itself for the next one. Goes to the players as {@link #side()}. */
        private static final int GLIDES = 1, SLIDES = -1, GATHERS = 2;
        private Vec3 way = Vec3.ZERO, end = Vec3.ZERO, laid = Vec3.ZERO, from = Vec3.ZERO;
        private int legs, since;
        private double round;
        private final java.util.Set<LivingEntity> met = new java.util.HashSet<>();

        private void aims(int ticks) {
            way = soon(ticks + far() / 1.4).subtract(boss.position()).multiply(1, 0, 1).normalize();
            end = boss.position();
            for (int i = 0; i < (loose() ? 11 : 44) && (loose() || end.add(way).subtract(boss.middle()).horizontalDistance() < GlowPit.WALL - 1); i++) end = end.add(way);
            lane(boss.position().add(way.scale(1.5)), end, 1.9, ticks, 1.4);
            met.clear();
            from = boss.position();
        }

        private void does(int what) {
            boss.side(what);
            since = 0;
        }

        @Override
        public void start() {
            super.start();
            legs = loose() ? 1 : act() > 0 ? 3 : 2;
            does(GATHERS);
        }

        @Override
        public void windup(int t) {
            if (t < 7) boss.turnTo(prey(), 16);
            else boss.turnTo(boss.position().add(way.scale(5)), 16);
            if (t == 1) boss.say(SoundEvents.AXOLOTL_ATTACK, 3F, 0.4F);
            if (t == 7) aims(15);
            if (t > 9) boss.dash(way.scale(-0.06));                  // still drawing back
        }

        @Override
        public void active(int t) {
            if (t == 0) does(GLIDES);
            since++;
            if (boss.side() == GATHERS) gathers();
            else if (!bumps()) goes();
        }

        /** Lies there with its streamers open a moment, and turns to you as it folds them again. */
        private void gathers() {
            boss.dash(Vec3.ZERO);
            if (since < 8) boss.turnTo(prey(), 9);
            else boss.turnTo(boss.position().add(way.scale(5)), 24);
            if (since == 8) {
                aims(14);
                if (!clear(way)) {                                  // it has come to lie beside a heap: that was it
                    boss.nextStage();
                    return;
                }
            }
            if (since == 9) boss.say(SoundEvents.AXOLOTL_ATTACK, 3F, 0.5F);
            if (since >= 22) does(GLIDES);
        }

        /** Is any of it up against the waste? */
        private boolean bumps() {
            if (loose() || boss.position().distanceTo(from) < 2.5) return false;       // what it lay beside when it set off it leaves alone
            Gait.Frame b = boss.body.now;
            for (Vec3 p : new Vec3[]{boss.position().add(way.scale(1.8)), boss.position().add(way.scale(0.6)), b.chest, b.hips, b.tail[4]}) {
                BlockPos d = waste(new Vec3(p.x, boss.getY() + 0.5, p.z), 1.7);
                if (d == null) continue;
                boss.dash(Vec3.ZERO);
                detonate(d);
                if (boss.move() == this) boss.upset();         // whatever reached it of that: it went into it head first
                return true;
            }
            return false;
        }

        private void goes() {
            Vec3 at = boss.position(), l = new Vec3(way.z, 0, -way.x);
            double left = end.subtract(at).dot(way) - 2.2, pace = Math.min(1.45, 0.16 + 0.17 * Math.max(0, left));
            if (boss.side() == GLIDES) {
                if (since == 1) {
                    laid = at;
                    boss.say(SoundEvents.FROG_LONG_JUMP, 3F, 0.6F);
                    boss.say(SoundEvents.AXOLOTL_SWIM, 4F, 0.5F);
                }
                pace = Math.min(pace, 0.45 + since * 0.25);
                boss.turnTo(at.add(way.scale(8)), 30);
                if (left < (loose() ? 3 : 5.5)) {                   // and round comes the back of it
                    round = prey().subtract(at).dot(l) >= 0 ? 1 : -1;
                    boss.side(SLIDES);
                    boss.say(SoundEvents.HONEY_BLOCK_SLIDE, 4F, 0.6F);
                }
            } else {
                boss.turnTo(at.add(l.scale(round * 5)).add(way.scale(0.6)), 15);
                boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, at.add(way.scale(0.8)).add(0, 0.2, 0), 7, 0.9, 0.2);
            }
            boss.dash(way.scale(pace));
            leaves(at);
            if (since % 7 == 0) boss.say(SoundEvents.AXOLOTL_SPLASH, 1.6F, 0.7F);
            if (pace > 0.3) catches(l);
            boolean stuck = since > 6 && boss.horizontalCollision;
            if (left > 0.3 && !stuck && since < 60) return;
            boss.dash(Vec3.ZERO);
            boss.say(SoundEvents.SLIME_BLOCK_BREAK, 3F, 0.6F);
            if (--legs <= 0) boss.nextStage();
            else does(GATHERS);
        }

        /** What is under it stays there: one long wet track, without a gap. */
        private void leaves(Vec3 at) {
            Vec3 behind = at.subtract(way.scale(1.2 * size()));
            if (!loose()) boss.spreads(behind, 1.2, GlowPit.wet(), 140);
            if (at.distanceTo(laid) < 1.9) return;
            laid = at;
            pool(behind, 1.3 * Math.max(0.75, size()), loose() ? 70 : 130);
        }

        /** Whoever it goes over, once: out to the side, and that is out of the acid too. */
        private void catches(Vec3 l) {
            Gait.Frame b = boss.body.now;
            for (LivingEntity e : boss.challengers()) {
                double y = e.getY();
                if (met.contains(e) || Math.abs(y - boss.getY()) > 1.6) continue;
                Vec3 nose = b.head.add(b.headWay.scale(size())), hips = b.hips;
                if (off(new Vec3(hips.x, y, hips.z), new Vec3(nose.x, y, nose.z), e.position()) > 1.35 * Math.max(0.7, size())) continue;
                met.add(e);
                if (boss.strike(e, half() ? 7 : 10, way.scale(0.9).add(l.scale(e.position().subtract(boss.position()).dot(l) >= 0 ? 1.7 : -1.7)).add(0, 0.62, 0))) taints(e);
            }
        }

        @Override
        public void stop() {
            boss.side(1);
        }
    };

    /** Lights up three times; each time it runs out along the ground. Jump. */
    private final LairMove<Toxolotl> pulse = new LairMove<>(this, "pulse", 20, 52, 7, 6) {
        @Override
        public void windup(int t) {
            if (t == 1) warn(boss.position(), 2.6, 23);
            boss.burst(new Mote(glow, 2.2F, 10), cling.place(shown.back), 4 + t / 3, 0.9, 0.05);
        }

        @Override
        public void active(int t) {
            if (t % 17 != 4) return;
            boss.say(SoundEvents.CONDUIT_ATTACK_TARGET, 3F, 0.6F);
            Field.ring(boss, boss.floor(boss.position()), 13, 26, glow, 6).touches(1, Toxolotl.this::taints);
        }
    };

    /** From the ceiling: gets over you, lets go, and turns over as it falls. */
    private final LairMove<Toxolotl> drop = new LairMove<>(this, "drop", 76, 13, 26, 12) {
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
        private int falls = -1;

        @Override
        public void start() {
            super.start();
            falls = -1;
        }

        @Override
        public void windup(int t) {
            if (falls < 0) {
                Vec3 over = soon(4);
                boss.crawl(new Vec3(over.x, boss.middle().y + GlowPit.ROOF, over.z), 0.46);
                if (over.subtract(boss.position()).horizontalDistance() > 1.8 && t < 48) return;                      // hangs there by its hind feet a moment
                falls = t + 26;
                to = boss.floor(boss.inside(over, 1));
                warn(to, 2.7 * size() + 0.3, 26 + 12);
                boss.say(SoundEvents.AXOLOTL_IDLE_AIR, 3F, 0.4F);
            } else if (t >= falls || t >= 75) boss.nextStage();
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                from = boss.position();
                boss.grip(AIR);
            }
            boss.held = true;
            boss.setDeltaMovement(Vec3.ZERO);
            double p = (t + 1) / 13.0;
            boss.entityData.set(HELD, Cling.toward(boss.entityData.get(HELD), new Vec3(0, 1, 0), 18));
            boss.setPos(Mth.lerp(p, from.x, to.x), Mth.lerp(p * p, from.y, to.y), Mth.lerp(p, from.z, to.z));
        }

        @Override
        public void recover(int t) {
            if (t != 0) return;
            boss.lands(to);
            for (LivingEntity e : near(to.add(0, 1, 0), 2.8 * size(), -1)) if (boss.strike(e, 12, away(e, 0.8, 0.5))) taints(e);
            boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, to, 60, 1.2, 0.3);
            Field.ring(boss, to, 8, 14, glow, 5).touches(1, Toxolotl.this::taints);
            boss.say(SoundEvents.SLIME_BLOCK_BREAK, 3F, 0.4F);
            boss.shake(false);
        }

        @Override
        public void stop() {
            if (boss.grip() == AIR) boss.lands(boss.position());
        }
    };

    /**
     * Along the ceiling with its mouth open: a stream of acid comes straight down and is drawn after you across the floor.
     * However far you get, it is there again at once, right at your heels: it does not catch you while you run, and it does as soon as you stop. Where it
     * has been the ground stays acid for a while, so you cannot run in a small circle either.
     */
    private final LairMove<Toxolotl> spray = new LairMove<>(this, "spray", 24, 58, 8, 8) {
        private Vec3 at = Vec3.ZERO, goes = Vec3.ZERO;

        @Override
        public void windup(int t) {
            if (t == 0) {
                Vec3 p = prey(), d = p.subtract(boss.position()).multiply(1, 0, 1);
                goes = Vec3.ZERO;
                at = boss.floor(boss.inside(p.subtract((d.lengthSqr() < 0.1 ? boss.forward() : d.normalize()).scale(5)), 1));       // begins behind you
                boss.say(SoundEvents.FROG_AMBIENT, 5F, 0.4F);
                Field.warn(boss, at, 1.9, 24);
                IGoByJake.quicreate.boss.entity.Ray.cast(boss, () -> !boss.doing("spray") || boss.stage() == BossMove.Stage.RECOVER || boss.grip() != CEILING ? null : new Vec3[]{mouth(), at}, 1.9, 24, 58, glow, 0).wet().through();
            }
            boss.crawl(new Vec3(at.x, boss.middle().y + GlowPit.ROOF, at.z), 0.34);
            if (t % 5 == 0) sounds(SoundEvents.SLIME_SQUISH, 2F, 0.5F + t * 0.03F);
        }

        @Override
        public void active(int t) {
            LivingEntity e0 = boss.nearest();
            Vec3 runs = e0 == null ? Vec3.ZERO : boss.speed(e0).multiply(1, 0, 1), heels = prey();
            if (runs.length() > 0.1) heels = heels.subtract(runs.normalize().scale(2.5));      // behind whoever runs, never on them
            Vec3 d = heels.subtract(at).multiply(1, 0, 1);
            double most = Math.min(Mth.clamp(d.length() * 0.16, 0.12, 0.72), 0.14 + t * 0.04);
            goes = goes.lerp(d.lengthSqr() < 0.01 ? Vec3.ZERO : d.normalize().scale(Math.min(most, d.length())), 0.34);
            at = boss.floor(boss.inside(at.add(goes), 0.4));
            Vec3 over = at.add(boss.position().subtract(at).multiply(1, 0, 1).normalize().scale(4));
            boss.crawl(new Vec3(over.x, boss.middle().y + GlowPit.ROOF, over.z), Mth.clamp(over.subtract(boss.position()).horizontalDistance() * 0.14, 0.42, 0.74));
            if (t % 7 == 0) sounds(SoundEvents.LAVA_EXTINGUISH, 1.6F, 0.7F);
            boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, at.add(0, 0.2, 0), 8, 0.6, 0.2);
            for (LivingEntity e : near(at.add(0, 1, 0), 1.5, -1)) if (boss.strike(e, 6, away(e, 0.3, 0.2))) taints(e);
            if (t % 14 == 3) ripples(at, 4.5);
            if (t % 5 != 0) return;
            boss.spreads(at, 1.7, GlowPit.wet(), 130);
            pool(at, 1.7, 130);
            BlockPos heap = waste(at.add(0, 0.5, 0), 1.7);
            if (heap != null) detonate(heap);
        }
    };

    /** It comes apart down the middle, and both of it run. */
    private final LairMove<Toxolotl> split = new LairMove<>(this, "split", 30, 10, 10, 10) {
        @Override
        public void start() {
            super.start();
            lets();
        }

        @Override
        public void windup(int t) {
            if (t % 6 == 0) boss.burst(new Mote(glow, 2.4F, 16), cling.place(shown.back), 24, 0.8, 0.2);
            if (t == 2) boss.say(SoundEvents.SLIME_BLOCK_BREAK, 3F, 0.3F);
        }

        @Override
        public void active(int t) {
            if (t != 0) return;
            entityData.set(HALF, true);
            boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, boss.position().add(0, 0.5, 0), 90, 1.2, 0.4);
            boss.say(SoundEvents.SLIME_DEATH, 4F, 0.4F);
            boss.shake(true);
        }
    };

    private final LairMove<Toxolotl> death = new LairMove<>(this, "death", 34, 60, 10, 0) {
        @Override
        public void windup(int t) {
            if (t == 0) lets();
            if (t % 8 == 0) {
                boss.say(SoundEvents.SLIME_BLOCK_STEP, 4F, 0.4F);
                boss.burst(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, cling.place(shown.back), 24, 1, 0.15);
            }
            if (t == 4) boss.say(SoundEvents.AXOLOTL_DEATH, 4F, 0.3F);
        }

        @Override
        public void active(int t) {
            if (t == 0) Field.pool(boss, boss.floor(boss.position()), 4, 66, glow, 0);
            if (t % 7 == 0) boss.burst(new Mote(glow, 2.4F, 16), boss.position().add(0, 0.4, 0), 14, 0.8, 0.1);
        }

        @Override
        public void recover(int t) {
            if (t != 8) return;
            boss.burst(new Mote(glow, 2.6F, 24), boss.position().add(0, 0.6, 0), 140, 0.8, 0.5);
            boss.say(SoundEvents.SLIME_DEATH, 5F, 0.3F);
            boss.end();
        }
    };

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HALF, false);
        entityData.define(HELD, new Quaternionf());
        entityData.define(GRIP, FLOOR);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(HALF, loose() || phaseIndex() > 0);
        setNoGravity(false);
        noPhysics = false;
    }

    static Toxolotl lay(net.minecraft.world.level.ServerLevelAccessor level, net.minecraft.core.BlockPos home) {
        return lay(Bosses.TOXOLOTL.get(), level, home);
    }
}
