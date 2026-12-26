package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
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

    /** What the way down to it is floored with, now and then; null for none. */
    @Nullable
    protected BlockState litter() {
        return null;
    }

    /** Builds it round this point now, and puts the boss in it. Whatever was left of an older one goes. */
    public int build(ServerLevel level, BlockPos centre) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(centre).inflate(out + 30))) {
            if (e.getType().is(THINGS)) e.discard();
        }
        int set = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = deep; y <= top; y++) for (int x = -out; x <= out; x++) for (int z = -out; z <= out; z++) {
            BlockState s = at(x, y, z);
            if (s != null && level.setBlock(p.setWithOffset(centre, x, y, z), s, Block.UPDATE_CLIENTS)) set++;
        }
        lay(level, centre);
        return set;
    }

    /** For places that lie in the sea, put somewhere by command: a bowl of stone to keep the sea in, up to this height. */
    protected final void basin(ServerLevel level, BlockPos centre, int sea) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -out - 1; x <= out + 1; x++) for (int z = -out - 1; z <= out + 1; z++) {
            double r = Math.sqrt(x * x + z * z);
            if (r > out + 1) continue;
            for (int y = deep - 1; y <= sea; y++) if ((y == deep - 1 || r > out - 0.5) && level.getBlockState(p.setWithOffset(centre, x, y, z)).isAir()) level.setBlock(p, Blocks.SANDSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The part of it that lies in this box; the boss with the part that holds the middle. */
    void place(WorldGenLevel level, BlockPos centre, int tunnel, BoundingBox box) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = Math.max(centre.getY() + deep, box.minY()); y <= Math.min(centre.getY() + top, box.maxY()); y++)
            for (int x = Math.max(centre.getX() - out, box.minX()); x <= Math.min(centre.getX() + out, box.maxX()); x++)
                for (int z = Math.max(centre.getZ() - out, box.minZ()); z <= Math.min(centre.getZ() + out, box.maxZ()); z++) {
                    BlockState s = at(x - centre.getX(), y - centre.getY(), z - centre.getZ());
                    if (s != null) level.setBlock(p.set(x, y, z), s, Block.UPDATE_CLIENTS);
                }
        if (tunnel > 0) tunnel(level, centre, tunnel, box);
        if (box.isInside(centre)) lay(level, centre);
    }

    /** A crooked way down from the open air to the south side: one up for every two along. */
    private void tunnel(WorldGenLevel level, BlockPos centre, int rise, BoundingBox box) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState litter = litter();
        for (int along = -2; along <= rise * 2 + 8; along++) {
            int z = centre.getZ() + out + along, floor = centre.getY() + Math.max(0, along) / 2;
            if (z < box.minZ() || z > box.maxZ()) continue;
            double mid = Math.min(1, Math.max(0, along) / 14.0) * Math.sin(along * 0.17) * 4;
            for (int x = -9; x <= 9; x++) for (int y = -1; y <= 5; y++) {
                p.set(centre.getX() + x, floor + y, z);
                if (!box.isInside(p)) continue;
                int roll = roll(x, floor + y, z);
                double dx = x - mid, dy = y - 1.6;
                if (y >= 0 && dx * dx * 0.8 + dy * dy < 6.6 + (roll - 50) * 0.02) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                else if (y == -1 && Math.abs(dx) < 3 && litter != null && roll < 30 && !level.getBlockState(p).isAir()) level.setBlock(p, litter, Block.UPDATE_CLIENTS);
            }
        }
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
