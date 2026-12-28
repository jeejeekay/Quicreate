package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.boss.client.EarthVision;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Star Nose: the game draws no creature in a cave it has never had in sight; for the outlines it has to. Targets the production (SRG) name of
 * isChunkCompiled. Applied late, since Embeddium puts a method of its own in that place.
 */
@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class NoseRockMixin {
    @Inject(method = "m_202430_(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$there(BlockPos at, CallbackInfoReturnable<Boolean> cir) {
        if (EarthVision.near(at)) cir.setReturnValue(true);
    }
}
