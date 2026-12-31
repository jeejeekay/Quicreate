package IGoByJake.quicreate.client;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

/**
 * Whether Quicreate's own shader pack is on, and how it bends the world. Oculus is not a build dependency: if it is
 * missing or has changed, the answer is no, and everything is drawn as usual.
 */
public final class OurShader {
    /** As in the pack's lib/curve.glsl: flat up to here, then the land sinks by the setting CURVE at the render distance. */
    private static final float FLAT = 64.0F;
    /** From the middle of a chunk section to its corners, seen from above, and a bit. */
    private static final float REACH = 12.5F;
    private static final Set<String> CURVED = Set.of("minecraft:overworld", "ad_astra:moon", "ad_astra:mars", "ad_astra:venus",
            "ad_astra:mercury", "ad_astra:glacio");

    private static Method currentPack;
    private static Object asked;
    private static boolean ours, failed;
    private static float curve, sight;

    /** For the picture being made: how far the land sinks at the render distance (0: not at all), and from where it is seen. */
    private static float bend, wide = 1;
    private static double eyeX, eyeZ;

    private OurShader() {
    }

    /** Asked anew only when the pack changes. Our pack is known by its settings, so its file may have any name. */
    public static boolean on() {
        if (failed) return false;
        try {
            if (currentPack == null) currentPack = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack");
            Object pack = ((Optional<?>) currentPack.invoke(null)).orElse(null);
            if (pack != asked) {
                asked = pack;
                ours = false;
                curve = 0;
                sight = 0;
                if (pack != null) {
                    Object options = pack.getClass().getMethod("getShaderPackOptions").invoke(pack);
                    Object set = options.getClass().getMethod("getOptionSet").invoke(options);
                    Map<?, ?> numbers = (Map<?, ?>) set.getClass().getMethod("getStringOptions").invoke(set);
                    ours = numbers.containsKey("INK_EDGES") && numbers.containsKey("VEIL_END");
                    if (ours) {
                        Object values = options.getClass().getMethod("getOptionValues").invoke(options);
                        if (numbers.containsKey("CURVE")) curve = number(values, "CURVE");
                        if (numbers.containsKey("DIVE_SIGHT")) sight = number(values, "DIVE_SIGHT");
                    }
                }
            }
            return ours;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException | NumberFormatException e) {
            failed = true;
            return false;
        }
    }

    private static float number(Object values, String setting) throws ReflectiveOperationException {
        Class<?> type = Class.forName("net.irisshaders.iris.shaderpack.option.values.OptionValues");
        return Float.parseFloat((String) type.getMethod("getStringValueOrDefault", String.class).invoke(values, setting));
    }

    /**
     * How far one sees with the eye under water, in blocks, or 0 with the eye in the air. The game's own water fog begins at
     * 24 blocks when you fall in and takes its time to open; the pack has a fog of its own there, by its setting DIVE_SIGHT.
     */
    public static float sightUnderWater() {
        return on() && Minecraft.getInstance().gameRenderer.getMainCamera().getFluidInCamera() == FogType.WATER ? sight : 0;
    }

    /** Once for every search for the chunks in sight. */
    public static void look() {
        Minecraft game = Minecraft.getInstance();
        bend = on() && game.level != null && CURVED.contains(game.level.dimension().location().toString()) ? curve : 0;
        wide = Math.max(game.options.getEffectiveRenderDistance() * 16 - FLAT, 64);
        Vec3 eye = game.gameRenderer.getMainCamera().getPosition();
        eyeX = eye.x;
        eyeZ = eye.z;
    }

    /** How far the middle of a chunk section sinks, in blocks. */
    public static int sunk(int x, int z) {
        if (bend <= 0) return 0;
        float d = out(x, z) - FLAT;
        return d <= 0 ? 0 : Math.round(bend * d * d / (wide * wide));
    }

    /** By how much its corners can lie higher or lower than that. */
    public static float slack(int x, int z) {
        if (bend <= 0) return 0;
        float d = out(x, z) - FLAT;
        return d <= -REACH ? 0 : bend * REACH * (2 * Math.max(d, 0) + REACH) / (wide * wide) + 0.5F;
    }

    private static float out(int x, int z) {
        double dx = x - eyeX, dz = z - eyeZ;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }
}
