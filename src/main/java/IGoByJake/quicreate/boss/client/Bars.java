package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The bosses' health bars. Each has a picture of its own, textures/gui/boss_bar: the frame with its emblem (208 by 24, the bar lies in it at
 * 13, 10), under it the bar empty (at 24) and full (at 32), 182 by 5. A boss without a picture gets the game's bar.
 *
 * <p>The game's own bars: it draws bar, notches, what is left of it, notches again. ImmediatelyFast gathers that up and draws it sorted by
 * whether it is see-through, in the order in which each sort first came up; and as the first bar came up see-through, what is left of it went
 * over all the notches. So the first one is drawn solid too, and the notches come last.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class Bars {
    private static final int WIDE = 208, HIGH = 24, X = 13, Y = 10, BAR = 182, THICK = 5, EMPTY = 24, FULL = 32;

    private Bars() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void bar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        ResourceLocation picture = picture(event.getBossEvent().getName());
        if (picture == null) {
            RenderSystem.disableBlend();
            return;
        }
        event.setCanceled(true);
        if (Fanfare.hides(event.getBossEvent().getName().getStyle().getInsertion().substring(PhasedBoss.BAR.length()))) {
            event.setIncrement(0);
            RenderSystem.disableBlend();
            return;
        }
        event.setIncrement(30);
        GuiGraphics g = event.getGuiGraphics();
        int x = event.getX() - X, y = event.getY() - 3, left = Mth.ceil(Mth.clamp(event.getBossEvent().getProgress(), 0, 1) * BAR);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(picture, x + X, y + Y, 0, EMPTY, BAR, THICK, 256, 64);
        if (left > 0) g.blit(picture, x + X, y + Y, 0, FULL, left, THICK, 256, 64);
        g.blit(picture, x, y, 0, 0, WIDE, HIGH, 256, 64);
        g.drawCenteredString(Minecraft.getInstance().font, event.getBossEvent().getName(), event.getX() + BAR / 2, event.getY() - 9, 0xFFFFFF);
    }

    private static ResourceLocation picture(Component name) {
        String by = name.getStyle().getInsertion();
        if (by == null || !by.startsWith(PhasedBoss.BAR)) return null;
        ResourceLocation at = Bosses.id("textures/gui/boss_bar/" + by.substring(PhasedBoss.BAR.length()) + ".png");
        return Minecraft.getInstance().getResourceManager().getResource(at).isPresent() ? at : null;
    }
}
