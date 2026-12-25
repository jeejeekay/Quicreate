package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Phase block: solid for two beats out of four, then a ghost you fall through, kept in step by the world clock so
 * every phase block anywhere agrees. {@code phase} (0-3) is the beat it comes in on; a row of 0,1,2,3 makes a
 * stepping path that walks along. One beat is {@link #BEAT} ticks. In creative, use it with an empty hand to change
 * its phase.
 */
public class PhaseBlock extends BaseEntityBlock {

    public static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 3);
    public static final BooleanProperty SOLID = BooleanProperty.create("solid");
    /** Ticks in one beat (four beats to a cycle). */
    public static final int BEAT = 40;

    public PhaseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PHASE, 0).setValue(SOLID, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PHASE, SOLID);
    }

    /** Whether a block of this phase is solid at this game time. */
    public static boolean solidAt(int phase, long gameTime) {
        long beat = (gameTime / BEAT) & 3;
        return ((beat - phase + 4) & 3) < 2;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SOLID) ? Shapes.block() : Shapes.empty();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getAbilities().instabuild || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            int next = (state.getValue(PHASE) + 1) & 3;
            level.setBlock(pos, state.setValue(PHASE, next), 3);
            player.displayClientMessage(Component.translatable("block.quicreate.phase_block.phase", next), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhaseBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MoonContent.PHASE_BLOCK_BE.get(), PhaseBlockEntity::serverTick);
    }
}
