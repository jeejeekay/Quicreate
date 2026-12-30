package IGoByJake.quicreate.boss;

import IGoByJake.quicreate.boss.block.BoneGateBlock;
import IGoByJake.quicreate.boss.block.HoardBlock;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.entity.Critter;
import IGoByJake.quicreate.boss.entity.Field;
import IGoByJake.quicreate.boss.entity.GroundSpike;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.entity.Prop;
import IGoByJake.quicreate.boss.entity.Ray;
import IGoByJake.quicreate.boss.entity.Shot;
import IGoByJake.quicreate.boss.fossil.FacePiece;
import IGoByJake.quicreate.boss.fossil.FossilBoss;
import IGoByJake.quicreate.boss.mars.DireMole;
import IGoByJake.quicreate.boss.venus.Toxolotl;
import IGoByJake.quicreate.boss.mercury.Ram;
import IGoByJake.quicreate.boss.moon.CrescentRay;
import IGoByJake.quicreate.boss.moon.Cratershear;
import IGoByJake.quicreate.boss.earth.Driftback;
import IGoByJake.quicreate.boss.earth.Wreckhermit;
import IGoByJake.quicreate.boss.rat.RatKing;
import IGoByJake.quicreate.boss.rat.RatTrades;
import IGoByJake.quicreate.boss.rat.SculkRat;
import IGoByJake.quicreate.boss.dredge.SlagGlob;
import IGoByJake.quicreate.boss.dredge.Dredge;
import IGoByJake.quicreate.boss.world.ArenaCommand;
import IGoByJake.quicreate.boss.world.ArenaPiece;
import IGoByJake.quicreate.boss.world.ArenaStructure;
import IGoByJake.quicreate.boss.world.Isles;
import IGoByJake.quicreate.boss.world.LairBelowStructure;
import IGoByJake.quicreate.boss.world.ShaftPiece;
import IGoByJake.quicreate.boss.world.SmallIsle;
import IGoByJake.quicreate.boss.world.WayPiece;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** The bosses: what they are made of, and how they are entered into the game. How to make another: tools/bosses/MAKING-A-BOSS.md. */
public final class Bosses {
    public static final String MODID = IGoByJake.quicreate.Quicreate.MODID;

    /** What a boss's blows go past: bosses, everything of theirs, and what other mods' creatures they call. */
    public static final TagKey<EntityType<?>> SPARED = TagKey.create(Registries.ENTITY_TYPE, id("spared_by_bosses"));
    /** What the Dredge can drill through. */
    public static final TagKey<Block> DREDGE_BREAKS = TagKey.create(Registries.BLOCK, id("dredge_breaks"));
    /** What the Captive Fossil goes through face first. */
    public static final TagKey<Block> FOSSIL_BREAKS = TagKey.create(Registries.BLOCK, id("fossil_breaks"));
    /** What falls apart when the Rat King runs into a hoard. */
    public static final TagKey<Block> RAT_KING_BREAKS = TagKey.create(Registries.BLOCK, id("rat_king_breaks"));
    /** What he will drop everything for. */
    public static final TagKey<Block> RAT_KING_CHEESE = TagKey.create(Registries.BLOCK, id("rat_king_cheese"));

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, MODID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MODID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, MODID);

    public static final RegistryObject<Block> BONE_GATE = block("bone_gate", () -> new BoneGateBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND).strength(8.0F, 1200.0F).sound(SoundType.BONE_BLOCK).requiresCorrectToolForDrops().noOcclusion()));

    /** A rat's heap of treasures; it sounds, and shines a little, while the echo of a dead one is in it. */
    public static final RegistryObject<Block> RAT_HOARD = block("rat_hoard", () -> new HoardBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(1.5F, 6.0F).sound(SoundType.SCULK_CATALYST).lightLevel(s -> s.getValue(HoardBlock.ECHO) ? 9 : 0).noOcclusion().isValidSpawn((s, l, p, t) -> false)));

    /** Squares of light, for everything that is not solid. */
    public static final RegistryObject<Mote.Type> MOTE = PARTICLES.register("boss_mote", Mote.Type::new);
    public static final RegistryObject<IGoByJake.quicreate.boss.entity.Dizzy.Type> DIZZY = PARTICLES.register("boss_dizzy", IGoByJake.quicreate.boss.entity.Dizzy.Type::new);

    // what any of them may throw, set alight, plant or bring along
    public static final RegistryObject<EntityType<Shot>> SHOT = thing("boss_shot", Shot::new, 0.6F, 0.6F, 1);
    public static final RegistryObject<EntityType<Field>> FIELD = thing("boss_mark", Field::new, 0.5F, 0.5F, 1);
    public static final RegistryObject<EntityType<Ray>> RAY = thing("boss_beam", Ray::new, 0.5F, 0.5F, 1);
    public static final RegistryObject<EntityType<Prop>> PROP = thing("boss_prop", Prop::new, 1.5F, 1.5F, 1);
    public static final RegistryObject<EntityType<Critter>> CRITTER = mob("boss_critter", Critter::new, 0.7F, 0.7F);

    public static final RegistryObject<EntityType<FossilBoss>> CAPTIVE_FOSSIL = boss("captive_fossil", FossilBoss::new, 2.8F, 3.4F);
    public static final RegistryObject<EntityType<FacePiece>> FACE_PIECE = thing("boss_shard", FacePiece::new, 1.5F, 2.2F, 1);
    /** Spurs of sculk and ribs. */
    public static final RegistryObject<EntityType<GroundSpike>> GROUND_SPIKE = thing("boss_spike", GroundSpike::new, 0.9F, 1.8F, 20);
    public static final RegistryObject<EntityType<RatKing>> RAT_KING = boss("rat_king", RatKing::new, 2.4F, 2.6F);
    public static final RegistryObject<EntityType<SculkRat>> SCULK_RAT = mob("sculk_rat", SculkRat::new, 0.7F, 0.9F);

    public static final RegistryObject<EntityType<DireMole>> DIRE_MOLE = boss("dire_mole", DireMole::new, 2.8F, 3.4F);
    public static final RegistryObject<EntityType<Toxolotl>> TOXOLOTL = boss("toxolotl", Toxolotl::new, 2.2F, 1.4F);
    /** The same thing, half the size, loose in the caves of Venus. */
    public static final RegistryObject<EntityType<Toxolotl>> YOUNG_TOXOLOTL = ENTITIES.register("young_toxolotl", () -> EntityType.Builder.<Toxolotl>of(Toxolotl::new, MobCategory.MONSTER).sized(1.6F, 1.0F).clientTrackingRange(8).updateInterval(1).fireImmune().build("young_toxolotl"));
    public static final RegistryObject<EntityType<Ram>> FERROX_AZUR = boss("ferrox_azur", Ram::new, 1.0F, 1.4F);
    public static final RegistryObject<EntityType<Cratershear>> CRATERSHEAR = boss("cratershear", Cratershear::new, 1.8F, 2.0F);
    public static final RegistryObject<EntityType<CrescentRay>> CRESCENT_RAY = boss("crescent_ray", CrescentRay::new, 2.4F, 1.6F);
    /** A reflection of that. */
    public static final RegistryObject<EntityType<IGoByJake.quicreate.boss.moon.Mirage>> MIRAGE = thing("crescent_reflection", IGoByJake.quicreate.boss.moon.Mirage::new, 3.0F, 1.5F, 1);
    public static final RegistryObject<EntityType<Driftback>> DRIFTBACK = boss("driftback", Driftback::new, 1.0F, 1.0F);
    public static final RegistryObject<EntityType<Wreckhermit>> WRECKHERMIT = boss("wreckhermit", Wreckhermit::new, 2.8F, 2.6F);

    public static final RegistryObject<EntityType<Dredge>> DREDGE = ENTITIES.register("dredge", () ->
            EntityType.Builder.of(Dredge::new, MobCategory.MONSTER).sized(1.9F, 2.0F)
                    .clientTrackingRange(12).updateInterval(1).fireImmune().build("dredge"));
    public static final RegistryObject<EntityType<SlagGlob>> SLAG_GLOB = ENTITIES.register("boss_slag", () ->
            EntityType.Builder.<SlagGlob>of(SlagGlob::new, MobCategory.MISC).sized(0.6F, 0.6F)
                    .clientTrackingRange(8).updateInterval(2).fireImmune().build("boss_slag"));
    public static final RegistryObject<Item> RAT_KING_EGG = ITEMS.register("rat_king_spawn_egg", () -> new ForgeSpawnEggItem(RAT_KING, 0x2B2730, 0x29DFEB, new Item.Properties()));
    public static final RegistryObject<Item> SCULK_RAT_EGG = ITEMS.register("sculk_rat_spawn_egg", () -> new ForgeSpawnEggItem(SCULK_RAT, 0x3A3540, 0xB07C74, new Item.Properties()));
    public static final RegistryObject<Item> DIRE_MOLE_EGG = egg("dire_mole", DIRE_MOLE, 0x26212C, 0xEE7C84);
    public static final RegistryObject<Item> TOXOLOTL_EGG = egg("toxolotl", TOXOLOTL, 0x17241D, 0x9CFF3A);
    public static final RegistryObject<Item> YOUNG_TOXOLOTL_EGG = egg("young_toxolotl", YOUNG_TOXOLOTL, 0x21332A, 0xC2FF78);
    public static final RegistryObject<Item> FERROX_AZUR_EGG = egg("ferrox_azur", FERROX_AZUR, 0x6E2026, 0x1C387A);
    public static final RegistryObject<Item> CRATERSHEAR_EGG = egg("cratershear", CRATERSHEAR, 0xD9D6EC, 0xE05CC8);
    public static final RegistryObject<Item> CRESCENT_RAY_EGG = egg("crescent_ray", CRESCENT_RAY, 0x232A4E, 0xEAF2FF);
    public static final RegistryObject<Item> DRIFTBACK_EGG = egg("driftback", DRIFTBACK, 0x3E4446, 0xD0C9B0);
    public static final RegistryObject<Item> WRECKHERMIT_EGG = egg("wreckhermit", WRECKHERMIT, 0x54202A, 0x657A96);
    public static final RegistryObject<Item> DREDGE_EGG = ITEMS.register("dredge_spawn_egg", () -> new ForgeSpawnEggItem(DREDGE, 0x353035, 0xD0261C, new Item.Properties()));
    public static final RegistryObject<Item> FOSSIL_EGG = ITEMS.register("captive_fossil_spawn_egg", () -> new ForgeSpawnEggItem(CAPTIVE_FOSSIL, 0xCDBB97, 0xF79A35, new Item.Properties()));

    /** The Wreckhermit's small claw was an engine once, and can be one again: it goes into a first rocket in place of a steel one. */
    public static final RegistryObject<Item> ROCKET_CLAW = ITEMS.register("rocket_claw_remnant", () -> new Item(new Item.Properties().stacksTo(16)));

    // what they leave behind to wear: what each does is in trinket/Trinkets
    public static final RegistryObject<Item> CRESCENT_FIN = ITEMS.register("crescent_fin", IGoByJake.quicreate.boss.trinket.TrinketItem::make);
    public static final RegistryObject<Item> STAR_NOSE = ITEMS.register("star_nose", IGoByJake.quicreate.boss.trinket.TrinketItem::held);
    public static final RegistryObject<Item> STREAMER_GILL = ITEMS.register("streamer_gill", IGoByJake.quicreate.boss.trinket.TrinketItem::make);
    public static final RegistryObject<Item> POLE_RING = ITEMS.register("pole_ring", IGoByJake.quicreate.boss.trinket.TrinketItem::make);

    /** One edge of the Cratershear's jaws. Two of them and a little moon make the chakram. */
    public static final RegistryObject<Item> CURVED_TOOTH = ITEMS.register("curved_tooth", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> ECHO_BOW = ITEMS.register("echo_bow", IGoByJake.quicreate.boss.item.EchoBowItem::new);
    public static final RegistryObject<Item> SHEAR_EDGE = ITEMS.register("shear_edge", IGoByJake.quicreate.boss.item.ShearEdgeItem::new);
    public static final RegistryObject<Item> MOON_CHAKRAM = ITEMS.register("moon_chakram", IGoByJake.quicreate.boss.item.ChakramItem::new);
    public static final RegistryObject<EntityType<IGoByJake.quicreate.boss.entity.Chakram>> CHAKRAM = thing("moon_chakram", IGoByJake.quicreate.boss.entity.Chakram::new, 0.9F, 0.4F, 1);

    /** What the Dredge looked through. An etrionic blast furnace needs one, so nobody has more of those than they have beaten Dredges. */
    public static final RegistryObject<Item> ORE_LASER_LENS = ITEMS.register("ore_laser_lens", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE).fireResistant()));

    public static final RegistryObject<StructureType<ArenaStructure>> ARENA = STRUCTURES.register("boss_arena", () -> () -> ArenaStructure.CODEC);
    public static final RegistryObject<StructureType<LairBelowStructure>> LAIR_BELOW = STRUCTURES.register("lair_below", () -> () -> LairBelowStructure.CODEC);
    public static final RegistryObject<StructureType<Isles.Small>> SMALL_ISLE = STRUCTURES.register("small_isle", () -> () -> Isles.Small.CODEC);
    public static final RegistryObject<StructurePieceType> ARENA_PIECE = PIECES.register("boss_arena", () -> (StructurePieceType.ContextlessType) ArenaPiece::new);
    public static final RegistryObject<StructurePieceType> WAY_PIECE = PIECES.register("boss_way", () -> (StructurePieceType.ContextlessType) WayPiece::new);
    public static final RegistryObject<StructurePieceType> SHAFT_PIECE = PIECES.register("boss_shaft", () -> (StructurePieceType.ContextlessType) ShaftPiece::new);
    public static final RegistryObject<StructurePieceType> SMALL_ISLE_PIECE = PIECES.register("small_isle", () -> (StructurePieceType.ContextlessType) SmallIsle::new);
    public static final RegistryObject<StructurePlacementType<Isles.NearSpawn>> NEAR_SPAWN = PLACEMENTS.register("near_spawn", () -> () -> Isles.NearSpawn.CODEC);
    public static final RegistryObject<StructurePlacementType<Isles.Spread>> SEA_SPREAD = PLACEMENTS.register("sea_spread", () -> () -> Isles.Spread.CODEC);

    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPES = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.RECIPE_SERIALIZERS, MODID);
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeSerializer<IGoByJake.quicreate.boss.item.PlateCapacityRecipe>> PLATE_CAPACITY = RECIPES.register("plate_capacity", IGoByJake.quicreate.boss.item.PlateCapacityRecipe.Serializer::new);

    private Bosses() {
    }

    public static void register(IEventBus bus) {
        if (net.minecraftforge.fml.ModList.get().isLoaded("ad_astra")) ITEMS.register("oxsorption_plate", IGoByJake.quicreate.boss.item.OxsorptionPlateItem::new);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
        RECIPES.register(bus);
        bus.addListener(Bosses::attributes);
        bus.addListener((net.minecraftforge.event.entity.SpawnPlacementRegisterEvent e) -> e.register(YOUNG_TOXOLOTL.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, why, at, random) -> net.minecraft.world.entity.monster.Monster.checkMonsterSpawnRules(type, level, why, at, random) && !level.canSeeSky(at), net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE));
        bus.addListener((net.minecraftforge.event.entity.SpawnPlacementRegisterEvent e) -> e.register(CRESCENT_RAY.get(), net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                CrescentRay::mayCome, net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> ArenaCommand.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new RatTrades()));
        MinecraftForge.EVENT_BUS.addListener(Bosses::placed);
        MinecraftForge.EVENT_BUS.addListener(DireMole::trodden);
        MinecraftForge.EVENT_BUS.addListener(FossilBoss::softens);
        MinecraftForge.EVENT_BUS.addListener(IGoByJake.quicreate.boss.earth.Drifting::tick);
        MinecraftForge.EVENT_BUS.addListener(IGoByJake.quicreate.boss.earth.Drifting::slept);
        MinecraftForge.EVENT_BUS.addListener(Bosses::intrudes);
        MinecraftForge.EVENT_BUS.addListener(Bosses::landsAtNight);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerSpawnPhantomsEvent e) -> {
            if (e.getEntity().level() instanceof net.minecraft.server.level.ServerLevel l && IGoByJake.quicreate.boss.world.Isles.calm(l, e.getEntity().blockPosition())) e.setResult(Event.Result.DENY);
        });
        MinecraftForge.EVENT_BUS.addListener(IGoByJake.quicreate.boss.entity.Enters::tick);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(CAPTIVE_FOSSIL.get(), FossilBoss.attributes().build());
        event.put(RAT_KING.get(), RatKing.attributes().build());
        event.put(DIRE_MOLE.get(), DireMole.attributes().build());
        event.put(TOXOLOTL.get(), Toxolotl.attributes().build());
        event.put(YOUNG_TOXOLOTL.get(), Toxolotl.looseAttributes().build());
        event.put(FERROX_AZUR.get(), Ram.attributes().build());
        event.put(CRATERSHEAR.get(), Cratershear.attributes().build());
        event.put(CRESCENT_RAY.get(), CrescentRay.attributes().build());
        event.put(DRIFTBACK.get(), Driftback.attributes().build());
        event.put(WRECKHERMIT.get(), Wreckhermit.attributes().build());
        event.put(CRITTER.get(), Critter.attributes().build());
        event.put(SCULK_RAT.get(), SculkRat.attributes().build());
        event.put(DREDGE.get(), Dredge.attributes().build());
    }

    /** Nothing turns up by itself in a boss's room, even where the building over it has creatures of its own. */
    private static void intrudes(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        BlockPos at = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        var structures = event.getLevel().getLevel().structureManager();
        for (var e : structures.getAllStructuresAt(at).keySet()) if (e instanceof LairBelowStructure || e instanceof IGoByJake.quicreate.caves.OutsideHoodooStructure) {
            for (var piece : structures.getStructureAt(at, e).getPieces()) if (piece instanceof ArenaPiece && piece.getBoundingBox().isInside(at)) event.setResult(Event.Result.DENY);
        }
    }

    /** The bosses' islands at sea are quiet at night: nothing hostile turns up there by itself but the boss. */
    private static void landsAtNight(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.PATROL || !(event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy)) return;
        if (IGoByJake.quicreate.boss.world.Isles.calm(event.getLevel().getLevel(), BlockPos.containing(event.getX(), event.getY(), event.getZ()))) event.setResult(Event.Result.DENY);
    }

    /** Cheese, anywhere near him, and it is all over. */
    private static void placed(BlockEvent.EntityPlaceEvent event) {
        if (!event.getPlacedBlock().is(RAT_KING_CHEESE) || event.getLevel().isClientSide()) return;
        event.getLevel().getEntitiesOfClass(RatKing.class, new AABB(event.getPos()).inflate(40)).forEach(k -> k.offer(event.getPos()));
    }

    /** Gives a player one of this mod's advancements. */
    public static void award(ServerPlayer player, String name) {
        Advancement a = player.server.getAdvancements().getAdvancement(id("boss/" + name));
        if (a != null) player.getAdvancements().award(a, "done");
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    /** Big, seen from far off, and its place sent every tick. */
    private static <T extends PhasedBoss> RegistryObject<EntityType<T>> boss(String name, EntityType.EntityFactory<T> make, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(make, MobCategory.MONSTER).sized(width, height).clientTrackingRange(12).updateInterval(1).fireImmune().build(name));
    }

    private static <T extends Entity> RegistryObject<EntityType<T>> mob(String name, EntityType.EntityFactory<T> make, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(make, MobCategory.MONSTER).sized(width, height).clientTrackingRange(8).build(name));
    }

    /** Something a boss throws, raises or leaves lying about. It is gone when the world is saved. */
    private static <T extends Entity> RegistryObject<EntityType<T>> thing(String name, EntityType.EntityFactory<T> make, float width, float height, int every) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(make, MobCategory.MISC).sized(width, height).clientTrackingRange(8).updateInterval(every).noSave().fireImmune().build(name));
    }

    private static RegistryObject<Item> egg(String name, Supplier<? extends EntityType<? extends net.minecraft.world.entity.Mob>> of, int dark, int light) {
        return ITEMS.register(name + "_spawn_egg", () -> new ForgeSpawnEggItem(of, dark, light, new Item.Properties()));
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> make) {
        RegistryObject<Block> block = BLOCKS.register(name, make);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
