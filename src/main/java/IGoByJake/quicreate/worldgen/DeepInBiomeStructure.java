package IGoByJake.quicreate.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code quicreate:deep_in_biome}: wraps another structure ({@code base}) and only lets it start well inside its
 * biome: the biome (this structure's biome list, at the surface) must hold at the start and at {@code samples}
 * points on rings out to {@code radius} blocks. With a structure set spaced wider than a typical patch, that puts
 * about one in each patch, near its middle (the Glacian Woods' giant tree). The structure keeps its id.
 */
public class DeepInBiomeStructure extends Structure {

    public static final Codec<DeepInBiomeStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            Structure.DIRECT_CODEC.fieldOf("base").forGetter(s -> s.base),
            Codec.intRange(0, 512).optionalFieldOf("radius", 64).forGetter(s -> s.radius),
            Codec.intRange(1, 64).optionalFieldOf("samples", 12).forGetter(s -> s.samples)
    ).apply(i, DeepInBiomeStructure::new));

    private final Structure base;
    private final int radius;
    private final int samples;

    public DeepInBiomeStructure(StructureSettings settings, Structure base, int radius, int samples) {
        super(settings);
        this.base = base;
        this.radius = radius;
        this.samples = samples;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        // two rings (half and full radius), offset from each other
        for (int ring = 1; ring <= 2; ring++) {
            double r = radius * ring / 2.0;
            for (int s = 0; s < samples; s++) {
                double a = (s + (ring == 2 ? 0.5 : 0)) * Mth.TWO_PI / samples;
                if (!inBiome(ctx, x + (int) Math.round(Math.cos(a) * r), z + (int) Math.round(Math.sin(a) * r))) return Optional.empty();
            }
        }
        if (!inBiome(ctx, x, z)) return Optional.empty();
        StructureStart start = base.generate(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(), ctx.randomState(),
                ctx.structureTemplateManager(), ctx.seed(), ctx.chunkPos(), 0, ctx.heightAccessor(), ctx.validBiome());
        if (!start.isValid() || start.getPieces().isEmpty()) return Optional.empty();
        List<StructurePiece> pieces = new ArrayList<>(start.getPieces());
        BlockPos pos = new BlockPos(x, ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState()), z);
        return Optional.of(new GenerationStub(pos, b -> pieces.forEach(b::addPiece)));
    }

    private boolean inBiome(GenerationContext ctx, int x, int z) {
        int y = ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        var biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), ctx.randomState().sampler());
        return biomes().contains(biome);
    }

    @Override
    public StructureType<?> type() {
        return QuicreateWorldgen.DEEP_IN_BIOME.get();
    }
}
