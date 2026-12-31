package IGoByJake.quicreate.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * How a vesper of Alex's Caves gets at whoever it is after (mixin VesperAttackMixin). It looked for a new way through the cave in every single
 * tick, all of the cave if there was none. Now it flies straight at them while nothing is in between, and only else looks for a way: a few times
 * a second, and less often as long as there is none.
 */
public final class VesperFlight {
    /** Ticks between two looks at whether it is free; between two ways; and at least, when it has come to the end of one. */
    private static final int LOOKS = 2, WAYS = 8, ENDS = 3;
    private final Mob bat;
    private int looks, ways;
    private boolean free, none;

    public VesperFlight(Mob bat) {
        this.bat = bat;
        looks = bat.getId() % LOOKS;                                 // not all of them in the same tick
        ways = bat.getId() % WAYS;
    }

    /** Asked every tick; true if it is on its way. So many ticks until it tries again if there is no way. */
    public boolean goes(PathNavigation nav, Vec3 to, double speed, int again) {
        looks--;
        ways--;
        if (nav instanceof FlyingPathNavigation) {
            if (looks <= 0) {
                looks = LOOKS;
                free = free(to);
            }
            if (free) {
                nav.stop();
                Vec3 v = bat.getDeltaMovement(), way = to.subtract(bat.position());
                double far = way.length(), fast = far < 1.0E-3 ? 0 : v.dot(way) / far;
                bat.getMoveControl().setWantedPosition(to.x, to.y, to.z, fast > 0.25 + far * 0.08 ? speed * 0.1 : speed);      // not past them
                ways = Math.min(ways, 2);
                return true;
            }
        }
        if (nav.isDone() && !none) ways = Math.min(ways, ENDS);
        if (ways > 0) return !nav.isDone();
        boolean goes = nav.moveTo(to.x, to.y, to.z, speed);
        none = !goes || nav.getPath() != null && !nav.getPath().canReach();
        ways = none ? again : WAYS;
        return goes;
    }

    private boolean free(Vec3 to) {
        AABB b = bat.getBoundingBox();
        Vec3 by = to.subtract(bat.position());
        double in = 0.05;
        for (int i = 0; i < 5; i++) {
            Vec3 from = i == 4 ? b.getCenter() : new Vec3((i & 1) == 0 ? b.minX + in : b.maxX - in, i < 2 ? b.minY + in : b.maxY - in, ((i >> 1) + i & 1) == 0 ? b.minZ + in : b.maxZ - in);
            if (bat.level().clip(new ClipContext(from, from.add(by), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bat)).getType() != HitResult.Type.MISS) return false;
        }
        return true;
    }
}
