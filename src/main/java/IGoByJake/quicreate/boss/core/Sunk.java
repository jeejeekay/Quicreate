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
 * <p>
 * The same the other way round for whoever has built themselves a tower: what hits its foot goes all the way up it. Not while the boss does
 * something that really goes for them up there ({@link LairBoss#aimsUp}).
 */
public final class Sunk implements AutoCloseable {
    private static final Sunk NOBODY = new Sunk(List.of());
    /** As deep as this; how far round a hole is looked at. */
    private static final int DEEP = 7, ROUND = 3;
    /** A tower is at least this high; up on more than {@link #DEEP} nobody is reached. */
    private static final double TOWER = 1.9;

    private record Lifted(LivingEntity who, Vec3 was, Vec3 to) { }

    private final List<Lifted> all;

    private Sunk(List<Lifted> all) {
        this.all = all;
    }

    /** For the length of a try block: everyone this boss could meet, taken out of their holes. */
    public static Sunk raise(@Nullable Entity owner) {
        return raise(owner, owner instanceof LairBoss b && b.aimsUp());
    }

    /** The same; truly = those on towers stay up there. */
    public static Sunk raise(@Nullable Entity owner, boolean truly) {
        if (!(owner instanceof LairBoss boss) || boss.level().isClientSide || boss.isRemoved() || boss.asleep()) return NOBODY;
        List<Lifted> all = null;
        boss.lofty.clear();
        for (LivingEntity e : boss.challengers()) {
            if (e.isPassenger() || !e.isAlive()) continue;
            double up = depth(e.level(), e.position());
            double down = up > 0 || !boss.reachesUp() ? 0 : boss.tower(e.position());
            if (down > 0) boss.lofty.add(e.getId());
            if (truly) down = 0;
            if (up <= 0 && down <= 0) continue;
            up -= down;
            Vec3 was = e.position(), to = was.add(0, up, 0);
            e.setPos(to.x, to.y, to.z);
            if (all == null) all = new ArrayList<>();
            all.add(new Lifted(e, was, to));
        }
        return all == null ? NOBODY : new Sunk(all);
    }

    /** The one whose tower this block belongs to, while they count as standing at its foot. */
    @Nullable
    public LivingEntity whose(BlockPos p) {
        for (Lifted l : all) if (l.to.y < l.was.y && Math.abs(p.getX() + 0.5 - l.was.x) < 1.1 && Math.abs(p.getZ() + 0.5 - l.was.z) < 1.1 && p.getY() < l.was.y) return l.who;
        return null;
    }

    /** How high the tower under these feet is; 0 if this is none: something to stand on, and the floor well below it on nearly every side. */
    public static double tower(Level level, Vec3 feet) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int x = net.minecraft.util.Mth.floor(feet.x), z = net.minecraft.util.Mth.floor(feet.z);
        double top = fall(level, p, x, feet.y + 0.01, z, 2);
        if (Double.isNaN(top) || feet.y - top > 1.4) {             // on the very edge of it
            for (int side = 0; side < 4 && (Double.isNaN(top) || feet.y - top > 1.4); side++)
                top = fall(level, p, net.minecraft.util.Mth.floor(feet.x + (side == 0 ? 0.3 : side == 1 ? -0.3 : 0)), feet.y + 0.01, net.minecraft.util.Mth.floor(feet.z + (side == 2 ? 0.3 : side == 3 ? -0.3 : 0)), 2);
            if (Double.isNaN(top) || feet.y - top > 1.4) return 0;
        }
        double[] falls = new double[8];
        int low = 0, high = 0;
        for (int side = 0; side < 8; side++) {
            int dx = Integer.signum(new int[]{1, 1, 0, -1, -1, -1, 0, 1}[side]), dz = Integer.signum(new int[]{0, 1, 1, 1, 0, -1, -1, -1}[side]);
            double y = fall(level, p, x + dx * ROUND, top + 0.5, z + dz * ROUND, DEEP + 1);
            if (!Double.isNaN(y) && top - y >= TOWER) falls[low++] = top - y;
            else if (++high > 3) return 0;
        }
        Arrays.sort(falls, 0, low);
        double by = falls[low / 2];
        return by > DEEP ? 0 : by;
    }

    /** The first thing to stand on from here down; not a number if there is none so near. */
    private static double fall(Level level, BlockPos.MutableBlockPos p, int x, double from, int z, int far) {
        for (int y = net.minecraft.util.Mth.floor(from), low = y - far; y >= low; y--) {
            VoxelShape shape = level.getBlockState(p.set(x, y, z)).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            double top = y + shape.max(net.minecraft.core.Direction.Axis.Y);
            if (top <= from + 0.6) return top;
        }
        return Double.NaN;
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
