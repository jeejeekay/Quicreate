package IGoByJake.quicreate.boss.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.function.Predicate;

/**
 * Something that comes out of a lair's mouth like the roots of a tree and spreads over the floor, the walls and the roof of the cave
 * outside: a few of them inside the way, forking and forking again. Each root is a sheet that stands on the line out of the mouth, and
 * wherever such a sheet cuts through the face of the rock there is a strand one block wide. Worked out for each block by itself, so a chunk
 * needs to know nothing of the next one.
 */
final class Roots {
    /** How far they get from the mouth, and how far back into the way. */
    static final int FAR = 24, IN = 10;
    private static final int TRUNKS = 6;
    /** Where they fork, over how many blocks the two part, and how far (in turns round the mouth). */
    private static final double[] FORKS = {4, 9.5, 15}, PART = {5, 5, 5}, WIDE = {0.05, 0.03, 0.02};

    private Roots() {
    }

    private static double chance(long salt, int branch, int what) {
        return Arena.roll((int) salt + branch * 31, what * 17 + branch, (int) (salt >> 32) - branch) / 100.0;
    }

    /** Where all roots are, in turns round the mouth, this far along them (less than 0 = back in the way); NaN where one has ended. */
    private static int all(long salt, double far, double[] at) {
        int n = 0;
        for (int t = 0; t < TRUNKS; t++) n = branch(salt, far, (t + 0.7 * (chance(salt, t, 1) - 0.5)) / TRUNKS, t + 1, 0, at, n);
        return n;
    }

    private static int branch(long salt, double far, double turn, int id, int level, double[] at, int n) {
        double from = level == 0 ? -99 : FORKS[level - 1], bend = Math.min(1, (far - from) / 3) * 0.006 * Math.min(1, 0.5 + 6 / Math.max(6, Math.abs(far)));
        turn += bend * (2 * Math.sin(far * 0.55 + id * 2.7) + 1.3 * Math.sin(far * 1.15 + id * 5.1));
        if (level == FORKS.length || level > 0 && chance(salt, id, 5) < 0.3 * level) {
            at[n] = far > FAR * (0.55 + 0.45 * chance(salt, id, 3)) ? Double.NaN : turn;
            return n + 1;
        }
        double part = far <= FORKS[level] ? 0 : WIDE[level] * Mth.clamp((far - FORKS[level]) / PART[level], 0, 1) * (0.6 + 0.8 * chance(salt, id, 2));
        n = branch(salt, far, turn - part * 0.75, id * 2 + 11, level + 1, at, n);
        int m = branch(salt, far, turn + part, id * 2 + 12, level + 1, at, n);
        if (part == 0) for (; n < m; n++) at[n] = Double.NaN;                   // not parted yet: one of the two is enough
        return m;
    }

    static void grow(WorldGenLevel level, BlockPos from, BlockPos mouth, BoundingBox box, BlockState ore, Predicate<BlockPos> may) {
        double ax = mouth.getX() - from.getX(), ay = mouth.getY() - from.getY(), az = mouth.getZ() - from.getZ(), l = Math.max(1, Math.sqrt(ax * ax + ay * ay + az * az));
        ax /= l;
        ay /= l;
        az /= l;
        double h = Math.max(1.0E-3, Math.hypot(ax, az)), ux = -az / h, uz = ax / h, vx = -ay * uz, vy = uz * ax - ux * az, vz = ay * ux;       // to one side of the way, and up
        long salt = mouth.asLong();
        double[] at = new double[TRUNKS << FORKS.length], next = new double[at.length], slope = new double[3];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), mouth.getX() - FAR); x <= Math.min(box.maxX(), mouth.getX() + FAR); x++)
            for (int z = Math.max(box.minZ(), mouth.getZ() - FAR); z <= Math.min(box.maxZ(), mouth.getZ() + FAR); z++)
                for (int y = mouth.getY() - FAR; y <= mouth.getY() + FAR; y++) {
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
                        if (off > most * (far < 7 ? 0.95 : 0.55)) continue;
                        if (may.test(p)) level.setBlock(p, ore, Block.UPDATE_CLIENTS);
                        break;
                    }
                }
    }
}
