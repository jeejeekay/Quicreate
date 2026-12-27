package IGoByJake.quicreate.compat;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.boss.Bosses;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Create shows the stripping of logs with "any axe", which is an iron one: looked up from the Shear Edge there would be nothing. So the same page, by
 * hand or by deployer, once more with that. Only for looking at: the item does it by itself, because it is an axe.
 */
@JeiPlugin
public class ShearEdgeJeiPlugin implements IModPlugin {
    private static final ResourceLocation BY_HAND = new ResourceLocation("create", "item_application");

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Quicreate.MODID, "shear_edge");
    }

    @Override
    @SuppressWarnings("unchecked")
    public void registerRecipes(IRecipeRegistration registration) {
        registration.getJeiHelpers().getRecipeType(BY_HAND).filter(t -> t.getRecipeClass().isAssignableFrom(ManualApplicationRecipe.class))
                .ifPresent(t -> registration.addRecipes((RecipeType<ItemApplicationRecipe>) t, all()));
    }

    /** One for every log that has a stripped form. */
    public static List<ItemApplicationRecipe> all() {
        List<ItemApplicationRecipe> all = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS).forEach(h -> {
            Item log = h.value();
            BlockState bare = log instanceof BlockItem b ? net.minecraft.world.item.AxeItem.getAxeStrippingState(b.getBlock().defaultBlockState()) : null;
            if (bare == null || bare.getBlock().asItem() == net.minecraft.world.item.Items.AIR) return;
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(log);
            all.add(new ProcessingRecipeBuilder<>(ManualApplicationRecipe::new, new ResourceLocation(Quicreate.MODID, "shear_edge/" + id.getNamespace() + "_" + id.getPath()))
                    .require(log).require(Ingredient.of(new ItemStack(Bosses.SHEAR_EDGE.get()))).output(bare.getBlock()).toolNotConsumed().build());
        });
        return all;
    }
}
