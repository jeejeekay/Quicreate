package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps a {@link PhaseBlock} in step with the clock (checks a few times a second; nothing saved). */
public class PhaseBlockEntity extends BlockEntity {

    public PhaseBlockEntity(BlockPos pos, BlockState state) {
        super(MoonContent.PHASE_BLOCK_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PhaseBlockEntity be) {
        long t = level.getGameTime();
        if ((t & 3) != 0) return;
        boolean solid = PhaseBlock.solidAt(state.getValue(PhaseBlock.PHASE), t);
        if (state.getValue(PhaseBlock.SOLID) != solid) {
            level.setBlock(pos, state.setValue(PhaseBlock.SOLID, solid), 3);
        }
    }
}
