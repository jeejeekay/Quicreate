package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Another structure ({@code base}) with an {@link Arena} under it: a shaft goes down from {@code middle} (a place in the base's own
 * template) into the arena's roof, and a way leads from the arena's gate up again to just under the ground. The structure keeps
 * its id. This is how the Captive Fossil comes to lie under Cataclysm's unfinished pyramid.
 */
public class LairBelowStructure extends Structure {
    public static final Codec<LairBelowStructure> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i),
            Structure.DIRECT_CODEC.fieldOf("base").forGetter(s -> s.base),
            BlockPos.CODEC.fieldOf("middle").forGetter(s -> s.middle),
            Codec.STRING.fieldOf("arena").forGetter(s -> s.arena.id),
            Codec.INT.fieldOf("down").forGetter(s -> s.down)).apply(i, LairBelowStructure::new));

    private final Structure base;
    private final BlockPos middle;
    private final Arena arena;
    /** From middle to the arena's floor. */
    private final int down;

    public LairBelowStructure(StructureSettings settings, Structure base, BlockPos middle, String arena, int down) {
        super(settings);
        this.base = base;
        this.middle = middle;
        this.arena = Arenas.get(arena);
        this.down = down;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        StructureStart start = base.generate(c.registryAccess(), c.chunkGenerator(), c.biomeSource(), c.randomState(), c.structureTemplateManager(), c.seed(), c.chunkPos(), 0, c.heightAccessor(), c.validBiome());
        if (!start.isValid() || !(start.getPieces().get(0) instanceof PoolElementStructurePiece first)) return Optional.empty();
        List<StructurePiece> pieces = new ArrayList<>(start.getPieces());
        BlockPos top = StructureTemplate.transform(middle, Mirror.NONE, first.getRotation(), BlockPos.ZERO).offset(first.getPosition()), centre = top.below(down), gate = centre.south(arena.out);
        if (centre.getY() + arena.deep < c.heightAccessor().getMinBuildHeight() + 8) return Optional.empty();
        int x = gate.getX(), z = gate.getZ() + down + 22;
        BlockPos end = new BlockPos(x, height(c, x, z) - 7, z);
        pieces.add(new ArenaPiece(arena, centre));
        pieces.add(new ShaftPiece(arena, top, down));
        pieces.add(new WayPiece(arena, gate, end, 0));
        int mx = c.chunkPos().getMiddleBlockX(), mz = c.chunkPos().getMiddleBlockZ();
        return Optional.of(new GenerationStub(new BlockPos(mx, height(c, mx, mz), mz), b -> pieces.forEach(b::addPiece)));
    }

    private static int height(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
    }

    @Override
    public StructureType<?> type() {
        return Bosses.LAIR_BELOW.get();
    }
}
