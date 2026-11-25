package IGoByJake.quicreate.teleport;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Teleporter Node: a powered block that sends you to any other node on its network, in any dimension, so planets
 * don't need rockets once a node is there. Its network is a Create Utilities void link (two frequency items plus
 * the owner slot: private nodes only link to their owner's nodes), so it needs Create Utilities and is only
 * registered with it installed. Holds {@link TeleporterNodeBlockEntity#CAPACITY} FE; each teleport takes
 * {@link TeleporterNodeBlockEntity#COST} from the node you leave from. Recipe and tech age: still to come (Jake).
 */
public final class TeleportContent {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Quicreate.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Quicreate.MODID);

    public static RegistryObject<Block> NODE;
    public static RegistryObject<Item> NODE_ITEM;
    public static RegistryObject<BlockEntityType<TeleporterNodeBlockEntity>> NODE_BE;

    private TeleportContent() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded("createutilities");
    }

    @SuppressWarnings("DataFlowIssue")
    public static void register(IEventBus modBus) {
        if (!loaded()) return;
        NODE = BLOCKS.register("teleporter_node", () -> new TeleporterNodeBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_CYAN).strength(3F, 6F).sound(SoundType.NETHERITE_BLOCK).noOcclusion()
                .lightLevel(s -> 6)));
        NODE_ITEM = ITEMS.register("teleporter_node", () -> new BlockItem(NODE.get(), new Item.Properties()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                        java.util.List<net.minecraft.network.chat.Component> tips, net.minecraft.world.item.TooltipFlag flag) {
                tips.add(net.minecraft.network.chat.Component.translatable("tooltip.quicreate.teleporter_node").withStyle(net.minecraft.ChatFormatting.GRAY));
                var tag = net.minecraft.world.item.BlockItem.getBlockEntityData(stack);
                if (tag != null && tag.getInt("Energy") > 0)
                    tips.add(net.minecraft.network.chat.Component.translatable("goggles.quicreate.teleporter.energy",
                            TeleportNetwork.fe(tag.getInt("Energy")), TeleportNetwork.fe(TeleporterNodeBlockEntity.CAPACITY)).withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
            }
        });
        NODE_BE = BLOCK_ENTITIES.register("teleporter_node",
                () -> BlockEntityType.Builder.of((pos, state) -> new TeleporterNodeBlockEntity(NODE_BE.get(), pos, state), NODE.get()).build(null));
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TeleportNetwork.register();
    }
}
