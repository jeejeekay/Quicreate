package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.planet.VoidSpin;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorLinkBehaviour;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorTileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** A Void Motor that can turn by itself, as Create's own generators do, when one of its frequency turns in another world (planet/VoidSpin). */
@Mixin(value = VoidMotorTileEntity.class, remap = false)
public abstract class VoidMotorSpinMixin extends KineticBlockEntity implements VoidSpin.Motor {
    @Shadow(remap = false)
    VoidMotorLinkBehaviour link;
    @Unique
    private float quicreate$speed, quicreate$carries, quicreate$weight;

    private VoidMotorSpinMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        VoidSpin.look(this);
    }

    @Override
    public float getGeneratedSpeed() {
        return quicreate$speed;
    }

    @Override
    public float calculateAddedStressCapacity() {
        return lastCapacityProvided = quicreate$speed == 0 ? 0 : quicreate$carries / Math.abs(quicreate$speed);
    }

    @Override
    public float calculateStressApplied() {
        return lastStressApplied = speed == 0 ? 0 : quicreate$weight / Math.abs(speed);
    }

    @Override
    public NetworkKey quicreate$key() {
        return link.getNetworkKey();
    }

    @Override
    public float quicreate$gives() {
        return quicreate$speed;
    }

    @Override
    public float quicreate$weighs() {
        return quicreate$weight;
    }

    @Override
    public void quicreate$weighs(float stress) {
        quicreate$weight = stress;
    }

    @Override
    public void quicreate$runs(float to, float carries) {
        float was = speed;
        if (to == quicreate$speed && (to == 0 || was != 0)) {
            if (to == 0 || Math.abs(carries - quicreate$carries) < 0.01F) return;
            quicreate$carries = carries;
            if (hasNetwork()) getOrCreateNetwork().updateCapacityFor(this, calculateAddedStressCapacity());
            return;
        }
        if (to == 0 && hasSource()) {                              // something on its shaft drives it now
            KineticNetwork shaft = getOrCreateNetwork();
            quicreate$speed = quicreate$carries = 0;
            shaft.sources.remove(this);
            shaft.updateNetwork();
            return;
        }
        if (was != 0) detachKinetics();
        quicreate$speed = to;
        quicreate$carries = carries;
        setSpeed(to);
        setNetwork(null);
        if (to != 0) {
            setNetwork(worldPosition.asLong());
            attachKinetics();
            KineticNetwork shaft = getOrCreateNetwork();
            shaft.updateCapacityFor(this, calculateAddedStressCapacity());
            shaft.updateStressFor(this, calculateStressApplied());
        }
        onSpeedChanged(was);
        sendData();
    }
}
