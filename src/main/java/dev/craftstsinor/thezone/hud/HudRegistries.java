package dev.craftstsinor.thezone.hud;

import dev.craftstsinor.thezone.core.TheZone;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sounds used by the HUD. Registered on both sides because sound events are a synced registry. */
public final class HudRegistries {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, TheZone.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTBEAT = SOUNDS.register("hud.heartbeat",
            () -> SoundEvent.createVariableRangeEvent(TheZone.id("hud.heartbeat")));

    private HudRegistries() {
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
