package IGoByJake.quicreate.boss.moon;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.core.Quarry;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** The Cratershear's crater: a flat bed of moon sand, terraces up to a broken rim, amethyst growing round the edge. Under open sky. */
public final class StillCrater extends Arena {
    /** How far the flat part goes. */
    public static final double FLAT = 16;
    private static final int RADIUS = 21;
    /** Amethyst: x, z, height. */
    private static final int[][] SPIRES = {{17, 7, 4}, {16, 9, 2}, {7, 18, 3}, {-12, 14, 5}, {-14, 13, 2}, {-19, -2, 3}, {-11, -15, 4}, {-10, -16, 2}, {6, -18, 5}, {8, -17, 2}, {18, -6, 3}};

    public StillCrater() {
        super("crater", RADIUS + 5, -5, 22);
    }

    /** How high the ground stands here. */
    public static int height(int x, int z) {
        double r = Math.sqrt(x * x + z * z), h = r > FLAT ? (r - FLAT) * 0.8 + wave(x, 0, z, 9) * 0.6 : 0;
        if (r > RADIUS + 1) h -= (r - RADIUS - 1) * 1.7;
        return Math.max(0, (int) Math.round(h));
    }

    @Override
    @Nullable
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > out) return null;
        int top = height(x, z);
        for (int[] s : SPIRES) {
            int d = Math.abs(x - s[0]) + Math.abs(z - s[1]);
            if (d <= 1 && y >= top && y < top + s[2] - d * 2) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        }
        if (y >= top) return air();
        int roll = roll(x, y, z);
        if (y == top - 1 && (r < FLAT || roll < 55) || y == -1 && roll < 60) return wave(x, 0, z, 4) > 0.55 ? other("ad_astra:moon_cobblestone", Blocks.ANDESITE) : other("ad_astra:moon_sand", Blocks.LIGHT_GRAY_CONCRETE_POWDER);
        if (roll < 3) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        return other("ad_astra:moon_stone", Blocks.ANDESITE);
    }

    /** Over a canyon it is a bridge of rock with a bulging underside, not a slab. */
    @Override
    protected BlockState bed(int x, int y, int z) {
        return other("ad_astra:moon_stone", Blocks.ANDESITE);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        Cratershear boss = Quarry.lay(Bosses.CRATERSHEAR.get(), level, centre);
        boss.serve();
        return boss;
    }
}
