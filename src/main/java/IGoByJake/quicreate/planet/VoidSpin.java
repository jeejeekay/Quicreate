package IGoByJake.quicreate.planet;

import IGoByJake.quicreate.ConfigManager;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Void Motors of one frequency in every dimension, not only in one. Create Utilities joins their shafts, and Create's shafts know nothing
 * but places in their own world, so between worlds it goes like this: a motor that something turns tells here how fast, and how much stress its
 * shaft has to spare (it gives). A motor of the same frequency that nothing turns where it is runs at that speed and carries that much (it
 * takes), and what is used there weighs on the one that gives. What a motor last gave stays when its place is unloaded.
 */
public final class VoidSpin extends SavedData {
    private static final String NAME = "quicreate_void_spin";
    /** A motor looks here every so many ticks, and is taken for gone after so many without a look. */
    private static final int EVERY = 5, GONE = 25;

    /** What the mixin adds to a Void Motor. */
    public interface Motor {
        /** How fast it turns by itself, and how much stress it carries then (in all, not for each turn). */
        float quicreate$gives();

        void quicreate$runs(float speed, float carries);

        /** The stress it puts on the shaft that turns it. */
        float quicreate$weighs();

        void quicreate$weighs(float stress);

        NetworkKey quicreate$key();
    }

    private static final class Gives {
        float speed, spare;
        int seen;
    }

    private static final class Takes {
        float used;
        int seen;
    }

    private static final class Net {
        final Map<GlobalPos, Gives> gives = new HashMap<>();
        final Map<GlobalPos, Takes> takes = new HashMap<>();
    }

    private final Map<NetworkKey, Net> nets = new HashMap<>();

    private static VoidSpin of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VoidSpin::load, VoidSpin::new, NAME);
    }

    private static boolean runs(MinecraftServer server, GlobalPos at) {
        ServerLevel l = server.getLevel(at.dimension());
        return l != null && l.shouldTickBlocksAt(ChunkPos.asLong(at.pos()));
    }

    /** From every Void Motor, every tick. */
    public static void look(KineticBlockEntity be) {
        if (!(be.getLevel() instanceof ServerLevel level) || Math.floorMod(level.getServer().getTickCount() + be.getBlockPos().hashCode(), EVERY) != 0) return;
        of(level.getServer()).look(level, be, (Motor) be);
    }

    private void look(ServerLevel level, KineticBlockEntity be, Motor motor) {
        MinecraftServer server = level.getServer();
        int now = server.getTickCount();
        GlobalPos at = GlobalPos.of(level.dimension(), be.getBlockPos().immutable());
        Net net = nets.computeIfAbsent(motor.quicreate$key(), k -> new Net());
        for (Net other : nets.values()) {
            if (other == net) continue;                                      // it has another frequency now
            if (other.gives.remove(at) != null) setDirty();
            other.takes.remove(at);
        }
        float speed = be.getTheoreticalSpeed(), own = motor.quicreate$gives();
        if (own == 0 && speed != 0 && !be.hasSource()) {                     // left from before the world was closed
            be.detachKinetics();
            be.setSpeed(0);
            be.setNetwork(null);
            be.sendData();
            return;
        }
        if (own != 0 || speed == 0) {
            weigh(be, motor, 0);
            if (net.gives.remove(at) != null) setDirty();
            Gives from = ConfigManager.VOID_MOTORS_CROSS.get() && !be.hasSource() ? best(server, net, level) : null;
            if (from == null) {
                net.takes.remove(at);
                if (own != 0) motor.quicreate$runs(0, 0);
                return;
            }
            Takes me = net.takes.computeIfAbsent(at, k -> new Takes());
            me.seen = now;
            float others = 0;
            for (Takes t : net.takes.values()) if (t != me) others += t.used;
            float carries = Math.max(0, from.spare - others);
            motor.quicreate$runs(from.speed, carries);
            if (be.hasNetwork()) {
                var shaft = be.getOrCreateNetwork();
                me.used = Math.max(0, Math.min(carries, shaft.calculateStress() - (shaft.calculateCapacity() - carries)));
            }
            return;
        }
        // something turns it here: a motor that takes in this world (then this one is on its shaft), or a real drive
        net.takes.remove(at);
        boolean first = true;
        for (var t : net.takes.entrySet()) if (t.getKey().dimension() == level.dimension()) first = false;
        for (var g : net.gives.entrySet()) if (g.getKey().dimension() == level.dimension() && !g.getKey().equals(at) && runs(server, g.getKey())) first = false;
        if (!first || !be.hasNetwork()) {
            if (net.gives.remove(at) != null) setDirty();
            weigh(be, motor, 0);
            return;
        }
        Gives me = net.gives.computeIfAbsent(at, k -> new Gives());
        var shaft = be.getOrCreateNetwork();
        float spare = Math.max(0, shaft.calculateCapacity() - (shaft.calculateStress() - motor.quicreate$weighs()));
        if (me.speed != speed || me.spare != spare) setDirty();
        me.speed = speed;
        me.spare = spare;
        me.seen = now;
        float used = 0;
        for (Takes t : net.takes.values()) used += t.used;
        weigh(be, motor, me == best(server, net, null) ? Math.min(used, spare) : 0);
    }

    private static void weigh(KineticBlockEntity be, Motor motor, float stress) {
        if (Math.abs(motor.quicreate$weighs() - stress) < 0.01F) return;
        motor.quicreate$weighs(stress);
        if (be.hasNetwork()) be.getOrCreateNetwork().updateStressFor(be, be.calculateStressApplied());
    }

    /** The fastest that gives: from another world, or from this one if its place is not loaded (Create Utilities joins them if it is). */
    private static Gives best(MinecraftServer server, Net net, ServerLevel to) {
        Gives best = null;
        long bestAt = 0;
        for (var e : net.gives.entrySet()) {
            Gives g = e.getValue();
            if (to != null && e.getKey().dimension() == to.dimension() && runs(server, e.getKey())) continue;
            long place = e.getKey().pos().asLong();
            if (best != null && (Math.abs(g.speed) < Math.abs(best.speed) || Math.abs(g.speed) == Math.abs(best.speed) && place <= bestAt)) continue;
            best = g;
            bestAt = place;
        }
        return best;
    }

    /** Forgets the motors that are gone, which is not those whose place is only unloaded. */
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 10 != 0) return;
        MinecraftServer server = e.getServer();
        VoidSpin all = of(server);
        int now = server.getTickCount();
        for (Net net : all.nets.values()) {
            net.takes.values().removeIf(t -> now - t.seen > GONE);
            for (var g : net.gives.entrySet()) if (!runs(server, g.getKey())) g.getValue().seen = now;
            if (net.gives.values().removeIf(g -> now - g.seen > GONE)) all.setDirty();
        }
        all.nets.values().removeIf(n -> n.gives.isEmpty() && n.takes.isEmpty());
    }

    private static VoidSpin load(CompoundTag tag) {
        VoidSpin v = new VoidSpin();
        for (Tag t : tag.getList("Motors", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Gives g = new Gives();
            g.speed = c.getFloat("Speed");
            g.spare = c.getFloat("Spare");
            v.nets.computeIfAbsent(NetworkKey.deserialize(c.getCompound("Network")), k -> new Net()).gives.put(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(c.getString("World"))), BlockPos.of(c.getLong("At"))), g);
        }
        return v;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();
        nets.forEach((key, net) -> net.gives.forEach((at, g) -> {
            CompoundTag c = new CompoundTag();
            c.put("Network", key.serialize());
            c.putString("World", at.dimension().location().toString());
            c.putLong("At", at.pos().asLong());
            c.putFloat("Speed", g.speed);
            c.putFloat("Spare", g.spare);
            list.add(c);
        }));
        tag.put("Motors", list);
        return tag;
    }
}
