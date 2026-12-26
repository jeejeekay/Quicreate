package IGoByJake.quicreate.boss.dredge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.entity.PartEntity;

/** One segment that can be hit; the damage goes to the whole. */
public class SerpentPart extends PartEntity<Dredge> {
    private final EntityDimensions size;

    public SerpentPart(Dredge parent, float width) {
        super(parent);
        size = EntityDimensions.scalable(width, width);
        refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size == null ? super.getDimensions(pose) : size;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return getParent().hurt(source, getParent().edge(source, amount));
    }

    @Override
    public boolean isPickable() {
        return getParent().isAlive();
    }

    @Override
    public boolean is(Entity other) {
        return this == other || getParent() == other;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
