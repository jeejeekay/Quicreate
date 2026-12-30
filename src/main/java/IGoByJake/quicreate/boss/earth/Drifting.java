package IGoByJake.quicreate.boss.earth;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.world.Arena;
import IGoByJake.quicreate.boss.world.Arenas;
import IGoByJake.quicreate.boss.world.Isles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;

import javax.annotation.Nullable;

/**
 * An island near home that is there on some days and not on others. It comes and goes only while nobody can see it: they are asleep,
 * far away, or looking the other way. While anybody is on it or has built on it, it stays. When what it was has been beaten, that
 * island stays for good, and some days later there is another one.
 * <p>
 * A world that is older than the sandbank near its middle gets that in the same way.
 */
public final class Drifting extends SavedData {
    /** How far from where the world begins, how often it looks, and how long it stays and stays away: all in ticks but the first. */
    private static final int NEAR = 80, FAR = 128, EVERY = 40, DAY = 24000;
    /** How much open water it wants round it. */
    private static final int ROOM = 9;
    /** Nobody nearer than this may be about; from beyond the other nobody sees it. */
    private static final int CLOSE = 48, SIGHT = 230;
    /** It is never nearer than this to where a Wreckhermit or another Driftback lives: nobody wants to fight two at once. */
    private static final int APART = 128;
    private static final ResourceKey<Structure> SHOALS = ResourceKey.create(Registries.STRUCTURE, Bosses.id("wreck_shoals_near"));

    /** Where it is now, and when it means to change that. Null: it is away. */
    @Nullable
    private BlockPos at;
    private long until = -1;
    /** The spot it is making for, while the land there is being fetched. */
    @Nullable
    private BlockPos next;
    private boolean shoals;
    /** Where the sandbank was put into a world that was there before it. */
    @Nullable
    private BlockPos bank;
    /** Islands that stay for good, because what they were has been beaten. */
    private final java.util.Set<BlockPos> stay = new java.util.HashSet<>();

    public static Drifting of(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(Drifting::read, Drifting::new, "quicreate_drifting_isle");
    }

    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel l && l.dimension() == Level.OVERWORLD && l.getGameTime() % EVERY == 0) of(l).looks(l);
    }

    /** Everyone has slept through the night: the best time of all for it. */
    public static void slept(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        Drifting d = of(l);
        d.until -= DAY / 2;
        d.looks(l);
    }

    @Nullable
    public BlockPos at() {
        return at;
    }

    /** For a test: as if its time had come. */
    public void now(ServerLevel l) {
        until = l.getGameTime() - 1;
    }

    /** For a test: one try at a place for it. */
    @Nullable
    public static BlockPos tries(ServerLevel l) {
        return spot(l, Arenas.ISLE, of(l).bank);
    }

    /** This island is here for good. */
    public void stays(BlockPos c) {
        stay.add(c.immutable());
        setDirty();
    }

    /** Is this on one of the islands it looks after, or no farther than that from its shore? */
    public boolean near(BlockPos p, int by) {
        if (at != null && near(p, at, Arenas.ISLE.out + by) || bank != null && near(p, bank, Arenas.SHOALS.out + by)) return true;
        for (BlockPos c : stay) if (near(p, c, Arenas.ISLE.out + by)) return true;
        return false;
    }

    private static boolean near(BlockPos p, BlockPos c, int by) {
        return Math.hypot(p.getX() - c.getX(), p.getZ() - c.getZ()) < by;
    }

    public void looks(ServerLevel l) {
        long now = l.getGameTime();
        if (until < 0) wait(l, 0.4, 0.5);
        if (!shoals) older(l);
        else if (bank == null) {                                   // put there by an earlier version, which did not write down where
            BlockPos s = l.getSharedSpawnPos();
            l.getEntitiesOfClass(Wreckhermit.class, new AABB(s).inflate(FAR + APART, 120, FAR + APART), Entity::isAlive).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(s.getX(), e.getY(), s.getZ()))).ifPresent(e -> {
                bank = BlockPos.containing(e.middle());
                setDirty();
            });
        }
        if (at != null) {
            if (now >= until && l.isLoaded(at)) goes(l);
            else if (now >= until + DAY && !l.isLoaded(at)) holds(l, at, true);      // nobody has been there for a long time
            return;
        }
        if (now < until) return;
        Arena isle = Arenas.ISLE;
        if (next == null) {
            next = spot(l, isle, bank);
            if (next != null) {
                holds(l, next, true);
                setDirty();
            }
            return;
        }
        if (!here(l, next, isle.out + ROOM)) return;
        BlockPos c = next;
        next = null;
        if (open(l, c, isle.out + ROOM) && unseen(l, c)) {
            isle.rises(l, c);
            at = c;
            wait(l, 1.5, 3);
        } else wait(l, 0.04, 0.08);                                // somewhere else, a little later
        holds(l, c, false);
        setDirty();
    }

    private void wait(ServerLevel l, double least, double more) {
        until = l.getGameTime() + (long) (DAY * (least + l.random.nextDouble() * more));
        setDirty();
    }

    // ------------------------------------------------------------------ going

    private void goes(ServerLevel l) {
        Arena isle = Arenas.ISLE;
        if (!here(l, at, isle.out) || !unseen(l, at)) return;
        AABB all = new AABB(at).inflate(isle.out, 20, isle.out);
        var beasts = l.getEntitiesOfClass(Driftback.class, all, b -> !b.dying());
        if (beasts.isEmpty()) {                                    // beaten: what is left is only an island
            holds(l, at, false);
            stays(at);
            at = null;
            wait(l, 4, 6);
            return;
        }
        if (beasts.stream().anyMatch(b -> !b.asleep()) || settled(l, all)) {
            holds(l, at, false);
            wait(l, 0.5, 0.5);
            return;
        }
        beasts.forEach(Entity::discard);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = isle.top; y >= isle.deep; y--) for (int x = -isle.out; x <= isle.out; x++) for (int z = -isle.out; z <= isle.out; z++)
            if (isle.at(x, y, z) != null) l.setBlock(p.setWithOffset(at, x, y, z), (y <= DriftIsle.SEA ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2 | 16);
        holds(l, at, false);
        at = null;
        wait(l, 0.5, 2);
    }

    /** Has anybody made themselves at home on it? What they have dug up does not matter; what they have put there does. */
    private boolean settled(ServerLevel l, AABB all) {
        for (Entity e : l.getEntities((Entity) null, all)) {
            if (e instanceof Mob m ? m.hasCustomName() || m.isLeashed() || m instanceof TamableAnimal t && t.isTame() : e instanceof Player || e instanceof ArmorStand || e instanceof HangingEntity || e instanceof Boat || e instanceof AbstractMinecart) return true;
        }
        Arena isle = Arenas.ISLE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = isle.deep; y <= isle.top; y++) for (int x = -isle.out; x <= isle.out; x++) for (int z = -isle.out; z <= isle.out; z++) {
            BlockState was = isle.at(x, y, z), is = l.getBlockState(p.setWithOffset(at, x, y, z));
            if (was == null || is.is(was.getBlock()) || is.canBeReplaced() || is.is(Blocks.LIGHT)) continue;
            BlockState over = isle.at(x, y + 1, z);
            if (is.is(Blocks.STONE) && over != null && over.getBlock() instanceof net.minecraft.world.level.block.Fallable) continue;      // that is what its sand lies on: Arena.firm
            if (!was.canOcclude() && !is.is(net.minecraft.tags.BlockTags.LEAVES) && !is.is(net.minecraft.tags.BlockTags.SAND) || is.hasBlockEntity()) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ coming

    /** Somewhere round where the world begins, on open sea, and well away from the other one and from all that live somewhere for good; null if this try was none. */
    @Nullable
    private static BlockPos spot(ServerLevel l, Arena what, @Nullable BlockPos other) {
        BlockPos spawn = l.getSharedSpawnPos();
        double a = l.random.nextDouble() * Math.PI * 2, r = NEAR + l.random.nextDouble() * (FAR - NEAR);
        BlockPos c = new BlockPos(spawn.getX() + (int) (Math.cos(a) * r), l.getSeaLevel() - 1 - (what == Arenas.ISLE ? DriftIsle.SEA : Shoals.SEA), spawn.getZ() + (int) (Math.sin(a) * r));
        if (Isles.off(l, c, what == Arenas.ISLE) < APART || other != null && Math.hypot(other.getX() - c.getX(), other.getZ() - c.getZ()) < APART) return null;
        AABB round = new AABB(c).inflate(APART, 60, APART);        // and from any that came into this world before there was such a rule
        if (!l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, round, e -> what == Arenas.ISLE ? e instanceof Wreckhermit : e instanceof Driftback).isEmpty()) return null;
        return unseen(l, c) ? c : null;
    }

    /** Has all the land it needs been fetched? */
    private static boolean here(ServerLevel l, BlockPos c, int out) {
        for (int x = c.getX() - out >> 4; x <= c.getX() + out >> 4; x++) for (int z = c.getZ() - out >> 4; z <= c.getZ() + out >> 4; z++) if (l.getChunkSource().getChunkNow(x, z) == null) return false;
        return true;
    }

    private static void holds(ServerLevel l, BlockPos c, boolean on) {
        int out = Arenas.ISLE.out + ROOM;
        for (int x = c.getX() - out >> 4; x <= c.getX() + out >> 4; x++) for (int z = c.getZ() - out >> 4; z <= c.getZ() + out >> 4; z++) l.setChunkForced(x, z, on);
    }

    /** Nothing but water here, with sky over it. */
    private static boolean open(ServerLevel l, BlockPos c, int out) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int sea = l.getSeaLevel() - 1;
        for (int x = -out; x <= out; x += 2) for (int z = -out; z <= out; z += 2) {
            if (x * x + z * z > out * out) continue;
            for (int y = sea - 14; y <= sea; y += y == sea - 2 ? 1 : 2) if (!l.getFluidState(p.set(c.getX() + x, y, c.getZ() + z)).is(FluidTags.WATER) || !l.getBlockState(p).is(Blocks.WATER)) return false;
            for (int y = sea + 1; y < sea + 14; y += 2) if (!l.getBlockState(p.set(c.getX() + x, y, c.getZ() + z)).isAir()) return false;
        }
        return true;
    }

    /** Would nobody notice? */
    static boolean unseen(ServerLevel l, BlockPos c) {
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator()) continue;
            Vec3 d = Vec3.atCenterOf(c).subtract(p.getEyePosition()).multiply(1, 0, 1);
            double far = d.length();
            if (far > SIGHT) continue;
            if (far < CLOSE) return false;
            if (!p.isSleeping() && d.scale(1 / far).dot(Vec3.directionFromRotation(0, p.getYRot())) > -0.1) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ worlds that were there before

    private void older(ServerLevel l) {
        var home = l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(Bosses.id("wreck_shoals_near"));
        var kind = l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(SHOALS);
        if (home == null || kind == null || !(home.placement() instanceof Isles.NearSpawn near)) {
            shoals = true;
            return;
        }
        ChunkPos p = near.chunk(l.getSeed());
        var chunk = l.getChunkSource().getChunkNow(p.x, p.z);
        if (chunk == null) return;                                 // not made yet, or nobody there: later
        var start = l.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), kind, chunk);
        if (start != null && start.isValid()) {
            shoals = true;
            setDirty();
            return;
        }
        if (l.getGameTime() % 200 != 0) return;
        BlockPos c = spot(l, Arenas.SHOALS, at != null ? at : next);
        if (c == null || !here(l, c, Arenas.SHOALS.out + ROOM) || !open(l, c, Arenas.SHOALS.out + ROOM)) return;
        Arenas.SHOALS.rises(l, c);
        bank = c;
        shoals = true;
        setDirty();
    }

    // ------------------------------------------------------------------ saving

    private static Drifting read(CompoundTag tag) {
        Drifting d = new Drifting();
        d.at = tag.contains("At") ? NbtUtils.readBlockPos(tag.getCompound("At")) : null;
        d.until = tag.getLong("Until");
        d.shoals = tag.getBoolean("Shoals");
        d.next = tag.contains("Next") ? NbtUtils.readBlockPos(tag.getCompound("Next")) : null;
        d.bank = tag.contains("Bank") ? NbtUtils.readBlockPos(tag.getCompound("Bank")) : null;
        for (long c : tag.getLongArray("Stay")) d.stay.add(BlockPos.of(c));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (at != null) tag.put("At", NbtUtils.writeBlockPos(at));
        if (next != null) tag.put("Next", NbtUtils.writeBlockPos(next));      // the land it has asked for stays fetched until it has said what comes of it
        if (bank != null) tag.put("Bank", NbtUtils.writeBlockPos(bank));
        tag.putLongArray("Stay", stay.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLong("Until", until);
        tag.putBoolean("Shoals", shoals);
        return tag;
    }
}
