package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.Bosses;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What the Rat King sells, from data/(any mod)/rat_king_trades/*.json, in the order of the file names:
 * {"trades": [{"cost": {"item": "ad_astra:cheese", "else": "minecraft:honeycomb", "count": 1}, "result": {"item": "minecraft:echo_shard", "count": 2}}]}
 * "else" is what counts where that item does not exist; a trade that names an item nobody has is left out.
 */
public final class RatTrades extends SimpleJsonResourceReloadListener {
    private static final List<ItemStack[]> TRADES = new ArrayList<>();

    public RatTrades() {
        super(new Gson(), "rat_king_trades");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        TRADES.clear();
        new TreeMap<>(files).forEach((name, json) -> {
            try {
                for (JsonElement e : GsonHelper.getAsJsonArray(json.getAsJsonObject(), "trades")) {
                    JsonObject t = e.getAsJsonObject();
                    ItemStack cost = stack(GsonHelper.getAsJsonObject(t, "cost")), result = stack(GsonHelper.getAsJsonObject(t, "result"));
                    if (cost != null && result != null) TRADES.add(new ItemStack[]{cost, result});
                }
            } catch (RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().error("{}: bad Rat King trades in {}: {}", Bosses.MODID, name, e.toString());
            }
        });
    }

    @Nullable
    private static ItemStack stack(JsonObject o) {
        ResourceLocation id = new ResourceLocation(GsonHelper.getAsString(o, "item"));
        if (!ForgeRegistries.ITEMS.containsKey(id) && o.has("else")) id = new ResourceLocation(GsonHelper.getAsString(o, "else"));
        Item item = ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
        return item == null ? null : new ItemStack(item, GsonHelper.getAsInt(o, "count", 1));
    }

    static MerchantOffers offers() {
        MerchantOffers all = new MerchantOffers();
        for (ItemStack[] t : TRADES) all.add(new MerchantOffer(t[0].copy(), t[1].copy(), Integer.MAX_VALUE, 0, 0));
        return all;
    }
}
