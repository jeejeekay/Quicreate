package IGoByJake.quicreate.worldgen;

import IGoByJake.quicreate.boss.world.ArenaPiece;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * Not in a boss's arena, and not so close to one that it would grow into it. An arena is built chunk by chunk, after everything else in
 * that chunk; what grows in the chunk next to it a moment later reaches over the edge, and nothing takes it out again.
 */
public class OutsideArenaFilter extends PlacementFilter {
    private static final OutsideArenaFilter ONE = new OutsideArenaFilter();
    public static final Codec<OutsideArenaFilter> CODEC = Codec.unit(() -> ONE);
    /** As far as one of those spires reaches. */
    private static final int REACH = 9;

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        ChunkPos here = new ChunkPos(pos);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (ArenaPiece a : arenas(context.getLevel(), new ChunkPos(here.x + x, here.z + z))) if (a.near(pos, REACH)) return false;
        return true;
    }

    /**
     * Every arena that reaches into this chunk, while it is being made. The game's own way to ask fails, and takes the whole game down with
     * it, when a building begins eight chunks from a neighbour of the chunk in hand: that is one more than can be reached from there. Such
     * a one is passed over.
     */
    public static java.util.List<ArenaPiece> arenas(net.minecraft.world.level.LevelAccessor level, ChunkPos chunk) {
        java.util.List<ArenaPiece> out = new java.util.ArrayList<>();
        if (!(level instanceof WorldGenRegion region) || !region.hasChunk(chunk.x, chunk.z)) return out;
        for (var e : region.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
            // the Captive Fossil's hall belongs to the small pyramid over it, which is wrapped in turn to keep it out of the mazes
            if (!(e.getKey() instanceof IGoByJake.quicreate.boss.world.ArenaStructure || e.getKey() instanceof IGoByJake.quicreate.boss.world.LairBelowStructure || e.getKey() instanceof IGoByJake.quicreate.caves.OutsideHoodooStructure)) continue;
            for (long at : e.getValue()) {
                int x = ChunkPos.getX(at), z = ChunkPos.getZ(at);
                if (!region.hasChunk(x, z)) continue;
                StructureStart s = region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(e.getKey());
                if (s != null && s.isValid()) for (StructurePiece p : s.getPieces()) if (p instanceof ArenaPiece a) out.add(a);
            }
        }
        return out;
    }

    @Override
    public PlacementModifierType<?> type() {
        return QuicreateWorldgen.OUTSIDE_ARENA.get();
    }
}
