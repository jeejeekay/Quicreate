package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Alex's Caves on the planets: the few Quicreate pieces that tie its caves into the pack.
 * <ul>
 *   <li>{@code quicreate:echo_relay}: wireless power over echo channels (the Moon's Deep Dark tech).</li>
 *   <li>{@code quicreate:acid_flakes}: habitat food that keeps fish alive in an acid tank (Ore Fish Farm).</li>
 *   <li>{@code quicreate:sinkhole}: sky-open shafts down into a cave biome (Venus, into the Toxic Caves).</li>
 *   <li>{@code quicreate:block_swap}: structure processor that swaps blocks and keeps their state (Thornwood on Mars).</li>
 * </ul>
 * Plus a Volcanic Core boiler heater (Create) and netherite space suits counting as hazmat (see {@link CaveEvents}).
 */
public final class CaveContent {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Quicreate.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Quicreate.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, Quicreate.MODID);
    public static final DeferredRegister<StructureProcessorType<?>> PROCESSORS = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, Quicreate.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Quicreate.MODID);

    public static final RegistryObject<Block> ECHO_RELAY = BLOCKS.register("echo_relay", () ->
            new EchoRelayBlock(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE).strength(2.0F, 6.0F).noOcclusion().lightLevel(s -> s.getValue(EchoRelayBlock.SENDING) ? 6 : 2)));
    public static final RegistryObject<Item> ECHO_RELAY_ITEM = ITEMS.register("echo_relay", () -> new BlockItem(ECHO_RELAY.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<EchoRelayBlockEntity>> ECHO_RELAY_BE = BLOCK_ENTITIES.register("echo_relay",
            () -> BlockEntityType.Builder.of(EchoRelayBlockEntity::new, ECHO_RELAY.get()).build(null));

    // New crafting parts (see the Quicreate recipes under recipes/compat/alexscaves)
    /** Echo shard energised in New Age's energiser: the heart of an Echo Relay. */
    /** The Ancient Remnant's necklace, enchanted: a worn trinket for seeing and bottling Cursed Sandstorms. */
    public static final RegistryObject<Item> ENCHANTED_NECKLACE = ITEMS.register("enchanted_necklace_of_the_desert",
            () -> new EnchantedNecklaceItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> RESONANT_ECHO = ITEMS.register("resonant_echo", () -> new Item(new Item.Properties()));
    /** Copper wire wound with raw neodymium, before energising. */
    public static final RegistryObject<Item> NEODYMIUM_WINDING = ITEMS.register("neodymium_winding", () -> new Item(new Item.Properties()));
    /** The energised winding the Neodymium Generator Coil is wound from. */
    public static final RegistryObject<Item> POLARIZED_WINDING = ITEMS.register("polarized_winding", () -> new Item(new Item.Properties()));
    /** Heart of Iron set between scarlet and azure neodymium: the coil's core. */
    public static final RegistryObject<Item> POLARIZED_CORE = ITEMS.register("polarized_core", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ACID_FLAKES = ITEMS.register("acid_flakes", () -> new Item(new Item.Properties()));

    public static final RegistryObject<HoodooField.FieldFeature> HOODOO_FIELD = FEATURES.register("hoodoo_field",
            () -> new HoodooField.FieldFeature(HoodooSettings.CODEC));
    /** Venus volcanoes round the Ancient Factories (see VolcanoField). */
    public static final RegistryObject<VolcanoField.FieldFeature> VOLCANO_FIELD = FEATURES.register("volcano_field",
            () -> new VolcanoField.FieldFeature(VolcanoSettings.CODEC));
    public static final RegistryObject<VolcanoField.CleanupFeature> VOLCANO_CLEANUP = FEATURES.register("volcano_cleanup",
            () -> new VolcanoField.CleanupFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));
    /** Veins of magma in the walls of caves (the Magnetic Caves under Mercury). */
    public static final RegistryObject<VolcanoHillFeature> VOLCANO_HILL = FEATURES.register("volcano_hill",
            () -> new VolcanoHillFeature(VolcanoHillFeature.Config.CODEC));
    /** Carved abyssal chasms on planets with no oceans (Glacio). */
    public static final RegistryObject<ChasmFeature> CHASM = FEATURES.register("chasm", () -> new ChasmFeature(ChasmFeature.Config.CODEC));
    public static final RegistryObject<CaveFixupFeature> CAVE_FIXUP = FEATURES.register("cave_fixup", () -> new CaveFixupFeature(CaveFixupConfiguration.CODEC));
    public static final RegistryObject<SinkholeFeature> SINKHOLE = FEATURES.register("sinkhole", () -> new SinkholeFeature(SinkholeConfiguration.CODEC));
    public static final RegistryObject<StructureProcessorType<BlockSwapProcessor>> BLOCK_SWAP = PROCESSORS.register("block_swap",
            () -> (StructureProcessorType<BlockSwapProcessor>) () -> BlockSwapProcessor.CODEC);

    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Quicreate.MODID);
    /** The sandstorm's body: big slow sand-coloured puffs (drawn with vanilla's campfire smoke sprites). */
    public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SAND_PUFF = PARTICLES.register("sand_puff",
            () -> new net.minecraft.core.particles.SimpleParticleType(true));
    public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SAND_BILLOW = PARTICLES.register("sand_billow",
            () -> new net.minecraft.core.particles.SimpleParticleType(true));
    /** The sandstorm's grit: small flecks filling out its body, seen from afar. */
    public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SAND_GRIT = PARTICLES.register("sand_grit",
            () -> new net.minecraft.core.particles.SimpleParticleType(true));
    /** The sandstorm's wind: quick short streaks of grit. */
    public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SAND_GUST = PARTICLES.register("sand_gust",
            () -> new net.minecraft.core.particles.SimpleParticleType(true));
    /** The sandstorm core's blue flames, seen by whoever wears the enchanted necklace. */
    public static final RegistryObject<net.minecraft.core.particles.SimpleParticleType> SAND_CORE_FLAME = PARTICLES.register("sand_core_flame",
            () -> new net.minecraft.core.particles.SimpleParticleType(true));
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Quicreate.MODID);
    /** The roaming sand cloud of the hoodoo fields. */
    public static final RegistryObject<net.minecraft.world.entity.EntityType<SandstormEntity>> SANDSTORM = ENTITIES.register("sandstorm",
            () -> net.minecraft.world.entity.EntityType.Builder.<SandstormEntity>of(SandstormEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(2F, 2F).clientTrackingRange(12).updateInterval(2).fireImmune().noSave().build("sandstorm"));

    public static final RegistryObject<net.minecraft.world.level.levelgen.structure.StructureType<SunkenStructure>> SUNKEN = STRUCTURE_TYPES.register("sunken",
            () -> (net.minecraft.world.level.levelgen.structure.StructureType<SunkenStructure>) () -> SunkenStructure.CODEC);
    public static final RegistryObject<net.minecraft.world.level.levelgen.structure.StructureType<OutsideHoodooStructure>> OUTSIDE_HOODOO = STRUCTURE_TYPES.register("outside_hoodoo",
            () -> (net.minecraft.world.level.levelgen.structure.StructureType<OutsideHoodooStructure>) () -> OutsideHoodooStructure.CODEC);
    /** Wraps Venus structures so none generates on a volcano. */
    public static final RegistryObject<net.minecraft.world.level.levelgen.structure.StructureType<OutsideVolcanoStructure>> OUTSIDE_VOLCANO = STRUCTURE_TYPES.register("outside_volcano",
            () -> (net.minecraft.world.level.levelgen.structure.StructureType<OutsideVolcanoStructure>) () -> OutsideVolcanoStructure.CODEC);
    public static final RegistryObject<CappedFeature> CAPPED = FEATURES.register("capped", () -> new CappedFeature(CappedFeature.Config.CODEC));
    public static final RegistryObject<HoodooCleanupFeature> HOODOO_CLEANUP = FEATURES.register("hoodoo_cleanup",
            () -> new HoodooCleanupFeature(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    private CaveContent() {
    }

    public static void register(IEventBus modBus) {
        if (ModList.get().isLoaded("create_new_age")) NeodymiumContent.register();
        if (ModList.get().isLoaded("ad_astra")) {
            HazheatSuit.register();
            PlanetGravity.register();
        }
        MarsSandstone.register();
        PlanetOres.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        FEATURES.register(modBus);
        PROCESSORS.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        ENTITIES.register(modBus);
        PARTICLES.register(modBus);
        modBus.addListener(CaveContent::setup);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(GalenaLight::brightens);
        if (ModList.get().isLoaded("create") && ModList.get().isLoaded("alexscaves")) {
            event.enqueueWork(CaveHeat::register);
        }
    }
}
