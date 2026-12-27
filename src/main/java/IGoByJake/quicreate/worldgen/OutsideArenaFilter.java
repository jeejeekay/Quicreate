package IGoByJake.quicreate.worldgen;

import IGoByJake.quicreate.boss.world.ArenaPiece;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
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
        if (!(context.getLevel() instanceof WorldGenRegion region)) return true;
        StructureManager all = region.getLevel().structureManager().forWorldGenRegion(region);
        ChunkPos here = new ChunkPos(pos);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (StructureStart s : all.startsForStructure(new ChunkPos(here.x + x, here.z + z), t -> t.type() == IGoByJake.quicreate.boss.Bosses.ARENA.get()))
            for (StructurePiece p : s.getPieces()) if (p instanceof ArenaPiece a && a.near(pos, REACH)) return false;
        return true;
    }

    @Override
    public PlacementModifierType<?> type() {
        return QuicreateWorldgen.OUTSIDE_ARENA.get();
    }
}
