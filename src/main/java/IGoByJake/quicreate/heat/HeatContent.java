package IGoByJake.quicreate.heat;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Void Heat Pump: New Age's heat over Create Utilities' frequencies. Only with both of them. */
public final class HeatContent {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Quicreate.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Quicreate.MODID);

    public static RegistryObject<Block> PUMP;
    public static RegistryObject<BlockEntityType<VoidHeatPumpBlockEntity>> PUMP_BE;

    private HeatContent() {
    }

    public static boolean present() {
        return ModList.get().isLoaded("create") && ModList.get().isLoaded("create_new_age") && ModList.get().isLoaded("createutilities");
    }

    @SuppressWarnings("DataFlowIssue")
    public static void register(IEventBus modBus) {
        PUMP = BLOCKS.register("void_heat_pump", () -> new VoidHeatPumpBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_CYAN).strength(3F, 6F).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK).noOcclusion()
                .lightLevel(s -> s.getValue(VoidHeatPumpBlock.HEAT) * 3)));
        ITEMS.register("void_heat_pump", () -> new BlockItem(PUMP.get(), new Item.Properties()));
        PUMP_BE = BLOCK_ENTITIES.register("void_heat_pump", () -> BlockEntityType.Builder.of((p, s) -> new VoidHeatPumpBlockEntity(PUMP_BE.get(), p, s), PUMP.get()).build(null));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
