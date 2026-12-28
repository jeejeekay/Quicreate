package IGoByJake.quicreate.boss.trinket;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;

/** Something a boss leaves behind that does one thing, always, as long as it is worn (Curios slots). What it does is in {@link Trinkets}. */
public class TrinketItem extends Item {
    /** Without Curios it is only something to look at, but the game still starts. */
    public static Item make() {
        return ModList.get().isLoaded("curios") ? Worn.worn(false) : new TrinketItem();
    }

    /** One that is held up and used, in either hand; it goes on the head as well, but only by putting it there. */
    public static Item held() {
        return ModList.get().isLoaded("curios") ? Worn.worn(true) : new TrinketItem(true);
    }

    protected final boolean isHeld() {
        return held;
    }

    /** Does something while the use key is held down. */
    private final boolean held;

    protected TrinketItem() {
        this(false);
    }

    protected TrinketItem(boolean held) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
        this.held = held;
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (!held) return super.use(level, player, hand);
        player.startUsingItem(hand);
        return net.minecraft.world.InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return held ? 72000 : 0;
    }

    @Override
    public net.minecraft.world.item.UseAnim getUseAnimation(ItemStack stack) {
        return held ? net.minecraft.world.item.UseAnim.BOW : net.minecraft.world.item.UseAnim.NONE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.BLUE));
    }

    /** A click with it in the hand puts it on. A class of its own, so that Curios is only touched when it is there. */
    private static final class Worn extends TrinketItem implements ICurioItem {
        private Worn(boolean held) {
            super(held);
        }

        static Item worn(boolean held) {
            return new Worn(held);
        }

        @Override
        public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
            return !isHeld();
        }
    }
}
