package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.rat.Hide;
import IGoByJake.quicreate.boss.rat.RatBones;
import IGoByJake.quicreate.boss.rat.RatKing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The King himself where his {@link Gait} has him, and on top of that every rat still holding on. */
public class RatKingRenderer extends LooseRenderer<RatKing> {
    private final SculkRatRenderer.Model rat;
    private final Gait.Frame frame = new Gait.Frame(Gait.Build.RAT);

    public RatKingRenderer(EntityRendererProvider.Context context) {
        super(context, ClientSetup.RAT_KING, "rat_king", 1.8F);
        rat = new SculkRatRenderer.Model(context.bakeLayer(ClientSetup.SCULK_RAT));
    }

    @Override
    protected boolean ready(RatKing e) {
        return e.gait.ready() && e.gait.before.top[0] != null;
    }

    @Override
    protected void pieces(RatKing e, float partial, float age, Pieces.Sink out) {
        frame.between(e.gait.before, e.gait.now, partial);
        double glow = e.asleep() ? 0.12 : e.doing("scream") ? 0.6 + 0.4 * Math.abs(Math.sin(age * 0.9)) : 0.75;
        RatBones.place(frame, age, glow, out);
    }

    /** Each clings on in its own way, breathes out of step with the others, and looks about. */
    @Override
    protected void more(RatKing e, Vec3 origin, float partial, float age, PoseStack pose, MultiBufferSource buffers, int lit) {
        boolean shaking = e.doing("shed");
        for (boolean glowing : new boolean[]{false, true}) {
            VertexConsumer out = buffers.getBuffer(glowing ? RenderType.eyes(SculkRatRenderer.GLOW) : RenderType.entityCutoutNoCull(SculkRatRenderer.TEXTURE));
            for (int i = 0; i < Hide.SEATS; i++) {
                if ((e.bound() >> i & 1) == 0) continue;
                Hide.Seat s = Hide.seat(frame, i);
                Vec3 at = s.at().add(s.out().scale(13 / 16.0));
                if (shaking) at = at.add(s.out().scale(0.08 * Mth.sin(age * 2.6F + i)));
                rat.cling(i, age, e.asleep() || e.friend(), false);
                draw(put(rat.root(), at.subtract(origin), s.way(), s.out(), 1, 1, e.asleep() ? 0.1 : 0.9), pose, out, lit, OverlayTexture.NO_OVERLAY, glowing);
            }
        }
    }
}
