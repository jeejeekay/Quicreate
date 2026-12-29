package IGoByJake.quicreate.satchel;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Right-click: opens the 11 x 9 slots stored on this satchel.
 * <p>
 * Satchels in satchels in satchels get big, and an item too big for one network message throws its owner out of the world for good.
 * So players' games are not sent the contents of a very full satchel (the screen gets its slots anyway), only a number they are kept
 * under here, for the creative inventory, which sends its items back as it knows them.
 */
public class HideSatchelItem extends Item {

    public HideSatchelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            NetworkHooks.openScreen(sp, new SimpleMenuProvider((id, inv, p) -> new HideSatchelMenu(id, inv, hand), stack.getHoverName()), buf -> buf.writeEnum(hand));
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.6F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static final String ITEMS = "Items", AWAY = "ItemsAway";
    private static final int MOST_SENT = 100_000;
    private static final Map<Integer, Tag> SENT = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Tag> eldest) {
            return size() > 128;
        }
    });

    @Override
    public @Nullable CompoundTag getShareTag(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ITEMS) || tag.get(ITEMS).sizeInBytes() < MOST_SENT) return tag;
        CompoundTag small = new CompoundTag();
        for (String key : tag.getAllKeys()) if (!key.equals(ITEMS)) small.put(key, tag.get(key));
        int number = tag.get(ITEMS).hashCode();
        SENT.computeIfAbsent(number, n -> tag.get(ITEMS).copy());
        small.putInt(AWAY, number);
        return small;
    }

    /** Server: a satchel that came back from the creative inventory gets its contents back. */
    static void refill(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(AWAY)) return;
        Tag items = SENT.get(tag.getInt(AWAY));
        if (items != null && !tag.contains(ITEMS)) tag.put(ITEMS, items.copy());
        tag.remove(AWAY);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean held) {
        if (!level.isClientSide) refill(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.quicreate.hide_satchel").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
