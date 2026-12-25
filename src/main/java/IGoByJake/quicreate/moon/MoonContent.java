package IGoByJake.quicreate.moon;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The Moon Temple's own pieces:
 * <ul>
 *   <li>{@code quicreate:ender_web}: the membrane over the way down; only blades in {@code #quicreate:cuts_ender_web} cut it.</li>
 *   <li>{@code quicreate:phase_block}: a platform that comes and goes with the world clock (4 phases, 2 beats on, 2 off).</li>
 *   <li>{@code quicreate:lunar_nest}: hidden under the temple hall; now and then sends up an Endermaptera.</li>
 *   <li>{@code quicreate:lunar_slab}: a floating moon stone platform that bobs or circles, carrying whoever stands on it.</li>
 * </ul>
 */
public final class MoonContent {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Quicreate.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Quicreate.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Quicreate.MODID);

    /** Blades that cut the Ender Web. */
    public static final TagKey<Item> CUTS_ENDER_WEB = TagKey.create(Registries.ITEM, new ResourceLocation(Quicreate.MODID, "cuts_ender_web"));

    public static final RegistryObject<Block> ENDER_WEB = BLOCKS.register("ender_web", () -> new EnderWebBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_MAGENTA).strength(50.0F, 3600000.0F).noOcclusion().sound(SoundType.WOOL)
            .lightLevel(s -> 4).pushReaction(PushReaction.BLOCK).noLootTable()));
    public static final RegistryObject<Item> ENDER_WEB_ITEM = ITEMS.register("ender_web", () -> new BlockItem(ENDER_WEB.get(), new Item.Properties()));

    public static final RegistryObject<Block> PHASE_BLOCK = BLOCKS.register("phase_block", () -> new PhaseBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND).strength(-1.0F, 3600000.0F).noOcclusion().sound(SoundType.STONE)
            .lightLevel(s -> s.getValue(PhaseBlock.SOLID) ? 6 : 2).pushReaction(PushReaction.BLOCK).noLootTable()
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Item> PHASE_BLOCK_ITEM = ITEMS.register("phase_block", () -> new BlockItem(PHASE_BLOCK.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<PhaseBlockEntity>> PHASE_BLOCK_BE = BLOCK_ENTITIES.register("phase_block",
            () -> BlockEntityType.Builder.of(PhaseBlockEntity::new, PHASE_BLOCK.get()).build(null));

    public static final RegistryObject<Block> LUNAR_NEST = BLOCKS.register("lunar_nest", () -> new LunarNestBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND).strength(-1.0F, 3600000.0F).sound(SoundType.STONE).noLootTable()));
    public static final RegistryObject<Item> LUNAR_NEST_ITEM = ITEMS.register("lunar_nest", () -> new BlockItem(LUNAR_NEST.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<LunarNestBlockEntity>> LUNAR_NEST_BE = BLOCK_ENTITIES.register("lunar_nest",
            () -> BlockEntityType.Builder.of(LunarNestBlockEntity::new, LUNAR_NEST.get()).build(null));

    public static final RegistryObject<EntityType<LunarSlabEntity>> LUNAR_SLAB = ENTITIES.register("lunar_slab",
            () -> EntityType.Builder.<LunarSlabEntity>of(LunarSlabEntity::new, MobCategory.MISC)
                    .sized(3.0F, 0.5F).clientTrackingRange(10).updateInterval(20).fireImmune().build("lunar_slab"));

    private MoonContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
    }
}
