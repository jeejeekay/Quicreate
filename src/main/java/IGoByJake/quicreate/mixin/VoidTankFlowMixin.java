package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.planet.VoidFlow;
import me.duquee.createutilities.blocks.voidtypes.VoidLinkBehaviour;
import me.duquee.createutilities.blocks.voidtypes.tank.VoidTankTileEntity;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whatever is pumped into a Void Tank goes past a meter, so that it can go on once that place is no longer loaded (planet/VoidFlow). */
@Mixin(value = VoidTankTileEntity.class, remap = false)
public abstract class VoidTankFlowMixin {
    @Shadow(remap = false)
    VoidLinkBehaviour link;

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private <T> void quicreate$metered(Capability<T> what, Direction side, CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (what != ForgeCapabilities.FLUID_HANDLER) return;
        VoidTankTileEntity tank = (VoidTankTileEntity) (Object) this;
        if (tank.getLevel() instanceof net.minecraft.server.level.ServerLevel level) cir.setReturnValue(LazyOptional.of(() -> VoidFlow.metered(level, tank, link::getNetworkKey)).cast());
    }
}
