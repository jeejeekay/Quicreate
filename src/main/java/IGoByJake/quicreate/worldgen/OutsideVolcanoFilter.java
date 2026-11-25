package IGoByJake.quicreate.worldgen;

import IGoByJake.quicreate.caves.VolcanoField;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * {@code quicreate:outside_volcano}: drops a placement on or near a Venus volcano (within its foot plus
 * {@code margin} blocks), so sinkholes, acid lakes and the like don't cut into it.
 */
public class OutsideVolcanoFilter extends PlacementFilter {

    public static final Codec<OutsideVolcanoFilter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 64).optionalFieldOf("margin", 8).forGetter(filter -> filter.margin)
    ).apply(instance, OutsideVolcanoFilter::new));

    private final int margin;

    public OutsideVolcanoFilter(int margin) {
        this.margin = margin;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return !VolcanoField.inField(context.getLevel(), pos, margin);
    }

    @Override
    public PlacementModifierType<?> type() {
        return QuicreateWorldgen.OUTSIDE_VOLCANO.get();
    }
}
