package IGoByJake.quicreate.boss.mars;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Where the underzealots pray: a high round cave in the Forlorn Hollows with a great eye laid into its floor of soft droppings, candles, idols, eyes in the walls and one great one in the middle of the roof, and under that a heap of earth that breathes. */
public final class SunkenShrine extends Arena {
    private static final int ROOF = 15;
    /** How high up the eye in the roof hangs. */
    public static final int EYE = 14;
    /** Where those kneel who come to pray. */
    public static final double RING = 9;

    public SunkenShrine() {
        super("shrine", 28, -4, ROOF + 5);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        return DireMole.lay(level, centre);
    }

    @Override
    protected BlockState bed(int x, int y, int z) {
        return rock(x, y, z);
    }

    @Override
    protected BlockState litter() {
        return Blocks.PACKED_MUD.defaultBlockState();
    }

    private static BlockState rock(int x, int y, int z) {
        double band = wave(x, y * 1.8, z, 8);
        if (Math.abs(band - 0.3) < 0.025) return Blocks.SHROOMLIGHT.defaultBlockState();
        if (y >= 0 && wave(x * 1.3 + 40, y * 1.3, z * 1.3, 5) > 0.42) return other(roll(x, y, z) < 38 ? "alexscaves:peering_coprolith" : "alexscaves:coprolith", Blocks.DRIPSTONE_BLOCK);
        return band > 0.1 ? other("alexscaves:guanostone", Blocks.DRIPSTONE_BLOCK) : other("ad_astra:mars_stone", Blocks.BROWN_TERRACOTTA);
    }

    private static double roof(int x, int z) {
        double r = Math.sqrt(x * x + z * z);
        return ROOF + 1.2 - Math.pow(r / 25, 4) * 9 + wave(x, 0, z, 4) * 0.9;
    }

    @Override
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
        if (r > out - 0.5) return null;
        if (y < 0) {
            if (y < -1 || r > 24) return rock(x, y, z);
            if (y == -1) {                                         // the eye: a pupil, a lens of brick about it, and the ring they kneel on
                double lens = Math.abs(z) - 5.6 * (1 - x * x / 72.0);
                if (x == 0 && z == 0 || Math.abs(r - RING) < 0.55 && Math.floorMod((int) Math.round(Math.toDegrees(a)), 60) < 12) return other("alexscaves:guanostone_chiseled", Blocks.CHISELED_RED_SANDSTONE);
                if (r < 2.3 || Math.abs(r - RING) < 0.55 || Math.abs(lens) < 0.75 && Math.abs(x) < 9) return other(r < 2.3 ? "alexscaves:guanostone_tiles" : "alexscaves:guanostone_bricks", Blocks.CUT_RED_SANDSTONE);
            }
            double soft = wave(x, 0, z, 5);
            return soft > -0.1 ? other("alexscaves:guano_block", Blocks.PACKED_MUD) : rock(x, y, z);
        }
        boolean gate = z > 0 && Math.abs(x) <= 2 && y <= 3;
        double roof = roof(x, z);
        if (y > roof || r > 24 + wave(x, y, z, 5)) return gate ? air() : y > roof + 4 ? null : rock(x, y, z);
        if (x == 0 && z == 0 && y == EYE) return other("alexscaves:beholder", Blocks.CRYING_OBSIDIAN);          // it sees everything that goes on down there
        if (Math.abs(x) + Math.abs(z) == 1 && y == EYE + 1 || x == 0 && z == 0 && y > EYE) return other("alexscaves:thornwood_wood", Blocks.DARK_OAK_WOOD);
        for (int i = 0; i < 6; i++) {                              // the idols, on posts, looking in
            double b = Math.PI * 2 * i / 6;
            int px = (int) Math.round(Math.cos(b) * 20), pz = (int) Math.round(Math.sin(b) * 20);
            Direction in = Math.abs(px) > Math.abs(pz) ? px > 0 ? Direction.WEST : Direction.EAST : pz > 0 ? Direction.NORTH : Direction.SOUTH;
            if (x == px && z == pz && y <= 3) return other(y == 3 ? "alexscaves:guanostone_chiseled" : "alexscaves:thornwood_log", y == 3 ? Blocks.CHISELED_RED_SANDSTONE : Blocks.DARK_OAK_LOG);
            if (x == px + in.getStepX() && z == pz + in.getStepZ() && y == 2) {
                BlockState idol = other("alexscaves:forsaken_idol", Blocks.REDSTONE_WALL_TORCH);
                return idol.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? idol.setValue(BlockStateProperties.HORIZONTAL_FACING, in) : idol;
            }
        }
        for (int i = 0; i < 12 && y == 0; i++) {
            double b = Math.PI * 2 * (i + 0.5) / 12;
            if (x == (int) Math.round(Math.cos(b) * 12) && z == (int) Math.round(Math.sin(b) * 12)) return Blocks.RED_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 1 + (i * 7) % 4).setValue(BlockStateProperties.LIT, true);
        }
        int roll = roll(x, 0, z);
        if (r > 6 && roll < 5 && y > roof - 1 - roll % 3) {
            int down = (int) Math.ceil(roof - 1 - y);
            boolean tip = y - 1 <= roof - 1 - roll % 3;
            return Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN)
                    .setValue(PointedDripstoneBlock.THICKNESS, tip ? net.minecraft.world.level.block.state.properties.DripstoneThickness.TIP : down < 1 ? net.minecraft.world.level.block.state.properties.DripstoneThickness.BASE : net.minecraft.world.level.block.state.properties.DripstoneThickness.MIDDLE);
        }
        if (y == 0 && r > 20.5 && roll < 18 && !(z > 0 && Math.abs(x) < 5)) return rock(x, 3, z);
        return lit(x, y, z, 6, 15);
    }
}
