package IGoByJake.quicreate.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import IGoByJake.quicreate.client.OurShader;

/**
 * Quicreate's shader pack bends far land down like a ball. Embeddium asks whether a chunk section is on the screen by
 * where it would lie without that, and so left out land that is bent into view: whole sections came and went at the
 * upper rim. Now it asks about the place where the section really is drawn. That holds for any field of view and draws
 * next to nothing extra. Without our pack nothing changes. (This one question is only asked about chunk sections.)
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.viewport.Viewport", remap = false)
public abstract class BentChunksInSightMixin {
    @ModifyVariable(method = "isBoxVisible(IIIF)Z", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 0)
    private float quicreate$roomForTheSlope(float size, int x, int y, int z, float sameSize) {
        return size + OurShader.slack(x, z);
    }

    @ModifyVariable(method = "isBoxVisible(IIIF)Z", at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false, require = 0)
    private int quicreate$whereItSinksTo(int height, int x, int y, int z, float size) {
        return height - OurShader.sunk(x, z);
    }
}
