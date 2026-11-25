package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Wraps another structure ({@code base}) and drops it if any of its pieces would reach onto a Venus volcano (its
 * foot or the shoulder over its factory, with {@code margin} blocks to spare). Used for the structures that can
 * generate on Venus (the Umvuthana Grove), so no volcano swallows one. The structure keeps its id, so locating
 * and advancements still work.
 */
public class OutsideVolcanoStructure extends Structure {

    public static final Codec<OutsideVolcanoStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            Structure.DIRECT_CODEC.fieldOf("base").forGetter(s -> s.base),
            Codec.intRange(0, 256).optionalFieldOf("margin", 16).forGetter(s -> s.margin)
    ).apply(i, OutsideVolcanoStructure::new));

    private final Structure base;
    private final int margin;

    public OutsideVolcanoStructure(StructureSettings settings, Structure base, int margin) {
        super(settings);
        this.base = base;
        this.margin = margin;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        StructureStart start = this.base.generate(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(), ctx.randomState(),
                ctx.structureTemplateManager(), ctx.seed(), ctx.chunkPos(), 0, ctx.heightAccessor(), ctx.validBiome());
        if (!start.isValid()) return Optional.empty();
        List<StructurePiece> pieces = new ArrayList<>(start.getPieces());
        if (pieces.isEmpty()) return Optional.empty();
        BoundingBox box = start.getBoundingBox();

        // Look for volcanoes around the whole structure (it can stretch several chunks from its start).
        ChunkPos mid = new ChunkPos(((box.minX() + box.maxX()) / 2) >> 4, ((box.minZ() + box.maxZ()) / 2) >> 4);
        int halfSpan = Math.max(box.getXSpan(), box.getZSpan()) / 2 + margin;
        for (VolcanoField.Center c : VolcanoField.near(ctx.registryAccess(), ctx.chunkGenerator(), ctx.randomState(), ctx.structureTemplateManager(),
                ctx.heightAccessor(), ctx.seed(), null, mid, halfSpan + margin)) {
            double rim = c.reach() + margin;
            for (StructurePiece p : pieces) {
                BoundingBox b = p.getBoundingBox();
                double dx = Math.max(Math.max(b.minX() - c.x(), 0), c.x() - b.maxX());
                double dz = Math.max(Math.max(b.minZ() - c.z(), 0), c.z() - b.maxZ());
                if (dx * dx + dz * dz < (double) rim * rim) return Optional.empty();
            }
        }
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        var pos = new net.minecraft.core.BlockPos(x, ctx.chunkGenerator().getFirstOccupiedHeight(x, z,
                net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()), z);
        return Optional.of(new GenerationStub(pos, b -> pieces.forEach(b::addPiece)));
    }

    @Override
    public StructureType<?> type() {
        return CaveContent.OUTSIDE_VOLCANO.get();
    }
}
