package IGoByJake.quicreate.satchel;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Satchels: bags that open straight from the hand.
 * <ul>
 *   <li>{@code quicreate:hide_satchel}: 11 x 9 slots kept on the item, for anything at all.</li>
 *   <li>{@code quicreate:void_satchel}: opens a Create Utilities Void Chest network. Its two frequency
 *   items (and public/private, like a Void Chest's owner slot) are set inside its own menu. Only with
 *   Create Utilities installed.</li>
 * </ul>
 */
public final class SatchelContent {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Quicreate.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Quicreate.MODID);

    public static final RegistryObject<Item> HIDE_SATCHEL = ITEMS.register("hide_satchel",
            () -> new HideSatchelItem(new Item.Properties().stacksTo(1)));
    public static RegistryObject<Item> VOID_SATCHEL;

    public static final RegistryObject<MenuType<HideSatchelMenu>> HIDE_SATCHEL_MENU = MENUS.register("hide_satchel",
            () -> IForgeMenuType.create(HideSatchelMenu::client));
    public static final RegistryObject<MenuType<VoidSatchelMenu>> VOID_SATCHEL_MENU = MENUS.register("void_satchel",
            () -> IForgeMenuType.create(VoidSatchelMenu::client));

    private SatchelContent() {
    }

    public static boolean voidLoaded() {
        return ModList.get().isLoaded("createutilities");
    }

    public static void register(IEventBus modBus) {
        if (voidLoaded()) {
            VOID_SATCHEL = ITEMS.register("void_satchel",
                    () -> new VoidSatchelItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
        }
        ITEMS.register(modBus);
        MENUS.register(modBus);
    }
}
