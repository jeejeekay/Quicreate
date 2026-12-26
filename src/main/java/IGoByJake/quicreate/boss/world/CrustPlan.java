package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.dredge.Dredge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * The Dredge's flat test arena, as offsets from the middle of its floor: a basalt crust one block thick over six
 * blocks of lava, a few pillars to hide behind, a low broken lip of a block or two, open to the south. Under open sky.
 */
public final class CrustPlan {
    public static final int RADIUS = 28, LAVA_TOP = -2, LAVA_BOTTOM = -7, OUT = RADIUS + 4;
    /** Pillars: x, z, height. */
    private static final int[][] PILLARS = {{13, 4, 5}, {-9, 11, 4}, {-15, -5, 6}, {3, -14, 5}, {8, 17, 4}, {17, -12, 5}, {-4, -21, 4}};

    private CrustPlan() {
    }

    private static double wave(double x, double z) {
        return Math.sin(x * 0.31 + z * 0.17) + Math.sin(z * 0.27 - x * 0.12 + 1.7) + Math.sin((x + z) * 0.53 + 0.6) * 0.5;
    }

    private static int roll(int x, int y, int z) {
        int h = x * 73428767 ^ y * 912931 ^ z * 42317861;
        h = (h ^ h >>> 13) * 1274126177;
        return (h >>> 16) % 100;
    }

    private static BlockState rock(int x, int y, int z) {
        int roll = roll(x, y, z);
        return (roll < 45 ? Blocks.BASALT : roll < 80 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE).defaultBlockState();
    }

    @Nullable
    public static BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > OUT) return null;
        if (y < LAVA_BOTTOM) return y == LAVA_BOTTOM - 1 ? rock(x, y, z) : null;
        if (r <= RADIUS) {
            if (y <= LAVA_TOP) return Blocks.LAVA.defaultBlockState();
            if (y == -1) {
                double vein = Math.abs(wave(x * 1.7, z * 1.7));            // thin lines where the heat shows through
                return vein < 0.09 ? Blocks.MAGMA_BLOCK.defaultBlockState() : rock(x, y, z);
            }
            for (int[] p : PILLARS) {
                int d = Math.abs(x - p[0]) + Math.abs(z - p[1]);
                if (d <= 2 && y < p[2] - d - (d > 0 ? roll(x, 0, z) % 2 : 0)) return Blocks.BASALT.defaultBlockState();
            }
            return Blocks.AIR.defaultBlockState();
        }
        if (y < 0) return rock(x, y, z);
        boolean gap = z > 0 && Math.abs(x) <= 2;
        double top = 1.2 + wave(x, z) * 0.6 - Math.max(0, r - RADIUS - 2) * 0.7;
        return !gap && y < top ? Blocks.BASALT.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    /** Builds it round this point and lays the Dredge to sleep in it. */
    public static int build(ServerLevel level, BlockPos centre) {
        level.getEntitiesOfClass(Dredge.class, new AABB(centre).inflate(60)).forEach(net.minecraft.world.entity.Entity::discard);
        int set = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = LAVA_BOTTOM - 1; y <= 24; y++) for (int x = -OUT; x <= OUT; x++) for (int z = -OUT; z <= OUT; z++) {
            BlockState s = at(x, y, z);
            if (s != null && level.setBlock(p.setWithOffset(centre, x, y, z), s, Block.UPDATE_CLIENTS)) set++;
        }
        Dredge.lay(level, centre);
        return set;
    }
}
