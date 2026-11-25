package IGoByJake.quicreate.caves;

import earth.terrarium.adastra.common.items.armor.SpaceSuitItem;
import earth.terrarium.adastra.common.items.armor.materials.NetheriteSpaceSuitMaterial;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * Hazheat Space Suit: Ad Astra's netherite space suit (air, heat, the same armour and oxygen tank) that
 * also keeps out all radiation (Alex's Caves irradiation and New Age reactor radiation) and powder-snow
 * freezing, and lets its wearer see through lava, powder snow and other thick liquids. It has no dive
 * and no jets. Its pieces are in the netherite space suit tags, so Ad Astra treats it as one.
 */
public class HazheatSuitItem extends SpaceSuitItem {

    /** Oxygen tank in the torso only, the same as the netherite space suit's; the other pieces hold none. */
    static final long TANK = 2000;

    public HazheatSuitItem(ArmorItem.Type type, Properties properties) {
        super(NetheriteSpaceSuitMaterial.MATERIAL, type, type == ArmorItem.Type.CHESTPLATE ? TANK : 0, properties.fireResistant());
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return HazheatSuit.TEXTURE.toString();
    }

    /**
     * Only the torso has an oxygen tank, so only the torso shows the oxygen line. The helmet, pants and boots
     * hold none, and Ad Astra's own tooltip would show them as "0 / 0" oxygen.
     */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.tankSize > 0) super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public int getColor(ItemStack stack) {
        return 0xFFFFFF;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(HazheatSuit.clientExtensions());
    }
}
