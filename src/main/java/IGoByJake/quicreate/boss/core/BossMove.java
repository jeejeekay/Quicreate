package IGoByJake.quicreate.boss.core;

/**
 * One thing a boss does: a wind-up the player can read, the move itself, then a recovery. Lengths are in ticks.
 * Clients are told the move and its stage, so the model animates from the same three stages.
 */
public abstract class BossMove<B extends PhasedBoss> {
    public enum Stage { WINDUP, ACTIVE, RECOVER }

    protected final B boss;
    public final String id;
    private final int windup, active, recover;

    protected BossMove(B boss, String id, int windup, int active, int recover) {
        this.boss = boss;
        this.id = id;
        this.windup = windup;
        this.active = active;
        this.recover = recover > 8 && !whole() ? Math.max(8, Math.round(recover * 0.72F)) : recover;                 // nothing drags on
    }

    /** The ones that have to be seen through to the end. */
    public final boolean whole() {
        return WHOLE.contains(id);
    }

    private static final java.util.Set<String> WHOLE = java.util.Set.of("wake", "rise", "death", "shatter", "collapse", "split", "shed", "rite", "zigzag");

    public final int length(Stage stage) {
        return switch (stage) {
            case WINDUP -> windup;
            case ACTIVE -> active;
            case RECOVER -> recover;
        };
    }

    /** How likely it is to be picked next to the phase's other moves; 0 = not now. */
    public int weight() {
        return 0;
    }

    public void start() {
    }

    /** Each tick of a stage, counting from 0. */
    public void windup(int t) {
    }

    public void active(int t) {
    }

    public void recover(int t) {
    }

    /** The move is over, or was cut short. */
    public void stop() {
    }

    /** Ticks of quiet before the next move. */
    public int rest() {
        return 20;
    }
}
