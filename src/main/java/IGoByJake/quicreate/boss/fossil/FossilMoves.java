package IGoByJake.quicreate.boss.fossil;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.entity.GroundSpike;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Everything the Captive Fossil does, and how it picks: one way with its face on, another without. */
final class FossilMoves {
    private final FossilBoss boss;
    final Move wake, bite, bellow, charge, flip, toss, breath, kick, tail, flinch, rampage, crash, shatter, gore, gallop, barrel, tumble, dive, shrug, barge, stamp, death;
    /** What it has done on foot since it last ran. */
    private int stood;

    FossilMoves(FossilBoss boss) {
        this.boss = boss;
        wake = new Wake();
        bite = new Bite();
        bellow = new Bellow();
        charge = new Charge();
        flip = new Flip();
        toss = new Catch();
        breath = new Breath();
        kick = new Kick();
        tail = new Tail();
        flinch = new Flinch();
        rampage = new Rampage();
        crash = new Crash();
        shatter = new Shatter();
        gore = new Gore();
        gallop = new Gallop();
        barrel = new Barrel();
        tumble = new Tumble();
        dive = new Dive();
        shrug = new Shrug();
        barge = new Barge();
        stamp = new Stamp();
        death = new Death();
    }

    List<BossMove<?>> all() {
        return List.of(wake, bite, bellow, charge, flip, toss, breath, kick, tail, flinch, rampage, crash, shatter, gore, gallop, barrel, tumble, dive, shrug, barge, stamp, death);
    }

    @Nullable
    BossMove<?> next() {
        LivingEntity e = boss.nearest();
        if (e == null) return null;
        double far = e.position().subtract(boss.position()).horizontalDistance();
        float gap = Math.abs(boss.gap(e.position()));
        boolean before = gap < 55, behind = gap > 115;
        List<BossMove<?>> can = new ArrayList<>();
        add(can, kick, behind && far < 5.5 ? 8 : 0);
        add(can, tail, gap > 85 && far < 7 ? 7 : 0);
        add(can, barge, gap > 45 && gap < 140 && far < 6.5 ? 13 : 0);
        if (boss.hasFace()) {
            add(can, bite, before && far < 9 ? 8 : 2);
            add(can, flip, before && far < 7 ? 6 : 0);
            add(can, bellow, far > 6 ? 7 : 2);
            add(can, breath, far > 4 && far < 17 ? 6 : 0);
            add(can, stamp, far < 13 ? 5 : 1);
        } else {
            // it runs; if nobody stops it, it comes through the middle; then a blow or two on foot, and off again
            boolean last = boss.phaseIndex() == 2;
            if (boss.lastMove().equals("gallop")) {
                stood = 0;
                return barrel;
            }
            if (stood >= (last ? 1 : 2) || far > 13) {
                stood = 0;
                return gallop;
            }
            stood++;
            add(can, gore, before && far < 11 ? 7 : 1);
            add(can, stamp, far < 13 ? 4 : 0);
            add(can, dive, last ? 6 : 0);
            add(can, barrel, far > 8 ? 5 : 0);
        }
        return can.isEmpty() ? null : can.get(boss.getRandom().nextInt(can.size()));
    }

    private void add(List<BossMove<?>> to, BossMove<?> move, int times) {
        if (times > 0) times = (int) Math.max(1, times * 2.5 * boss.fresh(move.id));
        for (int i = 0; i < times; i++) to.add(move);
    }

    abstract class Move extends BossMove<FossilBoss> {
        Move(String id, int windup, int active, int recover) {
            super(FossilMoves.this.boss, id, windup, active, recover);
        }

        @Override
        public void start() {
            boss.pain = 0;
        }

        @Override
        public int rest() {
            return boss.hasFace() ? 6 : 5 - boss.phaseIndex();
        }

        Vec3 prey() {
            LivingEntity e = boss.nearest();
            return e == null ? boss.position().add(boss.forward().scale(6)) : e.position();
        }

        void warn(Vec3 at, double radius, int ticks) {
            IGoByJake.quicreate.boss.entity.Field.warn(boss, new Vec3(at.x, boss.ground(at.x, at.z, boss.middle().y), at.z), radius, ticks);
        }

        /** Where they will be in so many ticks. */
        Vec3 preyIn(double ticks) {
            LivingEntity e = boss.nearest();
            return e == null ? prey() : boss.inside(boss.ahead(e, ticks), 0.5);
        }

        /** A strip along the way it will come; it is off when the strip is full. */
        void lane(Vec3 from, Vec3 way, double far, double wide, int ticks, double speed) {
            Vec3 a = new Vec3(from.x, boss.ground(from.x, from.z, boss.middle().y), from.z);
            IGoByJake.quicreate.boss.entity.Field.lane(boss, a, a.add(way.multiply(1, 0, 1).normalize().scale(far)), wide, ticks, speed);
        }

        Vec3 toward(Vec3 at) {
            Vec3 d = at.subtract(boss.position()).multiply(1, 0, 1);
            return d.lengthSqr() < 0.01 ? boss.forward() : d.normalize();
        }

        double far() {
            return prey().subtract(boss.position()).horizontalDistance();
        }

        /** Everyone in front of its shoulders, within reach and this close to straight ahead (1 = dead ahead). */
        List<LivingEntity> ahead(double reach, double cone) {
            List<LivingEntity> all = new ArrayList<>();
            Vec3 from = boss.gait.now.chest;
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
                double far = d.length();
                if (far < reach && Math.abs(e.getY() - boss.getY()) < 3.2 && (far < 1 || d.scale(1 / far).dot(boss.forward()) > cone)) all.add(e);
            }
            return all;
        }

        Vec3 away(LivingEntity e, double flat, double up) {
            Vec3 d = e.position().subtract(boss.position()).multiply(1, 0, 1);
            return (d.lengthSqr() < 0.01 ? boss.forward() : d.normalize()).scale(flat).add(0, up, 0);
        }

        /** Runs into whoever is in front of it. */
        void trample(float damage, double push, double up) {
            AABB front = AABB.ofSize(boss.gait.now.chest.add(boss.forward().scale(1.9)).add(0, -1, 0), 2.7, 3.4, 2.7);
            for (LivingEntity e : boss.challengers()) if (front.intersects(e.getBoundingBox())) boss.strike(e, damage, boss.forward().scale(push).add(0, up, 0));
        }

        void dust(Vec3 at, int n, double spread) {
            boss.burst(boss.soil(), new Vec3(at.x, boss.getY() + 0.15, at.z), n, spread, 0.2);
        }

        @Override
        public void stop() {
            boss.stopFlying();
        }
    }

    // ------------------------------------------------------------------ with its face on

    /** The amber lights under the heap, and bone after bone finds its place. */
    private final class Wake extends Move {
        Wake() {
            super("wake", 64, 34, 16);
        }

        @Override
        public void windup(int t) {
            if (t % 5 == 0) boss.say(SoundEvents.BONE_BLOCK_PLACE, 2.5F, 0.45F + t * 0.006F);
            if (t % 12 == 0) boss.shake(false);
            if (t % 3 == 0) dust(boss.position(), 16, 2);
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFB04A, 1.4F, 12), boss.position().add(0, 0.6, 0), 3, 1, 0.02);
        }

        @Override
        public void active(int t) {
            if (t == 3) boss.roar(1);
            if (t > 2 && t < 28 && t % 4 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 20, 1, 0.8);
        }
    }

    /** Steps up, opens wide, holds it, and shuts. The holding is your chance. */
    private final class Bite extends Move {
        private Vec3 way = Vec3.ZERO;

        Bite() {
            super("bite", 28, 10, 14);
        }

        @Override
        public void windup(int t) {
            if (t < 14) {
                if (far() > 4.8) boss.run(prey(), 0.34, 6);
                else if (far() < 3.4) boss.back(prey(), 0.2, 6);
                else boss.turnTo(prey(), 5.5F);
                boss.lookAt = prey();
            } else boss.turnTo(boss.position().add(way.scale(5)), 5);
            if (t == 14) {
                way = toward(preyIn(12));
                warn(boss.position().add(way.scale(5)), 1.8, 18);
            }
            if (t == 6) boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 0.45F);
        }

        @Override
        public void active(int t) {
            if (t == 0) boss.dash(boss.forward().scale(0.5));
            if (t != FossilPoses.SNAP) return;
            boss.say(SoundEvents.EVOKER_FANGS_ATTACK, 3F, 0.5F);
            boss.burst(ParticleTypes.CRIT, boss.gait.now.head.add(boss.gait.now.headWay.scale(1.6)), 16, 0.4, 0.3);
            for (LivingEntity e : ahead(5.0, 0.55)) boss.strike(e, 13, away(e, 0.6, 0.25));
        }
    }

    /** Roars with everything open, and then comes. */
    private final class Bellow extends Move {
        Bellow() {
            super("bellow", 14, 32, 1);
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 5);
            boss.lookAt = prey();
        }

        @Override
        public void active(int t) {
            boss.turnTo(prey(), 2.5F);
            boss.lookAt = prey();
            if (t == 0) boss.roar(1.05F);
            if (t % 5 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 10, 0.6, 0.6);
            if (t % 8 == 4) dust(boss.gait.now.foot[(t / 8) % 2], 14, 0.5);
            if (t < 12) for (LivingEntity e : ahead(5.5, 0.3)) if (t % 6 == 5) boss.strike(e, 2, away(e, 0.9, 0.2));
        }

        @Override
        public void recover(int t) {
            boss.startMove(charge);
        }
    }

    /** Horns down. With its eyes open it turns off before the wall. */
    private final class Charge extends Move {
        private Vec3 way = Vec3.ZERO, from = Vec3.ZERO;

        Charge() {
            super("charge", 26, 50, 12);
        }

        @Override
        public void windup(int t) {
            if (t < 12) boss.turnTo(prey(), 7);
            if (t == 12) {                                         // from here on it goes where the crosses are
                way = toward(preyIn(20));
                from = boss.position();
                lane(from.add(way.scale(3)), way, 24, 2.6, 14, 0.8);
            }
            if (t >= 12) {
                boss.turnTo(boss.position().add(way.scale(6)), 7);
                boss.dash(way.scale(-0.05));                      // leans back into it first
            }
        }

        @Override
        public void active(int t) {
            boss.run(from.add(way.scale(60)), 0.86, 1);
            if (t % 3 == 0) dust(boss.gait.now.hips, 12, 0.9);
            trample(11, 1.6, 0.6);
            boolean edge = boss.position().subtract(boss.middle()).horizontalDistance() > FossilBoss.ARENA - 4 && boss.position().subtract(boss.middle()).dot(boss.forward()) > 0;
            if (t > 8 && (edge || boss.wallAhead(4) != null) || boss.position().subtract(from).horizontalDistance() > 26) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.run(boss.middle(), 0.16, 4.5);
            if (t < 8) dust(boss.position(), 12, 1);
        }
    }

    /** Horns under you, and up. */
    private final class Flip extends Move {
        private Vec3 way = Vec3.ZERO;

        Flip() {
            super("flip", 24, 12, 8);
        }

        @Override
        public void start() {
            super.start();
            boss.tossed = null;
        }

        @Override
        public void windup(int t) {
            if (t < 10) {
                if (far() > 4.4) boss.run(prey(), 0.32, 6);
                else if (far() < 3) boss.back(prey(), 0.18, 6);
                else boss.turnTo(prey(), 6);
            } else boss.turnTo(boss.position().add(way.scale(5)), 5);
            if (t % 5 == 0) dust(boss.gait.now.head, 8, 0.5);
            if (t == 10) {
                way = toward(prey());
                warn(boss.position().add(way.scale(4.8)), 1.8, 17);
            }
            if (t == 4) boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 0.6F);
        }

        @Override
        public void active(int t) {
            if (t == 1) boss.dash(boss.forward().scale(0.45));
            if (t != FossilPoses.SCOOP - 1) return;
            boss.say(SoundEvents.GOAT_LONG_JUMP, 3F, 0.4F);
            dust(boss.gait.now.head, 40, 0.8);
            for (LivingEntity e : ahead(5.4, 0.35)) {
                if (FossilBoss.guards(e, boss.position())) {                                      // a shield sends you back instead of up
                    IGoByJake.quicreate.boss.entity.Harm.shove(e, away(e, 1.5, 0.4));
                    boss.say(SoundEvents.SHIELD_BLOCK, 2F, 0.6F);
                } else if (boss.strike(e, 5, boss.forward().scale(0.12).add(0, 1.3, 0))) boss.tossed = e;
            }
        }

        @Override
        public void recover(int t) {
            if (boss.tossed != null) boss.startMove(toss);
        }
    }

    /** It stands under whoever it threw with its mouth open. Strike the amber on the way down. */
    private final class Catch extends Move {
        Catch() {
            super("catch", 5, 80, 12);                 // on Mars they are up there for a good while; it is over as soon as they are down
        }

        @Override
        public void windup(int t) {
            follow();
        }

        @Override
        public void active(int t) {
            LivingEntity e = boss.tossed;
            if (e == null || e.isRemoved() || !e.isAlive() || t > 8 && e.onGround()) {
                boss.nextStage();
                return;
            }
            Vec3 mouth = follow();
            if (t % 9 == 0) boss.say(SoundEvents.RAVAGER_AMBIENT, 2F, 0.7F);
            if (t % 4 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 6, 0.35, 1.2);
            Vec3 d = e.position().subtract(mouth);
            if (e.getDeltaMovement().y > 0 && t < 40 || d.horizontalDistance() > 1.9 || d.y > 0.5 || d.y < -2.5) return;
            e.fallDistance = 0;
            boss.strike(e, 15, boss.forward().scale(1.1).add(0, 0.45, 0));
            boss.say(SoundEvents.EVOKER_FANGS_ATTACK, 4F, 0.4F);
            boss.shake(false);
            boss.nextStage();
        }

        private Vec3 follow() {
            Vec3 mouth = boss.gait.now.head.add(boss.gait.now.headWay.scale(0.7));
            if (boss.tossed != null) {
                Vec3 off = boss.tossed.position().subtract(mouth).multiply(1, 0, 1);
                if (off.length() > 0.5) boss.dash(off.normalize().scale(Math.min(0.24, off.length() * 0.2)));
            }
            return mouth;
        }

        @Override
        public void stop() {
            super.stop();
            boss.tossed = null;
        }
    }

    /**
     * Draws a long breath, then blows the dust of ages out, head going from one side all the way over to the other. It throws
     * whoever it catches right across the hall, and where it passes over the floor the old bones under it stand up.
     */
    private final class Breath extends Move {
        Breath() {
            super("breath", 30, 44, 12);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.getRandom().nextBoolean() ? 1 : -1);
        }

        @Override
        public void windup(int t) {
            if (t < 22) {
                boss.turnTo(prey(), 6);
                boss.lookAt = prey();
            }
            if (t % 10 == 2) boss.say(SoundEvents.PHANTOM_FLAP, 4F, 0.4F);
        }

        @Override
        public void active(int t) {
            Vec3 mouth = boss.gait.now.head.add(boss.gait.now.headWay.scale(1.4)), way = boss.gait.now.headWay.multiply(1, 0, 1).normalize();
            boss.turnTo(prey(), 1.6F);
            if (t % 7 == 0) boss.say(SoundEvents.ENDER_DRAGON_FLAP, 4F, 0.5F);
            if (t % 12 == 0) boss.say(SoundEvents.RAVAGER_ROAR, 2F, 0.4F);
            if (boss.level() instanceof net.minecraft.server.level.ServerLevel l) for (int i = 0; i < 16; i++) {
                Vec3 v = way.yRot((boss.getRandom().nextFloat() - 0.5F) * 0.42F).add(0, -0.1 + boss.getRandom().nextDouble() * 0.16, 0);
                if (i % 2 == 0) l.sendParticles(new IGoByJake.quicreate.boss.entity.Mote(i % 4 == 0 ? 0xDACFA3 : 0xB98A3C, 4.5F, 14), mouth.x, mouth.y, mouth.z, 0, v.x, v.y, v.z, 1.1 + boss.getRandom().nextDouble() * 0.4);
                else l.sendParticles(new IGoByJake.quicreate.boss.entity.Mote(i % 3 == 0 ? 0xE8DCC0 : 0xCDB98A, 2.6F, 14), mouth.x, mouth.y, mouth.z, 0, v.x, v.y, v.z, 0.9 + boss.getRandom().nextDouble() * 0.5);
            }
            if (t % 3 == 0) {
                Vec3 at = boss.position().add(way.scale(6 + t / 3 % 3 * 3.6));
                if (at.subtract(boss.middle()).horizontalDistance() < FossilBoss.ARENA) GroundSpike.raise(boss, GroundSpike.RIB, at, way, 15, 1.7F);
            }
            if (t % 4 != 0) return;
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().add(0, 1, 0).subtract(mouth), flat = d.multiply(1, 0, 1);
                double far = flat.length();
                if (far > 16 || far > 1 && flat.scale(1 / far).dot(way) < 0.93) continue;
                if (boss.level().clip(new ClipContext(mouth, e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss)).getType() != HitResult.Type.MISS) continue;
                e.invulnerableTime = 0;
                boss.strike(e, 4, flat.normalize().scale(1.25).add(0, 0.32, 0));
            }
        }
    }

    private final class Kick extends Move {
        Kick() {
            super("kick", 13, 9, 10);
        }

        @Override
        public void windup(int t) {
            if (t == 1) {
                boss.say(SoundEvents.RAVAGER_AMBIENT, 2F, 0.8F);
                warn(boss.gait.now.hips.add(boss.gait.now.hindWay.multiply(1, 0, 1).normalize().scale(-2.6)), 1.8, 12);
            }
        }

        @Override
        public void active(int t) {
            if (t != 4) return;
            boss.say(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 3F, 0.5F);
            Vec3 hips = boss.gait.now.hips, back = boss.gait.now.hindWay.multiply(1, 0, 1).normalize().scale(-1);
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(hips).multiply(1, 0, 1);
                if (d.length() < 4.4 && d.normalize().dot(back) > 0.4) boss.strike(e, 9, back.scale(1.3).add(0, 0.5, 0));
            }
        }

        @Override
        public int rest() {
            return 12;
        }
    }

    /** Swings its hips out and lets the tail follow. */
    private final class Tail extends Move {
        Tail() {
            super("tail", 14, 14, 12);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.gap(prey()) > 0 ? 1 : -1);
        }

        @Override
        public void windup(int t) {
            Vec3 hips = boss.gait.now.hips;
            if (t == 1) IGoByJake.quicreate.boss.entity.Field.fan(boss, new Vec3(hips.x, boss.ground(hips.x, hips.z, boss.middle().y), hips.z), boss.gait.now.hindWay.multiply(1, 0, 1).normalize().scale(-1), 80, 6.4, 16).turns(-boss.side());
        }

        @Override
        public void active(int t) {
            if (t == 1) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.4F);
            if (t != 5) return;
            Vec3 back = boss.gait.now.hindWay.multiply(1, 0, 1).normalize().scale(-1), hips = boss.gait.now.hips;
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(hips).multiply(1, 0, 1);
                if (d.length() < 6.6 && (d.length() < 1 || d.normalize().dot(back) > 0.1) && e.getY() < boss.getY() + 1.7 && boss.strike(e, 8, Vec3.ZERO)) boss.sends(e, boss.landing(e), 0.55);
            }
        }

        @Override
        public int rest() {
            return 14;
        }
    }

    // ------------------------------------------------------------------ the wall

    private final class Flinch extends Move {
        Flinch() {
            super("flinch", 3, 24, 1);
        }

        @Override
        public void active(int t) {
            if (t % 4 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 8, 0.7, 0.7);
            if (t % 8 == 0) boss.say(SoundEvents.RAVAGER_HURT, 3F, 0.5F);
            if (t > 8) boss.turnTo(prey(), 5);
        }

        @Override
        public void recover(int t) {
            boss.startMove(rampage);
        }
    }

    /** Blind with it. It follows you for a moment and then only goes straight, until there is a wall. */
    private final class Rampage extends Move {
        private Vec3 to = Vec3.ZERO;

        Rampage() {
            super("rampage", 5, 170, 1);
        }

        @Override
        public void active(int t) {
            if (t < 16) to = boss.position().add(prey().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(60));
            boss.run(to, 0.86, t < 16 ? 4.5 : 0.8);
            if (t % 6 == 0) boss.say(SoundEvents.RAVAGER_STEP, 3F, 0.45F);
            if (t % 14 == 0) boss.say(SoundEvents.RAVAGER_HURT, 3F, 0.6F);
            if (t % 3 == 0) dust(boss.position(), 14, 0.9);
            trample(9, 1.6, 0.6);
            Vec3 wall = boss.pace() > 0.3 ? boss.wallAhead(3.4) : null;
            if (wall != null) hit(wall);
        }

        private void hit(Vec3 wall) {
            boss.breach(wall);
            boss.startMove(crash);
        }

        /** Out of road, whatever was in the way: that is a wall too. */
        @Override
        public void recover(int t) {
            hit(boss.gait.now.head.add(boss.forward().scale(2)));
        }
    }

    private final class Crash extends Move {
        Crash() {
            super("crash", 6, FossilBoss.STUN, 22);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.getRandom().nextBoolean() ? 1 : -1);
            boss.crack();
        }

        @Override
        public void active(int t) {
            if (t == 6) {
                boss.shake(true);
                dust(boss.position(), 70, 2);
                boss.say(SoundEvents.GENERIC_EXPLODE, 1.5F, 0.7F);
            }
            if (t % 20 == 10) boss.say(SoundEvents.RAVAGER_STUNNED, 2F, 0.6F);
            if (t == 70 && boss.cracks() >= FossilBoss.WALLS) boss.startMove(shatter);
            else if (t > 20 && boss.comesRound()) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.dash(boss.forward().scale(-0.12));
        }
    }

    /** It gets up, and its face does not. */
    private final class Shatter extends Move {
        Shatter() {
            super("shatter", 24, 34, 14);
        }

        @Override
        public void windup(int t) {
            if (t % 4 == 0) {
                boss.say(SoundEvents.BONE_BLOCK_BREAK, 2.5F, 0.4F + t * 0.02F);
                boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFB04A, 1.4F, 12), boss.gait.now.head.add(boss.gait.now.headWay), 14, 1, 0.06);
            }
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.loseFace();
                boss.roar(0.8F);
                for (LivingEntity e : boss.challengers()) if (e.distanceTo(boss) < 8) boss.strike(e, 5, away(e, 1.3, 0.5));
            }
            if (t % 4 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 18, 1, 0.8);
        }

        @Override
        public void recover(int t) {
            if (t == 12) boss.setPhase(1);
        }
    }

    // ------------------------------------------------------------------ without it

    /** What is left of its horns: three thrusts, each from the other side. */
    private final class Gore extends Move {
        private Vec3 way = Vec3.ZERO;

        Gore() {
            super("gore", 14, FossilPoses.THRUST * 3, 14);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.getRandom().nextBoolean() ? 1 : -1);
        }

        @Override
        public void windup(int t) {
            if (far() > 5.5) boss.run(prey(), 0.5, 8);
            else boss.turnTo(prey(), 8);
        }

        @Override
        public void active(int t) {
            int k = t % FossilPoses.THRUST;
            if (k < 7) {
                if (far() > 5.5) boss.run(prey(), 0.5, 9);
                else if (far() < 3.2) boss.back(prey(), 0.22, 9);
                else boss.turnTo(prey(), 9);
            } else boss.turnTo(boss.position().add(way.scale(5)), 9);
            if (k == 7) {
                way = toward(t / FossilPoses.THRUST == 1 ? preyIn(9) : prey());
                warn(boss.position().add(way.scale(4.6)), 1.8, 8);
            }
            if (k == 12) {
                boss.dash(way.scale(0.75));
                boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F);
            }
            if (k == 15) for (LivingEntity e : ahead(4.9, 0.5)) boss.strike(e, 8, away(e, 0.7, 0.3));
        }
    }

    /** Round the hall at a gallop, along the wall, while the old bones come up through the middle of the floor. */
    private final class Gallop extends Move {
        /** Inside this the floor is spikes; outside it is the beast. */
        private static final double INNER = 16.4;
        private double at;

        Gallop() {
            super("gallop", 26, 270, 1);
        }

        @Override
        public void start() {
            super.start();
            Vec3 out = boss.position().subtract(boss.middle());
            boss.side(out.cross(boss.forward()).y > 0 ? -1 : 1);
            at = 18.6;
        }

        private double speed() {
            return boss.phaseIndex() == 2 ? 0.86 : 0.76;
        }

        private double angle() {
            Vec3 out = boss.position().subtract(boss.middle()).multiply(1, 0, 1);
            return Math.toRadians(Gait.yawOf(out.lengthSqr() < 0.1 ? boss.forward() : out));
        }

        private Vec3 track(double a) {
            return boss.middle().add(new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(at));
        }

        private void round(double speed) {
            double want = Mth.clamp(prey().subtract(boss.middle()).horizontalDistance(), 18.2, 19.4);
            at += Mth.clamp(want - at, -0.05, 0.05);
            boss.run(track(angle() + boss.side() * 0.4), speed, 9);
        }

        @Override
        public void windup(int t) {
            round(0.4);
            if (t == 2) boss.roar(0.9F);
            if (t > 10) spikes(t);
        }

        @Override
        public void active(int t) {
            round(speed());
            trample(12, 1.3, 0.6);
            if (t % 3 == 0) dust(boss.position(), 8, 0.9);
            if (t % 4 == 0) {                                      // a string of crosses runs ahead of it
                double r = Math.max(10, boss.position().subtract(boss.middle()).horizontalDistance());
                warn(track(angle() + boss.side() * (speed() * 18 + 2) / r), 1.5, 18);
            }
            spikes(t);
        }

        /** The floor is laid out in cells, and they come up a quarter at a time, turn about: it is all dangerous, but never all at once. */
        private void spikes(int t) {
            if (t % 11 != 0) return;
            int set = t / 11 % 4;
            for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) {
                if (((i & 1) + (j & 1) * 2) != set) continue;
                Vec3 p = boss.middle().add(i * 2.7 + jitter(i, j, t), 0, j * 2.7 + jitter(j, i, t + 5));
                if (p.subtract(boss.middle()).horizontalDistance() < INNER) spike(p, 1.75F);
            }
            for (LivingEntity e : boss.rivals()) {                 // and one for each of them, in there or in a hole in the wall
                double r = e.position().subtract(boss.middle()).horizontalDistance();
                if (r < INNER + 0.6 || r > 21.2) spike(boss.ahead(e, 16), 1.5F);
            }
        }

        private double jitter(int i, int j, int t) {
            return (Math.floorMod(i * 31 + j * 17 + t * 7, 11) / 10.0 - 0.5) * 0.9;
        }

        private void spike(Vec3 p, float size) {
            if (!boss.level().getBlockState(BlockPos.containing(p.x, boss.middle().y + 0.5, p.z)).getCollisionShape(boss.level(), BlockPos.containing(p.x, boss.middle().y + 0.5, p.z)).isEmpty()) return;
            GroundSpike.raise(boss, GroundSpike.RIB, p, Gait.forward(boss.getRandom().nextInt(360)), 22, size + boss.getRandom().nextFloat() * 0.3F);
        }

        @Override
        public int rest() {
            return 0;
        }
    }

    /** Nobody stopped it: it turns in and comes straight through the middle, over you if you let it. */
    private final class Barrel extends Move {
        private Vec3 way = Vec3.ZERO;

        Barrel() {
            super("barrel", 28, 70, 12);
        }

        @Override
        public void windup(int t) {
            if (t < 14) boss.turnTo(prey(), 9);
            if (t == 4) boss.roar(1.1F);
            if (t == 14) {
                way = toward(preyIn(24));
                lane(boss.position().add(way.scale(2)), way, Math.min(34, far() + 12), 2.6, 14, 0.9);
            }
            if (t >= 14) boss.turnTo(boss.position().add(way.scale(6)), 9);
        }

        @Override
        public void active(int t) {
            boss.run(boss.position().add(way.scale(20)), 1.0, 1);
            trample(14, 1.5, 0.7);
            if (t % 2 == 0) dust(boss.position(), 10, 0.9);
            Vec3 out = boss.position().subtract(boss.middle()).multiply(1, 0, 1);
            if (t > 8 && out.length() > FossilBoss.ARENA - 4 && out.dot(way) > 0) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.run(boss.middle(), 0.2, 6);
        }
    }

    /** Struck in the amber at full tilt: the legs go, it ploughs along the floor on its side, and lies there. */
    private final class Tumble extends Move {
        Tumble() {
            super("tumble", 16, FossilBoss.STUN, 22);
        }

        @Override
        public void start() {
            super.start();
            boss.say(SoundEvents.AMETHYST_BLOCK_BREAK, 4F, 0.6F);
            boss.say(SoundEvents.RAVAGER_STUNNED, 4F, 0.5F);
            boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 40, 1, 0.8);
            boss.dash(boss.forward().scale(1.5));
        }

        @Override
        public void windup(int t) {
            if (t < 12) boss.dash(boss.forward().scale(0.9 * (1 - t / 12.0)));
            dust(boss.position(), 26, 1.6);
            if (t == 7) {
                boss.shake(true);
                boss.say(SoundEvents.GENERIC_EXPLODE, 2F, 0.6F);
            }
        }

        @Override
        public void active(int t) {
            if (boss.comesRound()) boss.nextStage();
            if (t % 7 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 5, 0.3, 0.6);
        }
    }

    /**
     * A run, a leap as high as the roof allows, and down where the cross is, so hard that it falls to pieces and the bones
     * under the floor stand up round it. While it lies there it can be hit. Then it bursts out of its own heap.
     */
    private final class Dive extends Move {
        private Vec3 way = Vec3.ZERO, from = Vec3.ZERO, to = Vec3.ZERO;

        Dive() {
            super("dive", 38, FossilPoses.LIES + 14, 18);
        }

        @Override
        public void windup(int t) {
            if (t < 16) {
                if (far() < 9) boss.back(prey(), 0.34, 8);         // makes room for its run
                else boss.turnTo(prey(), 8);
            }
            if (t == 4) boss.roar(1.2F);
            if (t == 16) {
                way = toward(prey());
                to = boss.inside(preyIn(26), 3);
                warn(to, 3.8, 22 + FossilPoses.FLIES);
            }
            if (t >= 16) boss.run(boss.position().add(way.scale(8)), 0.6, 8);
            if (t % 4 == 0) dust(boss.position(), 8, 0.8);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                from = boss.position();
                boss.say(SoundEvents.RAVAGER_ROAR, 3F, 0.8F);
                boss.say(SoundEvents.GOAT_LONG_JUMP, 4F, 0.4F);
                dust(from, 40, 1.4);
            }
            if (t < FossilPoses.FLIES) {
                boss.arc(from, to, (t + 1.0) / FossilPoses.FLIES, 8.5);
                boss.burst(ParticleTypes.WHITE_ASH, boss.gait.now.chest, 6, 1, 0.02);
                return;
            }
            boss.dash(Vec3.ZERO);
            if (t == FossilPoses.FLIES) {
                boss.lands();
                boss.shake(true);
                boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.6F);
                boss.say(SoundEvents.BONE_BLOCK_BREAK, 4F, 0.4F);
                dust(to, 160, 2.6);
                boss.burst(FossilBoss.bone(), to.add(0, 0.6, 0), 120, 1.8, 0.4);
                for (LivingEntity e : boss.challengers()) if (e.position().subtract(to).horizontalDistance() < 3.9 && Math.abs(e.getY() - boss.getY()) < 3) boss.strike(e, 13, away(e, 0.9, 0.6));
                spires(4.6, 9, 15);
                spires(7.6, 13, 23);
                if (boss.phaseIndex() == 2) spires(10.6, 17, 31);
            }
            int left = FossilPoses.LIES - t;                       // how long until it is up again
            if (left > 0 && left % 9 == 0) boss.say(SoundEvents.BONE_BLOCK_PLACE, 2F, 0.6F);
            if (left == 18) warn(boss.position(), 3, 18);
            if (left != 0) return;
            boss.roar(1.1F);
            dust(boss.position(), 120, 2);
            boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 30, 1, 0.9);
            for (LivingEntity e : boss.challengers()) if (e.position().subtract(boss.position()).horizontalDistance() < 3.3 && Math.abs(e.getY() - boss.getY()) < 3) boss.strike(e, 9, away(e, 0.9, 0.7));
        }

        /** A ring of them, with a gap at every other place to go through. */
        private void spires(double r, int n, int wait) {
            double turn = boss.getRandom().nextDouble() * 360;
            for (int i = 0; i < n; i++) {
                Vec3 out = Gait.forward(turn + i * 360.0 / n);
                GroundSpike.raise(boss, GroundSpike.RIB, to.add(out.scale(r)), out, wait, 1.9F);
            }
        }

        @Override
        public void stop() {
            boss.lands();
            super.stop();
        }
    }

    /** You run round it, and all of that comes at you sideways: shoulder, hip and the whole wall of its ribs. You end up in front of it. */
    private final class Barge extends Move {
        private Vec3 way = Vec3.ZERO;
        private boolean met;

        Barge() {
            super("barge", 11, 8, 6);
        }

        @Override
        public void start() {
            super.start();
            met = false;
            boss.side(boss.gap(prey()) > 0 ? 1 : -1);
            boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 1.1F);
        }

        @Override
        public void windup(int t) {
            if (t == 2) {
                Vec3 l = new Vec3(boss.forward().z, 0, -boss.forward().x), d = preyIn(8).subtract(boss.position());
                way = l.scale(d.dot(l) >= 0 ? 1 : -1);
                lane(boss.position().add(way.scale(0.6)), way, 5.4, 5.4, 9, 1);
            }
            if (t > 2) boss.dash(way.scale(-0.05));
        }

        @Override
        public void active(int t) {
            if (t < 5) boss.dash(way.scale(0.78));
            if (t == 0) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.4F);
            if (t > 5) return;
            Vec3 a = boss.gait.now.chest, b = boss.gait.now.hips;
            dust(boss.position(), 12, 1.6);
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(a.lerp(b, 0.5)).multiply(1, 0, 1);
                double out = d.dot(way), along = Math.abs(d.dot(boss.forward()));
                if (out < -0.6 || out > 3.2 || along > 3.4 || Math.abs(e.getY() - boss.getY()) > 3 || !boss.strike(e, 8, Vec3.ZERO)) continue;
                boss.sends(e, boss.landing(e), 0.6);
                if (!met) boss.say(SoundEvents.GOAT_RAM_IMPACT, 4F, 0.6F);
                met = true;
            }
        }

        @Override
        public void recover(int t) {
            if (t == 3 && met) boss.startMove(boss.hasFace() ? bellow : gore);
        }
    }

    /** Throws its whole weight from one side to the other, horns, hips and tail. It hurts nobody; whoever stood close is a long way off. */
    private final class Shrug extends Move {
        Shrug() {
            super("shrug", 5, 9, 5);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.gap(prey()) > 0 ? 1 : -1);
            boss.say(SoundEvents.RAVAGER_AMBIENT, 3F, 0.7F);
        }

        @Override
        public void active(int t) {
            if (t != 2) return;
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 3F, 0.4F);
            boss.say(SoundEvents.GOAT_RAM_IMPACT, 3F, 0.5F);
            dust(boss.position(), 60, 2.4);
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(boss.gait.now.chest.lerp(boss.gait.now.hips, 0.4)).multiply(1, 0, 1);
                if (d.length() < 7.5 && Math.abs(e.getY() - boss.getY()) < 5) boss.shove(e, 0.45);
            }
        }

        @Override
        public int rest() {
            return 2;
        }
    }

    /** Up on its hind legs and down with all of its weight: the ground runs away from it in rings, and has to be jumped. */
    private final class Stamp extends Move {
        Stamp() {
            super("stamp", 20, 26, 10);
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 5);
            if (t == 2) boss.say(SoundEvents.RAVAGER_ROAR, 3F, 0.7F);
            if (t == 6) warn(boss.position().add(boss.forward().scale(2.4)), 2.6, 17);
        }

        @Override
        public void active(int t) {
            if (t != 3 && t != 16) return;
            Vec3 at = boss.position().add(boss.forward().scale(2));
            boss.shake(true);
            boss.say(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.6F);
            dust(at, 90, 2.2);
            IGoByJake.quicreate.boss.entity.Field.ripple(boss, at, 17, 32, 0xFFB52E, 7);
            if (t == 3) for (LivingEntity e : boss.challengers()) if (e.position().subtract(at).horizontalDistance() < 3.4 && Math.abs(e.getY() - boss.getY()) < 3) boss.strike(e, 10, away(e, 1.3, 0.5));
        }
    }

    /** The amber gives out, and not quietly: it is thrown about by its own fire, flies to pieces, and the pieces come down in a heap. */
    private final class Death extends Move {
        Death() {
            super("death", 34, FossilPoses.BURSTS + 86, 34);
        }

        @Override
        public void windup(int t) {
            if (t == 2) boss.say(SoundEvents.RAVAGER_ROAR, 4F, 0.4F);
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFF9A2A, 2F, 12), boss.throat(), 3, 0.3, 0.04);
            if (t % 6 == 0) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.throat(), 14, 0.7 + t * 0.02, 0.9);
        }

        @Override
        public void active(int t) {
            if (t < FossilPoses.BURSTS) {
                boss.turnTo(boss.position().add(boss.forward().yRot((t / 16 % 2 == 0 ? 1 : -1) * 1.4F)), 9);
                boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFF9A2A, 2F, 12), boss.throat(), 5, 0.4, 0.06);
                if (t % 15 == 6) {                                 // a string goes, and a piece of it with that
                    Vec3 at = t % 30 < 15 ? boss.gait.now.chest : boss.gait.now.hips;
                    boss.burst(ParticleTypes.EXPLOSION, at, 2, 0.6, 0);
                    boss.burst(FossilBoss.bone(), at, 70, 1, 0.5);
                    boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), at, 26, 1.1, 0.9);
                    boss.say(SoundEvents.GENERIC_EXPLODE, 2F, 1.1F);
                    boss.say(SoundEvents.AMETHYST_BLOCK_BREAK, 4F, 0.5F + t * 0.008F);
                    boss.shake(false);
                    boss.dash(boss.forward().yRot(boss.getRandom().nextFloat() * 6.28F).scale(0.45));
                }
                if (t % 11 == 0) boss.say(SoundEvents.RAVAGER_HURT, 4F, 0.4F);
                return;
            }
            if (t == FossilPoses.BURSTS) {
                Vec3 at = boss.gait.now.chest;
                boss.shake(true);
                boss.burst(ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
                boss.burst(ParticleTypes.FLASH, at, 1, 0, 0);
                for (int i = 0; i < 4; i++) boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), at, 40, 0.8 + i * 0.5, 0.4 + i * 0.4);
                boss.burst(FossilBoss.bone(), at, 260, 1.8, 0.7);
                boss.say(SoundEvents.GENERIC_EXPLODE, 5F, 0.5F);
                boss.say(SoundEvents.RAVAGER_DEATH, 5F, 0.5F);
                IGoByJake.quicreate.boss.entity.Field.ring(boss, boss.position(), 20, 26, 0xFFB52E, 0);
            }
            int since = t - FossilPoses.BURSTS;
            if (since > 18 && since < 62 && since % 3 == 0) {      // it rains bones
                boss.say(SoundEvents.BONE_BLOCK_FALL, 3F, 0.5F + boss.getRandom().nextFloat() * 0.5F);
                dust(boss.position().add(Gait.forward(boss.getRandom().nextInt(360)).scale(boss.getRandom().nextDouble() * 5)), 16, 0.4);
            }
        }

        @Override
        public void recover(int t) {
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFB04A, 1.4F, 12), boss.position().add(0, 0.6, 0), 2, 0.8, 0.02);
            if (t != 30) return;
            boss.darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), boss.position().add(0, 0.8, 0), 50, 1.1, 1);
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xB8A07A, 2.4F, 24), boss.position().add(0, 0.6, 0), 60, 1.6, 0.03);
            boss.say(SoundEvents.CANDLE_EXTINGUISH, 4F, 0.5F);
            boss.end();
        }
    }
}
