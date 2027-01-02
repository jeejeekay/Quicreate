package IGoByJake.quicreate.turbine;

import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntityTicker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Three blocks in a row that are one machine. It faces where its shaft comes out; behind that lie the burners, with the fuel's way in on
 * top, and the flame with the heat pipe's plate. It is put down lengthwise, away from whoever places it. Breaking any of the three takes all.
 */
public class TurbineBlock extends HorizontalKineticBlock implements EntityBlock, IProxyHoveringInformation {
    public enum Part implements StringRepresentable {
        FRONT, MIDDLE, BACK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape ALONG_X = Block.box(0, 0, 0.25, 16, 16, 15.75), ALONG_Z = Block.box(0.25, 0, 0, 15.75, 16, 16);

    public TurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, Part.FRONT).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(PART, LIT));
    }

    /** Where another part of the same turbine is. */
    public static BlockPos part(BlockPos pos, BlockState state, Part which) {
        return pos.relative(state.getValue(HORIZONTAL_FACING).getOpposite(), which.ordinal() - state.getValue(PART).ordinal());
    }

    // ---------------------------------------------------------------- put down and taken away in one piece

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction away = context.getHorizontalDirection();
        Level level = context.getLevel();
        for (int i = 1; i < 3; i++) {
            BlockPos p = context.getClickedPos().relative(away, i);
            if (!level.isInWorldBounds(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced(BlockPlaceContext.at(context, p, away))) return null;
        }
        return defaultBlockState().setValue(HORIZONTAL_FACING, away.getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        for (Part p : new Part[]{Part.MIDDLE, Part.BACK}) level.setBlock(part(pos, state, p), state.setValue(PART, p), 3);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (state.is(next.getBlock()) || level.isClientSide) return;
        for (Part p : Part.values()) {
            BlockPos at = part(pos, state, p);
            BlockState there = level.getBlockState(at);
            if (!at.equals(pos) && there.is(this) && there.getValue(PART) == p && there.getValue(HORIZONTAL_FACING) == state.getValue(HORIZONTAL_FACING)) level.removeBlock(at, false);
        }
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;          // three blocks long: it does not turn in place. Sneaking with the wrench still picks it up
    }

    // ---------------------------------------------------------------- rotation

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return state.getValue(PART) == Part.FRONT && face == state.getValue(HORIZONTAL_FACING);
    }

    // ---------------------------------------------------------------- block entities

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (state.getValue(PART)) {
            case FRONT -> TurbineContent.TURBINE_BE.get().create(pos, state);
            case MIDDLE -> TurbineContent.FUEL_BE.get().create(pos, state);
            case BACK -> TurbineContent.HEAT_BE.get().create(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return state.getValue(PART) == Part.FRONT ? new SmartBlockEntityTicker<>() : null;
    }

    /** Goggles show the same whichever part is looked at. */
    @Override
    public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
        return part(pos, state, Part.FRONT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HORIZONTAL_FACING).getAxis() == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
}
