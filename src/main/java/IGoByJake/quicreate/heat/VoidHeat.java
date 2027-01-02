package IGoByJake.quicreate.heat;

import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler.NetworkKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** The heat that Void Heat Pumps of one frequency and owner share, in whatever dimension they stand. Kept with the overworld. */
public final class VoidHeat extends SavedData {
    private static final String ID = "quicreate_void_heat";
    private final Map<NetworkKey, Float> heat = new HashMap<>();

    public static VoidHeat get(Level level) {
        ServerLevel overworld = ((ServerLevel) level).getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(VoidHeat::load, VoidHeat::new, ID);
    }

    public float of(NetworkKey key) {
        return heat.getOrDefault(key, 0F);
    }

    public void set(NetworkKey key, float amount) {
        if (amount == of(key)) return;
        if (amount > 0) heat.put(key, amount);
        else heat.remove(key);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        heat.forEach((key, amount) -> {
            CompoundTag t = new CompoundTag();
            t.put("Key", key.serialize());
            t.putFloat("Heat", amount);
            list.add(t);
        });
        tag.put("Stores", list);
        return tag;
    }

    private static VoidHeat load(CompoundTag tag) {
        VoidHeat v = new VoidHeat();
        for (Tag e : tag.getList("Stores", Tag.TAG_COMPOUND)) v.heat.put(NetworkKey.deserialize(((CompoundTag) e).getCompound("Key")), ((CompoundTag) e).getFloat("Heat"));
        return v;
    }
}
