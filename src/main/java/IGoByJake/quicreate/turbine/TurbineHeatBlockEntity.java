package IGoByJake.quicreate.turbine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.antarcticgardens.cna.content.heat.HeatBlockEntity;

/** The turbine's back: the plate the flame strikes. New Age's heat pipes, heaters and engines take the heat from there. */
public class TurbineHeatBlockEntity extends BlockEntity implements HeatBlockEntity {
    private float heat;

    public TurbineHeatBlockEntity(BlockPos pos, BlockState state) {
        super(TurbineContent.HEAT_BE.get(), pos, state);
    }

    @Override
    public float getHeat() {
        return heat;
    }

    @Override
    public void addHeat(float amount) {
        setHeat(heat + amount);
    }

    @Override
    public void setHeat(float amount) {
        if (amount == heat) return;
        heat = Math.max(0, amount);
        setChanged();
    }

    /** Only out of the back. New Age asks with the way from the pipe to us, so that is the way the turbine faces. */
    @Override
    public boolean canConnect(Direction side) {
        return side == getBlockState().getValue(TurbineBlock.HORIZONTAL_FACING);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("Heat", heat);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heat = tag.getFloat("Heat");
    }
}
