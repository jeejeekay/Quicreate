package IGoByJake.quicreate.caves;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Enchanted Necklace of the Desert: the necklace that wakes the Ancient Remnant, dropped again (enchanted)
 * when it dies. Worn as a necklace trinket, it shows each Cursed Sandstorm's burning core and lets you capture
 * storms in glass bottles (see CaveEvents#onBottleStorm).
 */
public class EnchantedNecklaceItem extends Item {

    public EnchantedNecklaceItem(Properties props) {
        super(props);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.quicreate.enchanted_necklace_of_the_desert.desc").withStyle(ChatFormatting.GRAY));
    }
}
