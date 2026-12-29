package IGoByJake.quicreate.fabricator;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The Circuit Fabricator screen, styled after Create Utilities' Void Chest: a dark teal-rimmed machine panel over a
 * grey inventory panel (texture
 * {@code textures/gui/circuit_fabricator.png}, made by {@code tools/gen_fabricator_art.py}). Labels over the
 * example and material slots; empty material slots show what goes in them, faded, with the count one item uses;
 * hovering an empty slot explains it. An FE gauge on the left, a progress arrow and the step count in the middle.
 */
public class CircuitFabricatorScreen extends AbstractContainerScreen<CircuitFabricatorMenu> {

    private static final ResourceLocation BG = new ResourceLocation(Quicreate.MODID, "textures/gui/circuit_fabricator.png");
    /** Machine panel text, labels, the grey inventory panel's text, and the veil over faded items. */
    private static final int INK = 0xFFE4E2EE, SOFT = 0xFF9C97B4, INV_INK = 0xFF404040, VEIL = 0xB0282538;
    private static final int GAUGE_X = 9, GAUGE_Y = 24, GAUGE_W = 6, GAUGE_H = 62;
    /** Middle of the dark strip between the gauge's marks and the materials' box: the label is nearly as wide as that. */
    private static final int EXAMPLE_X = 39;
    private static final int ARROW_X = 123, ARROW_Y = 48, ARROW_W = 18, ARROW_H = 14;

    public CircuitFabricatorScreen(CircuitFabricatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 190;
        inventoryLabelY = CircuitFabricatorMenu.INV_Y - 10;
        titleLabelY = 7;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderGhosts(g);
        renderTooltip(g, mx, my);
        renderHelp(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(BG, x, y, 0, 0, imageWidth, imageHeight);
        // FE gauge: fills from the bottom, cyan to green.
        int e = menu.energy();
        int h = (int) Math.round(GAUGE_H * Math.min(1D, e / (double) CircuitFabricatorBlockEntity.CAPACITY));
        if (h > 0) g.fillGradient(x + GAUGE_X, y + GAUGE_Y + GAUGE_H - h, x + GAUGE_X + GAUGE_W, y + GAUGE_Y + GAUGE_H, 0xFF5FF0D2, 0xFF2CCDB1);
        // Progress through the whole job: the arrow fills left to right (sprite at 176,0 in the texture).
        if (menu.working() && menu.totalSteps() > 0) {
            double done = (menu.step() + menu.progress() / (double) CircuitFabricatorBlockEntity.STEP_TICKS) / menu.totalSteps();
            int w = (int) Math.round(ARROW_W * Math.min(1D, done));
            if (w > 0) g.blit(BG, x + ARROW_X, y + ARROW_Y, 176, 0, w, ARROW_H);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, titleLabelY, INK, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INV_INK, false);
        centred(g, Component.translatable("gui.quicreate.fabricator.example_1"), EXAMPLE_X, 24, SOFT);
        centred(g, Component.translatable("gui.quicreate.fabricator.example_2"), EXAMPLE_X, 33, SOFT);
        centred(g, Component.translatable("gui.quicreate.fabricator.materials"), CircuitFabricatorMenu.MAT_X + 26, 22, SOFT);
        centred(g, Component.translatable("gui.quicreate.fabricator.output"), CircuitFabricatorMenu.OUT_X + 8, 31, SOFT);
        centred(g, status(), 97, 77, INK);
    }

    private void centred(GuiGraphics g, Component c, int cx, int y, int color) {
        g.drawString(font, c, cx - font.width(c) / 2, y, color, false);
    }

    /** One line under the slots: what the machine is doing, or what it waits for. */
    private Component status() {
        if (menu.working()) {
            if (menu.paused()) return Component.translatable("gui.quicreate.fabricator.no_power").withStyle(ChatFormatting.RED);
            int left = ((menu.totalSteps() - menu.step()) * CircuitFabricatorBlockEntity.STEP_TICKS - menu.progress()) / 20;
            return Component.translatable("gui.quicreate.fabricator.step", menu.step() + 1, menu.totalSteps(), left / 60, String.format("%02d", left % 60));
        }
        ItemStack ex = menu.be.template.getStackInSlot(0);
        if (ex.isEmpty()) return Component.translatable("gui.quicreate.fabricator.idle_empty");
        FabricatorPlan plan = menu.be.plan();
        if (plan == null) return Component.translatable("gui.quicreate.fabricator.no_recipe").withStyle(ChatFormatting.RED);
        for (int i = 0; i < plan.needs().size(); i++) {
            FabricatorPlan.Need n = plan.needs().get(i);
            ItemStack s = menu.be.materials.getStackInSlot(i);
            if (s.getCount() < n.count() || !n.ingredient().test(s)) return Component.translatable("gui.quicreate.fabricator.needs_materials");
        }
        if (menu.energy() < CircuitFabricatorBlockEntity.FE_PER_TICK) return Component.translatable("gui.quicreate.fabricator.no_power").withStyle(ChatFormatting.RED);
        ItemStack out = menu.be.output.getStackInSlot(0);
        if (!out.isEmpty() && out.getCount() >= out.getMaxStackSize()) return Component.translatable("gui.quicreate.fabricator.output_full").withStyle(ChatFormatting.RED);
        return Component.translatable("gui.quicreate.fabricator.ready");
    }

    /** Empty material slots: what goes there, faded under a veil, with how many one item uses. */
    private void renderGhosts(GuiGraphics g) {
        FabricatorPlan plan = menu.be.plan();
        if (plan == null) return;
        long t = minecraft == null || minecraft.level == null ? 0 : minecraft.level.getGameTime();
        for (int i = 0; i < plan.needs().size(); i++) {
            Slot slot = menu.slots.get(1 + i);
            FabricatorPlan.Need n = plan.needs().get(i);
            int x = leftPos + slot.x, y = topPos + slot.y;
            ItemStack have = slot.getItem();
            if (have.isEmpty()) {
                ItemStack[] options = n.items();
                if (options.length == 0) continue;
                ItemStack show = options[(int) ((t / 20) % options.length)];
                g.renderItem(show, x, y);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x, y, x + 16, y + 16, VEIL);
                g.pose().popPose();
            }
            String count = n.tool() ? "⚒" : "×" + n.count();
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            int color = have.isEmpty() || have.getCount() < n.count() ? 0xFFFF7B6E : 0xFF6BE3A0;
            if (have.isEmpty()) g.drawString(font, count, x + 17 - font.width(count), y + 9, color, false);
            g.pose().popPose();
        }
    }

    /** Hover help: what goes in an empty slot, and the FE gauge. */
    private void renderHelp(GuiGraphics g, int mx, int my) {
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()) {
            int idx = menu.slots.indexOf(hoveredSlot);
            List<Component> lines = new ArrayList<>();
            if (idx == 0) {
                lines.add(Component.translatable("gui.quicreate.fabricator.help.example").withStyle(ChatFormatting.AQUA));
                lines.add(Component.translatable("gui.quicreate.fabricator.help.example_1").withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.quicreate.fabricator.help.example_2").withStyle(ChatFormatting.GRAY));
            } else if (idx >= 1 && idx <= FabricatorPlan.MAX_NEEDS) {
                FabricatorPlan plan = menu.be.plan();
                int i = idx - 1;
                lines.add(Component.translatable("gui.quicreate.fabricator.help.material").withStyle(ChatFormatting.AQUA));
                if (plan == null) {
                    lines.add(Component.translatable("gui.quicreate.fabricator.help.material_none").withStyle(ChatFormatting.GRAY));
                } else if (i >= plan.needs().size()) {
                    lines.add(Component.translatable("gui.quicreate.fabricator.help.material_unused").withStyle(ChatFormatting.GRAY));
                } else {
                    FabricatorPlan.Need n = plan.needs().get(i);
                    ItemStack[] items = n.items();
                    Component what = items.length > 0 ? items[0].getHoverName() : Component.literal("?");
                    if (items.length > 1) what = Component.translatable("gui.quicreate.fabricator.help.or_similar", what);
                    lines.add(n.tool()
                            ? Component.translatable("gui.quicreate.fabricator.help.tool", what).withStyle(ChatFormatting.WHITE)
                            : Component.translatable("gui.quicreate.fabricator.help.uses", n.count(), what).withStyle(ChatFormatting.WHITE));
                    lines.add(Component.translatable("gui.quicreate.fabricator.help.stack").withStyle(ChatFormatting.GRAY));
                }
            } else if (idx == FabricatorPlan.MAX_NEEDS + 1) {
                lines.add(Component.translatable("gui.quicreate.fabricator.help.output").withStyle(ChatFormatting.AQUA));
                lines.add(Component.translatable("gui.quicreate.fabricator.help.output_1").withStyle(ChatFormatting.GRAY));
            }
            if (!lines.isEmpty()) g.renderComponentTooltip(font, lines, mx, my);
            return;
        }
        int gx = leftPos + GAUGE_X, gy = topPos + GAUGE_Y;
        if (mx >= gx - 1 && mx < gx + GAUGE_W + 1 && my >= gy - 1 && my < gy + GAUGE_H + 1) {
            g.renderComponentTooltip(font, List.of(
                    Component.translatable("gui.quicreate.fabricator.energy", String.format("%,d", menu.energy()), String.format("%,d", CircuitFabricatorBlockEntity.CAPACITY)),
                    Component.translatable("gui.quicreate.fabricator.energy_use", CircuitFabricatorBlockEntity.FE_PER_TICK).withStyle(ChatFormatting.GRAY)), mx, my);
        }
    }
}
