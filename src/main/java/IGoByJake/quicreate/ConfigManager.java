package IGoByJake.quicreate;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** Settings: config/quicreate-client.toml for what the player sees, config/quicreate-common.toml for the world. Both are read again as soon as they are saved. */
public final class ConfigManager {
    public static final ForgeConfigSpec.IntValue NOSE_RANGE, NOSE_MOBS, NOSE_LINES, MOWZIE_BARS;
    public static final ForgeConfigSpec.BooleanValue WATER_BOILS, PLANET_HEAT, VOID_TANKS_FILL, VOID_MOTORS_CROSS, TITLE_FRAMES, STRANGERS_ROAR;
    private static final ForgeConfigSpec CLIENT, COMMON;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Star Nose (use it, or sneak with it on, to see ores and buildings through rock)").push("star_nose");
        NOSE_RANGE = b.comment("How far ores and buildings show, in blocks. Never farther than the render distance.").defineInRange("range", 128, 16, 256);
        NOSE_MOBS = b.comment("How far creatures show, in blocks. 0 = not at all.").defineInRange("mobs", 32, 0, 96);
        NOSE_LINES = b.comment("How far the edges of blocks in front of you are drawn, in blocks. 0 = not at all.").defineInRange("outlines", 32, 0, 96);
        b.pop();
        TITLE_FRAMES = b.comment("When a boss begins its fight with you, a frame of its place closes in on your screen for three seconds, with its name: Quicreate's own bosses, and those of Cataclysm and Mowzie's Mobs. false = none of that.").define("boss_title_frames", true);
        CLIENT = b.build();
        b = new ForgeConfigSpec.Builder();
        WATER_BOILS = b.comment("Water put down on Venus and Mercury boils away at once, unless a temperature regulator keeps the place cool.").define("water_boils_on_hot_planets", true);
        PLANET_HEAT = b.comment("Create's steam engines on Venus and Mercury are always at full heat, without burners.").define("hot_planets_heat_boilers", true);
        VOID_TANKS_FILL = b.comment("Void Tanks go on filling at their last rate while the place they are pumped into is not loaded.").define("void_tanks_fill_unloaded", true);
        VOID_MOTORS_CROSS = b.comment("Void Motors turn each other from one dimension to another as well, and keep the speed and stress they last had while the place of the one that is driven is not loaded.").define("void_motors_across_dimensions", true);
        MOWZIE_BARS = b.comment("How near one has to come to a boss of Mowzie's Mobs for its health bar to show, in blocks. It goes again half as far again away. 0 = as that mod does it: from as far as the boss is loaded.").defineInRange("mowzies_boss_bar_range", 32, 0, 256);
        STRANGERS_ROAR = b.comment("Umvuthi of Mowzie's Mobs begins a fight with the roar it has, and Cataclysm's Ancient Remnant is heard as it wakes with its mouth open. false = as those mods do it.").define("other_bosses_roar_first", true);
        COMMON = b.build();
    }

    private ConfigManager() {
    }

    static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CLIENT);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, COMMON);
    }
}
