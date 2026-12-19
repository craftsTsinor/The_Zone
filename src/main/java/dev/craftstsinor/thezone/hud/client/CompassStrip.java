package dev.craftstsinor.thezone.hud.client;

import dev.craftstsinor.thezone.config.ZoneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Compass strip at the top centre. Not mirrored in right-to-left languages: it shows a physical
 * direction, so east stays to the right of north.
 */
final class CompassStrip {
    static final int WIDTH = 180;
    static final int HEIGHT = 12;
    private static final float VISIBLE_DEGREES = 120f;
    private static final String[] POINTS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    private CompassStrip() {
    }

    static void render(GuiGraphicsExtractor g) {
        if (!ZoneHud.visible() || !ZoneConfig.HUD_COMPASS.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        float yaw = Mth.lerp(g.deltaTracker().getGameTimeDeltaPartialTick(false), mc.player.yRotO, mc.player.getYRot());
        // Minecraft yaw 0 faces south; compass bearing 0 is north.
        float bearing = Mth.positiveModulo(yaw + 180f, 360f);
        int cx = g.guiWidth() / 2;
        int left = cx - WIDTH / 2;
        int top = 2;
        float pxPerDeg = WIDTH / VISIBLE_DEGREES;
        g.fill(left, top, left + WIDTH, top + HEIGHT, HudPanels.BG);
        g.enableScissor(left, top, left + WIDTH, top + HEIGHT);
        int first = (int) Math.floor((bearing - VISIBLE_DEGREES / 2) / 15f) * 15;
        for (int deg = first; deg <= bearing + VISIBLE_DEGREES / 2 + 15; deg += 15) {
            int x = Math.round(cx + (deg - bearing) * pxPerDeg);
            int norm = Math.floorMod(deg, 360);
            if (norm % 45 == 0) {
                Component label = Component.translatable("the_zone.hud.compass." + POINTS[norm / 45]);
                int color = norm == 0 ? HudPanels.CRITICAL : HudPanels.TEXT;
                g.text(font, label, x - font.width(label) / 2, top + 2, color, false);
            } else {
                g.fill(x, top + HEIGHT - 4, x + 1, top + HEIGHT - 1, HudPanels.FRAME | 0xFF000000);
            }
        }
        g.disableScissor();
        g.fill(cx, top + HEIGHT, cx + 1, top + HEIGHT + 3, HudPanels.SELECT);
        g.outline(left, top, WIDTH, HEIGHT, HudPanels.FRAME);
    }
}
