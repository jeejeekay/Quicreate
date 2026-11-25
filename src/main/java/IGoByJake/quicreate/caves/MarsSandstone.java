package IGoByJake.quicreate.caves;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/**
 * Mars Sandstone: the Mars sand counterpart of sandstone, in the shapes Mars structures use. Smelting Mars sand
 * makes it (the way sand makes glass); the rest of the family comes from it the vanilla ways (see the recipes
 * under recipes/mars_sandstone).
 */
public final class MarsSandstone {

    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.copy(Blocks.RED_SANDSTONE);
    }

    public static final RegistryObject<Block> SANDSTONE = block("mars_sandstone", () -> new Block(props()));
    public static final RegistryObject<Block> STAIRS = block("mars_sandstone_stairs", () -> new StairBlock(() -> SANDSTONE.get().defaultBlockState(), props()));
    public static final RegistryObject<Block> SLAB = block("mars_sandstone_slab", () -> new SlabBlock(props()));
    public static final RegistryObject<Block> WALL = block("mars_sandstone_wall", () -> new WallBlock(props()));
    public static final RegistryObject<Block> SMOOTH = block("smooth_mars_sandstone", () -> new Block(props()));
    public static final RegistryObject<Block> SMOOTH_STAIRS = block("smooth_mars_sandstone_stairs", () -> new StairBlock(() -> SMOOTH.get().defaultBlockState(), props()));
    public static final RegistryObject<Block> SMOOTH_SLAB = block("smooth_mars_sandstone_slab", () -> new SlabBlock(props()));
    public static final RegistryObject<Block> CUT = block("cut_mars_sandstone", () -> new Block(props()));
    public static final RegistryObject<Block> CUT_SLAB = block("cut_mars_sandstone_slab", () -> new SlabBlock(props()));
    public static final RegistryObject<Block> CHISELED = block("chiseled_mars_sandstone", () -> new Block(props()));

    private MarsSandstone() {
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> b = CaveContent.BLOCKS.register(name, make);
        CaveContent.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    /** Loads the class so the blocks above are added to the registers. */
    static void register() {
    }
}
