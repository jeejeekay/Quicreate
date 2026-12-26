package IGoByJake.quicreate.caves;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.util.function.Predicate;

/**
 * Worn trinkets (Curios slots) that change how Cursed Sandstorms treat you:
 * <ul>
 *   <li>{@code quicreate:sandstorm_sight} (the Vitality Ankh, the enchanted necklace) — you see each storm's
 *       burning core of blue flame, a warning of where not to go;</li>
 *   <li>{@code quicreate:sandstorm_ward} (the enchanted necklace) — a storm can't throw you out of the maze; you
 *       still get the sand and the dark;</li>
 *   <li>the Enchanted Necklace of the Desert — also lets you bottle storms.</li>
 * </ul>
 * Only worn items count, not ones carried in the inventory.
 */
public final class SandstormTrinkets {

    public static final TagKey<Item> WARD = TagKey.create(Registries.ITEM, new ResourceLocation("quicreate", "sandstorm_ward"));
    public static final TagKey<Item> SIGHT = TagKey.create(Registries.ITEM, new ResourceLocation("quicreate", "sandstorm_sight"));

    private SandstormTrinkets() {
    }

    public static boolean warded(LivingEntity entity) {
        return wears(entity, s -> s.is(WARD));
    }

    /** Wearing something in quicreate:sandstorm_sight (the Vitality Ankh, the enchanted necklace) shows each storm's burning core. */
    public static boolean seesCore(LivingEntity entity) {
        return wears(entity, s -> s.is(SIGHT));
    }

    public static boolean wearsNecklace(LivingEntity entity) {
        return wears(entity, s -> s.is(CaveContent.ENCHANTED_NECKLACE.get()));
    }

    /** Is something like that in one of its Curios slots? */
    public static boolean wears(LivingEntity entity, Predicate<ItemStack> test) {
        return entity != null && ModList.get().isLoaded("curios") && CuriosHook.wears(entity, test);
    }

    /** Kept in its own class so Curios is only touched when it is installed. */
    private static final class CuriosHook {
        static boolean wears(LivingEntity entity, Predicate<ItemStack> test) {
            return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(entity)
                    .map(h -> h.findFirstCurio(test).isPresent()).orElse(false);
        }
    }
}
