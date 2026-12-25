package IGoByJake.quicreate.fabricator;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Circuit Fabricator: a one-block circuit tester-looking machine that runs a Create sequenced assembly by itself.
 * Put one finished circuit in its example slot (any item in {@link #CIRCUITS}, never used up); it finds the sequenced
 * assembly recipe that makes it (see {@link FabricatorPlan}) and asks for exactly that recipe's materials, one slot
 * each, up to a stack. With everything for one item there and FE in it, it takes the materials and works through
 * every step of the recipe, {@link CircuitFabricatorBlockEntity#STEP_TICKS} each (15 s), using
 * {@link CircuitFabricatorBlockEntity#FE_PER_TICK} FE a tick. The item being built sits on its shelf and the press
 * comes down onto it at the end of each step; its lights blink while it works. No fluid steps.
 * <p>Automation: funnels/hoppers put materials into the slot they belong in and take finished items out.
 * JEI lists it on Create's sequenced assembly pages.
 */
public final class FabricatorContent {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Quicreate.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Quicreate.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Quicreate.MODID);

    /** What the fabricator may make: the finished items whose sequenced assembly it runs. */
    public static final TagKey<Item> CIRCUITS = ItemTags.create(new ResourceLocation(Quicreate.MODID, "circuits"));

    public static final RegistryObject<Block> FABRICATOR = BLOCKS.register("circuit_fabricator",
            () -> new CircuitFabricatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(3F, 6F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> FABRICATOR_ITEM = ITEMS.register("circuit_fabricator",
            () -> new BlockItem(FABRICATOR.get(), new Item.Properties()) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,
                                            java.util.List<net.minecraft.network.chat.Component> tips, net.minecraft.world.item.TooltipFlag flag) {
                    tips.add(net.minecraft.network.chat.Component.translatable("tooltip.quicreate.circuit_fabricator").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<CircuitFabricatorBlockEntity>> FABRICATOR_BE = BLOCK_ENTITIES.register("circuit_fabricator",
            () -> BlockEntityType.Builder.of(CircuitFabricatorBlockEntity::new, FABRICATOR.get()).build(null));
    public static final RegistryObject<MenuType<CircuitFabricatorMenu>> FABRICATOR_MENU = MENUS.register("circuit_fabricator",
            () -> IForgeMenuType.create(CircuitFabricatorMenu::client));

    private FabricatorContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        // Recipes or tags changed: work the plans out again.
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> FabricatorPlan.invalidate());
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> FabricatorPlan.invalidate());
        // (Client recipe updates: FabricatorClient.)
    }
}
