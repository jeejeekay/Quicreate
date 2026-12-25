package IGoByJake.quicreate.fabricator;

import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What the Circuit Fabricator needs to make one item from a Create sequenced assembly recipe: worked out from the
 * recipe itself, on both sides (clients have the recipes too).
 * <ul>
 *   <li><b>Needs</b>: the recipe's starting item (1), then each step's extra items. A deployer step's held item is
 *   used up once per loop, unless the step keeps it ({@code keepHeldItem}): then it is a <b>tool</b>, needed once and
 *   never used up. Cutting, pressing and energising steps need nothing but time. The same item asked for by several
 *   steps is one need with the counts added.</li>
 *   <li>Recipes with a fluid step (spout filling) can't be made here, nor ones needing more than
 *   {@link #MAX_NEEDS} different materials.</li>
 *   <li><b>Steps</b>: every step of the sequence, times its loops. Each takes {@link CircuitFabricatorBlockEntity#STEP_TICKS}.</li>
 * </ul>
 */
public record FabricatorPlan(SequencedAssemblyRecipe recipe, List<Need> needs, int totalSteps) {

    /** One material slot: what goes in it, how many one run uses (tools: how many must be there). */
    public record Need(Ingredient ingredient, int count, boolean tool) {
        public ItemStack[] items() {
            return ingredient.getItems();
        }
    }

    /** Material slots on the machine. */
    public static final int MAX_NEEDS = 6;

    /** Lookups per recipe manager (client and server each have one in singleplayer). */
    private record Cache(Map<Item, FabricatorPlan> byResult, Map<ResourceLocation, FabricatorPlan> byId) {
    }

    private static final Map<RecipeManager, Cache> CACHES = new java.util.WeakHashMap<>();

    public ResourceLocation id() {
        return recipe.getId();
    }

    /** The item this recipe is meant to make: its most likely result. */
    public ItemStack result() {
        return mainResult(recipe);
    }

    /** One finished item, rolled like Create does: each result weighted by its chance (scrap included). */
    public ItemStack roll(RandomSource random) {
        float total = 0;
        for (ProcessingOutput o : recipe.resultPool) total += o.getChance();
        float r = random.nextFloat() * total;
        for (ProcessingOutput o : recipe.resultPool) {
            r -= o.getChance();
            if (r < 0) return o.getStack().copy();
        }
        return result().copy();
    }

    /** The item shown on the shelf while it is being made (the recipe's in-between item, else its starting item). */
    public ItemStack workpiece() {
        ItemStack t = recipe.getTransitionalItem();
        if (!t.isEmpty()) return t.copy();
        ItemStack[] base = recipe.getIngredient().getItems();
        return base.length > 0 ? base[0].copyWithCount(1) : ItemStack.EMPTY;
    }

    /** The recipe that makes this finished circuit, or null if there is none the machine can do. */
    @Nullable
    public static FabricatorPlan forResult(Level level, ItemStack finished) {
        if (finished.isEmpty() || !finished.is(FabricatorContent.CIRCUITS)) return null;
        return cache(level).byResult().get(finished.getItem());
    }

    @Nullable
    public static FabricatorPlan byId(Level level, ResourceLocation id) {
        return cache(level).byId().get(id);
    }

    private static synchronized Cache cache(Level level) {
        return CACHES.computeIfAbsent(level.getRecipeManager(), FabricatorPlan::build);
    }

    private static Cache build(RecipeManager rm) {
        Map<Item, FabricatorPlan> byResult = new HashMap<>();
        Map<ResourceLocation, FabricatorPlan> byId = new HashMap<>();
        List<SequencedAssemblyRecipe> all = new ArrayList<>();
        for (Recipe<?> r : rm.getRecipes()) if (r instanceof SequencedAssemblyRecipe s) all.add(s);
        all.sort(Comparator.comparing(r -> r.getId().toString()));
        for (SequencedAssemblyRecipe r : all) {
            FabricatorPlan p = of(r);
            if (p == null) continue;
            byId.put(r.getId(), p);
            byResult.putIfAbsent(p.result().getItem(), p);
        }
        return new Cache(byResult, byId);
    }

    /** Recipes reloaded (/reload, or a server's recipes arriving): work them out again next time. */
    public static synchronized void invalidate() {
        CACHES.clear();
    }

    @Nullable
    static FabricatorPlan of(SequencedAssemblyRecipe r) {
        int loops = Math.max(1, r.getLoops());
        Map<String, int[]> counts = new LinkedHashMap<>();
        Map<String, Ingredient> ings = new LinkedHashMap<>();
        Map<String, Boolean> tools = new LinkedHashMap<>();
        add(counts, ings, tools, r.getIngredient(), 1, false);
        for (SequencedRecipe<?> s : r.getSequence()) {
            ProcessingRecipe<?> p = s.getRecipe();
            if (!p.getFluidIngredients().isEmpty()) return null;
            if (p instanceof ItemApplicationRecipe a) {
                boolean keep = a.shouldKeepHeldItem();
                add(counts, ings, tools, a.getRequiredHeldItem(), keep ? 1 : loops, keep);
            } else {
                var list = p.getIngredients();
                for (int i = 1; i < list.size(); i++) add(counts, ings, tools, list.get(i), loops, false);
            }
        }
        if (ings.size() > MAX_NEEDS) return null;
        List<Need> needs = new ArrayList<>();
        for (String k : ings.keySet()) needs.add(new Need(ings.get(k), counts.get(k)[0], tools.get(k)));
        int steps = r.getSequence().size() * loops;
        if (steps <= 0 || mainResult(r).isEmpty()) return null;
        return new FabricatorPlan(r, List.copyOf(needs), steps);
    }

    private static void add(Map<String, int[]> counts, Map<String, Ingredient> ings, Map<String, Boolean> tools,
                            Ingredient ing, int n, boolean tool) {
        if (ing == null || ing.isEmpty()) return;
        String key = ing.toJson().toString() + (tool ? "|tool" : "");
        ings.putIfAbsent(key, ing);
        tools.putIfAbsent(key, tool);
        int[] c = counts.computeIfAbsent(key, k -> new int[1]);
        c[0] = tool ? Math.max(c[0], n) : c[0] + n;
    }

    private static ItemStack mainResult(SequencedAssemblyRecipe r) {
        ProcessingOutput best = null;
        for (ProcessingOutput o : r.resultPool) if (best == null || o.getChance() > best.getChance()) best = o;
        return best == null ? ItemStack.EMPTY : best.getStack();
    }
}
