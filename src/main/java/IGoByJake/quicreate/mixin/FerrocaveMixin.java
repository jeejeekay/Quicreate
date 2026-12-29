package IGoByJake.quicreate.mixin;

import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The great halls of the magnetic caves have their middle 38 to 31 below, in place of anywhere from 20 below to 20 above: they are some
 * 27 blocks high to either side of it, and came up into Mercury's own ground, or, begun above the caves, came to nothing at all.
 */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.FerrocaveStructure", remap = false)
public abstract class FerrocaveMixin {

    @Inject(method = "getGenerateYHeight", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$deeper(WorldgenRandom random, int x, int z, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(random.nextInt(8) - 38);
    }
}
