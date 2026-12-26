package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.block.HoardBlock;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.rat.RatKing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The Rat King's warren under the Moon: a round cave gnawed out of moon stone and grown over with sculk, six hoards of
 * what his people have carried home, holes all round the foot of the wall, and here and there what is left of the cheese.
 * Built from Ad Astra's own moon blocks where that mod is there.
 */
final class WarrenPlan extends Arena {
    /** The six hoards: x, z. */
    static final int[][] HOARDS = {{13, 0}, {6, -11}, {-7, -11}, {-13, 0}, {-7, 11}, {7, 11}};

    WarrenPlan() {
        super("warren", 28, -4, 17);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        return RatKing.lay(level, centre);
    }

    @Override
    protected BlockState bed(int x, int y, int z) {
        return rock(x, y, z);
    }

    @Override
    protected BlockState litter() {
        return Blocks.SCULK.defaultBlockState();
    }

    private static BlockState moon(String name, Block or) {
        return other("ad_astra:" + name, or);
    }

    private static BlockState rock(int x, int y, int z) {
        double grown = wave(x, y, z, 6);
        if (cheese(x, y, z)) return moon("moon_cheese_ore", Blocks.HONEYCOMB_BLOCK);
        if (grown > 0.42) return Blocks.SCULK.defaultBlockState();
        return moon("moon_stone", Blocks.ANDESITE);
    }

    /** Three small pockets of it in the wall, and that is all he has. */
    private static boolean cheese(int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            double b = Math.PI * 2 * i / 3 + 0.35;
            if (Math.hypot(x - Math.cos(b) * 23, z - Math.sin(b) * 23) + Math.abs(y - 3) * 1.1 < 1.7) return true;
        }
        return false;
    }

    private static double inner(double a, int y) {
        return 22.6 - (y <= 3 ? 0 : 12.2 * Math.pow((y - 3) / 13.0, 1.7)) + Math.sin(a * 5 + y * 0.35) * 0.7 + Math.sin(a * 11 - y * 0.6 + 1.3) * 0.5;
    }

    @Override
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
        int roll = roll(x, y, z);
        if (y < 0) {
            if (r > out - 1) return null;
            if (y < -1 || r > 21) return rock(x, y, z);
            double path = wave(x, 0, z, 6);
            return path > 0.3 ? Blocks.SCULK.defaultBlockState() : path > -0.35 ? moon("moon_sand", Blocks.LIGHT_GRAY_CONCRETE_POWDER) : moon("moon_stone", Blocks.ANDESITE);
        }
        boolean gate = z > 0 && Math.abs(x) <= 2 && y <= (Math.abs(x) == 2 ? 2 : 3);
        double in = inner(a, y), shell = Math.max(in + 3.4, 26.5 - y * 0.55);
        if (r > shell) return gate && r < out ? air() : null;
        if (r > in) {
            if (gate) return air();
            double hole = (Math.toDegrees(a) + 360) % 24 - 12;                                     // rat holes, two high
            if (y <= 1 && r < in + 2.6 && Math.abs(hole) * r * 0.0175 < 1.1 - y * 0.35) return air();
            return y == top ? moon("moon_stone", Blocks.ANDESITE) : rock(x, y, z);
        }
        if (y == top) return rock(x, y, z);
        for (int[] c : HOARDS) {
            BlockState s = heap(x - c[0], y, z - c[1]);
            if (s != null) return s;
        }
        for (int i = 0; i < 9; i++) {                              // lanterns someone has carried in and hung up
            double b = Math.PI * 2 * (i + 0.5) / 9;
            int lx = (int) Math.round(Math.cos(b) * 15.5), lz = (int) Math.round(Math.sin(b) * 15.5), low = 5 + i % 3;
            if (x == lx && z == lz && y >= low) return y == low ? Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true) : Blocks.CHAIN.defaultBlockState();
        }
        for (int i = 0; i < 14; i++) {                             // and some that fell
            double b = Math.PI * 2 * (i + 0.25) / 14;
            if (y == 0 && x == (int) Math.round(Math.cos(b) * 20) && z == (int) Math.round(Math.sin(b) * 20)) return Blocks.SOUL_LANTERN.defaultBlockState();
        }
        if (y > 6 && r > in - 1.4 && roll < 2) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        return lit(x, y, z, 5, 15);
    }

    /** One hoard: whatever they liked the look of, in a heap, with the nest that echoes on top. */
    @Nullable
    private static BlockState heap(int x, int y, int z) {
        int d = Math.abs(x) + Math.abs(z), far = Math.max(Math.abs(x), Math.abs(z)), roll = roll(x * 3 + 5, y, z * 7);
        if (y == 0 && far <= 1 || y == 1 && d <= 1 - (roll(x, 7, z) < 30 && d > 0 ? 1 : 0))
            return (roll < 30 ? Blocks.RAW_COPPER_BLOCK : roll < 50 ? Blocks.BARREL : roll < 65 ? Blocks.AMETHYST_BLOCK : roll < 80 ? Blocks.PACKED_MUD : Blocks.SCULK).defaultBlockState();
        return y == 2 && d == 0 ? Bosses.RAT_HOARD.get().defaultBlockState().setValue(HoardBlock.ECHO, false) : null;
    }
}
