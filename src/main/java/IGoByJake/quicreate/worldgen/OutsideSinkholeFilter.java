package IGoByJake.quicreate.worldgen;

import IGoByJake.quicreate.caves.SinkholeConfiguration;
import IGoByJake.quicreate.caves.SinkholeField;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * {@code quicreate:outside_sinkhole}: drops a placement at or within {@code margin} blocks of a sinkhole opening
 * (the sinkholes of the configured feature {@code sinkhole}, default quicreate:venus_sinkhole). Sinkhole spots come
 * from the seed, so this works whichever chunk is decorated first.
 */
public class OutsideSinkholeFilter extends PlacementFilter {

    public static final Codec<OutsideSinkholeFilter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 16).optionalFieldOf("margin", 4).forGetter(filter -> filter.margin),
            ResourceLocation.CODEC.optionalFieldOf("sinkhole", new ResourceLocation("quicreate", "venus_sinkhole")).forGetter(filter -> filter.sinkhole)
    ).apply(instance, OutsideSinkholeFilter::new));

    private final int margin;
    private final ResourceLocation sinkhole;

    public OutsideSinkholeFilter(int margin, ResourceLocation sinkhole) {
        this.margin = margin;
        this.sinkhole = sinkhole;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        var level = context.getLevel();
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(sinkhole);
        if (feature == null || !(feature.config() instanceof SinkholeConfiguration cfg)) return true;
        return !SinkholeField.near(level, pos, cfg, margin);
    }

    @Override
    public PlacementModifierType<?> type() {
        return QuicreateWorldgen.OUTSIDE_SINKHOLE.get();
    }
}
