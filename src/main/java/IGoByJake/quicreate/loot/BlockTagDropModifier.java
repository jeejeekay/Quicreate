package IGoByJake.quicreate.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * Adds an item to the drops of every block in a block tag, so one data file covers modded blocks too (vanilla
 * loot conditions can't test a block tag). The chance and tool rules are ordinary loot conditions in the JSON
 * (e.g. data/quicreate/loot_modifiers/leaf_weaver_spider.json: 1% from #minecraft:leaves, not with shears or
 * Silk Touch). Leaves that decay on their own count too.
 */
public class BlockTagDropModifier extends LootModifier {

    public static final Supplier<Codec<BlockTagDropModifier>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(i ->
            codecStart(i)
                    .and(TagKey.codec(Registries.BLOCK).fieldOf("block_tag").forGetter(m -> m.tag))
                    .and(BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(m -> m.item))
                    .and(Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(m -> m.count))
                    .apply(i, BlockTagDropModifier::new)));

    private final TagKey<Block> tag;
    private final Item item;
    private final int count;

    public BlockTagDropModifier(LootItemCondition[] conditions, TagKey<Block> tag, Item item, int count) {
        super(conditions);
        this.tag = tag;
        this.item = item;
        this.count = count;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state != null && state.is(this.tag)) generatedLoot.add(new ItemStack(this.item, this.count));
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
