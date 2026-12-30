package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.caves.ChasmField;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No building is begun where part of it would hang over an abyssal chasm ({@link ChasmField}), but for those that belong into one. Targets the production (SRG) name of generate. */
@Mixin(Structure.class)
public abstract class ChasmKeepsClearMixin {

    @Inject(method = "m_226596_", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void quicreate$notOver(RegistryAccess registries, net.minecraft.world.level.chunk.ChunkGenerator generator, net.minecraft.world.level.biome.BiomeSource biomes, RandomState state,
                                   net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates, long seed, net.minecraft.world.level.ChunkPos at, int references,
                                   net.minecraft.world.level.LevelHeightAccessor heights, java.util.function.Predicate<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>> valid, CallbackInfoReturnable<StructureStart> cir) {
        StructureStart start = cir.getReturnValue();
        if (start == null || !start.isValid() || !ChasmField.touches(state, start.getBoundingBox())) return;
        ResourceKey<net.minecraft.world.level.biome.Biome> chasm = ResourceKey.create(Registries.BIOME, new ResourceLocation("alexscaves", "abyssal_chasm"));
        if (((Structure) (Object) this).biomes().stream().noneMatch(b -> b.is(chasm))) cir.setReturnValue(StructureStart.INVALID_START);
    }
}
