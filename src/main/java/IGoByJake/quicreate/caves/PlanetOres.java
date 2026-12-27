package IGoByJake.quicreate.caves;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;

/**
 * Ores in the Alex's Caves stone under the planets. Planet metals, much commoner there than out in the planet rock:
 * calorite in the Toxic Caves' radrock (Venus) and ostrum in the Forlorn Hollows' guanostone (Mars). They drop
 * Ad Astra's raw metal and count as Ad Astra / Forge calorite and ostrum ores. Worldgen: the quicreate
 * radrock_calorite_ore and guanostone_ostrum_ore placed features, added by biome modifiers.
 */
public final class PlanetOres {

    private static BlockBehaviour.Properties props(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.0F, 3.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    public static final RegistryObject<Block> RADROCK_CALORITE = block("radrock_calorite_ore", MapColor.COLOR_GREEN);
    public static final RegistryObject<Block> GUANOSTONE_OSTRUM = block("guanostone_ostrum_ore", MapColor.SAND);
    /** Radrock versions of Ad Astra's other Venus ores (its ore features place them in radrock instead of Venus-stone ores). */
    public static final RegistryObject<Block> RADROCK_COAL = xpBlock("radrock_coal_ore", 0, 2);
    public static final RegistryObject<Block> RADROCK_DIAMOND = xpBlock("radrock_diamond_ore", 3, 7);
    public static final RegistryObject<Block> RADROCK_GOLD = xpBlock("radrock_gold_ore", 0, 0);

    /** The Cards mod's platinum in the Magnetic Caves' galena (Mercury); drops what that ore drops. */
    public static final RegistryObject<Block> GALENA_PLATINUM = block("galena_platinum_ore", MapColor.COLOR_PURPLE);

    private PlanetOres() {
    }

    private static RegistryObject<Block> xpBlock(String name, int xpMin, int xpMax) {
        RegistryObject<Block> b = CaveContent.BLOCKS.register(name, () -> new net.minecraft.world.level.block.DropExperienceBlock(props(MapColor.COLOR_GREEN),
                net.minecraft.util.valueproviders.UniformInt.of(xpMin, xpMax)));
        CaveContent.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    private static RegistryObject<Block> block(String name, MapColor color) {
        RegistryObject<Block> b = CaveContent.BLOCKS.register(name, () -> new Block(props(color)));
        CaveContent.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    /** Loads the class so the blocks above are added to the registers, and puts them in the natural blocks tab. */
    static void register(IEventBus modBus) {
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() != CreativeModeTabs.NATURAL_BLOCKS) return;
            e.accept(RADROCK_CALORITE.get());
            e.accept(GUANOSTONE_OSTRUM.get());
            e.accept(GALENA_PLATINUM.get());
            e.accept(RADROCK_COAL.get());
            e.accept(RADROCK_DIAMOND.get());
            e.accept(RADROCK_GOLD.get());
        });
    }
}
