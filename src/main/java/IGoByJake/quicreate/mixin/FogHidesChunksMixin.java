package IGoByJake.quicreate.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import IGoByJake.quicreate.client.OurShader;

/**
 * Chunks behind closed fog aren't drawn with Quicreate's own shader pack on (Venus, the Nether, sandstorms, diving).
 *
 * Embeddium does this by itself, but not while any shader pack runs, since a pack may not draw the game's fog. Ours does,
 * and closes it completely at its end. The fog's end is the live one, so the Enchanted Necklace, which thins the fog of
 * Venus, brings the far chunks back by itself. Under water the pack sees further than the game does at first. Without shaders, and with any other pack, nothing is changed.
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class FogHidesChunksMixin {
    /** The pack bends far land down a little, so fog reaches it a bit later. */
    @Unique
    private static final float QUICREATE$SPARE = 8.0F;

    @Inject(method = "getSearchDistance", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void quicreate$endAtTheFog(CallbackInfoReturnable<Float> cir) {
        OurShader.look(); // the search for chunks in sight comes next, see BentChunksInSightMixin
        float fog = Math.max(RenderSystem.getShaderFogEnd(), OurShader.sightUnderWater()) + QUICREATE$SPARE;
        if (!(fog > QUICREATE$SPARE && fog < cir.getReturnValueF()) || RenderSystem.getShaderFogColor()[3] < 1.0F) return;
        if (OurShader.on()) cir.setReturnValue(fog);
    }
}
