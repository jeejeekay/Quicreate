package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.rat.RatKing;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Rat King's warren under the Moon: a round cave gnawed out of moon stone, under a roof of amethyst that grows down in spires. Low hills
 * of sculk all through it, and in the middle the dip he sleeps in; holes all round the foot of the wall, and here and there what is left of the cheese.
 * Built from Ad Astra's own moon blocks where that mod is there.
 */
final class WarrenPlan extends Arena {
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
            return y > 8 && r < in + 2.2 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : y == top ? moon("moon_stone", Blocks.ANDESITE) : rock(x, y, z);
        }
        if (y == top) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        if (y < hill(x, z)) return Blocks.SCULK.defaultBlockState();
        if (y > 7 && y > roof(x, z) - spire(x, z)) return Blocks.BUDDING_AMETHYST.defaultBlockState();
        return lit(x, y, z, 5, 15);
    }

    /** How many blocks high the hills are here: never steeper than one can walk. Flat before the gate, along the wall, and in the dip in the middle. */
    static int hill(int x, int z) {
        double r = Math.sqrt(x * x + z * z), high = 0.55 + 2.3 * wave(x, 9, z, 8.5) + 1.3 * Math.exp(-Math.pow((r - 7) / 2.4, 2));
        double in = Mth.clamp((r - 2.5) / 4, 0, 1), out = Mth.clamp((20.5 - r) / 4.5, 0, 1), gate = z < 0 ? 1 : Mth.clamp((Math.hypot(x, Math.max(0, 20 - z)) - 3) / 5, 0, 1);
        return (int) Math.round(Mth.clamp(high, 0, 3) * in * out * gate);
    }

    /** How high the roof is here. */
    private static double roof(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        return r < 10.4 ? 17 : 3 + 13 * Math.pow(Math.max(0, 22.6 - r) / 12.2, 1 / 1.7);
    }

    /** How far the amethyst has grown down from it here: one spire in most squares of six. */
    private static double spire(int x, int z) {
        int cx = Math.floorDiv(x, 6), cz = Math.floorDiv(z, 6);
        double far = 0;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            int n = roll(cx + i, 31, cz + k);
            if (n >= 65) continue;
            double sx = (cx + i) * 6 + 1 + roll(cx + i, 32, cz + k) / 25.0, sz = (cz + k) * 6 + 1 + roll(cx + i, 33, cz + k) / 25.0;
            if (Math.hypot(sx, sz) > 17) continue;
            far = Math.max(far, (3 + n / 20.0) * (1 - Math.hypot(x - sx, z - sz) / 2.1));
        }
        return far;
    }
}
