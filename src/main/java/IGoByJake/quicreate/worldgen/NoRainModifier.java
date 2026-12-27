package IGoByJake.quicreate.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;

/**
 * {@code quicreate:no_rain}: neither rain nor snow in these biomes. For cave biomes that lie under planets without air, where a sinkhole opens
 * them to the sky. In the Overworld they lie deep down, and nothing changes there.
 */
public record NoRainModifier(HolderSet<Biome> biomes) implements BiomeModifier {
    public static final Codec<NoRainModifier> CODEC = RecordCodecBuilder.create(i -> i.group(Biome.LIST_CODEC.fieldOf("biomes").forGetter(NoRainModifier::biomes)).apply(i, NoRainModifier::new));

    @Override
    public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder info) {
        if (phase == Phase.MODIFY && biomes.contains(biome)) info.getClimateSettings().setHasPrecipitation(false);
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
