package IGoByJake.quicreate.item;

import IGoByJake.quicreate.ModRegistry;
import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Leaf Weaver Spider's sweep. Starting at the clicked leaves it finds up to 64 connected leaf blocks (touching
 * on a face, edge or corner, so gappy canopies count), nearest first, then turns them to cobweb one ring every two
 * ticks: a quick wave out from where the spider was let go (a 64-block tree takes about a second). The webs are
 * Woven Webs, which keep each leaf's distance-to-log and decay like leaves once the tree is cut. Nothing runs
 * while no sweep is going.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class LeafWeaving {
    /** Most leaf blocks one spider weaves. */
    public static final int MAX_BLOCKS = 64;
    /** Ticks per ring of the wave. */
    private static final int TICKS_PER_RING = 2;

    private record Sweep(ResourceKey<Level> dimension, List<List<BlockPos>> rings, int[] tick) {}

    private static final List<Sweep> SWEEPS = new ArrayList<>();

    private LeafWeaving() {
    }

    /** Finds the leaves to weave and starts the wave; false if there's nothing to weave. */
    public static boolean start(ServerLevel level, BlockPos origin) {
        List<List<BlockPos>> rings = new ArrayList<>();
        Map<BlockPos, Integer> seen = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.put(origin, 0);
        queue.add(origin);
        int count = 0;
        while (!queue.isEmpty() && count < MAX_BLOCKS) {
            BlockPos p = queue.poll();
            int ring = seen.get(p);
            if (!weavable(level.getBlockState(p))) continue;
            while (rings.size() <= ring) rings.add(new ArrayList<>());
            rings.get(ring).add(p);
            count++;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = p.offset(dx, dy, dz);
                        if (!seen.containsKey(n) && level.isLoaded(n) && weavable(level.getBlockState(n))) {
                            seen.put(n, ring + 1);
                            queue.add(n);
                        }
                    }
                }
            }
        }
        if (count == 0) return false;
        SWEEPS.add(new Sweep(level.dimension(), rings, new int[]{0}));
        return true;
    }

    /** Leaves that aren't holding water (a cobweb would drain it). */
    private static boolean weavable(BlockState state) {
        return state.is(BlockTags.LEAVES)
                && !(state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (SWEEPS.isEmpty() || event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Iterator<Sweep> it = SWEEPS.iterator();
        while (it.hasNext()) {
            Sweep s = it.next();
            if (!s.dimension().equals(level.dimension())) continue;
            int t = s.tick()[0]++;
            if (t % TICKS_PER_RING != 0) continue;
            int ring = t / TICKS_PER_RING;
            if (ring >= s.rings().size()) {
                it.remove();
                continue;
            }
            List<BlockPos> blocks = s.rings().get(ring);
            for (BlockPos p : blocks) {
                BlockState leaves = level.getBlockState(p);
                if (!level.isLoaded(p) || !weavable(leaves)) continue;
                // keep the leaves' distance-to-log (and player-placed persistence) so the web decays like they would
                BlockState web = ModRegistry.WOVEN_WEB.get().defaultBlockState();
                if (leaves.hasProperty(LeavesBlock.DISTANCE)) web = web.setValue(LeavesBlock.DISTANCE, leaves.getValue(LeavesBlock.DISTANCE));
                if (leaves.hasProperty(LeavesBlock.PERSISTENT)) web = web.setValue(LeavesBlock.PERSISTENT, leaves.getValue(LeavesBlock.PERSISTENT));
                level.setBlock(p, web, Block.UPDATE_ALL);
                level.scheduleTick(p, web.getBlock(), 1);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()),
                        p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
            }
            if (!blocks.isEmpty()) {
                BlockPos p = blocks.get(0);
                level.playSound(null, p, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F + level.random.nextFloat() * 0.3F);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SWEEPS.clear();
    }
}
