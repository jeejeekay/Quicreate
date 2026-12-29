package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.item.ChakramItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Moon Chakram in somebody's hand, and only there (models/item/moon_chakram.json asks for this in the four ways a hand holds it): the
 * two blades as they lie together, and its little moon turning in the middle, which pops up when they have come into view. Everywhere else, and while it is out, it is its flat picture.
 */
public final class ChakramInHand extends BlockEntityWithoutLevelRenderer {
    static final ResourceLocation HELD = Bosses.id("item/moon_chakram_held");
    private static final ResourceLocation SKIN = LooseRenderer.texture("things"), GLOW = LooseRenderer.texture("things_glow");
    private static ChakramInHand only;
    private ModelPart moon;

    /** How long the little moon takes to be there, in ticks, and how long after it was taken out it may still be waiting to be seen. */
    private static final float GROWS = 6, WAITS = 40, NEVER = Float.NEGATIVE_INFINITY;
    /** Since when, by their own clock, somebody has had one in a hand: main hand and off hand; missing if it is out, or not in that hand. */
    private static final Map<Player, float[]> SINCE = new WeakHashMap<>();
    /** The same for one's own view, where the hand has to come up first: when it was up. */
    private static final float[] SEEN = {NEVER, NEVER};
    /** Whose hands are being drawn; nobody's while it is one's own view. */
    @Nullable
    private static LivingEntity whose;

    static void tick(Minecraft mc) {
        whose = null;
        if (mc.level == null) return;
        for (Player p : mc.level.players()) for (InteractionHand hand : InteractionHand.values()) {
            int h = hand.ordinal();
            ItemStack s = p.getItemInHand(hand);
            boolean has = s.getItem() instanceof ChakramItem && !ChakramItem.out(s);
            float[] since = SINCE.computeIfAbsent(p, k -> new float[]{NEVER, NEVER});
            boolean had = since[h] != NEVER;
            if (!has) since[h] = NEVER;
            else if (!had) since[h] = p.tickCount;
            if (p != mc.player) continue;
            if (!has || !had) SEEN[h] = NEVER;
            else if (SEEN[h] == NEVER && p.tickCount - since[h] > WAITS) SEEN[h] = since[h];           // it was out long before one looked at one's own hand
        }
    }

    /** One's own hand, about to be drawn: once it is most of the way up, the little moon may come. */
    static void hand(RenderHandEvent event) {
        whose = null;
        Player p = Minecraft.getInstance().player;
        int h = event.getHand().ordinal();
        float[] since = SINCE.get(p);
        if (p == null || since == null || since[h] == NEVER || SEEN[h] != NEVER || !(event.getItemStack().getItem() instanceof ChakramItem)) return;
        if (event.getEquipProgress() < 0.35F) SEEN[h] = p.tickCount + event.getPartialTick();
    }

    static void body(@Nullable LivingEntity who) {
        whose = who;
    }

    /** How big the little moon is: it pops up out of nothing, a little too big, and settles. */
    private static float grown(ItemDisplayContext how) {
        Minecraft mc = Minecraft.getInstance();
        LivingEntity who = how.firstPerson() ? mc.player : whose;
        if (!(who instanceof Player p)) return 1;
        boolean right = how == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || how == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        int h = right == (p.getMainArm() == HumanoidArm.RIGHT) ? 0 : 1;
        float from;
        if (how.firstPerson()) from = SEEN[h];
        else {
            float[] since = SINCE.get(p);
            if (since == null) return 1;
            from = since[h];
        }
        if (from == NEVER) return 0;
        float x = Mth.clamp((p.tickCount + mc.getFrameTime() - from) / GROWS, 0, 1) - 1;
        return Math.max(0, 1 + 3.2F * x * x * x + 2.2F * x * x);
    }

    private ChakramInHand() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** What the item says of itself on a client. */
    public static IClientItemExtensions of() {
        return new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (only == null) only = new ChakramInHand();
                return only;
            }
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext how, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);                             // the blades have no way of being held of its own: that is done already
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, mc.getModelManager().getModel(HELD));
        float big = 0.23F * grown(how);
        if (big < 0.004F) {
            pose.popPose();
            return;
        }
        if (moon == null) moon = mc.getEntityModels().bakeLayer(ClientSetup.THINGS).getChild("moonorb");
        float t = (Util.getMillis() % 1_000_000) / 50F;
        pose.mulPose(Axis.ZP.rotationDegrees(t * 6));
        pose.mulPose(Axis.YP.rotationDegrees(t * 9));
        pose.mulPose(Axis.XP.rotationDegrees(25));
        pose.scale(big, big, big);
        moon.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, overlay);
        moon.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.55F, 0.55F, 0.55F, 1);
        pose.popPose();
    }
}
