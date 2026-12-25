package IGoByJake.quicreate.fabricator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Circuit Fabricator's work (see {@link FabricatorContent}).
 * <ul>
 *   <li>Slots: the example circuit (1, never used up), {@link FabricatorPlan#MAX_NEEDS} material slots (slot i holds
 *   need i of the plan, up to a stack) and the output.</li>
 *   <li>Idle: when the example names a recipe, every material for one item is there (tools just need to be there)
 *   and the output has room, it takes the materials and starts: {@link FabricatorPlan#totalSteps()} steps of
 *   {@link #STEP_TICKS} ticks, each tick using {@link #FE_PER_TICK} FE. Without power it pauses where it is.</li>
 *   <li>Done: rolls the result like Create (scrap included) into the output; if the output is full it holds it until
 *   there is room. The running recipe is remembered, so taking the example out mid-run doesn't stop it.</li>
 *   <li>Clients get the work state (step, progress, paused, the item on the shelf) to draw the shelf, press and
 *   lights; between updates they advance the progress themselves.</li>
 * </ul>
 */
public class CircuitFabricatorBlockEntity extends BlockEntity implements MenuProvider {

    /** One step of the assembly: 15 seconds. */
    public static final int STEP_TICKS = 300;
    public static final int FE_PER_TICK = 20;
    public static final int CAPACITY = 40_000;
    public static final int MAX_RECEIVE = 1_000;

    public final ItemStackHandler template = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.is(FabricatorContent.CIRCUITS);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public final ItemStackHandler materials = new ItemStackHandler(FabricatorPlan.MAX_NEEDS) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            FabricatorPlan.Need need = need(slot);
            return need != null && need.ingredient().test(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public final ItemStackHandler output = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            sync(); // the shelf shows a finished item when idle
        }
    };

    private final Energy energy = new Energy();
    private final LazyOptional<IEnergyStorage> energyCap = LazyOptional.of(() -> energy);
    private final LazyOptional<IItemHandler> itemCap = LazyOptional.of(Automation::new);

    // Work state (saved; sent to clients).
    @Nullable
    private ResourceLocation running;
    private int step, totalSteps, progress;
    private boolean paused;
    private ItemStack workpiece = ItemStack.EMPTY;
    /** A finished item waiting for room in the output. */
    private ItemStack held = ItemStack.EMPTY;

    /** Menu numbers: energy (two halves), step, steps, progress, working, paused. */
    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> energy.getEnergyStored() & 0xFFFF;
                case 1 -> energy.getEnergyStored() >>> 16;
                case 2 -> step;
                case 3 -> totalSteps;
                case 4 -> progress;
                case 5 -> running != null ? 1 : 0;
                case 6 -> paused ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return 7;
        }
    };

    public CircuitFabricatorBlockEntity(BlockPos pos, BlockState state) {
        super(FabricatorContent.FABRICATOR_BE.get(), pos, state);
    }

    // ---------------------------------------------------------------- plan

    /** What the example circuit asks for, or null. */
    @Nullable
    public FabricatorPlan plan() {
        return level == null ? null : FabricatorPlan.forResult(level, template.getStackInSlot(0));
    }

    @Nullable
    private FabricatorPlan.Need need(int slot) {
        FabricatorPlan p = plan();
        return p == null || slot >= p.needs().size() ? null : p.needs().get(slot);
    }

    // ---------------------------------------------------------------- ticking

    void serverTick() {
        if (!held.isEmpty()) {
            // The output refuses inserts (players and pipes can only take), so finished items go in directly.
            ItemStack out = output.getStackInSlot(0);
            if (out.isEmpty()) {
                output.setStackInSlot(0, held);
                held = ItemStack.EMPTY;
            } else if (ItemHandlerHelper.canItemStacksStack(out, held) && out.getCount() < out.getMaxStackSize()) {
                int move = Math.min(held.getCount(), out.getMaxStackSize() - out.getCount());
                output.setStackInSlot(0, out.copyWithCount(out.getCount() + move));
                held.shrink(move);
            }
            setChanged();
            return;
        }
        if (running == null) {
            tryStart();
            return;
        }
        FabricatorPlan plan = FabricatorPlan.byId(level, running);
        if (plan == null) { // the recipe went away (datapack change): give up, the materials are gone
            stop();
            return;
        }
        if (energy.getEnergyStored() < FE_PER_TICK) {
            if (!paused) {
                paused = true;
                sync();
            }
            return;
        }
        if (paused) {
            paused = false;
            sync();
        }
        energy.use(FE_PER_TICK);
        progress++;
        if (progress >= STEP_TICKS) {
            progress = 0;
            step++;
            level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.25F, 1.6F);
            if (step >= totalSteps) {
                held = plan.roll(level.random);
                stop();
                serverTick(); // straight into the output if there is room
            } else {
                workpiece = plan.workpiece();
                sync();
            }
        }
        setChanged();
    }

    void clientTick() {
        if (running != null && !paused && progress < STEP_TICKS - 1) progress++;
    }

    private void tryStart() {
        if (level.getGameTime() % 10 != 0) return; // looking twice a second is plenty
        FabricatorPlan plan = plan();
        if (plan == null || energy.getEnergyStored() < FE_PER_TICK) return;
        if (!output.getStackInSlot(0).isEmpty() && !ItemHandlerHelper.canItemStacksStack(output.getStackInSlot(0), plan.result())
                || output.getStackInSlot(0).getCount() >= output.getStackInSlot(0).getMaxStackSize()) return;
        for (int i = 0; i < plan.needs().size(); i++) {
            FabricatorPlan.Need n = plan.needs().get(i);
            ItemStack s = materials.getStackInSlot(i);
            if (s.isEmpty() || !n.ingredient().test(s) || s.getCount() < n.count()) return;
        }
        ItemStack first = ItemStack.EMPTY;
        for (int i = 0; i < plan.needs().size(); i++) {
            FabricatorPlan.Need n = plan.needs().get(i);
            if (i == 0) first = materials.getStackInSlot(0).copyWithCount(1);
            if (!n.tool()) materials.extractItem(i, n.count(), false);
        }
        running = plan.id();
        step = 0;
        progress = 0;
        totalSteps = plan.totalSteps();
        paused = false;
        workpiece = first.isEmpty() ? plan.workpiece() : first;
        setChanged();
        sync();
    }

    private void stop() {
        running = null;
        step = totalSteps = progress = 0;
        paused = false;
        workpiece = ItemStack.EMPTY;
        setChanged();
        sync();
    }

    // ---------------------------------------------------------------- for the renderer and screen

    public boolean working() {
        return running != null;
    }

    public boolean paused() {
        return paused;
    }

    public int progress() {
        return progress;
    }

    /** What sits on the shelf: the item being built, else a finished one waiting, else the output. */
    public ItemStack shelfItem() {
        if (!workpiece.isEmpty()) return workpiece;
        if (!held.isEmpty()) return held;
        return output.getStackInSlot(0);
    }

    public int energyStored() {
        return energy.getEnergyStored();
    }

    // ---------------------------------------------------------------- saving and syncing

    private void sync() {
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Template", template.serializeNBT());
        tag.put("Materials", materials.serializeNBT());
        tag.put("Output", output.serializeNBT());
        tag.putInt("Energy", energy.getEnergyStored());
        writeWork(tag);
        if (!held.isEmpty()) tag.put("Held", held.save(new CompoundTag()));
    }

    private void writeWork(CompoundTag tag) {
        if (running != null) tag.putString("Running", running.toString());
        tag.putInt("Step", step);
        tag.putInt("Steps", totalSteps);
        tag.putInt("Progress", progress);
        tag.putBoolean("Paused", paused);
        if (!workpiece.isEmpty()) tag.put("Workpiece", workpiece.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Template")) template.deserializeNBT(tag.getCompound("Template"));
        if (tag.contains("Materials")) materials.deserializeNBT(tag.getCompound("Materials"));
        if (tag.contains("Output")) output.deserializeNBT(tag.getCompound("Output"));
        energy.set(tag.getInt("Energy"));
        running = tag.contains("Running") ? ResourceLocation.tryParse(tag.getString("Running")) : null;
        step = tag.getInt("Step");
        totalSteps = tag.getInt("Steps");
        progress = tag.getInt("Progress");
        paused = tag.getBoolean("Paused");
        workpiece = tag.contains("Workpiece") ? ItemStack.of(tag.getCompound("Workpiece")) : ItemStack.EMPTY;
        held = tag.contains("Held") ? ItemStack.of(tag.getCompound("Held")) : ItemStack.EMPTY;
    }

    /** Clients: the work state and the output (the shelf shows it when idle). */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        writeWork(tag);
        tag.put("Output", output.serializeNBT());
        if (!held.isEmpty()) tag.put("Held", held.save(new CompoundTag()));
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        running = tag.contains("Running") ? ResourceLocation.tryParse(tag.getString("Running")) : null;
        step = tag.getInt("Step");
        totalSteps = tag.getInt("Steps");
        progress = tag.getInt("Progress");
        paused = tag.getBoolean("Paused");
        workpiece = tag.contains("Workpiece") ? ItemStack.of(tag.getCompound("Workpiece")) : ItemStack.EMPTY;
        held = tag.contains("Held") ? ItemStack.of(tag.getCompound("Held")) : ItemStack.EMPTY;
        if (tag.contains("Output")) output.deserializeNBT(tag.getCompound("Output"));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {
        if (pkt.getTag() != null) handleUpdateTag(pkt.getTag());
    }

    void dropContents() {
        if (level == null) return;
        for (ItemStackHandler h : new ItemStackHandler[]{template, materials, output})
            for (int i = 0; i < h.getSlots(); i++) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), h.getStackInSlot(i));
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), held);
    }

    // ---------------------------------------------------------------- menu and capabilities

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.quicreate.circuit_fabricator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CircuitFabricatorMenu(id, inv, this, data);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyCap.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemCap.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCap.invalidate();
        itemCap.invalidate();
    }

    private final class Energy extends EnergyStorage {
        Energy() {
            super(CAPACITY, MAX_RECEIVE, 0);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int got = super.receiveEnergy(maxReceive, simulate);
            if (got > 0 && !simulate) setChanged();
            return got;
        }

        void use(int amount) {
            this.energy = Math.max(0, this.energy - amount);
        }

        void set(int amount) {
            this.energy = Math.max(0, Math.min(CAPACITY, amount));
        }
    }

    /**
     * What funnels, hoppers and pipes see: slots 0-5 are the material slots (each only takes what its need is),
     * slot 6 the output (take only).
     */
    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return FabricatorPlan.MAX_NEEDS + 1;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            return slot < FabricatorPlan.MAX_NEEDS ? materials.getStackInSlot(slot) : output.getStackInSlot(0);
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            return slot < FabricatorPlan.MAX_NEEDS ? materials.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < FabricatorPlan.MAX_NEEDS ? ItemStack.EMPTY : output.extractItem(0, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot < FabricatorPlan.MAX_NEEDS && materials.isItemValid(slot, stack);
        }
    }
}
