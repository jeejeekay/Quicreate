package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.registries.RegistryObject;

/** Hazheat Space Suit pieces. Registered only with Ad Astra installed. */
public final class HazheatSuit {

    public static final ResourceLocation TEXTURE = new ResourceLocation(Quicreate.MODID, "textures/entity/armor/hazheat_space_suit.png");

    public static RegistryObject<Item> HELMET;
    public static RegistryObject<Item> SUIT;
    public static RegistryObject<Item> PANTS;
    public static RegistryObject<Item> BOOTS;

    private HazheatSuit() {
    }

    static void register() {
        HELMET = CaveContent.ITEMS.register("hazheat_space_helmet", () -> new HazheatSuitItem(ArmorItem.Type.HELMET, new Item.Properties()));
        SUIT = CaveContent.ITEMS.register("hazheat_space_suit", () -> new HazheatSuitItem(ArmorItem.Type.CHESTPLATE, new Item.Properties()));
        PANTS = CaveContent.ITEMS.register("hazheat_space_pants", () -> new HazheatSuitItem(ArmorItem.Type.LEGGINGS, new Item.Properties()));
        BOOTS = CaveContent.ITEMS.register("hazheat_space_boots", () -> new HazheatSuitItem(ArmorItem.Type.BOOTS, new Item.Properties()));
    }

    /** The client half (the worn model) lives in a client-only class. */
    static IClientItemExtensions clientExtensions() {
        return DistExecutor.unsafeCallWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> IGoByJake.quicreate.client.HazheatSuitModel.EXTENSIONS);
    }
}
