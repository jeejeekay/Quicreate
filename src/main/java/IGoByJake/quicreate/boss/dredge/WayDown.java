package IGoByJake.quicreate.boss.dredge;

import IGoByJake.quicreate.caves.VolcanoField;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * What the Dredge's end does to the factory under it: a hole through the crust, the lava and the roof, walled with basalt, with
 * broken steps going round and down in it, and a heap of rubble in the room below. A second way in, for whoever has earned it.
 */
final class WayDown {
    /** Round the middle cell of the shaft, one after the other. */
    private static final int[][] STEPS = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    private static final int FAR = 20, THICK = 10;

    private WayDown() {
    }

    static void tear(Dredge boss) {
        if (!(boss.level() instanceof ServerLevel level) || VolcanoField.near(level, level, new ChunkPos(boss.blockPosition()), 0).isEmpty()) return;
        BlockPos home = BlockPos.containing(boss.middle()), room = room(level, home);
        if (room == null) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = home.getY() - 1, floor = room.getY();
        while (floor > room.getY() - 24 && level.getBlockState(p.set(room.getX(), floor - 1, room.getZ())).isAir()) floor--;
        for (int y = room.getY() + 1; y <= top; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {        // the wall first, so that no lava runs
            if (Math.max(Math.abs(x), Math.abs(z)) == 2 && !level.getFluidState(p.set(room.getX() + x, y, room.getZ() + z)).isEmpty()) level.setBlock(p, rock(x, y, z), 2 | 16);
        }
        for (int y = top; y > room.getY(); y--) {
            int[] step = STEPS[(top - y) % STEPS.length];
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setBlock(p.set(room.getX() + x, y, room.getZ() + z), x == step[0] && z == step[1] && y < top ? rock(x, y, z) : Arena.air(), 2 | 16);
        }
        int high = Math.min(room.getY() - floor - 3, 8);
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double heap = high - Math.hypot(x, z) * 1.25 + Arena.wave(x, 0, z, 2) * 0.8;
            for (int y = 0; y < heap; y++) if (level.getBlockState(p.set(room.getX() + x, floor + y, room.getZ() + z)).isAir()) level.setBlock(p, rock(x, y, z), 2 | 16);
        }
        level.playSound(null, room.above(4), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4, 0.4F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, room.getX() + 0.5, home.getY() + 1, room.getZ() + 0.5, 3, 1, 1, 1, 0);
        level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, room.getX() + 0.5, home.getY(), room.getZ() + 0.5, 40, 1, 1, 1, 0.05);
    }

    /** The highest free block of the nearest room under the lake one can fall into without being walled in. Null: there is none. */
    @Nullable
    private static BlockPos room(ServerLevel level, BlockPos home) {
        BlockPos best = null;
        double near = 1e9;
        for (int x = -FAR; x <= FAR; x++) for (int z = -FAR; z <= FAR; z++) {
            double d = x * x + z * z;
            if (d >= near || d > FAR * FAR) continue;
            int y = under(level, home.getX() + x, home.getY() - 2, home.getZ() + z);
            if (y == Integer.MIN_VALUE) continue;
            boolean all = true;
            for (int[] s : STEPS) all &= Math.abs(under(level, home.getX() + x + s[0], home.getY() - 2, home.getZ() + z + s[1]) - y) == 0;
            if (!all) continue;
            best = new BlockPos(home.getX() + x, y, home.getZ() + z);
            near = d;
        }
        return best;
    }

    /** Down through the lava and a roof: the first of at least five free blocks, or MIN_VALUE. */
    private static int under(ServerLevel level, int x, int lava, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, lava, z);
        while (p.getY() > lava - 14 && !level.getFluidState(p).isEmpty()) p.move(0, -1, 0);
        int roof = p.getY();
        if (roof == lava || !level.getFluidState(p).isEmpty()) return Integer.MIN_VALUE;
        while (p.getY() > roof - THICK && !level.getBlockState(p).isAir()) {
            if (level.getBlockState(p).hasBlockEntity()) return Integer.MIN_VALUE;
            p.move(0, -1, 0);
        }
        int first = p.getY();
        for (int i = 0; i < 5; i++, p.move(0, -1, 0)) if (!level.getBlockState(p).isAir()) return Integer.MIN_VALUE;
        return first;
    }

    private static BlockState rock(int x, int y, int z) {
        int n = Arena.roll(x, y, z);
        return (n < 45 ? Blocks.BASALT : n < 75 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE).defaultBlockState();
    }
}
