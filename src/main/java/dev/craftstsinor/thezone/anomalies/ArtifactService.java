package dev.craftstsinor.thezone.anomalies;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.survival.SurvivalService;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server side of artifacts: what the worn ones do (attributes, meters, carry weight, anomaly resistance), putting them
 * on, opening the belt and dropping it on death. Other systems read {@link #resist} and {@link #carryBonus}.
 */
@EventBusSubscriber(modid = TheZone.MODID)
public final class ArtifactService {
    /** Meter effects are applied once a second. */
    static final int EFFECT_INTERVAL = 20;
    private static final String MODIFIER_PREFIX = "artifact/";

    /** Attribute modifiers each player currently has from artifacts (not saved: rebuilt on login). */
    private static final Map<java.util.UUID, Integer> LAST_OPEN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int OPEN_COOLDOWN = 10;
    private static final Map<java.util.UUID, Set<AppliedModifier>> APPLIED = new java.util.concurrent.ConcurrentHashMap<>();

    private record AppliedModifier(Holder<Attribute> attribute, Identifier id) {
    }

    static {
        MovementService.setExtraCarrySource(ArtifactService::carryBonus);
    }

    private ArtifactService() {
    }

    /** Forces the static setup (carry-weight hook) to run at mod construction. */
    public static void init() {
    }

    public static ArtifactEffect effect(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(AnomalyRegistries.ARTIFACT);
    }

    public static boolean isArtifact(ItemStack stack) {
        return effect(stack) != null;
    }

    public static ArtifactBelt belt(ServerPlayer player) {
        return player.getData(AnomalyRegistries.BELT);
    }

    /** Worn artifact effects (usable belt slots only); none while anomalies are switched off. */
    public static List<ArtifactEffect> worn(ServerPlayer player) {
        if (!AnomalyService.enabled()) {
            return List.of();
        }
        return belt(player).worn().stream().map(ArtifactService::effect).filter(e -> e != null).toList();
    }

    /** Summed resistance to one anomaly kind (0.4 = 40% less damage; negative = more). */
    public static double resist(ServerPlayer player, AnomalyKind kind) {
        double total = 0;
        for (ArtifactEffect e : worn(player)) {
            total += e.resist(kind);
        }
        return total;
    }

    /** Extra max carry weight from worn artifacts, in kg. */
    public static double carryBonus(ServerPlayer player) {
        double total = 0;
        for (ArtifactEffect e : worn(player)) {
            total += e.carryKg();
        }
        return total;
    }

    static void markDirty(ServerPlayer player) {
        player.syncData(AnomalyRegistries.BELT);
    }

    /** Puts the artifact in the player's hand into the first free usable belt slot. */
    public static boolean equipFromHand(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isArtifact(stack)) {
            return false;
        }
        ArtifactBelt belt = belt(player);
        for (int i = 0; i < belt.activeSlots(); i++) {
            if (belt.get(i).isEmpty()) {
                belt.set(i, stack.split(1));
                markDirty(player);
                player.sendSystemMessage(Component.translatable("the_zone.artifact.equipped", belt.get(i).getHoverName()), true);
                return true;
            }
        }
        player.sendSystemMessage(Component.translatable("the_zone.artifact.belt_full"), true);
        return false;
    }

    /** Opens the belt for a player who asked for it (B key). Works with anomalies off too, so artifacts can come off. */
    public static void openBelt(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) {
            return;
        }
        // The client asks with a key, so ignore repeats faster than OPEN_COOLDOWN ticks.
        Integer last = LAST_OPEN.get(player.getUUID());
        if (last != null && player.tickCount - last >= 0 && player.tickCount - last < OPEN_COOLDOWN) {
            return;
        }
        LAST_OPEN.put(player.getUUID(), player.tickCount);
        updateSlots(player, belt(player));
        int slots = belt(player).activeSlots();
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ArtifactBeltMenu(id, inv, new BeltContainer(player), slots),
                Component.translatable("container.the_zone.artifact_belt")));
    }

    /** Takes the usable slot count from the config; artifacts left in slots that are no longer usable go back to the player. */
    static void updateSlots(ServerPlayer player, ArtifactBelt belt) {
        int slots = ZoneConfig.BELT_SLOTS.get();
        if (belt.activeSlots != slots) {
            belt.activeSlots = slots;
            belt.changed();
            markDirty(player);
        }
        for (int i = slots; i < ArtifactBelt.MAX_SLOTS; i++) {
            ItemStack stack = belt.get(i);
            if (!stack.isEmpty()) {
                belt.set(i, ItemStack.EMPTY);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
                }
                markDirty(player);
            }
        }
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EFFECT_INTERVAL != 0) {
            return;
        }
        tick(player);
    }

    /** One second of worn artifacts. Public so GameTests can run it on a fake player. */
    public static void tick(ServerPlayer player) {
        ArtifactBelt belt = belt(player);
        updateSlots(player, belt);
        List<ArtifactEffect> worn = player.isAlive() ? worn(player) : List.of();
        if (belt.appliedVersion != belt.version || worn.isEmpty() == APPLIED.containsKey(player.getUUID())) {
            belt.appliedVersion = belt.version;
            applyAttributes(player, worn);
        }
        if (worn.isEmpty() || !player.isAlive()) {
            return;
        }
        float seconds = EFFECT_INTERVAL / 20f;
        Map<ArtifactEffect.Meter, Float> total = new HashMap<>();
        for (ArtifactEffect e : worn) {
            e.perMinute().forEach((m, v) -> total.merge(m, v, Float::sum));
        }
        total.forEach((meter, perMinute) -> applyMeter(player, meter, perMinute * seconds / 60f));
    }

    static void applyMeter(ServerPlayer player, ArtifactEffect.Meter meter, float amount) {
        if (amount == 0) {
            return;
        }
        if (meter == ArtifactEffect.Meter.HEALTH) {
            if (amount > 0 && player.getHealth() < player.getMaxHealth()) {
                player.heal(amount);
            } else if (amount < 0 && player.level() instanceof ServerLevel level) {
                player.hurtServer(level, player.damageSources().magic(), -amount);
            }
            return;
        }
        if (!SurvivalService.applies(player)) {
            return;
        }
        switch (meter) {
            case STAMINA -> SurvivalService.addStamina(player, amount);
            case RADIATION -> SurvivalService.addRadiation(player, amount);
            case THIRST -> SurvivalService.addThirst(player, amount);
            case HUNGER -> SurvivalService.addHunger(player, amount);
            case FATIGUE -> SurvivalService.addFatigue(player, amount);
            default -> {
            }
        }
    }

    /** Replaces the player's artifact attribute modifiers with the sum of the worn artifacts. */
    static void applyAttributes(ServerPlayer player, List<ArtifactEffect> worn) {
        Set<AppliedModifier> old = APPLIED.remove(player.getUUID());
        if (old != null) {
            for (AppliedModifier m : old) {
                AttributeInstance inst = player.getAttribute(m.attribute());
                if (inst != null) {
                    inst.removeModifier(m.id());
                }
            }
        }
        Map<AppliedModifier, Double> sums = new HashMap<>();
        Map<AppliedModifier, AttributeModifier.Operation> ops = new HashMap<>();
        for (ArtifactEffect e : worn) {
            for (ArtifactEffect.AttributeChange c : e.attributes()) {
                Identifier attrId = c.attribute().unwrapKey().map(k -> k.identifier()).orElse(Identifier.withDefaultNamespace("unknown"));
                Identifier id = TheZone.id(MODIFIER_PREFIX + attrId.getNamespace() + "." + attrId.getPath() + "/" + c.operation().getSerializedName());
                AppliedModifier key = new AppliedModifier(c.attribute(), id);
                sums.merge(key, c.amount(), Double::sum);
                ops.put(key, c.operation());
            }
        }
        Set<AppliedModifier> now = new HashSet<>();
        sums.forEach((key, amount) -> {
            AttributeInstance inst = player.getAttribute(key.attribute());
            if (inst != null && amount != 0) {
                inst.addOrUpdateTransientModifier(new AttributeModifier(key.id(), amount, ops.get(key)));
                now.add(key);
            }
        });
        if (!worn.isEmpty()) {
            // Present (even when empty) while anything is worn, so the tick doesn't redo this every second.
            APPLIED.put(player.getUUID(), now);
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    /** Belt artifacts drop with the rest of the inventory unless keepInventory is on. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            return;
        }
        ArtifactBelt belt = belt(player);
        for (int i = 0; i < ArtifactBelt.MAX_SLOTS; i++) {
            ItemStack stack = belt.get(i);
            if (!stack.isEmpty()) {
                ItemEntity drop = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), stack.copy());
                drop.setDefaultPickUpDelay();
                event.getDrops().add(drop);
                belt.set(i, ItemStack.EMPTY);
            }
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            belt(player).appliedVersion = -1;
            APPLIED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // A new player entity: its attributes start clean, so apply the artifacts again.
            belt(player).appliedVersion = -1;
            APPLIED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        APPLIED.remove(event.getEntity().getUUID());
        LAST_OPEN.remove(event.getEntity().getUUID());
    }
}
