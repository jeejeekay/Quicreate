package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Dev tool for the Recipe Studio ({@code tools/recipe-studio} in the repo): {@code /qicons} renders
 * every registered item exactly as the inventory/JEI draws it and saves 64x64 PNGs to
 * {@code <instance>/minecraft/quicreate_icons/<namespace>/<path>.png}, plus {@code index.json}
 * (id -> display name, tags). {@code /qicons <modid>} redoes one mod only.
 * <p>
 * Client-only, runs only when typed: it renders a batch of items after each frame until done.
 * Nothing runs per tick otherwise.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class IconExporter {

    private static final int SIZE = 64;
    private static final int PER_FRAME = 48;

    private static List<Item> queue;
    private static int index;
    private static int failed;
    private static int empty;
    private static Path outDir;
    private static JsonObject entries;
    private static TextureTarget target;

    private IconExporter() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("qicons")
                .executes(ctx -> start(null))
                .then(Commands.argument("modid", StringArgumentType.word())
                        .executes(ctx -> start(StringArgumentType.getString(ctx, "modid")))));
    }

    private static int start(String modFilter) {
        Minecraft mc = Minecraft.getInstance();
        if (queue != null) {
            say(Component.literal("Icon export already running (" + index + "/" + queue.size() + ")").withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        outDir = mc.gameDirectory.toPath().resolve("quicreate_icons");
        entries = new JsonObject();
        List<Item> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (item == Items.AIR || (modFilter != null && !id.getNamespace().equals(modFilter))) {
                continue;
            }
            items.add(item);
        }
        if (items.isEmpty()) {
            say(Component.literal("No items found" + (modFilter != null ? " for mod '" + modFilter + "'" : "")).withStyle(ChatFormatting.RED), false);
            return 0;
        }
        try {
            if (modFilter == null) {
                deleteTree(outDir);
            } else {
                deleteTree(outDir.resolve(modFilter));
                Path old = outDir.resolve("index.json");
                if (Files.exists(old)) {
                    JsonElement e = JsonParser.parseString(Files.readString(old, StandardCharsets.UTF_8));
                    JsonObject prev = e.getAsJsonObject().getAsJsonObject("items");
                    if (prev != null) {
                        for (var en : prev.entrySet()) {
                            if (!en.getKey().startsWith(modFilter + ":")) {
                                entries.add(en.getKey(), en.getValue());
                            }
                        }
                    }
                }
            }
            Files.createDirectories(outDir);
        } catch (IOException | RuntimeException e) {
            say(Component.literal("Can't prepare " + outDir + ": " + e.getMessage()).withStyle(ChatFormatting.RED), false);
            return 0;
        }
        queue = items;
        index = 0;
        failed = 0;
        empty = 0;
        say(Component.literal("Exporting " + items.size() + " item icons to " + outDir + " ..."), false);
        return 1;
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || queue == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (target == null) {
            target = new TextureTarget(SIZE, SIZE, true, Minecraft.ON_OSX);
            target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        }
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, 16.0F, 16.0F, 0.0F, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.setIdentity();
        modelView.translate(0.0F, 0.0F, -11000.0F);
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        try {
            int end = Math.min(queue.size(), index + PER_FRAME);
            for (; index < end; index++) {
                renderOne(queue.get(index), graphics);
            }
        } finally {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            mc.getMainRenderTarget().bindWrite(true);
        }
        if (index % (PER_FRAME * 10) == 0 && index < queue.size()) {
            say(Component.literal("Icons: " + index + "/" + queue.size()), true);
        }
        if (index >= queue.size()) {
            finish();
        }
    }

    private static void renderOne(Item item, GuiGraphics graphics) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        ItemStack stack = new ItemStack(item);
        JsonObject info = new JsonObject();
        try {
            info.addProperty("name", stack.getHoverName().getString());
        } catch (Throwable t) {
            info.addProperty("name", id.toString());
        }
        JsonArray tags = new JsonArray();
        stack.getTags().forEach(tag -> tags.add(tag.location().toString()));
        info.add("tags", tags);
        try {
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            graphics.renderItem(stack, 0, 0);
            graphics.flush();
            try (NativeImage image = new NativeImage(SIZE, SIZE, false)) {
                RenderSystem.bindTexture(target.getColorTextureId());
                image.downloadTexture(0, false);
                image.flipY();
                boolean any = false;
                for (int y = 0; y < SIZE && !any; y++) {
                    for (int x = 0; x < SIZE; x++) {
                        if ((image.getPixelRGBA(x, y) >>> 24) != 0) {
                            any = true;
                            break;
                        }
                    }
                }
                if (any) {
                    Path file = outDir.resolve(id.getNamespace()).resolve(id.getPath() + ".png");
                    Files.createDirectories(file.getParent());
                    image.writeToFile(file);
                } else {
                    info.addProperty("empty", true);
                    empty++;
                }
            }
        } catch (Throwable t) {
            info.addProperty("error", t.getClass().getSimpleName() + ": " + t.getMessage());
            failed++;
        }
        entries.add(id.toString(), info);
    }

    private static void finish() {
        int total = queue.size();
        queue = null;
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }
        JsonObject root = new JsonObject();
        root.addProperty("size", SIZE);
        root.add("items", entries);
        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        try {
            Files.writeString(outDir.resolve("index.json"), gson.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            say(Component.literal("Couldn't write index.json: " + e.getMessage()).withStyle(ChatFormatting.RED), false);
        }
        say(Component.literal("Exported " + (total - failed - empty) + " icons (" + empty + " blank, " + failed
                + " failed). Press Reindex in the Recipe Studio.").withStyle(ChatFormatting.GREEN), false);
        entries = null;
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }

    private static void say(Component message, boolean actionBar) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(message, actionBar);
        }
    }
}
