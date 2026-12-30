package IGoByJake.quicreate.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a cave of Alex's Caves has its middle, and how large it is. */
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.level.structure.piece.AbstractCaveGenerationStructurePiece", remap = false)
public interface CanyonPieceMixin {
    @Accessor(value = "holeCenter", remap = false)
    net.minecraft.core.BlockPos quicreate$middle();

    @Accessor(value = "chunkCorner", remap = false)
    net.minecraft.core.BlockPos quicreate$corner();

    @Accessor(value = "height", remap = false)
    int quicreate$height();

    @Accessor(value = "radius", remap = false)
    int quicreate$radius();
}
