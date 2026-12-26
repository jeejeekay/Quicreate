package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.moon.Mirage;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** The same as the Crescent Ray, but it throws no shadow. */
public class MirageRenderer extends LooseRenderer<Mirage> {
    public MirageRenderer(EntityRendererProvider.Context context) {
        super(context, ClientSetup.of(Bosses.CRESCENT_RAY), "crescent_ray", 0);
    }

    @Override
    protected boolean ready(Mirage e) {
        return e.tickCount > 1;
    }

    @Override
    protected float solid(Mirage e, float partial) {
        return e.solid(partial);
    }

    @Override
    protected void pieces(Mirage e, float partial, float age, Pieces.Sink out) {
        e.draw(partial, age, out);
    }
}
