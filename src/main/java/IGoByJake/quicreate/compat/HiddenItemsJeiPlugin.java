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
 */
@JeiPlugin
public class HiddenItemsJeiPlugin implements IModPlugin {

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
        if (!hide.isEmpty()) runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hide);
    }
}
