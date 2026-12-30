package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.entity.Critter;
import IGoByJake.quicreate.boss.entity.Field;
import IGoByJake.quicreate.boss.entity.Prop;
import IGoByJake.quicreate.boss.entity.Ray;
import IGoByJake.quicreate.boss.entity.Shot;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Everything a boss throws, plants, spawns or sets alight. The solid ones share one model of loose pieces ("things"). */
public final class ThingRenderers {
    private ThingRenderers() {
    }

    private interface Draws<T> {
        void draw(T e, float partial, float age, Pieces.Sink out);
    }

    private static class Thing<T extends Entity> extends LooseRenderer<T> {
        private final Draws<T> how;

        Thing(EntityRendererProvider.Context context, float shadow, Draws<T> how) {
            super(context, ClientSetup.THINGS, "things", shadow);
            this.how = how;
        }

        @Override
        protected void pieces(T e, float partial, float age, Pieces.Sink out) {
            how.draw(e, partial, age, out);
        }

        @Override
        protected RenderType look(T e, ResourceLocation texture) {
            return e instanceof Shot s && s.kind() == Shot.Kind.FROTH ? RenderType.entityTranslucent(texture) : super.look(e, texture);
        }
    }

    public static EntityRenderer<Shot> shot(EntityRendererProvider.Context c) {
        return new Thing<>(c, 0.3F, Shot::draw);
    }

    public static EntityRenderer<Prop> prop(EntityRendererProvider.Context c) {
        return new Thing<>(c, 0.8F, Prop::draw);
    }

    public static EntityRenderer<Critter> critter(EntityRendererProvider.Context c) {
        return new Thing<>(c, 0.4F, Critter::draw);
    }

    /** Only marks, lifted ground and waves are drawn; everything else about a field is particles. */
    public static class Fields extends Thing<Field> {
        public Fields(EntityRendererProvider.Context context) {
            super(context, 0, Field::draw);
        }

        @Override
        public void render(Field e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            if (e.kind() == Field.MARK) Warning.draw(e, e.getPosition(partial), e.side(), e.reach(), e.done(partial), e.tickCount, pose, buffers);
            else if (e.kind() == Field.LANE) Warning.lane(e, partial, pose, buffers);
            else if (e.kind() == Field.FAN) Warning.fan(e, partial, pose, buffers);
            else if (e.kind() == Field.HEAP || e.kind() == Field.RIPPLE || e.kind() == Field.WAVE) super.render(e, yaw, partial, pose, buffers, light);
        }
    }

    /** See {@link Beams}. Before it burns there is nothing to draw but the strands that some of them have. */
    public static class Rays extends EntityRenderer<Ray> {
        public Rays(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Ray e) {
            return LooseRenderer.texture("things");
        }

        @Override
        public void render(Ray e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            if (!e.hot() && !e.beam() && !e.stranded()) return;
            Vec3 from = e.getPosition(partial), to = e.endO.lerp(e.endN, partial).subtract(from);
            if (!e.hot() && e.stranded()) {
                Beams.strands(pose, buffers, Vec3.ZERO, to, entityRenderDispatcher.camera.getPosition().subtract(from), Math.min(1, e.warmth(partial)), e.getId());
                return;
            }
            if (e.beam()) {                                         // reaches out, thin; then it swells, and that is when it burns
                double there = Math.min(1, e.warmth(partial)), over = Mth.clamp(e.left(partial) / 4, 0, 1), much = e.hot() ? Mth.clamp((e.warmth(partial) - 1) * e.warns() / 3 + 0.35, 0, 1) : 0.35;
                Beams.beam(pose, buffers, Vec3.ZERO, to.scale(there * there * (3 - 2 * there)), e.width() * much * over, e.colour(), e.tickCount + partial);
                return;
            }
            double wide = e.width() * Mth.clamp((e.warmth(partial) - 1) * e.warns() / 3 + 0.3, 0, 1) * Mth.clamp(e.left(partial) / 3, 0, 1);
            if (e.jet()) Beams.jet(pose, buffers, Vec3.ZERO, to, wide * 1.5, e.colour(), e.tickCount + partial);
            else Beams.rope(pose, buffers, Vec3.ZERO, to, wide, e.colour(), e.second(), e.tickCount + partial, Mth.clamp(1 - e.left(partial) / 14, 0, 1));
        }
    }
}
