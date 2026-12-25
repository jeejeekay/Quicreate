package IGoByJake.quicreate.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * A world tree: a trunk wide enough to hollow out into rooms (flared foot, slow taper, a slight lean), big
 * branches leaving the upper trunk in a spiral, each ending in a cloud of leaves, a crown on top, and roots
 * snaking over the ground. Built as a structure ({@code quicreate:shape}); it is clip-safe, so each chunk builds
 * only its own part: every random number is drawn up front, and the ragged leaf edges come from a position hash.
 * <p>The leaves decay like any tree's. Twigs run through every leaf cloud, each leaf is placed already knowing its
 * distance to the wood (worked out over the whole tree), and leaves more than 6 steps from wood are left out. All the
 * wood is forced into place (a branch through a hillside still gets its wood), since a skipped branch would leave
 * the leaves counted from it to decay. Glow berry vines hang from the clouds' undersides ({@code glow_berries}).
 */
public class GiantTreeFeature extends ShapedFeature<GiantTreeConfiguration> {

    public GiantTreeFeature(Codec<GiantTreeConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean clipSafe() {
        return true;
    }

    private record Branch(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, double cloud) {
    }

    @Override
    protected void build(GiantTreeConfiguration config, RandomSource random, Ground ground, Shape shape) {
        // ---- everything random, drawn before anything is placed ----
        int height = config.height().sample(random);
        double radius = config.trunkRadius().sample(random);
        double leanA = random.nextDouble() * Mth.TWO_PI, lean = 2 + random.nextDouble() * 3;
        double leanX = Math.cos(leanA) * lean, leanZ = Math.sin(leanA) * lean;
        int base = ground.at(0, 0) + 1;
        int sink = 8;

        int branchCount = config.branches().sample(random);
        Branch[] branches = new Branch[branchCount + 1];
        double spin = random.nextDouble() * Mth.TWO_PI;
        for (int b = 0; b < branchCount; b++) {
            double a = spin + b * 2.39996 + (random.nextDouble() - 0.5) * 0.5;   // golden-angle spiral
            double t = 0.5 + 0.38 * (b + random.nextDouble()) / Math.max(1, branchCount);
            double hy = t * height;
            double[] c = centre(hy, height, leanX, leanZ);
            double rHere = trunkRadius(radius, hy, height);
            double len = config.branchLength().sample(random);
            double rise = len * (0.3 + random.nextDouble() * 0.35);
            double sx = c[0] + Math.cos(a) * rHere * 0.6, sz = c[1] + Math.sin(a) * rHere * 0.6;
            double ex = c[0] + Math.cos(a) * (rHere + len), ez = c[1] + Math.sin(a) * (rHere + len);
            double thick = Math.max(1.5, radius * (0.32 + random.nextDouble() * 0.12));
            branches[b] = new Branch(sx, base + hy, sz, ex, base + hy + rise, ez, thick, Math.max(1.2, thick * 0.45), config.clusterRadius().sample(random));
        }
        double[] top = centre(height, height, leanX, leanZ);
        double crown = config.clusterRadius().sample(random) * 1.35;
        branches[branchCount] = new Branch(top[0], base + height - 4, top[1], top[0], base + height + 2, top[1], trunkRadius(radius, height, height), 2, crown);
        double[] twigSpin = new double[branches.length];
        for (int b = 0; b < branches.length; b++) twigSpin[b] = random.nextDouble() * Mth.TWO_PI;

        int rootCount = config.roots().sample(random);
        double[][] roots = new double[rootCount][];
        for (int i = 0; i < rootCount; i++) {
            double a = spin + (i + 0.5 + (random.nextDouble() - 0.5) * 0.6) * Mth.TWO_PI / Math.max(1, rootCount);
            roots[i] = new double[]{a, radius * (1.3 + random.nextDouble() * 1.1), 1.6 + random.nextDouble() * 1.4, random.nextDouble() * 100};
        }

        // All the wood, whole (not clipped): the leaves' distances are worked out from it below.
        Wood wood = new Wood(shape, config.trunk());
        // ---- trunk ----
        for (int y = -sink; y <= height; y++) {
            double[] c = centre(Math.max(0, y), height, leanX, leanZ);
            trunkDisk(wood, c[0], base + y, c[1], trunkRadius(radius, y, height), Shape.Mode.FORCE);
        }
        // ---- roots: out over the ground, sinking in as they go ----
        for (double[] root : roots) {
            double len = root[1];
            for (double s = 0; s <= len; s += 0.7) {
                double f = s / len;
                double a = root[0] + 0.35 * Math.sin(root[3] + s * 0.25);
                double d = radius * 0.8 + s;
                double x = Math.cos(a) * d, z = Math.sin(a) * d;
                double r = Mth.lerp(f, root[2] + 1.2, 0.8);
                int gy = ground.at((int) Math.round(x), (int) Math.round(z)) + 1;
                double y = gy + (1 - f) * r * 0.6 - f * 1.5;
                ball(wood, x, y, z, r, ground);
            }
        }
        // ---- branches, and twigs spreading through each leaf cloud so every leaf is near wood ----
        for (int i = 0; i < branches.length; i++) {
            Branch b = branches[i];
            line(wood, b.x0, b.y0, b.z0, b.x1, b.y1, b.z1, b.r0, b.r1, true);
            double cy = b.y1 + 1;
            int twigs = Math.max(6, (int) Math.round(b.cloud * 0.8));
            for (int k = 0; k < twigs; k++) {
                double a = twigSpin[i] + k * Mth.TWO_PI / twigs;
                double reach = b.cloud * (k % 2 == 0 ? 0.78 : 0.55);
                double up = (k % 3 - 1) * b.cloud * 0.12;
                line(wood, b.x1, cy, b.z1, b.x1 + Math.cos(a) * reach, cy + up, b.z1 + Math.sin(a) * reach, 0.5, 0.5, false);
            }
            line(wood, b.x1, b.y1, b.z1, b.x1, cy + b.cloud * 0.4, b.z1, 0.5, 0.5, false);
        }
        // ---- leaves: every leaf cloud, kept only within 6 steps (through leaves) of wood, like a real tree ----
        java.util.Set<Long> leaves = new java.util.HashSet<>();
        for (Branch b : branches) cloud(leaves, wood.all, b.x1, b.y1 + 1, b.z1, b.cloud);
        java.util.Map<Long, Integer> dist = new java.util.HashMap<>();
        java.util.ArrayDeque<Long> queue = new java.util.ArrayDeque<>();
        for (long w : wood.all) {
            int x = BlockPos.getX(w), y = BlockPos.getY(w), z = BlockPos.getZ(w);
            for (Direction d : Direction.values()) {
                long n = BlockPos.asLong(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                if (leaves.contains(n) && dist.putIfAbsent(n, 1) == null) queue.add(n);
            }
        }
        while (!queue.isEmpty()) {
            long p = queue.poll();
            int d0 = dist.get(p);
            if (d0 >= 6) continue;
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            for (Direction d : Direction.values()) {
                long n = BlockPos.asLong(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                if (leaves.contains(n) && dist.putIfAbsent(n, d0 + 1) == null) queue.add(n);
            }
        }
        BlockStateProvider[] byDistance = leafStates(config);
        for (var e : dist.entrySet()) {
            long p = e.getKey();
            shape.set(BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p), byDistance[e.getValue()], Shape.Mode.BUILD);
        }
        // ---- glow berry vines under the clouds (they may hang from these leaves: #quicreate:cave_vine_anchors) ----
        if (config.glowBerries() > 0) {
            BlockStateProvider body = BlockStateProvider.simple(Blocks.CAVE_VINES_PLANT.defaultBlockState());
            BlockStateProvider bodyBerries = BlockStateProvider.simple(Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(CaveVines.BERRIES, true));
            BlockStateProvider head = BlockStateProvider.simple(Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVinesBlock.AGE, 25));
            BlockStateProvider headBerries = BlockStateProvider.simple(Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVinesBlock.AGE, 25).setValue(CaveVines.BERRIES, true));
            for (long p : dist.keySet()) {
                int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
                long below = BlockPos.asLong(x, y - 1, z);
                if (dist.containsKey(below) || wood.all.contains(below)) continue;   // only from a cloud's underside
                if (unit(x * 7 + 3, y, z * 5 + 1) >= config.glowBerries()) continue;
                int len = 1 + (int) (unit(x, y * 3 + 7, z) * 4);
                for (int k = 1; k <= len; k++) {
                    long at = BlockPos.asLong(x, y - k, z);
                    if (dist.containsKey(at) || wood.all.contains(at)) break;
                    boolean berries = unit(x + 11, y - k, z - 5) < 0.6;
                    BlockStateProvider s = k == len ? (berries ? headBerries : head) : (berries ? bodyBerries : body);
                    shape.set(x, y - k, z, s, Shape.Mode.BUILD);
                }
            }
        }
    }

    /** The leaves block at each distance 1-6, so the leaves come out of the ground already counted (they still decay when the wood goes). */
    private static BlockStateProvider[] leafStates(GiantTreeConfiguration config) {
        BlockState leaf = config.leaves().getState(RandomSource.create(0), BlockPos.ZERO);
        BlockStateProvider[] out = new BlockStateProvider[7];
        for (int d = 1; d <= 6; d++) {
            out[d] = BlockStateProvider.simple(leaf.hasProperty(LeavesBlock.DISTANCE) ? leaf.setValue(LeavesBlock.DISTANCE, d) : leaf);
        }
        return out;
    }

    /** Wood blocks: written to the shape (which keeps only its own chunk's part) and remembered whole. */
    private static final class Wood {
        final Shape shape;
        final BlockStateProvider block;
        final java.util.Set<Long> all = new java.util.HashSet<>();

        Wood(Shape shape, BlockStateProvider block) {
            this.shape = shape;
            this.block = block;
        }

        void put(int x, int y, int z, Shape.Mode mode) {
            all.add(BlockPos.asLong(x, y, z));
            shape.set(x, y, z, block, mode);
        }
    }

    /** Trunk middle at height y (the lean grows with the square of the height). */
    private static double[] centre(double y, int height, double leanX, double leanZ) {
        double t = Mth.clamp(y / height, 0, 1);
        return new double[]{leanX * t * t, leanZ * t * t};
    }

    private static double trunkRadius(double radius, double y, int height) {
        double t = Mth.clamp(y / height, 0, 1);
        double flare = y < 12 ? Math.pow(1 - Math.max(0, y) / 12.0, 2) * 0.7 : 0;
        return radius * (1 + flare) * (1 - 0.35 * t);
    }

    private static void trunkDisk(Wood wood, double cx, int y, double cz, double r, Shape.Mode mode) {
        int reach = (int) Math.ceil(r) + 1;
        int bx = (int) Math.floor(cx), bz = (int) Math.floor(cz);
        for (int x = bx - reach; x <= bx + reach; x++) {
            for (int z = bz - reach; z <= bz + reach; z++) {
                double ex = x + 0.5 - cx, ez = z + 0.5 - cz;
                double d = Math.sqrt(ex * ex + ez * ez);
                // bark ridges, from the angle and height alone
                double ridge = 0.6 * Math.sin(Math.atan2(ez, ex) * 9 + y * 0.15);
                if (d <= r + ridge) wood.put(x, y, z, mode);
            }
        }
    }

    /** A root ball: forced into the ground below the surface, built over it. */
    private static void ball(Wood wood, double cx, double cy, double cz, double r, Ground ground) {
        int reach = (int) Math.ceil(r);
        for (int x = (int) Math.floor(cx - reach); x <= (int) Math.ceil(cx + reach); x++) {
            for (int z = (int) Math.floor(cz - reach); z <= (int) Math.ceil(cz + reach); z++) {
                int g = ground.at(x, z);
                for (int y = (int) Math.floor(cy - r); y <= (int) Math.ceil(cy + r); y++) {
                    double ex = (x + 0.5 - cx) / r, ey = (y + 0.5 - cy) / r, ez = (z + 0.5 - cz) / r;
                    if (ex * ex + ey * ey + ez * ez > 1) continue;
                    wood.put(x, y, z, y <= g ? Shape.Mode.FORCE : Shape.Mode.BUILD);
                }
            }
        }
    }

    /** A branch or twig from one point to another, tapering from r0 to r1 (a twig is a one-block line). */
    private static void line(Wood wood, double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, boolean sag) {
        double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double s = 0; s <= len; s += 0.5) {
            double f = s / Math.max(1e-6, len);
            double cx = x0 + dx * f, cy = y0 + dy * f + (sag ? Math.sin(f * Math.PI) * len * 0.06 : 0), cz = z0 + dz * f;
            double r = Mth.lerp(f, r0, r1);
            if (r <= 0.6) {
                wood.put(Mth.floor(cx), Mth.floor(cy), Mth.floor(cz), Shape.Mode.FORCE);
                continue;
            }
            int reach = (int) Math.ceil(r);
            for (int x = Mth.floor(cx - reach); x <= Mth.floor(cx + reach); x++) {
                for (int z = Mth.floor(cz - reach); z <= Mth.floor(cz + reach); z++) {
                    for (int y = Mth.floor(cy - reach); y <= Mth.floor(cy + reach); y++) {
                        double ex = x + 0.5 - cx, ey = y + 0.5 - cy, ez = z + 0.5 - cz;
                        if (ex * ex + ey * ey + ez * ez <= r * r) wood.put(x, y, z, Shape.Mode.FORCE);
                    }
                }
            }
        }
    }

    /** A lumpy cloud of leaf spots: flattened, with ragged edges and a few holes, never on wood. */
    private static void cloud(java.util.Set<Long> leaves, java.util.Set<Long> wood, double cx, double cy, double cz, double r) {
        double ry = r * 0.55;
        int reach = (int) Math.ceil(r * 1.15);
        for (int x = (int) Math.floor(cx) - reach; x <= (int) Math.floor(cx) + reach; x++) {
            for (int z = (int) Math.floor(cz) - reach; z <= (int) Math.floor(cz) + reach; z++) {
                for (int y = (int) Math.floor(cy - ry * 1.2); y <= (int) Math.ceil(cy + ry * 1.2); y++) {
                    double ex = (x + 0.5 - cx) / r, ey = (y + 0.5 - cy) / ry, ez = (z + 0.5 - cz) / r;
                    double d = ex * ex + ey * ey + ez * ez;
                    double lump = 0.22 * (unit(x >> 2, y >> 2, z >> 2) - 0.5) + 0.12 * (unit(x, y, z) - 0.5);
                    if (d > 1 + lump) continue;
                    if (d > 0.55 && unit(x * 3 + 1, y, z) < 0.08) continue;   // a few holes near the edge
                    long p = BlockPos.asLong(x, y, z);
                    if (!wood.contains(p)) leaves.add(p);
                }
            }
        }
    }

    private static double unit(int x, int y, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }
}
