package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Glow berry vines (cave vines) can hang from any block in {@code #quicreate:cave_vine_anchors} (Glacio's leaves).
 * Vanilla only lets them hang from a block with a solid underside, and leaves have none, so every vine the Glacio
 * trees grow popped (dropping its berries) as soon as anything near it updated. Targets the production (SRG) name of
 * canSurvive, so it only applies in the built game.
 */
@Mixin(GrowingPlantBlock.class)
public abstract class CaveVinesAnchorMixin {

    private static final TagKey<Block> ANCHORS = TagKey.create(Registries.BLOCK, new ResourceLocation(Quicreate.MODID, "cave_vine_anchors"));

    @Inject(method = "m_7898_(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$hangFromLeaves(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof CaveVines)) return;
        if (level.getBlockState(pos.above()).is(ANCHORS)) cir.setReturnValue(true);
    }
}
