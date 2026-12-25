package IGoByJake.quicreate.moon;

import IGoByJake.quicreate.Quicreate;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * {@code quicreate:moon_temple}: the Moon Temple, the stairway under it, and the buried Cataclysm Ruined Citadel in its
 * end stone cavern straight ahead down the temple's axis, generated together with one rotation. Used as the
 * {@code cataclysm:ruined_citadel} structure, so the Citadel's id, advancements and eyes of ender keep working.
 * Pieces in order: the ground levelled round the temple, the cavern, the Citadel's own 18 pieces (Cataclysm's
 * {@code RuinedCitadelStructure.start}; Quicreate's copies of its tiles carry no air outside the ruins), then the temple
 * template, whose stairway is built into the carved cavern.
 */
public class MoonTempleStructure extends Structure {

    public static final Codec<MoonTempleStructure> CODEC = simpleCodec(MoonTempleStructure::new);

    private static Method citadelStart;
    private static boolean citadelLooked;

    public MoonTempleStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        RandomSource random = ctx.random();
        Rotation rot = Rotation.getRandom(random);
        int sx = ctx.chunkPos().getMiddleBlockX(), sz = ctx.chunkPos().getMiddleBlockZ();
        // the temple's ground goes at the median surface height over its footprint (the ground piece levels the rest)
        int[] h = new int[MoonTempleFrame.GROUND_SAMPLES.length];
        for (int i = 0; i < h.length; i++) {
            int[] s = MoonTempleFrame.GROUND_SAMPLES[i];
            BlockPos p = MoonTempleFrame.toWorld(new BlockPos(sx, 0, sz), rot, s[0], 0, s[1]);
            h[i] = ctx.chunkGenerator().getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        }
        java.util.Arrays.sort(h);
        int surface = h[h.length / 2];
        int sy = surface - (MoonTempleFrame.GROUND - MoonTempleFrame.ANCHOR.getY());
        // the buried Citadel's island reaches frame y -42 (44 below the start): keep it above the world's floor
        if (sy - 44 <= ctx.heightAccessor().getMinBuildHeight() + 2) return Optional.empty();
        BlockPos start = new BlockPos(sx, sy, sz);
        return Optional.of(new GenerationStub(start, b -> pieces(b, ctx.structureTemplateManager(), start, rot, random)));
    }

    private static void pieces(StructurePiecesBuilder builder, StructureTemplateManager manager, BlockPos start, Rotation rot, RandomSource random) {
        builder.addPiece(new MoonGroundPiece(start, rot));
        builder.addPiece(new CitadelCavernPiece(start, rot));
        Method m = citadelStart();
        if (m != null) {
            try {
                m.invoke(null, manager, start, rot.getRotated(MoonTempleFrame.CITADEL_TURN), (StructurePieceAccessor) builder, random);
            } catch (ReflectiveOperationException e) {
                Quicreate.LOGGER.error("Quicreate: couldn't place the Ruined Citadel under the Moon Temple", e);
            }
        }
        // last, so the stairway down into the cavern stands over the Citadel's island where they meet
        builder.addPiece(new MoonTemplePiece(manager, MoonTempleFrame.toWorld(start, rot, 0, 0, 0), rot));
    }

    private static Method citadelStart() {
        if (!citadelLooked) {
            citadelLooked = true;
            try {
                Class<?> c = Class.forName("com.github.L_Ender.cataclysm.structures.RuinedCitadelStructure");
                citadelStart = c.getMethod("start", StructureTemplateManager.class, BlockPos.class, Rotation.class, StructurePieceAccessor.class, RandomSource.class);
            } catch (ReflectiveOperationException e) {
                Quicreate.LOGGER.warn("Quicreate: Cataclysm's Ruined Citadel not found; the Moon Temple generates without it");
            }
        }
        return citadelStart;
    }

    @Override
    public StructureType<?> type() {
        return MoonStructures.MOON_TEMPLE.get();
    }
}
