package IGoByJake.quicreate.teleport;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Teleporter Node block. Faces like a Create Utilities Void Battery (its frequency and owner slots are on the face
 * towards you when placed). Right-click anywhere but the slots opens the destination menu; the slots themselves are
 * Create Utilities' own (hold an item on a frequency slot to set it, use the owner slot to make the node private or
 * public). A placed node starts private to whoever placed it.
 */
public class TeleporterNodeBlock extends HorizontalDirectionalBlock implements IBE<TeleporterNodeBlockEntity>, IWrenchable {

    public TeleporterNodeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(placer instanceof Player player)) return;
        withBlockEntityDo(level, pos, be -> be.placedBy(player));
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        TeleporterNodeBlockEntity be = getBlockEntity(level, pos);
        if (be == null || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        if (!be.canUse(player)) {
            player.displayClientMessage(Component.translatable("message.quicreate.teleporter.not_yours"), true);
            return InteractionResult.CONSUME;
        }
        TeleportNetwork.open(sp, be);
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) TeleportRegistry.get(level).remove(level, pos);
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<TeleporterNodeBlockEntity> getBlockEntityClass() {
        return TeleporterNodeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TeleporterNodeBlockEntity> getBlockEntityType() {
        return TeleportContent.NODE_BE.get();
    }
}
