package dev.craftstsinor.thezone.movement;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.difficulty.DifficultyLever;
import dev.craftstsinor.thezone.difficulty.DifficultyProfiles;
import dev.craftstsinor.thezone.difficulty.DifficultyService;
import dev.craftstsinor.thezone.net.MovementSettingsPayload;
import dev.craftstsinor.thezone.net.ZoneSend;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Server side of realistic movement: carry weight and overload, lower jump, heavier falls and leaning.
 * Inertia, head bob and the lean camera run on the client (movement.client); footsteps run on both sides.
 * Other systems read the state through the static methods here.
 */
@EventBusSubscriber(modid = TheZone.MODID)
public final class MovementService {
    private static final Identifier CARRY_SLOW_ID = TheZone.id("carry_weight");
    private static final Identifier LEAN_SLOW_ID = TheZone.id("lean");
    private static final Identifier JUMP_ID = TheZone.id("lower_jump");
    private static final Identifier FALL_MULT_ID = TheZone.id("heavy_fall");
    private static final Identifier SAFE_FALL_ID = TheZone.id("safe_fall");
    /** Vanilla's safe fall distance (the attribute's base value). */
    private static final double VANILLA_SAFE_FALL = 3.0;
    private static final int WEIGHT_INTERVAL = 5;
    private static final int SYNC_INTERVAL = 4;
    /** At most this many lean packets per window are accepted (letting go is always accepted). */
    public static final int LEAN_PACKETS_PER_WINDOW = 10;
    private static final int LEAN_WINDOW_TICKS = 20;

    /** Strength level (0-10) for max carry weight. Phase 8 (workout parks) plugs the real level in here. */
    private static ToIntFunction<ServerPlayer> strengthLevel = p -> 0;
    private static ToDoubleFunction<ServerPlayer> extraCarry = p -> 0.0;

    private MovementService() {
    }

    // ---- API for other systems ----

    public static boolean enabled() {
        return ZoneConfig.MOVEMENT_ENABLED.get();
    }

    /** Players realistic movement applies to: alive, in survival or adventure mode. */
    public static boolean applies(ServerPlayer player) {
        return enabled() && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    /** Works on both sides: on the client it holds what the server last synced. */
    public static MovementData get(Player player) {
        return player.getData(MovementRegistries.DATA);
    }

    public static void setStrengthLevelSource(ToIntFunction<ServerPlayer> source) {
        strengthLevel = source;
    }

    /** Extra max carry weight from gear (phase 3: artifacts on the belt), in kg. */
    public static void setExtraCarrySource(ToDoubleFunction<ServerPlayer> source) {
        extraCarry = source;
    }

    public static float maxCarry(ServerPlayer player) {
        float base = CarryWeight.maxCarry(strengthLevel.applyAsInt(player), ZoneConfig.CARRY_BASE_KG.get(), ZoneConfig.CARRY_MAX_STRENGTH_KG.get());
        return Math.max(1f, base + (float) extraCarry.applyAsDouble(player));
    }

    public static MovementRules.LoadTuning loadTuning() {
        return new MovementRules.LoadTuning(ZoneConfig.LOAD_COMFORT.get(), ZoneConfig.LOAD_HEAVY_SLOWDOWN.get(),
                ZoneConfig.OVERLOAD_SLOWDOWN.get(), ZoneConfig.OVERLOAD_MAX_SLOWDOWN.get(), ZoneConfig.OVERLOAD_LIMIT.get());
    }

    /** Sprinting is blocked while overloaded or leaning. */
    public static boolean sprintBlocked(ServerPlayer player) {
        if (!applies(player)) {
            return false;
        }
        MovementData d = get(player);
        return d.has(MovementData.FLAG_OVERLOADED) || d.lean() != 0;
    }

    /** Thirst multiplier from the load (survival uses it: heavy loads make you thirsty). */
    public static double thirstMultiplier(ServerPlayer player) {
        return applies(player) && get(player).has(MovementData.FLAG_HEAVY) ? ZoneConfig.HEAVY_THIRST_MULT.get() : 1.0;
    }

    /**
     * Where the player's eyes really are while leaning: the eye position moved sideways, already stopped by
     * walls. Weapons (phase 5) cast their rays from here.
     */
    public static Vec3 eyePosition(ServerPlayer player) {
        float offset = get(player).leanOffset;
        Vec3 eye = player.getEyePosition();
        return offset == 0f ? eye : eye.add(MovementRules.rightOf(player.getYRot()).scale(offset));
    }

    /** Lean progress, -1 (full left) to 1 (full right). */
    public static float leanProgress(ServerPlayer player) {
        return get(player).leanProgress;
    }

    // ---- Intents ----

    /** A lean request from the client. Validated every tick; spam beyond a few packets a second is dropped. */
    public static void handleLean(ServerPlayer player, int direction) {
        MovementData d = get(player);
        int dir = Math.clamp(direction, -1, 1);
        long now = player.level().getGameTime();
        if (now - d.leanWindowStart >= LEAN_WINDOW_TICKS || now < d.leanWindowStart) {
            d.leanWindowStart = now;
            d.leanPackets = 0;
        }
        d.leanPackets++;
        if (dir != 0 && d.leanPackets > LEAN_PACKETS_PER_WINDOW) {
            return;
        }
        d.requestedLean = dir;
    }

    // ---- Tick ----

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /** One movement tick. Public so GameTests can run it on a fake player. */
    public static void tick(ServerPlayer player) {
        MovementData d = get(player);
        if (!applies(player) || !DifficultyProfiles.isLoaded()) {
            clearModifiers(player);
            d.leanProgress = 0f;
            d.leanOffset = 0f;
            d.setLean(0);
            d.setFlags(0);
            if (enabled() && player.tickCount % WEIGHT_INTERVAL == 0) {
                refreshWeight(player);
            }
            syncIfDirty(player, d);
            return;
        }
        if (player.tickCount % WEIGHT_INTERVAL == 0) {
            refreshWeight(player);
        }
        MovementRules.LoadTuning lt = loadTuning();
        float load = d.load();
        boolean overloaded = MovementRules.overloaded(load);
        int flags = MovementData.FLAG_ACTIVE;
        if (MovementRules.heavy(load, lt)) {
            flags |= MovementData.FLAG_HEAVY;
        }
        if (overloaded) {
            flags |= MovementData.FLAG_OVERLOADED;
        }
        d.setFlags(flags);

        // Lean: the client asks, the server decides.
        int lean = ZoneConfig.LEAN_ENABLED.get() && canLean(player) ? d.requestedLean : 0;
        d.setLean(lean);
        d.leanProgress = MovementRules.leanStep(d.leanProgress, lean, ZoneConfig.LEAN_TICKS.get());
        d.leanOffset = leanOffset(player, d.leanProgress, ZoneConfig.LEAN_DISTANCE.get());

        if ((overloaded || lean != 0) && player.isSprinting()) {
            player.setSprinting(false);
        }

        setModifier(player, Attributes.MOVEMENT_SPEED, CARRY_SLOW_ID, -MovementRules.loadSlowdown(load, lt), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        setModifier(player, Attributes.MOVEMENT_SPEED, LEAN_SLOW_ID, -ZoneConfig.LEAN_SLOWDOWN.get() * Math.abs(d.leanProgress), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        double jump = ZoneConfig.JUMP_STRENGTH_MULT.get() * (overloaded ? ZoneConfig.OVERLOAD_JUMP_MULT.get() : 1.0);
        setModifier(player, Attributes.JUMP_STRENGTH, JUMP_ID, jump - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        MinecraftServer server = player.level().getServer();
        double fall = MovementRules.fallDamageMult(DifficultyService.value(server, DifficultyLever.FALL_DAMAGE_MULT), load,
                lt.comfort(), ZoneConfig.LOAD_FALL_DAMAGE_EXTRA.get());
        setModifier(player, Attributes.FALL_DAMAGE_MULTIPLIER, FALL_MULT_ID, fall - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        setModifier(player, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_ID, ZoneConfig.SAFE_FALL_DISTANCE.get() - VANILLA_SAFE_FALL, AttributeModifier.Operation.ADD_VALUE);
        syncIfDirty(player, d);
    }

    /** Works out the carried and max weight now (normally every few ticks). Public for GameTests. */
    public static void refreshWeight(ServerPlayer player) {
        MovementData d = get(player);
        d.setWeights(CarryWeight.inventoryWeight(player.getInventory(), MovementSettings.fromConfig()), maxCarry(player));
    }

    /** Leaning isn't possible while swimming, flying with wings, riding, climbing, crawling or asleep. */
    public static boolean canLean(Player player) {
        return player.isAlive() && !player.isPassenger() && !player.isSwimming() && !player.isFallFlying()
                && !player.isSleeping() && !player.onClimbable() && !player.isVisuallyCrawling() && !player.isSpectator();
    }

    /** Sideways eye offset (blocks, + = right) for this lean progress; walls stop it short. Both sides use it. */
    public static float leanOffset(Player player, float progress, double distance) {
        if (progress == 0f) {
            return 0f;
        }
        double wanted = Math.abs(progress) * distance;
        float side = Math.signum(progress);
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(MovementRules.rightOf(player.getYRot()).scale(side * (wanted + MovementRules.LEAN_WALL_MARGIN)));
        HitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double clear = hit.getType() == HitResult.Type.MISS ? wanted + MovementRules.LEAN_WALL_MARGIN : hit.getLocation().distanceTo(eye);
        return (float) (side * MovementRules.clampLean(wanted, clear));
    }

    private static void setModifier(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst == null) {
            return;
        }
        if (Math.abs(amount) < 1e-4) {
            inst.removeModifier(id);
            return;
        }
        AttributeModifier current = inst.getModifier(id);
        if (current == null || Math.abs(current.amount() - amount) > 1e-4 || current.operation() != op) {
            inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    private static void clearModifiers(ServerPlayer player) {
        remove(player, Attributes.MOVEMENT_SPEED, CARRY_SLOW_ID);
        remove(player, Attributes.MOVEMENT_SPEED, LEAN_SLOW_ID);
        remove(player, Attributes.JUMP_STRENGTH, JUMP_ID);
        remove(player, Attributes.FALL_DAMAGE_MULTIPLIER, FALL_MULT_ID);
        remove(player, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_ID);
    }

    private static void remove(ServerPlayer player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance inst = player.getAttribute(attribute);
        if (inst != null) {
            inst.removeModifier(id);
        }
    }

    private static void syncIfDirty(ServerPlayer player, MovementData d) {
        if (d.syncCooldown > 0) {
            d.syncCooldown--;
        }
        if (d.dirty && d.syncCooldown == 0) {
            d.dirty = false;
            d.syncCooldown = SYNC_INTERVAL;
            player.syncData(MovementRegistries.DATA);
        }
    }

    // ---- Settings sync ----

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ZoneSend.toPlayer(player, new MovementSettingsPayload(MovementSettings.fromConfig()));
        }
    }

    /** the_zone.toml changed while a world runs: send the new settings to everyone. */
    public static void onConfigReloaded() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> {
                MovementSettingsPayload payload = new MovementSettingsPayload(MovementSettings.fromConfig());
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    ZoneSend.toPlayer(player, payload);
                }
            });
        }
    }
}
