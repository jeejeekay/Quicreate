package IGoByJake.quicreate.advancement;

import IGoByJake.quicreate.Quicreate;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;

import java.io.Reader;
import java.util.Map;

/**
 * Other mods' advancements that clear together with a milestone of the guide book: they still clear and stay in their own tab, but
 * without a second pop-up and chat line. Which ones is listed in data/quicreate/quiet_advancements.json.
 */
public final class QuietAdvancements {
    private static final ResourceLocation LIST = new ResourceLocation(Quicreate.MODID, "quiet_advancements.json");

    private QuietAdvancements() {
    }

    public static void quiet(Map<ResourceLocation, JsonElement> all, ResourceManager files) {
        var list = files.getResource(LIST);
        if (list.isEmpty()) return;
        try (Reader in = list.get().openAsReader()) {
            for (JsonElement name : GsonHelper.getAsJsonArray(GsonHelper.parse(in), "advancements")) {
                JsonElement one = all.get(new ResourceLocation(name.getAsString()));
                if (one == null || !one.isJsonObject() || !(one.getAsJsonObject().get("display") instanceof JsonObject display)) continue;
                display.addProperty("show_toast", false);
                display.addProperty("announce_to_chat", false);
            }
        } catch (Exception bad) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not read {}", LIST, bad);
        }
    }
}
