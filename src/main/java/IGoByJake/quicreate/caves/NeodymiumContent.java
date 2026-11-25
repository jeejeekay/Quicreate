package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.RegistryObject;

/** Neodymium Generator Coil and its parts. Registered only with Create: New Age installed. */
public final class NeodymiumContent {

    public static RegistryObject<Block> COIL;
    public static RegistryObject<Item> COIL_ITEM;
    public static RegistryObject<BlockEntityType<NeodymiumCoilBlockEntity>> COIL_BE;

    private NeodymiumContent() {
    }

    @SuppressWarnings("DataFlowIssue")
    static void register() {
        COIL = CaveContent.BLOCKS.register("neodymium_generator_coil", () ->
                new NeodymiumCoilBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).noOcclusion()));
        COIL_ITEM = CaveContent.ITEMS.register("neodymium_generator_coil", () -> new BlockItem(COIL.get(), new Item.Properties()));
        COIL_BE = CaveContent.BLOCK_ENTITIES.register("neodymium_generator_coil",
                () -> BlockEntityType.Builder.of((pos, state) -> new NeodymiumCoilBlockEntity(COIL_BE.get(), pos, state), COIL.get()).build(null));
        Quicreate.LOGGER.debug("Quicreate: Neodymium Generator Coil registered");
    }
}
