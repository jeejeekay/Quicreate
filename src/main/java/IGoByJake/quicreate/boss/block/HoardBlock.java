package IGoByJake.quicreate.boss.block;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.entity.Mote;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the Rat King sells for a stack of cheese: put it down, use it, and it throws out what is in it one after another, the best
 * last, and is gone. One roll of gameplay/rat_hoard for each throw, gameplay/rat_hoard_last for the last one. Broken before that
 * it can be taken along; once it has begun it cannot be broken.
 */
public class HoardBlock extends HorizontalDirectionalBlock {
    public static final int THROWS = 8;
    /** How many are still to come; 0 while it is shut. */
    public static final IntegerProperty LEFT = IntegerProperty.create("left", 0, THROWS);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);
    private static final ResourceLocation EACH = new ResourceLocation(Bosses.MODID, "gameplay/rat_hoard"), LAST = new ResourceLocation(Bosses.MODID, "gameplay/rat_hoard_last");

    public HoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, 0));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {       // also if it was carried off half empty
            if (state.getValue(LEFT) == 0) level.setBlockAndUpdate(pos, state.setValue(LEFT, THROWS));
            level.playSound(null, pos, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 3F, 0.8F);
            level.scheduleTick(pos, this, 10);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int left = state.getValue(LEFT);
        if (left == 0) return;
        Vec3 mouth = Vec3.atBottomCenterOf(pos).add(0, 0.8, 0);
        Direction front = state.getValue(FACING);
        LootParams with = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, mouth).create(LootContextParamSets.CHEST);
        for (ItemStack stack : level.getServer().getLootData().getLootTable(left == 1 ? LAST : EACH).getRandomItems(with)) {
            ItemEntity thrown = new ItemEntity(level, mouth.x, mouth.y, mouth.z, stack, front.getStepX() * 0.1 + random.triangle(0, 0.1), 0.32, front.getStepZ() * 0.1 + random.triangle(0, 0.1));
            thrown.setDefaultPickUpDelay();
            level.addFreshEntity(thrown);
        }
        level.sendParticles(Mote.dart(0x29DFEB), mouth.x, mouth.y, mouth.z, left == 1 ? 24 : 6, 0.2, 0.1, 0.2, 0.15);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1F, 1.7F - left * 0.12F);
        if (left == 1) {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2F, 1.2F);
            level.destroyBlock(pos, false);
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(LEFT, left - 1));
        level.scheduleTick(pos, this, left == 2 ? 12 : 4);
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(LEFT) > 0 ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    /** With its front to whoever puts it down. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT);
    }
}
