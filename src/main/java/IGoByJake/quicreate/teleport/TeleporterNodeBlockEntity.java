package IGoByJake.quicreate.teleport;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import me.duquee.createutilities.blocks.voidtypes.VoidLinkBehaviour;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler;
import me.duquee.createutilities.voidlink.VoidLinkSlot;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A Teleporter Node: its network (Create Utilities void link: two frequencies + owner), its FE store and its name.
 * Every second it tells {@link TeleportRegistry} where it is and which network it is on, so nodes in unloaded
 * chunks and other dimensions can still be picked as destinations.
 */
public class TeleporterNodeBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public static final int CAPACITY = 2_500_000;
    public static final int COST = 500_000;

    VoidLinkBehaviour link;
    private String name = "";
    private final Store energy = new Store();
    private final LazyOptional<IEnergyStorage> energyCap = LazyOptional.of(() -> energy);
    private int lastSentEnergy = -1;

    public TeleporterNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        // Same slot layout as Create Utilities' Void Battery: two frequency slots over the owner slot.
        link = new VoidLinkBehaviour(this, VoidLinkSlot.makeSlots(i -> new VoidLinkSlot(i,
                s -> s.getValue(TeleporterNodeBlock.FACING), VecHelper.voxelSpace(5.5, 10.5, -0.001))));
        behaviours.add(link);
    }

    void placedBy(Player player) {
        if (link.getOwner() == null) link.setOwner(player.getGameProfile());
        if (level != null) TeleportRegistry.get(level).update(this);
    }

    /** A private node is only for its owner; a public one (empty owner slot) for anyone. */
    public boolean canUse(Player player) {
        return link.getOwner() == null || link.isOwner(player);
    }

    public VoidMotorNetworkHandler.NetworkKey networkKey() {
        return link.getNetworkKey();
    }

    public String name() {
        return name.isEmpty() ? defaultName() : name;
    }

    public String defaultName() {
        return "Node " + worldPosition.getX() + ", " + worldPosition.getY() + ", " + worldPosition.getZ();
    }

    void rename(String newName) {
        name = newName.strip();
        if (name.length() > 32) name = name.substring(0, 32);
        setChanged();
        sendData();
        if (level != null) TeleportRegistry.get(level).update(this);
    }

    public int energy() {
        return energy.getEnergyStored();
    }

    boolean pay() {
        if (energy.getEnergyStored() < COST) return false;
        energy.take(COST);
        return true;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level != null && !level.isClientSide) TeleportRegistry.get(level).update(this);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide) return;
        TeleportRegistry.get(level).update(this);
        // Keep goggles and the menu roughly up to date without a packet every tick.
        if (Math.abs(energy.getEnergyStored() - lastSentEnergy) >= 10_000 || (energy.getEnergyStored() == CAPACITY) != (lastSentEnergy == CAPACITY)) {
            lastSentEnergy = energy.getEnergyStored();
            sendData();
        }
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        tag.putInt("Energy", energy.getEnergyStored());
        if (!name.isEmpty()) tag.putString("Name", name);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        energy.set(tag.getInt("Energy"));
        name = tag.getString("Name");
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyCap.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCap.invalidate();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.quicreate.teleporter_node")));
        tooltip.add(Component.literal("    ").append(Component.literal(name()).withStyle(ChatFormatting.LIGHT_PURPLE)));
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.quicreate.teleporter.energy",
                TeleportNetwork.fe(energy.getEnergyStored()), TeleportNetwork.fe(CAPACITY)).withStyle(ChatFormatting.GRAY)));
        int trips = energy.getEnergyStored() / COST;
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.quicreate.teleporter.trips", trips)
                .withStyle(trips > 0 ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY)));
        return true;
    }

    /** Takes any amount of FE in, gives none out (only teleports spend it). */
    private final class Store extends EnergyStorage {
        Store() {
            super(CAPACITY, CAPACITY, 0);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int got = super.receiveEnergy(maxReceive, simulate);
            if (got > 0 && !simulate) setChanged();
            return got;
        }

        void take(int amount) {
            this.energy = Math.max(0, this.energy - amount);
            setChanged();
            lastSentEnergy = this.energy;
            sendData();
        }

        void set(int amount) {
            this.energy = Math.max(0, Math.min(CAPACITY, amount));
        }
    }
}
