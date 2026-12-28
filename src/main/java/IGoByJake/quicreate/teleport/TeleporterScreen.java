package IGoByJake.quicreate.teleport;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Teleporter Node's menu: the node's name (editable), its charge, and one button per other node on its
 * network. Colours follow Create Utilities' void blocks (dark void, teal void-steel trim).
 */
@OnlyIn(Dist.CLIENT)
public class TeleporterScreen extends Screen {

    private static final int W = 230, ROWS = 6, ROW_H = 22;
    private static final int TEAL = 0xFF2E9C8C, TEAL_DARK = 0xFF1B5E56, VOID = 0xF0120D1E, PURPLE = 0xFFA77BEA;

    private final TeleportNetwork.Open data;
    private final List<Button> rows = new ArrayList<>();
    private EditBox nameBox;
    private String typed;
    /** The name as the server has it. */
    private String saved;
    private int scroll;
    private int left, top, h;

    static void open(TeleportNetwork.Open msg) {
        Minecraft.getInstance().setScreen(new TeleporterScreen(msg));
    }

    private TeleporterScreen(TeleportNetwork.Open data) {
        super(Component.translatable("block.quicreate.teleporter_node"));
        this.data = data;
        saved = data.name().equals(data.defaultName()) ? "" : data.name();
    }

    @Override
    protected void init() {
        h = 78 + ROWS * ROW_H;
        left = (width - W) / 2;
        top = (height - h) / 2;
        nameBox = new EditBox(font, left + 10, top + 22, W - 20, 16, Component.translatable("gui.quicreate.teleporter.name"));
        nameBox.setMaxLength(32);
        nameBox.setValue(typed == null ? saved : typed);           // a change of the window's size builds all of this again
        nameBox.setResponder(s -> typed = s);
        nameBox.setHint(Component.literal(data.defaultName()).withStyle(ChatFormatting.DARK_GRAY));
        addRenderableWidget(nameBox);
        rows.clear();
        for (int i = 0; i < ROWS; i++) {
            final int slot = i;
            Button b = Button.builder(Component.empty(), btn -> go(slot)).bounds(left + 10, top + 66 + i * ROW_H, W - 20, 20).build();
            rows.add(addRenderableWidget(b));
        }
        layoutRows();
    }

    private void layoutRows() {
        boolean powered = data.energy() >= TeleporterNodeBlockEntity.COST;
        for (int i = 0; i < ROWS; i++) {
            Button b = rows.get(i);
            int index = scroll + i;
            if (index >= data.destinations().size()) {
                b.visible = false;
                continue;
            }
            TeleportNetwork.Dest d = data.destinations().get(index);
            b.visible = true;
            b.active = powered;
            b.setMessage(Component.literal(d.name()).append(Component.literal("  " + dimensionName(d)).withStyle(ChatFormatting.GRAY)));
            b.setTooltip(Tooltip.create(Component.literal(dimensionName(d) + "  " + d.pos().getX() + ", " + d.pos().getY() + ", " + d.pos().getZ())
                    .append(powered ? Component.empty() : Component.literal("\n").append(
                            Component.translatable("message.quicreate.teleporter.no_power", TeleportNetwork.fe(TeleporterNodeBlockEntity.COST))
                                    .withStyle(ChatFormatting.RED)))));
        }
    }

    private static String dimensionName(TeleportNetwork.Dest d) {
        String path = d.dimension().location().getPath();
        if (path.equals("overworld")) return "Overworld";
        StringBuilder out = new StringBuilder();
        for (String word : path.replace("the_", "").split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return out.toString();
    }

    private void go(int slot) {
        int index = scroll + slot;
        if (index >= data.destinations().size()) return;
        saveName();                                                // first: once one is gone the server no longer lets one rename it
        TeleportNetwork.sendGo(data.pos(), data.destinations().get(index));
        onClose();
    }

    private void saveName() {
        String now = nameBox.getValue().strip();
        if (now.equals(saved)) return;
        saved = now;
        TeleportNetwork.sendRename(data.pos(), now);
    }

    @Override
    public void removed() {
        saveName();
        super.removed();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int max = Math.max(0, data.destinations().size() - ROWS);
        int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(delta)));
        if (next != scroll) {
            scroll = next;
            layoutRows();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (nameBox.isFocused() && key == 257) { // enter
            nameBox.setFocused(false);
            return true;
        }
        if (nameBox.isFocused() && minecraft != null && minecraft.options.keyInventory.matches(key, scan)) return nameBox.keyPressed(key, scan, mods);
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        // Panel: void inside, void-steel trim.
        g.fill(left - 2, top - 2, left + W + 2, top + h + 2, TEAL_DARK);
        g.fill(left - 1, top - 1, left + W + 1, top + h + 1, TEAL);
        g.fill(left, top, left + W, top + h, VOID);
        g.drawString(font, title, left + 10, top + 8, PURPLE, false);
        // Charge bar.
        int barTop = top + 44, barW = W - 20;
        float frac = Math.min(1F, data.energy() / (float) TeleporterNodeBlockEntity.CAPACITY);
        g.fill(left + 10, barTop, left + 10 + barW, barTop + 6, 0xFF0A0612);
        g.fill(left + 10, barTop, left + 10 + (int) (barW * frac), barTop + 6, PURPLE);
        int costX = left + 10 + (int) (barW * TeleporterNodeBlockEntity.COST / (float) TeleporterNodeBlockEntity.CAPACITY);
        for (int i = 1; i < 5; i++) {
            int x = left + 10 + barW * i / 5;
            g.fill(x, barTop, x + 1, barTop + 6, 0x80000000);
        }
        g.fill(costX, barTop - 1, costX + 1, barTop + 7, TEAL);
        g.drawString(font, Component.translatable("goggles.quicreate.teleporter.energy",
                TeleportNetwork.fe(data.energy()), TeleportNetwork.fe(TeleporterNodeBlockEntity.CAPACITY)), left + 10, barTop + 9, 0xFFB8B0C8, false);
        Component cost = Component.translatable("gui.quicreate.teleporter.cost", TeleportNetwork.fe(TeleporterNodeBlockEntity.COST));
        g.drawString(font, cost, left + W - 10 - font.width(cost), barTop + 9, 0xFF7FD8C8, false);
        if (data.destinations().isEmpty()) {
            Component none = Component.translatable("gui.quicreate.teleporter.none");
            int y = top + 72;
            for (var line : font.split(none, W - 24)) {
                g.drawString(font, line, left + 12, y, 0xFFB8B0C8, false);
                y += 11;
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (data.destinations().size() > ROWS) {
            int trackTop = top + 66, trackH = ROWS * ROW_H - 2;
            int max = data.destinations().size() - ROWS;
            int thumbH = Math.max(8, trackH * ROWS / data.destinations().size());
            int thumbY = trackTop + (trackH - thumbH) * scroll / max;
            g.fill(left + W - 6, trackTop, left + W - 4, trackTop + trackH, 0x40FFFFFF);
            g.fill(left + W - 6, thumbY, left + W - 4, thumbY + thumbH, TEAL);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
