package IGoByJake.quicreate.caves;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Saved with the Mars level: for each hoodoo field, the game times at which bottled storms come back. A bottled
 * storm leaves its field one storm short until its time passes, even across restarts.
 */
public class SandstormData extends SavedData {

    private static final String NAME = "quicreate_sandstorms";
    private final Map<Long, List<Long>> respawns = new HashMap<>();

    public static SandstormData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SandstormData::load, SandstormData::new, NAME);
    }

    /** A storm of this field was bottled: it comes back at the given game time. */
    public void bottled(long field, long backAt) {
        respawns.computeIfAbsent(field, k -> new ArrayList<>()).add(backAt);
        setDirty();
    }

    /** How many of this field's storms are still away (bottled, not back yet). Forgets the ones that are back. */
    public int away(long field, long now) {
        List<Long> list = respawns.get(field);
        if (list == null) return 0;
        if (list.removeIf(t -> t <= now)) setDirty();
        if (list.isEmpty()) respawns.remove(field);
        return list.size();
    }

    private static SandstormData load(CompoundTag tag) {
        SandstormData d = new SandstormData();
        for (Tag t : tag.getList("fields", Tag.TAG_COMPOUND)) {
            CompoundTag f = (CompoundTag) t;
            List<Long> times = new ArrayList<>();
            for (long v : f.getLongArray("back")) times.add(v);
            d.respawns.put(f.getLong("field"), times);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        respawns.forEach((field, times) -> {
            CompoundTag f = new CompoundTag();
            f.putLong("field", field);
            f.putLongArray("back", times.stream().mapToLong(Long::longValue).toArray());
            list.add(f);
        });
        tag.put("fields", list);
        return tag;
    }
}
