package IGoByJake.quicreate.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Alex's Caves asks for each of the 4096 blocks of every 16x16x16 piece of a forlorn canyon whether it lies inside, and works out four noises
 * for it first, also for the many that lie farther out than the canyon can ever reach at their height. Those are turned away here. What
 * is carved stays the same, block for block.
 */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.piece.ForlornCanyonStructurePiece", remap = false)
public abstract class ForlornCanyonMixin {

    @Inject(method = "inCircle(Lnet/minecraft/core/BlockPos$MutableBlockPos;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$farOut(BlockPos.MutableBlockPos p, CallbackInfoReturnable<Boolean> cir) {
        CanyonPieceMixin piece = (CanyonPieceMixin) this;
        BlockPos middle = piece.quicreate$middle();
        int height = piece.quicreate$height(), half = height / 2, y = p.getY() - middle.getY();
        if (y > half + 1 || y < -half) {                              // over or under it: its reach is 0 there
            cir.setReturnValue(false);
            return;
        }
        // the steps in its wall, as Alex's Caves makes them, and nothing taken off for the noise, which only ever makes it narrower
        float up = 1 - (half - y) / (float) (height * 2), step = Mth.clamp(Math.round((int) (up * 100) / 10F) / 10F, 0, 1);
        double r = piece.quicreate$radius(), dx = p.getX() - middle.getX(), dz = p.getZ() - middle.getZ();
        if (dx * dx + dz * dz > r * r * Math.pow(step, 2.5) * 1.05 + 1) cir.setReturnValue(false);
    }
}
