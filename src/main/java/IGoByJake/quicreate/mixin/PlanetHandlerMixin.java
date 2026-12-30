package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.planet.PlanetList;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ad Astra looks a world's air, warmth and gravity up in the world's saved files for every creature and for some blocks of every chunk, each
 * tick. There is only ever one such list for a world, so the last one found is kept.
 */
@Pseudo
@Mixin(targets = "earth.terrarium.adastra.common.handlers.PlanetHandler", remap = false)
public abstract class PlanetHandlerMixin {
    @Unique
    private static final String READ = "read(Lnet/minecraft/server/level/ServerLevel;)Learth/terrarium/adastra/common/handlers/PlanetHandler;";

    @Inject(method = READ, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void quicreate$known(ServerLevel level, CallbackInfoReturnable cir) {
        Object list = PlanetList.of(level);
        if (list != null) cir.setReturnValue(list);
    }

    @Inject(method = READ, at = @At("RETURN"), remap = false, require = 0)
    @SuppressWarnings("rawtypes")
    private static void quicreate$keep(ServerLevel level, CallbackInfoReturnable cir) {
        if (PlanetList.of(level) == null) PlanetList.keep(level, cir.getReturnValue());
    }
}
