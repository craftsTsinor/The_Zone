package dev.craftstsinor.thezone.hud.client;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.hud.HudRegistries;
import dev.craftstsinor.thezone.survival.SurvivalData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * Full-screen effects drawn with textured overlays and the game's own menu blur, so they run on both
 * render backends and don't depend on the world shader (shader packs leave them alone).
 * Plate-break cracks arrive with plates in phase 6.
 */
final class ScreenEffects {
    private static final Identifier VIGNETTE = TheZone.id("textures/misc/vignette.png");
    private static final Identifier STATIC = TheZone.id("textures/misc/static.png");
    private static final int STATIC_SIZE = 256;
    private static final int STATIC_TILE = 128;
    /** Heartbeat period in ticks at the low-health mark; it speeds up as health drops. */
    private static final int BEAT_SLOW = 26;
    private static final int BEAT_FAST = 14;

    private static int beatTimer;
    private static long lastBeatTick = -1000;
    private static long staticSeed;

    private ScreenEffects() {
    }

    private static boolean on() {
        return ZoneHud.visible() && ZoneHud.survivalMode() && ZoneConfig.HUD_SCREEN_EFFECTS.get();
    }

    /** Effects that come from the Zone meters need the server to run them. */
    private static boolean metersOn(LocalPlayer player) {
        return ZoneHud.data(player).has(SurvivalData.FLAG_ACTIVE);
    }

    static float lowHealth(LocalPlayer player) {
        float frac = player.getHealth() / Math.max(1f, player.getMaxHealth());
        float mark = ZoneConfig.HUD_LOW_HEALTH.get().floatValue();
        if (mark <= 0 || frac >= mark || player.isDeadOrDying()) {
            return 0f;
        }
        return Math.clamp(1f - frac / mark, 0f, 1f);
    }

    /** Client tick: heartbeat sound and static flicker. */
    static void tick(LocalPlayer player) {
        staticSeed++;
        if (!on()) {
            beatTimer = 0;
            return;
        }
        float low = lowHealth(player);
        if (low <= 0) {
            beatTimer = 0;
            return;
        }
        int period = Math.round(Mth.lerp(low, BEAT_SLOW, BEAT_FAST));
        if (--beatTimer <= 0) {
            beatTimer = period;
            lastBeatTick = player.tickCount;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(HudRegistries.HEARTBEAT, 1.0f, 0.35f + 0.5f * low));
        }
    }

    /** Uses the game's menu blur on the world when dehydrated, exhausted or drunk. Once per frame at most. */
    static void blur(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        // A screen that is open blurs the world itself; the game allows only one blur per frame.
        if (!on() || !ZoneConfig.HUD_BLUR.get() || mc.gui.screen() != null) {
            return;
        }
        SurvivalData d = ZoneHud.data(mc.player);
        if (metersOn(mc.player) && (d.has(SurvivalData.FLAG_SEVERELY_DEHYDRATED) || d.has(SurvivalData.FLAG_FATIGUE_BLUR) || d.blurTicks() > 0)) {
            g.nextStratum();
            g.blurBeforeThisStratum();
        }
    }

    static void render(GuiGraphicsExtractor g) {
        if (!on()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        SurvivalData d = ZoneHud.data(player);
        float partial = g.deltaTracker().getGameTimeDeltaPartialTick(false);

        boolean meters = metersOn(player);
        // Fatigue: the edges darken.
        if (meters && d.has(SurvivalData.FLAG_FATIGUE_HIGH)) {
            float f = Math.clamp((d.fatigue() - 50f) / 50f, 0.3f, 1f);
            vignette(g, ARGB.color(f * 0.75f, 0x000000));
        }
        // Dehydration: a dry, washed-out tint at the edges.
        if (meters && d.has(SurvivalData.FLAG_DEHYDRATED)) {
            vignette(g, ARGB.color(d.has(SurvivalData.FLAG_SEVERELY_DEHYDRATED) ? 0.55f : 0.3f, 0xC8B488));
        }
        // Radiation: static noise that thickens with dose.
        if (meters && d.radiation() >= 10f) {
            float a = Math.clamp((d.radiation() - 10f) / 90f, 0f, 1f) * 0.45f;
            if (d.has(SurvivalData.FLAG_RADIATION_HURTS)) {
                a += 0.08f;
            }
            staticNoise(g, a);
        }
        // Low health: a red pulse in time with the heartbeat.
        float low = lowHealth(player);
        if (low > 0) {
            float sinceBeat = player.tickCount - lastBeatTick + partial;
            float pulse = (float) Math.exp(-sinceBeat / 5f);
            vignette(g, ARGB.color(Math.clamp(0.25f + 0.35f * low + 0.3f * pulse, 0f, 0.9f), 0xA01810));
        }
        // Damage flash: red edges right after a hit.
        if (player.hurtTime > 0 && player.hurtDuration > 0) {
            float a = Math.clamp((player.hurtTime - partial) / player.hurtDuration, 0f, 1f) * 0.6f;
            vignette(g, ARGB.color(a, 0xC02018));
        }
    }

    private static void vignette(GuiGraphicsExtractor g, int color) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        g.blit(GuiPipeline.TEXTURED, VIGNETTE, 0, 0, 0f, 0f, w, h, w, h, color);
    }

    private static void staticNoise(GuiGraphicsExtractor g, float alpha) {
        if (alpha <= 0.01f) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        long seed = staticSeed * 0x9E3779B97F4A7C15L;
        int color = ARGB.white(alpha);
        int span = STATIC_SIZE - STATIC_TILE;
        for (int y = 0; y < h; y += STATIC_TILE) {
            for (int x = 0; x < w; x += STATIC_TILE) {
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                int u = (int) ((seed >>> 33) % span);
                int v = (int) ((seed >>> 17) % span);
                int tw = Math.min(STATIC_TILE, w - x);
                int th = Math.min(STATIC_TILE, h - y);
                g.blit(GuiPipeline.TEXTURED, STATIC, x, y, u, v, tw, th, STATIC_SIZE, STATIC_SIZE, color);
            }
        }
    }
}
