package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.SandstormTrinkets;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tooltip lines for the sandstorm trinket tags: quicreate:sandstorm_sight and quicreate:sandstorm_ward. */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class SandstormTooltips {

    private SandstormTooltips() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(SandstormTrinkets.SIGHT)) {
            event.getToolTip().add(Component.translatable("tooltip.quicreate.sandstorm_sight").withStyle(ChatFormatting.GRAY));
        }
        if (event.getItemStack().is(SandstormTrinkets.WARD)) {
            event.getToolTip().add(Component.translatable("tooltip.quicreate.sandstorm_ward").withStyle(ChatFormatting.GRAY));
        }
    }
}
