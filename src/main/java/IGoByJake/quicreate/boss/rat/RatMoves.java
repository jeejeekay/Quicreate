package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.entity.GroundSpike;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Everything the Rat King does, and how he picks. Who still rides on him decides what he can do. */
final class RatMoves {
    private final RatKing boss;
    final Move wake, leap, rake, chomp, furrow, scream, lash, zigzag, cuff, dazed, shed, sniff, eat, death;

    RatMoves(RatKing boss) {
        this.boss = boss;
        wake = new Wake();
        leap = new Leap();
        rake = new Rake();
        furrow = new Furrow();
        scream = new Scream();
        lash = new Lash();
        sniff = new Sniff();
        eat = new Eat();
        zigzag = new Zigzag();
        chomp = new Chomp();
        cuff = new Cuff();
        dazed = new Dazed();
        shed = new Shed();
        death = new Death();
    }

    List<BossMove<?>> all() {
        return List.of(wake, leap, rake, chomp, furrow, scream, lash, zigzag, cuff, dazed, shed, sniff, eat, death);
    }

    @Nullable
    BossMove<?> next() {
        LivingEntity e = boss.nearest();
        if (e == null) return null;
        int phase = boss.phaseIndex();
        double far = e.position().subtract(boss.position()).horizontalDistance();
        float gap = boss.gap(e.position());
        boolean before = Math.abs(gap) < 50;
        List<BossMove<?>> can = new ArrayList<>();
        add(can, rake, far < 6.2 && before ? 7 : far < 10 ? 3 : 0);
        add(can, leap, far > 5 && far < 16 ? 4 : 0);
        add(can, chomp, far < 6.5 && before ? 6 : far < 9 ? 2 : 0);
        add(can, zigzag, far > 4 && far < 17 ? 6 + phase : 0);
        add(can, furrow, far > 3 && before ? 6 : 0);
        add(can, scream, phase >= 1 && far > 4 ? 4 : 0);
        add(can, lash, Math.abs(gap) > 70 && far < 6.5 ? 9 : 0);
        return can.isEmpty() ? null : can.get(boss.getRandom().nextInt(can.size()));
    }

    private void add(List<BossMove<?>> to, BossMove<?> move, int times) {
        if (times > 0) times = (int) Math.max(1, times * 2.5 * boss.fresh(move.id));
        for (int i = 0; i < times; i++) to.add(move);
    }

    abstract class Move extends BossMove<RatKing> {
        Move(String id, int windup, int active, int recover) {
            super(RatMoves.this.boss, id, windup, active, recover);
        }

        @Override
        public void start() {
            boss.pain = 0;
        }

        @Override
        public int rest() {
            return 7 - 2 * boss.phaseIndex();
        }

        Vec3 prey() {
            return boss.prey();
        }

        void warn(Vec3 at, double radius, int ticks) {
            IGoByJake.quicreate.boss.entity.Field.warn(boss, new Vec3(at.x, boss.ground(at.x, at.z, boss.middle().y), at.z), radius, ticks);
        }

        /** A strip along the way it will come; it is off when the strip is full. */
        void lane(Vec3 from, Vec3 way, double far, double wide, int ticks, double speed) {
            Vec3 a = new Vec3(from.x, boss.ground(from.x, from.z, boss.middle().y), from.z);
            IGoByJake.quicreate.boss.entity.Field.lane(boss, a, a.add(way.multiply(1, 0, 1).normalize().scale(far)), wide, ticks, speed);
        }

        /** Hits everyone in front of its shoulders within reach. */
        void cut(double reach, double cone, float damage, double push) {
            Vec3 from = boss.gait.now.chest;
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
                double far = d.length();
                if (far > reach || Math.abs(e.getY() - boss.getY()) > 3 || far > 1 && d.scale(1 / far).dot(boss.forward()) < cone) continue;
                boss.strike(e, damage, d.scale(push / Math.max(0.5, far)).add(0, 0.35, 0));
            }
        }

        /** Teeth on shield: that goes right through his skull. Down he sits, and everyone who sat on him flies off. */
        void clash() {
            boss.say(SoundEvents.WARDEN_ATTACK_IMPACT, 3F, 0.6F);
            boss.say(SoundEvents.SHIELD_BLOCK, 2F, 0.5F);
            boss.burst(ParticleTypes.CRIT, boss.gait.now.head.add(boss.gait.now.headWay), 40, 0.5, 0.5);
            boss.dash(boss.forward().scale(-0.7));
            boss.startMove(dazed);
        }

        @Override
        public void stop() {
            boss.stopFlying();
        }
    }

    /** The heap stirs, eyes light in it one after another, he stands and shrieks. */
    private final class Wake extends Move {
        Wake() {
            super("wake", 46, 40, 12);
        }

        @Override
        public void windup(int t) {
            boss.lookAt = t > 26 ? prey() : null;
            if (t % 9 == 0) boss.say(SoundEvents.WARDEN_SNIFF, 2F, 0.45F + t * 0.004F);
            if (t % 6 == 0) boss.burst(boss.soil(), boss.position().add(0, 0.3, 0), 10, 1.3, 0.05);
        }

        @Override
        public void active(int t) {
            boss.lookAt = prey();
            if (t == 4) boss.shriek(1);
            if (t > 4 && t < 34 && t % 4 == 0) {
                boss.echo(boss.gait.now.head.add(0, 0.6, 0), 18, 0.9, 0.9);
                if (t % 8 == 0) boss.echo(boss.position().add(0, 0.3, 0), 22, 0.8, 0.05);
            }
        }
    }

    /**
     * Not one leap but three. A cat's: down flat, a wriggle, and long and low onto you. A belly flop: up on his hind feet, arms wide, high over
     * everything, and flat as a pancake. And in bounds: one to this side, one to that, and the third is for you.
     */
    private final class Leap extends Move {
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO, off = Vec3.ZERO;
        private int last;

        Leap() {
            super("leap", 24, 26, 20);
        }

        @Override
        public void start() {
            super.start();
            last = (last + 1 + boss.getRandom().nextInt(2)) % 3;
            boss.side(last);
        }

        @Override
        public void windup(int t) {
            int set = 10;
            if (t < set) {
                Vec3 d = prey().subtract(boss.position()).multiply(1, 0, 1);
                double far = Math.min(14, d.length());
                boss.aim(boss.inside(boss.position().add(d.normalize().scale(Math.max(3, far - 0.6))), 1));
            }
            boss.turnTo(boss.aim(), 7);
            boss.lookAt = boss.aim();
            if (t == set) warn(boss.aim(), last == RatPoses.FLOP ? 3.6 : 2.9, 24 - set + RatPoses.FLIES[last]);
            if (t == 4) boss.say(last == RatPoses.FLOP ? SoundEvents.WARDEN_AGITATED : SoundEvents.WARDEN_SNIFF, 2.5F, last == RatPoses.FLOP ? 1.4F : 0.5F);
            if (last == RatPoses.POUNCE && t > 8 && t % 4 == 0) boss.burst(boss.soil(), boss.gait.now.hips.add(0, -0.8, 0), 6, 0.4, 0.1);
        }

        @Override
        public void active(int t) {
            boss.held = true;
            if (t == 0) {
                from = boss.position();
                to = boss.aim();
                Vec3 d = to.subtract(from).multiply(1, 0, 1);
                off = new Vec3(d.z, 0, -d.x).normalize().scale(Math.min(3, d.length() * 0.3) * (boss.getRandom().nextBoolean() ? 1 : -1));
                boss.setNoGravity(true);
                boss.noPhysics = true;
                springs();
            }
            Vec3 next = path((t + 1) / (double) RatPoses.FLIES[last]);
            boss.setDeltaMovement(next.subtract(boss.position()));
            if (last == RatPoses.BOUNDS && (t == RatPoses.HOP || t == RatPoses.HOP * 2)) {
                springs();
                boss.shake(false);
            }
            if (last == RatPoses.BOUNDS) boss.turnTo(t < RatPoses.HOP * 2 - 2 ? boss.position().add(next.subtract(boss.position()).multiply(9, 0, 9)) : to, 16);
            if (t + 1 >= RatPoses.FLIES[last]) boss.nextStage();
        }

        private void springs() {
            boss.say(SoundEvents.WARDEN_ATTACK_IMPACT, 2.5F, 0.7F);
            boss.burst(boss.soil(), boss.position(), 40, 0.8, 0.2);
        }

        /** Where he is on his way there, 0 to 1. */
        private Vec3 path(double f) {
            f = Mth.clamp(f, 0, 1);
            if (last != RatPoses.BOUNDS) return from.lerp(to, f).add(0, Math.sin(f * Math.PI) * (last == RatPoses.FLOP ? 5.4 : 2.4), 0);
            double at = f * RatPoses.FLIES[last] / RatPoses.HOP;
            Vec3 a = from.lerp(to, 0.28).add(off), b = from.lerp(to, 0.56).subtract(off);
            if (at < 1) return from.lerp(a, at).add(0, Math.sin(at * Math.PI) * 1.3, 0);
            if (at < 2) return a.lerp(b, at - 1).add(0, Math.sin((at - 1) * Math.PI) * 1.3, 0);
            double last = (at - 2) / (RatPoses.FLIES[RatPoses.BOUNDS] / (double) RatPoses.HOP - 2);
            return b.lerp(to, last).add(0, Math.sin(last * Math.PI) * 3, 0);
        }

        @Override
        public void recover(int t) {
            boolean flop = last == RatPoses.FLOP;
            if (t == 0) {
                boss.stopFlying();
                boss.setDeltaMovement(Vec3.ZERO);
                boss.crush();
                boss.burst(boss.soil(), boss.position(), flop ? 120 : 70, flop ? 2.4 : 1.6, 0.25);
                boss.say(SoundEvents.SCULK_CATALYST_BREAK, 4F, flop ? 0.35F : 0.5F);
                if (flop) boss.say(SoundEvents.GENERIC_EXPLODE, 2.5F, 0.8F);
                boss.shake(true);
                for (LivingEntity e : boss.challengers()) {
                    Vec3 d = e.position().subtract(flop ? boss.position() : boss.gait.now.chest).multiply(1, 0, 1);
                    if (d.length() < (flop ? 3.6 : 2.9) && Math.abs(e.getY() - boss.getY()) < 2.5) boss.strike(e, 9, d.normalize().scale(0.9).add(0, flop ? 0.7 : 0.45, 0));
                }
                if (flop) IGoByJake.quicreate.boss.entity.Field.ripple(boss, new Vec3(boss.getX(), boss.ground(boss.getX(), boss.getZ(), boss.middle().y), boss.getZ()), 8, 18, 0x29DFEB, 4);
                else boss.dash(boss.forward().scale(0.42));              // slides on past
            }
            if (flop && t == 9) boss.say(SoundEvents.WARDEN_TENDRIL_CLICKS, 3F, 0.7F);
            if (!flop && t > 2) boss.turnTo(prey(), 9);
            boss.lookAt = prey();
        }
    }

    /** Both hands, one way and then the other. */
    private final class Rake extends Move {
        Rake() {
            super("rake", 44, 24, 14);
        }

        /** Runs up to them first; the cut starts once they are in reach, or not at all. */
        @Override
        public void windup(int t) {
            Vec3 at = prey();
            double far = at.subtract(boss.position()).horizontalDistance();
            if (far > 4.6) boss.run(at, 0.5, 9);
            else boss.turnTo(at, 5);
            boss.lookAt = at;
            if (t == 2) boss.say(SoundEvents.WARDEN_SNIFF, 2.5F, 0.75F);
            if (t >= 14 && far < 5.4 && Math.abs(boss.gap(at)) < 40) boss.nextStage();
            else if (t == 43 && far > 7) boss.endMove();
        }

        @Override
        public void active(int t) {
            if (t == 0) warn(boss.position().add(boss.forward().scale(3.4)), 1.8, RatPoses.CUT_TWO);
            if (t < RatPoses.CUT_TWO - 4) boss.turnTo(prey(), 3);
            if (t == 1 || t == RatPoses.CUT_TWO - 3) {
                boss.dash(boss.forward().scale(0.36));
                boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 2F, 0.45F);
            }
            if (t != RatPoses.CUT_ONE && t != RatPoses.CUT_TWO) return;
            boss.burst(ParticleTypes.SWEEP_ATTACK, boss.gait.now.chest.add(boss.forward().scale(2.2)), 3, 0.7, 0);
            cut(4.8, 0.25, 8, 0.7);
        }
    }


    /**
     * Bites into the ground and drags, and something under it sets off after you: a furrow that bends the way you go, under your feet and on
     * past you, and the sculk comes up out of it all the way along. When he has been hurt there are two of them, one from either side.
     * It cannot turn on the spot: let it come close, and then cut across it.
     */
    private final class Furrow extends Move {
        private static final double PACE = 0.62, TURNS = 6.5;
        private final Vec3[] at = new Vec3[2], way = new Vec3[2];
        private final double[] since = new double[2];
        private final int[] past = new int[2];

        Furrow() {
            super("furrow", 20, 52, 12);
        }

        @Override
        public void windup(int t) {
            if (t < 16) boss.aim(prey());
            boss.turnTo(boss.aim(), 5);
            if (t == 3) boss.say(SoundEvents.WARDEN_SNIFF, 2.5F, 0.6F);
        }

        private int rows() {
            return boss.phaseIndex() == 0 ? 1 : 2;
        }

        @Override
        public void active(int t) {
            if (t < 3) return;
            if (t == 3) {
                boss.shake(true);
                boss.say(SoundEvents.WARDEN_ATTACK_IMPACT, 3F, 0.5F);
                boss.say(SoundEvents.SCULK_BLOCK_BREAK, 3F, 0.5F);
                Vec3 from = boss.gait.now.head.add(boss.forward().scale(0.6));
                boss.burst(boss.soil(), new Vec3(from.x, boss.getY(), from.z), 50, 0.7, 0.25);
                for (int r = 0; r < 2; r++) {
                    at[r] = new Vec3(from.x, boss.getY(), from.z);
                    way[r] = boss.forward().yRot((float) Math.toRadians(rows() == 1 ? (boss.getRandom().nextBoolean() ? 40 : -40) : r == 0 ? 48 : -48));
                    since[r] = past[r] = 0;
                }
            }
            boolean goes = false;
            for (int r = 0; r < rows(); r++) {
                if (past[r] > 13 || at[r].subtract(boss.middle()).horizontalDistance() > RatKing.ARENA + 1) continue;
                goes = true;
                Vec3 d = (r == 0 ? prey() : boss.preyAhead(8)).subtract(at[r]).multiply(1, 0, 1);
                if (past[r] > 0 || d.length() < 1.3) past[r]++;      // it has been under you: from here on it only goes straight on
                else {
                    double turn = Mth.wrapDegrees(Gait.yawOf(d) - Gait.yawOf(way[r]));
                    way[r] = Gait.forward(Gait.yawOf(way[r]) + Mth.clamp(turn, -TURNS, TURNS));
                }
                at[r] = at[r].add(way[r].scale(PACE));
                Vec3 on = new Vec3(at[r].x, boss.ground(at[r].x, at[r].z, boss.middle().y), at[r].z);
                boss.burst(boss.soil(), on.add(0, 0.2, 0), 7, 0.35, 0.12);
                boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0x29DFEB, 2.6F, 14, IGoByJake.quicreate.boss.entity.Mote.WISP), on.add(0, 0.3, 0), 2, 0.25, 0.04);
                if (t % 5 == 0) boss.level().playSound(null, on.x, on.y, on.z, SoundEvents.SCULK_BLOCK_BREAK, boss.getSoundSource(), 2F, 0.6F);
                since[r] += PACE;
                if (since[r] < 1.15) continue;
                since[r] = 0;
                GroundSpike.raise(boss, GroundSpike.SCULK, on, way[r], 10, 1.15F + 0.1F * boss.getRandom().nextFloat());
            }
            if (!goes) boss.nextStage();
        }
    }

    /** Everything he has heard, given back in one line. It goes through shields, but not through a hoard. */
    private final class Scream extends Move {
        Scream() {
            super("scream", 34, 10, 30);
        }

        @Override
        public void windup(int t) {
            if (t < 18) boss.aim(prey());
            if (t == 18) {
                Vec3 d = boss.aim().subtract(boss.position()).multiply(1, 0, 1).normalize();
                lane(boss.position().add(d.scale(3)), d, 19, 2.6, 17, 100);
            }
            boss.turnTo(boss.aim(), 4);
            boss.lookAt = boss.aim();
            if (t == 1) boss.say(SoundEvents.WARDEN_SONIC_CHARGE, 4F, 1.1F);
            Vec3 mouth = mouth(), way = way(mouth);
            if (t % 2 == 0) boss.burst(ParticleTypes.SCULK_CHARGE_POP, mouth.add(way.scale((t * 0.7) % 16)), 3, 0.12, 0.01);
        }

        @Override
        public void active(int t) {
            if (t != 1) return;
            Vec3 mouth = mouth(), way = way(mouth);
            boss.say(SoundEvents.WARDEN_SONIC_BOOM, 4F, 1);
            boss.shake(true);
            double reach = 24;
            var hit = boss.level().clip(new net.minecraft.world.level.ClipContext(mouth, mouth.add(way.scale(reach)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, boss));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) reach = hit.getLocation().distanceTo(mouth);
            for (double d = 1; d < reach; d += 1.4) boss.burst(ParticleTypes.SONIC_BOOM, mouth.add(way.scale(d)), 1, 0, 0);
            for (LivingEntity e : boss.challengers()) {
                Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(mouth);
                double along = to.dot(way);
                if (along < 0 || along > reach + 0.8 || to.subtract(way.scale(along)).length() > 1.5) continue;
                e.hurt(boss.damageSources().sonicBoom(boss), 11);
                IGoByJake.quicreate.boss.entity.Harm.shove(e, new Vec3(way.x * 1.3, 0.4, way.z * 1.3));
            }
            BlockPos hoard = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? near(hit.getBlockPos()) : null;
            if (hoard != null) boss.smash(hoard);                  // it is good for one
        }

        @Nullable
        private BlockPos near(BlockPos p) {
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 2, 2))) if (boss.level().getBlockState(q).is(IGoByJake.quicreate.boss.Bosses.RAT_HOARD.get())) return q.immutable();
            return null;
        }

        private Vec3 mouth() {
            return boss.gait.now.head.add(boss.gait.now.headWay.scale(1.2));
        }

        private Vec3 way(Vec3 mouth) {
            return boss.aim().add(0, 0.9, 0).subtract(mouth).normalize();
        }

        @Override
        public void recover(int t) {
            if (t == 4) boss.say(SoundEvents.WARDEN_TENDRIL_CLICKS, 3F, 0.6F);
        }
    }

    /** The tail comes round behind him, all of it. */
    private final class Lash extends Move {
        Lash() {
            super("lash", 14, 12, 8);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.gap(prey()) > 0 ? 1 : -1);
        }

        @Override
        public void windup(int t) {
            Vec3 back = boss.gait.now.hindWay.multiply(1, 0, 1).normalize().scale(-1);
            if (t == 0) IGoByJake.quicreate.boss.entity.Field.fan(boss, new Vec3(boss.gait.now.hips.x, boss.ground(boss.gait.now.hips.x, boss.gait.now.hips.z, boss.middle().y), boss.gait.now.hips.z), back, 80, 5.4, 16).turns(-boss.side());
        }

        @Override
        public void active(int t) {
            if (t == 1) boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.6F);
            if (t < 2 || t > 8) return;
            if (t != 4) return;
            Vec3 back = boss.gait.now.hindWay.multiply(1, 0, 1).normalize().scale(-1), hips = boss.gait.now.hips;
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(hips).multiply(1, 0, 1);
                if (d.length() < 5.6 && (d.length() < 0.8 || d.normalize().dot(back) > 0.1) && e.getY() < boss.getY() + 1.6 && boss.strike(e, 7, Vec3.ZERO)) boss.sends(e, boss.landing(e), 0.5);
            }
        }

        @Override
        public int rest() {
            return 12;
        }
    }

    /** What was that? He stops dead, nose up, and then strolls over to it as if nothing had ever happened. */
    private final class Sniff extends Move {
        Sniff() {
            super("sniff", 34, 900, 1);
        }

        @Override
        public void windup(int t) {
            if (boss.cheese != null) boss.lookAt = Vec3.atCenterOf(boss.cheese);
            if (t > 14 && boss.cheese != null) boss.turnTo(Vec3.atCenterOf(boss.cheese), 3);
            if (t % 11 == 6) boss.say(SoundEvents.WARDEN_SNIFF, 3F, 0.5F);
        }

        @Override
        public void active(int t) {
            if (!boss.cheeseWaits()) {
                boss.endMove();
                return;
            }
            Vec3 to = Vec3.atBottomCenterOf(boss.cheese);
            boss.lookAt = to;
            if (t % 40 == 20) boss.say(SoundEvents.WARDEN_SNIFF, 2F, 0.6F);
            Vec3 nose = boss.gait.now.head.add(boss.gait.now.headWay);
            if (nose.subtract(to).horizontalDistance() > 1.1 && boss.position().subtract(to).horizontalDistance() > 2.2) boss.run(to, 0.27, 6);
            else {
                boss.turnTo(to, 3);
                if (Math.abs(boss.gap(to)) < 20 || t > 860) boss.nextStage();
            }
        }

        @Override
        public void recover(int t) {
            boss.startMove(eat);
        }
    }

    /** Sits down to it. */
    private final class Eat extends Move {
        Eat() {
            super("eat", 14, 90, 30);
        }

        @Override
        public void active(int t) {
            if (!boss.cheeseWaits()) {
                boss.endMove();
                return;
            }
            boss.lookAt = Vec3.atCenterOf(boss.cheese);
            if (t % 6 != 0) return;
            boss.say(SoundEvents.GENERIC_EAT, 2.5F, 0.6F);
            boss.burst(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, boss.level().getBlockState(boss.cheese)), Vec3.atCenterOf(boss.cheese).add(0, 0.4, 0), 10, 0.3, 0.1);
            if (t == 84) boss.eaten();
        }

        @Override
        public void recover(int t) {
            if (t == 6) boss.say(SoundEvents.PLAYER_BURP, 3F, 0.5F);
        }
    }

    /**
     * To one side of you, to the other, and at you, all in a second and a half: a Z, like the one the hermit crab draws with its water. The first
     * two strips show together. The third only when his feet are on the floor again and he looks at you, and that is the moment for a shield:
     * it stops him in the air, and nothing else does. That is the only thing that stuns him.
     */
    private final class Zigzag extends Move {
        private final Vec3[] at = new Vec3[4];
        private final java.util.Set<LivingEntity> hit = new java.util.HashSet<>();

        Zigzag() {
            super("zigzag", 14, RatPoses.ZIG[5] + 1, 14);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.getRandom().nextBoolean() ? 1 : -1);
            hit.clear();
        }

        /** The two corners: so far on the way to you, and off to the side. */
        private void lays() {
            Vec3 d = prey().subtract(boss.position()).multiply(1, 0, 1), f = d.lengthSqr() < 1 ? boss.forward() : d.normalize(), l = new Vec3(f.z, 0, -f.x);
            double far = Mth.clamp(d.length(), 6, 15);
            at[0] = boss.position();
            at[1] = boss.inside(at[0].add(f.scale(far * 0.22)).add(l.scale(4.6 * boss.side())), 1);
            at[2] = boss.inside(at[0].add(f.scale(far * 0.46)).subtract(l.scale(4.6 * boss.side())), 1);
        }

        private void shows(Vec3 from, Vec3 to, int ticks, double speed) {
            Vec3 d = to.subtract(from).multiply(1, 0, 1);
            if (d.length() > 0.5) lane(from, d, d.length(), 2.4, ticks, speed);
        }

        @Override
        public void windup(int t) {
            if (t < 9) boss.turnTo(prey(), 12);
            else boss.turnTo(boss.position().add(at[1].subtract(at[0]).multiply(1, 0, 1).normalize().scale(5)).add(prey().subtract(boss.position()).multiply(1, 0, 1).normalize().scale(3)), 14);
            boss.lookAt = prey();
            if (t == 1) boss.say(SoundEvents.WARDEN_TENDRIL_CLICKS, 3F, 1.5F);
            if (t != 5) return;
            lays();
            shows(at[0], at[1], 9 + RatPoses.ZIG[0], 0.9);
            shows(at[1], at[2], 9 + RatPoses.ZIG[2], 1.3);
        }

        @Override
        public void active(int t) {
            boss.held = true;
            if (t == 0) {
                boss.setNoGravity(true);
                boss.noPhysics = true;
            }
            int k = t < RatPoses.ZIG[2] ? 0 : t < RatPoses.ZIG[4] ? 1 : 2, begins = RatPoses.ZIG[k * 2], ends = RatPoses.ZIG[k * 2 + 1];
            if (k == 2) boss.turnTo(at[3], 24);
            else {                                                 // he goes where he looks, and he is round for the next one before his feet are down; only his eyes stay on you
                boolean next = t > begins + 3;
                Vec3 way = next ? k == 0 ? at[2].subtract(at[1]) : prey().subtract(at[2]) : at[k + 1].subtract(at[k]), eyes = prey().subtract(boss.position());
                boss.turnTo(boss.position().add(way.multiply(1, 0, 1).normalize().scale(5)).add(eyes.multiply(1, 0, 1).normalize().scale(1.6)), 26);
                boss.lookAt = prey();
            }
            if (t == RatPoses.ZIG[3]) {                            // both feet down, and there you are
                Vec3 d = boss.preyAhead(6).subtract(at[2]).multiply(1, 0, 1);
                at[3] = boss.inside(at[2].add((d.lengthSqr() < 1 ? boss.forward() : d.normalize()).scale(Mth.clamp(d.length() + 1.6, 4, 13))), 1);
                shows(at[2], at[3], RatPoses.ZIG[4] - RatPoses.ZIG[3], at[3].subtract(at[2]).horizontalDistance() / (RatPoses.ZIG[5] - RatPoses.ZIG[4]));
                boss.say(SoundEvents.WARDEN_ANGRY, 3F, 1.5F);
            }
            if (t == begins) springs(k);
            if (t >= ends) {
                boss.setDeltaMovement(at[k + 1].add(0, 0, 0).subtract(boss.position()));
                if (t == ends) lands(k);
                if (k == 2) boss.nextStage();
                return;
            }
            double q = (t + 1.0 - begins) / (ends - begins);
            Vec3 next = at[k].lerp(at[k + 1], q).add(0, Math.sin(q * Math.PI) * (k == 2 ? 1.5 : 1.15), 0), going = next.subtract(boss.position());
            boss.setDeltaMovement(going);
            if (t % 2 == 0) boss.echo(boss.gait.now.back, 3, 0.2, 0.2);
            if (k < 2) {
                for (LivingEntity e : meets(going, 1.5)) boss.strike(e, 5, going.multiply(1, 0, 1).normalize().scale(0.8).add(0, 0.35, 0));
                return;
            }
            if (q < 0.4) return;
            for (LivingEntity e : meets(going, 1.7)) {
                boolean guards = RatKing.guards(e, boss.gait.now.head) || RatKing.guards(e, at[2]);       // his head may be past you by then: held up to where he came from will do
                boss.strike(e, 10, going.multiply(1, 0, 1).normalize().scale(2.2).add(0, 0.6, 0));
                if (!guards) continue;
                clash();
                return;
            }
        }

        /** Whoever he runs into with his front, each once a jump. */
        private List<LivingEntity> meets(Vec3 going, double r) {
            List<LivingEntity> all = new ArrayList<>();
            for (LivingEntity e : boss.challengers()) {
                Vec3 front = RatKing.shown(e, boss.gait.now.chest.lerp(boss.gait.now.head, 0.7), going);
                if (e.getBoundingBox().distanceToSqr(front) < r * r && hit.add(e)) all.add(e);
            }
            return all;
        }

        private void springs(int k) {
            hit.clear();
            boss.say(k == 2 ? SoundEvents.WARDEN_ROAR : SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, k == 2 ? 1.7F : 0.6F);
            boss.say(SoundEvents.WARDEN_ATTACK_IMPACT, 1.6F, 1.1F + 0.15F * k);
            boss.burst(boss.soil(), boss.position(), 34, 0.8, 0.2);
        }

        private void lands(int k) {
            boss.crush();
            boss.say(SoundEvents.WARDEN_STEP, 3F, k == 2 ? 0.5F : 0.9F);
            boss.burst(boss.soil(), boss.position(), k == 2 ? 80 : 40, 1.2, 0.2);
            boss.shake(k == 2);
        }

        @Override
        public void recover(int t) {
            if (t == 0) {
                boss.stopFlying();
                boss.setDeltaMovement(Vec3.ZERO);
                boss.dash(boss.forward().scale(0.5));                // slides on past
            }
            boss.lookAt = prey();
            if (t > 4) boss.turnTo(prey(), 9);
        }
    }

    /**
     * Up on his hind feet, everything open, and then down with all of him behind two long teeth. No shield is any good for that, nor for a while
     * after. Step out of it, to the side or back: then his teeth are in the floor, and he has to pull them out again.
     */
    private final class Chomp extends Move {
        private Vec3 on = Vec3.ZERO;

        Chomp() {
            super("chomp", 21, 12, 16);
        }

        @Override
        public void windup(int t) {
            Vec3 at = prey();
            boss.lookAt = at;
            if (t < 6 && at.subtract(boss.position()).horizontalDistance() > 4.4) boss.run(at, 0.5, 10);
            if (t < 11) boss.turnTo(at, 10);
            if (t == 4) boss.say(SoundEvents.WARDEN_AGITATED, 3F, 1.6F);
            if (t < 11) {
                Vec3 d = at.subtract(boss.position()).multiply(1, 0, 1);
                on = boss.position().add((d.lengthSqr() < 0.5 ? boss.forward() : d.normalize()).scale(Mth.clamp(d.length(), 2.6, 5)));
            }
            if (t == 11) {
                IGoByJake.quicreate.boss.entity.Field.warn(boss, new Vec3(on.x, boss.ground(on.x, on.z, boss.middle().y), on.z), 2.2, 10 + RatPoses.CHOMP).breaks();
                boss.say(SoundEvents.WARDEN_ROAR, 2F, 1.8F);
            }
            if (t > 11) boss.turnTo(on, 8);
        }

        @Override
        public void active(int t) {
            boss.turnTo(on, 8);
            if (t < RatPoses.CHOMP) boss.dash(on.subtract(boss.position().add(boss.forward().scale(2.9))).multiply(1, 0, 1).scale(0.3));       // so that it is his teeth that come down there
            if (t != RatPoses.CHOMP) return;
            Vec3 at = new Vec3(on.x, boss.ground(on.x, on.z, boss.middle().y), on.z);
            boss.say(SoundEvents.EVOKER_FANGS_ATTACK, 4F, 0.5F);
            boss.say(SoundEvents.TURTLE_EGG_CRACK, 4F, 0.5F);
            boss.shake(true);
            boss.burst(boss.soil(), at.add(0, 0.2, 0), 80, 1, 0.3);
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(at);
                if (d.horizontalDistance() < 2.2 + e.getBbWidth() / 2 && Math.abs(d.y) < 2.6) boss.smashes(e, 12, boss.forward().scale(0.5).add(0, 0.35, 0));
            }
        }

        @Override
        public void recover(int t) {
            boss.lookAt = null;
            if (t == 3) boss.say(SoundEvents.WARDEN_TENDRIL_CLICKS, 3F, 0.6F);
        }
    }

    /**
     * Up on his hind feet and round, all of him, faster than you can follow, with one swipe of his whole front at the end of it. It hurts
     * nobody and sends them all flying. That is what you get for having been behind him.
     */
    private final class Cuff extends Move {
        Cuff() {
            super("cuff", 10, 6, 7);
        }

        @Override
        public void start() {
            super.start();
            boss.side(boss.gap(prey()) > 0 ? 1 : -1);
            boss.say(SoundEvents.WARDEN_ATTACK_IMPACT, 2F, 1.3F);
        }

        @Override
        public void windup(int t) {
            boss.turnTo(prey(), 18);
            if (t == 1) boss.say(SoundEvents.SCULK_SHRIEKER_SHRIEK, 2F, 1.6F);
            if (t > 3 && Math.abs(boss.gap(prey())) < 30) boss.nextStage();
        }

        @Override
        public void active(int t) {
            if (t != 1) return;
            boss.say(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F);
            boss.burst(ParticleTypes.SWEEP_ATTACK, boss.gait.now.head.add(boss.forward().scale(1.2)), 5, 1.4, 0);
            boss.echo(boss.gait.now.chest.add(0, -0.4, 0), 22, 0.9, 0.05);
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(boss.position()).multiply(1, 0, 1);
                if (d.length() < 7.5 && Math.abs(e.getY() - boss.getY()) < 4) boss.shove(e, 0.42);
            }
        }

        @Override
        public int rest() {
            return 3;
        }
    }


    /** Sits there and does not know which way is up. All of them have come off him, and run round him in a panic: they bite nobody. When it is over they climb back on, those that are left. */
    private final class Dazed extends Move {
        Dazed() {
            super("dazed", 8, RatKing.STUN, 14);
        }

        @Override
        public void start() {
            super.start();
            boss.say(SoundEvents.WARDEN_HURT, 4F, 0.6F);
            boss.throwsOff(0.6);
        }

        @Override
        public void active(int t) {
            if (t % 26 == 6) boss.say(SoundEvents.WARDEN_SNIFF, 3F, 0.6F);
            if (boss.comesRound()) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            if (t == 0) boss.kin().forEach(SculkRat::comeBack);      // they know by themselves when it is over; this is only so that they all start at once
        }
    }

    /** A stretch of the fight is over: he gets up and screams at the roof, all of them do, and whoever is near goes flying. */
    private final class Shed extends Move {
        Shed() {
            super("shed", 12, 34, 8);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.shriek(0.9F);
                for (LivingEntity e : boss.challengers()) {
                    Vec3 d = e.position().subtract(boss.position()).multiply(1, 0, 1);
                    if (d.length() < 8) boss.shove(e, 0.6);
                }
            }
            if (t % 4 == 0) boss.echo(boss.gait.now.back, 24, 1, 0.5);
        }
    }

    /** Lies down for good; the rest go quiet one by one. */
    private final class Death extends Move {
        Death() {
            super("death", 34, 70, 14);
        }

        @Override
        public void start() {
            super.start();
            boss.shriek(0.7F);
        }

        @Override
        public void active(int t) {
            if (t % 6 == 0) {
                Vec3 at = boss.seatAt(t / 6 % Hide.SEATS);
                boss.echo(at, 8, 0.3, 1.2);
                boss.burst(ParticleTypes.SCULK_SOUL, at, 4, 0.3, 0.04);
                boss.say(SoundEvents.SCULK_BLOCK_CHARGE, 3F, 0.7F);
            }
            if (t == 30) {
                boss.say(SoundEvents.SCULK_CATALYST_BREAK, 4F, 0.4F);
                boss.shake(true);
            }
        }

        @Override
        public void recover(int t) {
            if (t != 13) return;
            boss.echo(boss.gait.now.back, 50, 1.1, 0.8);
            boss.say(SoundEvents.SCULK_SHRIEKER_SHRIEK, 2.5F, 0.35F);
            boss.end();
        }
    }
}
