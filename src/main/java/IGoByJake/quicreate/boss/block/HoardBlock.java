package IGoByJake.quicreate.boss.block;

import IGoByJake.quicreate.boss.Bosses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A rat's heap of treasures. While an echo sounds in it, a dead rat can be called back out; a hand stills it. */
public class HoardBlock extends Block {
    public static final BooleanProperty ECHO = BooleanProperty.create("echo");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 13, 15);

    public HoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ECHO, false));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(ECHO)) return InteractionResult.PASS;
        snuff(state, level, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Hitting it does as well as touching it. */
    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (state.getValue(ECHO)) snuff(state, level, pos);
    }

    private static void snuff(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide) {
            for (int i = 0; i < 14; i++) level.addParticle(IGoByJake.quicreate.boss.entity.Mote.dart(0x29DFEB), pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, (level.random.nextDouble() - 0.5) * 0.5, level.random.nextDouble() * 0.5, (level.random.nextDouble() - 0.5) * 0.5);
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(ECHO, false));
        level.playSound(null, pos, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 3F, 0.8F);
        level.playSound(null, pos, SoundEvents.SCULK_CLICKING_STOP, SoundSource.BLOCKS, 2F, 0.6F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ECHO)) return;
        level.addParticle(ParticleTypes.SCULK_CHARGE_POP, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.95, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.03, 0);
        if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0.06, 0);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ECHO);
    }
}
