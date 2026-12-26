package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.fossil.FossilBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Boneyard under the unfinished pyramid: a round hall cut into red Martian sandstone, layer on layer, for what they found down
 * here. The rest of the herd still lies in its walls, ribs and skulls showing, and the walls are thick enough to be run into. Four
 * pillars hold the roof up, a gate leads out to the south. It is built of what the buildings above it are built of.
 */
public final class BoneyardPlan extends Arena {
    private static final int RADIUS = 24;
    public static final int[][] PILLARS = {{9, 9}, {-9, 9}, {-9, -9}, {9, -9}};

    BoneyardPlan() {
        super("boneyard", 31, -5, 24);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        return FossilBoss.lay(level, centre);
    }

    @Override
    protected BlockState litter() {
        return sand();
    }

    @Override
    protected BlockState bed(int x, int y, int z) {
        return rock(x, y, z);
    }

    private static BlockState cut() {
        return other("quicreate:cut_mars_sandstone", Blocks.CUT_RED_SANDSTONE);
    }

    private static BlockState smooth() {
        return other("quicreate:smooth_mars_sandstone", Blocks.SMOOTH_RED_SANDSTONE);
    }

    private static BlockState carved() {
        return other("quicreate:chiseled_mars_sandstone", Blocks.CHISELED_RED_SANDSTONE);
    }

    /** It must not fall, so it only lies where there is something under it. */
    private static BlockState sand() {
        return other("ad_astra:mars_sand", Blocks.RED_SAND);
    }

    private static BlockState bone(Direction.Axis axis) {
        return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** Beds of sandstone, some darker, some smooth, rising and falling a little, with the planet's own stone between them. */
    private static BlockState rock(int x, int y, int z) {
        double at = y + 1.6 * wave(x, 0, z, 17);
        int bed = Math.floorMod((int) Math.floor(at), 11);
        Block stone = Blocks.RED_SANDSTONE;
        return bed == 4 || bed == 5 ? other("ad_astra:mars_stone", Blocks.BROWN_TERRACOTTA) : bed == 9 ? smooth() : other("quicreate:mars_sandstone", stone);
    }

    /** How far the open space reaches at this height. */
    private static double inner(double a, int y) {
        double r = RADIUS + 0.5 * Math.sin(a * 7 + y * 0.4);
        return y <= 9 ? r : r * Math.sqrt(Math.max(0, 1 - Math.pow((y - 9) / 13.0, 2)));
    }

    @Override
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
        if (y < 0) {
            if (r > out - 2) return null;
            if (y < -1 || r > RADIUS + 1) return rock(x, y, z);
            if (r < 5.4 && r > 4.5) return carved();
            double drift = wave(x, 0, z, 5);
            if (drift > 0.5) return sand();
            if (Math.abs(Math.sin(a * 6)) < 0.09 && r > 6 && r < 21) return bone(Math.abs(x) > Math.abs(z) ? Direction.Axis.X : Direction.Axis.Z);   // the spokes of something very big
            return drift < -0.55 ? cut() : smooth();
        }
        boolean gate = z > 0 && Math.abs(x) <= 2 && y <= (Math.abs(x) == 2 ? 4 : 5);
        double in = inner(a, y), shell = y <= 9 ? out - 0.5 : in + 5;
        if (gate && r > in - 1) return z == RADIUS + 3 ? Bosses.BONE_GATE.get().defaultBlockState() : z <= out ? air() : null;
        if (r > in) {
            if (r > shell) return null;
            if (r < in + 1.6) {                                                    // the face of the wall
                double deg = Math.toDegrees(a) + 360, rib = deg % 30;
                if (Math.abs(x) <= 4 && z > 0 && y <= 7) return y == 7 || y == 0 ? carved() : cut();
                double bow = 6 + 7 * Math.sin(Math.min(1, y / 12.0) * Math.PI * 0.5);     // ribs, bending over with height
                if (y < 15 && Math.abs(rib - bow) < 1.5 && (int) (deg / 30) % 3 != 1) return bone(Direction.Axis.Y);
                if ((int) (deg / 30) % 3 == 1 && skull(rib - 15, y - 4)) return bone(Direction.Axis.Y);
            }
            return rock(x, y, z);
        }
        for (int[] p : PILLARS) {
            double d = Math.hypot(x - p[0], z - p[1]);
            if (d < (y < 1 || y > 13 ? 2.3 : 1.6)) return y % 5 == 3 ? carved() : y < 1 || y > 13 ? smooth() : cut();
        }
        if (y == 0 && r > RADIUS - 2.2 && roll(x, y, z) < 38 && !(z > 0 && Math.abs(x) < 5)) return roll(x, 5, z) < 45 ? bone(roll(x, 9, z) < 50 ? Direction.Axis.X : Direction.Axis.Z) : sand();
        return lit(x, y, z, 6, 15);
    }

    /** One of the herd, seen from the front: brow horns, frill, two eyes. dx in degrees along the wall. */
    private static boolean skull(double dx, int y) {
        double s = Math.abs(dx) / 2.4;
        if (y >= 5 || y < -3 || s > 5) return false;
        if (y >= 2) return Math.abs(s - (1.6 + (y - 2) * 0.9)) < 0.7 || y == 2 && s < 3.4;           // horns
        if (y == 1) return !(s > 0.7 && s < 1.9) && s < 3.4;                                          // eyes
        return s < 1.7 + y * 0.35 + 0.4;
    }
}
