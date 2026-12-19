package dev.craftstsinor.thezone.anomalies;

import com.mojang.serialization.MapCodec;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.core.ZoneRegistries;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Anomaly blocks, the detector, bolts, artifacts, the artifact belt and their data maps, sounds and damage types. */
public final class AnomalyRegistries {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheZone.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheZone.MODID);
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(TheZone.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, TheZone.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, TheZone.MODID);
    private static final DeferredRegister<MapCodec<? extends Feature>> FEATURE_TYPES = DeferredRegister.create(Registries.FEATURE_TYPE, TheZone.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, TheZone.MODID);

    // ---- Anomalies ----
    public static final Map<AnomalyKind, DeferredBlock<AnomalyBlock>> ANOMALY_BLOCKS = new EnumMap<>(AnomalyKind.class);
    public static final Map<AnomalyKind, DeferredItem<BlockItem>> ANOMALY_ITEMS = new EnumMap<>(AnomalyKind.class);

    static {
        for (AnomalyKind kind : AnomalyKind.values()) {
            DeferredBlock<AnomalyBlock> block = BLOCKS.registerBlock(kind.id() + "_anomaly", p -> new AnomalyBlock(kind, p), () -> BlockBehaviour.Properties.of()
                    .noCollision().noOcclusion().noLootTable().strength(-1f, 3600000f).pushReaction(PushReaction.IMMOVEABLE)
                    .isValidSpawn((s, l, p, e) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p, box) -> false));
            ANOMALY_BLOCKS.put(kind, block);
            ANOMALY_ITEMS.put(kind, ZoneRegistries.ITEMS.registerSimpleBlockItem(block, p -> p.rarity(Rarity.EPIC)));
        }
    }

    public static final Supplier<BlockEntityType<AnomalyBlockEntity>> ANOMALY_BLOCK_ENTITY = BLOCK_ENTITIES.register("anomaly",
            () -> new BlockEntityType<>(AnomalyBlockEntity::new, Set.of(ANOMALY_BLOCKS.values().stream().map(DeferredBlock::get).toArray(Block[]::new))));

    // ---- Tools ----
    public static final DeferredItem<Item> DETECTOR = ZoneRegistries.ITEMS.registerItem("anomaly_detector", Item::new, p -> p.stacksTo(1));
    public static final DeferredItem<BoltItem> BOLT = ZoneRegistries.ITEMS.registerItem("bolt", BoltItem::new, p -> p.stacksTo(64));
    public static final DeferredHolder<EntityType<?>, EntityType<BoltEntity>> BOLT_ENTITY = ENTITIES.registerEntityType("bolt", BoltEntity::new,
            MobCategory.MISC, b -> b.noLootTable().sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10));

    // ---- Artifacts (what each one does lives in data/the_zone/data_maps/item/artifact.json) ----
    public static final String[] ARTIFACT_NAMES = {"lodestone_knot", "feather_husk", "ember_heart", "cinder_glass",
            "spark_coil", "quiet_cell", "mire_pearl", "bile_stone"};
    public static final Map<String, DeferredItem<ArtifactItem>> ARTIFACTS = new java.util.LinkedHashMap<>();

    static {
        for (String name : ARTIFACT_NAMES) {
            ARTIFACTS.put(name, ZoneRegistries.ITEMS.registerItem(name, ArtifactItem::new, p -> p.stacksTo(1).rarity(Rarity.RARE)));
        }
    }

    public static final Supplier<AttachmentType<ArtifactBelt>> BELT = ATTACHMENTS.register("artifact_belt", () -> AttachmentType.builder(ArtifactBelt::new)
            .serialize(ArtifactBelt.CODEC)
            // Kept through death only when the items stay (keepInventory); ArtifactService drops them otherwise.
            .copyOnDeath()
            .sync((holder, to) -> holder == to && !(to instanceof FakePlayer), ArtifactBelt.STREAM_CODEC)
            .build());

    public static final DeferredHolder<MenuType<?>, MenuType<ArtifactBeltMenu>> BELT_MENU = MENUS.register("artifact_belt",
            () -> IMenuTypeExtension.create((id, inv, buf) -> ArtifactBeltMenu.client(id, inv)));

    // ---- Data maps ----
    public static final DataMapType<Block, AnomalyDefinition> ANOMALY = DataMapType.builder(TheZone.id("anomaly"), Registries.BLOCK, AnomalyDefinition.CODEC)
            .synced(AnomalyDefinition.CODEC, false)
            .build();
    public static final DataMapType<Item, ArtifactEffect> ARTIFACT = DataMapType.builder(TheZone.id("artifact"), Registries.ITEM, ArtifactEffect.CODEC)
            .synced(ArtifactEffect.CODEC, false)
            .build();

    // ---- World generation ----
    static {
        FEATURE_TYPES.register("anomaly_field", () -> AnomalyFieldFeature.CODEC);
    }

    // ---- Sounds ----
    public static final Map<AnomalyKind, DeferredHolder<SoundEvent, SoundEvent>> HUM = new EnumMap<>(AnomalyKind.class);
    public static final Map<AnomalyKind, DeferredHolder<SoundEvent, SoundEvent>> CHARGE = new EnumMap<>(AnomalyKind.class);
    public static final Map<AnomalyKind, DeferredHolder<SoundEvent, SoundEvent>> DISCHARGE = new EnumMap<>(AnomalyKind.class);

    static {
        for (AnomalyKind kind : AnomalyKind.values()) {
            HUM.put(kind, sound("anomaly." + kind.id() + ".hum"));
            CHARGE.put(kind, sound("anomaly." + kind.id() + ".charge"));
            DISCHARGE.put(kind, sound("anomaly." + kind.id() + ".discharge"));
        }
    }

    public static final DeferredHolder<SoundEvent, SoundEvent> DETECTOR_BEEP = sound("detector.beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARTIFACT_SPAWN = sound("artifact.spawn");

    // ---- Damage ----
    public static final Map<AnomalyKind, ResourceKey<DamageType>> DAMAGE = new EnumMap<>(AnomalyKind.class);

    static {
        for (AnomalyKind kind : AnomalyKind.values()) {
            DAMAGE.put(kind, ResourceKey.create(Registries.DAMAGE_TYPE, TheZone.id("anomaly_" + kind.id())));
        }
    }

    private AnomalyRegistries() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(TheZone.id(name)));
    }

    public static AnomalyBlock block(AnomalyKind kind) {
        return ANOMALY_BLOCKS.get(kind).get();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        MENUS.register(modBus);
        FEATURE_TYPES.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(AnomalyRegistries::registerDataMaps);
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(ANOMALY);
        event.register(ARTIFACT);
    }
}
