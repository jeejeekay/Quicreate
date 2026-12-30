package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.QuickNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The same for the primordial caves as {@link ForlornCanyonMixin} for the canyons: nothing is worked out where they cannot reach, and their one
 * noise, which only changes every ten blocks up, is not worked out for every single one. What is carved stays the same, block for block.
 */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.piece.DinoBowlStructurePiece", remap = false)
public abstract class DinoBowlMixin {

    @Inject(method = "m_213694_", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$allOut(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos at, CallbackInfo ci) {
        CanyonPieceMixin piece = (CanyonPieceMixin) this;
        double r = piece.quicreate$radius();
        if (QuickNoise.past(piece.quicreate$corner(), piece.quicreate$middle(), r * r * 1.05 + 1)) ci.cancel();
    }

    @Inject(method = "inCircle", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$farOut(BlockPos p, CallbackInfoReturnable<Boolean> cir) {
        CanyonPieceMixin piece = (CanyonPieceMixin) this;
        BlockPos middle = piece.quicreate$middle();
        double part = 1 - Math.abs(middle.getY() - p.getY()) / (piece.quicreate$height() * 0.5), r = piece.quicreate$radius(), dx = p.getX() - middle.getX(), dz = p.getZ() - middle.getZ();
        if (part <= 0 || dx * dx + dz * dz > part * r * r * 1.05 + 1) cir.setReturnValue(false);
    }

    @Redirect(method = "inCircle", at = @At(value = "INVOKE", target = "Lcom/github/alexmodguy/alexscaves/server/misc/ACMath;sampleNoise3D(IIIF)F", remap = false), remap = false, require = 0)
    private float quicreate$layer(int x, int layer, int z, float rate) {
        return QuickNoise.layer(x, layer, z, rate);
    }
}
