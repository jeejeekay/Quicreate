package IGoByJake.quicreate.boss.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** A lit block of TNT that a boss has thrown. What it does when it goes off is up to the boss: it breaks no blocks, and it is never saved. */
public class Charge extends PrimedTnt {
    private final Consumer<Vec3> goesOff;

    private Charge(Level level, Vec3 at, LivingEntity owner, Consumer<Vec3> goesOff) {
        super(level, at.x, at.y, at.z, owner);
        this.goesOff = goesOff;
    }

    /** From here to there in so many ticks; there it lies for a while, and then it goes off. */
    public static Charge lob(LivingEntity owner, Vec3 from, Vec3 to, int flies, int lies, Consumer<Vec3> goesOff) {
        Charge c = new Charge(owner.level(), from, owner, goesOff);
        double runs = (1 - Math.pow(0.98, flies)) / 0.02, v = 0, falls = 0;
        double pull = 0.04 * Pack.gravity(c);
        for (int i = 0; i < flies; i++) {
            v -= pull;
            falls -= v;
            v *= 0.98;
        }
        Vec3 d = to.subtract(from);
        c.setDeltaMovement(d.x / runs, (d.y + falls) / runs, d.z / runs);
        c.setFuse(flies + lies);
        Enters.soon(c);
        return c;
    }

    @Override
    protected void explode() {
        goesOff.accept(position().add(0, 0.3, 0));
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
