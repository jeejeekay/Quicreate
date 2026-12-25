package IGoByJake.quicreate.fabricator;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Circuit Fabricator menu. Slot indices: 0 example circuit, 1-6 materials, 7 output, then the player's 36.
 * Slot positions match the screen texture (see {@link #TEMPLATE_X} and friends).
 */
public class CircuitFabricatorMenu extends AbstractContainerMenu {

    public static final int TEMPLATE_X = 26, TEMPLATE_Y = 47;
    public static final int MAT_X = 66, MAT_Y = 32, MAT_COLS = 3;
    public static final int OUT_X = 145, OUT_Y = 47;
    public static final int INV_Y = 108;
    public static final int MACHINE_SLOTS = 2 + FabricatorPlan.MAX_NEEDS;

    public final CircuitFabricatorBlockEntity be;
    private final ContainerData data;

    public CircuitFabricatorMenu(int id, Inventory inv, CircuitFabricatorBlockEntity be, ContainerData data) {
        super(FabricatorContent.FABRICATOR_MENU.get(), id);
        this.be = be;
        this.data = data;
        addSlot(new SlotItemHandler(be.template, 0, TEMPLATE_X, TEMPLATE_Y));
        for (int i = 0; i < FabricatorPlan.MAX_NEEDS; i++)
            addSlot(new SlotItemHandler(be.materials, i, MAT_X + (i % MAT_COLS) * 18, MAT_Y + (i / MAT_COLS) * 18));
        addSlot(new SlotItemHandler(be.output, 0, OUT_X, OUT_Y) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }

        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, INV_Y + 58));
        addDataSlots(data);
    }

    static CircuitFabricatorMenu client(int id, Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (inv.player.level().getBlockEntity(pos) instanceof CircuitFabricatorBlockEntity be)
            return new CircuitFabricatorMenu(id, inv, be, new SimpleContainerData(7));
        throw new IllegalStateException("No Circuit Fabricator at " + pos);
    }

    public int energy() {
        return (data.get(0) & 0xFFFF) | (data.get(1) << 16);
    }

    public int step() {
        return data.get(2);
    }

    public int totalSteps() {
        return data.get(3);
    }

    public int progress() {
        return data.get(4);
    }

    public boolean working() {
        return data.get(5) != 0;
    }

    public boolean paused() {
        return data.get(6) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return !be.isRemoved() && player.distanceToSqr(be.getBlockPos().getCenter()) <= 64;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int end = slots.size();
        if (index < MACHINE_SLOTS) { // machine -> player
            if (!moveItemStackTo(stack, MACHINE_SLOTS, end, true)) return ItemStack.EMPTY;
        } else { // player -> example (if it's a circuit and empty) or its material slot
            boolean moved = false;
            if (stack.is(FabricatorContent.CIRCUITS) && !slots.get(0).hasItem() && FabricatorPlan.forResult(player.level(), stack) != null)
                moved = moveItemStackTo(stack, 0, 1, false);
            if (!moved && !moveItemStackTo(stack, 1, 1 + FabricatorPlan.MAX_NEEDS, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return before;
    }
}
