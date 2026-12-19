package dev.craftstsinor.thezone.anomalies.client;

import dev.craftstsinor.thezone.anomalies.AnomalyIndex;
import dev.craftstsinor.thezone.anomalies.AnomalyKind;
import dev.craftstsinor.thezone.anomalies.AnomalyRegistries;
import dev.craftstsinor.thezone.anomalies.AnomalyRules;
import dev.craftstsinor.thezone.anomalies.ArtifactBeltMenu;
import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.lang.client.RtlLayout;
import dev.craftstsinor.thezone.movement.client.ZoneKeys;
import dev.craftstsinor.thezone.net.DetectorPayload;
import dev.craftstsinor.thezone.net.OpenBeltPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side of anomalies: the bolt renderer, the belt screen and key, the detector's beeping and the haze you see
 * when you stand right next to an anomaly. All game logic stays on the server.
 */
public final class AnomalyClient {
    private static final DependentDeferredRegister.EntityRenderers RENDERERS = DependentDeferredRegister.createEntityRenderers(TheZone.MODID);
    private static final DependentDeferredRegister.MenuScreen SCREENS = DependentDeferredRegister.createMenuScreens(TheZone.MODID);
    private static final Identifier HAZE = TheZone.id("textures/misc/haze.png");
    private static final Identifier VIGNETTE = TheZone.id("textures/misc/vignette.png");
    private static final int HAZE_SIZE = 256;
    private static final int HAZE_TILE = 128;
    /** Haze starts this close to an anomaly's centre (blocks). */
    private static final double HAZE_RANGE = 4.5;
    /** A detector reading older than this (ticks) counts as lost: the server stopped sending. */
    private static final int READING_TIMEOUT = 40;

    static {
        RENDERERS.registerRenderer(AnomalyRegistries.BOLT_ENTITY, ThrownItemRenderer::new);
        SCREENS.registerScreen(AnomalyRegistries.BELT_MENU, ArtifactBeltScreen::new);
    }

    private static boolean detectorOn;
    private static float detectorDistance = -1f;
    private static float detectorRange;
    private static int readingAge;
    private static int beepTimer;

    private static float haze;
    private static AnomalyKind hazeKind = AnomalyKind.GRAVITY;
    private static long hazeClock;

    private AnomalyClient() {
    }

    public static void register(IEventBus modBus) {
        RENDERERS.register(modBus);
        SCREENS.register(modBus);
        modBus.addListener(AnomalyClient::registerPayloads);
        modBus.addListener(AnomalyClient::registerLayers);
        NeoForge.EVENT_BUS.addListener(AnomalyClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(AnomalyClient::onLogout);
        ArtifactBeltMenu.setMirror(RtlLayout::isRtl);
    }

    private static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(DetectorPayload.TYPE, (payload, ctx) -> accept(payload));
    }

    private static void registerLayers(RegisterHudLayersEvent event) {
        event.registerBelow(VanillaHudLayers.CROSSHAIR, TheZone.id("anomaly_haze"), AnomalyClient::renderHaze);
    }

    static void accept(DetectorPayload payload) {
        detectorOn = payload.active();
        detectorDistance = payload.distance();
        detectorRange = payload.range();
        readingAge = 0;
    }

    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        detectorOn = false;
        detectorDistance = -1f;
        haze = 0f;
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        while (ZoneKeys.OPEN_BELT.consumeClick()) {
            if (mc.gui.screen() == null) {
                ClientPacketDistributor.sendToServer(OpenBeltPayload.INSTANCE);
            }
        }
        if (mc.isPaused()) {
            return;
        }
        tickDetector(player);
        tickHaze(mc, player);
    }

    private static boolean holdingDetector(LocalPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(AnomalyRegistries.DETECTOR.get())
                || player.getItemInHand(InteractionHand.OFF_HAND).is(AnomalyRegistries.DETECTOR.get());
    }

    private static void tickDetector(LocalPlayer player) {
        readingAge++;
        if (!detectorOn || readingAge > READING_TIMEOUT || !holdingDetector(player)) {
            beepTimer = 0;
            return;
        }
        int interval = AnomalyRules.beepInterval(detectorDistance, detectorRange,
                ZoneConfig.DETECTOR_FASTEST_BEEP.get(), ZoneConfig.DETECTOR_SLOWEST_BEEP.get());
        if (interval < 0) {
            beepTimer = 0;
            return;
        }
        if (beepTimer <= 0 || beepTimer > interval) {
            beepTimer = interval;
        }
        if (--beepTimer <= 0) {
            beepTimer = interval;
            float close = 1f - Math.clamp(detectorDistance / Math.max(1f, detectorRange), 0f, 1f);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(AnomalyRegistries.DETECTOR_BEEP, 1.0f + 0.5f * close, 0.5f + 0.3f * close));
        }
    }

    private static void tickHaze(Minecraft mc, LocalPlayer player) {
        hazeClock++;
        float target = 0f;
        AnomalyIndex.Hit hit = ZoneConfig.ANOMALY_HAZE.get() && !player.isSpectator()
                ? AnomalyIndex.nearest(mc.level, player.getX(), player.getEyeY() - 0.6, player.getZ(), HAZE_RANGE) : null;
        if (hit != null) {
            target = (float) (1.0 - hit.distance() / HAZE_RANGE);
            hazeKind = hit.kind();
        }
        haze = Mth.lerp(0.15f, haze, target);
    }

    private static void renderHaze(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (haze < 0.02f || mc.player == null || mc.gui.hud.isHidden()) {
            return;
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        float t = hazeClock + g.deltaTracker().getGameTimeDeltaPartialTick(false);
        int tint = switch (hazeKind) {
            case FIRE -> 0xFFC890;
            case ELECTRIC -> 0xC8DCFF;
            case ACID -> 0xD2E68C;
            case GRAVITY -> 0xD8D2C8;
        };
        float pulse = 0.75f + 0.25f * Mth.sin(t * 0.35f);
        g.blit(GuiPipeline.TEXTURED, VIGNETTE, 0, 0, 0f, 0f, w, h, w, h, ARGB.color(Math.clamp(haze * 0.45f * pulse, 0f, 1f), tint));
        // Two slow, wobbling layers of soft noise read as air shimmering.
        float alpha = Math.clamp(haze * (hazeKind == AnomalyKind.FIRE ? 0.5f : 0.3f), 0f, 1f);
        int span = HAZE_SIZE - HAZE_TILE;
        for (int layer = 0; layer < 2; layer++) {
            float speed = layer == 0 ? 0.05f : -0.07f;
            int u = Math.floorMod((int) (span / 2f + span / 2f * Mth.sin(t * speed)), span);
            int v = Math.floorMod((int) (span / 2f + span / 2f * Mth.cos(t * speed * 1.3f)), span);
            int color = ARGB.color(alpha * (layer == 0 ? 1f : 0.6f), tint);
            for (int y = 0; y < h; y += HAZE_TILE) {
                for (int x = 0; x < w; x += HAZE_TILE) {
                    int tw = Math.min(HAZE_TILE, w - x);
                    int th = Math.min(HAZE_TILE, h - y);
                    g.blit(GuiPipeline.TEXTURED, HAZE, x, y, u, v, tw, th, HAZE_SIZE, HAZE_SIZE, color);
                }
            }
        }
    }
}
