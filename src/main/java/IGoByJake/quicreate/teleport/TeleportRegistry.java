package IGoByJake.quicreate.teleport;

import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every Teleporter Node in the world, in every dimension, with its network and name. Kept with the overworld's
 * saved data so nodes in unloaded chunks still show as destinations; each loaded node refreshes its own entry
 * every second, and an entry whose block is gone is dropped when someone tries to go there.
 */
public final class TeleportRegistry extends SavedData {

    private static final String ID = "quicreate_teleporters";

    /** One node. {@code key} is the Create Utilities network key (frequencies + owner). */
    public record Node(ResourceKey<Level> dimension, BlockPos pos, VoidMotorNetworkHandler.NetworkKey key, String name) {
    }

    private final Map<String, Node> nodes = new LinkedHashMap<>();

    public static TeleportRegistry get(Level level) {
        ServerLevel overworld = ((ServerLevel) level).getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(TeleportRegistry::load, TeleportRegistry::new, ID);
    }

    private static String id(ResourceKey<Level> dim, BlockPos pos) {
        return dim.location() + "|" + pos.asLong();
    }

    void update(TeleporterNodeBlockEntity be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        Node now = new Node(level.dimension(), be.getBlockPos().immutable(), be.networkKey(), be.name());
        Node old = nodes.put(id(now.dimension(), now.pos()), now);
        if (!now.equals(old)) setDirty();
    }

    void remove(Level level, BlockPos pos) {
        if (nodes.remove(id(level.dimension(), pos)) != null) setDirty();
    }

    void remove(Node node) {
        if (nodes.remove(id(node.dimension(), node.pos())) != null) setDirty();
    }

    /** The other nodes on this network, sorted by dimension then name. */
    List<Node> destinations(ResourceKey<Level> fromDim, BlockPos fromPos, VoidMotorNetworkHandler.NetworkKey key) {
        List<Node> out = new ArrayList<>();
        for (Node n : nodes.values()) {
            if (n.dimension().equals(fromDim) && n.pos().equals(fromPos)) continue;
            if (n.key().equals(key)) out.add(n);
        }
        out.sort((a, b) -> {
            int d = a.dimension().location().toString().compareTo(b.dimension().location().toString());
            return d != 0 ? d : a.name().compareToIgnoreCase(b.name());
        });
        return out;
    }

    Node find(ResourceKey<Level> dim, BlockPos pos) {
        return nodes.get(id(dim, pos));
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Node n : nodes.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("Dim", n.dimension().location().toString());
            t.put("Pos", NbtUtils.writeBlockPos(n.pos()));
            t.put("Key", n.key().serialize());
            t.putString("Name", n.name());
            list.add(t);
        }
        tag.put("Nodes", list);
        return tag;
    }

    private static TeleportRegistry load(CompoundTag tag) {
        TeleportRegistry r = new TeleportRegistry();
        for (Tag e : tag.getList("Nodes", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) e;
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
            if (dim == null) continue;
            Node n = new Node(ResourceKey.create(Registries.DIMENSION, dim), NbtUtils.readBlockPos(t.getCompound("Pos")),
                    VoidMotorNetworkHandler.NetworkKey.deserialize(t.getCompound("Key")), t.getString("Name"));
            r.nodes.put(id(n.dimension(), n.pos()), n);
        }
        return r;
    }
}
