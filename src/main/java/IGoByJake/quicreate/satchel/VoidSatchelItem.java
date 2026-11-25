package IGoByJake.quicreate.satchel;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Right-click: opens the Void Chest network set in the satchel. Its menu sets the network. */
public class VoidSatchelItem extends Item {

    public VoidSatchelItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            NetworkHooks.openScreen(sp, new SimpleMenuProvider((id, inv, p) -> new VoidSatchelMenu(id, inv, hand), stack.getHoverName()),
                    buf -> buf.writeEnum(hand));
            level.playSound(null, player.blockPosition(), SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.quicreate.void_satchel").withStyle(ChatFormatting.GRAY));
        ItemStack a = VoidSatchelMenu.frequency(stack, 0), b = VoidSatchelMenu.frequency(stack, 1);
        if (!a.isEmpty() || !b.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.quicreate.void_satchel.frequency",
                    a.isEmpty() ? Component.literal("-") : a.getHoverName(), b.isEmpty() ? Component.literal("-") : b.getHoverName())
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (VoidSatchelMenu.isPrivate(stack)) tooltip.add(Component.translatable("tooltip.quicreate.void_satchel.private").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
