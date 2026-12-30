package IGoByJake.quicreate.mixin;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chunks behind closed fog aren't drawn with Quicreate's own shader pack on (Venus, the Nether, sandstorms, diving).
 *
 * Embeddium does this by itself, but not while any shader pack runs, since a pack may not draw the game's fog. Ours does,
 * and closes it completely at its end. The fog's end is the live one, so the Enchanted Necklace, which thins the fog of
 * Venus, brings the far chunks back by itself. Without shaders, and with any other pack, nothing is changed.
 *
 * Client only. Neither Embeddium nor Oculus is a build dependency: if one of them is missing or has changed, chunks are
 * drawn out to the render distance as before.
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class FogHidesChunksMixin {
    /** The pack bends far land down a little, so fog reaches it a bit later. */
    @Unique
    private static final float QUICREATE$SPARE = 8.0F;
    @Unique
    private static Method quicreate$currentPack;
    @Unique
    private static Object quicreate$asked;
    @Unique
    private static boolean quicreate$ours, quicreate$failed;

    @Inject(method = "getSearchDistance", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void quicreate$endAtTheFog(CallbackInfoReturnable<Float> cir) {
        float fog = RenderSystem.getShaderFogEnd() + QUICREATE$SPARE;
        if (!(fog > QUICREATE$SPARE && fog < cir.getReturnValueF()) || RenderSystem.getShaderFogColor()[3] < 1.0F) return;
        if (quicreate$ourPackRuns()) cir.setReturnValue(fog);
    }

    /** Asked anew only when the pack changes. Our pack is known by its settings, so its file may have any name. */
    @Unique
    private static boolean quicreate$ourPackRuns() {
        if (quicreate$failed) return false;
        try {
            if (quicreate$currentPack == null) {
                quicreate$currentPack = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack");
            }
            Object pack = ((Optional<?>) quicreate$currentPack.invoke(null)).orElse(null);
            if (pack != quicreate$asked) {
                quicreate$ours = false;
                quicreate$asked = pack;
                if (pack != null) {
                    Object options = pack.getClass().getMethod("getShaderPackOptions").invoke(pack);
                    Object set = options.getClass().getMethod("getOptionSet").invoke(options);
                    Map<?, ?> numbers = (Map<?, ?>) set.getClass().getMethod("getStringOptions").invoke(set);
                    quicreate$ours = numbers.containsKey("INK_EDGES") && numbers.containsKey("VEIL_END");
                }
            }
            return quicreate$ours;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            quicreate$failed = true;
            return false;
        }
    }
}
