package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The volcano's hall guards: one Prowler per maze level, kept close the way the Mars sandstorms are.
 * <ul>
 *   <li>Every 2 seconds, for each volcano with a player on or near it, each level that has no guard gets one, in one
 *       of its chambers (guard posts) away from players, else in one of its halls. Guards are kept (never
 *       despawned); spares are removed. A killed guard comes back after {@code mobs.respawn_ticks}.</li>
 *   <li>A guard patrols its own level junction to junction, carrying on the way it was going and leaning toward the
 *       nearest player within {@code hunt}. When a player on its level is more than {@code leash} blocks off, it heads
 *       for them along the halls, so you can't leave it behind. Chased off its level, it walks back. Seeing a
 *       player, its own AI takes over and attacks.</li>
 * </ul>
 * And its Watchers: see {@link #watch}.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class VolcanoGuards {

    private static final ResourceLocation PROWLER = new ResourceLocation("cataclysm", "the_prowler");
    static final String VOLCANO = "QuicreateGuardVolcano", FLOOR = "QuicreateGuardFloor";
    private static final ResourceLocation WATCHER = new ResourceLocation("cataclysm", "the_watcher");
    static final String CRATER = "QuicreateCraterWatcher";
    /** When a Watcher of this volcano's crater last died, by game time. Not saved either. */
    private static final Map<Long, Long> LOST = new HashMap<>();
    /** When each (volcano, level) guard was killed, by game time. Not saved: a restart brings them all back. */
    private static final Map<Long, Long> KILLED = new HashMap<>();

    private VolcanoGuards() {
    }

    private static long key(long volcano, int floor) {
        return volcano * 31 + floor;
    }

    static boolean isGuard(net.minecraft.world.entity.Entity e) {
        return e.getPersistentData().contains(FLOOR);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || !(event.getEntity() instanceof PathfinderMob mob) || !isGuard(mob)) return;
        mob.goalSelector.addGoal(4, new Patrol(mob));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        var e = event.getEntity();
        if (e.level() instanceof ServerLevel level && e.getPersistentData().getBoolean(CRATER)) {
            for (VolcanoField.Plan plan : VolcanoField.plansNear(level, e.blockPosition(), 16)) LOST.put((long) plan.salt, level.getGameTime());
        }
        if (e.level().isClientSide() || !isGuard(e)) return;
        KILLED.put(key(e.getPersistentData().getLong(VOLCANO), e.getPersistentData().getInt(FLOOR)), e.level().getGameTime());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % 40 != 0 || !level.dimension().location().equals(VolcanoField.VENUS) || level.players().isEmpty()) return;
        Set<VolcanoField.Plan> done = new HashSet<>();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            for (VolcanoField.Plan plan : VolcanoField.plansNear(level, p.blockPosition(), 16)) {
                if (done.add(plan)) manage(level, plan);
            }
        }
    }

    private static void manage(ServerLevel level, VolcanoField.Plan plan) {
        long volcano = plan.salt;
        double reach = plan.set.layout().radius() + 64;
        AABB box = new AABB(plan.center.x() - reach, level.getMinBuildHeight(), plan.center.z() - reach,
                plan.center.x() + reach, level.getMaxBuildHeight(), plan.center.z() + reach);
        Map<Integer, PathfinderMob> byFloor = new HashMap<>();
        for (PathfinderMob m : level.getEntitiesOfClass(PathfinderMob.class, box,
                e -> isGuard(e) && e.getPersistentData().getLong(VOLCANO) == volcano)) {
            int floor = m.getPersistentData().getInt(FLOOR);
            if (byFloor.containsKey(floor)) m.discard();   // a spare (e.g. one loaded back in after a new one was made)
            else byFloor.put(floor, m);
        }
        long now = level.getGameTime();
        watch(level, plan, box, now);
        for (int k = 0; k < plan.levels.size(); k++) {
            if (byFloor.containsKey(k)) continue;
            Long killed = KILLED.get(key(volcano, k));
            if (killed != null && now - killed < plan.set.mobs().respawnTicks()) continue;
            spawn(level, plan, k);
        }
    }

    /** The Watchers on the inside of the crater. The factory's list never got one out there: nothing may spawn by itself on a volcano. */
    private static void watch(ServerLevel level, VolcanoField.Plan plan, AABB box, long now) {
        int want = plan.set.mobs().watchers();
        var type = ForgeRegistries.ENTITY_TYPES.getValue(WATCHER);
        if (want <= 0 || !ForgeRegistries.ENTITY_TYPES.containsKey(WATCHER) || type == null) return;
        Long lost = LOST.get((long) plan.salt);
        if (lost != null && now - lost < 1200) return;
        int there = level.getEntitiesOfClass(PathfinderMob.class, box, e -> e.getPersistentData().getBoolean(CRATER)).size();
        java.util.Random rnd = new java.util.Random(level.getRandom().nextLong());
        for (int i = 0; i < 40 && there < want; i++) {
            BlockPos pos = VolcanoField.onTheInside(level, plan, rnd);
            if (pos == null) continue;
            double near = Double.MAX_VALUE;
            for (ServerPlayer p : level.players()) if (!p.isSpectator()) near = Math.min(near, p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
            if (near < 24 * 24 || near > 110 * 110 || !level.noCollision(type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) continue;
            if (!(type.create(level) instanceof PathfinderMob mob)) return;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rnd.nextFloat() * 360F, 0);
            mob.getPersistentData().putBoolean(CRATER, true);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(mob);
            there++;
        }
    }

    private static void spawn(ServerLevel level, VolcanoField.Plan plan, int k) {
        java.util.Random rnd = new java.util.Random(level.getRandom().nextLong());
        List<Integer> spots = new ArrayList<>();
        for (int post : plan.posts) if (plan.levelOf(post) == k && plan.dug(post)) spots.add(post);
        Collections.shuffle(spots, rnd);
        List<Integer> halls = plan.cellsOf(k);
        if (halls.isEmpty()) return;
        Collections.shuffle(halls, rnd);
        spots.addAll(halls.subList(0, Math.min(24, halls.size())));
        for (int cell : spots) {
            BlockPos pos = plan.cellPos(cell);
            if (!level.hasChunkAt(pos)) continue;
            boolean seen = false;
            for (ServerPlayer p : level.players()) if (p.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < 24 * 24) seen = true;
            if (seen) continue;
            var type = ForgeRegistries.ENTITY_TYPES.getValue(PROWLER);
            if (type == null || !(type.create(level) instanceof PathfinderMob mob)) return;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rnd.nextFloat() * 360F, 0);
            mob.getPersistentData().putLong(VOLCANO, plan.salt);
            mob.getPersistentData().putInt(FLOOR, k);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            return;
        }
    }

    static final class Patrol extends Goal {
        private final PathfinderMob mob;
        private int cooldown, walked, last = -1;

        Patrol(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.getTarget() != null || --cooldown > 0) return false;
            cooldown = 10;
            return step();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getTarget() == null && !mob.getNavigation().isDone() && ++walked < 160;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }

        /** Picks the next cell and sets off for it; false when there is nowhere to go. */
        private boolean step() {
            ServerLevel level = (ServerLevel) mob.level();
            int floor = mob.getPersistentData().getInt(FLOOR);
            long volcano = mob.getPersistentData().getLong(VOLCANO);
            VolcanoField.Plan plan = VolcanoField.hallsAt(level, mob.getX(), mob.getY(), mob.getZ());
            int here = plan == null ? -1 : plan.cellAt(mob.getX(), mob.getY(), mob.getZ());
            if (plan == null || plan.salt != volcano || here < 0) return goHome(level, floor, volcano);
            var mobs = plan.set.mobs();
            ServerPlayer near = null;
            double best = (double) mobs.hunt() * mobs.hunt();
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator() || p.isCreative()) continue;
                double d = p.distanceToSqr(mob);
                if (d < best) {
                    best = d;
                    near = p;
                }
            }
            // Chased off its level: back to it, over the stairs.
            if (plan.levelOf(here) != floor) {
                List<Integer> path = plan.routeToLevel(here, floor, 4000);
                return path != null && go(plan, path.get(0), here, 1.0);
            }
            // A player on its level and out of reach: after them, along the halls.
            if (near != null && best > (double) mobs.leash() * mobs.leash()) {
                int goal = plan.cellAt(near.getX(), near.getY(), near.getZ());
                if (goal >= 0 && plan.levelOf(goal) == floor) {
                    List<Integer> path = plan.route(here, goal, 4000, false);
                    if (path != null && !path.isEmpty() && go(plan, path.get(0), here, 1.15)) return true;
                }
            }
            // Patrol: carry on (not straight back unless it's a dead end), often leaning toward the player.
            List<Integer> ways = new ArrayList<>(plan.links(here, false));
            if (ways.isEmpty()) return false;
            if (ways.size() > 1) ways.remove((Integer) last);
            Collections.shuffle(ways, new java.util.Random(mob.getRandom().nextLong()));
            if (near != null && ways.size() > 1 && mob.getRandom().nextFloat() < 0.4F) {
                BlockPos pp = near.blockPosition();
                ways.sort((a, b) -> Double.compare(plan.cellPos(a).distSqr(pp), plan.cellPos(b).distSqr(pp)));
            }
            // If the first choice can't be walked to, try the others.
            for (int w : ways) if (go(plan, w, here, 1.0)) return true;
            return false;
        }

        /** Out of the halls (chased out, or knocked off): walk to the nearest hall of its own level. */
        private boolean goHome(ServerLevel level, int floor, long volcano) {
            for (VolcanoField.Plan plan : VolcanoField.plansNear(level, mob.blockPosition(), 64)) {
                if (plan.salt != volcano || floor >= plan.levels.size()) continue;
                int best = -1;
                double bd = Double.MAX_VALUE;
                for (int c : plan.cellsOf(floor)) {
                    double d = plan.cellPos(c).distSqr(mob.blockPosition());
                    if (d < bd) {
                        bd = d;
                        best = c;
                    }
                }
                return best >= 0 && go(plan, best, -1, 1.0);
            }
            return false;
        }

        private boolean go(VolcanoField.Plan plan, int cell, int from, double speed) {
            BlockPos to = plan.cellPos(cell);
            walked = 0;
            boolean ok = mob.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, speed);
            if (ok) last = from;
            return ok;
        }
    }
}
