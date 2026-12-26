package IGoByJake.quicreate.boss.core;

import IGoByJake.quicreate.boss.world.Arena;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/** Every block a fight has changed, and what stood there before, so the room can be put back. */
public final class Mess {
    private final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

    /** Changes a block; the first state it ever had is the one that comes back. */
    public void set(Level level, BlockPos at, BlockState to) {
        before.putIfAbsent(at.immutable(), level.getBlockState(at));
        level.setBlockAndUpdate(at, to);
    }

    /** The same, and nothing next to it hears of it. */
    public void quiet(Level level, BlockPos at, BlockState to) {
        before.putIfAbsent(at.immutable(), level.getBlockState(at));
        level.setBlock(at, to, 2 | 16);
    }

    /** What stood there before any of it; null if it was never touched. */
    @javax.annotation.Nullable
    public BlockState was(BlockPos at) {
        return before.get(at);
    }

    /**
     * Everything back first, and only then does anything hear of it: or a flower that is there again before the ground under it pops off.
     * Sand with nothing under it comes back as stone.
     */
    public void restore(Level level) {
        before.keySet().removeIf(p -> !level.isLoaded(p));
        before.forEach((p, s) -> level.setBlock(p, s, 2 | 16));
        before.forEach((p, s) -> {
            BlockState firm = Arena.firm(level, p, s);
            if (firm != s) level.setBlock(p, firm, 2 | 16);
        });
        before.forEach((p, s) -> {
            BlockState now = level.getBlockState(p);
            level.updateNeighborsAt(p, now.getBlock());
            now.updateNeighbourShapes(level, p, 2);
        });
        before.clear();
    }

    public ListTag save() {
        ListTag all = new ListTag();
        before.forEach((p, s) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("P", p.asLong());
            t.put("S", NbtUtils.writeBlockState(s));
            all.add(t);
        });
        return all;
    }

    public void load(Level level, ListTag all) {
        before.clear();
        for (Tag t : all) before.put(BlockPos.of(((CompoundTag) t).getLong("P")), NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), ((CompoundTag) t).getCompound("S")));
    }
}
