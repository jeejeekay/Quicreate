package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.QuickNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Noises of Alex's Caves that are the same all the way up a column are worked out once for it, see {@link QuickNoise}. */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.misc.ACMath", remap = false)
public abstract class CaveNoiseMixin {

    @Inject(method = "sampleNoise3D(IIIF)F", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void quicreate$known(int x, int y, int z, float rate, CallbackInfoReturnable<Float> cir) {
        if (y != 0) return;
        float value = QuickNoise.known(x, z, rate, false);
        if (value == value) cir.setReturnValue(value);
    }

    @Inject(method = "sampleNoise3D(IIIF)F", at = @At("RETURN"), remap = false, require = 0)
    private static void quicreate$keep(int x, int y, int z, float rate, CallbackInfoReturnable<Float> cir) {
        if (y == 0) QuickNoise.keep(x, z, rate, false, cir.getReturnValueF());
    }

    @Inject(method = "sampleNoise2D(IIF)F", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void quicreate$knownFlat(int x, int z, float rate, CallbackInfoReturnable<Float> cir) {
        float value = QuickNoise.known(x, z, rate, true);
        if (value == value) cir.setReturnValue(value);
    }

    @Inject(method = "sampleNoise2D(IIF)F", at = @At("RETURN"), remap = false, require = 0)
    private static void quicreate$keepFlat(int x, int z, float rate, CallbackInfoReturnable<Float> cir) {
        QuickNoise.keep(x, z, rate, true, cir.getReturnValueF());
    }
}
