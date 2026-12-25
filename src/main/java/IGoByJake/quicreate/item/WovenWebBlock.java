package IGoByJake.quicreate.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Woven Web: the cobweb a Leaf Weaver Spider leaves behind. It looks and behaves like a cobweb (slows you, breaks at
 * cobweb speed for whatever you hold; a sword gives string, shears or Silk Touch give a vanilla cobweb, anything else
 * nothing; loot table quicreate:blocks/woven_web) but it is a real leaves block, so it keeps the leaves'
 * distance-to-log, stays on a living tree and decays like leaves once the trunk is gone (dropping one string), and
 * mods that look for leaves treat it as one.
 *
 * <p>Fast graphics: Forge draws any LeavesBlock solid on Fast unless its model sets its own Fast render type, which
 * turned the web black. The model (models/block/woven_web.json) sets "render_type_fast": "minecraft:cutout".
 *
 * <p>It isn't in #minecraft:leaves, so spiders don't drop from it and it can't be re-woven. There's no item: picking
 * it gives a cobweb.
 */
public class WovenWebBlock extends LeavesBlock {

    public WovenWebBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, new Vec3(0.25D, 0.05F, 0.25D));
    }

    /** Breaks exactly like a vanilla cobweb (fast with a sword or shears, slow by hand). */
    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return Blocks.COBWEB.defaultBlockState().getDestroyProgress(player, level, pos);
    }

    /** Cut off from any log (distance 7): falls apart and leaves a string behind. */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PERSISTENT) && state.getValue(DISTANCE) == DECAY_DISTANCE) {
            popResource(level, pos, new ItemStack(Items.STRING));
            level.removeBlock(pos, false);
        }
    }

    /** No leaf drips. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.COBWEB);
    }
}
