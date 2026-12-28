package IGoByJake.quicreate.boss.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.function.Predicate;

/**
 * Something that comes out of a lair's mouth like a few long roots and shows the way in: one along the floor and one to each side of it, each
 * with a twig or two. Whole near the mouth; the farther out, the more often it dips under the ground and comes up again. Each root is a
 * sheet that stands on the line out of the mouth, and wherever it cuts through the face of the rock there is a strand one block wide. Worked
 * out for each block by itself, so a chunk needs to know nothing of the next one.
 */
final class Roots {
    /** How far they get from the mouth, how far back into the way, and how far below and above the mouth: never up to the roof. */
    static final int FAR = 30, IN = 12, LOW = 11, HIGH = 6;
    /** Where the three lie, in turns round the mouth: straight under it, and low on either side. */
    private static final double[] LIES = {-0.25, -0.055, -0.445};
    /** Where a twig leaves each of them. */
    private static final double[][] TWIGS = {{7, 14.5, 21}, {10}, {12}};
    private static final int MOST = 8;

    private Roots() {
    }

    private static double chance(long salt, int branch, int what) {
        return Arena.roll((int) salt + branch * 31, what * 17 + branch, (int) (salt >> 32) - branch) / 100.0;
    }

    /** Where all of them are, in turns round the mouth, this far along (less than 0 = back in the way); NaN where one has ended or is under the ground. */
    private static int all(long salt, double far, double[] at) {
        int n = 0;
        for (int t = 0; t < LIES.length; t++) {
            double out = Math.max(0, far), turn = LIES[t] + 0.05 * (chance(salt, t, 1) - 0.5) + wander(salt, t, far, 0.9 / Math.max(5, out + 3));
            double end = FAR * (t == 0 ? 1 : 0.6 + 0.3 * chance(salt, t, 3));
            boolean under = Math.sin(far * 1.05 + chance(salt, t, 4) * 6) < -1.15 + out * 0.055;
            at[n++] = far > end || under ? Double.NaN : turn;
            for (int k = 0; k < TWIGS[t].length; k++) {
                double from = TWIGS[t][k] + 2 * chance(salt, t, 5 + k), long_ = 4 + 3 * chance(salt, t, 9 + k), on = far - from;
                int side = (k + (chance(salt, t, 13) < 0.5 ? 1 : 0)) % 2 == 0 ? 1 : -1;
                at[n++] = on < 0.5 || on > long_ || from > end ? Double.NaN : turn + side * 0.022 * on;
            }
        }
        return n;
    }

    private static double wander(long salt, int id, double far, double much) {
        return much * 0.2 * (2 * Math.sin(far * 0.34 + chance(salt, id, 6) * 6) + Math.sin(far * 0.8 + chance(salt, id, 7) * 6));
    }

    static void grow(WorldGenLevel level, BlockPos from, BlockPos mouth, BoundingBox box, BlockState ore, Predicate<BlockPos> may) {
        double ax = mouth.getX() - from.getX(), ay = mouth.getY() - from.getY(), az = mouth.getZ() - from.getZ(), l = Math.max(1, Math.sqrt(ax * ax + ay * ay + az * az));
        ax /= l;
        ay /= l;
        az /= l;
        double h = Math.max(1.0E-3, Math.hypot(ax, az)), ux = -az / h, uz = ax / h, vx = -ay * uz, vy = uz * ax - ux * az, vz = ay * ux;       // to one side of the way, and up
        long salt = mouth.asLong();
        double[] at = new double[MOST], next = new double[at.length], slope = new double[3];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), mouth.getX() - FAR); x <= Math.min(box.maxX(), mouth.getX() + FAR); x++)
            for (int z = Math.max(box.minZ(), mouth.getZ() - FAR); z <= Math.min(box.maxZ(), mouth.getZ() + FAR); z++)
                for (int y = mouth.getY() - LOW; y <= mouth.getY() + HIGH; y++) {
                    double dx = x - mouth.getX(), dy = y - mouth.getY() - 1.4, dz = z - mouth.getZ(), along = dx * ax + dy * ay + dz * az, a = dx * ux + dz * uz, b = dx * vx + dy * vy + dz * vz;
                    double round = Math.max(0.5, Math.hypot(a, b)), dist = Math.max(0.5, Math.sqrt(dx * dx + dy * dy + dz * dz));
                    boolean inside = along < 0 && round < 4.4;
                    if (dist > FAR || inside && along < -IN || !inside && along < -5) continue;
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (s.isAir() || !s.getFluidState().isEmpty() || s.hasBlockEntity() || s.is(Blocks.BEDROCK) || !s.isCollisionShapeFullBlock(level, p)) continue;
                    boolean fx = false, fy = false, fz = false;                 // which way it lies open
                    for (Direction d : Direction.values()) {
                        if (level.getBlockState(q.setWithOffset(p, d)).isCollisionShapeFullBlock(level, q)) continue;
                        if (d.getAxis() == Direction.Axis.X) fx = true;
                        else if (d.getAxis() == Direction.Axis.Y) fy = true;
                        else fz = true;
                    }
                    if (!fx && !fy && !fz) continue;
                    double far = inside ? along : dist, turn = Math.atan2(b, a) / (Math.PI * 2), c = 1 / (Math.PI * 2 * round * round);
                    int n = all(salt, far, at);
                    all(salt, far + 0.5, next);
                    for (int i = 0; i < n; i++) {
                        if (Double.isNaN(at[i])) continue;
                        double off = turn - at[i], grows = Double.isNaN(next[i]) ? 0 : (next[i] - at[i]) * 2;
                        off = Math.abs(off - Math.round(off));
                        // how quickly the sheet is left behind from here to the next block, along the face of the rock only
                        slope[0] = Math.abs((a * vx - b * ux) * c - grows * (inside ? ax : dx / dist));
                        slope[1] = Math.abs(a * vy * c - grows * (inside ? ay : dy / dist));
                        slope[2] = Math.abs((a * vz - b * uz) * c - grows * (inside ? az : dz / dist));
                        double most = Math.max(fx ? 0 : slope[0], Math.max(fy ? 0 : slope[1], fz ? 0 : slope[2]));
                        if (fx && fy && fz) most = Math.min(slope[0], Math.min(slope[1], slope[2]));
                        if (off > most * (far > 0 && far < 5 ? 0.9 : 0.5)) continue;
                        if (may.test(p)) level.setBlock(p, ore, Block.UPDATE_CLIENTS);
                        break;
                    }
                }
    }
}
