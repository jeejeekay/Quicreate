package IGoByJake.quicreate.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nothing that grows while land is made is put above or below the world. Alex's Caves' magnets do that on Mercury, whose caves go
 * down to the very bottom: the block itself is lost, but the game still notes down a place for it, fails, and if the world is being
 * closed just then the piece of land never gets done and the game stays at "Saving world" for ever. Targets the production (SRG)
 * name of setBlock, so it only applies in the built game.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldEdgeMixin {

    @Inject(method = "m_6933_(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$insideOnly(BlockPos pos, BlockState state, int flags, int depth, CallbackInfoReturnable<Boolean> cir) {
        if (((WorldGenRegion) (Object) this).isOutsideBuildHeight(pos)) cir.setReturnValue(false);
    }
}
