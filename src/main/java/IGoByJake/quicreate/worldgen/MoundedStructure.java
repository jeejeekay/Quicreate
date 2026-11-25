package IGoByJake.quicreate.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code quicreate:mounded}: generates another structure exactly as it normally would, then builds a mountain around it
 * so the structure sits inside it. The mountain covers the roof, fills under any overhang down to the ground, slopes
 * away on every side, and leaves a tunnel in front of the entrance.
 * <ul>
 *   <li>{@code structure}: the original definition, inline, so its id, tags and advancements keep working.</li>
 *   <li>{@code block}: what the mountain is made of.</li>
 *   <li>{@code cover}: blocks of mountain over the highest roof.</li>
 *   <li>{@code slope}: how many blocks the mountain drops per block outward (1 = 45°).</li>
 *   <li>{@code margin}: how far out from the structure the mountain may reach.</li>
 *   <li>{@code entrance} (optional): a box in one template's own coordinates and the way it faces; a tunnel that size
 *       is kept open from it to the edge of the mountain.</li>
 *   <li>{@code spire} / {@code spire_slope} (optional): a peak rising {@code spire} blocks over the roof at the middle,
 *       dropping {@code spire_slope} blocks per block outward, so the mountain is a cone rather than a mound.</li>
 *   <li>{@code volcano} (optional): the structure is sunk in a Venus volcano's lava lake
 *       ({@link IGoByJake.quicreate.caves.VolcanoField}, which centres the volcano on it and builds the entrance tube to
 *       its door): it is lowered so its roof is under the lava, stands on footings of the mountain block down to the
 *       lake bed, and any lava touching it is turned into the mountain block (so none flows into it).</li>
 * </ul>
 */
public class MoundedStructure extends Structure {

    public record Entrance(ResourceLocation template, BlockPos from, BlockPos to, Direction facing) {
        public static final Codec<Entrance> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("template").forGetter(Entrance::template),
                BlockPos.CODEC.fieldOf("from").forGetter(Entrance::from),
                BlockPos.CODEC.fieldOf("to").forGetter(Entrance::to),
                Direction.CODEC.fieldOf("facing").forGetter(Entrance::facing)
        ).apply(i, Entrance::new));
    }

    public static final Codec<MoundedStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            Structure.CODEC.fieldOf("structure").forGetter(s -> s.inner),
            BlockState.CODEC.fieldOf("block").forGetter(s -> s.block),
            Codec.intRange(0, 16).optionalFieldOf("cover", 3).forGetter(s -> s.cover),
            Codec.floatRange(0.2F, 8.0F).optionalFieldOf("slope", 1.2F).forGetter(s -> s.slope),
            Codec.intRange(1, 64).optionalFieldOf("margin", 32).forGetter(s -> s.margin),
            Entrance.CODEC.optionalFieldOf("entrance").forGetter(s -> s.entrance),
            Codec.intRange(0, 128).optionalFieldOf("spire", 0).forGetter(s -> s.spire),
            Codec.floatRange(0.1F, 8.0F).optionalFieldOf("spire_slope", 1.0F).forGetter(s -> s.spireSlope),
            Codec.BOOL.optionalFieldOf("volcano", false).forGetter(s -> s.volcano)
    ).apply(instance, MoundedStructure::new));

    private final Holder<Structure> inner;
    private final BlockState block;
    private final int cover;
    private final float slope;
    private final int margin;
    private final Optional<Entrance> entrance;
    private final int spire;
    private final float spireSlope;
    private final boolean volcano;

    public MoundedStructure(StructureSettings settings, Holder<Structure> inner, BlockState block, int cover, float slope,
                            int margin, Optional<Entrance> entrance, int spire, float spireSlope, boolean volcano) {
        super(settings);
        this.inner = inner;
        this.block = block;
        this.cover = cover;
        this.slope = slope;
        this.margin = margin;
        this.entrance = entrance;
        this.spire = spire;
        this.spireSlope = spireSlope;
        this.volcano = volcano;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int midX = context.chunkPos().getMiddleBlockX(), midZ = context.chunkPos().getMiddleBlockZ();
        return inner.value().findValidGenerationPoint(context).map(stub -> new GenerationStub(volcano
                ? new BlockPos(midX, context.chunkGenerator().getFirstOccupiedHeight(midX, midZ, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState()), midZ)
                : stub.position(), builder -> {
            StructurePiecesBuilder original = stub.getPiecesBuilder();
            if (original.isEmpty()) {
                return;
            }
            Built built = entranceOf(original.build().pieces());
            List<StructurePiece> pieces = built.pieces();
            BoundingBox tunnel = built.tunnel();
            Direction facing = built.facing();
            int tunnelLength = -1;
            if (volcano && tunnel != null && facing != null) {
                // Sunk in a Venus volcano's lava lake (VolcanoField): lowered so its roof is under the lava. The volcano
                // builds the entrance tube to the door; the mound piece (added after the factory) stands it on
                // footings and cases any lava touching it.
                var layout = IGoByJake.quicreate.caves.VolcanoField.factoryLayout(context.registryAccess(), context.chunkGenerator(),
                        context.randomState(), context.structureTemplateManager(), context.heightAccessor(), context.seed(), context.chunkPos());
                if (layout != null) {
                    int dy = layout.doorY() - tunnel.minY();
                    for (StructurePiece piece : pieces) piece.move(0, dy, 0);
                    tunnel = tunnel.moved(0, dy, 0);
                    tunnelLength = 0;
                }
            }
            List<BoundingBox> boxes = new ArrayList<>();
            for (StructurePiece piece : pieces) boxes.add(piece.getBoundingBox());
            long seed = stub.position().asLong() * 31L + context.seed();
            MoundPiece mound = new MoundPiece(boxes, tunnel, facing, block, cover, slope, margin, seed, tunnelLength, spire, spireSlope, volcano);
            if (!volcano) builder.addPiece(mound);
            for (StructurePiece piece : pieces) {
                builder.addPiece(piece);
            }
            if (volcano) builder.addPiece(mound);   // after the factory, so it can case the lava round it
        }));
    }

    /** The inner structure's pieces, the entrance tunnel (in world coordinates, not moved) and the way it faces. */
    public record Built(List<StructurePiece> pieces, BoundingBox tunnel, Direction facing) {
    }

    /** Builds the inner structure here and finds its entrance (for VolcanoField, which needs the layout early). */
    public Optional<Built> buildInner(GenerationContext context) {
        return inner.value().findValidGenerationPoint(context).map(stub -> {
            StructurePiecesBuilder b = stub.getPiecesBuilder();
            return b.isEmpty() ? null : entranceOf(b.build().pieces());
        });
    }

    private Built entranceOf(List<StructurePiece> pieces) {
        BoundingBox tunnel = null;
        Direction facing = null;
        for (StructurePiece piece : pieces) {
            if (tunnel == null && entrance.isPresent() && piece instanceof PoolElementStructurePiece pool
                    && pool.getElement().toString().contains(entrance.get().template().toString())) {
                Entrance e = entrance.get();
                BlockPos a = StructureTemplate.transform(e.from(), Mirror.NONE, pool.getRotation(), BlockPos.ZERO).offset(pool.getPosition());
                BlockPos b = StructureTemplate.transform(e.to(), Mirror.NONE, pool.getRotation(), BlockPos.ZERO).offset(pool.getPosition());
                tunnel = BoundingBox.fromCorners(a, b);
                facing = pool.getRotation().rotate(e.facing());
            }
        }
        return new Built(new ArrayList<>(pieces), tunnel, facing);
    }

    @Override
    public StructureType<?> type() {
        return QuicreateWorldgen.MOUNDED.get();
    }
}
