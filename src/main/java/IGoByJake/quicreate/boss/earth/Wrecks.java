package IGoByJake.quicreate.boss.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The three wrecks the Wreckhermit lives in, block by block, the ordinary blocks anyone would build a ship of. From the
 * middle of the hull: x to its left, y up, z forward; open in front, where the crab goes in.
 */
public final class Wrecks {
    private static final Map<String, Map<BlockPos, BlockState>> ALL = new HashMap<>();

    private Wrecks() {
    }

    public static Map<BlockPos, BlockState> of(String name) {
        return ALL.computeIfAbsent(name, n -> switch (n) {
            case "galleon" -> galleon();
            case "whaler" -> whaler();
            default -> lightship();
        });
    }

    private static final class Yard {
        final Map<BlockPos, BlockState> all = new LinkedHashMap<>();

        void set(int x, int y, int z, BlockState s) {
            all.put(new BlockPos(x, y, z), s);
        }

        void set(int x, int y, int z, Block b) {
            set(x, y, z, b.defaultBlockState());
        }

        /** A tub: floor, sides and stern, so wide each way from the middle, from this row back to that one. */
        void tub(Block low, Block high, int wide, int front, int back, int top) {
            for (int z = back; z <= front; z++) {
                for (int x = -wide + 1; x < wide; x++) set(x, -1, z, low);
                for (int y = 0; y <= top; y++) for (int s = -1; s <= 1; s += 2) set(s * wide, y, z, y == 0 ? low : high);
            }
            for (int x = -wide + 1; x < wide; x++) for (int y = 0; y <= top; y++) set(x, y, back, y == 0 ? low : high);
        }
    }

    private static BlockState log(Block b, Direction.Axis axis) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState rail(Block b) {
        return b.defaultBlockState().setValue(FenceBlock.NORTH, true).setValue(FenceBlock.SOUTH, true);
    }

    /** The after half of a man-of-war: gun ports, a lit cabin, the stump of a mast with a rag of sail. */
    private static Map<BlockPos, BlockState> galleon() {
        Yard w = new Yard();
        w.tub(Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, 2, 1, -3, 1);
        for (int s = -1; s <= 1; s += 2) for (int z = -2; z <= 1; z++) if (z != 0) w.set(2 * s, 1, z, Blocks.DISPENSER.defaultBlockState().setValue(DirectionalBlock.FACING, s > 0 ? Direction.EAST : Direction.WEST));
        for (int s = -1; s <= 1; s++) w.set(s, 1, -3, s == 0 ? Blocks.SPRUCE_PLANKS : Blocks.YELLOW_STAINED_GLASS);
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= 1; z++) w.set(x, 2, z, slab(Blocks.OAK_SLAB, false));
        for (int s = -1; s <= 1; s += 2) for (int z = -3; z <= 0; z++) if (z != -1) w.set(2 * s, 2, z, rail(Blocks.SPRUCE_FENCE));
        for (int y = 2; y <= 5; y++) w.set(0, y, -1, log(Blocks.SPRUCE_LOG, Direction.Axis.Y));
        for (int x = -2; x <= 1; x++) if (x != 0) w.set(x, 5, -1, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
        w.set(-2, 4, -1, Blocks.WHITE_WOOL);
        w.set(-1, 4, -1, Blocks.WHITE_WOOL);
        w.set(-1, 3, -1, Blocks.WHITE_WOOL);
        w.set(1, 4, -1, Blocks.WHITE_WOOL);
        w.set(0, 3, -3, Blocks.LANTERN);
        return w.all;
    }

    /** A whaleboat with its gun in the bow, casks and bones on the deck, and the anchor at the side. */
    private static Map<BlockPos, BlockState> whaler() {
        Yard w = new Yard();
        w.tub(Blocks.SPRUCE_PLANKS, Blocks.OXIDIZED_CUT_COPPER, 2, 1, -3, 0);
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= 1; z++) w.set(x, 1, z, slab(Blocks.SPRUCE_SLAB, false));
        w.set(0, 0, 1, log(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X));
        w.set(0, 1, 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
        w.set(0, 2, 1, log(Blocks.POLISHED_BASALT, Direction.Axis.Z));
        w.set(0, 2, 0, Blocks.IRON_BLOCK);
        w.set(1, 1, -1, Blocks.BARREL);
        w.set(1, 1, -2, Blocks.BARREL);
        w.set(1, 2, -2, Blocks.BARREL);
        w.set(-1, 1, -2, log(Blocks.BONE_BLOCK, Direction.Axis.Z));
        w.set(-1, 1, -1, log(Blocks.BONE_BLOCK, Direction.Axis.Z));
        for (int y = 1; y <= 3; y++) w.set(0, y, -3, log(Blocks.BONE_BLOCK, Direction.Axis.Y));
        w.set(0, 4, -3, Blocks.LANTERN);
        w.set(-3, 0, 0, Blocks.CHAIN);
        w.set(-3, -1, 0, Blocks.ANVIL);
        return w.all;
    }

    /** Red below, white above, and a tower with a light on it. */
    private static Map<BlockPos, BlockState> lightship() {
        Yard w = new Yard();
        w.tub(Blocks.RED_CONCRETE, Blocks.RED_CONCRETE, 2, 1, -3, 1);
        for (int s = -1; s <= 1; s += 2) for (int z = -3; z <= 1; z++) w.set(2 * s, 1, z, Blocks.WHITE_CONCRETE);
        for (int x = -1; x <= 1; x++) w.set(x, 1, -3, Blocks.WHITE_CONCRETE);
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= 1; z++) w.set(x, 2, z, slab(Blocks.SMOOTH_STONE_SLAB, false));
        w.set(0, 2, -1, Blocks.RED_CONCRETE);
        w.set(0, 3, -1, Blocks.WHITE_CONCRETE);
        w.set(0, 4, -1, Blocks.SEA_LANTERN);
        w.set(0, 5, -1, slab(Blocks.CUT_COPPER_SLAB, false));
        w.set(1, 3, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        for (int s = -1; s <= 1; s += 2) w.set(2 * s, 2, -3, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        return w.all;
    }
}
