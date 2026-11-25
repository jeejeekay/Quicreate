package IGoByJake.quicreate.caves;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Echo Relay: a small panel, placed on any face like a Create redstone link, with the same two
 * frequency slots (any two items; empty counts too). Relays with the same pair share one power pool
 * in that dimension, at any distance.
 * <ul>
 *   <li>Right-click a slot with an item: set that half of the frequency (Create's own link handling).</li>
 *   <li>Right-click the panel with an empty hand: switch between sending and receiving.</li>
 *   <li>Sneak + right-click with an empty hand: make it private to you, or public again. Private relays
 *       only share with your other private relays on the same frequency.</li>
 * </ul>
 */
public class EchoRelayBlock extends DirectionalBlock implements IBE<EchoRelayBlockEntity>, IWrenchable {

    public static final BooleanProperty SENDING = BooleanProperty.create("sending");

    public EchoRelayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(SENDING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SENDING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return AllShapes.REDSTONE_BRIDGE.get(state.getValue(FACING));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof EchoRelayBlockEntity relay)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            boolean priv = relay.togglePrivate(player);
            player.displayClientMessage(Component.translatable(priv ? "message.quicreate.echo_relay.private" : "message.quicreate.echo_relay.public"), true);
        } else {
            boolean sending = !state.getValue(SENDING);
            level.setBlock(pos, state.setValue(SENDING, sending), 3);
            player.displayClientMessage(Component.translatable(sending ? "message.quicreate.echo_relay.sending" : "message.quicreate.echo_relay.receiving"), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public Class<EchoRelayBlockEntity> getBlockEntityClass() {
        return EchoRelayBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends EchoRelayBlockEntity> getBlockEntityType() {
        return CaveContent.ECHO_RELAY_BE.get();
    }
}
