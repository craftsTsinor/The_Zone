package dev.craftstsinor.thezone.anomalies;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * A thrown bolt. Flying through an anomaly's trigger radius sets the anomaly off (see {@link AnomalyEffects#triggers}),
 * so you can clear a path safely. Where it lands it drops as an item you can pick up again.
 */
public class BoltEntity extends ThrowableItemProjectile {
    public BoltEntity(EntityType<? extends BoltEntity> type, Level level) {
        super(type, level);
    }

    public BoltEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(AnomalyRegistries.BOLT_ENTITY.get(), owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return AnomalyRegistries.BOLT.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level && !isRemoved()) {
            ItemStack drop = getItem().copyWithCount(1);
            if (!drop.isEmpty()) {
                spawnAtLocation(level, drop);
            }
            discard();
        }
    }
}
