package IGoByJake.quicreate.moon;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Structure type and pieces for the Moon Temple. */
public final class MoonStructures {

    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Quicreate.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Quicreate.MODID);

    public static final RegistryObject<StructureType<MoonTempleStructure>> MOON_TEMPLE = TYPES.register("moon_temple",
            () -> (StructureType<MoonTempleStructure>) () -> MoonTempleStructure.CODEC);
    public static final RegistryObject<StructurePieceType> TEMPLE_PIECE = PIECES.register("moon_temple",
            () -> (StructurePieceType) MoonTemplePiece::new);
    public static final RegistryObject<StructurePieceType> CAVERN_PIECE = PIECES.register("citadel_cavern",
            () -> (StructurePieceType) CitadelCavernPiece::new);
    public static final RegistryObject<StructurePieceType> GROUND_PIECE = PIECES.register("moon_temple_ground",
            () -> (StructurePieceType) MoonGroundPiece::new);

    private MoonStructures() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        PIECES.register(modBus);
    }
}
