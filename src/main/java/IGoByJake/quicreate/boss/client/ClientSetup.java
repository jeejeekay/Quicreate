package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.LairBoss;
import IGoByJake.quicreate.boss.client.model.*;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    private static final Map<ModelLayerLocation, Supplier<LayerDefinition>> LAYERS = new LinkedHashMap<>();
    static final ModelLayerLocation THINGS = layer("things", ThingsGeometry::create);
    static final ModelLayerLocation FOSSIL = layer("captive_fossil", FossilGeometry::create), FACE_PIECE = layer("face_piece", FacePieceGeometry::create),
            RIB_SPIKE = layer("rib_spike", RibSpikeGeometry::create);
    static final ModelLayerLocation RAT_KING = layer("rat_king", RatKingGeometry::create), SCULK_RAT = layer("sculk_rat", SculkRatGeometry::create), SCULK_SPUR = layer("sculk_spur", SculkSpurGeometry::create);
    static final ModelLayerLocation DREDGE_HEAD = layer("dredge_head", DredgeHeadGeometry::create), DREDGE_SEGMENT = layer("dredge_segment", DredgeSegmentGeometry::create), DREDGE_TAIL = layer("dredge_tail", DredgeTailGeometry::create);

    /** Where the pieces of this one are. */
    static ModelLayerLocation of(Supplier<? extends EntityType<? extends LairBoss>> type) {
        return LAIRS.get(type).layer;
    }

    /** The ones that know where their own pieces go. */
    private static final Map<Supplier<? extends EntityType<? extends LairBoss>>, Lair> LAIRS = new LinkedHashMap<>();

    private record Lair(String name, ModelLayerLocation layer, float shadow) {
    }

    private static void lair(String name, Supplier<? extends EntityType<? extends LairBoss>> type, Supplier<LayerDefinition> make, double shadow) {
        LAIRS.put(type, new Lair(name, layer(name, make), (float) shadow));
    }

    static {
        lair("dire_mole", Bosses.DIRE_MOLE, DireMoleGeometry::create, 0.0);
        lair("toxolotl", Bosses.TOXOLOTL, ToxolotlGeometry::create, 1.4);
        lair("toxolotl", Bosses.YOUNG_TOXOLOTL, ToxolotlGeometry::create, 0.9);
        lair("ferrox_azur", Bosses.FERROX_AZUR, FerroxAzurGeometry::create, 1.0);
        lair("cratershear", Bosses.CRATERSHEAR, CratershearGeometry::create, 0.0);
        lair("crescent_ray", Bosses.CRESCENT_RAY, CrescentRayGeometry::create, 2.4);
        lair("driftback", Bosses.DRIFTBACK, DriftbackGeometry::create, 0.0);
        lair("wreckhermit", Bosses.WRECKHERMIT, WreckhermitGeometry::create, 2.0);
    }

    private ClientSetup() {
    }

    private static ModelLayerLocation layer(String name, Supplier<LayerDefinition> make) {
        ModelLayerLocation at = new ModelLayerLocation(Bosses.id(name), "main");
        LAYERS.put(at, make);
        return at;
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LAYERS.forEach(event::registerLayerDefinition);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        LAIRS.forEach((type, l) -> event.registerEntityRenderer(type.get(), c -> new LairRenderer<>(c, l.layer, l.name, l.shadow)));
        event.registerEntityRenderer(Bosses.MIRAGE.get(), MirageRenderer::new);
        event.registerEntityRenderer(Bosses.SHOT.get(), ThingRenderers::shot);
        event.registerEntityRenderer(Bosses.PROP.get(), ThingRenderers::prop);
        event.registerEntityRenderer(Bosses.CHAKRAM.get(), ChakramRenderer::new);
        event.registerEntityRenderer(Bosses.CRITTER.get(), ThingRenderers::critter);
        event.registerEntityRenderer(Bosses.FIELD.get(), ThingRenderers.Fields::new);
        event.registerEntityRenderer(Bosses.RAY.get(), ThingRenderers.Rays::new);
        event.registerEntityRenderer(Bosses.CAPTIVE_FOSSIL.get(), FossilRenderer::new);
        event.registerEntityRenderer(Bosses.FACE_PIECE.get(), FacePieceRenderer::new);
        event.registerEntityRenderer(Bosses.GROUND_SPIKE.get(), SpikeRenderer::new);
        event.registerEntityRenderer(Bosses.RAT_KING.get(), RatKingRenderer::new);
        event.registerEntityRenderer(Bosses.SCULK_RAT.get(), SculkRatRenderer::new);
        event.registerEntityRenderer(Bosses.DREDGE.get(), DredgeRenderer::new);
        event.registerEntityRenderer(Bosses.SLAG_GLOB.get(), c -> new ThrownItemRenderer<>(c, 1.6F, true));
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Bosses.HUE_STREAK.get(), StreakParticle.Hued::new);
        event.registerSpriteSet(Bosses.MOTE.get(), MoteParticle.Provider::new);
        event.registerSpriteSet(Bosses.DIZZY.get(), DizzyParticle.Provider::new);
        event.registerSpriteSet(Bosses.STREAK.get(), s -> new StreakParticle.Provider(s, 0));
        event.registerSpriteSet(Bosses.SOUL_STREAK.get(), s -> new StreakParticle.Provider(s, 2));
    }
}
