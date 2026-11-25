package IGoByJake.quicreate.client;

import IGoByJake.quicreate.satchel.VoidSatchelMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Void Chest's own screen (Create Utilities' texture, drawn from its jar, not copied), with a band under the
 * title for the two frequency slots and the public/private button; the 27 slots and the inventory sit where the
 * Void Chest has them, 22 pixels lower.
 */
public class VoidSatchelScreen extends AbstractContainerScreen<VoidSatchelMenu> {

    private static final ResourceLocation VOID_CHEST = new ResourceLocation("createutilities", "textures/gui/void_chest.png");
    /** Extra height of the frequency band. */
    private static final int BAND = 22;
    private Button lock;

    public VoidSatchelScreen(VoidSatchelMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 172 + BAND;
        this.titleLabelY = 7;
        this.inventoryLabelY = 78 + BAND;
    }

    @Override
    protected void init() {
        super.init();
        this.lock = addRenderableWidget(Button.builder(label(), b -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 0);
        }).bounds(this.leftPos + 120, this.topPos + VoidSatchelMenu.ROW0_Y - 1, 49, 18).build());
    }

    private Component label() {
        return Component.translatable(this.menu.isPrivate() ? "gui.quicreate.void_satchel.private" : "gui.quicreate.void_satchel.public");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.lock != null) this.lock.setMessage(label());
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = this.leftPos, y = this.topPos;
        // Frame top and title band, then the plain panel again for the frequency band, then the rest shifted down.
        g.blit(VOID_CHEST, x, y, 0, 0, 176, 17);
        g.blit(VOID_CHEST, x, y + 17, 0, 4, 176, 13);
        g.blit(VOID_CHEST, x, y + 30, 0, 4, 176, BAND - 13);
        g.blit(VOID_CHEST, x, y + 17 + BAND, 0, 17, 176, 172 - 17);
        // Frequency slot cells, cut from the Void Chest's first slot.
        for (int fx : new int[]{VoidSatchelMenu.FREQ_X0, VoidSatchelMenu.FREQ_X1}) {
            g.blit(VOID_CHEST, x + fx - 1, y + VoidSatchelMenu.ROW0_Y - 1, 7, 17, 18, 18);
        }
        g.drawString(this.font, "+", x + 85, y + VoidSatchelMenu.ROW0_Y + 4, 0xC0C0C0, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xE0E0E0, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }
}
