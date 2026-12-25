package IGoByJake.quicreate.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.valueproviders.FloatProvider;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * Settings for {@link GiantTreeFeature}.
 *
 * @param height       trunk height above the ground
 * @param trunkRadius  trunk radius at chest height (the foot flares wider, the top tapers)
 * @param branches     how many big branches leave the upper trunk
 * @param branchLength how far a branch reaches out from the trunk's side
 * @param clusterRadius radius of the leaf cloud at each branch's end (the crown is a bit bigger)
 * @param roots        how many roots spread over the ground
 * @param trunk        trunk, branch and root blocks
 * @param leaves       leaf blocks (each gets its distance to the wood set, so they decay like a normal tree)
 * @param glowBerries  chance that a leaf on the underside of a cloud has a glow berry vine (1 to 4 long) hanging from it
 */
public record GiantTreeConfiguration(IntProvider height, FloatProvider trunkRadius, IntProvider branches, FloatProvider branchLength,
                                     FloatProvider clusterRadius, IntProvider roots, BlockStateProvider trunk, BlockStateProvider leaves,
                                     float glowBerries)
        implements FeatureConfiguration {

    public static final Codec<GiantTreeConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            IntProvider.codec(16, 160).fieldOf("height").forGetter(GiantTreeConfiguration::height),
            FloatProvider.codec(2.0F, 16.0F).fieldOf("trunk_radius").forGetter(GiantTreeConfiguration::trunkRadius),
            IntProvider.codec(0, 16).fieldOf("branches").forGetter(GiantTreeConfiguration::branches),
            FloatProvider.codec(4.0F, 48.0F).fieldOf("branch_length").forGetter(GiantTreeConfiguration::branchLength),
            FloatProvider.codec(3.0F, 24.0F).fieldOf("cluster_radius").forGetter(GiantTreeConfiguration::clusterRadius),
            IntProvider.codec(0, 16).fieldOf("roots").forGetter(GiantTreeConfiguration::roots),
            BlockStateProvider.CODEC.fieldOf("trunk").forGetter(GiantTreeConfiguration::trunk),
            BlockStateProvider.CODEC.fieldOf("leaves").forGetter(GiantTreeConfiguration::leaves),
            com.mojang.serialization.Codec.floatRange(0, 1).optionalFieldOf("glow_berries", 0.0F).forGetter(GiantTreeConfiguration::glowBerries)
    ).apply(i, GiantTreeConfiguration::new));
}
