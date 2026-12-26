package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.fossil.FossilBones;
import IGoByJake.quicreate.boss.fossil.FossilBoss;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Bones that only the amber holds together, and a face that breaks a little more with every wall. */
public class FossilRenderer extends LooseRenderer<FossilBoss> {
    private static final ResourceLocation[] SKIN = {texture("captive_fossil"), texture("captive_fossil_cracked1"), texture("captive_fossil_cracked2")},
            GLOW = {texture("captive_fossil_glow"), texture("captive_fossil_cracked1_glow"), texture("captive_fossil_cracked2_glow")};
    private final Gait.Frame frame = new Gait.Frame(Gait.Build.TRICERATOPS);

    public FossilRenderer(EntityRendererProvider.Context context) {
        super(context, ClientSetup.FOSSIL, "captive_fossil", 2.4F);
    }

    private static int cracked(FossilBoss e) {
        return Math.min(2, e.cracks());
    }

    @Override
    public ResourceLocation getTextureLocation(FossilBoss e) {
        return SKIN[cracked(e)];
    }

    @Override
    protected ResourceLocation glow(FossilBoss e) {
        return GLOW[cracked(e)];
    }

    @Override
    protected boolean ready(FossilBoss e) {
        return e.gait.ready() && e.gait.before.top[0] != null;
    }

    @Override
    protected void pieces(FossilBoss e, float partial, float age, Pieces.Sink out) {
        frame.between(e.gait.before, e.gait.now, partial);
        double loose = e.loose(partial), glow = (e.gapes() ? 1 : e.hasFace() ? 0.8 : 0.9) * (1 - 0.85 * loose) * (0.85 + 0.15 * Math.sin(age * 0.2));
        double shake = e.doing("flinch") ? 0.05 : 0;
        FossilBones.place(frame, e.hasFace(), loose, e.doing("death"), age, glow, shake == 0 ? out : (name, at, f, u, w, l, g) ->
                out.piece(name, at.add(new Vec3(Math.sin(age * 3.1 + name.length()), Math.sin(age * 3.7), Math.cos(age * 2.9)).scale(shake)), f, u, w, l, g));
    }
}
