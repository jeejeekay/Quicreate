package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code quicreate:sunken} (the name is from an earlier version): generates another structure ({@code base}, any
 * structure definition) and then moves it so it stands, as built, on a hoodoo field's plaza:
 * <ul>
 *   <li>centred on its start chunk, so the {@link HoodooField} around it can find it from the chunk alone;</li>
 *   <li>with its ground level ({@code floor_offset} above the footprint's lowest block) at the plaza height,
 *       the same height the field levels its plaza to.</li>
 * </ul>
 * The footprint is the pieces at least {@code footprint_min} wide in x and z. The structure keeps its id, so
 * locating items, advancements and anything else that looks for it still work.
 */
public class SunkenStructure extends Structure {

    public static final Codec<SunkenStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            Structure.DIRECT_CODEC.fieldOf("base").forGetter(s -> s.base),
            Codec.intRange(0, 256).fieldOf("floor_offset").forGetter(s -> s.floorOffset),
            Codec.intRange(1, 512).optionalFieldOf("footprint_min", 40).forGetter(s -> s.footprintMin)
    ).apply(i, SunkenStructure::new));

    private final Structure base;
    private final int floorOffset, footprintMin;

    public SunkenStructure(StructureSettings settings, Structure base, int floorOffset, int footprintMin) {
        super(settings);
        this.base = base;
        this.floorOffset = floorOffset;
        this.footprintMin = footprintMin;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        // findGenerationPoint is protected, so the base is run through its public generate() instead.
        StructureStart start = this.base.generate(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(), ctx.randomState(),
                ctx.structureTemplateManager(), ctx.seed(), ctx.chunkPos(), 0, ctx.heightAccessor(), ctx.validBiome());
        if (!start.isValid()) return Optional.empty();
        List<StructurePiece> pieces = new ArrayList<>(start.getPieces());
        if (pieces.isEmpty()) return Optional.empty();
        int midX = ctx.chunkPos().getMiddleBlockX(), midZ = ctx.chunkPos().getMiddleBlockZ();
        // The start position stays on the surface: it's where the biome is checked.
        BlockPos surfacePos = new BlockPos(midX, ctx.chunkGenerator().getFirstOccupiedHeight(midX, midZ, Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState()), midZ);

        BoundingBox foot = null;
        for (StructurePiece p : pieces) {
            BoundingBox b = p.getBoundingBox();
            if (b.getXSpan() < footprintMin || b.getZSpan() < footprintMin) continue;
            foot = foot == null ? b : new BoundingBox(Math.min(foot.minX(), b.minX()), Math.min(foot.minY(), b.minY()), Math.min(foot.minZ(), b.minZ()),
                    Math.max(foot.maxX(), b.maxX()), Math.max(foot.maxY(), b.maxY()), Math.max(foot.maxZ(), b.maxZ()));
        }
        if (foot != null) {
            int dx = midX - (foot.minX() + foot.maxX()) / 2, dz = midZ - (foot.minZ() + foot.maxZ()) / 2;
            int plaza = HoodooField.plazaHeight(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState(), midX, midZ);
            int dy = plaza - (foot.minY() + floorOffset);
            for (StructurePiece p : pieces) p.move(dx, dy, dz);
        }
        return Optional.of(new GenerationStub(surfacePos, b -> pieces.forEach(b::addPiece)));
    }

    @Override
    public StructureType<?> type() {
        return CaveContent.SUNKEN.get();
    }
}
