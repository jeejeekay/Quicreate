package IGoByJake.quicreate.boss.dredge;

import IGoByJake.quicreate.caves.VolcanoField;
import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What the Dredge's end does to the factory under it: a hole through the crust, the lava and the roof, thirty degrees off straight like the
 * light that cuts it, three blocks wide, walled with basalt, with steps one can also climb. In the room below they go on
 * round a post of what ran down and set, to a heap of rubble. A
 * second way in, for whoever has earned it. Layer 0 is the crust.
 */
final class WayDown {
    /** How far it goes to the side for every block down. */
    static final double LEAN = Math.tan(Math.PI / 6);
    private static final int[][] ROUND = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    private static final int FAR = 12, LAVA = 14, THICK = 10, HIGH = 5, WAYS = 16, ROOM = 1500;
    private static final List<int[]> NEAR = new ArrayList<>();

    static {
        for (int x = -FAR; x <= FAR; x++) for (int z = -FAR; z <= FAR; z++) if (x * x + z * z <= FAR * FAR) NEAR.add(new int[]{x, z});
        NEAR.sort(Comparator.comparingInt(p -> p[0] * p[0] + p[1] * p[1]));
    }

    private final ServerLevel level;
    /** The middle of it in the crust. */
    private final BlockPos top;
    /** Which way it leans. */
    final Vec3 way;
    /** How many layers there are; and the floor of the room under it. */
    private final int layers, floor;
    private final BlockPos[] steps;
    private int done, tried;

    private WayDown(ServerLevel level, BlockPos top, Vec3 way, int layers) {
        this.level = level;
        this.top = top;
        this.way = way;
        this.layers = layers;
        BlockPos.MutableBlockPos p = middle(top, way, layers).mutable();
        int y = p.getY();
        while (y > p.getY() - 40 && level.getBlockState(new BlockPos(p.getX(), y - 1, p.getZ())).isAir()) y--;
        floor = y;
        steps = new BlockPos[layers];
        for (int up = 3; up >= 2; up--, tried = 0) if (step(1, up)) return;
        for (int i = 1; i < layers; i++) steps[i] = middle(top, way, i).offset(ROUND[i % 8][0], 0, ROUND[i % 8][1]);
    }

    /** Where it can be, as near to the middle as there is one, or null: there is no factory under this Dredge, or no room in it near enough. */
    @Nullable
    static WayDown under(Dredge boss) {
        if (!(boss.level() instanceof ServerLevel level) || VolcanoField.near(level, level, new ChunkPos(boss.blockPosition()), 0).isEmpty()) return null;
        BlockPos home = BlockPos.containing(boss.middle()).below();
        int first = boss.getRandom().nextInt(WAYS);
        java.util.Set<BlockPos> closets = new java.util.HashSet<>();
        for (int[] n : NEAR) for (int k = 0; k < WAYS; k++) {
            double a = Math.PI * 2 * (first + k) / WAYS;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            BlockPos top = home.offset(n[0], 0, n[1]);
            int layers = through(level, top, way);
            if (layers > 0 && roomy(level, middle(top, way, layers), closets)) return new WayDown(level, top, way, layers);
        }
        return null;
    }

    private static BlockPos middle(BlockPos top, Vec3 way, int layer) {
        double off = LEAN * (layer + 0.5);
        return top.offset((int) Math.round(way.x * off), -layer, (int) Math.round(way.z * off));
    }

    /** Down through the lava and a roof to a room: how many layers that is, or 0 if there is none this way. */
    private static int through(ServerLevel level, BlockPos top, Vec3 way) {
        int i = 1;
        while (i <= LAVA && !level.getFluidState(middle(top, way, i)).isEmpty()) i++;
        if (i == 1 || i > LAVA) return 0;
        for (int roof = i; i < roof + THICK; i++) {
            BlockPos m = middle(top, way, i);
            if (level.getBlockState(m).isAir()) {
                if (i == roof) return 0;
                for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 0; y < HIGH; y++) if (!level.getBlockState(m.offset(x, -y, z)).isAir()) return 0;
                return i;
            }
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (level.getBlockState(m.offset(x, 0, z)).hasBlockEntity()) return 0;
        }
        return 0;
    }

    /** Is this a room, or only a hollow between two roofs? */
    private static boolean roomy(ServerLevel level, BlockPos from, java.util.Set<BlockPos> closets) {
        if (closets.contains(from)) return false;
        java.util.Set<BlockPos> been = new java.util.HashSet<>(List.of(from));
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(been);
        while (!next.isEmpty() && been.size() < ROOM) {
            BlockPos p = next.poll();
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos q = p.relative(d);
                if (level.getBlockState(q).isAir() && been.add(q)) next.add(q);
            }
        }
        if (been.size() >= ROOM) return true;
        closets.addAll(been);
        return false;
    }

    /** The middle of the hole in the floor. */
    Vec3 entry() {
        return Vec3.atBottomCenterOf(top).add(0, 1, 0);
    }

    /** How many layers there are. */
    int deep() {
        return layers;
    }

    /** How deep under the floor the light that cuts it ends. */
    double light() {
        return done < layers ? done : top.getY() + 1 - floor;
    }

    private boolean open(BlockPos p, int layer) {
        if (layer < 0) return true;
        BlockPos m = middle(top, way, layer);
        return Math.abs(p.getX() - m.getX()) <= 1 && Math.abs(p.getZ() - m.getZ()) <= 1;
    }

    /** One stone in every layer, each beside the last one, with room over it to stand and to jump: from this layer on down. */
    private boolean step(int layer, int up) {
        if (layer >= layers) return true;
        if (tried++ > 40000) return false;
        BlockPos m = middle(top, way, layer), last = steps[layer - 1];
        for (int far = 1; far <= (layer == 1 ? 1 : 2); far++) for (int[] r : ROUND) {
            BlockPos p = m.offset(r[0], 0, r[1]);
            if (layer > 1) {
                int x = Math.abs(p.getX() - last.getX()), z = Math.abs(p.getZ() - last.getZ());
                if (Math.max(x, z) != 1 || x + z != far) continue;         // straight on if it can, or else across a corner
            }
            boolean free = true;
            for (int k = 1; k <= up && free; k++) {
                free = open(p, layer - k);
                if (layer - k > 0) free &= steps[layer - k].getX() != p.getX() || steps[layer - k].getZ() != p.getZ();
            }
            if (!free) continue;
            steps[layer] = p;
            if (step(layer + 1, up)) return true;
        }
        return false;
    }

    /** The rock closes round it first, so that no lava runs in. */
    void walls() {
        for (int i = 0; i < layers; i++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos p = middle(top, way, i).offset(x, 0, z);
            if (Math.max(Math.abs(x), Math.abs(z)) == 2 && !level.getFluidState(p).isEmpty()) level.setBlock(p, rock(p), 2 | 16);
        }
    }

    /** One layer more. Once it is through, what ran down stands in the room below. */
    void cuts() {
        if (done >= layers) return;
        int i = done++;
        BlockPos m = middle(top, way, i);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos p = m.offset(x, 0, z);
            level.setBlock(p, i > 0 && p.equals(steps[i]) ? rock(p) : Arena.air(), 2 | 16);
        }
        if (done < layers) return;
        BlockPos under = middle(top, way, layers), last = steps[layers - 1];
        // what ran down has set: a post from under the hole to the floor, with the steps going on round it
        int at = -1;
        for (int hard = 1; hard >= 0 && at < 0; hard--) for (int k = 0; k < ROUND.length && at < 0; k++) {
            BlockPos p = under.offset(ROUND[k][0], 0, ROUND[k][1]);
            if (Math.max(Math.abs(p.getX() - last.getX()), Math.abs(p.getZ() - last.getZ())) != 1) continue;
            boolean free = true;
            for (int up = 1; up <= 3 && hard > 0; up++) free &= open(p, layers - up) && (steps[layers - up].getX() != p.getX() || steps[layers - up].getZ() != p.getZ());
            if (free) at = k;
        }
        for (int down = 0; under.getY() - down >= floor; down++) {
            put(under.below(down + 1));
            put(under.offset(ROUND[(Math.max(0, at) + down) % 8][0], -down, ROUND[(Math.max(0, at) + down) % 8][1]));
        }
        int high = Math.min(under.getY() - floor - 4, 4);
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            double heap = high - Math.max(0, Math.hypot(x, z) - 1.5) * 0.9 + Arena.wave(x, 0, z, 2) * 0.8;
            for (int k = 0; k < heap; k++) put(under.offset(x, 0, z).atY(floor + k));
        }
        level.playSound(null, m, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4, 0.4F);
    }

    private void put(BlockPos p) {
        if (p.getY() >= floor && level.getBlockState(p).isAir()) level.setBlock(p, rock(p), 2 | 16);
    }

    private static BlockState rock(BlockPos p) {
        int n = Arena.roll(p.getX(), p.getY(), p.getZ());
        return (n < 45 ? Blocks.BASALT : n < 75 ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE).defaultBlockState();
    }
}
