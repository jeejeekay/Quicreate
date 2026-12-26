package IGoByJake.quicreate.boss.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.common.world.PieceBeardifierModifier;

/** A part of a boss's home. The land does not shape itself round it, even where it hangs under something that does that. */
abstract class LairPiece extends StructurePiece implements PieceBeardifierModifier {
    LairPiece(StructurePieceType type, int depth, BoundingBox box) {
        super(type, depth, box);
    }

    LairPiece(StructurePieceType type, CompoundTag tag) {
        super(type, tag);
    }

    @Override
    public BoundingBox getBeardifierBox() {
        return boundingBox;
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.NONE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }
}
