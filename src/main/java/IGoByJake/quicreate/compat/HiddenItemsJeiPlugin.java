package IGoByJake.quicreate.compat;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.QuicreateTab;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps Quicreate's unfinished items out of JEI's item list: incomplete sequenced-assembly items and the
 * half-eaten omelette stages. Recipes that use them still show them.
 *
 * <p>Also hides other mods' items the pack has replaced. Those are taken out of their tags and recipes in data
 * (see the "remove" lists in data/forge, data/c and data/ad_astra tags), so nothing makes or accepts them.
 */
@JeiPlugin
public class HiddenItemsJeiPlugin implements IModPlugin {

    /** Ad Astra's iron plate: Create's iron sheet does its job everywhere in the pack. Its fluid pipes and water pump: they move fluids by themselves, and that is what Create's pipes and pumps are for. */
    private static final List<ResourceLocation> REPLACED = List.of(new ResourceLocation("ad_astra", "iron_plate"), new ResourceLocation("ad_astra", "desh_fluid_pipe"),
            new ResourceLocation("ad_astra", "ostrum_fluid_pipe"), new ResourceLocation("ad_astra", "fluid_pipe_duct"), new ResourceLocation("ad_astra", "water_pump"));

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Quicreate.MODID, "hidden_items");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<ItemStack> hide = new ArrayList<>();
        for (var entry : ForgeRegistries.ITEMS.getEntries()) {
            ResourceLocation id = entry.getKey().location();
            if (id.getNamespace().equals(Quicreate.MODID) && QuicreateTab.unfinished(id.getPath())) {
                hide.add(new ItemStack(entry.getValue()));
            }
        }
        for (ResourceLocation id : REPLACED) {
            if (ForgeRegistries.ITEMS.containsKey(id)) hide.add(new ItemStack(ForgeRegistries.ITEMS.getValue(id)));
        }
        if (!hide.isEmpty()) runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hide);
    }
}
