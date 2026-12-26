package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.boss.trinket.Glide;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Crescent Fin stay open without an elytra (see {@link Glide}). Targets the production (SRG) name of updateFallFlying, so it only applies in the built game. */
@Mixin(LivingEntity.class)
public abstract class CrescentGlideMixin {

    @Inject(method = "m_21323_()V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$staysOpen(CallbackInfo ci) {
        if (Glide.holds((LivingEntity) (Object) this)) ci.cancel();
    }
}
