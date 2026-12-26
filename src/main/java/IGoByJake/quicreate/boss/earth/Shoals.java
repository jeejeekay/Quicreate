package IGoByJake.quicreate.boss.earth;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A bank of sand that is only there at low water, and what it has cost people. */
public final class Shoals extends Arena {
    /** The top of the sea, as the offset of its highest block. */
    static final int SEA = -2;
    /** Keels: x, z, which way they lie, how many ribs. */
    private static final double[][] KEELS = {{-24.5, 5, 1.35, 7}, {14, 21.5, -0.55, 6}, {23, -11, 1.4, 6}};
    /** How far they have sunk in since: where they lie the bank goes down into the sea, and only their ribs still stand out of it. */
    private static final int SUNK = 4;

    public Shoals() {
        super("shoals", 31, -30, 16);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        return Wreckhermit.lay(level, centre);
    }

    @Override
    public int build(ServerLevel level, BlockPos centre) {
        basin(level, centre, SEA);
        return rises(level, centre);
    }

    @Override
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > out - 0.5) return null;
        double top = r < 22.5 ? 0 : -(r - 22.5) * 0.85 + 0.4 * wave(x, 0, z, 4), pool = r > 13 && r < 20 ? wave(x, 0, z, 5.5) : 0;
        if (y < -5 - 1.6 * hangs(x, z, r)) return Blocks.WATER.defaultBlockState();      // the sea here has no floor, so the bank is closed underneath
        if (y < top - 0.5) {
            if (pool > 0.62 && y == -1) return Blocks.WATER.defaultBlockState();
            if (y < -3) return Blocks.SANDSTONE.defaultBlockState();
            double drift = wave(x, 1, z, 7);
            return (pool > 0.5 ? Blocks.CLAY : drift > 0.5 ? Blocks.GRAVEL : drift < -0.6 ? Blocks.SMOOTH_SANDSTONE : y == -1 ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState();
        }
        if (r > 21.8) for (double[] k : KEELS) {                                  // somebody's ribs, ship-sized
            double c = Math.cos(k[2]), s = Math.sin(k[2]), along = (x - k[0]) * c + (z - k[1]) * s, across = -(x - k[0]) * s + (z - k[1]) * c;
            if (Math.abs(along) > k[3] * 1.5 + 0.5) continue;
            int up = y + SUNK;
            if (Math.abs(across) < 0.6 && up == 0) return Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Math.abs(c) > 0.7 ? net.minecraft.core.Direction.Axis.X : net.minecraft.core.Direction.Axis.Z);
            boolean rib = Math.floorMod((int) Math.round(along), 3) == 0;
            double out = 2.6 * Math.sin(Math.min(1, (up + 1) / 5.0) * 1.7);
            if (rib && up >= 0 && up < 4 + Math.floorMod((int) Math.round(along) * 7, 4) && Math.abs(Math.abs(across) - out) < 0.62) return Blocks.SPRUCE_WOOD.defaultBlockState();
            if (up == 1 && !rib && Math.abs(Math.abs(across) - out) < 0.6 && roll(x, y, z) < 40) return Blocks.SPRUCE_PLANKS.defaultBlockState();
        }
        if (y <= SEA) return Blocks.WATER.defaultBlockState();
        if (y == 0 && r > 11 && r < 21.5 && pool < 0.4) {
            int n = roll(x, y, z);
            if (n < 1) return Blocks.BARREL.defaultBlockState();
            if (n < 3) return (n == 1 ? Blocks.DEAD_BRAIN_CORAL_BLOCK : Blocks.DEAD_TUBE_CORAL_BLOCK).defaultBlockState();
        }
        return lit(x, y, z, 8, 5);
    }
}
