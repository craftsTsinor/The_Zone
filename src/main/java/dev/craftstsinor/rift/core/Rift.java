package dev.craftstsinor.rift.core;

import com.mojang.logging.LogUtils;
import dev.craftstsinor.rift.anomalies.AnomalyRegistries;
import dev.craftstsinor.rift.anomalies.ArtifactService;
import dev.craftstsinor.rift.config.RiftConfig;
import dev.craftstsinor.rift.core.test.RiftGameTests;
import dev.craftstsinor.rift.net.RiftNetwork;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import dev.craftstsinor.rift.difficulty.DifficultyService;
import dev.craftstsinor.rift.hud.HudRegistries;
import dev.craftstsinor.rift.movement.MovementRegistries;
import dev.craftstsinor.rift.movement.MovementService;
import dev.craftstsinor.rift.survival.SurvivalRegistries;
import org.slf4j.Logger;

@Mod(Rift.MODID)
public final class Rift {
    public static final String MODID = "rift";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Rift(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.LOCAL, RiftConfig.SPEC, RiftConfig.FILE_NAME);
        SurvivalRegistries.register(modBus);
        MovementRegistries.register(modBus);
        AnomalyRegistries.register(modBus);
        ArtifactService.init();
        HudRegistries.register(modBus);
        RiftRegistries.register(modBus);
        modBus.addListener(RiftNetwork::register);
        modBus.addListener(ModConfigEvent.Reloading.class, e -> {
            if (e.getConfig().getSpec() == RiftConfig.SPEC) {
                DifficultyService.onConfigReloaded();
                MovementService.onConfigReloaded();
            }
        });
        RiftGameTests.register(modBus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
