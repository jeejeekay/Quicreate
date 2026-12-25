package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** The temple template (temple, hall, well and the stairway down to the Citadel), placed whole with one rotation. */
public class MoonTemplePiece extends TemplateStructurePiece {

    public static final ResourceLocation TEMPLATE = new ResourceLocation("quicreate", "moon/temple");

    public MoonTemplePiece(StructureTemplateManager manager, BlockPos pos, Rotation rotation) {
        super(MoonStructures.TEMPLE_PIECE.get(), 0, manager, TEMPLATE, TEMPLATE.toString(), settings(rotation), pos);
    }

    public MoonTemplePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(MoonStructures.TEMPLE_PIECE.get(), tag, context.structureTemplateManager(), id -> settings(Rotation.valueOf(tag.getString("Rot"))));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setMirror(Mirror.NONE).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", placeSettings.getRotation().name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
    }
}
