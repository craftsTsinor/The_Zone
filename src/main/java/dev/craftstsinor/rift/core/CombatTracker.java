package dev.craftstsinor.rift.core;

import dev.craftstsinor.rift.config.RiftConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Answers "is this player in combat?": a hostile nearby is targeting them, or a living attacker
 * hurt them recently. Later phases (NPC squads, soldiers) feed into the same check.
 */
@EventBusSubscriber(modid = Rift.MODID)
public final class CombatTracker {
    private static final Map<UUID, Long> LAST_HURT_BY_LIVING = new ConcurrentHashMap<>();

    private CombatTracker() {
    }

    public static boolean isInCombat(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long lastHurt = LAST_HURT_BY_LIVING.get(player.getUUID());
        if (lastHurt != null && now - lastHurt <= RiftConfig.COMBAT_MEMORY_TICKS.get()) {
            return true;
        }
        double r = RiftConfig.COMBAT_ALERT_RADIUS.get();
        AABB box = player.getBoundingBox().inflate(r);
        return !player.level().getEntitiesOfClass(Mob.class, box,
                mob -> mob.isAlive() && mob.getTarget() == player && mob.distanceToSqr(player) <= r * r).isEmpty();
    }

    public static void markHurt(ServerPlayer player) {
        LAST_HURT_BY_LIVING.put(player.getUUID(), player.level().getGameTime());
    }

    public static void clear(ServerPlayer player) {
        LAST_HURT_BY_LIVING.remove(player.getUUID());
    }

    @SubscribeEvent
    static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != player) {
            markHurt(player);
        }
    }
}
