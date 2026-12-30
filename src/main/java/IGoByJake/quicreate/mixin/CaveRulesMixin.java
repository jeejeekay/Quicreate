package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.QuickBiomes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/**
 * Citadel asks for every block of ground of every world whether it lies in one of Alex's Caves' biomes, one after the other, before the world's
 * own rules have their turn. A chunk with none of them in or beside it goes by its own rules at once: they would have had the last word anyway.
 */
@Pseudo
@Mixin(targets = "com.github.alexthe666.citadel.server.generation.CitadelSurfaceRuleWrapper", remap = false)
public abstract class CaveRulesMixin {

    @Inject(method = "apply(Ljava/lang/Object;)Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    @SuppressWarnings("unchecked")
    private void quicreate$own(Object context, CallbackInfoReturnable<Object> cir) {
        QuickBiomes here = QuickBiomes.NOW.get();
        Object own = quicreate$rules();
        if (here != null && own != null && !here.caves()) cir.setReturnValue(((Function<Object, Object>) own).apply(context));
    }

    @Accessor(value = "vanillaRules", remap = false)
    abstract net.minecraft.world.level.levelgen.SurfaceRules.RuleSource quicreate$rules();
}
