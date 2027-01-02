package IGoByJake.quicreate.heat;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

/** A cube like the Void Battery. It faces away from whoever places it, where the heat pipe's socket is: frequency and owner slots towards whoever places it, at the other end; heat pipes dock on any side but that one. Its band glows with the heat. */
public class VoidHeatPumpBlock extends HorizontalDirectionalBlock implements IBE<VoidHeatPumpBlockEntity>, IWrenchable {
    /** Only what is seen: cold, warm, hot, full. */
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", 0, 3);

    public VoidHeatPumpBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HEAT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HEAT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player) withBlockEntityDo(level, pos, be -> be.placedBy(player));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        IBE.onRemove(state, level, pos, next);
    }

    @Override
    public Class<VoidHeatPumpBlockEntity> getBlockEntityClass() {
        return VoidHeatPumpBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VoidHeatPumpBlockEntity> getBlockEntityType() {
        return HeatContent.PUMP_BE.get();
    }
}
