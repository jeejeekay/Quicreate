package IGoByJake.quicreate;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The Quicreate creative tab, with the Ancient Gilded Sword as its icon. Items come in category order
 * (weapons, armour, machines, fishing, materials, circuits, food, spawn eggs); any Quicreate item not in
 * a category still shows, at the end. Hidden: in-between process items (incomplete sequenced-assembly
 * items, the un-energised Neodymium Winding) and the half-eaten omelette stages. JEI still lists them.
 * Items also keep the places they already had in vanilla tabs.
 */
public final class QuicreateTab {

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Quicreate.MODID);

    /** Category order; ids without a namespace are Quicreate's. */
    private static final List<List<String>> CATEGORIES = List.of(
            // weapons
            List.of("maptera_razor_sword", "ancient_gilded_sword", "platinum_master_sword"),
            // armour
            List.of("hazheat_space_helmet", "hazheat_space_suit", "hazheat_space_pants", "hazheat_space_boots", "enchanted_necklace_of_the_desert",
                    "hide_satchel", "void_satchel"),
            // machines and blocks
            List.of("andesite_extruder", "echo_relay", "neodymium_generator_coil", "teleporter_node", "circuit_fabricator", "creative_casing",
                    "mars_sandstone", "mars_sandstone_stairs", "mars_sandstone_slab", "mars_sandstone_wall", "smooth_mars_sandstone",
                    "smooth_mars_sandstone_stairs", "smooth_mars_sandstone_slab", "cut_mars_sandstone", "cut_mars_sandstone_slab", "chiseled_mars_sandstone"),
            // fishing
            List.of("leaf_weaver_spider", "light_kelpy_ball", "medium_kelpy_ball", "heavy_kelpy_ball", "acid_flakes"),
            // materials
            List.of("enderite_ingot", "witherite_nugget", "luminous_quartz", "polished_luminous_quartz", "zinc_sheet", "overcharged_zinc", "overcharged_zinc_sheet", "creative_alloy", "creative_sheet", "resonant_echo", "polarized_winding", "polarized_core"),
            // circuits
            List.of("emerald_wafer", "amethyst_wafer", "ancient_metal_wafer", "emerald_circuit", "amethyst_circuit", "ancient_metal_circuit"),
            // food
            List.of("crab_omelette", "blessed_crab_omelette", "moon_cheese_omelette"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("quicreate", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.quicreate"))
            .icon(() -> new ItemStack(ModRegistry.ANCIENT_GILDED_SWORD.get()))
            .displayItems((params, output) -> {
                Set<Item> items = new LinkedHashSet<>();
                for (List<String> category : CATEGORIES) {
                    for (String path : category) {
                        ResourceLocation id = new ResourceLocation(Quicreate.MODID, path);
                        if (ForgeRegistries.ITEMS.containsKey(id)) items.add(ForgeRegistries.ITEMS.getValue(id));
                    }
                }
                for (var entry : ForgeRegistries.ITEMS.getEntries()) {
                    ResourceLocation id = entry.getKey().location();
                    if (id.getNamespace().equals(Quicreate.MODID) && !hidden(id.getPath())) items.add(entry.getValue());
                }
                items.forEach(output::accept);
            })
            .build());

    private QuicreateTab() {
    }

    /** Items that only exist part-way through a process, or a half-eaten food. */
    private static boolean hidden(String path) {
        return unfinished(path) || path.equals("neodymium_winding");
    }

    /** Unfinished items: incomplete sequenced-assembly items and half-eaten omelettes (also kept out of JEI). */
    public static boolean unfinished(String path) {
        return path.startsWith("incomplete_") || path.endsWith("_omelette_2") || path.endsWith("_omelette_3");
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
