package IGoByJake.quicreate.mixin;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets Create's pumps draw oxygen, fuel and the like out of Ad Astra's machines. Asked "give me anything", a machine only ever
 * offered what is in its first tank, which is the water or oil that went in and that nobody may take out again: so a pump
 * was told there was nothing there. Now every tank is asked in turn, and no more is taken than was asked for.
 */
@Mixin(targets = "earth.terrarium.botarium.forge.fluid.ForgeFluidContainer", remap = false)
public abstract class MachineDrainMixin {

    @Inject(method = "drain(ILnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)Lnet/minecraftforge/fluids/FluidStack;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$anyTank(int most, IFluidHandler.FluidAction action, CallbackInfoReturnable<FluidStack> cir) {
        IFluidHandler tanks = (IFluidHandler) (Object) this;
        for (int i = 0; most > 0 && i < tanks.getTanks(); i++) {
            FluidStack in = tanks.getFluidInTank(i);
            if (in.isEmpty()) continue;
            FluidStack out = tanks.drain(new FluidStack(in, most), action);
            if (!out.isEmpty()) {
                cir.setReturnValue(out);
                return;
            }
        }
        cir.setReturnValue(FluidStack.EMPTY);
    }
}
