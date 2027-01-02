package IGoByJake.quicreate.turbine;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Rocket Turbine: burns Ad Astra's rocket fuel for rotation (Create) and gives off heat (Create: New Age). Only with both of them. */
public final class TurbineContent {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Quicreate.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Quicreate.MODID);

    public static RegistryObject<Block> TURBINE;
    public static RegistryObject<BlockEntityType<TurbineBlockEntity>> TURBINE_BE;
    public static RegistryObject<BlockEntityType<TurbineFuelBlockEntity>> FUEL_BE;
    public static RegistryObject<BlockEntityType<TurbineHeatBlockEntity>> HEAT_BE;

    private TurbineContent() {
    }

    public static boolean present() {
        return ModList.get().isLoaded("create") && ModList.get().isLoaded("create_new_age") && ModList.get().isLoaded("ad_astra");
    }

    @SuppressWarnings("DataFlowIssue")
    public static void register(IEventBus modBus) {
        TURBINE = BLOCKS.register("rocket_turbine", () -> new TurbineBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                .mapColor(MapColor.CRIMSON_NYLIUM).noOcclusion().pushReaction(PushReaction.BLOCK)
                .lightLevel(s -> s.getValue(TurbineBlock.LIT) ? 13 : 0)
                .isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
        ITEMS.register("rocket_turbine", () -> new BlockItem(TURBINE.get(), new Item.Properties()));
        TURBINE_BE = BLOCK_ENTITIES.register("rocket_turbine", () -> BlockEntityType.Builder.of((p, s) -> new TurbineBlockEntity(TURBINE_BE.get(), p, s), TURBINE.get()).build(null));
        FUEL_BE = BLOCK_ENTITIES.register("rocket_turbine_fuel", () -> BlockEntityType.Builder.of(TurbineFuelBlockEntity::new, TURBINE.get()).build(null));
        HEAT_BE = BLOCK_ENTITIES.register("rocket_turbine_heat", () -> BlockEntityType.Builder.of(TurbineHeatBlockEntity::new, TURBINE.get()).build(null));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
