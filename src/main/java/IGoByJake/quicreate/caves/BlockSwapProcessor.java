package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * {@code quicreate:block_swap}: swaps blocks in a structure for others and keeps every property they
 * share (stair facing, door halves, slab type), plus block entity data. Swaps to blocks of a mod that
 * isn't installed are skipped. Used to rebuild Mars structures in Thornwood.
 * <pre>{ "processor_type": "quicreate:block_swap", "swaps": { "minecraft:oak_stairs": "alexscaves:thornwood_stairs" } }</pre>
 */
public class BlockSwapProcessor extends StructureProcessor {

    public static final Codec<BlockSwapProcessor> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(ResourceLocation.CODEC, ResourceLocation.CODEC).fieldOf("swaps").forGetter(p -> p.swaps)
    ).apply(i, BlockSwapProcessor::new));

    private final Map<ResourceLocation, ResourceLocation> swaps;
    @Nullable
    private Map<Block, Block> resolved;

    public BlockSwapProcessor(Map<ResourceLocation, ResourceLocation> swaps) {
        this.swaps = swaps;
    }

    private Map<Block, Block> resolved() {
        if (resolved == null) {
            Map<Block, Block> m = new HashMap<>();
            swaps.forEach((from, to) -> {
                if (ForgeRegistries.BLOCKS.containsKey(from) && ForgeRegistries.BLOCKS.containsKey(to)) {
                    m.put(ForgeRegistries.BLOCKS.getValue(from), ForgeRegistries.BLOCKS.getValue(to));
                }
            });
            resolved = m;
        }
        return resolved;
    }

    @Nullable
    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, StructureTemplate.StructureBlockInfo original,
                                                        StructureTemplate.StructureBlockInfo current, StructurePlaceSettings settings) {
        if (current == null) return null;
        Block to = resolved().get(current.state().getBlock());
        if (to == null) return current;
        return new StructureTemplate.StructureBlockInfo(current.pos(), copy(current.state(), to.defaultBlockState()), current.nbt());
    }

    private static BlockState copy(BlockState from, BlockState to) {
        for (Property<?> p : from.getProperties()) {
            Property<?> q = to.getBlock().getStateDefinition().getProperty(p.getName());
            if (q != null) to = set(to, q, name(from, p));
        }
        return to;
    }

    private static <T extends Comparable<T>> String name(BlockState s, Property<T> p) {
        return p.getName(s.getValue(p));
    }

    private static <T extends Comparable<T>> BlockState set(BlockState s, Property<T> q, String value) {
        return q.getValue(value).map(v -> s.setValue(q, v)).orElse(s);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return CaveContent.BLOCK_SWAP.get();
    }
}
