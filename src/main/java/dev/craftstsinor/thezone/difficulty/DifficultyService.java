package dev.craftstsinor.thezone.difficulty;

import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.core.CombatTracker;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.net.DifficultySyncPayload;
import dev.craftstsinor.thezone.net.OpenDifficultyChoicePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.entity.player.PermissionsChangedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import dev.craftstsinor.thezone.net.ZoneSend;

/** Server-side entry point for everything difficulty: reading the active profile and changing levels. */
@EventBusSubscriber(modid = TheZone.MODID)
public final class DifficultyService {
    private DifficultyService() {
    }

    /** The active profile for this world. Every system reads its numbers through here. */
    public static DifficultyProfile profile(MinecraftServer server) {
        return DifficultyProfiles.get(DifficultyState.get(server).current());
    }

    public static double value(MinecraftServer server, DifficultyLever lever) {
        return profile(server).get(lever);
    }

    public static boolean mayChange(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server.isSingleplayerOwner(player.nameAndId())) {
            return true;
        }
        return !ZoneConfig.DIFFICULTY_OPS_ONLY_ON_SERVERS.get()
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static DifficultyRules.Result tryChange(ServerPlayer player, DifficultyLevel requested) {
        MinecraftServer server = player.level().getServer();
        DifficultyState state = DifficultyState.get(server);
        long now = server.overworld().getGameTime();
        DifficultyRules.Result result = DifficultyRules.check(state.current(), requested, mayChange(player),
                CombatTracker.isInCombatNearby(player), state.lastChangeTick(), now, ZoneConfig.DIFFICULTY_CHANGE_COOLDOWN_TICKS.get());
        if (result == DifficultyRules.Result.OK) {
            DifficultyLevel old = state.current();
            state.change(requested, now);
            Component msg = Component.translatable(requested.isHarderThan(old) ? "the_zone.difficulty.raised" : "the_zone.difficulty.lowered",
                    requested.displayName(), player.getDisplayName());
            server.getPlayerList().broadcastSystemMessage(msg, false);
            syncAll(server);
        }
        return result;
    }

    public static void handleRequest(ServerPlayer player, DifficultyLevel requested, boolean initialChoice) {
        MinecraftServer server = player.level().getServer();
        DifficultyState state = DifficultyState.get(server);
        if (!RequestLimiter.allow(player)) {
            return;
        }
        if (initialChoice) {
            if (state.chosen()) {
                player.sendSystemMessage(Component.translatable("the_zone.difficulty.error.already_chosen", state.current().displayName()), false);
                ZoneSend.toPlayer(player, syncPayloadFor(player));
                return;
            }
            if (mayChange(player)) {
                if (CombatTracker.isInCombatNearby(player)) {
                    player.sendSystemMessage(failureMessage(DifficultyRules.Result.IN_COMBAT, state, server), true);
                    return;
                }
                // More than a few minutes of world time means someone already played on the default level.
                state.choose(requested, server.overworld().getGameTime() > 20 * 60 * 5);
                server.getPlayerList().broadcastSystemMessage(
                        Component.translatable("the_zone.difficulty.chosen", requested.displayName()), false);
                syncAll(server);
            }
            return;
        }
        DifficultyRules.Result result = tryChange(player, requested);
        if (result != DifficultyRules.Result.OK) {
            player.sendSystemMessage(failureMessage(result, state, server), true);
        }
    }

    private static Component failureMessage(DifficultyRules.Result result, DifficultyState state, MinecraftServer server) {
        return switch (result) {
            case IN_COMBAT -> Component.translatable("the_zone.difficulty.error.combat");
            case COOLDOWN -> {
                long ticks = DifficultyRules.cooldownRemaining(state.lastChangeTick(), server.overworld().getGameTime(),
                        ZoneConfig.DIFFICULTY_CHANGE_COOLDOWN_TICKS.get());
                long minutes = Math.max(1, (ticks + 1199) / 1200);
                yield Component.translatable("the_zone.difficulty.error.cooldown", minutes);
            }
            case NO_PERMISSION -> Component.translatable("the_zone.difficulty.error.permission");
            case SAME_LEVEL -> Component.translatable("the_zone.difficulty.error.same");
            case OK -> Component.empty();
        };
    }

    public static DifficultySyncPayload syncPayloadFor(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        DifficultyState state = DifficultyState.get(server);
        long end = state.lastChangeTick() == DifficultyState.NEVER ? 0
                : state.lastChangeTick() + ZoneConfig.DIFFICULTY_CHANGE_COOLDOWN_TICKS.get();
        return new DifficultySyncPayload(state.current(), state.lowestUsed(), state.chosen(), mayChange(player), end);
    }

    public static void syncAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ZoneSend.toPlayer(player, syncPayloadFor(player));
        }
    }

    @SubscribeEvent
    static void onReload(AddServerReloadListenersEvent event) {
        event.addListener(DifficultyProfiles.ID, new DifficultyProfiles());
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ZoneSend.toPlayer(player, syncPayloadFor(player));
            DifficultyState state = DifficultyState.get(player.level().getServer());
            if (!state.chosen() && ZoneConfig.ASK_DIFFICULTY_ON_FIRST_JOIN.get() && mayChange(player)) {
                ZoneSend.toPlayer(player, OpenDifficultyChoicePayload.INSTANCE);
            }
        }
    }

    @SubscribeEvent
    static void onPermissionsChanged(PermissionsChangedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Runs before the new permission level is applied, so sync on the next tick.
            player.level().getServer().execute(() -> ZoneSend.toPlayer(player, syncPayloadFor(player)));
        }
    }

    /** Called when the_zone.toml is edited while a world is running (permission rule or cooldown may have changed). */
    public static void onConfigReloaded() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> syncAll(server));
        }
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatTracker.clear(player);
            RequestLimiter.clear(player);
        }
    }
}
