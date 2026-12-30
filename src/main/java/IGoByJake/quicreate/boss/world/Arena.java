package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * The place a boss lives in, written as a function: which block belongs at an offset from the middle of its floor.
 * The same function builds it for a command, for a test and for world generation, piece by piece.
 */
public abstract class Arena {
    /** Every boss, and whatever they throw, call and put down. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> THINGS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Bosses.id("boss_things"));
    public final String id;
    /** How far it reaches: round the middle, below the floor (a negative number) and above it. */
    public final int out, deep, top;

    protected Arena(String id, int out, int deep, int top) {
        this.id = id;
        this.out = out;
        this.deep = deep;
        this.top = top;
    }

    /** Null: leave what is there. */
    @Nullable
    public abstract BlockState at(int x, int y, int z);

    /** Puts its boss where it waits. */
    public abstract PhasedBoss lay(ServerLevelAccessor level, BlockPos centre);

    /** The rock it is set in, for what sticks out of it where there is a cave below it or beside it. Null: nothing does. */
    @Nullable
    protected BlockState bed(int x, int y, int z) {
        return null;
    }

    /** What the way to its gate is floored with, now and then; null for none. */
    @Nullable
    protected BlockState litter() {
        return null;
    }

    /** How far past its own edges it may put rock: beside it and on top, and below. */
    static final int LUMPS = 4, HANGS = 44;

    /** For the command and the tests: builds it here, wherever this is. */
    public int build(ServerLevel level, BlockPos centre) {
        return rises(level, centre);
    }

    /** Builds it round this point now, and puts the boss in it. Whatever was left of an older one goes. */
    public final int rises(ServerLevel level, BlockPos centre) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(centre).inflate(out + 30))) {
            if (e.getType().is(THINGS)) e.discard();
        }
        int set = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = deep; y <= top; y++) for (int x = -out; x <= out; x++) for (int z = -out; z <= out; z++) {
            BlockState s = at(x, y, z);
            if (s != null && level.setBlock(p.setWithOffset(centre, x, y, z), firm(level, p, s), Block.UPDATE_CLIENTS)) set++;
        }
        settle(level, centre, reach(centre));
        lay(level, centre);
        return set;
    }

    /**
     * A floor that something has gone through while the land was made, a sinkhole say, or the boss would fall down it. Only a hole as big as
     * that, and only the floor: what people have dug stays, and so does another way in through the roof. How many blocks it took.
     */
    public final int mends(ServerLevel level, BlockPos centre) {
        java.util.List<BlockPos> gone = new java.util.ArrayList<>();
        for (int y = deep; y < 0; y++) for (int x = -out; x <= out; x++) for (int z = -out; z <= out; z++) {
            BlockPos p = centre.offset(x, y, z);
            BlockState be = at(x, y, z), is = level.getBlockState(p);
            if (be != null && be.canOcclude() && (is.isAir() || !is.getFluidState().isEmpty())) gone.add(p);
        }
        if (gone.size() < 60) return 0;
        for (BlockPos p : gone) level.setBlock(p, firm(level, p, at(p.getX() - centre.getX(), p.getY() - centre.getY(), p.getZ() - centre.getZ())), Block.UPDATE_CLIENTS);
        return gone.size();
    }

    /** For places that lie in the sea, put somewhere by command: a bowl of stone to keep the sea in, up to this height. */
    protected final void basin(ServerLevel level, BlockPos centre, int sea) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -out - 1; x <= out + 1; x++) for (int z = -out - 1; z <= out + 1; z++) {
            double r = Math.sqrt(x * x + z * z);
            if (r > out + 1) continue;
            for (int y = deep - 1; y <= sea; y++) if ((y == deep - 1 || r > out - 0.5) && level.getBlockState(p.setWithOffset(centre, x, y, z)).isAir()) level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The part of it that lies in this box; the boss with the part that holds the middle. */
    void place(WorldGenLevel level, BlockPos centre, BoundingBox box) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Math.max(centre.getY() + deep, box.minY()); y <= Math.min(centre.getY() + top, box.maxY()); y++)
            for (int x = Math.max(centre.getX() - out, box.minX()); x <= Math.min(centre.getX() + out, box.maxX()); x++)
                for (int z = Math.max(centre.getZ() - out, box.minZ()); z <= Math.min(centre.getZ() + out, box.maxZ()); z++) {
                    BlockState s = at(x - centre.getX(), y - centre.getY(), z - centre.getZ());
                    if (s != null) level.setBlock(p.set(x, y, z), firm(level, p, s), Block.UPDATE_CLIENTS);
                }
        settle(level, centre, box);
        if (box.isInside(centre)) lay(level, centre);
    }

    /** Everything it may touch. */
    BoundingBox reach(BlockPos centre) {
        int more = bed(0, deep, 0) == null ? 0 : LUMPS;
        return new BoundingBox(centre.getX() - out - more, centre.getY() + deep - (more == 0 ? 0 : HANGS), centre.getZ() - out - more, centre.getX() + out + more, centre.getY() + top + more, centre.getZ() + out + more);
    }

    // ------------------------------------------------------------------ how it sits in a cave

    /** Four legs of rock that go on down: how far out and which way, and how thick at the top. */
    private static final double[][] LEGS = {{0.62, 0.7, 3.4}, {0.5, 2.5, 2.6}, {0.72, 3.9, 3.0}, {0.35, 5.4, 2.2}};

    /**
     * Where part of it hangs in a cave, it is not a box: its floor bulges and hangs down in teeth, a few legs of rock go on to the
     * ground, and there are lumps on its walls and its roof. Only ever put where there is air, and never before the gate.
     */
    private void settle(LevelAccessor level, BlockPos centre, BoundingBox box) {
        if (bed(0, deep, 0) == null) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int wide = out + LUMPS;
        for (int x = Math.max(-wide, box.minX() - centre.getX()); x <= Math.min(wide, box.maxX() - centre.getX()); x++)
            for (int z = Math.max(-wide, box.minZ() - centre.getZ()); z <= Math.min(wide, box.maxZ() - centre.getZ()); z++) {
                double r = Math.sqrt(x * x + z * z), low = deep - hangs(x, z, r);
                for (int y = Math.max(Math.max(deep - HANGS, level.getMinBuildHeight() + 1 - centre.getY()), box.minY() - centre.getY()); y <= Math.min(Math.min(top + LUMPS, level.getMaxBuildHeight() - 1 - centre.getY()), box.maxY() - centre.getY()); y++) {
                    if (!level.getBlockState(p.set(centre.getX() + x, centre.getY() + y, centre.getZ() + z)).isAir() || y >= deep && at(x, y, z) != null) continue;
                    if (z > 0 && Math.abs(x) <= 5 && y >= -1 && y <= 7) continue;
                    if (y < deep ? y >= low || leg(x, y, z) : swells(x, y, z, r)) level.setBlock(p, firm(level, p, bed(x, y, z)), Block.UPDATE_CLIENTS);
                }
            }
    }

    /** How far down it hangs here. */
    protected final double hangs(int x, int z, double r) {
        double in = 1 - Math.pow(r / (out + 1.5), 2);
        if (in <= 0) return -99;
        double by = 1.5 + 6.5 * Math.pow(in, 0.6) * (0.75 + 0.4 * wave(x, 0, z, 9)) + 1.7 * wave(x, 5, z, 3.4), tooth = 0;
        int cx = Math.floorDiv(x, 7), cz = Math.floorDiv(z, 7);
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {                // one tooth in every other square of seven
            int n = roll(cx + i, 11, cz + k);
            if (n >= 55) continue;
            double tx = (cx + i) * 7 + 1 + roll(cx + i, 12, cz + k) / 20.0, tz = (cz + k) * 7 + 1 + roll(cx + i, 13, cz + k) / 20.0;
            tooth = Math.max(tooth, (5 + n / 6.0) * (0.35 + 0.65 * in) * (1 - Math.hypot(x - tx, z - tz) / (2.1 + n / 45.0)));
        }
        return by + tooth;
    }

    private boolean leg(int x, int y, int z) {
        double down = deep - y;
        for (double[] l : LEGS) {
            double bend = 1.6 * wave(l[1] * 9, y, 3, 9), mx = Math.cos(l[1]) * l[0] * out + bend, mz = Math.sin(l[1]) * l[0] * out - bend;
            double thick = l[2] * (0.55 + 0.45 * Math.exp(-down / 7)) * (1 - 0.35 * down / HANGS) + 0.5 * wave(x, y, z, 3);
            if (Math.hypot(x - mx, z - mz) < thick) return true;
        }
        return false;
    }

    /** Is this just outside its walls or on its roof, where they are thicker? */
    private boolean swells(int x, int y, int z, double r) {
        double thick = 1.3 + 2.4 * wave(x, y * 1.3, z, 4.5);
        for (int k = 1; k <= Math.min(LUMPS - 1, thick); k++) {
            double in = r < 1 ? 1 : (r - k) / r;
            if (rock(at((int) Math.round(x * in), y, (int) Math.round(z * in))) || rock(at(x, y - k, z))) return true;
        }
        return false;
    }

    private static boolean rock(@Nullable BlockState s) {
        return s != null && s.canOcclude();
    }

    /**
     * A crooked way on foot from one place to another, two and a half blocks to each side and five high: the part that lies in this
     * box. It goes down or up as evenly as it can; its ends are where it is told.
     */
    void digs(WorldGenLevel level, BlockPos from, BlockPos to, BoundingBox box, java.util.function.Predicate<BlockPos> may) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState litter = litter();
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), flat = Math.max(1, Math.hypot(dx, dz)), sx = -dz / flat, sz = dx / flat;
        int steps = (int) Math.ceil(flat * 2);
        for (int i = -4; i <= steps + 4; i++) {
            double t = Math.min(1, Math.max(0, i / (double) steps)), over = (i - t * steps) / 2, bow = Math.sin(t * Math.PI) * Math.sin(t * flat * 0.16) * 3;
            double mx = from.getX() + dx * t + dx / flat * over + sx * bow, mz = from.getZ() + dz * t + dz / flat * over + sz * bow;
            int floor = (int) Math.round(from.getY() + (to.getY() - from.getY()) * t);
            for (int x = Mth.floor(mx) - 3; x <= Mth.floor(mx) + 3; x++) for (int z = Mth.floor(mz) - 3; z <= Mth.floor(mz) + 3; z++) for (int y = floor - 1; y <= floor + 4; y++) {
                if (!box.isInside(p.set(x, y, z))) continue;
                double d = Math.hypot(x - mx, z - mz), up = y - floor - 1.4;
                int n = roll(x, y, z);
                if (y >= floor ? d * d * 0.85 + up * up >= 6.4 + (n - 50) * 0.02 : d >= 2.4 || litter == null || n >= 30) continue;
                BlockState s = level.getBlockState(p);
                if (s.isAir() || s.is(Blocks.BEDROCK) || !may.test(p)) continue;
                level.setBlock(p, y >= floor ? air() : firm(level, p, litter), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * A cavern before its gate, as rough as any other: about fifty wide, forty deep and sixteen high, with a pillar or two. Caves it cuts
     * into stay open, above, beside and below; what would run into it out of the rock is walled up.
     */
    void hollows(WorldGenLevel level, BlockPos gate, BlockPos middle, BoundingBox box, java.util.function.Predicate<BlockPos> may) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int floor = middle.getY();
        for (int x = Math.max(box.minX(), middle.getX() - 32); x <= Math.min(box.maxX(), middle.getX() + 32); x++)
            for (int z = Math.max(box.minZ(), gate.getZ() + 1); z <= Math.min(box.maxZ(), middle.getZ() + 28); z++) {
                double dx = (x - middle.getX()) / 25.0, dz = (z - middle.getZ()) / 21.0, round = dx * dx + dz * dz, by = Math.hypot(x - gate.getX(), z - gate.getZ());
                double ground = by < 11 ? 0 : 1.3 * wave(x, 3, z, 9) + Math.max(0, round - 0.55) * 4, post = wave(x + 40, 0, z, 6.5);
                boolean pillar = by > 15 && post > 0.72;
                for (int y = Math.max(box.minY(), floor - 3); y <= Math.min(box.maxY(), floor + 21); y++) {
                    double up = (y - floor) / 16.0, in = round + up * Math.abs(up) + 0.22 * wave(x, y, z, 7) + 0.1 * wave(x, y, z, 2.7);
                    if (in > 1.25 || !may.test(p.set(x, y, z))) continue;
                    BlockState s = level.getBlockState(p);
                    if (s.is(Blocks.BEDROCK)) continue;
                    boolean open = in < 1 && y >= floor + ground && !pillar;
                    if (open) {
                        if (!s.isAir()) level.setBlock(p, air(), Block.UPDATE_CLIENTS);
                    } else if (!s.getFluidState().isEmpty()) {
                        BlockState bed = bed(x - gate.getX(), y - floor, z - gate.getZ());
                        if (bed != null) level.setBlock(p, firm(level, p, bed), Block.UPDATE_CLIENTS);
                    }
                }
            }
    }

    /**
     * Straight from its gate out into a cavern: wider and higher the farther out, with the light of the hall in it, so that one sees it from
     * the other side. What stands before it goes, and there is a sill under it where the floor of the cavern falls away.
     */
    void gapes(WorldGenLevel level, BlockPos gate, BlockPos end, BoundingBox box, java.util.function.Predicate<BlockPos> may) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState litter = litter();
        int floor = gate.getY(), far = end.getZ() - gate.getZ();
        for (int k = -2; k <= far + 8; k++) {
            double t = Mth.clamp(k / (double) far, 0, 1.6), wide = 3.2 + 4.6 * t, high = 5.4 + 4 * t;
            for (int y = floor - 3; y <= floor + 12; y++) for (int i = -10; i <= 10; i++) {
                if (!box.isInside(p.set(gate.getX() + i, y, gate.getZ() + k)) || !may.test(p)) continue;
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.BEDROCK)) continue;
                double lump = 0.7 * wave(p.getX(), y, p.getZ(), 4), at = Math.abs(i) + lump, up = y - floor;
                if (up < 0) {
                    if (k > far + 1 || at > wide + 1 + up) continue;
                    BlockState bed = up == -1 && litter != null && roll(p.getX(), y, p.getZ()) < 25 ? litter : s.isAir() || !s.getFluidState().isEmpty() ? bed(i, y, k) : null;
                    if (bed != null) level.setBlock(p, firm(level, p, bed), Block.UPDATE_CLIENTS);
                } else if (at * at / (wide * wide) + up * up / (high * high) < 1) {
                    boolean lamp = k <= far + 2 && Math.floorMod(k, 4) == 2 && Math.floorMod(i, 4) == 0 && up % 4 == 2;
                    if (lamp) level.setBlock(p, lit(0, 1, 0, 2, 15), Block.UPDATE_CLIENTS);
                    else if (!s.isAir()) level.setBlock(p, air(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /**
     * For what is about to be put here: sand and gravel need something under them to lie on, or the first tick of the chunk lets them go,
     * and under an island there is nothing for a long way. So a block of stone goes under them (of the same mod, for another mod's sand);
     * they stay what they are. Everything has to be put down from below upward.
     */
    public static BlockState firm(LevelAccessor level, BlockPos p, BlockState s) {
        if (!(s.getBlock() instanceof net.minecraft.world.level.block.Fallable)) return s;
        BlockPos under = p.below();
        if (under.getY() < level.getMinBuildHeight() || !net.minecraft.world.level.block.FallingBlock.isFree(level.getBlockState(under))) return s;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
        level.setBlock(under, id != null && !id.getNamespace().equals("minecraft") && id.getPath().endsWith("_sand") ? other(id.toString().replaceAll("_sand$", "_stone"), Blocks.STONE) : Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        return s;
    }

    /** What comes out of its gate and spreads through the cave outside like roots, so that one finds it; null = nothing. */
    @Nullable
    protected BlockState roots() {
        return null;
    }

    /** Is this inside of its walls? */
    boolean within(BlockPos centre, BlockPos p) {
        return Math.hypot(p.getX() - centre.getX(), p.getZ() - centre.getZ()) < out && p.getY() >= centre.getY() + deep && p.getY() <= centre.getY() + top;
    }

    // ------------------------------------------------------------------ helpers for the plans

    /** 0 to 99, always the same for the same place. */
    public static int roll(int x, int y, int z) {
        int h = x * 73428767 ^ y * 912931 ^ z * 42317861;
        h = (h ^ h >>> 13) * 1274126177;
        return Math.floorMod(h >>> 16, 100);
    }

    /** Slow bumps, about -1 to 1. */
    public static double wave(double x, double y, double z, double size) {
        double a = x / size, b = y / size, c = z / size;
        return (Math.sin(a * 2.1 + b * 1.3 + 0.7) + Math.sin(c * 2.3 - a * 0.9 + 1.9) + Math.sin((a + c) * 1.4 - b * 1.7 + 4.1)) / 3;
    }

    /** Another mod's block, or this one where that mod is missing. */
    public static BlockState other(String id, Block or) {
        ResourceLocation key = new ResourceLocation(id);
        Block b = ForgeRegistries.BLOCKS.containsKey(key) ? ForgeRegistries.BLOCKS.getValue(key) : null;
        return (b == null ? or : b).defaultBlockState();
    }

    /** Open space, with light from nowhere every few blocks so nobody has to fight in the dark. */
    public static BlockState lit(int x, int y, int z, int every, int level) {
        return Math.floorMod(x, every) == 0 && Math.floorMod(z, every) == 0 && Math.floorMod(y, every) == every / 2 ? Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, level) : air();
    }

    public static BlockState air() {
        return Blocks.AIR.defaultBlockState();
    }
}
