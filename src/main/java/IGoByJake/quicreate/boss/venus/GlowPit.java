package IGoByJake.quicreate.boss.venus;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A round pit in the Toxic Caves with smooth walls and a flat lid, because something runs over all of it. Heaps of raw waste lie about in it. They do not like to be knocked. */
public final class GlowPit extends Arena {
    /** The surfaces the salamander runs on. */
    public static final double WALL = 16.4, ROOF = 10;

    public GlowPit() {
        super("pit", 22, -4, (int) ROOF + 4);
    }

    @Override
    public PhasedBoss lay(ServerLevelAccessor level, BlockPos centre) {
        return Toxolotl.lay(level, centre);
    }

    @Override
    protected BlockState bed(int x, int y, int z) {
        return rock(x, y, z);
    }

    @Override
    protected BlockState litter() {
        return other("alexscaves:radrock", Blocks.TUFF);
    }

    @Override
    protected BlockState roots() {
        return other("alexscaves:radrock_uranium_ore", Blocks.VERDANT_FROGLIGHT);
    }

    /** Where the waste lies, and how high. */
    private static final Vec3[] HEAPS = {new Vec3(-8, 2, 3), new Vec3(-9, 1, 4), new Vec3(8, 1, 6), new Vec3(4, 1, -10), new Vec3(5, 2, -11), new Vec3(-10, 1, -6), new Vec3(11, 1, -3)};

    /** How many of them are left round this middle. With drums = true those of an older pit, where drums stood in their place, are changed first. */
    static int heaps(net.minecraft.world.level.Level level, BlockPos centre, boolean drums) {
        Block old = other("alexscaves:waste_drum", Blocks.AIR).getBlock();
        int left = 0;
        for (Vec3 h : HEAPS) for (int y = 0; y < h.y; y++) {
            BlockPos p = centre.offset((int) h.x, y, (int) h.z);
            BlockState s = level.getBlockState(p);
            if (drums && !s.isAir() && s.is(old)) level.setBlock(p, s = waste(), 2 | 16);
            if (y == 0 && s.is(waste().getBlock())) left++;
        }
        return left;
    }

    public static BlockState waste() {
        return other("alexscaves:unrefined_waste", Blocks.YELLOW_TERRACOTTA);
    }

    /** The floor where acid has been over it. */
    static BlockState wet() {
        return other("alexscaves:acidic_radrock", Blocks.LIME_TERRACOTTA);
    }

    private static BlockState rock(int x, int y, int z) {
        double seam = Math.abs(wave(x, y * 1.4, z, 7));
        if (seam < 0.022) return other("alexscaves:sulfur", Blocks.VERDANT_FROGLIGHT);
        return other("alexscaves:radrock", Blocks.TUFF);
    }

    @Override
    public BlockState at(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z), a = Math.atan2(z, x);
        if (r > out - 0.5) return null;
        boolean door = z > 0 && Math.abs(x) < 3 && y < 5 && y >= 0;
        if (y < 0) {                                               // bare rock, eaten into wherever acid has stood
            if (y == -1 && r < WALL + 1) {
                double wet = wave(x, 5, z, 5.5);
                if (wet > 0.42) return wet();
                if (wet < -0.8) return other("alexscaves:sulfur", Blocks.VERDANT_FROGLIGHT);
            }
            return rock(x, y, z);
        }
        if (y >= ROOF || r > WALL + 0.4 && !door) {
            if (y > ROOF + 3) return null;
            // what light there is comes out of the rock: veins of ore, in the roof and round the walls, no two alike
            boolean skin = y == (int) ROOF && r < WALL || y < ROOF && r < WALL + 1.6;
            return skin && Math.abs(wave(x * 1.3 + y, z * 0.8, z - y, 5.5)) < 0.045 && roll(x, y, z) < 55 ? other("alexscaves:radrock_uranium_ore", Blocks.VERDANT_FROGLIGHT) : rock(x, y, z);
        }
        if (!door) for (Vec3 d : HEAPS) if (x == (int) d.x && z == (int) d.z && y < d.y) return waste();
        if (y == 0 && r > WALL - 4 && roll(x, 1, z) < 9) return other(roll(x, 2, z) < 40 ? "alexscaves:sulfur_bud_medium" : roll(x, 2, z) < 70 ? "alexscaves:sulfur_cluster" : "alexscaves:sulfur_bud_small", Blocks.AIR);
        return lit(x, y, z, 5, 15);
    }
}
