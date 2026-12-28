package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.planet.HotWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Water on Venus and Mercury boils away the first time it moves, whoever put it there: a bucket, a pipe, a hose. Water in tanks, pipes
 * and machines is no block and stays. Targets the production (SRG) name of tick.
 */
@Mixin(FlowingFluid.class)
public abstract class WaterBoilsMixin {
    @Inject(method = "m_6292_(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$boils(Level level, BlockPos at, FluidState fluid, CallbackInfo ci) {
        if (!HotWorlds.boils(level, at, fluid)) return;
        HotWorlds.boil(level, at);
        ci.cancel();
    }
}
