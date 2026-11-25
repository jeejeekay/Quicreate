package IGoByJake.quicreate.caves;

import earth.terrarium.adastra.api.events.AdAstraEvents;

/**
 * Ad Astra makes gravity lighter on planets by pushing every living mob up a little each tick, without checking
 * whether the mob has gravity at all. Hovering mobs that switch their gravity off (Mowzie's Bluffs, for one) then
 * drift up forever. Mobs with no gravity are left out of that push, so they hover where their own AI puts them.
 * Only loaded when Ad Astra is installed.
 */
public final class PlanetGravity {

    private PlanetGravity() {
    }

    public static void register() {
        AdAstraEvents.GravityTickEvent.register((level, entity, travel, pos) -> !entity.isNoGravity());
    }
}
