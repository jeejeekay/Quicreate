package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.boss.client.EarthVision;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Star Nose: what colour a creature's outline has. Targets the production (SRG) name of getTeamColor. */
@Mixin(Entity.class)
public abstract class NoseColourMixin {
    @Inject(method = "m_19876_()I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$scent(CallbackInfoReturnable<Integer> cir) {
        Entity e = (Entity) (Object) this;
        if (e.level().isClientSide && !e.isCurrentlyGlowing() && EarthVision.smells(e)) cir.setReturnValue(EarthVision.scentOf(e));
    }
}
