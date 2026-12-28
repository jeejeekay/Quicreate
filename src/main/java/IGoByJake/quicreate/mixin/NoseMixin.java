package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.boss.client.EarthVision;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Star Nose: creatures close by get the game's own glowing outline, on the wearer's side only. Targets the production (SRG) name of shouldEntityAppearGlowing. */
@Mixin(Minecraft.class)
public abstract class NoseMixin {
    @Inject(method = "m_91314_(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$smells(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (EarthVision.smells(e)) cir.setReturnValue(true);
    }
}
