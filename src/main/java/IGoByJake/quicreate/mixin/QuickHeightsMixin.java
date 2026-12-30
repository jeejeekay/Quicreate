package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.QuickHeights;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/** The heights of a new chunk, found sooner ({@link QuickHeights}). Found by what the method takes and not by its name, so it applies in the built game. */
@Mixin(Heightmap.class)
public abstract class QuickHeightsMixin {

    @Inject(method = "(Lnet/minecraft/world/level/chunk/ChunkAccess;Ljava/util/Set;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void quicreate$sooner(ChunkAccess chunk, Set<Heightmap.Types> types, CallbackInfo ci) {
        if (QuickHeights.prime(chunk, types)) ci.cancel();
    }
}
