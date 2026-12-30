package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.Burrows;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The magnetic caves are passages and chambers ({@link Burrows}), not halls two hundred blocks wide with a few thin walls in them. */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.piece.FerrocaveStructurePiece", remap = false)
public abstract class FerrocavePieceMixin {

    @Inject(method = "inCircle", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void quicreate$closer(BlockPos at, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !Burrows.open(at.getX(), at.getY(), at.getZ())) cir.setReturnValue(false);
    }
}
