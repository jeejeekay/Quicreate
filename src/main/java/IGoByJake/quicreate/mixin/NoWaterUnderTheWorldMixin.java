package IGoByJake.quicreate.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The skyblock sea reaches down to the bottom of the world, with only the void below. There Embeddium makes a face of
 * water under every column, a third of all the sea's faces and one more chunk section to draw for every chunk, which can
 * only be seen by someone who has fallen out of the world. They are left out, with and without shaders. The surface keeps
 * its underside, which one sees from the water.
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.FluidRenderer", remap = false)
public abstract class NoWaterUnderTheWorldMixin {
    @Inject(method = "isFluidOccluded", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$nothingUnderTheSea(BlockAndTintGetter world, int x, int y, int z, Direction side, Fluid fluid, CallbackInfoReturnable<Boolean> cir) {
        if (side == Direction.DOWN && fluid.isSame(Fluids.WATER) && y <= world.getMinBuildHeight()) cir.setReturnValue(true);
    }
}
