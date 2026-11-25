package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

import java.util.List;
import java.util.Optional;

/**
 * replace: blocks swapped for others ({"from": block id, "to": block state});
 * seal_fluid / seal_with: every block of seal_fluid with open space below or beside it gets seal_with put there,
 * so pools left hanging over planet caves sit in a rock bowl instead of pouring out;
 * max_y: the scan runs from the bottom of the world up to here;
 * to_surface: instead of max_y, each column is scanned up to its highest block (so it also reaches buildings).
 */
public record CaveFixupConfiguration(List<Swap> replace, Optional<Block> sealFluid, Optional<BlockState> sealWith, int maxY, boolean toSurface)
        implements FeatureConfiguration {

    public record Swap(Block from, BlockState to) {
        static final Codec<Swap> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("from").forGetter(Swap::from),
                BlockState.CODEC.fieldOf("to").forGetter(Swap::to)
        ).apply(i, Swap::new));
    }

    public static final Codec<CaveFixupConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            Swap.CODEC.listOf().optionalFieldOf("replace", List.of()).forGetter(CaveFixupConfiguration::replace),
            BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("seal_fluid").forGetter(CaveFixupConfiguration::sealFluid),
            BlockState.CODEC.optionalFieldOf("seal_with").forGetter(CaveFixupConfiguration::sealWith),
            Codec.intRange(-2048, 2048).optionalFieldOf("max_y", 48).forGetter(CaveFixupConfiguration::maxY),
            Codec.BOOL.optionalFieldOf("to_surface", false).forGetter(CaveFixupConfiguration::toSurface)
    ).apply(i, CaveFixupConfiguration::new));
}
