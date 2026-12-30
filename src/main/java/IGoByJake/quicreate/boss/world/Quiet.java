package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.earth.Driftback;
import IGoByJake.quicreate.boss.earth.Drifting;
import IGoByJake.quicreate.boss.earth.Wreckhermit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The general rule for every boss's home: as long as the boss lives, nothing hostile turns up there by itself. Once it is beaten the
 * place is like any other, and what lives round it moves in.
 */
public final class Quiet {
    /** How far off the shore of an island this goes. The drowned come ashore at night, so the sea round it counts too. */
    private static final int SHORE = 24;

    private Quiet() {
    }

    public static boolean at(ServerLevel l, BlockPos at) {
        var structures = l.structureManager();
        for (var e : structures.getAllStructuresAt(at).keySet()) {
            boolean whole = e instanceof ArenaStructure;           // with its ways in and its sinkhole; of a building with one under it only the hall
            if (!whole && !(e instanceof LairBelowStructure) && !(e instanceof IGoByJake.quicreate.caves.OutsideHoodooStructure)) continue;
            var start = structures.getStructureAt(at, e);
            if (!start.isValid()) continue;
            for (var piece : start.getPieces()) if (piece instanceof ArenaPiece a && (whole || a.getBoundingBox().isInside(at)) && lives(l, a)) return true;
        }
        return l.dimension() == Level.OVERWORLD && island(l, at);
    }

    /** The islands at sea. Some of them came later, and no structure tells of those. */
    private static boolean island(ServerLevel l, BlockPos at) {
        if (Math.abs(at.getY() - l.getSeaLevel()) > 32) return false;
        int most = Math.max(Arenas.SHOALS.out, Arenas.ISLE.out) + SHORE;
        for (PhasedBoss b : l.getEntitiesOfClass(PhasedBoss.class, new AABB(at).inflate(most, 48, most), b -> b.isAlive() && (b instanceof Driftback || b instanceof Wreckhermit)))
            if (Math.hypot(b.getX() - at.getX(), b.getZ() - at.getZ()) < (b instanceof Driftback ? Arenas.ISLE : Arenas.SHOALS).out + SHORE) return true;
        return Drifting.of(l).unknown(l, at, SHORE);
    }

    /** Is the boss of this one still alive? While nobody can tell, because its land is not there, it is. */
    private static boolean lives(ServerLevel l, ArenaPiece a) {
        return unknown(l, a.centre()) || !l.getEntitiesOfClass(PhasedBoss.class, new AABB(a.centre()).inflate(a.arena().out + 32, 48, a.arena().out + 32), PhasedBoss::isAlive).isEmpty();
    }

    /** Is the land at the middle of it not there, or not yet what lives on it? */
    public static boolean unknown(ServerLevel l, BlockPos centre) {
        return l.getChunkSource().getChunkNow(centre.getX() >> 4, centre.getZ() >> 4) == null || !l.areEntitiesLoaded(ChunkPos.asLong(centre));
    }
}
