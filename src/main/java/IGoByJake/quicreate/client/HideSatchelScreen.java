package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.satchel.HideSatchelMenu;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The inside of the Hide Satchel. It is so big that it does not fit every window at the GUI scale that is set: then the scale goes
 * down, a step at a time, for as long as the satchel is open.
 */
public class HideSatchelScreen extends AbstractContainerScreen<HideSatchelMenu> {

    private static final ResourceLocation HIDE = new ResourceLocation(Quicreate.MODID, "textures/gui/hide_satchel.png");

    public HideSatchelScreen(HideSatchelMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = HideSatchelMenu.WIDTH;
        this.imageHeight = HideSatchelMenu.HEIGHT;
        this.titleLabelX = 12;
        this.titleLabelY = 5;
    }

    @Override
    protected void init() {
        Window window = Minecraft.getInstance().getWindow();
        while (window.getGuiScale() > 1 && (window.getGuiScaledHeight() < this.imageHeight || window.getGuiScaledWidth() < this.imageWidth)) window.setGuiScale(window.getGuiScale() - 1);
        this.width = window.getGuiScaledWidth();
        this.height = window.getGuiScaledHeight();
        super.init();
    }

    @Override
    public void removed() {
        super.removed();
        Minecraft mc = Minecraft.getInstance();
        mc.getWindow().setGuiScale(mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode()));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(HIDE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 288);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xECE2C6, true);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }
}
