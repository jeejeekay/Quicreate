package IGoByJake.quicreate.boss.item;

import IGoByJake.quicreate.boss.Bosses;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.level.Level;

/**
 * At a smithing table, Ad Astra Space Suit Sealing's capacity upgrade goes on an {@link OxsorptionPlateItem} as well: its template and a
 * tank, so much more for each, until it holds as much as that kind of tank allows. The numbers are in data/quicreate/recipes/oxsorption_plate
 * and are the ones that mod has for suits; without it there are no such recipes.
 */
public record PlateCapacityRecipe(ResourceLocation id, Ingredient template, Ingredient addition, int amount, int most) implements SmithingRecipe {
    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return template.test(stack);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return stack.getItem() instanceof OxsorptionPlateItem;
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return addition.test(stack);
    }

    @Override
    public boolean matches(Container in, Level level) {
        return template.test(in.getItem(0)) && addition.test(in.getItem(2)) && !larger(in.getItem(1)).isEmpty();
    }

    @Override
    public ItemStack assemble(Container in, RegistryAccess access) {
        return larger(in.getItem(1));
    }

    /** Nothing if this kind of tank can do no more for it. */
    public ItemStack larger(ItemStack plate) {
        if (!isBaseIngredient(plate)) return ItemStack.EMPTY;
        long now = OxsorptionPlateItem.holds(plate);
        return now >= most ? ItemStack.EMPTY : OxsorptionPlateItem.holding(plate, Math.min(most, now + amount));
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Bosses.PLATE_CAPACITY.get();
    }

    public static final class Serializer implements RecipeSerializer<PlateCapacityRecipe> {
        @Override
        public PlateCapacityRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new PlateCapacityRecipe(id, Ingredient.fromJson(json.get("template")), Ingredient.fromJson(json.get("addition")), GsonHelper.getAsInt(json, "amount"), GsonHelper.getAsInt(json, "max_capacity"));
        }

        @Override
        public PlateCapacityRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new PlateCapacityRecipe(id, Ingredient.fromNetwork(buf), Ingredient.fromNetwork(buf), buf.readVarInt(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, PlateCapacityRecipe r) {
            r.template.toNetwork(buf);
            r.addition.toNetwork(buf);
            buf.writeVarInt(r.amount);
            buf.writeVarInt(r.most);
        }
    }
}
