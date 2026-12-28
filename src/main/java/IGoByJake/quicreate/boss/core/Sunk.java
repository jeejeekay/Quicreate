package IGoByJake.quicreate.boss.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Nobody is safe from a boss in a hole they have dug. While its blows are worked out, whoever is down in one counts as standing on the floor
 * over it, so everything that would meet them up there meets them down here, and what goes over the head of somebody standing goes over
 * theirs as well. Nothing else about them changes, and nobody who is not in a hole is touched. Not for the Dredge, whose floor is full of
 * holes that belong to the fight.
 */
public final class Sunk implements AutoCloseable {
    private static final Sunk NOBODY = new Sunk(List.of());
    /** As deep as this; how far round a hole is looked at. */
    private static final int DEEP = 7, ROUND = 3;

    private record Lifted(LivingEntity who, Vec3 was, Vec3 to) { }

    private final List<Lifted> all;

    private Sunk(List<Lifted> all) {
        this.all = all;
    }

    /** For the length of a try block: everyone this boss could meet, taken out of their holes. */
    public static Sunk raise(@Nullable Entity owner) {
        if (!(owner instanceof LairBoss boss) || boss.level().isClientSide || boss.isRemoved() || boss.asleep()) return NOBODY;
        List<Lifted> all = null;
        for (LivingEntity e : boss.challengers()) {
            if (e.isPassenger() || !e.isAlive()) continue;
            double up = depth(e.level(), e.position());
            if (up <= 0) continue;
            Vec3 was = e.position(), to = was.add(0, up, 0);
            e.setPos(to.x, to.y, to.z);
            if (all == null) all = new ArrayList<>();
            all.add(new Lifted(e, was, to));
        }
        return all == null ? NOBODY : new Sunk(all);
    }

    /** Back down, unless a blow has put them somewhere else meanwhile. */
    @Override
    public void close() {
        for (Lifted l : all) if (!l.who.isRemoved() && l.who.position().equals(l.to)) l.who.setPos(l.was.x, l.was.y, l.was.z);
    }

    /** How far the floor round about lies over these feet; 0 if this is no hole: at least three sides rise, and no more than two are open. */
    public static double depth(Level level, Vec3 feet) {
        BlockPos at = BlockPos.containing(feet.x, feet.y + 0.01, feet.z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double[] rises = new double[8];
        int open = 0, risen = 0;
        for (int side = 0; side < 8; side++) {
            int dx = Integer.signum(new int[]{1, 1, 0, -1, -1, -1, 0, 1}[side]), dz = Integer.signum(new int[]{0, 1, 1, 1, 0, -1, -1, -1}[side]);
            double rise = 0;
            for (int far = 1; far <= ROUND && rise == 0; far++) rise = rise(level, p, at.getX() + dx * far, at.getY(), at.getZ() + dz * far);
            if (rise == 0) {
                if (++open > 2) return 0;
            } else if (rise > 0) rises[risen++] = rise;
        }
        if (risen < 3) return 0;
        Arrays.sort(rises, 0, risen);
        return rises[risen / 2];
    }

    /** How much higher one would stand here: 0 = no higher, -1 = this is a wall. */
    private static double rise(Level level, BlockPos.MutableBlockPos p, int x, int y, int z) {
        double top = 0;
        for (int up = 0; up <= DEEP + 1; up++) {
            VoxelShape shape = level.getBlockState(p.set(x, y + up, z)).getCollisionShape(level, p);
            if (shape.isEmpty()) return top < 0.9 ? 0 : top;
            top = up + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return -1;
    }
}
