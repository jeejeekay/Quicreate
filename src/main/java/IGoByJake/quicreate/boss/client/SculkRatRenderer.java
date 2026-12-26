package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.rat.SculkRat;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SculkRatRenderer extends MobRenderer<SculkRat, SculkRatRenderer.Model> {
    static final ResourceLocation TEXTURE = Bosses.id("textures/entity/boss/sculk_rat.png"), GLOW = Bosses.id("textures/entity/boss/sculk_rat_glow.png");

    public SculkRatRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ClientSetup.SCULK_RAT)), 0.4F);
        addLayer(new GlowLayer<>(this, e -> GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(SculkRat e) {
        return TEXTURE;
    }

    public static class Model extends HierarchicalModel<SculkRat> {
        private final ModelPart root, body, head, jaw, tail;
        /** Front left, front right, hind left, hind right. */
        private final ModelPart[] leg = new ModelPart[4], low = new ModelPart[4];

        Model(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = body.getChild("head");
            jaw = head.getChild("jaw");
            tail = body.getChild("tail");
            for (int i = 0; i < 4; i++) {
                String n = (i < 2 ? "f" : "h") + (i % 2 == 0 ? "l" : "r");
                leg[i] = body.getChild("leg_" + n);
                low[i] = leg[i].getChild("low_" + n);
            }
        }

        @Override
        public ModelPart root() {
            return root;
        }

        /** Walks in diagonals, bounds when it runs; the head goes low when it closes in. */
        @Override
        public void setupAnim(SculkRat e, float swing, float amount, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float a = Math.min(1, amount * 1.3F), s = swing * 0.9F, run = Mth.clamp((amount - 0.7F) * 3, 0, 1);
            for (int i = 0; i < 4; i++) {
                float walk = (i == 0 || i == 3 ? 0 : Mth.PI), bound = i < 2 ? 0 : 2.4F;
                float at = s + Mth.lerp(run, walk, bound);
                leg[i].xRot += Mth.sin(at) * 0.85F * a;
                low[i].xRot += (i < 2 ? 0.7F : -0.5F) * Math.max(0, Mth.cos(at)) * a;
            }
            body.xRot += Mth.sin(s + 0.8F) * 0.16F * run;
            body.y -= Mth.abs(Mth.sin(s)) * (0.6F + run) * a;
            head.yRot += headYaw * Mth.DEG_TO_RAD * 0.7F;
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F - body.xRot * 0.6F;
            tail.yRot += Mth.sin(age * 0.2F) * 0.2F + Mth.sin(s) * 0.2F * a;
            tail.xRot += run * 0.4F;
            jaw.xRot += 0.08F + 0.06F * Mth.sin(age * 0.6F) + attackTime * 0.7F;
            if (e.state() == SculkRat.DAZED) {
                body.zRot += Mth.sin(age * 0.5F) * 0.18F;
                body.y += 2.5F;
                head.zRot += Mth.sin(age * 0.8F) * 0.4F;
                for (int i = 0; i < 4; i++) leg[i].zRot -= (i % 2 == 0 ? 1 : -1) * 0.5F;
            } else if (e.state() == SculkRat.DARTING) {
                body.y += 1.2F;
                head.xRot += 0.15F;
                jaw.xRot += 0.4F;
            }
        }

        /** Holding on to the King, legs spread and dug in. */
        void cling(int seat, float age, boolean asleep, boolean snaps) {
            root.getAllParts().forEach(ModelPart::resetPose);
            for (int i = 0; i < 4; i++) {
                leg[i].zRot -= (i % 2 == 0 ? 1 : -1) * 1.15F;
                leg[i].xRot += (i < 2 ? -0.75F : 0.75F) + 0.06F * Mth.sin(age * 0.2F + seat * 1.7F + i);
                low[i].zRot += (i % 2 == 0 ? 1 : -1) * 0.8F;
            }
            float breath = Mth.sin(age * (asleep ? 0.05F : 0.13F) + seat * 2.1F);
            body.xScale = body.zScale = 1 + 0.015F * breath;
            tail.xRot -= 0.5F;
            tail.yRot += Mth.sin(age * 0.15F + seat) * 0.3F;
            if (asleep) {
                head.xRot += 0.5F;
                head.zRot += (seat % 2 == 0 ? 1 : -1) * 0.25F;
                return;
            }
            head.xRot -= 0.12F + 0.05F * breath;
            head.yRot += Mth.sin(age * 0.045F + seat * 2.6F) * 0.5F;
            jaw.xRot += snaps ? 0.4F + 0.4F * Mth.sin(age * 1.6F + 1.5F) : 0.05F + 0.1F * Math.max(0, Mth.sin(age * 0.11F + seat * 1.3F));
            if (snaps) head.xRot -= 0.35F;
        }
    }
}
