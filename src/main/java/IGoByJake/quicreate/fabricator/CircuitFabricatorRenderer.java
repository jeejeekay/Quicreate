package IGoByJake.quicreate.fabricator;

import IGoByJake.quicreate.Quicreate;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the moving parts of the Circuit Fabricator (the block model is the still machine):
 * <ul>
 *   <li>the item being built, lying on the shelf (a finished one when idle);</li>
 *   <li>the press: a block on a rod under the head that comes down onto the item at the end of every step
 *   ({@link #pressDrop});</li>
 *   <li>while working, its lamps at full brightness: {@code block/circuit_fabricator/lights} is an animated texture
 *   laid over the front faces by their place in the block, so a lamp pixel sits on the lamp it lights ({@code LAMPS} in
 *   tools/fabricator_art.py).</li>
 * </ul>
 * All coordinates are for a north-facing machine, in sixteenths, then turned to the block's facing.
 */
public class CircuitFabricatorRenderer implements BlockEntityRenderer<CircuitFabricatorBlockEntity> {

    private static final ResourceLocation PRESS = new ResourceLocation(Quicreate.MODID, "block/circuit_fabricator/press");
    private static final ResourceLocation LIGHTS = new ResourceLocation(Quicreate.MODID, "block/circuit_fabricator/lights");

    /** Shelf top, the press block's footprint and height, its raised bottom (right up against the head) and the head's underside. */
    private static final float SHELF = 5F, PX0 = 5.5F, PX1 = 10.5F, PZ0 = 5F, PZ1 = 10F, PH = 2F, HEAD = 11F, UP = HEAD - PH;
    /** Where the item lies on the shelf. */
    private static final float ITEM_X = 8F, ITEM_Z = 7.5F;

    public CircuitFabricatorRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(CircuitFabricatorBlockEntity be, float partial, PoseStack ms, MultiBufferSource buffers, int light, int overlay) {
        ms.pushPose();
        float yRot = (be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot() + 180) % 360;
        ms.translate(0.5, 0, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(-yRot));
        ms.translate(-0.5, 0, -0.5);

        // The item on the shelf, flat, its top toward the back.
        ItemStack item = be.shelfItem();
        if (!item.isEmpty()) {
            ms.pushPose();
            ms.translate(ITEM_X / 16, (SHELF + 0.15F) / 16, ITEM_Z / 16);
            ms.mulPose(Axis.XP.rotationDegrees(-90));
            ms.mulPose(Axis.ZP.rotationDegrees(180));
            ms.scale(0.4F, 0.4F, 0.4F);
            Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ms, buffers, be.getLevel(), 0);
            ms.popPose();
        }

        // The press and its rod.
        boolean running = be.working() && !be.paused();
        float drop = running ? pressDrop((be.progress() + partial) / CircuitFabricatorBlockEntity.STEP_TICKS) : 0F;
        float touch = SHELF + 0.35F;
        float bottom = UP - (UP - touch) * drop;
        TextureAtlasSprite press = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(PRESS);
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        box(ms, solid, press, PX0, bottom, PZ0, PX1, bottom + PH, PZ1, light, 0, 2, 5);
        if (bottom + PH < HEAD - 0.01F) box(ms, solid, press, 7.5F, bottom + PH, 7F, 8.5F, HEAD, 8F, light, 10, 0, 0);

        // Lamps, lit while it works (the texture itself blinks).
        if (running) {
            TextureAtlasSprite lamps = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(LIGHTS);
            VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
            front(ms, glow, lamps, 1F, 0F, 15F, 3F, 0.98F);   // cabinet front (z = 1)
            front(ms, glow, lamps, 1F, 11F, 15F, 16F, 1.98F); // head front (z = 2)
        }
        ms.popPose();
    }

    /** Press timing in ticks, counted back from the end of a step: it comes down fast, rests, lifts fast. */
    private static final float DOWN_TICKS = 8F, REST_TICKS = 12F, UP_TICKS = 6F, END_GAP_TICKS = 2F;

    /**
     * How far down the press is (0 up, 1 touching) at this point of a step (0..1): it waits, then near the end of
     * the step snaps down onto the item, rests on it, and lifts just before the step ends. The motion takes about
     * 1.4 s whatever the step length (it used to take about 3.3 s of a 15 s step).
     */
    static float pressDrop(float t) {
        t = t - (float) Math.floor(t);
        float ticks = t * CircuitFabricatorBlockEntity.STEP_TICKS;
        float start = CircuitFabricatorBlockEntity.STEP_TICKS - END_GAP_TICKS - UP_TICKS - REST_TICKS - DOWN_TICKS;
        float k = ticks - start;
        if (k < 0F) return 0F;
        if (k < DOWN_TICKS) return easeIn(k / DOWN_TICKS);
        k -= DOWN_TICKS;
        if (k < REST_TICKS) return 1F;
        k -= REST_TICKS;
        if (k < UP_TICKS) return 1F - ease(k / UP_TICKS);
        return 0F;
    }

    /** Accelerates into the stroke, so the press lands with a thump instead of settling. */
    private static float easeIn(float x) {
        return x * x;
    }

    private static float ease(float x) {
        return x * x * (3 - 2 * x);
    }

    /** A north-facing quad at depth z over x0..x1, y0..y1, its texture in the same place as the block face's. */
    private static void front(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s, float x0, float y0, float x1, float y1, float z) {
        Matrix4f m = ms.last().pose();
        Matrix3f n = ms.last().normal();
        int full = LightTexture.FULL_BRIGHT;
        quad(vc, m, n, s, full, 0, 0, -1,
                new float[]{x1, y0, z}, new float[]{x0, y0, z}, new float[]{x0, y1, z}, new float[]{x1, y1, z},
                16 - x1, 16 - y0, 16 - x0, 16 - y1);
    }

    /**
     * A textured box (sixteenths), all six faces. On the texture its four sides are at {@code u}, 0; its top is at {@code u},
     * {@code below} and its bottom as far down, {@code right} more to the right.
     */
    private static void box(PoseStack ms, VertexConsumer vc, TextureAtlasSprite s,
                            float x0, float y0, float z0, float x1, float y1, float z1, int light, float u, float below, float right) {
        Matrix4f m = ms.last().pose();
        Matrix3f n = ms.last().normal();
        float w = x1 - x0, h = y1 - y0, d = z1 - z0;
        // north / south
        quad(vc, m, n, s, light, 0, 0, -1, new float[]{x1, y0, z0}, new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, u, h, u + w, 0);
        quad(vc, m, n, s, light, 0, 0, 1, new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1}, u, h, u + w, 0);
        // west / east
        quad(vc, m, n, s, light, -1, 0, 0, new float[]{x0, y0, z0}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x0, y1, z0}, u, h, u + d, 0);
        quad(vc, m, n, s, light, 1, 0, 0, new float[]{x1, y0, z1}, new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, u, h, u + d, 0);
        // down / up
        quad(vc, m, n, s, light, 0, -1, 0, new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x0, y0, z1}, u + right, below, u + right + w, below + d);
        quad(vc, m, n, s, light, 0, 1, 0, new float[]{x0, y1, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0}, new float[]{x0, y1, z0}, u, below, u + w, below + d);
    }

    /**
     * Four corners (sixteenths) in order bottom-left, bottom-right, top-right, top-left as seen from outside, with
     * texture pixels u0..u1 across and v0 at the bottom edge, v1 at the top.
     */
    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, TextureAtlasSprite s, int light, float nx, float ny, float nz,
                             float[] a, float[] b, float[] c, float[] d, float u0, float v0, float u1, float v1) {
        vertex(vc, m, n, a, s.getU(u0), s.getV(v0), light, nx, ny, nz);
        vertex(vc, m, n, b, s.getU(u1), s.getV(v0), light, nx, ny, nz);
        vertex(vc, m, n, c, s.getU(u1), s.getV(v1), light, nx, ny, nz);
        vertex(vc, m, n, d, s.getU(u0), s.getV(v1), light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float[] p, float u, float v, int light, float nx, float ny, float nz) {
        vc.vertex(m, p[0] / 16F, p[1] / 16F, p[2] / 16F).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
