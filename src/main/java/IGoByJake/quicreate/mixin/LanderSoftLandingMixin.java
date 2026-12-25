package IGoByJake.quicreate.mixin;

import earth.terrarium.adastra.common.entities.vehicles.Lander;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ad Astra's lander never explodes on landing. It starts falling from y 600 as soon as the server seats the player,
 * so a slow loading screen could crash it (and destroy the packed-up rocket) before the player could brake. Holding
 * space still slows it down. Targets the production (SRG) name of causeFallDamage, so it only applies in the built game.
 */
@Mixin(value = Lander.class, remap = false)
public abstract class LanderSoftLandingMixin {

    @Inject(method = "m_142535_(FFLnet/minecraft/world/damagesource/DamageSource;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$neverCrash(float fallDistance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
