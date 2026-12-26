package IGoByJake.quicreate.boss.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Whatever a boss puts into the world goes in through here, at the very end of the tick. The game tells every player about a new thing in the
 * moment it is added; what is said about it afterwards ({@code Ray.cast(...).wet()}, {@code Field.warn(...).breaks()}) comes too late, and for
 * a tick or two they see something else. So: described first, added then. It lives from the next tick on, as it always did.
 */
public final class Enters {
    private static final Queue<Entity> WAITING = new ArrayDeque<>();

    private Enters() {
    }

    public static <T extends Entity> T soon(T what) {
        if (!what.level().isClientSide) WAITING.add(what);
        return what;
    }

    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.level.isClientSide && !WAITING.isEmpty()) into(event.level);
    }

    private static void into(Level level) {
        for (int n = WAITING.size(); n > 0; n--) {
            Entity e = WAITING.remove();
            if (e.isRemoved()) continue;                           // over before it began
            if (e.level() == level) level.addFreshEntity(e);
            else if (e.level().getServer() == level.getServer()) WAITING.add(e);       // another world's turn; of a game that has been closed, forgotten
        }
    }
}
