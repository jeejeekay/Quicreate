package IGoByJake.quicreate.satchel;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Hide Satchel's 11 x 9 slots, kept on the satchel itself. Anything fits, other satchels and shulker boxes too; only the very
 * satchel that is open stays where it is. The slot places match textures/gui/hide_satchel.png (tools/satchel_gui.py).
 */
public class HideSatchelMenu extends AbstractContainerMenu {

    public static final int COLS = 11, ROWS = 9, SIZE = COLS * ROWS, WIDTH = 220, HEIGHT = 269;
    private static final int OFFHAND = 40;

    private final Bag bag;
    /** The open satchel's own slot in the inventory, by number there (0 to 8, or the offhand's). */
    private final int ownSlot;

    /** Client side, from the open-screen packet. */
    static HideSatchelMenu client(int id, Inventory inv, FriendlyByteBuf buf) {
        return new HideSatchelMenu(id, inv, buf.readEnum(InteractionHand.class));
    }

    public HideSatchelMenu(int id, Inventory inv, InteractionHand hand) {
        super(SatchelContent.HIDE_SATCHEL_MENU.get(), id);
        // The slots are filled by the server: the client's copy starts empty and must not write on the item.
        this.bag = new Bag(inv.player.getItemInHand(hand), !inv.player.level().isClientSide);
        this.ownSlot = hand == InteractionHand.MAIN_HAND ? inv.selected : OFFHAND;
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) addSlot(new Slot(this.bag, c + r * COLS, 12 + c * 18, 18 + r * 18));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 30 + c * 18, 187 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 30 + c * 18, 245));
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (this.ownSlot < 9 && slotId == SIZE + 27 + this.ownSlot) return;
        if (type == ClickType.SWAP && button == this.ownSlot) return;
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < SIZE ? !moveItemStackTo(stack, SIZE, this.slots.size(), true) : !moveItemStackTo(stack, 0, SIZE, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.bag.stillValid(player);
    }

    /** The satchel's items, saved back onto the satchel whenever they change. */
    static final class Bag extends SimpleContainer {
        private final ItemStack bag;
        private boolean keeps;

        Bag(ItemStack bag, boolean keeps) {
            super(SIZE);
            this.bag = bag;
            if (!keeps) return;
            HideSatchelItem.refill(bag);
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            CompoundTag tag = bag.getTag();
            if (tag != null) ContainerHelper.loadAllItems(tag, items);
            for (int i = 0; i < SIZE; i++) setItem(i, items.get(i));
            this.keeps = true;                                 // from here on every change goes back onto the satchel
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!this.keeps) return;
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            for (int i = 0; i < SIZE; i++) items.set(i, getItem(i));
            ContainerHelper.saveAllItems(this.bag.getOrCreateTag(), items, true);
        }

        @Override
        public boolean stillValid(Player p) {
            return p.getMainHandItem() == this.bag || p.getOffhandItem() == this.bag;
        }
    }
}
