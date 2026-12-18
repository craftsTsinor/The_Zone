package dev.craftstsinor.rift.hud.client;

import dev.craftstsinor.rift.config.RiftConfig;
import dev.craftstsinor.rift.core.Rift;
import dev.craftstsinor.rift.survival.SurvivalData;
import dev.craftstsinor.rift.survival.SurvivalRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The Rift HUD: replaces vanilla hearts, food, armor and the hotbar with a minimal military-style layout
 * (bars bottom-left, status icons above them, compact hotbar, held item bottom-right, compass on top)
 * plus screen effects. Mirrors left/right in right-to-left languages. Drawn only with GuiGraphicsExtractor,
 * so it works on both the Vulkan and OpenGL backends.
 */
public final class RiftHud {
    private RiftHud() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(RiftHud::registerLayers);
        NeoForge.EVENT_BUS.addListener(RiftHud::onClientTick);
    }

    /** The Rift HUD is on (config) and there is a player to draw it for. */
    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return RiftConfig.HUD_ENABLED.get() && mc.player != null && mc.gameMode != null;
    }

    /** Hidden with F1, like vanilla. */
    static boolean visible() {
        return active() && !Minecraft.getInstance().gui.hud.isHidden();
    }

    /** Survival/adventure: the modes where meters matter. */
    static boolean survivalMode() {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.gameMode.canHurtPlayer();
    }

    /** The server runs the Rift meters for us (its survival config is on). */
    static boolean metersActive() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && data(mc.player).has(SurvivalData.FLAG_ACTIVE);
    }

    static boolean spectator() {
        Minecraft mc = Minecraft.getInstance();
        return mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SPECTATOR;
    }

    static SurvivalData data(LocalPlayer player) {
        return player.getData(SurvivalRegistries.DATA);
    }

    private static void registerLayers(RegisterHudLayersEvent event) {
        // Vanilla layers the Rift HUD replaces (they come back if the HUD is switched off in the config).
        hideWhenActive(event, VanillaHudLayers.PLAYER_HEALTH);
        // Vanilla food stays visible if the server doesn't run the Rift meters (survival off in its config).
        event.wrapLayer(VanillaHudLayers.FOOD_LEVEL, old -> g -> {
            if (!active() || !metersActive()) {
                old.render(g);
            }
        });
        hideWhenActive(event, VanillaHudLayers.ARMOR_LEVEL);
        event.wrapLayer(VanillaHudLayers.HOTBAR, old -> g -> {
            if (!active() || spectator()) {
                old.render(g);
            }
        });
        // Boss bars move down below the compass.
        event.wrapLayer(VanillaHudLayers.BOSS_OVERLAY, old -> g -> {
            boolean shift = visible() && RiftConfig.HUD_COMPASS.get();
            if (shift) {
                g.pose().pushMatrix();
                g.pose().translate(0, CompassStrip.HEIGHT + 2);
            }
            old.render(g);
            if (shift) {
                g.pose().popMatrix();
            }
        });

        // Blur and screen effects sit with the world, under the crosshair.
        event.registerBelow(VanillaHudLayers.CROSSHAIR, Rift.id("blur"), ScreenEffects::blur);
        event.registerBelow(VanillaHudLayers.CROSSHAIR, Rift.id("screen_effects"), ScreenEffects::render);
        event.registerAbove(VanillaHudLayers.HOTBAR, Rift.id("hotbar"), HudPanels::hotbar);
        event.registerAbove(Rift.id("hotbar"), Rift.id("meters"), HudPanels::meters);
        event.registerBelow(VanillaHudLayers.CHAT, Rift.id("compass"), CompassStrip::render);
    }

    private static void hideWhenActive(RegisterHudLayersEvent event, Identifier id) {
        event.wrapLayer(id, old -> g -> {
            if (!active()) {
                old.render(g);
            }
        });
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !mc.isPaused()) {
            data(mc.player).clientTick();
            ScreenEffects.tick(mc.player);
        }
    }
}
