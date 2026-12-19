package dev.craftstsinor.thezone.core;

import com.mojang.logging.LogUtils;
import dev.craftstsinor.thezone.anomalies.AnomalyRegistries;
import dev.craftstsinor.thezone.anomalies.ArtifactService;
import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.test.ZoneGameTests;
import dev.craftstsinor.thezone.net.ZoneNetwork;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import dev.craftstsinor.thezone.difficulty.DifficultyService;
import dev.craftstsinor.thezone.hud.HudRegistries;
import dev.craftstsinor.thezone.movement.MovementRegistries;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.survival.SurvivalRegistries;
import org.slf4j.Logger;

@Mod(TheZone.MODID)
public final class TheZone {
    public static final String MODID = "the_zone";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TheZone(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.LOCAL, ZoneConfig.SPEC, ZoneConfig.FILE_NAME);
        SurvivalRegistries.register(modBus);
        MovementRegistries.register(modBus);
        AnomalyRegistries.register(modBus);
        ArtifactService.init();
        HudRegistries.register(modBus);
        ZoneRegistries.register(modBus);
        modBus.addListener(ZoneNetwork::register);
        modBus.addListener(ModConfigEvent.Reloading.class, e -> {
            if (e.getConfig().getSpec() == ZoneConfig.SPEC) {
                DifficultyService.onConfigReloaded();
                MovementService.onConfigReloaded();
            }
        });
        ZoneGameTests.register(modBus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
