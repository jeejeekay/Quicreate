package IGoByJake.quicreate.satchel;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Void Satchel menu, laid out like Create Utilities' Void Chest. Under the title: the two frequency slots (click with an item to set a ghost copy, with an
 * empty hand to clear) and the public/private button. Below: the 27 slots of that Void Chest network,
 * the same ones every Void Chest with those frequencies (and owner) shows. Changing the frequency swaps
 * the slots below at once.
 */
public class VoidSatchelMenu extends AbstractContainerMenu {

    public static final int NET = 27, FIRST_NET = 2, FIRST_INV = FIRST_NET + NET;
    public static final int FREQ_X0 = 62, FREQ_X1 = 98, ROW0_Y = 20, NET_Y = 40, INV_Y = 112;
    private static final String KEY = "VoidSatchel";

    private final Player player;
    private final InteractionHand hand;
    private final ItemStack bag;
    private final SimpleContainer ghosts = new SimpleContainer(2);
    private final Switch network = new Switch();
    private final DataSlot privateFlag = DataSlot.standalone();
    private final int lockedSlot;

    /** Client side, from the open-screen packet. */
    static VoidSatchelMenu client(int id, Inventory inv, FriendlyByteBuf buf) {
        return new VoidSatchelMenu(id, inv, buf.readEnum(InteractionHand.class));
    }

    public VoidSatchelMenu(int id, Inventory inv, InteractionHand hand) {
        super(SatchelContent.VOID_SATCHEL_MENU.get(), id);
        this.player = inv.player;
        this.hand = hand;
        this.bag = inv.player.getItemInHand(hand);
        this.lockedSlot = hand == InteractionHand.MAIN_HAND ? FIRST_INV + 27 + inv.selected : -1;

        addSlot(new Ghost(this.ghosts, 0, FREQ_X0, ROW0_Y));
        addSlot(new Ghost(this.ghosts, 1, FREQ_X1, ROW0_Y));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new SlotItemHandler(this.network, c + r * 9, 8 + c * 18, NET_Y + r * 18));
        int invY = INV_Y;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, invY + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, invY + 58));
        addDataSlot(this.privateFlag);

        if (!inv.player.level().isClientSide) {
            this.ghosts.setItem(0, frequency(this.bag, 0));
            this.ghosts.setItem(1, frequency(this.bag, 1));
            this.privateFlag.set(isPrivate(this.bag) ? 1 : 0);
            connect();
        }
    }

    public boolean isPrivate() {
        return this.privateFlag.get() == 1;
    }

    // ---- what the satchel stores
    public static ItemStack frequency(ItemStack bag, int i) {
        CompoundTag t = bag.getTagElement(KEY);
        return t == null || !t.contains("F" + i) ? ItemStack.EMPTY : ItemStack.of(t.getCompound("F" + i));
    }

    public static boolean isPrivate(ItemStack bag) {
        CompoundTag t = bag.getTagElement(KEY);
        return t != null && t.getBoolean("Private");
    }

    private void save() {
        CompoundTag t = this.bag.getOrCreateTagElement(KEY);
        for (int i = 0; i < 2; i++) {
            ItemStack f = this.ghosts.getItem(i);
            if (f.isEmpty()) t.remove("F" + i);
            else t.put("F" + i, f.save(new CompoundTag()));
        }
        t.putBoolean("Private", isPrivate());
    }

    /** Server: point the 27 slots at the network the satchel is set to. */
    private void connect() {
        IItemHandlerModifiable inv = SatchelContent.voidLoaded()
                ? VoidNetwork.inventory(isPrivate() ? this.player.getGameProfile() : null, this.ghosts.getItem(0), this.ghosts.getItem(1))
                : null;
        this.network.target = inv != null ? inv : new ItemStackHandler(NET);
    }

    // ---- clicks
    @Override
    public void clicked(int slotId, int button, ClickType type, Player p) {
        if (slotId == 0 || slotId == 1) {
            if (!p.level().isClientSide && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE)) {
                ItemStack carried = getCarried();
                this.ghosts.setItem(slotId, carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
                save();
                connect();
            }
            return;
        }
        if (slotId == this.lockedSlot && this.lockedSlot >= 0) return;
        if (type == ClickType.SWAP && this.lockedSlot >= 0 && button == this.lockedSlot - FIRST_INV - 27) return;
        super.clicked(slotId, button, type, p);
    }

    /** Button 0 (the screen's lock button): public network ↔ your own private one. */
    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (id != 0) return false;
        this.privateFlag.set(isPrivate() ? 0 : 1);
        save();
        connect();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (index < FIRST_NET) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < FIRST_INV) {
            if (!moveItemStackTo(stack, FIRST_INV, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, FIRST_NET, FIRST_INV, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player p) {
        return p.getItemInHand(this.hand) == this.bag;
    }

    /** A frequency slot: shows a ghost copy; clicks are handled by the menu. */
    private static final class Ghost extends Slot {
        Ghost(SimpleContainer c, int i, int x, int y) {
            super(c, i, x, y);
        }

        @Override
        public boolean mayPickup(Player p) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack s) {
            return false;
        }
    }

    /** The slots below the frequency row, pointed at whichever network is set (a plain 27 on the client). */
    private static final class Switch implements IItemHandlerModifiable {
        IItemHandlerModifiable target = new ItemStackHandler(NET);

        @Override public void setStackInSlot(int slot, @NotNull ItemStack stack) { this.target.setStackInSlot(slot, stack); }
        @Override public int getSlots() { return this.target.getSlots(); }
        @Override public @NotNull ItemStack getStackInSlot(int slot) { return this.target.getStackInSlot(slot); }
        @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) { return this.target.insertItem(slot, stack, simulate); }
        @Override public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) { return this.target.extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return this.target.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) { return this.target.isItemValid(slot, stack); }
    }
}
