package dev.craftstsinor.thezone.hud.client;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.lang.client.RtlLayout;
import dev.craftstsinor.thezone.movement.MovementData;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.survival.SurvivalData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/**
 * Bottom of the screen: meter bars and status icons (start side), compact hotbar (centre),
 * held item (end side). "Start" is left in left-to-right languages and right in Hebrew.
 */
final class HudPanels {
    // Desaturated military palette.
    static final int BG = 0x90101310;
    static final int FRAME = 0xC0494D40;
    static final int HEALTH = 0xFFB0463C;
    static final int STAMINA = 0xFFB8B79A;
    static final int STAMINA_OUT = 0xFF6E6A58;
    static final int RADIATION = 0xFFC2B04A;
    static final int ARMOR = 0xFF8C9298;
    static final int TEXT = 0xFFD8D6C8;
    static final int ICON_OK = 0xFFB8B8AC;
    static final int WARN = 0xFFD8C060;
    static final int DANGER = 0xFFD88A40;
    static final int CRITICAL = 0xFFD04A3C;
    static final int SELECT = 0xFFC8CCA8;
    static final int ABSORPTION = 0xC0D8B848;
    static final int POISONED = 0xFF6E8A3A;
    static final int WITHERED = 0xFF3A3430;
    static final int FROZEN = 0xFF8AB0C8;

    static final int MARGIN = 6;
    static final int ICON = 9;
    static final int ROW = 10;
    static final int SLOT = 18;
    static final int HOTBAR_W = SLOT * 9;
    static final int MAX_BAR = 80;
    static final int MIN_BAR = 36;

    private HudPanels() {
    }

    static Identifier sprite(String name) {
        return TheZone.id("hud/" + name);
    }

    // ---- Hotbar ----

    static void hotbar(GuiGraphicsExtractor g) {
        if (!ZoneHud.visible() || ZoneHud.spectator()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int w = g.guiWidth();
        int h = g.guiHeight();
        int left = (w - HOTBAR_W) / 2;
        int top = h - SLOT - 2;
        g.fill(left - 1, top - 1, left + HOTBAR_W + 1, top + SLOT + 1, BG);
        int selected = player.getInventory().getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            int x = left + i * SLOT;
            g.outline(x, top, SLOT, SLOT, FRAME);
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                g.item(player, stack, x + 1, top + 1, i + 1);
                g.itemDecorations(mc.font, stack, x + 1, top + 1);
            }
        }
        g.outline(left + selected * SLOT - 1, top - 1, SLOT + 2, SLOT + 2, SELECT);

        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) {
            boolean offhandLeft = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
            int x = offhandLeft ? left - SLOT - 6 : left + HOTBAR_W + 6;
            g.fill(x - 1, top - 1, x + SLOT + 1, top + SLOT + 1, BG);
            g.outline(x, top, SLOT, SLOT, FRAME);
            g.item(player, offhand, x + 1, top + 1, 10);
            g.itemDecorations(mc.font, offhand, x + 1, top + 1);
        }
    }

    // ---- Meters, status icons, held item ----

    static void meters(GuiGraphicsExtractor g) {
        if (!ZoneHud.visible() || ZoneHud.spectator()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Font font = mc.font;
        int w = g.guiWidth();
        int h = g.guiHeight();
        boolean numbers = ZoneConfig.HUD_SHOW_NUMBERS.get();

        // Space between the screen edge and the hotbar (plus a possible offhand slot) decides the bar width.
        int hotbarEdge = (w - HOTBAR_W) / 2 - SLOT - 10;
        int numberW = numbers ? 22 : 0;
        int available = hotbarEdge - MARGIN - ICON - 3 - numberW;
        int barW = Math.clamp(available, MIN_BAR, MAX_BAR);
        int bottom = available < MIN_BAR ? h - SLOT - 30 : h - MARGIN;

        if (ZoneHud.survivalMode()) {
            SurvivalData d = ZoneHud.data(player);
            boolean meters = d.has(SurvivalData.FLAG_ACTIVE);
            int y = bottom - ROW;
            float max = Math.max(1f, player.getMaxHealth());
            bar(g, font, "health", y, barW, player.getHealth() / max, healthColor(player), numbers ? Mth.ceil(player.getHealth()) : -1);
            float absorption = player.getAbsorptionAmount();
            if (absorption > 0) {
                // Extra hearts (golden apple and the like) as a gold strip over the health bar.
                overlay(g, y, barW, Math.min(1f, absorption / max), ABSORPTION);
            }
            y -= ROW;
            if (meters) {
                boolean out = d.exhausted();
                int staminaColor = !out ? STAMINA : ((player.tickCount / 5) % 2 == 0 ? STAMINA_OUT : 0xFF8A8670);
                bar(g, font, "stamina", y, barW, d.stamina() / SurvivalData.MAX, staminaColor, numbers ? Math.round(d.stamina()) : -1);
                y -= ROW;
            }
            if (meters && d.radiation() > 0.5f) {
                bar(g, font, "radiation", y, barW, d.radiation() / SurvivalData.MAX, RADIATION, numbers ? Math.round(d.radiation()) : -1);
                y -= ROW;
            }
            int armor = player.getArmorValue();
            if (armor > 0) {
                bar(g, font, "armor", y, barW, Math.min(1f, armor / 20f), ARMOR, numbers ? armor : -1);
                y -= ROW;
            }
            statusIcons(g, player, d, meters, y - 2);
        }
        attackIndicator(g, player);
        heldItem(g, player, w, h);
    }

    /** One bar row: icon, then the bar, growing in the reading direction. */
    private static void bar(GuiGraphicsExtractor g, Font font, String icon, int y, int barW, float fraction, int color, int number) {
        int w = g.guiWidth();
        int rowW = ICON + 3 + barW;
        int rowX = RtlLayout.x(0, w, MARGIN, rowW);
        int iconX = RtlLayout.x(rowX, rowW, 0, ICON);
        int barX = RtlLayout.x(rowX, rowW, ICON + 3, barW);
        g.blitSprite(GuiPipeline.TEXTURED, sprite(icon), iconX, y, ICON, ICON, color);
        int by = y + 2;
        int bh = 5;
        g.fill(barX - 1, by - 1, barX + barW + 1, by + bh + 1, BG);
        int fill = Math.round(Math.clamp(fraction, 0f, 1f) * barW);
        if (fill > 0) {
            if (RtlLayout.isRtl()) {
                g.fill(barX + barW - fill, by, barX + barW, by + bh, color);
            } else {
                g.fill(barX, by, barX + fill, by + bh, color);
            }
        }
        if (number >= 0) {
            String s = Integer.toString(number);
            int tx = RtlLayout.isRtl() ? barX - 4 - font.width(s) : barX + barW + 4;
            g.text(font, s, tx, y + 1, TEXT, true);
        }
    }

    private static int healthColor(LocalPlayer player) {
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.WITHER)) {
            return WITHERED;
        }
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.POISON)) {
            return POISONED;
        }
        if (player.isFullyFrozen()) {
            return FROZEN;
        }
        return HEALTH;
    }

    /** Draws a strip over an existing bar row (same geometry as {@link #bar}). */
    private static void overlay(GuiGraphicsExtractor g, int y, int barW, float fraction, int color) {
        int w = g.guiWidth();
        int rowW = ICON + 3 + barW;
        int rowX = RtlLayout.x(0, w, MARGIN, rowW);
        int barX = RtlLayout.x(rowX, rowW, ICON + 3, barW);
        int fill = Math.round(Math.clamp(fraction, 0f, 1f) * barW);
        int by = y + 2;
        if (RtlLayout.isRtl()) {
            g.fill(barX + barW - fill, by, barX + barW, by + 2, color);
        } else {
            g.fill(barX, by, barX + fill, by + 2, color);
        }
    }

    /** Vanilla's "hotbar" attack indicator lived in the hotbar layer we hide; draw a slim version under the crosshair. */
    private static void attackIndicator(GuiGraphicsExtractor g, LocalPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.attackIndicator().get() != net.minecraft.client.AttackIndicatorStatus.HOTBAR) {
            return;
        }
        float scale = player.getAttackStrengthScale(0f);
        if (scale >= 1f) {
            return;
        }
        int w = 20;
        int x = (g.guiWidth() - HOTBAR_W) / 2 + HOTBAR_W + 6;
        if (RtlLayout.isRtl()) {
            x = (g.guiWidth() - HOTBAR_W) / 2 - 6 - w;
        }
        int y = g.guiHeight() - SLOT / 2 - 3;
        g.fill(x - 1, y - 1, x + w + 1, y + 3, BG);
        g.fill(x, y, x + Math.round(scale * w), y + 2, SELECT);
    }

    private record Status(String icon, int color, int count) {
    }

    private static void statusIcons(GuiGraphicsExtractor g, LocalPlayer player, SurvivalData d, boolean meters, int bottomY) {
        List<Status> list = new ArrayList<>();
        boolean blinkOn = (player.tickCount / 8) % 2 == 0;
        if (meters) {
            survivalStatus(list, d);
        }
        // Carry weight: amber while heavy, red while overloaded.
        MovementData m = MovementService.get(player);
        if (m.has(MovementData.FLAG_OVERLOADED)) {
            list.add(new Status("overloaded", CRITICAL, 0));
        } else if (m.has(MovementData.FLAG_HEAVY)) {
            list.add(new Status("overloaded", WARN, 0));
        }
        int w = g.guiWidth();
        int step = ICON + 4;
        for (int i = 0; i < list.size(); i++) {
            Status s = list.get(i);
            int x = RtlLayout.x(0, w, MARGIN + i * step, ICON);
            int y = bottomY - ICON;
            int color = s.color() == CRITICAL && !blinkOn ? 0xFF7A3028 : s.color();
            g.fill(x - 1, y - 1, x + ICON + 1, y + ICON + 1, BG);
            g.blitSprite(GuiPipeline.TEXTURED, sprite(s.icon()), x, y, ICON, ICON, color);
            for (int c = 0; c < s.count(); c++) {
                g.fill(x + c * 3, y + ICON + 2, x + c * 3 + 2, y + ICON + 3, s.color());
            }
        }
    }

    private static void survivalStatus(List<Status> list, SurvivalData d) {
        if (d.bleeding() > 0) {
            list.add(new Status("bleeding", CRITICAL, d.bleeding()));
        }
        if (d.has(SurvivalData.FLAG_RADIATION_HURTS)) {
            list.add(new Status("radiation", d.radiation() >= 60 ? CRITICAL : DANGER, 0));
        } else if (d.radiation() >= 5) {
            list.add(new Status("radiation", WARN, 0));
        }
        // Hunger and thirst: icons appear as the meter runs low; display steps only (the server decides effects).
        if (d.has(SurvivalData.FLAG_STARVING)) {
            list.add(new Status("hunger", CRITICAL, 0));
        } else if (d.hunger() < 15) {
            list.add(new Status("hunger", DANGER, 0));
        } else if (d.hunger() < 35) {
            list.add(new Status("hunger", WARN, 0));
        }
        if (d.has(SurvivalData.FLAG_SEVERELY_DEHYDRATED) || d.thirst() <= 0) {
            list.add(new Status("thirst", CRITICAL, 0));
        } else if (d.has(SurvivalData.FLAG_DEHYDRATED)) {
            list.add(new Status("thirst", DANGER, 0));
        } else if (d.thirst() < 40) {
            list.add(new Status("thirst", WARN, 0));
        }
        if (d.fatigue() >= 90) {
            list.add(new Status("fatigue", CRITICAL, 0));
        } else if (d.has(SurvivalData.FLAG_FATIGUE_HIGH)) {
            list.add(new Status("fatigue", DANGER, 0));
        } else if (d.fatigue() >= 50) {
            list.add(new Status("fatigue", WARN, 0));
        }
    }

    /** Held item at the end side. Phase 5 turns this into the weapon panel (rounds, spare magazines, heat). */
    private static void heldItem(GuiGraphicsExtractor g, LocalPlayer player, int w, int h) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return;
        }
        int size = SLOT + 4;
        int x = RtlLayout.isRtl() ? MARGIN : w - MARGIN - size;
        int y = h - MARGIN - size;
        g.fill(x, y, x + size, y + size, BG);
        g.outline(x, y, size, size, FRAME);
        g.item(player, stack, x + 3, y + 3, 0);
        g.itemDecorations(Minecraft.getInstance().font, stack, x + 3, y + 3);
    }
}
