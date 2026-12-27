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
 * The Dredge's floor, as offsets from the middle of it: a basalt crust one block thick over at least six blocks of lava, a few
 * pillars to hide behind, a low broken lip of a block or two, open on one side. In a volcano it lies on the lake over the factory,
 * with a broken causeway to it from one of the openings in the crater ({@link IGoByJake.quicreate.caves.VolcanoField}).
 */
public final class CrustPlan {
    public static final int RADIUS = 28, LAVA_TOP = -2, LAVA_BOTTOM = -7, OUT = RADIUS + 7;
    /** How far its lip reaches; past that there is only a ledge here and there, level with the lava, to get out on. */
    private static final int LIP = RADIUS + 4;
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

    /** The way its lip is open unless somebody says otherwise: south. */
    private static final double SOUTH = Math.PI / 2;

    @Nullable
    public static BlockState at(int x, int y, int z) {
        return at(x, y, z, SOUTH);
    }

    /** The same with the lip open this way. */
    @Nullable
    public static BlockState at(int x, int y, int z, double open) {
        double r = Math.sqrt(x * x + z * z);
        if (r > OUT) return null;
        if (y < LAVA_BOTTOM) return y == LAVA_BOTTOM - 1 ? rock(x, y, z) : null;
        if (r <= RADIUS) {
            if (y <= LAVA_TOP) return Blocks.LAVA.defaultBlockState();
            if (y == -1) {
                // lines where the heat shows through: they fray and wander, swell here, run out there, and leave single blocks beside them
                double vein = Math.abs(wave(x * 1.7, z * 1.7) + 0.12 * wave(x * 3.1 + 7, z * 2.9 - 3)), wide = 0.15 + 0.055 * wave(x * 0.8 - 11, z * 0.9 + 5);
                int roll = roll(x, 7, z);
                return (vein < wide ? roll < 95 : vein < wide + 0.22 && roll < 6) ? Blocks.MAGMA_BLOCK.defaultBlockState() : rock(x, y, z);
            }
            for (int[] p : PILLARS) {
                int d = Math.abs(x - p[0]) + Math.abs(z - p[1]);
                if (d <= 2 && y < p[2] - d - (d > 0 ? roll(x, 0, z) % 2 : 0)) return Blocks.BASALT.defaultBlockState();
            }
            return Blocks.AIR.defaultBlockState();
        }
        if (r > LIP) return y <= LAVA_TOP && y >= LAVA_TOP - 1 && r < LIP + 0.9 + 1.3 * wave(x * 1.4 + 3, z * 1.4 - 8) ? rock(x, y, z) : null;
        if (y < 0) return rock(x, y, z);
        double c = Math.cos(open), s = Math.sin(open);
        boolean gap = x * c + z * s > 0 && Math.abs(-x * s + z * c) <= 2.5;
        double top = 1.2 + wave(x, z) * 0.6 + 0.45 * wave(x * 3.1 + 2, z * 3.3 - 6) - Math.max(0, r - RADIUS - 2) * 0.7;
        return !gap && y < top ? Blocks.BASALT.defaultBlockState() : Blocks.AIR.defaultBlockState();
    }

    /** On a lake whose highest lava is at this height, the middle of the floor. */
    public static BlockPos over(int x, int lava, int z) {
        return new BlockPos(x, lava - LAVA_TOP, z);
    }

    /** What is left of a causeway to it: stumps of basalt standing in the lava, one to three blocks between them. */
    public static final class Causeway {
        /** Which way it leaves the arena. */
        public final double angle;
        private final double length;
        private final int rise;
        private final boolean[] stands;

        /** To this place, measured from the middle of the floor. */
        public Causeway(double dx, double dz, int rise, long seed) {
            angle = Math.atan2(dz, dx);
            length = Math.hypot(dx, dz);
            this.rise = rise;
            stands = new boolean[Math.max(1, (int) Math.ceil(length - RADIUS) + 2)];
            net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(seed);
            for (int i = 0; i < stands.length; ) {
                for (int n = 3 + random.nextInt(4); n > 0 && i < stands.length; n--) stands[i++] = true;
                if (stands.length - i > 5) i += 1 + random.nextInt(3);          // never a gap right at the end
            }
        }

        @Nullable
        public BlockState at(int x, int y, int z) {
            double c = Math.cos(angle), s = Math.sin(angle), along = x * c + z * s - RADIUS, across = -x * s + z * c;
            if (along < 0 || along >= stands.length || !stands[(int) along] || Math.abs(across) > 1.7 + 0.35 * wave(x * 2, z * 2)) return null;
            int top = -1 + (int) Math.round(rise * along / Math.max(1, length - RADIUS));
            return y > top || y < -4 ? null : rock(x, y, z);
        }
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
