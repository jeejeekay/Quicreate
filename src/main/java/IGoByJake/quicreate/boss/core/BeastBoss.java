package IGoByJake.quicreate.boss.core;

import IGoByJake.quicreate.boss.body.Gait;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A {@link LairBoss} that goes on four legs with a spine between them: a {@link Gait}. */
public abstract class BeastBoss extends LairBoss {
    public final Gait gait;

    protected BeastBoss(EntityType<? extends BeastBoss> type, Level level, Gait.Build build) {
        super(type, level);
        gait = new Gait(build);
        gait.landing = this::foot;
    }

    protected abstract void placeParts(BossPart[] parts, Gait.Frame frame);

    /** Fills the gait's cues for the move under way. */
    protected abstract void pose(String move, int stage, double t, double n);

    @Override
    protected final void placeParts(BossPart[] parts) {
        placeParts(parts, gait.now);
    }

    @Override
    protected double heavy() {
        return gait.build.stand() / 2;
    }

    @Override
    protected void live(String move, int stage, double t, double n) {
        pose(move, stage, t, n);
        gait.tick(position(), getYRot(), Mth.wrapDegrees(yHeadRot - getYRot()), this::ground);
    }
}
