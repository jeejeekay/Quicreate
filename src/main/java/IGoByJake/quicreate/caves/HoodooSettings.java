package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Every number of a hoodoo field, set in data/quicreate/worldgen/configured_feature/hoodoo_field.json. Any setting
 * left out uses the default shown here. Changes apply to chunks generated after the world is reloaded. Distances
 * and sizes are in blocks; chances and shares are 0 to 1.
 */
public record HoodooSettings(Layout layout, MazeSettings maze, Walls walls, Details details, Wind wind, Storms storms, Mobs mobs, Sinkholes sinkholes,
                             Plaza plaza) implements FeatureConfiguration {

    /** Overall shape, from the centre out. */
    public record Layout(int radius, int plazaRadius, int slopeWidth, int moundWidth, int bowlWidth, int floorDrop,
                         float floorNoise, float floorNoiseScale) {
        public static final Layout DEFAULT = new Layout(300, 72, 10, 30, 20, 4, 2F, 48F);
        static final Codec<Layout> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(64, 600).optionalFieldOf("radius", DEFAULT.radius).forGetter(Layout::radius),
                Codec.intRange(0, 400).optionalFieldOf("plaza_radius", DEFAULT.plazaRadius).forGetter(Layout::plazaRadius),
                Codec.intRange(0, 100).optionalFieldOf("slope_width", DEFAULT.slopeWidth).forGetter(Layout::slopeWidth),
                Codec.intRange(0, 200).optionalFieldOf("mound_width", DEFAULT.moundWidth).forGetter(Layout::moundWidth),
                Codec.intRange(0, 100).optionalFieldOf("bowl_width", DEFAULT.bowlWidth).forGetter(Layout::bowlWidth),
                Codec.intRange(0, 64).optionalFieldOf("floor_drop", DEFAULT.floorDrop).forGetter(Layout::floorDrop),
                Codec.floatRange(0, 32).optionalFieldOf("floor_noise", DEFAULT.floorNoise).forGetter(Layout::floorNoise),
                Codec.floatRange(4, 1000).optionalFieldOf("floor_noise_scale", DEFAULT.floorNoiseScale).forGetter(Layout::floorNoiseScale)
        ).apply(i, Layout::new));
    }

    /** The maze itself. */
    public record MazeSettings(int corridorWidth, int wallThickness, int plainRings, int windowRings, int spireRings,
                               int cellLength, int gapWidth, float openingsInner, float openingsOuter,
                               int plazaEntrances, int outerExits, int minWallPiece) {
        public static final MazeSettings DEFAULT = new MazeSettings(14, 10, 3, 2, 2, 34, 14, 0.10F, 0.20F, 3, 3, 8);
        static final Codec<MazeSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(3, 64).optionalFieldOf("corridor_width", DEFAULT.corridorWidth).forGetter(MazeSettings::corridorWidth),
                Codec.intRange(1, 64).optionalFieldOf("wall_thickness", DEFAULT.wallThickness).forGetter(MazeSettings::wallThickness),
                Codec.intRange(0, 32).optionalFieldOf("plain_rings", DEFAULT.plainRings).forGetter(MazeSettings::plainRings),
                Codec.intRange(0, 32).optionalFieldOf("window_rings", DEFAULT.windowRings).forGetter(MazeSettings::windowRings),
                Codec.intRange(0, 32).optionalFieldOf("spire_rings", DEFAULT.spireRings).forGetter(MazeSettings::spireRings),
                Codec.intRange(8, 200).optionalFieldOf("cell_length", DEFAULT.cellLength).forGetter(MazeSettings::cellLength),
                Codec.intRange(2, 64).optionalFieldOf("gap_width", DEFAULT.gapWidth).forGetter(MazeSettings::gapWidth),
                Codec.floatRange(0, 1).optionalFieldOf("extra_openings_inner", DEFAULT.openingsInner).forGetter(MazeSettings::openingsInner),
                Codec.floatRange(0, 1).optionalFieldOf("extra_openings_outer", DEFAULT.openingsOuter).forGetter(MazeSettings::openingsOuter),
                Codec.intRange(1, 32).optionalFieldOf("plaza_entrances", DEFAULT.plazaEntrances).forGetter(MazeSettings::plazaEntrances),
                Codec.intRange(1, 32).optionalFieldOf("outer_exits", DEFAULT.outerExits).forGetter(MazeSettings::outerExits),
                Codec.intRange(0, 64).optionalFieldOf("min_wall_piece", DEFAULT.minWallPiece).forGetter(MazeSettings::minWallPiece)
        ).apply(i, MazeSettings::new));

        int pitch() {
            return corridorWidth + wallThickness;
        }

        int rings() {
            return Math.max(1, plainRings + windowRings + spireRings);
        }
    }

    /** Wall heights and blocks. */
    /**
     * Wall rock: horizontal bands band_thickness tall, each smooth Mars sandstone (sandstone_share), Mars cobblestone
     * (cobblestone_share) or Mars stone (the rest). thin_band_chance: share of bands split into two thinner ones.
     * band_wave / band_wave_scale: the bands rise and fall by up to band_wave blocks over about band_wave_scale blocks
     * (2D noise, one sample per column), so they aren't dead flat. conglomerate_share: bands of conglomerate (laid
     * in the cleanup pass, after the ores, so no ancient debris ends up in them).
     */
    public record Walls(int heightMin, int heightMax, int heightStep, float sandstoneShare, int bandThickness, float cobblestoneShare, float thinBandChance,
                        float bandWave, float bandWaveScale, float conglomerateShare) {
        public static final Walls DEFAULT = new Walls(30, 40, 3, 0.6F, 2, 0.15F, 0.25F, 5F, 30F, 0.1F);
        static final Codec<Walls> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 200).optionalFieldOf("height_min", DEFAULT.heightMin).forGetter(Walls::heightMin),
                Codec.intRange(1, 200).optionalFieldOf("height_max", DEFAULT.heightMax).forGetter(Walls::heightMax),
                Codec.intRange(1, 32).optionalFieldOf("height_step", DEFAULT.heightStep).forGetter(Walls::heightStep),
                Codec.floatRange(0, 1).optionalFieldOf("sandstone_share", DEFAULT.sandstoneShare).forGetter(Walls::sandstoneShare),
                Codec.intRange(1, 16).optionalFieldOf("band_thickness", DEFAULT.bandThickness).forGetter(Walls::bandThickness),
                Codec.floatRange(0, 1).optionalFieldOf("cobblestone_share", DEFAULT.cobblestoneShare).forGetter(Walls::cobblestoneShare),
                Codec.floatRange(0, 1).optionalFieldOf("thin_band_chance", DEFAULT.thinBandChance).forGetter(Walls::thinBandChance),
                Codec.floatRange(0, 32).optionalFieldOf("band_wave", DEFAULT.bandWave).forGetter(Walls::bandWave),
                Codec.floatRange(1, 400).optionalFieldOf("band_wave_scale", DEFAULT.bandWaveScale).forGetter(Walls::bandWaveScale),
                Codec.floatRange(0, 1).optionalFieldOf("conglomerate_share", DEFAULT.conglomerateShare).forGetter(Walls::conglomerateShare)
        ).apply(i, Walls::new));
    }

    /** Windows, spires and mounds. */
    public record Details(int windowSpacing, float windowChance, int windowWidth, int windowHeight,
                          int spireSpacing, float spireRadiusMin, float spireRadiusMax, int spireHeightMin, int spireHeightMax,
                          float moundChance) {
        public static final Details DEFAULT = new Details(18, 0.5F, 8, 7, 12, 4F, 5F, 18, 34, 0.5F);
        static final Codec<Details> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(4, 200).optionalFieldOf("window_spacing", DEFAULT.windowSpacing).forGetter(Details::windowSpacing),
                Codec.floatRange(0, 1).optionalFieldOf("window_chance", DEFAULT.windowChance).forGetter(Details::windowChance),
                Codec.intRange(2, 64).optionalFieldOf("window_width", DEFAULT.windowWidth).forGetter(Details::windowWidth),
                Codec.intRange(2, 64).optionalFieldOf("window_height", DEFAULT.windowHeight).forGetter(Details::windowHeight),
                Codec.intRange(3, 100).optionalFieldOf("spire_spacing", DEFAULT.spireSpacing).forGetter(Details::spireSpacing),
                Codec.floatRange(1, 32).optionalFieldOf("spire_radius_min", DEFAULT.spireRadiusMin).forGetter(Details::spireRadiusMin),
                Codec.floatRange(1, 32).optionalFieldOf("spire_radius_max", DEFAULT.spireRadiusMax).forGetter(Details::spireRadiusMax),
                Codec.intRange(1, 200).optionalFieldOf("spire_height_min", DEFAULT.spireHeightMin).forGetter(Details::spireHeightMin),
                Codec.intRange(1, 200).optionalFieldOf("spire_height_max", DEFAULT.spireHeightMax).forGetter(Details::spireHeightMax),
                Codec.floatRange(0, 1).optionalFieldOf("mound_chance", DEFAULT.moundChance).forGetter(Details::moundChance)
        ).apply(i, Details::new));
    }

    /**
     * Wind carving: bends the maze off perfect circles so it looks worn rather than drawn. ring_wobble pushes the
     * ring walls in and out (blocks) with lumps about ring_wobble_scale across; radial_bend pushes the walls
     * sideways (blocks) with lumps radial_bend_scale across; swirl twists the whole maze (degrees from the inner
     * to the outer edge) like wind spiralling out of the temple; wobble_growth scales both wobbles from the inner
     * edge (1) to the outer edge (this value), so the outside can be rougher.
     * <p>Mesa-style wear on the rock itself: top_noise lifts and lowers the tops (blocks) in lumps top_noise_scale
     * across; side_noise makes the walls thicker and thinner (blocks); the top edges fall away over shoulder_width
     * blocks by up to shoulder_drop, in height_step terraces; wall ends at openings round down over end_rounding.
     */
    public record Wind(float ringWobble, float ringWobbleScale, float radialBend, float radialBendScale, float swirl, float wobbleGrowth,
                       float topNoise, float topNoiseScale, float sideNoise, float shoulderWidth, float shoulderDrop, float endRounding) {
        public static final Wind DEFAULT = new Wind(6F, 70F, 8F, 50F, 15F, 1.5F, 3F, 16F, 2F, 3F, 6F, 8F);
        static final Codec<Wind> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 64).optionalFieldOf("ring_wobble", DEFAULT.ringWobble).forGetter(Wind::ringWobble),
                Codec.floatRange(4, 1000).optionalFieldOf("ring_wobble_scale", DEFAULT.ringWobbleScale).forGetter(Wind::ringWobbleScale),
                Codec.floatRange(0, 64).optionalFieldOf("radial_bend", DEFAULT.radialBend).forGetter(Wind::radialBend),
                Codec.floatRange(4, 1000).optionalFieldOf("radial_bend_scale", DEFAULT.radialBendScale).forGetter(Wind::radialBendScale),
                Codec.floatRange(-360, 360).optionalFieldOf("swirl", DEFAULT.swirl).forGetter(Wind::swirl),
                Codec.floatRange(0, 10).optionalFieldOf("wobble_growth", DEFAULT.wobbleGrowth).forGetter(Wind::wobbleGrowth),
                Codec.floatRange(0, 64).optionalFieldOf("top_noise", DEFAULT.topNoise).forGetter(Wind::topNoise),
                Codec.floatRange(2, 1000).optionalFieldOf("top_noise_scale", DEFAULT.topNoiseScale).forGetter(Wind::topNoiseScale),
                Codec.floatRange(0, 32).optionalFieldOf("side_noise", DEFAULT.sideNoise).forGetter(Wind::sideNoise),
                Codec.floatRange(0, 32).optionalFieldOf("shoulder_width", DEFAULT.shoulderWidth).forGetter(Wind::shoulderWidth),
                Codec.floatRange(0, 100).optionalFieldOf("shoulder_drop", DEFAULT.shoulderDrop).forGetter(Wind::shoulderDrop),
                Codec.floatRange(0, 64).optionalFieldOf("end_rounding", DEFAULT.endRounding).forGetter(Wind::endRounding)
        ).apply(i, Wind::new));
    }

    /**
     * Roaming sandstorms: count per field (0 = none); radius (sideways) and height (up and down, from its middle) of the cloud, inside which you are blinded; catch_radius,
     * how close to its middle (sideways) you get caught; speed in blocks per tick (0.28 is sprinting pace);
     * blackout_ticks from being caught to being thrown outside the field (20 ticks = 1 second); sway, how far the
     * cloud drifts from side to side of the corridor, so hiding against a wall works only sometimes;
     * leash: once no player is this close, the storm heads back toward the nearest one through the maze;
     * respawn_ticks: after a storm is bottled, how long its maze waits before replacing it (6000 = 5 minutes).
     * calm_radius: while a player is this close to the field's centre (the Cursed Pyramid is about 64 blocks to its
     * corners), the maze's storms fade away over fade_ticks and none come; they fade back in once everyone leaves.
     */
    public record Storms(int count, float radius, float height, float catchRadius, float speed, int blackoutTicks, float sway, float leash,
                         int respawnTicks, float calmRadius, int fadeTicks) {
        public static final Storms DEFAULT = new Storms(2, 96F, 21F, 6.5F, 0.31F, 20, 3F, 48F, 6000, 66F, 100);
        static final Codec<Storms> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 16).optionalFieldOf("count", DEFAULT.count).forGetter(Storms::count),
                Codec.floatRange(2, 160).optionalFieldOf("radius", DEFAULT.radius).forGetter(Storms::radius),
                Codec.floatRange(2, 100).optionalFieldOf("height", DEFAULT.height).forGetter(Storms::height),
                Codec.floatRange(0, 48).optionalFieldOf("catch_radius", DEFAULT.catchRadius).forGetter(Storms::catchRadius),
                Codec.floatRange(0, 2).optionalFieldOf("speed", DEFAULT.speed).forGetter(Storms::speed),
                Codec.intRange(0, 200).optionalFieldOf("blackout_ticks", DEFAULT.blackoutTicks).forGetter(Storms::blackoutTicks),
                Codec.floatRange(0, 16).optionalFieldOf("sway", DEFAULT.sway).forGetter(Storms::sway),
                Codec.floatRange(16, 1000).optionalFieldOf("leash", DEFAULT.leash).forGetter(Storms::leash),
                Codec.intRange(0, 1728000).optionalFieldOf("respawn_ticks", DEFAULT.respawnTicks).forGetter(Storms::respawnTicks),
                Codec.floatRange(0, 400).optionalFieldOf("calm_radius", DEFAULT.calmRadius).forGetter(Storms::calmRadius),
                Codec.intRange(1, 1200).optionalFieldOf("fade_ticks", DEFAULT.fadeTicks).forGetter(Storms::fadeTicks)
        ).apply(i, Storms::new));
    }

    /**
     * Koboletons on the maze floor come in groups of koboleton_group, and a new group only appears if that keeps
     * the count within koboleton_radius blocks (sideways) at or under koboleton_limit.
     */
    public record Mobs(int koboletonGroup, int koboletonLimit, int koboletonRadius) {
        public static final Mobs DEFAULT = new Mobs(3, 6, 96);
        static final Codec<Mobs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 16).optionalFieldOf("koboleton_group", DEFAULT.koboletonGroup).forGetter(Mobs::koboletonGroup),
                Codec.intRange(0, 100).optionalFieldOf("koboleton_limit", DEFAULT.koboletonLimit).forGetter(Mobs::koboletonLimit),
                Codec.intRange(1, 300).optionalFieldOf("koboleton_radius", DEFAULT.koboletonRadius).forGetter(Mobs::koboletonRadius)
        ).apply(i, Mobs::new));
    }

    /**
     * Sinkholes down to the caves, the same shape as Venus's (see SinkholeShape): chance per corridor cell in the
     * window rings; radius at the bottom; depth, the y they reach at least (they carry on down to the first open cave); slope, how much wider they are at the
     * floor than at the bottom; funnel_depth / funnel_width, the flare at the top (it eats into the wall feet);
     * tilt, how far the hole leans sideways from bottom to top; roughness, how much the sides bulge.
     */
    public record Sinkholes(float chance, float radius, int depth, float slope, int funnelDepth, int funnelWidth, float tilt, float roughness) {
        public static final Sinkholes DEFAULT = new Sinkholes(0.15F, 2.5F, 20, 1.5F, 10, 3, 6F, 1.5F);
        static final Codec<Sinkholes> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1).optionalFieldOf("chance", DEFAULT.chance).forGetter(Sinkholes::chance),
                Codec.floatRange(1, 16).optionalFieldOf("radius", DEFAULT.radius).forGetter(Sinkholes::radius),
                Codec.intRange(-64, 320).optionalFieldOf("depth", DEFAULT.depth).forGetter(Sinkholes::depth),
                Codec.floatRange(0, 16).optionalFieldOf("slope", DEFAULT.slope).forGetter(Sinkholes::slope),
                Codec.intRange(0, 64).optionalFieldOf("funnel_depth", DEFAULT.funnelDepth).forGetter(Sinkholes::funnelDepth),
                Codec.intRange(0, 16).optionalFieldOf("funnel_width", DEFAULT.funnelWidth).forGetter(Sinkholes::funnelWidth),
                Codec.floatRange(0, 32).optionalFieldOf("tilt", DEFAULT.tilt).forGetter(Sinkholes::tilt),
                Codec.floatRange(0, 8).optionalFieldOf("roughness", DEFAULT.roughness).forGetter(Sinkholes::roughness)
        ).apply(i, Sinkholes::new));
    }

    /**
     * The plaza around the pyramid. pad_half: half the side of the flat square left under the pyramid. Around it,
     * round Mars sand dunes: one per dune_spacing-block cell (dune_chance), dune_radius blocks across the base,
     * dune_height_min to dune_height_max tall, dome-shaped. Dunes stay whole: none touches the pad or the plaza edge.
     */
    public record Plaza(int padHalf, float duneHeightMin, float duneHeightMax, float duneRadius, int duneSpacing, float duneChance) {
        public static final Plaza DEFAULT = new Plaza(52, 2F, 3F, 7F, 16, 0.7F);
        static final Codec<Plaza> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 300).optionalFieldOf("pad_half", DEFAULT.padHalf).forGetter(Plaza::padHalf),
                Codec.floatRange(0, 16).optionalFieldOf("dune_height_min", DEFAULT.duneHeightMin).forGetter(Plaza::duneHeightMin),
                Codec.floatRange(0, 16).optionalFieldOf("dune_height_max", DEFAULT.duneHeightMax).forGetter(Plaza::duneHeightMax),
                Codec.floatRange(1, 64).optionalFieldOf("dune_radius", DEFAULT.duneRadius).forGetter(Plaza::duneRadius),
                Codec.intRange(4, 128).optionalFieldOf("dune_spacing", DEFAULT.duneSpacing).forGetter(Plaza::duneSpacing),
                Codec.floatRange(0, 1).optionalFieldOf("dune_chance", DEFAULT.duneChance).forGetter(Plaza::duneChance)
        ).apply(i, Plaza::new));
    }

    public static final HoodooSettings DEFAULT = new HoodooSettings(Layout.DEFAULT, MazeSettings.DEFAULT, Walls.DEFAULT, Details.DEFAULT, Wind.DEFAULT, Storms.DEFAULT, Mobs.DEFAULT, Sinkholes.DEFAULT, Plaza.DEFAULT);

    public static final Codec<HoodooSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Layout.CODEC.optionalFieldOf("layout", Layout.DEFAULT).forGetter(HoodooSettings::layout),
            MazeSettings.CODEC.optionalFieldOf("maze", MazeSettings.DEFAULT).forGetter(HoodooSettings::maze),
            Walls.CODEC.optionalFieldOf("walls", Walls.DEFAULT).forGetter(HoodooSettings::walls),
            Details.CODEC.optionalFieldOf("details", Details.DEFAULT).forGetter(HoodooSettings::details),
            Wind.CODEC.optionalFieldOf("wind", Wind.DEFAULT).forGetter(HoodooSettings::wind),
            Storms.CODEC.optionalFieldOf("storms", Storms.DEFAULT).forGetter(HoodooSettings::storms),
            Mobs.CODEC.optionalFieldOf("mobs", Mobs.DEFAULT).forGetter(HoodooSettings::mobs),
            Sinkholes.CODEC.optionalFieldOf("sinkholes", Sinkholes.DEFAULT).forGetter(HoodooSettings::sinkholes),
            Plaza.CODEC.optionalFieldOf("plaza", Plaza.DEFAULT).forGetter(HoodooSettings::plaza)
    ).apply(i, HoodooSettings::new));

    // Derived radii.
    public int mazeStart() {
        return layout.plazaRadius() + layout.slopeWidth();
    }

    public int mazeEnd() {
        return mazeStart() + maze.rings() * maze.pitch();
    }
}
