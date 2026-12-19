package dev.craftstsinor.thezone.anomalies.client;

import dev.craftstsinor.thezone.anomalies.ArtifactBeltMenu;
import dev.craftstsinor.thezone.lang.client.RtlLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The artifact belt: the belt slots above the inventory, drawn in the Zone's plain dark style. Mirrors in RTL. */
public class ArtifactBeltScreen extends AbstractContainerScreen<ArtifactBeltMenu> {
    private static final int PANEL = 0xF0201F1C;
    private static final int EDGE = 0xFF4A4740;
    private static final int SLOT = 0xFF111110;
    private static final int BELT_SLOT = 0xFF2A2418;
    private static final int BELT_EDGE = 0xFF8A7340;

    public ArtifactBeltScreen(ArtifactBeltMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ArtifactBeltMenu.IMAGE_WIDTH, ArtifactBeltMenu.IMAGE_HEIGHT);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = RtlLayout.textStartX(this.font, this.title, 0, this.imageWidth, 8);
        this.inventoryLabelX = RtlLayout.textStartX(this.font, this.playerInventoryTitle, 0, this.imageWidth, 8);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        int l = this.leftPos;
        int t = this.topPos;
        g.fill(l - 1, t - 1, l + this.imageWidth + 1, t + this.imageHeight + 1, EDGE);
        g.fill(l, t, l + this.imageWidth, t + this.imageHeight, PANEL);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            boolean belt = i < this.menu.beltSlots();
            int x = l + slot.x;
            int y = t + slot.y;
            if (belt) {
                g.fill(x - 2, y - 2, x + 18, y + 18, BELT_EDGE);
            }
            g.fill(x - 1, y - 1, x + 17, y + 17, belt ? BELT_SLOT : SLOT);
        }
    }
}
