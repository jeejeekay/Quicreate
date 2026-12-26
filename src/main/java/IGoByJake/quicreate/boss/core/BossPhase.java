package IGoByJake.quicreate.boss.core;

import java.util.ArrayList;
import java.util.List;

/** A stretch of the fight with its own rules: what the boss does, what hurts it, and what ends it. */
public abstract class BossPhase<B extends PhasedBoss> {
    protected final B boss;
    public final String id;
    private final List<BossMove<?>> moves = new ArrayList<>();

    protected BossPhase(B boss, String id) {
        this.boss = boss;
        this.id = id;
    }

    protected final <M extends BossMove<?>> M add(M move) {
        moves.add(move);
        return move;
    }

    public final List<BossMove<?>> moves() {
        return moves;
    }

    /** The phase ends when health falls to this share of the whole. */
    public double until() {
        return -1;
    }

    /** Names the next move, for fights that follow a pattern. Null leaves it to the moves' weights. */
    @javax.annotation.Nullable
    public BossMove<?> choose() {
        return null;
    }

    /** Also called when a saved boss is loaded in this phase. */
    public void enter() {
    }

    /** Every tick between moves: stalking, circling, waiting. */
    public void idle() {
    }

    /** Every tick, moves or not. */
    public void tick() {
    }

    public void exit() {
    }
}
