package IGoByJake.quicreate.boss.dredge;

import static IGoByJake.quicreate.boss.dredge.Dredge.DEEPEST;

import IGoByJake.quicreate.boss.core.BossMove;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Everything the Dredge does, and in what order. In the air: it weaves round you with one quick beam a round, charges a ball in its mouth
 * and fires it, closes a ring that eats the ground (from the second stretch on), and at last dives through the crust. From below: it
 * stitches, hunts and bites up under you, and then stands there and sweeps, or snaps. Never the same twice running.
 */
final class DredgeMoves {
    private final Dredge boss;
    final Move rise, launch, circle, ball, bomb, thrash, burrow, stalk, breach, lash, spin, snap, sink, stitch, constrict, overheat, death;
    /** Things done since it last took off. */
    private int airs;
    private boolean sews, snaps;

    DredgeMoves(Dredge boss) {
        this.boss = boss;
        rise = new Entry();
        launch = new Launch();
        circle = new Circle();
        ball = new Ball();
        bomb = new Bomb();
        thrash = new Thrash();
        burrow = new Dive("burrow", 20);
        stalk = new Stalk();
        breach = new Breach();
        lash = new Lash();
        spin = new Spin();
        snap = new Snap();
        sink = new Dive("sink", 18);
        stitch = new Stitch();
        constrict = new Constrict();
        overheat = new Overheat();
        death = new Death();
    }

    List<BossMove<?>> all() {
        return List.of(rise, launch, circle, ball, bomb, thrash, burrow, stalk, breach, lash, spin, snap, sink, stitch, constrict, overheat, death);
    }

    /** Under the crust: needle and hunt by turns. */
    private BossMove<?> below() {
        sews = !sews;
        return sews ? stitch : stalk;
    }

    /** In the air: whatever it did not just do. */
    private BossMove<?> above(String last) {
        airs++;
        List<BossMove<?>> may = new ArrayList<>();
        if (!last.equals("circle")) may.add(circle);
        if (!last.equals("ball") && !boss.choked) {
            may.add(ball);
            may.add(ball);
        }
        if (!last.equals("constrict") && boss.phaseIndex() > 0 && boss.island == null) {
            may.add(constrict);
            may.add(constrict);
        }
        if (airs > 3 || airs > 2 && boss.getRandom().nextBoolean() || may.isEmpty()) return bomb;
        return may.get(boss.getRandom().nextInt(may.size()));
    }

    /** What comes after this one. */
    BossMove<?> after(String last) {
        LivingEntity e = boss.nearest();
        boolean near = e != null && e.position().subtract(boss.position()).horizontalDistance() < 9;
        return switch (last) {
            case "rise", "launch" -> {
                airs = 0;
                yield circle;
            }
            case "circle", "ball", "constrict" -> above(last);
            case "bomb", "burrow" -> {
                boss.dives = 0;
                yield boss.under() ? below() : circle;
            }
            case "thrash" -> lash;
            case "lash" -> burrow;
            case "overheat" -> boss.under() ? below() : burrow;
            case "stalk" -> breach;
            case "breach" -> {
                snaps = !snaps;
                yield near && (!snaps || boss.hides()) ? snap : spin;
            }
            case "spin" -> near && (boss.hides() || boss.getRandom().nextInt(3) == 0) ? snap : sink;
            case "snap" -> sink;
            case "sink", "stitch" -> ++boss.dives > 3 ? launch : below();
            default -> boss.under() ? launch : circle;
        };
    }

    abstract class Move extends BossMove<Dredge> {
        Move(String id, int windup, int active, int recover) {
            super(DredgeMoves.this.boss, id, windup, active, recover);
        }

        @Override
        public int rest() {
            return 2;
        }

        @Nullable
        Vec3 prey() {
            LivingEntity e = boss.nearest();
            return e == null ? null : e.position();
        }

        Vec3 preyOrMiddle() {
            Vec3 p = prey();
            return p == null ? boss.middle() : p;
        }

        /** This is where it will be: the red cross grows until it is. */
        void warn(Vec3 at, double r, int ticks) {
            IGoByJake.quicreate.boss.entity.Field.warn(boss, boss.at(at, 0), r, ticks);
        }

        /** Where they will be in so many ticks. */
        Vec3 aheadOrMiddle(double ticks) {
            LivingEntity e = boss.nearest();
            return e == null ? boss.middle() : boss.ahead(e, ticks);
        }

        /**
         * Coming down on somebody who holds up a shield, or a sword that parries: it does not go through. It lands on its face and
         * lies there knotted up. Ask every tick of any dive. True if that was the end of the dive.
         */
        boolean parried() {
            Vec3 c = boss.centre();
            if (boss.under() || c.y > boss.floor() + 4.2 || boss.heading.y > 0.1) return false;
            for (LivingEntity e : boss.challengers()) {
                if (Math.abs(e.getY() - boss.floor()) > 3 || Math.min(e.position().subtract(c).horizontalDistance(), e.position().subtract(boss.spot).horizontalDistance()) > 3.6 || !Dredge.guards(e, c)) continue;
                e.level().broadcastEntityEvent(e, (byte) 29);
                Vec3 off = Dredge.outward(e.position().subtract(c));
                IGoByJake.quicreate.boss.entity.Harm.shove(e, off.scale(0.7).add(0, 0.3, 0));
                boss.spot = boss.inside(boss.at(c, 0));
                boss.say(SoundEvents.ANVIL_LAND, 3F, 0.5F);
                boss.say(SoundEvents.SHIELD_BLOCK, 3F, 0.6F);
                boss.shake(true);
                boss.burst(ParticleTypes.CRIT, e.getEyePosition(), 24, 0.6, 0.5);
                boss.streaks(boss.at(boss.spot, 0.6), 32, 1.0, 0.15);
                boss.startMove(thrash);
                return true;
            }
            return false;
        }

        @Override
        public void stop() {
            boss.beam(Dredge.NO_BEAM, null);
            boss.lookAt = null;
        }
    }

    /**
     * How it comes in, once: three claws break through the crust and open, they turn to whoever is nearest and roar at them; then they shut, and the
     * whole of it goes up out of the hole like a rocket and comes over that one's head. Nobody is let go of on the way: with several people there
     * it is the same one from the roar to the end, as long as they are in the fight.
     */
    private final class Entry extends Move {
        private static final double OUT = 2, STANDS = 4.4, LEANS = 1.4, TOP = 21;
        private Vec3 m = Vec3.ZERO, u = new Vec3(0, 0, 1), from = Vec3.ZERO;
        @Nullable
        private LivingEntity who;
        private int gone;

        Entry() {
            super("rise", 30, Dredge.SHUTS + 8, 70);
        }

        @Override
        public void start() {
            m = boss.middle();
            who = null;
            gone = -1;
        }

        /** The nearest of all who are in this, measured from where it comes up. Unlike {@link Dredge#nearest} there is no chance in it. */
        private void picks() {
            List<LivingEntity> all = boss.rivals();
            if (who != null && all.contains(who)) return;
            who = all.stream().min(java.util.Comparator.comparingDouble((LivingEntity e) -> e.position().distanceToSqr(m))).orElse(null);
        }

        private void turns() {
            picks();
            if (who != null) u = Dredge.outward(who.position().subtract(m));
        }

        private Vec3 eyes() {
            return who == null ? boss.centre().add(u.scale(8)) : who.getEyePosition();
        }

        /** So far toward them, so far to the side, so high over the crust. */
        private Vec3 p(double toward, double aside, double up) {
            return boss.at(m.add(u.scale(toward)).add(new Vec3(-u.z, 0, u.x).scale(aside)), up);
        }

        /** Exactly there. */
        private void put(Vec3 to) {
            Vec3 d = to.subtract(boss.centre());
            if (d.lengthSqr() > 1.0E-4) boss.heading = d.normalize();
            boss.pace(d.length());
            boss.glide(to);
        }

        @Override
        public void windup(int t) {
            double a = t * 0.3, r = 5 * (1 - t / (double) length(Stage.WINDUP));
            boss.swim(m.add(Math.cos(a) * r, -DEEPEST, Math.sin(a) * r), 0.7, 16, 0);
            if (t % 2 == 0) boss.wake(m, 1 + t / 8, true);
            if (t == 0) warn(m, 2.4, length(Stage.WINDUP) + 5);
            if (t % 10 == 0) {
                boss.say(SoundEvents.BASALT_BREAK, 3F, 0.5F + t * 0.01F);
                boss.shake(false);
            }
        }

        @Override
        public void active(int t) {
            if (t < Dredge.TURNS) {                                 // the claws, and they open to the sky
                if (t == 0) boss.glide(p(0, 0, -3));
                put(p(0, 0, Mth.lerp(IGoByJake.quicreate.boss.body.Gait.ease((t + 1.0) / Dredge.TURNS), -3, OUT)));
                boss.lookAt = boss.centre().add(0, 9, 0);
                if (t % 5 == 0) boss.shake(false);
                if (t % 2 == 0) boss.burst(ParticleTypes.LAVA, p(0, 0, 0.5), 3, 1.2, 0);
                return;
            }
            if (t == Dredge.TURNS) {
                turns();
                from = boss.centre();
            }
            picks();
            if (t < Dredge.ROARS) {
                double e = IGoByJake.quicreate.boss.body.Gait.ease((t - Dredge.TURNS + 1.0) / (Dredge.ROARS - Dredge.TURNS));
                put(from.lerp(p(LEANS, 0, STANDS), e));
            } else put(boss.centre().add(0, 0.035, 0));
            if (t >= Dredge.SHUTS) {
                boss.lookAt = boss.centre().add(0, 9, 0);
                return;
            }
            boss.lookAt = eyes();
            if (t == Dredge.ROARS) boss.roar();
            if (t >= Dredge.ROARS) heralds(t - Dredge.ROARS);
        }

        @Override
        public void recover(int t) {
            if (t == 0) {
                turns();
                from = boss.centre();
                boss.lookAt = null;
                boss.shake(true);
                boss.say(SoundEvents.FIREWORK_ROCKET_LAUNCH, 5F, 0.4F);
                boss.streaks(p(0, 0, 0.6), 40, 1.2, 0.3);
            }
            if (gone < 0) {
                put(boss.centre().add(0, Math.min(1.5, 0.12 + t * 0.1), 0));
                boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFF7A2A, 3F, 16), p(0, 0, 0.6), 6, 0.6, 0.12);
                if (boss.centre().y > boss.floor() + TOP) gone = t + 1;
                return;
            }
            int k = t - gone;
            boss.swim(k < 22 ? p(13, 0, 17 - k * 0.3) : p(10, 16, 9), 0.95, 11, 0);
        }
    }

    /** Up through the crust and into the air, somewhere they are not. */
    private final class Launch extends Move {
        private Vec3 at = Vec3.ZERO;

        Launch() {
            super("launch", 26, 34, 10);
        }

        @Override
        public void start() {
            Vec3 away = boss.middle().subtract(preyOrMiddle()).multiply(1, 0, 1);
            at = boss.inside(boss.middle().add((away.lengthSqr() < 1 ? new Vec3(1, 0, 0) : away.normalize()).scale(11)));
        }

        @Override
        public void windup(int t) {
            double a = t * 0.3, r = 5 * (1 - t / (double) length(Stage.WINDUP));
            boss.swim(at.add(Math.cos(a) * r, -7, Math.sin(a) * r), 0.7, 16, 0);
            if (t % 2 == 0) boss.wake(at, 1 + t / 12, true);
            if (t == 0) warn(at, 2.4, length(Stage.WINDUP) + 5);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                Vec3 c = boss.centre();
                boss.glide(new Vec3(Mth.lerp(0.7, c.x, at.x), Math.min(c.y, boss.floor() - DEEPEST), Mth.lerp(0.7, c.z, at.z)));
                boss.pace(0.8);
            }
            boss.swim(at.add(0, 11, 0), 0.95, 24, 0);
            if (boss.centre().y > boss.floor() + 8.5) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            double a = t * 0.06;
            boss.swim(at.add(Math.cos(a) * 7, 9.5, Math.sin(a) * 7), 0.42, 9, 0);          // one wide ring, never through itself
            Vec3 p = prey();
            boss.lookAt = p == null ? null : p.add(0, 1, 0);
        }
    }

    /** The roar it begins with: a cone of white streaks out of its mouth, the way it looks, opening and closing again. */
    private void heralds(int t) {
        if (t % 8 == 0) boss.shake(false);
        if (t % 2 != 0) return;
        double wide = 0.26 + 0.24 * Math.sin(Math.PI * t / 30);
        IGoByJake.quicreate.boss.entity.Harm.puffs(boss.level(), new IGoByJake.quicreate.boss.entity.Mote(0xFF7A2A, 1.3F + t * 0.026F, 19, IGoByJake.quicreate.boss.entity.Mote.RAYS), boss.centre().add(boss.getLookAngle().scale(1.5)), 0, boss.getLookAngle().scale(wide), 1);
    }

    /** Round overhead, weaving. Once a round it stops its aim where you are going, and one quick beam comes down there. */
    private final class Circle extends Move {
        private static final int LOOKS = 20, LOCKS = 32, FIRES = LOOKS + Dredge.AIMS, DONE = 43;
        private double angle;
        private Vec3 aim = Vec3.ZERO;

        Circle() {
            super("circle", 6, 62, 2);
        }

        @Override
        public void start() {
            Vec3 d = boss.centre().subtract(boss.middle());
            angle = Math.atan2(d.z, d.x);
        }

        private void fly() {
            angle += 0.036;
            double r = 16.5;
            boss.swim(boss.middle().add(Math.cos(angle + 0.45) * r, 9 + Math.sin(angle * 2) * 1.2, Math.sin(angle + 0.45) * r), 0.6, 9, 0.06);
        }

        @Override
        public void windup(int t) {
            fly();
        }

        @Override
        public void active(int t) {
            fly();
            if (t < LOOKS) return;
            if (t <= LOCKS) aim = aheadOrMiddle(FIRES - t + 2);
            Vec3 at = aim.add(0, 0.6, 0);
            if (t < DONE) boss.lookAt = at;
            else boss.lookAt = null;
            if (t == LOOKS) boss.say(SoundEvents.CROSSBOW_LOADING_END, 3F, 0.6F);
            if (t == LOCKS) warn(aim, 1.5, FIRES - LOCKS + 2);
            if (t < FIRES) boss.beam(Dredge.AIMING, at);
            else if (t < DONE) {
                if (t == FIRES) boss.say(SoundEvents.WARDEN_SONIC_BOOM, 3F, 1.7F);
                boss.beam(Dredge.FIRING, boss.at(aim, 0));
                boss.scorch(9);
            } else boss.beam(Dredge.NO_BEAM, null);
        }
    }

    /**
     * Still flying, it opens its mouth, and something grows in there for three seconds while it comes round to face you. Then it fires it,
     * and where that lands the crust is gone. Nothing stops it but an arrow into the ball while it grows. Then that goes off in its
     * mouth, down it comes, and it never tries it again.
     */
    private final class Ball extends Move {
        private static final int TURNS = 26, AIMS = 44, LOCKS = 54;
        private double angle;
        private Vec3 aim = Vec3.ZERO;

        Ball() {
            super("ball", 60, 14, 6);
        }

        @Override
        public void start() {
            Vec3 d = boss.centre().subtract(boss.middle());
            angle = Math.atan2(d.z, d.x);
            boss.say(SoundEvents.IRON_TRAPDOOR_OPEN, 4F, 0.5F);
        }

        @Override
        public void windup(int t) {
            Vec3 p = preyOrMiddle();
            if (t < TURNS) {                                        // on round, a little higher, while it starts
                angle += 0.045;
                boss.swim(boss.middle().add(Math.cos(angle + 0.45) * 15, 10.5, Math.sin(angle + 0.45) * 15), 0.55 - 0.012 * t, 11, 0);
            } else {                                                // and about, nose to you, the rest of it coming round behind
                Vec3 d = p.subtract(boss.centre()).multiply(1, 0, 1);
                double far = d.horizontalDistance();
                boss.swim(boss.centre().add(d.normalize().scale(4)).add(0, 0.12 * (boss.floor() + 9.5 - boss.centre().y), 0), far < 9 ? 0.07 : 0.17, 11, 0);
                boss.lookAt = p.add(0, 0.8, 0);
            }
            Vec3 at = boss.orb();
            double big = boss.orbSize(0);
            if (t == 6) boss.say(SoundEvents.BEACON_ACTIVATE, 5F, 0.8F);
            if (t % 7 == 0 && t > 6) boss.say(SoundEvents.BEACON_POWER_SELECT, 2.4F, (float) (0.6 + big));
            if (big < 1 && boss.level() instanceof net.minecraft.server.level.ServerLevel l) for (int i = 0; i < 4; i++) {
                Vec3 o = new Vec3(boss.getRandom().nextGaussian(), boss.getRandom().nextGaussian(), boss.getRandom().nextGaussian()).normalize().scale(3);
                l.sendParticles(new IGoByJake.quicreate.boss.entity.Mote(0xFF9A40, 2.2F, 10), at.x + o.x, at.y + o.y, at.z + o.z, 0, -o.x, -o.y, -o.z, 0.11);
            }
            if (t >= AIMS) {
                if (t <= LOCKS) aim = aheadOrMiddle(length(Stage.WINDUP) - t + 6);
                boss.lookAt = aim.add(0, 0.4, 0);
            }
            if (t == LOCKS) {
                warn(aim, 3.8, length(Stage.WINDUP) - LOCKS + 6);
                boss.say(SoundEvents.WARDEN_SONIC_CHARGE, 5F, 1.6F);
            }
            if (boss.popped()) boss.chokes();
        }

        @Override
        public void active(int t) {
            boss.lookAt = aim;
            boss.swim(boss.centre().subtract(aim.subtract(boss.centre()).normalize().scale(3)).add(0, 1, 0), 0.05, 1, 0);
            if (t != 0) return;
            Vec3 from = boss.orb(), to = boss.at(aim, 0.1), d = to.subtract(from);
            IGoByJake.quicreate.boss.entity.Shot.fire(boss, IGoByJake.quicreate.boss.entity.Shot.Kind.COMET, from, d.scale(1 / Math.max(5, d.length() / 2.6)), 6).lives(40).lands((s, on) -> boss.crater(s.middle()));
            boss.say(SoundEvents.WARDEN_SONIC_BOOM, 5F, 0.8F);
            boss.say(SoundEvents.FIRECHARGE_USE, 5F, 0.5F);
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFC05A, 1.8F, 9, IGoByJake.quicreate.boss.entity.Mote.BLOOM), from, 1, 0, 0);
            boss.shake(false);
            boss.glide(boss.centre().subtract(d.normalize().scale(0.9)));          // it kicks
        }

        @Override
        public void recover(int t) {
            boss.lookAt = null;
            boss.swim(boss.at(boss.centre(), 9).add(boss.heading.multiply(5, 0, 5)), 0.4, 12, 0);
        }
    }

    /**
     * Climbs, hangs with its jaws open, locks on, and comes down head first, through the crust and into the lava. Unless
     * somebody meets it with a shield: then it lands on its face instead.
     */
    private final class Bomb extends Move {
        private boolean through;

        Bomb() {
            super("bomb", 36, 70, 1);
        }

        @Override
        public void start() {
            through = false;
        }

        @Override
        public void windup(int t) {
            Vec3 p = boss.inside(aheadOrMiddle(12));
            if (t < 18) boss.spot = t == 0 ? p : boss.spot.lerp(p, 0.35);
            boss.swim(boss.spot.add(boss.centre().subtract(boss.spot).multiply(1, 0, 1).normalize().scale(5)).add(0, 15, 0), 0.62, 13, 0);
            boss.lookAt = boss.spot;
            if (t == 18) {
                warn(boss.spot, 3.6, length(Stage.WINDUP) - 18 + 11);
                boss.say(SoundEvents.TRIDENT_RIPTIDE_3, 3F, 0.5F);
                boss.say(SoundEvents.IRON_TRAPDOOR_OPEN, 4F, 0.5F);
            }
            if (t > 18 && t % 2 == 0) boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFF8A2A, 2.2F, 10), boss.centre().add(boss.getLookAngle().scale(1.4)), 5, 0.4, 0.03);       // the open mouth
        }

        @Override
        public void active(int t) {
            boss.lookAt = null;
            if (!through && parried()) return;
            Vec3 end = boss.at(boss.spot, 1.0);
            if (through) {
                if (boss.swim(boss.at(boss.spot, -DEEPEST), 1.1, 30, 0) < 2 || boss.centre().y < boss.floor() - DEEPEST + 0.3) boss.nextStage();
                return;
            }
            if (boss.swim(end, Math.min(1.7, 0.7 + t * 0.09), 30, 0) < 2.2 || boss.centre().y < boss.floor() + 1.2) {
                boss.drill(boss.spot, 2.6, true);
                boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.6F);
                boss.shake(true);
                boss.burst(Dredge.stone(), end, 120, 2, 0.4);
                boss.streaks(boss.at(boss.spot, 0.3), 32, 1.0, 0.15);
                for (LivingEntity e : boss.challengers()) {
                    Vec3 d = e.position().subtract(boss.spot);
                    if (d.horizontalDistance() < 4 && Math.abs(d.y) < 3) boss.strike(e, 12, Dredge.outward(d).scale(1.0).add(0, 0.5, 0));
                }
                through = true;
            }
        }
    }

    /** Stunned, knotted up and beating about. It hurts nobody: this is the time to hit it. */
    private final class Thrash extends Move {
        private Vec3 at = Vec3.ZERO;
        private double falls;

        Thrash() {
            super("thrash", 60, Dredge.STUN, 14);
        }

        @Override
        public void start() {
            at = boss.at(boss.spot, 1.0);
            falls = 0;
        }

        private void writhe(int t, double wild) {
            boss.heading = Dredge.turned(boss.heading, new Vec3(Math.cos(t * 0.31), 0.25 + Math.sin(t * 0.5) * 0.4, Math.sin(t * 0.31)), 12 * wild);
            Vec3 to = at.add(Math.sin(t * 0.29) * 0.7 * wild, Math.max(0, Math.sin(t * 0.42)) * 1.1 * wild, Math.cos(t * 0.23) * 0.7 * wild);
            boss.glide(boss.centre().lerp(to, 0.35));
        }

        @Override
        public void windup(int t) {                                 // down it comes, tumbling, all of it after the head
            Vec3 c = boss.centre();
            double left = c.y - at.y;
            if (left < 0.8 && t >= 5) {
                if (falls > 0.4) {
                    boss.say(SoundEvents.ANVIL_LAND, 4F, 0.4F);
                    boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.7F);
                    boss.shake(true);
                    boss.burst(Dredge.stone(), at, 90, 1.8, 0.4);
                    IGoByJake.quicreate.boss.entity.Field.ripple(boss, boss.at(at, 0), 9, 22, 0xFF7A2A, 0);
                }
                boss.nextStage();
                return;
            }
            falls = Math.min(1.5, falls + 0.09);
            boss.heading = Dredge.turned(boss.heading, new Vec3(Math.cos(t * 0.5), -1.1, Math.sin(t * 0.5)), 20);
            boss.glide(new Vec3(Mth.lerp(0.12, c.x, at.x) + Math.sin(t * 0.7) * 0.15, Math.max(at.y, c.y - falls), Mth.lerp(0.12, c.z, at.z) + Math.cos(t * 0.6) * 0.15));
            if (t % 2 == 0) boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0x3A3540, 2.6F, 24), c, 3, 0.4, 0.03);
        }

        @Override
        public void active(int t) {
            writhe(t, 1);
            if (boss.comesRound()) boss.nextStage();
            if (t % 7 == 0) boss.say(SoundEvents.CHAIN_FALL, 1.6F, 0.6F);
            if (t % 11 == 0) {
                boss.say(SoundEvents.IRON_GOLEM_HURT, 1.4F, 0.6F);
                boss.burst(Dredge.stone(), boss.at(boss.body.at(SerpentBody.SEGMENTS - 1), 0.1), 14, 0.4, 0.2);
            }
            if (t % 5 == 0) boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFF8A2A, 2F, 16), boss.centre(), 3, 0.5, 0.05);
        }

        @Override
        public void recover(int t) {
            boss.swim(at.add(0, 5, 0), 0.3, 18, 0);
        }
    }

    /** Rears up and goes through the crust head first where they are about to be, the whole length of it following through the one hole. */
    private final class Dive extends Move {
        private Vec3 over = Vec3.ZERO;

        Dive(String id, int windup) {
            super(id, windup, 60, 6);
        }

        @Override
        public void start() {
            Vec3 to = aheadOrMiddle(length(Stage.WINDUP) + 6).subtract(boss.position()).multiply(1, 0, 1);
            double far = Mth.clamp(to.length(), 4, 15);                 // not into its own neck, and no further than it can reach from here
            over = boss.inside(boss.position().add((to.lengthSqr() < 0.5 ? Dredge.outward(boss.heading) : to.normalize()).scale(far)));
            boss.spot = over;
        }

        @Override
        public void windup(int t) {
            boss.swim(boss.at(boss.position().lerp(over, 0.1), 7), 0.4, 14, 0);
            boss.lookAt = over;
            if (t == 0) warn(over, 2.5, length(Stage.WINDUP) + 14);
        }

        @Override
        public void active(int t) {
            boss.lookAt = null;
            if (parried()) return;
            if (!boss.under()) {
                Vec3 c = boss.centre();
                double flat = c.subtract(over).horizontalDistance();
                boss.swim(flat > 2 && c.y < boss.floor() + 4 && t < 30 ? boss.at(over, 5.5) : over.add(0, -6, 0), 0.8, t < 30 ? 15 : 40, 0);
            } else if (boss.swim(over.add(boss.heading.multiply(4, 0, 4)).add(0, -5, 0), 0.8, 14, 0) < 2 || boss.centre().y < boss.floor() - DEEPEST + 0.3) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.swim(boss.centre().add(boss.heading.multiply(5, 0, 5)), 0.5, 10, 0.3);
        }
    }

    /** Hunts from below. All you see is heat coming up through the crust, closer and closer. */
    private final class Stalk extends Move {
        Stalk() {
            super("stalk", 8, 190, 1);
        }

        private void hunt(int t) {
            Vec3 p = boss.inside(preyOrMiddle());
            boss.swim(new Vec3(p.x, boss.floor() - 4.2, p.z), 0.42 + boss.phaseIndex() * 0.05, 8, 0.45);
            if (t % 14 == 0) boss.say(SoundEvents.LAVA_AMBIENT, 2.5F, 0.6F);
        }

        @Override
        public void windup(int t) {
            hunt(t);
        }

        @Override
        public void active(int t) {
            hunt(t);
            Vec3 p = boss.inside(preyOrMiddle());
            if (t > 14 && boss.centre().subtract(p).horizontalDistance() < 1.8 || t >= 188) {
                boss.spot = p;
                boss.startMove(breach);
            }
        }
    }

    /** The bite: the spot is fixed, it boils, and up it comes, high out of the crust. */
    private final class Breach extends Move {
        Breach() {
            super("breach", 12, 30, 1);
        }

        @Override
        public void windup(int t) {
            boss.swim(boss.at(boss.spot, -DEEPEST), 0.8, 30, 0);
            boss.wake(boss.spot, 2 + t / 3, true);
            if (t == 0) warn(boss.spot, 2.6, 17);
            if (t % 4 == 0) boss.say(SoundEvents.LAVA_POP, 3F, 0.6F + t * 0.05F);
            if (t == 8) boss.shake(false);
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.glide(boss.at(boss.spot, -DEEPEST));
                boss.heading = new Vec3(0, 1, 0);
                boss.pace(1.1);
            }
            boolean was = boss.under();
            boss.swim(boss.at(boss.spot, 9), 1.15, 20, 0);
            if (was && !boss.under() && boss.phaseIndex() >= 1) spit();
            if (boss.centre().y > boss.floor() + 4.6) boss.nextStage();
        }

        /** Slag over a few of its old holes, and one near you. */
        private void spit() {
            List<Vec3> at = new ArrayList<>(boss.holes);
            at.removeIf(h -> h.subtract(boss.spot).horizontalDistance() < 4);
            java.util.Collections.shuffle(at);
            for (int i = 0; i < Math.min(3 + boss.phaseIndex(), at.size()); i++) SlagGlob.fling(boss, at.get(i), 28 + i * 3);
            if (prey() != null) SlagGlob.fling(boss, boss.inside(preyOrMiddle()), 30);
            boss.say(SoundEvents.FIRECHARGE_USE, 2F, 0.6F);
        }

        @Override
        public void recover(int t) {
            boss.swim(boss.at(boss.spot, 5.2), 0.2, 12, 0);
        }
    }

    /** Its head goes round low like the end of a whip. It hurts nobody; it sends everyone near it flying. */
    private final class Lash extends Move {
        private Vec3 at = Vec3.ZERO;
        private double angle;
        private final java.util.Set<LivingEntity> gone = new java.util.HashSet<>();

        Lash() {
            super("lash", 7, 13, 5);
        }

        @Override
        public void start() {
            gone.clear();
            at = boss.inside(boss.position());
            Vec3 d = preyOrMiddle().subtract(at);
            angle = Math.atan2(d.z, d.x) - 1.9;
            boss.say(SoundEvents.CHAIN_FALL, 3F, 0.5F);
        }

        private Vec3 end(double r, double y) {
            return boss.at(at.add(Math.cos(angle) * r, 0, Math.sin(angle) * r), y);
        }

        @Override
        public void windup(int t) {
            Vec3 to = end(3, 3.4);
            boss.heading = Dredge.turned(boss.heading, to.subtract(at), 24);
            boss.glide(boss.centre().lerp(to, 0.3));
        }

        @Override
        public void active(int t) {
            if (t == 0) {
                boss.say(SoundEvents.TRIDENT_RIPTIDE_1, 3F, 0.6F);
                boss.burst(ParticleTypes.SWEEP_ATTACK, boss.at(at, 1), 6, 2.5, 0);
            }
            angle += 0.5;
            Vec3 to = end(4.6, 1.5);
            boss.heading = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            boss.glide(boss.centre().lerp(to, 0.7));
            for (LivingEntity e : boss.challengers()) {
                Vec3 d = e.position().subtract(at);
                if (gone.contains(e) || d.horizontalDistance() > 8 || d.y > 5) continue;
                if (t < 12 && Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(d.z, d.x) - angle))) > 45) continue;
                gone.add(e);
                boss.shove(e, 0.5);
            }
        }

        @Override
        public void recover(int t) {
            boss.swim(boss.at(at, 6), 0.4, 24, 0);
        }
    }

    /**
     * It stands high out of its hole and looks at you. Then it turns its head away to its left, and back it comes past you to the other side
     * with its head down low and a beam in its mouth that cuts along just over the floor, out to a little past where you are. In under its chin,
     * or behind a pillar. In the last stretch it comes back the other way.
     */
    private final class Spin extends Move {
        private static final int LOCKS = 15, AWAY = 29, TAKES = 26;
        private static final double SIDE = Math.toRadians(70);
        /** So far past you it reaches: it goes through you, not along the ground in front of you. */
        private static final double PAST = 3.5;
        private double base, angle, far;

        Spin() {
            super("spin", 37, TAKES * 2 + 10, 7);
        }

        private boolean back() {
            return boss.phaseIndex() > 1;
        }

        private void stands(int t) {
            boss.swim(boss.at(boss.spot, t < LOCKS ? 6.6 : 3.5).add(Math.sin(t * 0.11) * 0.8, 0.3 * Math.sin(t * 0.2), Math.cos(t * 0.11) * 0.8), t < LOCKS ? 0.14 : 0.24, 12, 0);
            boss.lookAt = end();
        }

        private Vec3 end() {
            return boss.at(boss.spot.add(Math.cos(angle) * far, 0, Math.sin(angle) * far), 0.35);
        }

        @Override
        public void start() {
            boss.spot = boss.inside(boss.position());
        }

        @Override
        public void windup(int t) {
            if (t <= LOCKS) {
                Vec3 d = preyOrMiddle().subtract(boss.spot).multiply(1, 0, 1);
                if (d.lengthSqr() < 0.1) d = Dredge.outward(boss.heading);
                base = angle = Math.atan2(d.z, d.x);
                far = Mth.clamp(d.length() + PAST, 7, 25);           // only once whoever it threw off has come down again
            }
            if (t == 0) {
                boss.say(SoundEvents.RAVAGER_ROAR, 4F, 0.6F);
                for (LivingEntity e : boss.challengers()) {        // whoever is still there
                    Vec3 d = e.position().subtract(boss.spot);
                    if (d.horizontalDistance() < 6.5 && Math.abs(d.y) < 4) boss.shove(e, 0.7);
                }
            }
            if (t == LOCKS) IGoByJake.quicreate.boss.entity.Field.fan(boss, boss.at(boss.spot, 0), new Vec3(Math.cos(base), 0, Math.sin(base)), 70, Math.min(26, far + 1), length(Stage.WINDUP) - LOCKS).turns(1);
            if (t > LOCKS) angle = base - SIDE * Mth.clamp(IGoByJake.quicreate.boss.body.Gait.ease(Mth.clamp((t - LOCKS) / (double) (AWAY - LOCKS), 0, 1)), 0, 1);
            if (t == AWAY - 6) boss.say(SoundEvents.WARDEN_SONIC_CHARGE, 4F, 1.5F);
            if (t == AWAY - 9) IGoByJake.quicreate.boss.entity.Ray.cast(boss, () -> !boss.doing("spin") || boss.stage() == Stage.RECOVER ? null : new Vec3[]{boss.orb(), end()}, 0.6, length(Stage.WINDUP) - AWAY + 9, TAKES * (back() ? 2 : 1) + (back() ? 8 : 0), 0xFF3A14, 10).and(0xFFC24A).strands();
            if (t > AWAY - 6) boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFC05A, 2.4F, 8), boss.orb(), 3, 0.2, 0.05);
            stands(t);
        }

        @Override
        public void active(int t) {
            if (t == 0 || back() && t == TAKES + 8) {
                boss.say(SoundEvents.WARDEN_SONIC_BOOM, 4F, 1.3F);
                boss.shake(false);
            }
            double p = t < TAKES ? (t + 1) / (double) TAKES : t < TAKES + 8 ? 1 : 1 - (t - TAKES - 7) / (double) TAKES;
            p = Mth.clamp(p, 0, 1);
            angle = base - SIDE + 2 * SIDE * (0.35 * p + 0.65 * p * p * (3 - 2 * p));
            double now = Mth.clamp(preyOrMiddle().subtract(boss.spot).horizontalDistance() + PAST, 6.5, 26);
            far += Mth.clamp(now - far, -0.3, 0.3);                 // it reaches after you, as fast as you run
            stands(t + 37);
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFC05A, 2.4F, 14, IGoByJake.quicreate.boss.entity.Mote.CRUMB), end(), 4, 0.25, 0.08);
            boss.burst(Dredge.stone(), end(), 5, 0.25, 0.2);
            if (t >= (back() ? TAKES * 2 + 8 : TAKES)) boss.nextStage();
        }

        @Override
        public void recover(int t) {
            boss.lookAt = null;
            boss.swim(boss.at(boss.spot, 6.6), 0.14, 12, 0);
        }
    }

    /** Draws back, then its three jaws close where you were standing. */
    private final class Snap extends Move {
        private Vec3 at = Vec3.ZERO;
        private boolean bitten;

        Snap() {
            super("snap", 14, 11, 8);
        }

        @Override
        public void start() {
            bitten = false;
        }

        @Override
        public void windup(int t) {
            if (t < 5) at = preyOrMiddle();
            if (t == 5) IGoByJake.quicreate.boss.entity.Field.warn(boss, boss.at(at, 0), 1.7, 13).breaks();
            Vec3 back = boss.position().subtract(at).multiply(1, 0, 1);
            boss.swim(boss.at(boss.spot, 5.5).add((back.lengthSqr() < 0.1 ? Vec3.ZERO : back.normalize()).scale(2.5)), 0.3, 16, 0);
            boss.lookAt = at.add(0, 1, 0);
            if (t == 4) boss.say(SoundEvents.RAVAGER_ROAR, 1.5F, 1.3F);
        }

        @Override
        public void active(int t) {
            Vec3 from = boss.at(boss.spot, 4), way = at.add(0, 1, 0).subtract(from);
            Vec3 to = way.length() > 9.5 ? from.add(way.normalize().scale(9.5)) : at.add(0, 1.1, 0);
            if (t == 0) boss.pace(0.8);
            boss.swim(to.y < boss.floor() + 1.1 ? boss.at(to, 1.1) : to, 1.2, 40, 0);
            boss.lookAt = null;
            if (t == 5) boss.say(SoundEvents.IRON_TRAPDOOR_CLOSE, 3F, 0.5F);
            for (LivingEntity e : boss.challengers()) {
                if (bitten || !e.getBoundingBox().intersects(boss.getBoundingBox().inflate(0.5))) continue;
                bitten = true;
                boss.smashes(e, 11, Dredge.outward(e.position().subtract(boss.position())).scale(1.0).add(0, 0.45, 0));
            }
        }

        @Override
        public void recover(int t) {
            boss.swim(boss.at(boss.spot, 5), 0.42, 20, 0);
        }
    }

    /**
     * In and out of the crust like a needle. Four patterns: after you, stitch by stitch; a star with you in the middle; small stitches in a
     * ring round you; or straight across the crust like a seam, one of them right where you are.
     */
    private final class Stitch extends Move {
        private static final int CHASE = 0, STAR = 1, HEM = 2, SEAM = 3;
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO, round = Vec3.ZERO;
        private int pattern = -1, hop, times, k, done;
        private double angle;

        Stitch() {
            super("stitch", 14, 190, 4);
        }

        private Vec3 point(double a, double r) {
            return boss.inside(round.add(Math.cos(a) * r, 0, Math.sin(a) * r));
        }

        @Override
        public void start() {
            int last = pattern;
            while (pattern == last) pattern = boss.getRandom().nextInt(4);
            hop = new int[]{24, 22, 17, 16}[pattern];
            times = new int[]{4, 5, 6, 4}[pattern];
            k = done = 0;
            round = boss.inside(preyOrMiddle());
            Vec3 d = boss.centre().subtract(round).multiply(1, 0, 1);
            angle = Math.atan2(d.z, d.x);
            from = point(angle, new double[]{9, 7, 7.5, 13}[pattern]);
        }

        @Override
        public void windup(int t) {
            boss.swim(boss.at(from, -6.5), 0.95, 26, 0);
            if (pattern == SEAM && t == 4) {                        // all of the seam shows at once
                Vec3 way = Dredge.outward(round.subtract(from));
                IGoByJake.quicreate.boss.entity.Field.lane(boss, boss.at(from, 0), boss.at(from.add(way.scale(26)), 0), 3.4, 12, 0.42);
            }
        }

        private Vec3 next() {
            return switch (pattern) {
                case STAR -> point(angle + Math.PI * 0.8 * (done + 1), 7);
                case HEM -> point(angle + Math.PI / 3 * (done + 1), 7.5);
                case SEAM -> boss.inside(from.add(Dredge.outward(round.subtract(point(angle, 13))).scale(6.6)));
                default -> {
                    Vec3 p = boss.inside(done % 2 == 0 ? preyOrMiddle() : aheadOrMiddle(hop * 0.7));
                    yield p.subtract(from).horizontalDistance() < 6 ? boss.inside(from.add(Dredge.outward(p.subtract(from)).scale(6))) : p;
                }
            };
        }

        @Override
        public void active(int t) {
            if (k == 0) {
                if (done > 0) from = to;
                if (done >= times) {
                    boss.nextStage();
                    return;
                }
                to = next();
                boss.spot = to;
                boss.say(SoundEvents.TRIDENT_RIPTIDE_2, 2F, pattern >= HEM ? 0.8F : 0.6F);
                if (pattern != SEAM) warn(to, 2.3, hop - 3);
            }
            double f = (k + 1.0) / hop, high = pattern >= HEM ? 9.6 : 13;
            Vec3 bulge = Dredge.outward(to.subtract(from)).cross(new Vec3(0, 1, 0)).scale((pattern == SEAM ? 0.8 : 3.2) * Math.sin(f * Math.PI));       // to its right, so that on the way back it goes past itself
            Vec3 next = from.lerp(to, f).add(bulge).add(0, -6 + Math.sin(f * Math.PI) * high, 0);
            Vec3 d = next.subtract(boss.centre());
            if (d.lengthSqr() > 1.0E-3) boss.heading = d.normalize();
            boss.glide(k < 3 ? boss.centre().lerp(next, 0.5) : next);
            if (k > hop / 2 && parried()) return;
            if (++k >= hop) {
                k = 0;
                done++;
            }
        }
    }

    /**
     * Jaws half open and turning like a saw, it goes round you in a ring that closes, and it eats the ground as it goes. What is left is a small
     * island of rock with you on it. The rest sets again, in time.
     */
    private final class Constrict extends Move {
        private static final double WIDE = 14, TIGHT = 6.6, BITES = 1.9;
        private static final int TAKES = 100, DOWN = 23;
        private double angle;
        private Vec3 at = Vec3.ZERO;

        Constrict() {
            super("constrict", DOWN, TAKES, 6);
        }

        private Vec3 ring(double r, double y) {
            return new Vec3(at.x + Math.cos(angle) * r, boss.floor() + y, at.z + Math.sin(angle) * r);
        }

        @Override
        public void start() {
            Vec3 p = boss.inside(preyOrMiddle()).subtract(boss.middle());
            at = boss.middle().add(p.length() > 9 ? p.normalize().scale(9) : p);
            Vec3 d = boss.centre().subtract(at);
            angle = Math.atan2(d.z, d.x);
            boss.say(SoundEvents.IRON_TRAPDOOR_OPEN, 4F, 0.5F);
        }

        @Override
        public void windup(int t) {                                 // down in a long curve, onto the ring it is going to run
            angle += 0.052;
            boss.swim(ring(WIDE, Mth.lerp(t / (double) DOWN, 6, 0.8)), 1.25, 28, 0);
            if (t % 6 == 0) boss.say(SoundEvents.GRINDSTONE_USE, 3F, 0.4F + t * 0.01F);
            if (t == 1) boss.stands(at, TIGHT - 1.2);
            if (t == 4) for (int i = 0; i < 10; i++) {              // where the ground will go
                double a = Math.PI * 2 * i / 10;
                warn(at.add(Math.cos(a) * WIDE, 0, Math.sin(a) * WIDE), 2, DOWN - 4);
            }
        }

        @Override
        public void active(int t) {
            double r = Mth.lerp(t / (double) TAKES, WIDE, TIGHT);
            angle += 1.575 / r;
            Vec3 to = ring(r, 0.7), d = to.subtract(boss.centre());
            if (d.lengthSqr() > 1.0E-3) boss.heading = d.normalize();
            boss.glide(boss.centre().lerp(to, t < 10 ? 0.4 : 0.9));
            boss.eats(boss.centre().add(boss.heading.scale(0.6)), BITES);
            if (t % 3 == 0) boss.say(SoundEvents.GRINDSTONE_USE, 2.4F, 0.5F + t * 0.002F);
            if (t % 9 == 0) boss.shake(false);
            Vec3 mouth = boss.at(boss.centre().add(boss.heading.scale(1.2)), 0.2);
            boss.burst(Dredge.stone(), mouth, 10, 0.5, 0.35);
            if (t % 2 == 0) boss.burst(ParticleTypes.LAVA, mouth, 2, 0.4, 0);
            for (LivingEntity e : boss.challengers()) {
                if (!boss.touches(e.getBoundingBox())) continue;
                Vec3 in = Dredge.outward(at.subtract(e.position()));
                boss.strike(e, 7, in.scale(0.6).add(0, 0.4, 0));
            }
        }

        @Override
        public void recover(int t) {
            boss.swim(boss.at(at.add(Math.cos(angle) * 12, 0, Math.sin(angle) * 12), 10), 0.7, 18, 0);
        }
    }

    private static net.minecraft.core.particles.ParticleOptions streak() {
        return IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A);
    }

    /** A stretch of the fight is over: it boils over, throwing everyone back. */
    private final class Overheat extends Move {
        private Vec3 at = Vec3.ZERO;

        Overheat() {
            super("overheat", 14, 30, 8);
        }

        @Override
        public void start() {
            at = boss.inside(boss.position());
        }

        @Override
        public void windup(int t) {
            boss.swim(boss.at(at, 6), 0.4, 20, 0);
        }

        @Override
        public void active(int t) {
            boss.swim(boss.at(at, 6).add(Math.sin(t * 0.09) * 6, 1, Math.cos(t * 0.09) * 6), 0.42, 14, 0);
            if (t == 0) {
                boss.roar();
                for (LivingEntity e : boss.challengers()) {
                    Vec3 d = e.position().subtract(at);
                    if (d.horizontalDistance() < 9) boss.strike(e, 4, Dredge.outward(d).scale(1.3).add(0, 0.45, 0));
                }
            }
            if (t % 3 == 0) boss.streaks(boss.centre(), 28, 1.2, 0.5);
            if (t % 5 == 0) boss.burst(ParticleTypes.LAVA, boss.centre(), 14, 1, 0);
        }

        @Override
        public void recover(int t) {
            boss.swim(boss.at(at, 5), 0.2, 12, 0);
        }
    }

    /**
     * Circles as ever and goes off piece by piece, from the tail to the head, while the circle winds in over the middle and up. Then there is
     * only the head: the last blast throws it up a little, it goes slowly over backwards, once, and comes down mouth first, thirty degrees off
     * straight. It bounces once and sticks. Light leaks out round it, and it burns
     * a way down into the factory from where it lies. Then that goes off too.
     */
    private final class Death extends Move {
        private static final int PIECES = SerpentBody.SEGMENTS * 5 - 4, FALLS = Dredge.FALLS, BOUNCES = FALLS + 10, BURNS = BOUNCES + 14, CUTS = 22, DARK = BURNS + CUTS + 10, ENDS = DARK + 10;
        private static final double TOSS = 1.9;
        private Vec3 at = Vec3.ZERO, entry = Vec3.ZERO, way = new Vec3(0, 0, 1), from = Vec3.ZERO, speed = Vec3.ZERO, speedNow = Vec3.ZERO;
        private double angle, wide, high, turns;
        private int cut;
        @Nullable
        private WayDown down;

        Death() {
            super("death", 40, PIECES, ENDS + 2);
        }

        @Override
        public void start() {
            at = boss.inside(boss.position());
            down = WayDown.under(boss);
            entry = down == null ? boss.middle() : down.entry();
            way = down == null ? new Vec3(0, 0, 1) : down.way;
            cut = 0;
            boss.roar();
        }

        /** So high over where it goes in, on the line of its light. */
        private Vec3 over(double up) {
            return boss.at(entry, up).subtract(way.scale(WayDown.LEAN * up));
        }

        private Vec3 slanting(double k) {
            return way.scale(Math.sin(Math.PI / 6 * k)).add(0, -Math.cos(Math.PI / 6 * k), 0);
        }

        @Override
        public void windup(int t) {
            boss.swim(boss.at(at.lerp(entry, ease(t / 40.0)), 9).add(Math.sin(t * 0.055) * 7, 0.6 * Math.sin(t * 0.1), Math.cos(t * 0.055) * 7), 0.42, 12, 0);
            if (t % 6 == 0) boss.streaks(boss.centre(), 10, 0.6, 1);
        }

        private double radius(double u) {
            return Mth.lerp(ease(u), Math.max(4, wide), 1.6);
        }

        /** From however it was flying into the spiral, which is as long as it has to be for its last turn to point the way the head falls. */
        private void winds() {
            from = boss.centre();
            speed = boss.heading.scale(0.4);
            Vec3 off = from.subtract(entry).multiply(1, 0, 1);
            wide = off.length();
            high = Mth.clamp(from.y - boss.floor(), 6, 11);
            angle = Math.atan2(off.z, off.x);
            int sense = boss.heading.z * Math.cos(angle) - boss.heading.x * Math.sin(angle) >= 0 ? 1 : -1;
            double all = 0, last = sense > 0 ? Math.atan2(-way.x, way.z) : Math.atan2(way.x, -way.z);
            for (int i = 0; i < PIECES; i++) all += Mth.lerp(i / (PIECES - 1.0), 0.385, 0.58) / radius(i / (PIECES - 1.0));
            double wrong = angle + sense * all - last;
            wrong -= Math.PI * 2 * Math.round(wrong / (Math.PI * 2));
            turns = sense - wrong / all;
        }

        @Override
        public void active(int t) {
            if (t == 0) winds();
            double u = Math.min(1, t / (PIECES - 1.0)), r = radius(u);
            angle += Mth.lerp(u, 0.385, 0.58) * turns / r;
            Vec3 to = boss.at(entry, Mth.lerp(ease(u), high, 14.2) + 0.6 * Math.sin(angle * 1.8) * (1 - u)).add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
            to = from.add(speed.scale(t + 1)).lerp(to, ease((t + 1) / 16.0));
            goes(to, Mth.lerp(u, 14, 26));
            if (t % 5 != 0) return;
            Vec3 p = boss.body.at(Math.max(0, SerpentBody.SEGMENTS - 1 - t / 5));
            boss.burst(ParticleTypes.EXPLOSION, p, 2, 0.4, 0);
            boss.burst(ParticleTypes.LAVA, p, 10, 0.4, 0);
            boss.streaks(p, 9, 0.8, 0.8);
            boss.say(SoundEvents.GENERIC_EXPLODE, 1.5F, 1.2F - t * 0.006F);
            boss.shake(false);
        }

        private void goes(Vec3 to, double turn) {
            Vec3 v = to.subtract(boss.centre());
            speedNow = v;
            boss.heading = Dredge.turned(boss.heading, v, turn);
            boss.glide(to);
        }

        @Override
        public void recover(int t) {
            Vec3 lies = over(1.75);
            if (t == 0) {
                from = boss.centre();
                speed = speedNow;
                boss.looking = slanting(1);                        // so it ends; how it turns until then is for drawing (Dredge.flip)
                boss.mend();                                       // the floor is whole; what comes now stays
                boss.say(SoundEvents.ENDER_DRAGON_GROWL, 3.5F, 0.4F);
            }
            if (t < FALLS) {
                // thrown: as high as TOSS over where it was, and down from there under one and the same pull
                double n = t + 1, q = n / FALLS, drop = Math.max(0, from.y - lies.y), s = (Math.sqrt(2 * TOSS) + Math.sqrt(2 * TOSS + 2 * drop)) / FALLS;
                Vec3 to = from.scale(2 * q * q * q - 3 * q * q + 1).add(speed.scale(FALLS * (q * q * q - 2 * q * q + q))).add(lies.scale(3 * q * q - 2 * q * q * q));
                boss.heading = slanting(1);
                boss.glide(new Vec3(to.x, t == FALLS - 1 ? lies.y : from.y + s * Math.sqrt(2 * TOSS) * n - s * s * n * n / 2, to.z));
                if (t == FALLS - 1) lands();
            } else if (t < BOUNCES) {
                double q = (t - FALLS) / (double) (BOUNCES - FALLS);
                boss.heading = Dredge.turned(boss.heading, slanting(Mth.lerp(q, 1.7, 1)), 10);
                boss.glide(lies.add(way.scale(-0.25 * Math.sin(q * Math.PI))).add(0, 4.2 * q * (1 - q), 0));
                if (t == BOUNCES - 1) {
                    boss.say(SoundEvents.ANVIL_LAND, 1.5F, 0.6F);
                    boss.burst(Dredge.stone(), boss.at(entry, 0.3), 40, 0.8, 0.2);
                    if (down != null) down.walls();
                }
            } else if (t < BURNS) {
                boss.heading = Dredge.turned(boss.heading, slanting(1), 8);
                boss.glide(lies.add(way.scale(0.03 * Math.sin(t * 4))).add(0, 0.02 * Math.sin(t * 5), 0));
                if (t == BOUNCES + 4) boss.say(SoundEvents.BEACON_ACTIVATE, 4F, 0.6F);
                if (t > BOUNCES + 5 && t % 2 == 0) leaks((t - BOUNCES - 5) / 2 + 1);
                if (t == BURNS - 1) {
                    from = lies;
                    speed = Vec3.ZERO;
                    IGoByJake.quicreate.boss.entity.Ray.cast(boss, () -> boss.stage() != Stage.RECOVER || boss.stageTicks() >= DARK ? null : new Vec3[]{boss.orb(), light()}, 1.1, 1, DARK, 0xFF3A14, 0).and(0xFFC24A).through();
                }
            } else {
                burns(t, t - BURNS, lies);
            }
        }

        /** Where its light ends: on the lowest layer that is left, or on the floor of the room. */
        private Vec3 light() {
            double deep = down == null ? 1 : down.light();
            return boss.at(entry, -deep).add(way.scale(WayDown.LEAN * deep));
        }

        private void lands() {
            Vec3 on = boss.at(entry, 0.3);
            boss.say(SoundEvents.ANVIL_LAND, 4F, 0.4F);
            boss.say(SoundEvents.GENERIC_EXPLODE, 3F, 0.7F);
            boss.shake(true);
            boss.burst(Dredge.stone(), on, 110, 1.4, 0.35);
            for (LivingEntity e : boss.challengers()) if (e.position().distanceTo(on) < 4) boss.shove(e, 0.4);
        }

        /** Light out from under it, all round. */
        private void leaks(int count) {
            Vec3 on = boss.at(entry, 0.15);
            boss.streaks(on, 3 + count, 0.7, 0.25);
            boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFC24A, 2.2F, 9), on, 4 + count, 0.8, 0.12);
        }

        private void burns(int t, int c, Vec3 lies) {
            if (c == 0) {
                boss.say(SoundEvents.BEACON_DEACTIVATE, 5F, 0.5F);
                boss.say(SoundEvents.BLAZE_SHOOT, 5F, 0.4F);
                boss.shake(true);
            }
            if (t < DARK) {
                Vec3 to = lies.add(way.scale(-0.45 * Math.exp(-c * 0.25) + 0.05 * Math.sin(t * 3))).add(0, 0.8 * Math.exp(-c * 0.22) + 0.06 * Math.sin(t * 2.1), 0);
                speed = speed.add(to.subtract(boss.centre()).scale(0.3)).scale(0.55);          // it kicks, and holds
                boss.glide(boss.centre().add(speed));
                int want = down == null ? 0 : Mth.ceil(down.deep() * Math.min(1, (c + 1.0) / CUTS));
                while (cut < want) {
                    down.cuts();
                    cut++;
                }
                if (c % 3 == 0 && c < CUTS) {
                    boss.burst(Dredge.stone(), light().add(0, 0.5, 0), 24, 0.7, 0.3);
                    boss.burst(ParticleTypes.LAVA, light().add(0, 0.5, 0), 5, 0.5, 0);
                    boss.say(SoundEvents.LAVA_EXTINGUISH, 2F, 0.5F);
                }
                if (c % 2 == 0) leaks(7);
                if (c % 8 == 0) boss.shake(false);
            } else if (t == DARK) {
                boss.say(SoundEvents.WARDEN_DEATH, 4F, 0.5F);
            } else if (t == ENDS) {
                boss.streaks(boss.centre(), 60, 1.6, 0.8);
                boss.burst(ParticleTypes.EXPLOSION_EMITTER, boss.centre(), 1, 0, 0);
                boss.burst(new IGoByJake.quicreate.boss.entity.Mote(0xFFB040, 4F, 18), boss.centre(), 90, 0.8, 0.5);
                boss.say(SoundEvents.GENERIC_EXPLODE, 4F, 0.5F);
                boss.end(boss.at(entry.subtract(way.scale(3.6)), 0.1));                       // what it had in it lies behind it, not down the hole
            }
        }

        private static double ease(double t) {
            t = Mth.clamp(t, 0, 1);
            return t * t * (3 - 2 * t);
        }
    }
}
