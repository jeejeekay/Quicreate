package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Every number of a Venus volcano, set in data/quicreate/worldgen/configured_feature/volcano_field.json. Any setting
 * left out uses the default shown here. Changes apply to chunks generated after the world is reloaded. Heights are
 * in blocks above the volcano's base (the ground around it), distances in blocks from its centre.
 */
public record VolcanoSettings(Layout layout, Surface surface, Tunnels tunnels, Halls halls, Openings openings, Factory factory, Mobs mobs)
        implements FeatureConfiguration {

    /**
     * The cone. radius: where its foot meets the land; rim_radius: the crater's edge at the top; lake_radius: the
     * lava lake's shore; height: the rim above the base; lava_rise: the lake surface above the base; lake_depth: lava
     * at the middle of the lake (the bed is a bowl, shallow at the shore; it goes deeper if the factory needs it);
     * blend: blocks over which the foot eases into the land; profile: how the outer slope curves (1 = straight,
     * higher = steep near the top, long gentle foot). The whole volcano, lake and tunnels included, is bent out of
     * round, seeded per volcano: oval (how stretched), lobes (lumps round the outline) and wander (blocks the shape
     * is pushed about locally).
     */
    public record Layout(int radius, int rimRadius, int lakeRadius, int height, int lavaRise, int lakeDepth, int blend, float profile,
                         float oval, float lobes, float wander) {
        public static final Layout DEFAULT = new Layout(130, 82, 58, 62, 18, 46, 24, 1.6F, 0.14F, 0.1F, 6F);
        static final Codec<Layout> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(64, 400).optionalFieldOf("radius", DEFAULT.radius).forGetter(Layout::radius),
                Codec.intRange(16, 380).optionalFieldOf("rim_radius", DEFAULT.rimRadius).forGetter(Layout::rimRadius),
                Codec.intRange(8, 370).optionalFieldOf("lake_radius", DEFAULT.lakeRadius).forGetter(Layout::lakeRadius),
                Codec.intRange(16, 200).optionalFieldOf("height", DEFAULT.height).forGetter(Layout::height),
                Codec.intRange(0, 150).optionalFieldOf("lava_rise", DEFAULT.lavaRise).forGetter(Layout::lavaRise),
                Codec.intRange(1, 40).optionalFieldOf("lake_depth", DEFAULT.lakeDepth).forGetter(Layout::lakeDepth),
                Codec.intRange(1, 100).optionalFieldOf("blend", DEFAULT.blend).forGetter(Layout::blend),
                Codec.floatRange(0.5F, 4F).optionalFieldOf("profile", DEFAULT.profile).forGetter(Layout::profile),
                Codec.floatRange(0, 0.5F).optionalFieldOf("oval", DEFAULT.oval).forGetter(Layout::oval),
                Codec.floatRange(0, 0.5F).optionalFieldOf("lobes", DEFAULT.lobes).forGetter(Layout::lobes),
                Codec.floatRange(0, 40).optionalFieldOf("wander", DEFAULT.wander).forGetter(Layout::wander)
        ).apply(i, Layout::new));
    }

    /**
     * The rock. ridges / ridge_height: lava-channel ridges running down the outer slope; noise / noise_scale: general
     * lumpiness; rim_noise: how jagged the rim is; spire_share / spire_scale: streaks of infernal spire block through
     * the Venus stone; lining: thickness of infernal spire block along the crater's inner face; magma_scale /
     * magma_width: thin streaky veins of magma block through the rock (they light the tunnels; never on a floor);
     * calorite: share of the rock that is Venus calorite ore, in small clumps.
     */
    public record Surface(int ridges, float ridgeHeight, float noise, float noiseScale, float rimNoise, float spireShare, float spireScale, float lining,
                          float magmaScale, float magmaWidth, float calorite) {
        public static final Surface DEFAULT = new Surface(7, 4F, 2.5F, 18F, 5F, 0.2F, 10F, 3F, 16F, 0.045F, 0.012F);
        static final Codec<Surface> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 64).optionalFieldOf("ridges", DEFAULT.ridges).forGetter(Surface::ridges),
                Codec.floatRange(0, 32).optionalFieldOf("ridge_height", DEFAULT.ridgeHeight).forGetter(Surface::ridgeHeight),
                Codec.floatRange(0, 32).optionalFieldOf("noise", DEFAULT.noise).forGetter(Surface::noise),
                Codec.floatRange(2, 400).optionalFieldOf("noise_scale", DEFAULT.noiseScale).forGetter(Surface::noiseScale),
                Codec.floatRange(0, 40).optionalFieldOf("rim_noise", DEFAULT.rimNoise).forGetter(Surface::rimNoise),
                Codec.floatRange(0, 1).optionalFieldOf("spire_share", DEFAULT.spireShare).forGetter(Surface::spireShare),
                Codec.floatRange(2, 200).optionalFieldOf("spire_scale", DEFAULT.spireScale).forGetter(Surface::spireScale),
                Codec.floatRange(0, 32).optionalFieldOf("lining", DEFAULT.lining).forGetter(Surface::lining),
                Codec.floatRange(2, 200).optionalFieldOf("magma_scale", DEFAULT.magmaScale).forGetter(Surface::magmaScale),
                Codec.floatRange(0, 0.5F).optionalFieldOf("magma_width", DEFAULT.magmaWidth).forGetter(Surface::magmaWidth),
                Codec.floatRange(0, 0.5F).optionalFieldOf("calorite", DEFAULT.calorite).forGetter(Surface::calorite)
        ).apply(i, Surface::new));
    }

    /**
     * The hallways: routes on every level that funnel into the factory's one way in. first_level: height of the lowest level above the base; level_step:
     * height between levels; crater_ring_above_lava: the crater ring, a level just behind the crater wall whose
     * openings look out over the lava, each onto a tiny ledge; upper_levels: levels above the crater ring;
     * underground / underground_step: levels below the base (only under the mountain ring, never under the lake);
     * width / height: of a hallway; lane_pitch: each level is a set of rings (lanes) this far apart, as many as fit
     * between the crater and the outer slope; cell_length: the lanes are cut into cells about this long, and halls
     * join neighbouring cells along a lane and across to the next lane; stairs_per_level: stairs from each level up to
     * the next; stair_slope: rise per block along a stair; min_wall: rock a level needs between
     * the crater and the outer slope, or it is left out; tube_depth: how many levels below the ground floor (where
     * the ways in are) the entrance tube opens, so reaching the factory means going down through the maze (clamped to
     * the lowest level). Halls must fit a Prowler (2.5 wide, 2.75 tall; the pathfinder wants 3 by 3 clear), so keep
     * width at 6 or more.
     */
    public record Tunnels(int firstLevel, int levelStep, int craterRingAboveLava, int upperLevels, int underground, int undergroundStep,
                          float width, int height, int lanePitch, float cellLength, int stairsPerLevel, float stairSlope, int minWall,
                          int tubeDepth) {
        public static final Tunnels DEFAULT = new Tunnels(3, 8, 4, 2, 2, 8, 6F, 5, 10, 12F, 2, 0.6F, 12, 2);
        static final Codec<Tunnels> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 100).optionalFieldOf("first_level", DEFAULT.firstLevel).forGetter(Tunnels::firstLevel),
                Codec.intRange(6, 40).optionalFieldOf("level_step", DEFAULT.levelStep).forGetter(Tunnels::levelStep),
                Codec.intRange(1, 40).optionalFieldOf("crater_ring_above_lava", DEFAULT.craterRingAboveLava).forGetter(Tunnels::craterRingAboveLava),
                Codec.intRange(0, 12).optionalFieldOf("upper_levels", DEFAULT.upperLevels).forGetter(Tunnels::upperLevels),
                Codec.intRange(0, 6).optionalFieldOf("underground", DEFAULT.underground).forGetter(Tunnels::underground),
                Codec.intRange(6, 40).optionalFieldOf("underground_step", DEFAULT.undergroundStep).forGetter(Tunnels::undergroundStep),
                Codec.floatRange(2, 16).optionalFieldOf("width", DEFAULT.width).forGetter(Tunnels::width),
                Codec.intRange(3, 16).optionalFieldOf("height", DEFAULT.height).forGetter(Tunnels::height),
                Codec.intRange(5, 32).optionalFieldOf("lane_pitch", DEFAULT.lanePitch).forGetter(Tunnels::lanePitch),
                Codec.floatRange(6, 64).optionalFieldOf("cell_length", DEFAULT.cellLength).forGetter(Tunnels::cellLength),
                Codec.intRange(1, 16).optionalFieldOf("stairs_per_level", DEFAULT.stairsPerLevel).forGetter(Tunnels::stairsPerLevel),
                Codec.floatRange(0.2F, 1F).optionalFieldOf("stair_slope", DEFAULT.stairSlope).forGetter(Tunnels::stairSlope),
                Codec.intRange(6, 100).optionalFieldOf("min_wall", DEFAULT.minWall).forGetter(Tunnels::minWall),
                Codec.intRange(0, 6).optionalFieldOf("tube_depth", DEFAULT.tubeDepth).forGetter(Tunnels::tubeDepth)
        ).apply(i, Tunnels::new));
    }

    /**
     * How the halls are dug on each level. Every way in, stair, crater opening and chamber gets the cheapest route to
     * the level's root (the tube's mouth on the lowest level, the stair toward it on the others), so they funnel in.
     * alternates: share of those that also get a second route, laid to avoid the halls already dug, so there is a
     * parallel way to take round a Prowler; dead_ends: dead-end spurs per dug cell (somewhere to get cornered),
     * each up to dead_end_length cells long; loops: chance that two neighbouring dug cells not already joined get a
     * short cut between them.
     */
    public record Halls(float alternates, float deadEnds, int deadEndLength, float loops) {
        public static final Halls DEFAULT = new Halls(0.6F, 0.07F, 3, 0.05F);
        static final Codec<Halls> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0, 1).optionalFieldOf("alternates", DEFAULT.alternates).forGetter(Halls::alternates),
                Codec.floatRange(0, 1).optionalFieldOf("dead_ends", DEFAULT.deadEnds).forGetter(Halls::deadEnds),
                Codec.intRange(1, 12).optionalFieldOf("dead_end_length", DEFAULT.deadEndLength).forGetter(Halls::deadEndLength),
                Codec.floatRange(0, 1).optionalFieldOf("loops", DEFAULT.loops).forGetter(Halls::loops)
        ).apply(i, Halls::new));
    }

    /**
     * Openings off the maze. entrances: ways in round the foot, all at ground level, each leading into the outer lane
     * of the lowest level; crater_openings: openings from the crater ring into the crater; windows: openings into the
     * crater per upper level; ledge_width / ledge_depth: the tiny ledge at the end of every crater opening; chambers /
     * chamber_radius: wider halls per level.
     */
    public record Openings(int entrances, int craterOpenings, int windows, float ledgeWidth, float ledgeDepth, int chambers,
                           float chamberRadius) {
        public static final Openings DEFAULT = new Openings(12, 5, 2, 3F, 2F, 2, 5F);
        static final Codec<Openings> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 32).optionalFieldOf("entrances", DEFAULT.entrances).forGetter(Openings::entrances),
                Codec.intRange(0, 32).optionalFieldOf("crater_openings", DEFAULT.craterOpenings).forGetter(Openings::craterOpenings),
                Codec.intRange(0, 32).optionalFieldOf("windows", DEFAULT.windows).forGetter(Openings::windows),
                Codec.floatRange(1, 12).optionalFieldOf("ledge_width", DEFAULT.ledgeWidth).forGetter(Openings::ledgeWidth),
                Codec.floatRange(0, 12).optionalFieldOf("ledge_depth", DEFAULT.ledgeDepth).forGetter(Openings::ledgeDepth),
                Codec.intRange(0, 16).optionalFieldOf("chambers", DEFAULT.chambers).forGetter(Openings::chambers),
                Codec.floatRange(2, 20).optionalFieldOf("chamber_radius", DEFAULT.chamberRadius).forGetter(Openings::chamberRadius)
        ).apply(i, Openings::new));
    }

    /**
     * The Ancient Factory, sunk in the lava lake at the volcano's middle. submerge: lava over its roof; footing:
     * the lake bed is at least this far under its floor, and dungeon block footings run down to it; keep_clear:
     * tunnels stay this far from it; tube_width / tube_height: inside of the entrance tube from the maze down
     * through the lava to its door (deepslate, with tinted glass windows in the lava); window_every: a window ring
     * every this many blocks along the tube.
     */
    public record Factory(int submerge, int footing, int keepClear, int tubeWidth, int tubeHeight, int windowEvery) {
        public static final Factory DEFAULT = new Factory(6, 4, 6, 5, 5, 3);
        static final Codec<Factory> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 64).optionalFieldOf("submerge", DEFAULT.submerge).forGetter(Factory::submerge),
                Codec.intRange(1, 64).optionalFieldOf("footing", DEFAULT.footing).forGetter(Factory::footing),
                Codec.intRange(0, 32).optionalFieldOf("keep_clear", DEFAULT.keepClear).forGetter(Factory::keepClear),
                Codec.intRange(3, 15).optionalFieldOf("tube_width", DEFAULT.tubeWidth).forGetter(Factory::tubeWidth),
                Codec.intRange(3, 15).optionalFieldOf("tube_height", DEFAULT.tubeHeight).forGetter(Factory::tubeHeight),
                Codec.intRange(1, 16).optionalFieldOf("window_every", DEFAULT.windowEvery).forGetter(Factory::windowEvery)
        ).apply(i, Factory::new));
    }

    /**
     * The hall guards: one Prowler (cataclysm:the_prowler) per level, spawned by Quicreate in the level's chambers
     * (or any of its halls) while a player is on the volcano, and kept (never despawned). A guard patrols its own
     * level, junction to junction, leaning toward the nearest player within hunt blocks; once a player on its level is
     * more than leash blocks off it heads toward them along the halls (like the Mars sandstorms), so it never falls
     * behind or idles. Chased off its level, it walks back. A killed guard returns after respawn_ticks. No bots spawn
     * naturally on a volcano; the factory has its own spawn list. watchers: how many Watchers (cataclysm:the_watcher)
     * stand about on the infernal spire block round the inside of the crater, above the lava; 0 for none. A killed one
     * is made up for a minute later.
     */
    public record Mobs(int hunt, int leash, int respawnTicks, int watchers) {
        public static final Mobs DEFAULT = new Mobs(128, 24, 6000, 10);
        static final Codec<Mobs> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(16, 512).optionalFieldOf("hunt", DEFAULT.hunt).forGetter(Mobs::hunt),
                Codec.intRange(4, 128).optionalFieldOf("leash", DEFAULT.leash).forGetter(Mobs::leash),
                Codec.intRange(0, 72000).optionalFieldOf("respawn_ticks", DEFAULT.respawnTicks).forGetter(Mobs::respawnTicks),
                Codec.intRange(0, 64).optionalFieldOf("watchers", DEFAULT.watchers).forGetter(Mobs::watchers)
        ).apply(i, Mobs::new));
    }

    public static final VolcanoSettings DEFAULT = new VolcanoSettings(Layout.DEFAULT, Surface.DEFAULT, Tunnels.DEFAULT, Halls.DEFAULT, Openings.DEFAULT,
            Factory.DEFAULT, Mobs.DEFAULT);

    public static final Codec<VolcanoSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Layout.CODEC.optionalFieldOf("layout", Layout.DEFAULT).forGetter(VolcanoSettings::layout),
            Surface.CODEC.optionalFieldOf("surface", Surface.DEFAULT).forGetter(VolcanoSettings::surface),
            Tunnels.CODEC.optionalFieldOf("tunnels", Tunnels.DEFAULT).forGetter(VolcanoSettings::tunnels),
            Halls.CODEC.optionalFieldOf("halls", Halls.DEFAULT).forGetter(VolcanoSettings::halls),
            Openings.CODEC.optionalFieldOf("openings", Openings.DEFAULT).forGetter(VolcanoSettings::openings),
            Factory.CODEC.optionalFieldOf("factory", Factory.DEFAULT).forGetter(VolcanoSettings::factory),
            Mobs.CODEC.optionalFieldOf("mobs", Mobs.DEFAULT).forGetter(VolcanoSettings::mobs)
    ).apply(i, VolcanoSettings::new));
}
