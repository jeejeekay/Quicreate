package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.core.LairBoss;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Any boss that knows where its own pieces go ({@link LairBoss#draw}). */
public class LairRenderer<T extends LairBoss> extends LooseRenderer<T> {
    private final String name;
    private final Map<String, ResourceLocation> skins = new HashMap<>();

    public LairRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, float shadow) {
        super(context, layer, name, shadow);
        this.name = name;
    }

    @Override
    protected boolean ready(T e) {
        return e.tickCount > 1;
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return skins.computeIfAbsent(e.skin(), s -> texture(name + s));
    }

    @Override
    protected ResourceLocation glow(T e) {
        return skins.computeIfAbsent(e.skin() + "_glow", s -> texture(name + s));
    }

    @Override
    protected net.minecraft.client.renderer.RenderType look(T e, ResourceLocation texture) {
        return e.glassy() ? net.minecraft.client.renderer.RenderType.entityTranslucent(texture) : super.look(e, texture);
    }

    @Override
    protected float solid(T e, float partial) {
        return e.solid(partial);
    }

    @Override
    protected void pieces(T e, float partial, float age, Pieces.Sink out) {
        e.draw(partial, age, out);
    }

    @Override
    public void render(T e, float yaw, float partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        IGoByJake.quicreate.boss.core.PhasedBoss.Orb o = e.brews(partial);
        if (o != null) Beams.orb(pose, buffers, o.at().subtract(e.getPosition(partial)), o.size(), o.one(), o.two(), e.tickCount + partial);
    }
}
