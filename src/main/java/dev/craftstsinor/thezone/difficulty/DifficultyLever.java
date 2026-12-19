package dev.craftstsinor.thezone.difficulty;

/**
 * Every tunable number that changes with difficulty. Each profile JSON must define all of them;
 * a missing or unknown lever fails loading with a clear error. Systems read values only through
 * {@link DifficultyProfile#get(DifficultyLever)}.
 */
public enum DifficultyLever {
    // Enemies
    ENEMY_ACCURACY("enemy_accuracy", 0, 1),
    ENEMY_REACTION_TICKS("enemy_reaction_ticks", 0, 200),
    DAMAGE_TO_PLAYER_MULT("damage_to_player_mult", 0, 10),
    DAMAGE_FROM_PLAYER_MULT("damage_from_player_mult", 0, 10),
    AI_AGGRESSION("ai_aggression", 0, 1),
    AI_TACTICS("ai_tactics", 0, 1),
    MUTANT_DENSITY_MULT("mutant_density_mult", 0, 10),
    MUTANT_SPEED_MULT("mutant_speed_mult", 0, 5),
    // Economy and loot
    LOOT_QUANTITY_MULT("loot_quantity_mult", 0, 10),
    STASH_QUANTITY_MULT("stash_quantity_mult", 0, 10),
    TRADER_PRICE_MULT("trader_price_mult", 0, 10),
    FUEL_PRICE_MULT("fuel_price_mult", 0, 10),
    FUEL_REFILL_RATE_MULT("fuel_refill_rate_mult", 0, 10),
    // Survival
    HUNGER_RATE_MULT("hunger_rate_mult", 0, 10),
    THIRST_RATE_MULT("thirst_rate_mult", 0, 10),
    FATIGUE_RATE_MULT("fatigue_rate_mult", 0, 10),
    RADIATION_RATE_MULT("radiation_rate_mult", 0, 10),
    // Movement
    FALL_DAMAGE_MULT("fall_damage_mult", 0, 10),
    // Gear and world
    JAM_CHANCE_MULT("jam_chance_mult", 0, 10),
    EMISSION_WARNING_SECONDS("emission_warning_seconds", 0, 1200),
    // Anomalies
    ANOMALY_DAMAGE_MULT("anomaly_damage_mult", 0, 10),
    ARTIFACT_SPAWN_MULT("artifact_spawn_mult", 0, 10),
    // Fitness
    STRENGTH_GAIN_MULT("strength_gain_mult", 0, 10),
    STRENGTH_DECAY_MULT("strength_decay_mult", 0, 10);

    private final String key;
    private final double min;
    private final double max;

    DifficultyLever(String key, double min, double max) {
        this.key = key;
        this.min = min;
        this.max = max;
    }

    public String key() {
        return key;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public static DifficultyLever byKey(String key) {
        for (DifficultyLever lever : values()) {
            if (lever.key.equals(key)) {
                return lever;
            }
        }
        return null;
    }
}
