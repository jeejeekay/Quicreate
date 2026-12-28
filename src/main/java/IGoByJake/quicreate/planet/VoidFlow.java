package IGoByJake.quicreate.planet;

import IGoByJake.quicreate.ConfigManager;
import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import me.duquee.createutilities.blocks.voidtypes.tank.VoidTank;
import me.duquee.createutilities.blocks.voidtypes.tank.VoidTankTileEntity;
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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A Void Tank that something is pumped into goes on filling after its place has been unloaded, at the rate it last had. Only liquids, and only
 * what goes in: what is drawn out somewhere that is not loaded is not drawn. Remembered for each tank block that is pumped into:
 * its network, what came, and how much a tick. Measured only while there was room for it, so that a full tank does not count as a pump that stands still.
 */
public final class VoidFlow extends SavedData {
    private static final String NAME = "quicreate_void_flow";
    /** Over how many ticks a rate is taken. */
    private static final int LONG = 40;

    private final Map<GlobalPos, Meter> meters = new HashMap<>();

    private static final class Meter {
        NetworkKey key;
        FluidStack what = FluidStack.EMPTY;
        /** mB a tick. */
        float rate;
        // of the ticks being measured
        int now, ticks, sum;
        boolean full;
        float rest;
    }

    private static VoidFlow of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(VoidFlow::load, VoidFlow::new, NAME);
    }

    // ------------------------------------------------------------------ while the place is loaded

    /** The tank as whatever is next to this block sees it. */
    public static IFluidHandler metered(ServerLevel level, VoidTankTileEntity block, Supplier<NetworkKey> key) {
        IFluidHandler tank = block.getFluidStorage();
        GlobalPos at = GlobalPos.of(level.dimension(), block.getBlockPos().immutable());
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return tank.getTanks();
            }

            @Override
            public @NotNull FluidStack getFluidInTank(int i) {
                return tank.getFluidInTank(i);
            }

            @Override
            public int getTankCapacity(int i) {
                return tank.getTankCapacity(i);
            }

            @Override
            public boolean isFluidValid(int i, @NotNull FluidStack f) {
                return tank.isFluidValid(i, f);
            }

            @Override
            public int fill(FluidStack f, FluidAction action) {
                int in = tank.fill(f, action);
                if (!f.isEmpty() && !block.isRemoved()) of(level.getServer()).came(at, key.get(), f, action.execute() ? in : 0, in < f.getAmount());
                return in;
            }

            @Override
            public @NotNull FluidStack drain(FluidStack f, FluidAction action) {
                return tank.drain(f, action);
            }

            @Override
            public @NotNull FluidStack drain(int most, FluidAction action) {
                return tank.drain(most, action);
            }
        };
    }

    private void came(GlobalPos at, NetworkKey key, FluidStack what, int much, boolean full) {
        Meter m = meters.computeIfAbsent(at, k -> new Meter());
        if (!key.equals(m.key) || !m.what.isFluidEqual(what)) {
            m.key = key;
            m.what = new FluidStack(what, 1);
            m.rate = m.ticks = m.sum = m.now = 0;
        }
        m.now += much;
        m.full |= full;
    }

    // ------------------------------------------------------------------ every tick

    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) of(e.getServer()).run(e.getServer());
    }

    private void run(MinecraftServer server) {
        if (meters.isEmpty()) return;
        boolean second = server.getTickCount() % 20 == 0, on = ConfigManager.VOID_TANKS_FILL.get();
        for (Iterator<Map.Entry<GlobalPos, Meter>> all = meters.entrySet().iterator(); all.hasNext(); ) {
            var e = all.next();
            Meter m = e.getValue();
            BlockPos at = e.getKey().pos();
            ServerLevel level = server.getLevel(e.getKey().dimension());
            if (level == null) continue;
            if (level.shouldTickBlocksAt(ChunkPos.asLong(at))) {             // it runs by itself: see how fast
                if (!m.full) {
                    m.sum += m.now;
                    if (++m.ticks >= LONG) {
                        float rate = m.sum / (float) m.ticks;
                        if (rate != m.rate) setDirty();
                        m.rate = rate;
                        m.ticks = m.sum = 0;
                    }
                }
                m.now = 0;
                m.full = false;
                if (second && level.isLoaded(at) && (!(level.getBlockEntity(at) instanceof VoidTankTileEntity) || m.rate == 0 && m.ticks == 0)) {    // broken, or nothing comes any more
                    all.remove();
                    setDirty();
                }
            } else if (second && on && m.rate > 0) {
                VoidTank tank = CreateUtilities.VOID_TANKS_DATA.computeStorageIfAbsent(m.key);
                m.rest = Math.min(m.rest + m.rate * 20, 64000);
                int much = (int) m.rest;
                m.rest -= much;
                if (much > 0 && tank.getSpace() > 0) tank.fill(new FluidStack(m.what, much), IFluidHandler.FluidAction.EXECUTE);
                m.now = m.ticks = m.sum = 0;
                m.full = false;
            }
        }
    }

    // ------------------------------------------------------------------ kept with the world

    private static VoidFlow load(CompoundTag tag) {
        VoidFlow f = new VoidFlow();
        for (Tag t : tag.getList("Tanks", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Meter m = new Meter();
            m.key = NetworkKey.deserialize(c.getCompound("Network"));
            m.what = FluidStack.loadFluidStackFromNBT(c.getCompound("Fluid"));
            m.rate = c.getFloat("Rate");
            if (!m.what.isEmpty()) f.meters.put(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(c.getString("World"))), BlockPos.of(c.getLong("At"))), m);
        }
        return f;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag) {
        ListTag list = new ListTag();
        meters.forEach((at, m) -> {
            if (m.rate <= 0) return;
            CompoundTag c = new CompoundTag();
            c.putString("World", at.dimension().location().toString());
            c.putLong("At", at.pos().asLong());
            c.put("Network", m.key.serialize());
            c.put("Fluid", m.what.writeToNBT(new CompoundTag()));
            c.putFloat("Rate", m.rate);
            list.add(c);
        });
        tag.put("Tanks", list);
        return tag;
    }
}
