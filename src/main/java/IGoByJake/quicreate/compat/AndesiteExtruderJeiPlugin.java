package IGoByJake.quicreate.compat;

import IGoByJake.quicreate.Quicreate;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.locating.IModFile;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * JEI page "Andesite Extruder": one page per catalyst loot table, showing the block that goes under the extruder and
 * what each extrusion can give, with its chance. Read from {@code data/quicreate/loot_tables/andesite_extruder/} inside
 * the Quicreate jar (like the kelpy ball page), so it needs no server data. {@code default} is shown as "any other
 * block". Nothing registers when the Andesite Extruder isn't (Create: Mechanical Extruder missing).
 */
@JeiPlugin
public class AndesiteExtruderJeiPlugin implements IModPlugin {

    public static final RecipeType<Page> TYPE = RecipeType.create(Quicreate.MODID, "andesite_extruder", Page.class);
    private static final ResourceLocation EXTRUDER = new ResourceLocation(Quicreate.MODID, "andesite_extruder");
    private static final String FOLDER = "andesite_extruder";

    public record Drop(List<ItemStack> stacks, float chance, int min, int max) {
    }

    /** {@code catalyst} is empty for the default table. */
    public record Page(ItemStack catalyst, int minRolls, int maxRolls, List<Drop> drops) {
    }

    private static ItemStack extruder() {
        Item item = BuiltInRegistries.ITEM.get(EXTRUDER);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Quicreate.MODID, "andesite_extruder_jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (extruder().isEmpty()) return;
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (extruder().isEmpty()) return;
        List<Page> pages = new ArrayList<>();
        Page fallback = null;
        IModFile file = ModList.get().getModFileById(Quicreate.MODID).getFile();
        Path root = file.findResource("data", Quicreate.MODID, "loot_tables", FOLDER);
        if (!Files.isDirectory(root)) {
            Quicreate.LOGGER.warn("JEI: no Andesite Extruder loot tables at {}", root);
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.filter(x -> x.toString().endsWith(".json")).sorted().toList()) {
                String rel = root.relativize(p).toString().replace('\\', '/');
                rel = rel.substring(0, rel.length() - ".json".length());
                ItemStack catalyst = ItemStack.EMPTY;
                if (!rel.equals("default")) {
                    int slash = rel.indexOf('/');
                    if (slash < 0) continue;
                    ResourceLocation blockId = ResourceLocation.tryParse(rel.substring(0, slash) + ":" + rel.substring(slash + 1));
                    if (blockId == null || !BuiltInRegistries.BLOCK.containsKey(blockId)) continue; // mod not loaded
                    Block block = BuiltInRegistries.BLOCK.get(blockId);
                    catalyst = new ItemStack(block.asItem());
                    if (catalyst.isEmpty()) continue;
                }
                Page page = read(p, catalyst);
                if (page == null) continue;
                if (catalyst.isEmpty()) fallback = page;
                else pages.add(page);
            }
        } catch (Exception ex) {
            Quicreate.LOGGER.error("JEI: couldn't read Andesite Extruder loot tables", ex);
        }
        if (fallback != null) pages.add(0, fallback);
        registration.addRecipes(TYPE, pages);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        ItemStack extruder = extruder();
        if (!extruder.isEmpty()) registration.addRecipeCatalyst(extruder, TYPE);
    }

    // ------------------------------------------------------------------ loot table reading

    private static Page read(Path path, ItemStack catalyst) {
        try (Reader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            JsonArray pools = root.getAsJsonArray("pools");
            if (pools == null || pools.isEmpty()) return null;
            JsonObject pool = pools.get(0).getAsJsonObject();
            int[] rolls = range(pool.get("rolls"));
            JsonArray entries = pool.getAsJsonArray("entries");
            int total = 0;
            for (JsonElement e : entries) total += weight(e.getAsJsonObject());
            List<Drop> drops = new ArrayList<>();
            for (JsonElement e : entries) {
                JsonObject entry = e.getAsJsonObject();
                List<ItemStack> stacks = stacks(entry);
                if (stacks.isEmpty()) continue;
                int[] count = {1, 1};
                if (entry.has("functions")) {
                    for (JsonElement f : entry.getAsJsonArray("functions")) {
                        JsonObject fn = f.getAsJsonObject();
                        if ("minecraft:set_count".equals(fn.get("function").getAsString())) count = range(fn.get("count"));
                    }
                }
                drops.add(new Drop(stacks, total == 0 ? 0 : (float) weight(entry) / total, count[0], count[1]));
            }
            drops.sort((a, b) -> Float.compare(b.chance(), a.chance()));
            return new Page(catalyst, rolls[0], rolls[1], drops);
        } catch (Exception ex) {
            Quicreate.LOGGER.error("JEI: couldn't read {}", path, ex);
            return null;
        }
    }

    private static int weight(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsInt() : 1;
    }

    private static int[] range(JsonElement value) {
        if (value == null) return new int[]{1, 1};
        if (value.isJsonPrimitive()) {
            int v = (int) value.getAsFloat();
            return new int[]{v, v};
        }
        JsonObject o = value.getAsJsonObject();
        return new int[]{(int) o.get("min").getAsFloat(), (int) o.get("max").getAsFloat()};
    }

    private static List<ItemStack> stacks(JsonObject entry) {
        List<ItemStack> stacks = new ArrayList<>();
        if (!entry.has("name")) return stacks;
        String type = entry.get("type").getAsString();
        String name = entry.get("name").getAsString();
        if ("minecraft:tag".equals(type)) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation(name));
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) stacks.add(new ItemStack(holder.value()));
            return stacks;
        }
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) stacks.add(new ItemStack(BuiltInRegistries.ITEM.get(id)));
        return stacks;
    }

    // ------------------------------------------------------------------ category

    private static final int COLUMNS = 7;
    private static final int LEFT = 44;

    public static class Category implements IRecipeCategory<Page> {
        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        public Category(IGuiHelper gui) {
            this.background = gui.createBlankDrawable(getWidth(), getHeight());
            this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, extruder());
            this.slot = gui.getSlotDrawable();
            this.arrow = gui.getRecipeArrow();
        }

        @Override
        public RecipeType<Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.quicreate.andesite_extruder");
        }

        public int getWidth() {
            return LEFT + COLUMNS * 18;
        }

        public int getHeight() {
            return 12 + 2 * 18 + 10;
        }

        @SuppressWarnings("removal")
        public IDrawable getBackground() {
            return this.background;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
            // the extruder on top, the catalyst block under it (left column)
            builder.addSlot(RecipeIngredientRole.CATALYST, 1, 13).setBackground(this.slot, -1, -1).addItemStack(extruder());
            if (!page.catalyst().isEmpty()) {
                builder.addSlot(RecipeIngredientRole.CATALYST, 1, 31).setBackground(this.slot, -1, -1)
                        .addItemStack(page.catalyst())
                        .addTooltipCallback((view, tooltip) -> tooltip.add(
                                Component.translatable("jei.quicreate.andesite_extruder.below").withStyle(ChatFormatting.GOLD)));
            }
            int index = 0;
            for (Drop drop : page.drops()) {
                if (index >= COLUMNS * 2) break;
                int x = LEFT + (index % COLUMNS) * 18 + 1;
                int y = 12 + (index / COLUMNS) * 18 + 1;
                builder.addSlot(RecipeIngredientRole.OUTPUT, x, y).setBackground(this.slot, -1, -1)
                        .addItemStacks(drop.stacks())
                        .addTooltipCallback((view, tooltip) -> {
                            tooltip.add(Component.translatable("jei.quicreate.andesite_extruder.chance",
                                    String.format("%.1f", drop.chance() * 100)).withStyle(ChatFormatting.GOLD));
                            if (drop.max() > 1) {
                                tooltip.add(Component.translatable("jei.quicreate.kelpy_ball.count",
                                        drop.min() == drop.max() ? String.valueOf(drop.min()) : drop.min() + "-" + drop.max()).withStyle(ChatFormatting.GRAY));
                            }
                        });
                index++;
            }
        }

        @Override
        public void draw(Page page, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            Component head = page.catalyst().isEmpty()
                    ? Component.translatable("jei.quicreate.andesite_extruder.default")
                    : Component.translatable("jei.quicreate.andesite_extruder.on", page.catalyst().getHoverName());
            graphics.drawString(font, head, 0, 1, 0xFF404040, false);
            this.arrow.draw(graphics, 20, 22);
            graphics.drawString(font, Component.translatable("jei.quicreate.andesite_extruder.fluids"), 0, 50, 0xFF707070, false);
        }
    }
}
