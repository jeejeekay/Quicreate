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

/**
 * The same for the acid pits as {@link ForlornCanyonMixin} for the canyons: the noise for a block's width is not worked out where even the
 * widest pit would not reach. What is carved stays the same, block for block.
 */
@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.piece.AcidPitStructurePiece", remap = false)
public abstract class AcidPitMixin {

    @Inject(method = "m_213694_", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$allOut(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos at, CallbackInfo ci) {
        CanyonPieceMixin piece = (CanyonPieceMixin) this;
        double r = piece.quicreate$radius();
        if (QuickNoise.past(piece.quicreate$corner(), piece.quicreate$middle(), r * r * QuickNoise.PIT + 1)) ci.cancel();
    }

    @Redirect(method = "m_213694_", at = @At(value = "INVOKE", target = "Lcom/github/alexmodguy/alexscaves/server/misc/ACMath;sampleNoise3D(IIIF)F", ordinal = 0, remap = false), remap = false, require = 0)
    private float quicreate$width(int x, int y, int z, float rate) {
        CanyonPieceMixin piece = (CanyonPieceMixin) this;
        BlockPos middle = piece.quicreate$middle();
        double r = piece.quicreate$radius(), dx = x - middle.getX(), dz = z - middle.getZ();
        if (dx * dx + dz * dz > r * r * QuickNoise.PIT + 1) return 0;                                       // no pit is wider than that at any height
        float high = QuickNoise.noise(x + 440, 0, z - 440, 20) * 0.5F + 0.5F;                  // the game asks for this one next: kept for it
        return QuickNoise.pastPit(x - middle.getX(), y - middle.getY(), z - middle.getZ(), piece.quicreate$radius(), piece.quicreate$height(), high) ? 0 : QuickNoise.noise(x, y, z, rate);
    }
}
