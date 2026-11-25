package IGoByJake.quicreate.caves;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import org.antarcticgardens.cna.CNATags;
import org.antarcticgardens.cna.config.CNAConfig;
import org.antarcticgardens.cna.content.electricity.generation.coil.GeneratorCoilBlockEntity;
import org.antarcticgardens.cna.content.electricity.generation.magnet.IMagneticBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * Neodymium Generator Coil: New Age's generator coil (same magnets, same carbon brushes) that turns
 * itself, like a motor that adds no stress capacity.
 * <p>
 * Each coil's own speed comes from the magnetic force around it, doubling every full tier:
 * 0 = 0 RPM, 1-8 = 4, 9-16 = 8, 17-32 = 16, 33-64 = 32, 65-128 = 64, 129+ = {@link #MAX_SPEED}.
 * <p>
 * A straight line of touching Neodymium coils is one rotor: it turns at the average of its coils'
 * speeds, weighted by each coil's magnetic force. The lowest coil of the line is the rotor's one
 * rotation source; the others follow it. Hooking the rotor to a shaft that turns at another speed is a
 * normal Create speed conflict, so the block breaks. The line is only re-read every lazy tick
 * (twice a second) by the source coil, at most {@link #MAX_LINE} coils.
 * <p>
 * Power per coil = its magnetic force x the rotor speed x New Age's SU-to-FE rate x {@link #EFFICIENCY}
 * (placeholder). Efficiency shown = rotor speed / {@link #MAX_SPEED}. The coils take no stress.
 */
public class NeodymiumCoilBlockEntity extends GeneratorCoilBlockEntity {

    static final int MAX_SPEED = 128;
    static final float EFFICIENCY = 1.25F;
    /** Longest line read as one rotor (New Age's own coil chains are capped at 8 by default). */
    static final int MAX_LINE = 16;

    private float magnets;
    /** The rotor speed this coil generates; non-zero only on the line's source coil. */
    private float lineSpeed;
    private boolean reActivateSource;
    private int energy;
    private int lastOutput;
    private int sentOutput;

    public NeodymiumCoilBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** A single coil's own speed for its magnetic force. */
    static int selfSpeed(float force) {
        if (force <= 0) return 0;
        if (force >= 129) return 128;
        if (force >= 65) return 64;
        if (force >= 33) return 32;
        if (force >= 17) return 16;
        if (force >= 9) return 8;
        return 4;
    }

    /** Magnet strength around the coil, read the way New Age reads it (block magnets and force tags). */
    private float readMagnets() {
        if (level == null) return 0;
        float total = 0;
        for (BlockPos p : magnetPositions) {
            BlockState s = level.getBlockState(p);
            if (!s.is(CNATags.Block.MAGNET.blockTag)) continue;
            Block b = s.getBlock();
            if (b instanceof IMagneticBlock m) {
                total += m.getStrength();
                continue;
            }
            for (TagKey<Block> t : s.getTags().toList()) {
                String path = t.location().getPath();
                if (t.location().getNamespace().equals("create_new_age") && path.startsWith("magnet/force_")) {
                    try {
                        total += Integer.parseInt(path.substring(13));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return total;
    }

    // ---- the rotor line --------------------------------------------------------------------

    private Direction.Axis axis() {
        return getBlockState().getValue(RotatedPillarBlock.AXIS);
    }

    private NeodymiumCoilBlockEntity coilAt(BlockPos p) {
        if (level == null) return null;
        BlockEntity be = level.getBlockEntity(p);
        return be instanceof NeodymiumCoilBlockEntity c && c.axis() == axis() ? c : null;
    }

    /** True if no Neodymium coil on the same axis touches this one from the low side. */
    private boolean isLineSource() {
        return coilAt(worldPosition.relative(Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.NEGATIVE))) == null;
    }

    /** This coil and the coils above it along the axis, up to MAX_LINE. */
    private List<NeodymiumCoilBlockEntity> line() {
        List<NeodymiumCoilBlockEntity> out = new ArrayList<>();
        out.add(this);
        Direction up = Direction.fromAxisAndDirection(axis(), Direction.AxisDirection.POSITIVE);
        BlockPos p = worldPosition;
        for (int i = 1; i < MAX_LINE; i++) {
            p = p.relative(up);
            NeodymiumCoilBlockEntity c = coilAt(p);
            if (c == null) break;
            out.add(c);
        }
        return out;
    }

    /** Force-weighted average of the line's own speeds. */
    private static float rotorSpeed(List<NeodymiumCoilBlockEntity> line) {
        float force = 0, weighted = 0;
        for (NeodymiumCoilBlockEntity c : line) {
            force += c.magnets;
            weighted += c.magnets * selfSpeed(c.magnets);
        }
        return force <= 0 ? 0 : Math.round(weighted / force);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide) return;
        float m = readMagnets();
        boolean changed = m != magnets;
        magnets = m;

        float want = 0;
        if (isLineSource()) {
            List<NeodymiumCoilBlockEntity> line = line();
            want = rotorSpeed(line);
            // A coil that used to lead (the line grew below it) stops first, so two sources never disagree.
            for (int i = 1; i < line.size(); i++) line.get(i).stepDown();
        }
        if (want != lineSpeed) {
            lineSpeed = want;
            updateGeneratedRotation();
        }
        if (changed || lastOutput != sentOutput) {
            sentOutput = lastOutput;
            sendData();
        }
    }

    private void stepDown() {
        if (lineSpeed == 0) return;
        lineSpeed = 0;
        updateGeneratedRotation();
    }

    // ---- Create rotation source, as GeneratingKineticBlockEntity does it ----------------------

    @Override
    public boolean isSource() {
        return lineSpeed != 0;
    }

    @Override
    public float getGeneratedSpeed() {
        return lineSpeed;
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = 0;
        return 0;
    }

    @Override
    public float calculateStressApplied() {
        lastStressApplied = 0;
        return 0;
    }

    private void updateGeneratedRotation() {
        if (level == null || level.isClientSide) return;
        float speed = getGeneratedSpeed();
        float prev = this.speed;
        if (prev != speed) {
            if (!hasSource() && IRotate.SpeedLevel.of(this.speed) != IRotate.SpeedLevel.of(speed)) {
                effects.queueRotationIndicators();
            }
            applyNewSpeed(prev, speed);
        }
        if (hasNetwork() && speed != 0) {
            KineticNetwork network = getOrCreateNetwork();
            network.updateCapacityFor(this, calculateAddedStressCapacity());
            network.updateStressFor(this, calculateStressApplied());
            network.updateStress();
        }
        onSpeedChanged(prev);
        sendData();
    }

    private void applyNewSpeed(float prev, float speed) {
        if (speed == 0) {
            if (hasSource()) {
                getOrCreateNetwork().updateCapacityFor(this, 0);
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
                return;
            }
            detachKinetics();
            setSpeed(0);
            setNetwork(null);
            return;
        }
        if (prev == 0) {
            setSpeed(speed);
            setNetwork(worldPosition.asLong());
            attachKinetics();
            return;
        }
        if (hasSource()) {
            if (Math.abs(prev) >= Math.abs(speed)) {
                if (Math.signum(prev) != Math.signum(speed)) level.destroyBlock(worldPosition, true);
                return;
            }
            detachKinetics();
            setSpeed(speed);
            source = null;
            setNetwork(worldPosition.asLong());
            attachKinetics();
            return;
        }
        detachKinetics();
        setSpeed(speed);
        attachKinetics();
    }

    @Override
    public void removeSource() {
        if (hasSource() && isSource()) reActivateSource = true;
        super.removeSource();
    }

    @Override
    public void setSource(BlockPos from) {
        super.setSource(from);
        if (level == null) return;
        if (level.getBlockEntity(from) instanceof KineticBlockEntity k && reActivateSource
                && Math.abs(k.getSpeed()) >= Math.abs(getGeneratedSpeed())) {
            reActivateSource = false;
        }
    }

    // ---- power ------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (reActivateSource) {
            updateGeneratedRotation();
            reActivateSource = false;
        }
        energy = (int) (magnets * Math.abs(getSpeed()) * CNAConfig.getCommon().suToEnergy.get() * EFFICIENCY);
    }

    @Override
    public int takeGeneratedEnergy() {
        super.takeGeneratedEnergy();
        int e = energy;
        energy = 0;
        lastOutput = e;
        return e;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        float rotor = Math.abs(getSpeed());
        tooltip.add(Component.literal("    ").append(Component.translatable("block.quicreate.neodymium_generator_coil")));
        tooltip.add(Component.literal("     ").append(Component.translatable("goggles.quicreate.neodymium_coil.efficiency",
                Math.round(Math.min(1.0F, rotor / MAX_SPEED) * 100) + "%")).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("     ").append(Component.translatable("goggles.quicreate.neodymium_coil.magnets",
                String.format("%.0f", magnets))).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("     ").append(Component.translatable("goggles.quicreate.neodymium_coil.spin",
                selfSpeed(magnets), Math.round(rotor), MAX_SPEED)).withStyle(ChatFormatting.GRAY));
        if (lastOutput > 0) {
            tooltip.add(Component.literal("     ").append(Component.translatable("goggles.quicreate.neodymium_coil.output",
                    String.format("%,d", lastOutput))).withStyle(ChatFormatting.GOLD));
        }
        return true;
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        tag.putFloat("Magnets", magnets);
        tag.putFloat("LineSpeed", lineSpeed);
        if (clientPacket) tag.putInt("Output", lastOutput);
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        magnets = tag.getFloat("Magnets");
        lineSpeed = tag.getFloat("LineSpeed");
        if (clientPacket) lastOutput = tag.getInt("Output");
    }
}
