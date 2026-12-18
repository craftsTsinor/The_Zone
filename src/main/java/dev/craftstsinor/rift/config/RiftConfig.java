package dev.craftstsinor.rift.config;

import dev.craftstsinor.rift.difficulty.DifficultyLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The single Rift config file ({@code config/rift.toml}). One section per system, each with an
 * enable toggle where the system can be switched off, plus its tuning values. Gameplay balance
 * numbers do NOT live here: they live in the difficulty profiles (data/rift/difficulty/*.json).
 */
public final class RiftConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // [difficulty]
    public static final ModConfigSpec.EnumValue<DifficultyLevel> DEFAULT_DIFFICULTY;
    public static final ModConfigSpec.BooleanValue ASK_DIFFICULTY_ON_FIRST_JOIN;
    public static final ModConfigSpec.LongValue DIFFICULTY_CHANGE_COOLDOWN_TICKS;
    public static final ModConfigSpec.BooleanValue DIFFICULTY_OPS_ONLY_ON_SERVERS;

    // [combat]
    public static final ModConfigSpec.DoubleValue COMBAT_ALERT_RADIUS;
    public static final ModConfigSpec.IntValue COMBAT_MEMORY_TICKS;

    // [client]
    public static final ModConfigSpec.BooleanValue SHOW_PAUSE_MENU_DIFFICULTY_BUTTON;

    static {
        BUILDER.push("difficulty");
        DEFAULT_DIFFICULTY = BUILDER
                .comment("Difficulty used for new worlds until a player chooses one (and on dedicated servers if nobody chooses).")
                .translation("rift.config.difficulty.default")
                .defineEnum("default", DifficultyLevel.DRIFTER);
        ASK_DIFFICULTY_ON_FIRST_JOIN = BUILDER
                .comment("Open the difficulty choice screen the first time the world owner (or an operator) joins a new world.")
                .translation("rift.config.difficulty.ask_on_first_join")
                .define("askOnFirstJoin", true);
        DIFFICULTY_CHANGE_COOLDOWN_TICKS = BUILDER
                .comment("Ticks between two difficulty changes. 24000 = one in-game day.")
                .translation("rift.config.difficulty.cooldown")
                .defineInRange("changeCooldownTicks", 24000L, 0L, 24000L * 30);
        DIFFICULTY_OPS_ONLY_ON_SERVERS = BUILDER
                .comment("On multiplayer servers, only operators may change the difficulty. In single player the world owner always can.")
                .translation("rift.config.difficulty.ops_only")
                .define("opsOnlyOnServers", true);
        BUILDER.pop();

        BUILDER.push("combat");
        COMBAT_ALERT_RADIUS = BUILDER
                .comment("A player counts as 'in combat' while any hostile within this many blocks is targeting them.")
                .translation("rift.config.combat.alert_radius")
                .defineInRange("alertRadius", 48.0, 4.0, 256.0);
        COMBAT_MEMORY_TICKS = BUILDER
                .comment("A player also counts as 'in combat' for this many ticks after taking damage from a living attacker.")
                .translation("rift.config.combat.memory_ticks")
                .defineInRange("memoryTicks", 200, 0, 20 * 60 * 5);
        BUILDER.pop();

        BUILDER.push("client");
        SHOW_PAUSE_MENU_DIFFICULTY_BUTTON = BUILDER
                .comment("Show the Rift difficulty button in the pause menu.")
                .translation("rift.config.client.pause_button")
                .define("pauseMenuDifficultyButton", true);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static final String FILE_NAME = "rift.toml";

    private RiftConfig() {
    }
}
