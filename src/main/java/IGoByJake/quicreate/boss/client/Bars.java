package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The notches in a boss's health bar. The game draws bar, notches, what is left of it, notches again. ImmediatelyFast gathers that
 * up and draws it sorted by whether it is see-through, in the order in which each sort first came up; and as the first bar came up
 * see-through, what is left of it went over all the notches. So the first one is drawn solid too, and the notches come last.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class Bars {
    private Bars() {
    }

    @SubscribeEvent
    public static void bar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        RenderSystem.disableBlend();
    }
}
