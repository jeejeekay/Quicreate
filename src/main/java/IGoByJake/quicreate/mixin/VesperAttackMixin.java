package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.entity.VesperFlight;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vespers no longer look for a new way through the cave in every tick, see {@link VesperFlight}: that was a quarter of all the server did on Mars. */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.entity.ai.VesperAttackGoal", remap = false)
public abstract class VesperAttackMixin {
    @Unique
    private VesperFlight quicreate$flight;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void quicreate$whose(@Coerce Mob bat, CallbackInfo ci) {
        quicreate$flight = new VesperFlight(bat);
    }

    @Redirect(method = "m_8037_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;m_5624_(Lnet/minecraft/world/entity/Entity;D)Z", remap = false), remap = false, require = 0)
    private boolean quicreate$chases(PathNavigation nav, Entity target, double speed) {
        return quicreate$flight == null ? nav.moveTo(target, speed) : quicreate$flight.goes(nav, target.position(), speed, 24);
    }

    @Redirect(method = "m_8037_", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;m_26519_(DDDD)Z", remap = false), remap = false, require = 0)
    private boolean quicreate$circles(PathNavigation nav, double x, double y, double z, double speed) {
        return quicreate$flight == null ? nav.moveTo(x, y, z, speed) : quicreate$flight.goes(nav, new Vec3(x, y, z), speed, 8);
    }
}
