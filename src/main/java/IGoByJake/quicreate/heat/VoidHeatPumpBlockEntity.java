package IGoByJake.quicreate.heat;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import me.duquee.createutilities.blocks.voidtypes.VoidLinkBehaviour;
import me.duquee.createutilities.voidlink.VoidLinkSlot;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.antarcticgardens.cna.content.heat.HeatBlockEntity;

import java.util.List;

/**
 * One end of a shared store of heat ({@link VoidHeat}). To New Age it is one more block that heat evens out with, only that all pumps of a
 * frequency are the same one.
 * <p>
 * It is no bottomless sink: the store holds {@link #FULL}, and then it takes nothing more from anything hotter, so the heat backs up in the pipes
 * until somebody uses it at the other end. Nothing that goes in is ever lost. And since the store stays below what New Age's pipes melt at, neither
 * the pump nor a pipe that is heated by it alone ever does.
 */
public class VoidHeatPumpBlockEntity extends SmartBlockEntity implements HeatBlockEntity, IHaveGoggleInformation {
    public static final float FULL = 9000;

    private VoidLinkBehaviour link;
    /** What was last told to somebody asking. New Age asks all round, then sets all to the average: only the difference may go into the store. */
    private float told;
    /** The store as the client knows it. */
    private float shown;

    public VoidHeatPumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        // the same places for the slots as on Create Utilities' Void Battery
        link = new VoidLinkBehaviour(this, VoidLinkSlot.makeSlots(i -> new VoidLinkSlot(i, s -> s.getValue(VoidHeatPumpBlock.FACING), VecHelper.voxelSpace(5.5, 10.5, -0.001))));
        behaviours.add(link);
    }

    void placedBy(Player player) {
        if (link.getOwner() == null) link.setOwner(player.getGameProfile());
    }

    public VoidLinkBehaviour link() {
        return link;
    }

    private float store() {
        return level == null || level.isClientSide ? shown : VoidHeat.get(level).of(link.getNetworkKey());
    }

    private void store(float amount) {
        if (level != null && !level.isClientSide) VoidHeat.get(level).set(link.getNetworkKey(), Math.max(0, amount));
    }

    // ---------------------------------------------------------------- heat

    @Override
    public float getHeat() {
        return told = store();
    }

    /** By the difference, not outright: a pipe between two pumps of one frequency would otherwise count their heat twice. */
    @Override
    public void setHeat(float amount) {
        store(store() + amount - told);
        told = amount;
    }

    @Override
    public void addHeat(float amount) {
        store(store() + amount);
    }

    @Override
    public float maxHeat() {
        return FULL;
    }

    /** Any side but the one with the slots, which lies opposite of where it faces. */
    @Override
    public boolean canConnect(Direction way) {
        return way != getBlockState().getValue(VoidHeatPumpBlock.FACING);
    }

    /** @param way from whoever asks to this pump, as New Age has it */
    @Override
    public boolean canAdd(Direction way) {
        if (!canConnect(way) || level == null) return false;
        if (!(level.getBlockEntity(worldPosition.relative(way.getOpposite())) instanceof HeatBlockEntity other)) return false;
        float mine = store(), theirs = other instanceof VoidHeatPumpBlockEntity p ? p.store() : other.getHeat();
        return theirs <= mine || (mine + theirs) / 2 <= FULL;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide) return;
        HeatBlockEntity.transferAround(this);
        float now = store();
        int look = now < 100 ? 0 : now < FULL / 3 ? 1 : now < FULL * 0.9F ? 2 : 3;
        if (getBlockState().getValue(VoidHeatPumpBlock.HEAT) != look) level.setBlock(worldPosition, getBlockState().setValue(VoidHeatPumpBlock.HEAT, look), 3);
        if (Math.abs(now - shown) >= 1) {
            shown = now;
            sendData();
        }
    }

    // ---------------------------------------------------------------- seen, kept and sent

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        tooltip.add(Component.literal("    ").append(Component.translatable("block.quicreate.void_heat_pump")));
        HeatBlockEntity.addToolTips(this, tooltip);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        if (clientPacket) tag.putFloat("Shown", shown);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket) shown = tag.getFloat("Shown");
    }
}
