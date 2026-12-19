package dev.craftstsinor.thezone.movement;

import dev.craftstsinor.thezone.core.TheZone;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Movement attachment, item weight and footstep data maps, and the footstep sounds. */
public final class MovementRegistries {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, TheZone.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, TheZone.MODID);

    /** Not saved (worked out again every few ticks). Synced to the player and to players who can see them (lean). */
    public static final Supplier<AttachmentType<MovementData>> DATA = ATTACHMENTS.register("movement", () -> AttachmentType.builder(MovementData::new)
            .sync((holder, to) -> !(to instanceof FakePlayer), MovementData.STREAM_CODEC)
            .build());

    public static final DataMapType<Item, ItemWeight> WEIGHT = DataMapType.builder(TheZone.id("weight"), Registries.ITEM, ItemWeight.CODEC)
            .synced(ItemWeight.CODEC, false)
            .build();

    public static final DataMapType<Block, FootstepSurface> FOOTSTEP_SURFACE = DataMapType.builder(TheZone.id("footstep_surface"), Registries.BLOCK, FootstepSurface.CODEC)
            .synced(FootstepSurface.CODEC, false)
            .build();

    /** One sound event per surface; sounds.json picks among several original variants for each. */
    public static final String[] SURFACES = {"dirt", "grass", "gravel", "stone", "wood", "metal", "sand", "snow", "mud"};

    static {
        for (String surface : SURFACES) {
            SOUNDS.register("footstep." + surface, () -> SoundEvent.createVariableRangeEvent(TheZone.id("footstep." + surface)));
        }
    }

    private MovementRegistries() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(MovementRegistries::registerDataMaps);
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(WEIGHT);
        event.register(FOOTSTEP_SURFACE);
    }
}
