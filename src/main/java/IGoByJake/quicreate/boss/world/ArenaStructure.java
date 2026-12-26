package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Locale;
import java.util.Optional;

/** Puts an {@link Arena} into the world: buried, on the ground, on the sea floor, or out in the open sky. */
public class ArenaStructure extends Structure {
    public enum Where implements StringRepresentable {
        /** depth = blocks from the ground down to its floor. */
        BURIED,
        /** depth = blocks its floor lies below the ground. */
        GROUND,
        SEA_FLOOR,
        /** depth = the height of its floor. */
        SKY;

        public static final Codec<Where> CODEC = StringRepresentable.fromEnum(Where::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<ArenaStructure> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("arena").forGetter(s -> s.arena.id),
            Where.CODEC.fieldOf("where").forGetter(s -> s.where),
            Codec.INT.fieldOf("depth").forGetter(s -> s.depth),
            Codec.BOOL.optionalFieldOf("tunnel", false).forGetter(s -> s.tunnel)).apply(i, ArenaStructure::new));

    private final Arena arena;
    private final Where where;
    private final int depth;
    private final boolean tunnel;

    public ArenaStructure(StructureSettings settings, String arena, Where where, int depth, boolean tunnel) {
        super(settings);
        this.arena = Arenas.get(arena);
        this.where = where;
        this.depth = depth;
        this.tunnel = tunnel;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ(), y = depth, r = arena.out * 2 / 3, bottom = c.heightAccessor().getMinBuildHeight();
        if (where != Where.SKY) {
            int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int[] d : new int[][]{{0, 0}, {r, 0}, {-r, 0}, {0, r}, {0, -r}}) {
                int h = height(c, x + d[0], z + d[1]);
                low = Math.min(low, h);
                high = Math.max(high, h);
            }
            if (where == Where.BURIED) y = Math.max(low - depth, bottom - arena.deep + 6);
            else {
                if (high - low > 14) return Optional.empty();              // too steep to stand on
                y = (low + high) / 2 - depth;
            }
            if (where == Where.BURIED && y + arena.top + 2 > low || y + arena.deep <= bottom) return Optional.empty();
        }
        int rise = 0;
        if (tunnel) {
            rise = Math.max(1, height(c, x, z) - y);
            rise = Math.max(1, Math.min(40, height(c, x, z + arena.out + rise * 2) - y));
        }
        BlockPos centre = new BlockPos(x, y, z);
        int climb = rise;
        return Optional.of(new GenerationStub(centre, pieces -> pieces.addPiece(new ArenaPiece(arena, centre, climb))));
    }

    private int height(GenerationContext c, int x, int z) {
        return c.chunkGenerator().getFirstFreeHeight(x, z, where == Where.SEA_FLOOR ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
    }

    @Override
    public StructureType<?> type() {
        return Bosses.ARENA.get();
    }
}
