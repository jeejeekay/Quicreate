package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Whom the things a boss leaves about may hurt, and how. The same things in a player's hands hurt what a player may hurt. */
public final class Harm {
    private Harm() {
    }

    public static List<LivingEntity> foes(@Nullable LivingEntity owner, Level level, AABB in) {
        if (owner instanceof IGoByJake.quicreate.boss.core.PhasedBoss boss) return boss.isAlive() ? boss.challengers().stream().filter(e -> e.getBoundingBox().intersects(in)).toList() : List.of();
        if (owner instanceof Player p) return level.getEntitiesOfClass(LivingEntity.class, in, e -> GroundSpike.foe(p, e));
        return List.of();
    }

    public static boolean hurt(@Nullable LivingEntity owner, LivingEntity e, float damage, Vec3 push) {
        if (owner instanceof IGoByJake.quicreate.boss.core.PhasedBoss boss) return boss.strike(e, damage, push);
        if (!(owner instanceof Player p) || !e.hurt(p.damageSources().indirectMagic(p, p), damage)) return false;
        shove(e, push);
        return true;
    }

    /** Sets something going, whatever it was doing: as high and as far as in the Overworld, wherever this is. */
    public static void shove(Entity e, Vec3 to) {
        e.setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(e, to));
        e.hurtMarked = true;
        e.hasImpulse = true;
    }

    public static void burst(Level level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
        puffs(level, type, at, count, new Vec3(spread, spread, spread), speed);
    }

    /** The game itself shows nobody a particle that is more than 32 blocks off. These rooms are larger than that: everybody in there is to see what comes. */
    public static void puffs(Level level, ParticleOptions type, Vec3 at, int count, Vec3 spread, double speed) {
        if (!(level instanceof ServerLevel l)) return;
        for (net.minecraft.server.level.ServerPlayer p : l.players()) {
            double far = p.distanceToSqr(at);
            if (far < 72 * 72) l.sendParticles(p, type, far > 30 * 30, at.x, at.y, at.z, count, spread.x, spread.y, spread.z, speed);
        }
    }
}
