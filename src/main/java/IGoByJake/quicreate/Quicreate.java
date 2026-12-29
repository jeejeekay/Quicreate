package IGoByJake.quicreate;

import IGoByJake.quicreate.advancement.QuicreateTriggers;
import IGoByJake.quicreate.command.ShapeCommand;
import IGoByJake.quicreate.worldgen.QuicreateWorldgen;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Quicreate.MODID)
public class Quicreate {

  public static final String MODID = "quicreate";
  public static final Logger LOGGER = LogManager.getLogger();


  public Quicreate() {
    IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
    ModRegistry.register(modEventBus);
    // The Quicreate creative tab (every Quicreate item, Ancient Gilded Sword icon)
    QuicreateTab.register(modEventBus);
    QuicreateWorldgen.register(modEventBus);
    QuicreateContent.register(modEventBus);
    // Alex's Caves on the planets: Echo Relay, Acid Flakes, Venus sinkholes, Thornwood swaps, cave heat
    IGoByJake.quicreate.caves.CaveContent.register(modEventBus);
    IGoByJake.quicreate.moon.MoonContent.register(modEventBus);
    IGoByJake.quicreate.moon.MoonStructures.register(modEventBus);
    IGoByJake.quicreate.satchel.SatchelContent.register(modEventBus);
    // Teleporter Node: Create Utilities void-link network, FE-powered, any dimension (only with Create Utilities)
    IGoByJake.quicreate.teleport.TeleportContent.register(modEventBus);
    // Circuit Fabricator: runs a Create sequenced assembly for anything in #quicreate:circuits, FE-powered
    IGoByJake.quicreate.fabricator.FabricatorContent.register(modEventBus);
    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
            () -> () -> IGoByJake.quicreate.client.CaveClient.init(modEventBus));
    // The bosses, their lairs and what comes with them
    IGoByJake.quicreate.boss.Bosses.register(modEventBus);
    // Quicreate omelettes (amethyst crab, blessed crab, moon cheese)
    IGoByJake.quicreate.food.QuicreateFoods.register(modEventBus);
    // guide book progress: the "quicreate:has_items" advancement trigger
    QuicreateTriggers.init(modEventBus);
    // Netherite space suit dive: client -> server message
    IGoByJake.quicreate.dive.DiveNetwork.register();
    // Andesite Extruder: only with Create: Mechanical Extruder present (its classes are loaded only then)
    if (ModList.get().isLoaded("create_mechanical_extruder")) {
      IGoByJake.quicreate.extruder.AndesiteExtruder.register(modEventBus);
    }
    MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> ShapeCommand.register(event.getDispatcher()));
    // The obsidian rod and its bobber moved to Ore Fish Farm, which later dropped its Lava Rod for the Obsidian Sinker
    // tackle: old rods in worlds just disappear.
    MinecraftForge.EVENT_BUS.addListener(Quicreate::remapMoved);
    ConfigManager.register();
    if (ModList.get().isLoaded("createutilities")) {
        MinecraftForge.EVENT_BUS.addListener(IGoByJake.quicreate.planet.VoidFlow::tick);
        MinecraftForge.EVENT_BUS.addListener(IGoByJake.quicreate.planet.VoidSpin::tick);
    }
    modEventBus.addListener(this::addCreative);
    FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setupClient);
  }

  private void addCreative(BuildCreativeModeTabContentsEvent event){
    if(event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS){
      for (var list : java.util.List.of(IGoByJake.quicreate.food.QuicreateFoods.CRAB_OMELETTE,
              IGoByJake.quicreate.food.QuicreateFoods.BLESSED_CRAB_OMELETTE, IGoByJake.quicreate.food.QuicreateFoods.MOON_CHEESE_OMELETTE)) {
        event.accept(list.get(0));
      }
    }
    if(event.getTabKey() == CreativeModeTabs.INGREDIENTS){
      event.accept(ModRegistry.CREATIVE_ALLOY);
      event.accept(ModRegistry.CREATIVE_SHEET);
      event.accept(ModRegistry.ENDERITE_INGOT);

      event.accept(ModRegistry.CREATIVE_CASING);

      event.accept(ModRegistry.EMERALD_CIRCUIT);
      //event.accept(ModRegistry.ETRIUM_CIRCUIT);
      event.accept(ModRegistry.AMETHYST_CIRCUIT);
      event.accept(ModRegistry.ANCIENT_METAL_CIRCUIT);

      event.accept(ModRegistry.INCOMPLETE_COPPER_CIRCUIT);
      event.accept(ModRegistry.INCOMPLETE_EMERALD_CIRCUIT);
      //event.accept(ModRegistry.INCOMPLETE_ETRIUM_CIRCUIT);
      event.accept(ModRegistry.INCOMPLETE_AMETHYST_CIRCUIT);
      event.accept(ModRegistry.INCOMPLETE_ANCIENT_METAL_CIRCUIT);

      //event.accept(ModRegistry.ETRIUM_WAFER);
      event.accept(ModRegistry.EMERALD_WAFER);
      event.accept(ModRegistry.AMETHYST_WAFER);
      event.accept(ModRegistry.ANCIENT_METAL_WAFER);

      event.accept(ModRegistry.MAPTERA_RAZOR_SWORD);
      event.accept(ModRegistry.ANCIENT_GILDED_SWORD);
      event.accept(ModRegistry.PLATINUM_MASTER_SWORD);
    }
    if(event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS){
      event.accept(IGoByJake.quicreate.moon.MoonContent.ENDER_WEB_ITEM);
      event.accept(IGoByJake.quicreate.moon.MoonContent.PHASE_BLOCK_ITEM);
      event.accept(IGoByJake.quicreate.moon.MoonContent.LUNAR_NEST_ITEM);
    }
    if(event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES){
      event.accept(ModRegistry.LIGHT_KELPY_BALL);
      event.accept(ModRegistry.MEDIUM_KELPY_BALL);
      event.accept(ModRegistry.HEAVY_KELPY_BALL);
    }
  }

  private void setup(final FMLCommonSetupEvent event) {
    //    MinecraftForge.EVENT_BUS.register(new WhateverEvents()); 
  }

  private void setupClient(final FMLClientSetupEvent event) {
    //for client side only setup
  }

  private static void remapMoved(net.minecraftforge.registries.MissingMappingsEvent event) {
    for (var m : event.getMappings(net.minecraftforge.registries.ForgeRegistries.Keys.ITEMS, MODID)) {
      if (m.getKey().getPath().equals("obsidian_fishing_rod")) m.ignore();
      if (m.getKey().getPath().equals("moonshear_spawn_egg")) m.remap(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(MODID, "cratershear_spawn_egg")));
      if (m.getKey().getPath().equals("air_shell")) m.remap(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(MODID, "oxsorption_plate")));
      // Quicreate's own brass/desh/ostrum rods were removed (2026-12-20); Ore Fish Farm's tackle takes their place.
      if (m.getKey().getPath().endsWith("_fishing_rod")) m.ignore();
      // The two windings of the Neodymium Generator Coil were removed (2026-12-28): New Age's diamond wire takes their place.
      if (m.getKey().getPath().endsWith("_winding")) {
        var wire = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("create_new_age", "overcharged_diamond_wire"));
        if (wire == null || wire == net.minecraft.world.item.Items.AIR) m.ignore();
        else m.remap(wire);
      }
    }
    for (var m : event.getMappings(net.minecraftforge.registries.ForgeRegistries.Keys.ENTITY_TYPES, MODID)) {
      if (m.getKey().getPath().equals("lava_fishing_hook")) m.ignore();
      if (m.getKey().getPath().equals("moonshear")) m.remap(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(MODID, "cratershear")));
    }
  }
}
