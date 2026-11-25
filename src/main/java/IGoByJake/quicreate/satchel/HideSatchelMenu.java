package IGoByJake.quicreate.satchel;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/**
 * The Hide Satchel's screen: vanilla's 3-row chest screen over the satchel's own items. The satchel in
 * hand is locked while open, and satchels and shulker boxes can't go inside.
 */
public class HideSatchelMenu extends ChestMenu {

    private static final int SIZE = 27;
    private final int lockedSlot;

    public HideSatchelMenu(int id, Inventory inv, InteractionHand hand) {
        super(MenuType.GENERIC_9x3, id, inv, new Bag(inv.player.getItemInHand(hand), inv.player), 3);
        this.lockedSlot = hand == InteractionHand.MAIN_HAND ? SIZE + 27 + inv.selected : -1;
    }

    /** Things that may go into a satchel. */
    public static boolean allowed(ItemStack stack) {
        if (stack.isEmpty()) return true;
        if (stack.getItem() instanceof HideSatchelItem || stack.getItem() instanceof VoidSatchelItem) return false;
        if (stack.getItem() instanceof BlockItem b && b.getBlock() instanceof ShulkerBoxBlock) return false;
        return stack.getItem().canFitInsideContainerItems();
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId == this.lockedSlot && this.lockedSlot >= 0) return;
        if (type == ClickType.SWAP) {
            if (this.lockedSlot >= 0 && button == this.lockedSlot - SIZE - 27) return;
            if (slotId >= 0 && slotId < SIZE && !allowed(player.getInventory().getItem(button))) return;
        }
        if (type == ClickType.QUICK_CRAFT && !allowed(getCarried())) return;
        if (slotId >= 0 && slotId < SIZE && !allowed(getCarried())) return;
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index >= SIZE && !allowed(this.slots.get(index).getItem())) return ItemStack.EMPTY;
        return super.quickMoveStack(player, index);
    }

    /** The satchel's items, saved back onto the satchel whenever they change. */
    static final class Bag extends SimpleContainer {
        private final ItemStack bag;
        private final Player player;

        Bag(ItemStack bag, Player player) {
            super(SIZE);
            this.bag = bag;
            this.player = player;
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            CompoundTag tag = bag.getTag();
            if (tag != null) ContainerHelper.loadAllItems(tag, items);
            for (int i = 0; i < SIZE; i++) super.setItem(i, items.get(i));
        }

        @Override
        public void setChanged() {
            super.setChanged();
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            for (int i = 0; i < SIZE; i++) items.set(i, getItem(i));
            ContainerHelper.saveAllItems(this.bag.getOrCreateTag(), items, true);
        }

        @Override
        public boolean stillValid(Player p) {
            return p.getMainHandItem() == this.bag || p.getOffhandItem() == this.bag;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return allowed(stack);
        }
    }
}
