package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * The islands in the Overworld's sea come up in an Easy Skyblock Island world whatever its settings say about structures. Those
 * settings are copied into each world when it is made, so without this no world that is already there would ever get any.
 * Targets the production (SRG) name of createState, so it only applies in the built game.
 */
@Mixin(targets = "com.jeejeekay.easyskyblockisland.world.LayeredVoidChunkGenerator", remap = false)
public abstract class SkyblockIslesMixin {
    private static final String[] OURS = {"wreck_shoals_near", "boss_isles", "isles"};

    @Inject(method = "m_255169_", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void quicreate$isles(HolderLookup<StructureSet> sets, RandomState random, long seed, CallbackInfoReturnable<ChunkGeneratorStructureState> cir) {
        List<Holder<StructureSet>> all = new ArrayList<>(cir.getReturnValue().possibleStructureSets());
        int before = all.size();
        for (String name : OURS) sets.get(ResourceKey.create(Registries.STRUCTURE_SET, new ResourceLocation(Quicreate.MODID, name))).ifPresent(s -> {
            if (!all.contains(s)) all.add(s);
        });
        if (all.size() == before) return;
        cir.setReturnValue(ChunkGeneratorStructureState.createForFlat(random, seed, ((ChunkGenerator) (Object) this).getBiomeSource(), all.stream()));
    }
}
