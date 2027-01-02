package IGoByJake.quicreate.turbine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

/** The turbine's middle: a small tank that is filled from above. Only fuel goes in, and a pump gets none of it out again. */
public class TurbineFuelBlockEntity extends BlockEntity {
    /** Ad Astra's fuels, cryo fuel among them; and the better ones on their own. */
    public static final TagKey<Fluid> FUEL = TagKey.create(Registries.FLUID, new ResourceLocation("ad_astra", "fuel")), CRYO = TagKey.create(Registries.FLUID, new ResourceLocation("ad_astra", "efficient_fuel"));
    public static final int ROOM = 1000;

    final FluidTank tank = new FluidTank(ROOM, f -> f.getFluid().is(FUEL) || f.getFluid().is(CRYO)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final LazyOptional<IFluidHandler> in = LazyOptional.of(() -> new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public net.minecraftforge.fluids.FluidStack getFluidInTank(int i) {
            return tank.getFluidInTank(i);
        }

        @Override
        public int getTankCapacity(int i) {
            return ROOM;
        }

        @Override
        public boolean isFluidValid(int i, net.minecraftforge.fluids.FluidStack f) {
            return tank.isFluidValid(f);
        }

        @Override
        public int fill(net.minecraftforge.fluids.FluidStack f, FluidAction a) {
            return tank.fill(f, a);
        }

        @Override
        public net.minecraftforge.fluids.FluidStack drain(net.minecraftforge.fluids.FluidStack f, FluidAction a) {
            return net.minecraftforge.fluids.FluidStack.EMPTY;
        }

        @Override
        public net.minecraftforge.fluids.FluidStack drain(int n, FluidAction a) {
            return net.minecraftforge.fluids.FluidStack.EMPTY;
        }
    });

    public TurbineFuelBlockEntity(BlockPos pos, BlockState state) {
        super(TurbineContent.FUEL_BE.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return cap == ForgeCapabilities.FLUID_HANDLER && (side == null || side == Direction.UP) ? in.cast() : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        in.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Fuel", tank.writeToNBT(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tank.readFromNBT(tag.getCompound("Fuel"));
    }
}
