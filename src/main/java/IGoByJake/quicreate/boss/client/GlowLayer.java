package IGoByJake.quicreate.boss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.function.Function;

/** The parts that shine in the dark, from a second texture. */
public class GlowLayer<T extends Entity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private final Function<T, ResourceLocation> texture;

    public GlowLayer(RenderLayerParent<T, M> parent, Function<T, ResourceLocation> texture) {
        super(parent);
        this.texture = texture;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (e.isInvisible()) return;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(texture.apply(e))), 15728640, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
    }
}
