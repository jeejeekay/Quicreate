package IGoByJake.quicreate.boss.earth;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** A small green island with a beach all round it, like any other. The charts disagree about where it is. */
public final class DriftIsle extends Arena {
    /** The top of the sea, as the offset of its highest block. */
    public static final int SEA = -3;
    private static final int[][] PALMS = {{5, 2, 7, 1}, {-5, 4, 8, -1}, {-2, -6, 6, 1}};

    public DriftIsle() {
        super("isle", 27, -17, 14);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        return Driftback.lay(level, centre);
    }

    /** By command it may be put anywhere, so it brings a basin for its sea. */
    @Override
    public int build(ServerLevel level, BlockPos centre) {
        basin(level, centre, SEA);
        return rises(level, centre);
    }

    /** How far out the back of it reaches at this height. */
    private static double girth(int y) {
        if (y >= 0) return -1;
        if (y == -1) return 10.2;
        if (y == -2) return 12.4;
        if (y == -3) return 13.8;
        return 13.9 * Math.sqrt(Math.max(0, 1 - Math.pow((y + 3) / 7.5, 2)));
    }

    /** The six-sided plate this column (from the middle) belongs to: a number that says which. */
    public static int plate(double x, double z) {
        int best = 0;
        double near = 99;
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) {
            double d = Math.hypot(x - i * 5.2 - (j & 1) * 2.6, z - j * 4.5);
            if (d < near) {
                near = d;
                best = (i + 4) * 9 + j + 4;
            }
        }
        return best;
    }

    /** The middle of a plate. */
    public static net.minecraft.world.phys.Vec3 middle(int plate) {
        int i = plate / 9 - 4, j = plate % 9 - 4;
        return new net.minecraft.world.phys.Vec3(i * 5.2 + (j & 1) * 2.6, 0, j * 4.5);
    }

    /** Three kinds of plate, and never two of a kind side by side. */
    public static int kind(int plate) {
        int i = plate / 9 - 4, j = plate % 9 - 4;
        return Math.floorMod(i - Math.floorDiv(j, 2) - j, 3);
    }

    /** In the groove between two plates? */
    public static boolean seam(double x, double z) {
        double near = 99, next = 99;
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) {
            double d = Math.hypot(x - i * 5.2 - (j & 1) * 2.6, z - j * 4.5);
            if (d < near) {
                next = near;
                near = d;
            } else if (d < next) next = d;
        }
        return next - near < 0.85;
    }

    /** What is under the grass: plates as wide as a room, with ridges between them. Null above it. */
    static BlockState shell(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > girth(y)) return null;
        if (seam(x, z)) return Blocks.DEEPSLATE.defaultBlockState();
        if (wave(x, 0, z, 3.2) > 0.34) return Blocks.MOSS_BLOCK.defaultBlockState();      // what grows on it does not care where a plate ends
        return (switch (kind(plate(x, z))) {
            case 0 -> Blocks.ANDESITE;
            case 1 -> Blocks.TUFF;
            default -> Blocks.STONE;
        }).defaultBlockState();
    }

    /** What has settled on it in all these years: sand and stone all round and underneath, so that nobody sees a plate or a round edge. Null: open water. */
    @Nullable
    private BlockState skin(int x, int y, int z, double r) {
        if (y == -1 && r < 10.7 + 1.1 * wave(x, 4, z, 3.4) || y == -2 && r < Math.min(13.6, 12.7 + 1.3 * wave(x, 2, z, 4))) return Blocks.SAND.defaultBlockState();
        if (y > SEA) return null;
        double rough = wave(x, y * 0.6, z, 5), shore = 1.7 + 1.9 * wave(x, 0, z, 7) + 0.8 * rough;
        boolean side = r < Math.max(5, girth(y)) + shore * (y == SEA ? 1.3 : 1) && y > -9, under = y > -7 - 1.1 * hangs(x, z, r * 2) && r < 11;
        if (!side && !under) return null;
        if (y >= SEA - 1) return (y == SEA ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState();
        return (rough > 0.45 ? Blocks.GRAVEL : rough < -0.5 ? Blocks.ANDESITE : y > -7 && wave(x, 3, z, 4) > 0 ? Blocks.SANDSTONE : Blocks.STONE).defaultBlockState();
    }

    @Override
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > out - 0.5) return null;
        BlockState shell = shell(x, y, z);
        boolean open = shell(x, y + 1, z) == null;
        if (shell != null) {
            if (y < SEA || !open && y < -2) return shell;
            boolean beach = r > 8 + 1.6 * wave(x, 0, z, 5);
            if (beach) return (open ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState();
            return (open ? wave(x, 0, z, 3) > 0.3 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState();
        }
        BlockState skin = skin(x, y, z, r);
        if (skin != null) return skin;
        if (y <= SEA) return Blocks.WATER.defaultBlockState();
        for (int[] t : PALMS) {
            int h = t[2];
            double lean = t[3] * 2.2 * Math.pow(Math.max(0, y) / (double) h, 2);
            int px = t[0] + (int) Math.round(lean), dx = x - px, dz = z - t[1];
            if (y >= 0 && y < h && dx == 0 && dz == 0) return Blocks.JUNGLE_LOG.defaultBlockState();
            int tx = x - t[0] - (int) Math.round(t[3] * 2.2), far = Math.max(Math.abs(tx), Math.abs(dz)), near = Math.min(Math.abs(tx), Math.abs(dz));
            if ((y == h && far <= 1 || y == h && near == 0 && far <= 3 || y == h - 1 && near == 0 && far == 4 || y == h && near == far && far == 2 || y == h - 1 && near == far && far == 3))
                return Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        }
        if (y == 0 && r < 10.2 && open && shell(x, -1, z) != null) {
            boolean beach = r > 8 + 1.6 * wave(x, 0, z, 5);
            int n = roll(x, y, z);
            if (!beach && n < 16) return (n < 3 ? Blocks.AZALEA : n < 5 ? Blocks.POPPY : Blocks.GRASS).defaultBlockState();
        }
        return lit(x, y, z, 8, 5);
    }
}
