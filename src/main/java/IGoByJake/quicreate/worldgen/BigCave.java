package IGoByJake.quicreate.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.List;

/**
 * One of the huge caverns of Alex's Caves (the ferrocave, the acid pit, the forlorn canyon), before it has been dug: where its middle is and
 * what of it will be open. That mod digs them as structures, so the land's own formula knows nothing of them. The mod is asked, by name,
 * for the caverns it would put there and for the shape of them; without it, or with another version of it, there simply is none.
 */
public final class BigCave {
    public static final int ROCK = 0, AIR = 1, ACID = 2;
    private static boolean broken;

    /** Its middle, half as high and as wide as it can get. */
    public final BlockPos middle;
    public final int high, wide;
    private final StructurePiece piece;
    private final Method shape, noise;
    private final boolean mutable;

    private BigCave(StructurePiece piece, CompoundTag t) throws ReflectiveOperationException {
        this.piece = piece;
        middle = new BlockPos(t.getInt("HCX"), t.getInt("HCY"), t.getInt("HCZ"));
        high = t.getInt("Height");
        wide = t.getInt("Radius");
        Method m = null;
        for (Method q : piece.getClass().getDeclaredMethods()) if (q.getName().equals("inCircle") && q.getParameterCount() == 1) m = q;
        if (m == null) {                                             // the acid pit works its shape out where it digs
            noise = Class.forName("com.github.alexmodguy.alexscaves.server.misc.ACMath", true, piece.getClass().getClassLoader()).getMethod("sampleNoise3D", int.class, int.class, int.class, float.class);
        } else {
            m.setAccessible(true);
            noise = null;
        }
        shape = m;
        mutable = m != null && m.getParameterTypes()[0] == BlockPos.MutableBlockPos.class;
    }

    /** The cavern of this kind that belongs to the same square of the world as this chunk; null if there is none. */
    @Nullable
    public static BigCave of(Structure.GenerationContext c, ResourceLocation kind) {
        if (broken) return null;
        var set = c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getHolder(ResourceKey.create(Registries.STRUCTURE_SET, kind)).map(Holder::value).orElse(null);
        if (set == null || set.structures().isEmpty() || !(set.placement() instanceof RandomSpreadStructurePlacement p)) return null;
        ChunkPos at = p.getPotentialStructureChunk(c.seed(), c.chunkPos().x, c.chunkPos().z);
        Structure s = set.structures().get(0).structure().value();
        StructureStart start = s.generate(c.registryAccess(), c.chunkGenerator(), c.biomeSource(), c.randomState(), c.structureTemplateManager(), c.seed(), at, 0, c.heightAccessor(), b -> s.biomes().contains(b));
        if (!start.isValid() || start.getPieces().isEmpty()) return null;
        try {
            StructurePiece one = start.getPieces().get(0);
            CompoundTag t = one.createTag(new StructurePieceSerializationContext(null, c.registryAccess(), c.structureTemplateManager()));
            return t.contains("HCX") && t.getInt("Radius") > 20 ? new BigCave(one, t) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            IGoByJake.quicreate.Quicreate.LOGGER.warn("Quicreate: cannot read the caverns of Alex's Caves, lairs open into other caves: {}", e.toString());
            return null;
        }
    }

    private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

    public int at(int x, int y, int z) {
        double dx = x - middle.getX(), dy = y - middle.getY(), dz = z - middle.getZ();
        if (Math.abs(dy) > high * 1.05 || dx * dx + dz * dz > wide * wide * 2.3) return ROCK;
        try {
            p.set(x, y, z);
            if (shape != null) return (Boolean) shape.invoke(piece, mutable ? p : p.immutable()) ? AIR : ROCK;
            return pit(x, y, z);
        } catch (ReflectiveOperationException e) {
            return ROCK;
        }
    }

    private float noise(int x, int y, int z, float size) throws ReflectiveOperationException {
        return (Float) noise.invoke(null, x, y, z, size);
    }

    private static float smin(float a, float b, float k) {
        float h = Math.max(k - Math.abs(a - b), 0) / k;
        return Math.min(a, b) - h * h * k * 0.25F;
    }

    private int pit(int x, int y, int z) throws ReflectiveOperationException {
        float bumps = Math.min(noise(x, y, z, wide) - 0.5F, 1) * 0.94F, tall = noise(x + 440, 0, z - 440, 20) * 0.5F + 0.5F;
        double in = smin(1 - Math.abs(middle.getY() - y) / (high * tall), 0.7F, 0.3F), dx = x - middle.getX(), dz = z - middle.getZ();
        if (dx * dx + dz * dz > in * (wide + bumps * wide) * wide) return ROCK;
        float a = noise(x, 0, z, 40) + noise(x - 440, 0, z + 412, 15) * 0.2F + noise(x - 100, y, z - 400, 100) * 0.9F + 0.6F, b = smin((float) in / 0.67F, 1, 0.2F) + 1;
        if (a >= 0.35F * b && a <= smin(1, (float) in / 0.67F + 0.35F, 0.2F) * b) return ROCK;      // one of its pillars
        return y < -10 ? ACID : AIR;
    }

    /** A place on its northern wall where one can stand and be seen from far off. */
    public record Spot(BlockPos at, double worth) {
    }

    /** Columns that lie on the same grid of four as {@link Hollows} wants. */
    private static final int STEP = 4;

    /**
     * Every ledge at the foot of its northern wall, the best first: open to the south, not far above the floor, and with rock behind it,
     * where a hall this wide and this high is to go.
     */
    public List<Spot> ledges(int out, int deep, int top, int back, Hollows seen) {
        List<Spot> all = new java.util.ArrayList<>();
        int low = Integer.MAX_VALUE, bottom = middle.getY() - high, mx = middle.getX() & -STEP, mz = middle.getZ() & -STEP;
        for (int dx = -28; dx <= 28; dx += STEP) for (int z = mz + 12; z >= mz - wide; z -= STEP) {
            int x = mx + dx;
            for (int y = bottom; y < middle.getY() + high / 4; y++) {
                if (at(x, y - 1, z) != ROCK || at(x, y, z) != AIR) continue;
                int free = 1;
                while (free < 7 && at(x, y + free, z) == AIR) free++;
                if (free < 7) continue;
                low = Math.min(low, y);
                if (at(x, y + 1, z - STEP) != ROCK || at(x, y + 4, z - STEP) != ROCK) continue;
                double open = 0;
                for (double a = -0.8; a <= 0.81; a += 0.4) for (int r = 6; r <= 34; r += 7) {      // what one sees of the cavern from here is where one sees this from
                    if (at(x + (int) (Math.sin(a) * r), y + 3 + r / 8, z + (int) (Math.cos(a) * r)) != AIR) break;
                    open++;
                }
                if (open < 9) continue;
                int cz = z - back - out, holes = 0;
                for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) for (int h : new int[]{deep, 2, top / 2, top}) {
                    int ax = x + i * (out * 3 / 4) & -STEP, az = cz + k * (out * 3 / 4) & -STEP;
                    if (at(ax, y + h, az) != ROCK) holes += 2;
                    else if (seen != null && seen.air(ax, y + h, az)) holes++;
                }
                if (holes > 14) continue;
                all.add(new Spot(new BlockPos(x, y, z), open * 1.2 - holes * 0.5 - Math.abs(dx) * 0.12 - y * 0.25));
            }
        }
        all.sort(java.util.Comparator.comparingDouble(s -> -s.worth));
        return all;
    }
}
