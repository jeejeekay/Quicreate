package IGoByJake.quicreate.caves;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkFrequencySlot;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.data.Couple;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class EchoRelayBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    /** Most FE one relay moves per tick, in or out. Placeholder for balance. */
    static final int RATE = 8192;

    private LinkBehaviour link;
    @Nullable
    private UUID owner;

    private final IEnergyStorage energy = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            return !sending() ? 0 : EchoNetwork.add(key(), Math.min(max, RATE), simulate);
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            return sending() ? 0 : EchoNetwork.take(key(), Math.min(max, RATE), simulate);
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, EchoNetwork.stored(key()));
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) EchoNetwork.CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return !sending();
        }

        @Override
        public boolean canReceive() {
            return sending();
        }
    };
    private final LazyOptional<IEnergyStorage> cap = LazyOptional.of(() -> energy);

    public EchoRelayBlockEntity(BlockPos pos, BlockState state) {
        super(CaveContent.ECHO_RELAY_BE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        // Create's link behaviour gives the two frequency slots, their rendering, clicks and clipboard copying;
        // the relay never uses the redstone signal itself.
        link = LinkBehaviour.receiver(this, ValueBoxTransform.Dual.makeSlots(RedstoneLinkFrequencySlot::new), signal -> {
        });
        behaviours.add(link);
    }

    private boolean sending() {
        return getBlockState().getValue(EchoRelayBlock.SENDING);
    }

    /** Pool key: dimension, the two frequency items, and the owner when private. */
    private String key() {
        StringBuilder k = new StringBuilder(level == null ? "?" : level.dimension().location().toString());
        if (link != null) {
            Couple<Frequency> f = link.getNetworkKey();
            k.append('|').append(name(f.getFirst())).append('|').append(name(f.getSecond()));
        }
        if (owner != null) k.append('|').append(owner);
        return k.toString();
    }

    private static String name(Frequency f) {
        var stack = f.getStack();
        if (stack.isEmpty()) return "-";
        String id = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
        return stack.hasTag() ? id + stack.getTag() : id;
    }

    /** Private to this player, or public again. Returns whether it is now private. */
    boolean togglePrivate(Player player) {
        owner = owner == null ? player.getUUID() : null;
        notifyUpdate();
        return owner != null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || sending()) return;
        String k = key();
        if (EchoNetwork.stored(k) <= 0) return;
        int budget = RATE;
        for (Direction d : Direction.values()) {
            if (budget <= 0) break;
            BlockEntity n = level.getBlockEntity(worldPosition.relative(d));
            if (n == null || n instanceof EchoRelayBlockEntity) continue;
            IEnergyStorage sink = n.getCapability(ForgeCapabilities.ENERGY, d.getOpposite()).orElse(null);
            if (sink == null || !sink.canReceive()) continue;
            int offer = EchoNetwork.take(k, budget, true);
            if (offer <= 0) break;
            int got = sink.receiveEnergy(offer, false);
            EchoNetwork.take(k, got, false);
            budget -= got;
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.quicreate.echo_relay")));
        tooltip.add(Component.literal("     ").append(Component.translatable(sending() ? "goggles.quicreate.echo_relay.sending" : "goggles.quicreate.echo_relay.receiving")).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("     ").append(Component.translatable(owner != null ? "goggles.quicreate.echo_relay.private" : "goggles.quicreate.echo_relay.public")).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("     ").append(Component.translatable("goggles.quicreate.echo_relay.stored", String.format("%,d", EchoNetwork.stored(key())), String.format("%,d", EchoNetwork.CAPACITY))).withStyle(ChatFormatting.AQUA));
        return true;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> c, @Nullable Direction side) {
        if (c == ForgeCapabilities.ENERGY) return cap.cast();
        return super.getCapability(c, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        cap.invalidate();
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
