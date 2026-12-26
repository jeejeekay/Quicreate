package IGoByJake.quicreate.boss.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/** A box on a boss that is longer than one box: what hits it or touches it, does so to the boss. */
public class BossPart extends PartEntity<PhasedBoss> {
    private final EntityDimensions size;

    public BossPart(PhasedBoss parent, float width, float height) {
        super(parent);
        size = EntityDimensions.scalable(width, height);
        refreshDimensions();
    }

    public void middle(Vec3 p) {
        xo = xOld = getX();
        yo = yOld = getY();
        zo = zOld = getZ();
        setPos(p.x, p.y - getBbHeight() / 2, p.z);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size == null ? super.getDimensions(pose) : size;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        amount = getParent().edge(source, amount);
        if (!(getParent() instanceof LairBoss boss)) return getParent().hurt(source, amount);
        boss.struck = this;
        boolean felt = boss.hurt(source, amount);
        boss.struck = null;
        return felt;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return getParent().interact(player, hand);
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
