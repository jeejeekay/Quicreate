package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Pieces;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws something that is made of loose pieces, each put into the world on its own: no joints, no parents. The body's
 * own maths says where every piece goes. A piece is modelled with its length along -z and its back toward -y.
 */
public abstract class LooseRenderer<T extends Entity> extends EntityRenderer<T> {
    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private final ResourceLocation skin, glow;

    protected record Placed(ModelPart part, Matrix4f at, Matrix3f normal, float glow, int tint) {
    }

    protected LooseRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String texture, float shadow) {
        super(context);
        root = context.bakeLayer(layer);
        skin = texture(texture);
        glow = texture(texture + "_glow");
        shadowRadius = shadow;
    }

    static ResourceLocation texture(String name) {
        return Bosses.id("textures/entity/boss/" + name + ".png");
    }

    /** Nothing of ours is ever left out by {@link Entity#noCulling}, so whether it is in the picture is asked here: by the box it says it fills, for its pieces are all over the place. */
    @Override
    public boolean shouldRender(T e, net.minecraft.client.renderer.culling.Frustum picture, double x, double y, double z) {
        return e.shouldRender(x, y, z) && picture.isVisible(e.getBoundingBoxForCulling().inflate(0.5));
    }

    /** Every piece, in world coordinates. */
    protected abstract void pieces(T e, float partial, float age, Pieces.Sink out);

    protected boolean ready(T e) {
        return true;
    }

    protected ResourceLocation glow(T e) {
        return glow;
    }

    /** Whatever else belongs to it, drawn round this origin. */
    protected void more(T e, Vec3 origin, float partial, float age, PoseStack pose, MultiBufferSource buffers, int light) {
    }

    /** How much of it can be seen, 0 to 1. Pieces with a ! in front of their name are always solid and bright, those with a ~ only solid: they are drawn first, inside the rest. */
    protected float solid(T e, float partial) {
        return 1;
    }

    /** For things that are partly see-through. */
    protected RenderType look(T e, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return skin;
    }

    @Override
    public void render(T e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        if (!ready(e)) return;
        Vec3 origin = e.getPosition(partial);
        float age = e.tickCount + partial;
        List<Placed> all = new ArrayList<>(64), hard = new ArrayList<>(), firm = new ArrayList<>();
        float solid = solid(e, partial);
        List<Object[]> earth = new ArrayList<>();                            // and what is made of the ground itself: a name with # in front
        Map<String, List<Matrix4f>> built = new HashMap<>();                // what is made of blocks: a name with @ in front
        pieces(e, partial, age, (name, at, forward, up, wide, along, g) -> {
            if (name.charAt(0) == '#') {
                net.minecraft.world.level.block.state.BlockState s = ground(e, name, at);
                if (s == null) return;
                Vec3 l = up.cross(forward).normalize(), u = forward.cross(l), o = at.subtract(origin);
                float w = (float) wide, h = (float) along;
                Matrix4f m = new Matrix4f((float) l.x * w, (float) l.y * w, (float) l.z * w, 0, (float) u.x * h, (float) u.y * h, (float) u.z * h, 0, (float) forward.x * w, (float) forward.y * w, (float) forward.z * w, 0, (float) o.x, (float) o.y, (float) o.z, 1);
                BlockPos over = BlockPos.containing(at.x, at.y + 0.9, at.z);
                earth.add(new Object[]{s, m, new Matrix3f((float) l.x, (float) l.y, (float) l.z, (float) u.x, (float) u.y, (float) u.z, (float) forward.x, (float) forward.y, (float) forward.z), LightTexture.pack(Math.max(4, e.level().getBrightness(LightLayer.BLOCK, over)), e.level().getBrightness(LightLayer.SKY, over))});
                return;
            }
            if (name.charAt(0) == '@') {
                Vec3 l = up.cross(forward).normalize(), u = forward.cross(l), o = at.subtract(origin);
                built.computeIfAbsent(name.substring(1), n -> new ArrayList<>()).add(new Matrix4f((float) l.x, (float) l.y, (float) l.z, 0, (float) u.x, (float) u.y, (float) u.z, 0, (float) forward.x, (float) forward.y, (float) forward.z, 0, (float) o.x, (float) o.y, (float) o.z, 1));
                return;
            }
            // no two faces quite in one plane, so nothing flickers
            int dye = name.indexOf(';');                                   // and a colour it is dyed, if there is one behind its name
            if (name.charAt(0) == '!') {
                hard.add(put(parts.computeIfAbsent(name.substring(1, dye), root::getChild), Integer.parseInt(name.substring(dye + 1)), at.subtract(origin), forward, up, wide, along, g));
                return;
            }
            if (name.charAt(0) == '~') {
                firm.add(put(parts.computeIfAbsent(name.substring(1), root::getChild), at.subtract(origin), forward, up, wide, along, g));
                return;
            }
            all.add(put(parts.computeIfAbsent(dye < 0 ? name : name.substring(0, dye), root::getChild), dye < 0 ? 0xFFFFFF : Integer.parseInt(name.substring(dye + 1)), at.subtract(origin).add(up.scale(all.size() % 5 * 0.0015)), forward, up, wide * (1 + all.size() % 6 * 0.006), along * (1 + all.size() % 7 * 0.004), g));
        });
        int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e instanceof LivingEntity l && l.hurtTime > 0)), lit = light(e);
        if (!firm.isEmpty()) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e)));
            for (Placed p : firm) draw(p, pose, out, lit, overlay, false, 1);
        }
        if (!hard.isEmpty()) {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(e)));
            for (Placed p : hard) draw(p, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false, 1);
            out = buffers.getBuffer(RenderType.eyes(glow(e)));
            for (Placed p : hard) draw(p, pose, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, true, 0.4F);
        }
        for (boolean glowing : new boolean[]{false, true}) {
            VertexConsumer out = buffers.getBuffer(glowing ? RenderType.eyes(glow(e)) : solid < 0.995F ? RenderType.entityTranslucent(getTextureLocation(e)) : look(e, getTextureLocation(e)));
            for (Placed p : all) draw(p, pose, out, lit, overlay, glowing, solid);
        }
        built.forEach((name, where) -> where.forEach(m -> blocks(name, m, pose, buffers, lit, OverlayTexture.NO_OVERLAY)));          // wood does not flash red
        for (Object[] b : earth) {
            pose.pushPose();
            pose.last().pose().mul((Matrix4f) b[1]);
            pose.last().normal().mul((Matrix3f) b[2]);
            pose.translate(-0.5, -0.5, -0.5);
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock((net.minecraft.world.level.block.state.BlockState) b[0], pose, buffers, (int) b[3], OverlayTexture.NO_OVERLAY, net.minecraftforge.client.model.data.ModelData.EMPTY, null);
            pose.popPose();
        }
        more(e, origin, partial, age, pose, buffers, lit);
    }

    /** The block this piece is: by its number, or whatever the ground is made of under it. */
    private static net.minecraft.world.level.block.state.BlockState ground(Entity e, String name, Vec3 at) {
        if (name.length() > 1) return net.minecraft.world.level.block.Block.stateById(Integer.parseInt(name.substring(1)));
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int i = 0; i < 3; i++, p.move(0, -1, 0)) {
            net.minecraft.world.level.block.state.BlockState s = e.level().getBlockState(p);
            if (s.isCollisionShapeFullBlock(e.level(), p) && !s.hasBlockEntity()) return s;
        }
        return null;
    }

    /** A wreck, in the blocks it is built of. */
    private static void blocks(String name, Matrix4f at, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.last().pose().mul(at);
        pose.last().normal().mul(new Matrix3f(at));
        net.minecraft.client.renderer.block.BlockRenderDispatcher blocks = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
        IGoByJake.quicreate.boss.earth.Wrecks.of(name).forEach((p, state) -> {
            pose.pushPose();
            pose.translate(p.getX() - 0.5, p.getY() - 0.5, p.getZ() - 0.5);
            blocks.renderSingleBlock(state, pose, buffers, state.getLightEmission() > 0 ? LightTexture.FULL_BRIGHT : light, overlay, net.minecraftforge.client.model.data.ModelData.EMPTY, null);
            pose.popPose();
        });
        pose.popPose();
    }

    protected static Placed put(ModelPart part, Vec3 at, Vec3 f, Vec3 up, double wide, double along, double glow) {
        return put(part, 0xFFFFFF, at, f, up, wide, along, glow);
    }

    protected static Placed put(ModelPart part, int tint, Vec3 at, Vec3 f, Vec3 up, double wide, double along, double glow) {
        Vec3 l = up.cross(f).normalize(), u = f.cross(l);
        // model: x to its left, y down, z behind
        Matrix3f turn = new Matrix3f((float) l.x, (float) l.y, (float) l.z, (float) -u.x, (float) -u.y, (float) -u.z, (float) -f.x, (float) -f.y, (float) -f.z);
        Matrix4f m = new Matrix4f().translation((float) at.x, (float) at.y, (float) at.z).mul(new Matrix4f(turn)).scale((float) wide, (float) wide, (float) along);
        return new Placed(part, m, turn, (float) Mth.clamp(glow, 0.04, 1), tint);
    }

    protected static void draw(Placed p, PoseStack pose, VertexConsumer out, int light, int overlay, boolean glowing) {
        draw(p, pose, out, light, overlay, glowing, 1);
    }

    private static void draw(Placed p, PoseStack pose, VertexConsumer out, int light, int overlay, boolean glowing, float solid) {
        pose.pushPose();
        pose.last().pose().mul(p.at);
        pose.last().normal().mul(p.normal);
        float g = glowing ? p.glow * solid : 1;
        p.part.render(pose, out, glowing ? LightTexture.FULL_BRIGHT : light, glowing ? OverlayTexture.NO_OVERLAY : overlay, g * (p.tint >> 16 & 255) / 255F, g * (p.tint >> 8 & 255) / 255F, g * (p.tint & 255) / 255F, glowing ? 1 : solid);
        pose.popPose();
    }

    /** Lit by the open air over it, never quite dark. */
    protected static int light(Entity e) {
        BlockPos p = e instanceof IGoByJake.quicreate.boss.earth.Driftback ? BlockPos.containing(e.getLightProbePosition(1)) : e.blockPosition().above(2);
        return LightTexture.pack(Math.max(e instanceof IGoByJake.quicreate.boss.core.LairBoss b && b.glassy() ? 11 : 6, e.level().getBrightness(LightLayer.BLOCK, p)), e.level().getBrightness(LightLayer.SKY, p));
    }
}
