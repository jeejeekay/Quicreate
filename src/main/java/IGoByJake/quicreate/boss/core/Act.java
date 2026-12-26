package IGoByJake.quicreate.boss.core;

import java.util.function.Supplier;

/** A stretch of a {@link Quarry}'s fight, down to a share of its health: how it picks its next move, what it does between moves, what happens as it begins. */
public class Act<B extends Quarry> extends BossPhase<B> {
    private final double until;
    private final Supplier<BossMove<?>> choose;
    private final Runnable idle, enter;

    public Act(B boss, String id, double until, Supplier<BossMove<?>> choose, Runnable idle, Runnable enter) {
        super(boss, id);
        this.until = until;
        this.choose = choose;
        this.idle = idle;
        this.enter = enter;
    }

    @Override
    public double until() {
        return until;
    }

    @Override
    public void enter() {
        if (!boss.asleep() && !boss.dying()) enter.run();
    }

    @Override
    public BossMove<?> choose() {
        return boss.asleep() || boss.peaceful() ? null : choose.get();
    }

    @Override
    public void idle() {
        if (!boss.asleep() && !boss.dying()) idle.run();
    }
}
