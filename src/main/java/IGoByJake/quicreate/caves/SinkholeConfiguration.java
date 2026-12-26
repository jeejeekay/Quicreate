package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * target: the cave biome a sinkhole must reach (it only forms where that biome lies below);
 * radius: shaft radius range; stretch: how much longer than wide the opening can be (1 = round);
 * extra_depth: how far it digs into the biome looking for open cave before it stops;
 * slope: how much wider (blocks of radius) the shaft is at the top than at the bottom, so the walls lean out;
 * funnel_depth / funnel_width: the top funnel_depth blocks flare out by up to funnel_width more at the rim;
 * tilt: how far (blocks) the shaft's middle drifts sideways from top to bottom, so it leans;
 * roughness: how far (blocks) the walls bulge in and out on the way down;
 * chance: one chunk in this many gets a sinkhole (worked out from the world seed, see {@link SinkholeField});
 * wall: the planet's own rock, for walling off lava and acid that would pour in.
 */
public record SinkholeConfiguration(ResourceKey<Biome> target, int minRadius, int maxRadius, float stretch, int extraDepth,
                                    float slope, int funnelDepth, int funnelWidth, float tilt, float roughness,
                                    int chance, ResourceLocation wall)
        implements FeatureConfiguration {

    public static final Codec<SinkholeConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.BIOME).fieldOf("target").forGetter(SinkholeConfiguration::target),
            Codec.intRange(1, 7).fieldOf("min_radius").forGetter(SinkholeConfiguration::minRadius),
            Codec.intRange(1, 7).fieldOf("max_radius").forGetter(SinkholeConfiguration::maxRadius),
            Codec.floatRange(1.0F, 2.0F).optionalFieldOf("stretch", 1.5F).forGetter(SinkholeConfiguration::stretch),
            Codec.intRange(0, 64).optionalFieldOf("extra_depth", 32).forGetter(SinkholeConfiguration::extraDepth),
            Codec.floatRange(0, 8).optionalFieldOf("slope", 3F).forGetter(SinkholeConfiguration::slope),
            Codec.intRange(0, 48).optionalFieldOf("funnel_depth", 8).forGetter(SinkholeConfiguration::funnelDepth),
            Codec.intRange(0, 12).optionalFieldOf("funnel_width", 4).forGetter(SinkholeConfiguration::funnelWidth),
            Codec.floatRange(0, 24).optionalFieldOf("tilt", 12F).forGetter(SinkholeConfiguration::tilt),
            Codec.floatRange(0, 6).optionalFieldOf("roughness", 2F).forGetter(SinkholeConfiguration::roughness),
            Codec.intRange(1, 1000).optionalFieldOf("chance", 6).forGetter(SinkholeConfiguration::chance),
            ResourceLocation.CODEC.optionalFieldOf("wall", new ResourceLocation("stone")).forGetter(SinkholeConfiguration::wall)
    ).apply(i, SinkholeConfiguration::new));
}
