package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.QuickNoise;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The same for the acid pits as {@link ForlornCanyonMixin} for the canyons: the noise for a block's width is not worked out where even the
 * widest pit would not reach. What is carved stays the same, block for block.
 */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.piece.AcidPitStructurePiece", remap = false)
public abstract class AcidPitMixin {

    @Redirect(method = "m_213694_", at = @At(value = "INVOKE", target = "Lcom/github/alexmodguy/alexscaves/server/misc/ACMath;sampleNoise3D(IIIF)F", ordinal = 0, remap = false), remap = false, require = 0)
    private float quicreate$width(int x, int y, int z, float rate) {
        CanyonPieceMixin piece = (CanyonPieceMixin) this;
        BlockPos middle = piece.quicreate$middle();
        float high = QuickNoise.noise(x + 440, 0, z - 440, 20) * 0.5F + 0.5F;                  // the game asks for this one next: kept for it
        return QuickNoise.pastPit(x - middle.getX(), y - middle.getY(), z - middle.getZ(), piece.quicreate$radius(), piece.quicreate$height(), high) ? 0 : QuickNoise.noise(x, y, z, rate);
    }
}
