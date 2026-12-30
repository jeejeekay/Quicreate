package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.worldgen.QuickBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/**
 * The rules that say which block the ground is made of find the biome of a block sooner (worldgen/QuickBiomes), in every world, with the same
 * outcome. Found by what the methods take and not by their names, so it applies in the built game.
 */
@Mixin(SurfaceSystem.class)
public abstract class QuickSurfaceMixin {
    @Unique
    private static final ThreadLocal<BiomeManager> QUICREATE$BIOMES = new ThreadLocal<>();

    @Inject(method = "(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;ZLnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/NoiseChunk;Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;)V", at = @At("HEAD"), remap = false, require = 0)
    private void quicreate$which(RandomState random, BiomeManager biomes, Registry<Biome> all, boolean legacy, WorldGenerationContext context, ChunkAccess chunk, NoiseChunk noise, SurfaceRules.RuleSource rules, CallbackInfo ci) {
        QUICREATE$BIOMES.set(biomes);
    }

    @Inject(method = "(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;ZLnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/NoiseChunk;Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;)V", at = @At("RETURN"), remap = false, require = 0)
    private void quicreate$done(RandomState random, BiomeManager biomes, Registry<Biome> all, boolean legacy, WorldGenerationContext context, ChunkAccess chunk, NoiseChunk noise, SurfaceRules.RuleSource rules, CallbackInfo ci) {
        QuickBiomes.NOW.remove();
    }

    @ModifyArg(method = "(Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;ZLnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/NoiseChunk;Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;)V", index = 4, remap = false, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/SurfaceRules$Context;<init>(Lnet/minecraft/world/level/levelgen/SurfaceSystem;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/NoiseChunk;Ljava/util/function/Function;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;)V", remap = false))
    private Function<BlockPos, Holder<Biome>> quicreate$sooner(SurfaceSystem system, RandomState random, ChunkAccess chunk, NoiseChunk noise, Function<BlockPos, Holder<Biome>> game, Registry<Biome> all, WorldGenerationContext context) {
        BiomeManager biomes = QUICREATE$BIOMES.get();
        QUICREATE$BIOMES.remove();
        if (biomes == null) return game;
        QuickBiomes quick = new QuickBiomes(game, biomes::getNoiseBiomeAtQuart, chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ(), chunk.getMinBuildHeight(), chunk.getHeight());
        QuickBiomes.NOW.set(quick);
        return quick;
    }
}
