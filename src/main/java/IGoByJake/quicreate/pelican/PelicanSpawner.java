package IGoByJake.quicreate.pelican;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.QuicreateContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/**
 * There is one pelican per world, ever. It is not saved in chunks: the world's saved data keeps it (its full
 * entity data, refreshed every second while it is around), and it is brought back near a player whenever it
 * isn't loaded, so it always turns up where someone is. If it dies, that is recorded and no pelican comes again.
 *
 * <p>Each player's first gift (quicreate:gameplay/pelican/first_gift: 9 string, the island's first string) is
 * still handed to it at a random moment in that player's first few minutes; if the pelican is with someone else,
 * it flies over to the player who needs it.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class PelicanSpawner {
    private static final String KEY = "quicreate_pelican";
    /** Pack settings: where the pelican lives and how soon the first gift arrives. */
    private static final java.util.Set<String> DIMENSIONS = java.util.Set.of("minecraft:overworld");
    private static final int FIRST_GIFT_SECONDS = 300;

    private PelicanSpawner() {}

    /** The world's pelican record, kept in the overworld's saved data. */
    public static final class Record extends SavedData {
        UUID id;
        CompoundTag entity;
        boolean dead;

        static Record load(CompoundTag tag) {
            Record r = new Record();
            if (tag.hasUUID("Id")) r.id = tag.getUUID("Id");
            if (tag.contains("Entity")) r.entity = tag.getCompound("Entity");
            r.dead = tag.getBoolean("Dead");
            return r;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (this.id != null) tag.putUUID("Id", this.id);
            if (this.entity != null) tag.put("Entity", this.entity);
            tag.putBoolean("Dead", this.dead);
            return tag;
        }
    }

    private static Record record(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(Record::load, Record::new, KEY);
    }

    private static CompoundTag data(Player p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persisted.contains(KEY)) persisted.put(KEY, new CompoundTag());
        return persisted.getCompound(KEY);
    }

    public static void markFirstGiftDelivered(Player p) {
        data(p).putBoolean("Delivered", true);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Pelican p && p.level() instanceof ServerLevel level) {
            Record r = record(level);
            r.dead = true;
            r.entity = null;
            r.setDirty();
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        if (!DIMENSIONS.contains(level.dimension().location().toString())) return;
        Record r = record(level);

        CompoundTag d = data(player);
        int seconds = d.getInt("Seconds") + 1;
        d.putInt("Seconds", seconds);
        if (!d.contains("GiftAt")) d.putInt("GiftAt", 45 + player.getRandom().nextInt(Math.max(1, FIRST_GIFT_SECONDS - 150)));
        boolean firstDue = !d.getBoolean("Delivered") && seconds >= d.getInt("GiftAt");

        // Only one: any other pelican (from before this rule, or a spawn egg) is sent away.
        Pelican mine = r.id == null ? null : level.getEntity(r.id) instanceof Pelican p ? p : null;
        for (Pelican other : level.getEntitiesOfClass(Pelican.class, player.getBoundingBox().inflate(96))) {
            if (mine == null && !r.dead) {
                mine = other;
                r.id = other.getUUID();
                r.setDirty();
            } else if (other != mine) {
                other.discard();
            }
        }
        if (r.dead) return;

        // Not loaded anywhere: bring it back near this player (first appearance after half a minute).
        if (mine == null && (seconds >= 30 || firstDue) && (firstDue || seconds % 10 == 0)) {
            mine = spawn(level, player, r);
        }
        if (mine == null) return;
        r.entity = mine.saveWithoutId(new CompoundTag());
        r.setDirty();

        // First gift: hand it to the pelican if it isn't already bringing one; retry every two minutes until it
        // arrives. If it is off with someone far away, it comes over.
        if (firstDue && seconds >= d.getInt("NextTry") && !mine.busyDelivering()) {
            if (mine.distanceTo(player) > 96) {
                mine.discard();
                mine = spawn(level, player, r);
                if (mine == null) return;
            }
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, player.position())
                    .withParameter(LootContextParams.THIS_ENTITY, mine)
                    .create(LootContextParamSets.GIFT);
            mine.queueGift(player, level.getServer().getLootData().getLootTable(Pelican.FIRST_GIFT).getRandomItems(params), true);
            d.putInt("NextTry", seconds + 120);
        }
    }

    /** Brings the world's pelican in near the player, from its saved data if it has been around before. */
    private static Pelican spawn(ServerLevel level, ServerPlayer player, Record r) {
        double a = player.getRandom().nextDouble() * Math.PI * 2;
        double x = player.getX() + Math.cos(a) * 28;
        double z = player.getZ() + Math.sin(a) * 28;
        double y = Math.min(level.getMaxBuildHeight() - 4, player.getY() + 14);
        Pelican g = QuicreateContent.PELICAN.get().create(level);
        if (g == null) return null;
        boolean known = r.entity != null;
        if (known) g.load(r.entity);
        g.moveTo(x, y, z, (float) Math.toDegrees(-a), 0);
        g.setDeltaMovement(0, 0, 0);
        if (!known) g.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.EVENT, null, null);
        Entity same = level.getEntity(g.getUUID());
        if (same != null) same.discard();
        if (!level.addFreshEntity(g)) return null;
        r.id = g.getUUID();
        r.setDirty();
        return g;
    }
}
