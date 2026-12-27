package IGoByJake.quicreate.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lava on Venus and Mercury runs as it does in the Nether: three times as fast, twice as far. Their dimensions are not made
 * "ultrawarm" for that, since then no water could be poured in a base with air either. Targets the production (SRG) names of
 * getTickDelay, getDropOff and getSlopeFindDistance, so it only applies in the built game.
 */
@Mixin(LavaFluid.class)
public abstract class HotLavaMixin {

    @Unique
    private static boolean quicreate$hot(LevelReader level) {
        if (!(level instanceof Level l)) return false;
        ResourceLocation id = l.dimension().location();
        return id.getNamespace().equals("ad_astra") && (id.getPath().equals("venus") || id.getPath().equals("mercury"));
    }

    @Inject(method = "m_6718_(Lnet/minecraft/world/level/LevelReader;)I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$fast(LevelReader level, CallbackInfoReturnable<Integer> cir) {
        if (quicreate$hot(level)) cir.setReturnValue(10);
    }

    @Inject(method = "m_6713_(Lnet/minecraft/world/level/LevelReader;)I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$far(LevelReader level, CallbackInfoReturnable<Integer> cir) {
        if (quicreate$hot(level)) cir.setReturnValue(1);
    }

    @Inject(method = "m_6719_(Lnet/minecraft/world/level/LevelReader;)I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$seeks(LevelReader level, CallbackInfoReturnable<Integer> cir) {
        if (quicreate$hot(level)) cir.setReturnValue(4);
    }
}
