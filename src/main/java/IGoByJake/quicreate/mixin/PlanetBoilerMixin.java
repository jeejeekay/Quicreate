package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.planet.HotWorlds;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On Venus and Mercury every boiler is as hot as one can get, with nothing burning under it. Its size and its water still count. */
@Mixin(value = BoilerData.class, remap = false)
public abstract class PlanetBoilerMixin {
    @Inject(method = "updateTemperature", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void quicreate$planet(FluidTankBlockEntity tank, CallbackInfoReturnable<Boolean> cir) {
        if (!HotWorlds.heatsBoilers(tank.getLevel())) return;
        BoilerData boiler = (BoilerData) (Object) this;
        boiler.activeHeat = 18;
        boiler.passiveHeat = false;
        cir.setReturnValue(true);
    }
}
