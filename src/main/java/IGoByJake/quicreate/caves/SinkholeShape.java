package IGoByJake.quicreate.caves;

import net.minecraft.util.Mth;

/**
 * The one sinkhole shape, shared by Venus's sinkholes and the hoodoo maze's: a shaft that bulges in and out on
 * the way down, leans out toward the top, and flares into a funnel at the rim.
 */
final class SinkholeShape {

    private SinkholeShape() {
    }

    /**
     * Radius at height y of a sinkhole running from bottom up to top: base at the bottom, plus roughness bulges,
     * plus slope spread evenly up to the top, plus a funnel of funnelWidth over the top funnelDepth blocks.
     */
    static float radius(float base, float slope, int funnelDepth, int funnelWidth, float roughness, float phase, int y, int top, int bottom) {
        float frac = Mth.clamp((float) (y - bottom) / Math.max(1, top - bottom), 0, 1);
        float r = base + roughness * Mth.sin(phase + y * 0.17F) * Mth.sin(phase * 1.7F + y * 0.05F) + slope * frac;
        int fromTop = Math.max(0, top - y);
        if (fromTop < funnelDepth && funnelDepth > 0) {
            float f = 1 - (float) fromTop / funnelDepth;
            r += funnelWidth * f * f;
        }
        return Math.max(1.5F, r);
    }

    /** How far up the shaft y is: 0 at the bottom, 1 at the top. The lean is tilt times this. */
    static float height(int y, int top, int bottom) {
        return Mth.clamp((float) (y - bottom) / Math.max(1, top - bottom), 0, 1);
    }
}
