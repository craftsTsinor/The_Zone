package dev.craftstsinor.rift.core.client;

import dev.craftstsinor.rift.anomalies.client.AnomalyClient;
import dev.craftstsinor.rift.config.RiftConfig;
import dev.craftstsinor.rift.core.Rift;
import dev.craftstsinor.rift.difficulty.client.ClientDifficulty;
import dev.craftstsinor.rift.difficulty.client.DifficultyScreen;
import dev.craftstsinor.rift.hud.client.RiftHud;
import dev.craftstsinor.rift.movement.client.MovementClient;
import dev.craftstsinor.rift.net.DifficultySyncPayload;
import dev.craftstsinor.rift.net.OpenDifficultyChoicePayload;
import dev.craftstsinor.rift.pda.PdaClientBridge;
import dev.craftstsinor.rift.pda.client.PdaScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Rift.MODID, dist = Dist.CLIENT)
public final class RiftClient {
    public RiftClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(RiftClient::registerPayloadHandlers);
        RiftHud.register(modBus);
        MovementClient.register(modBus);
        AnomalyClient.register(modBus);
        NeoForge.EVENT_BUS.addListener(RiftClient::onScreenInit);
        NeoForge.EVENT_BUS.addListener(RiftClient::onLogout);
        PdaClientBridge.setOpener(() -> Minecraft.getInstance().gui.setScreen(new PdaScreen()));
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(DifficultySyncPayload.TYPE, (payload, ctx) -> ClientDifficulty.accept(payload));
        event.register(OpenDifficultyChoicePayload.TYPE, (payload, ctx) -> Minecraft.getInstance().gui.setScreen(new DifficultyScreen(null, true)));
    }

    private static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof PauseScreen pause && pause.showsPauseMenu()
                && RiftConfig.SHOW_PAUSE_MENU_DIFFICULTY_BUTTON.get() && ClientDifficulty.known()) {
            Component label = Component.translatable("rift.pause.difficulty", ClientDifficulty.current().displayName());
            int w = 150;
            int x = dev.craftstsinor.rift.lang.client.RtlLayout.x(0, pause.width, 6, w);
            event.addListener(Button.builder(label, b -> Minecraft.getInstance().gui.setScreen(new DifficultyScreen(pause, false)))
                    .bounds(x, pause.height - 26, w, 20).build());
        }
    }

    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDifficulty.clear();
    }
}
