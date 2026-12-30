package IGoByJake.quicreate.planet;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * One can live on Glacio: beds work there and are where one wakes up again. But only the Overworld keeps the time, and the game does not let
 * another world turn its clock, so whoever slept on Glacio woke up in the same night. Here the clock is turned for them.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class GlacioNights {
    public static final ResourceLocation GLACIO = new ResourceLocation("ad_astra", "glacio");

    private GlacioNights() {
    }

    @SubscribeEvent
    public static void slept(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().location().equals(GLACIO)) return;
        ServerLevel clock = level.getServer().overworld();
        clock.setDayTime(event.getNewTime());
        if (clock.isRaining() && clock.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_WEATHER_CYCLE)) clock.setWeatherParameters(6000, 0, false, false);
    }
}
