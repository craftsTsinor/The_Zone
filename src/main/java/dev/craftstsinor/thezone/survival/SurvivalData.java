package dev.craftstsinor.thezone.survival;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * One player's survival meters, stored as a player attachment and synced to that player only.
 * All meters run 0 to 100. Hunger and thirst: 100 = full, 0 = starving or dehydrated.
 * Stamina: 100 = rested. Fatigue and radiation: 0 = none, 100 = worst.
 */
public final class SurvivalData {
    public static final float MAX = 100f;
    public static final int MAX_BLEEDING = 3;

    /** Conditions the server works out with its own config, so the client HUD shows exactly what applies. */
    public static final int FLAG_DEHYDRATED = 1;
    public static final int FLAG_SEVERELY_DEHYDRATED = 2;
    public static final int FLAG_FATIGUE_HIGH = 4;
    public static final int FLAG_RADIATION_HURTS = 8;
    public static final int FLAG_STARVING = 16;
    public static final int FLAG_FATIGUE_BLUR = 32;
    /** The server runs the Zone meters for this player (survival enabled in its config). */
    public static final int FLAG_ACTIVE = 64;

    public static final MapCodec<SurvivalData> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                    com.mojang.serialization.Codec.FLOAT.optionalFieldOf("stamina", MAX).forGetter(d -> d.stamina),
                    com.mojang.serialization.Codec.FLOAT.optionalFieldOf("fatigue", 0f).forGetter(d -> d.fatigue),
                    com.mojang.serialization.Codec.FLOAT.optionalFieldOf("hunger", MAX).forGetter(d -> d.hunger),
                    com.mojang.serialization.Codec.FLOAT.optionalFieldOf("thirst", MAX).forGetter(d -> d.thirst),
                    com.mojang.serialization.Codec.FLOAT.optionalFieldOf("radiation", 0f).forGetter(d -> d.radiation),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("bleeding", 0).forGetter(d -> d.bleeding),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("bleed_ticks", 0).forGetter(d -> d.bleedTicks),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("blur_ticks", 0).forGetter(d -> d.blurTicks),
                    com.mojang.serialization.Codec.BOOL.optionalFieldOf("exhausted", false).forGetter(d -> d.exhausted))
            .apply(i, SurvivalData::new));

    /** What the client needs for the HUD and sprint blocking. Timers stay on the server. */
    public static final StreamCodec<ByteBuf, SurvivalData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SurvivalData decode(ByteBuf buf) {
            SurvivalData d = new SurvivalData();
            d.stamina = ByteBufCodecs.FLOAT.decode(buf);
            d.fatigue = ByteBufCodecs.FLOAT.decode(buf);
            d.hunger = ByteBufCodecs.FLOAT.decode(buf);
            d.thirst = ByteBufCodecs.FLOAT.decode(buf);
            d.radiation = ByteBufCodecs.FLOAT.decode(buf);
            d.bleeding = ByteBufCodecs.VAR_INT.decode(buf);
            d.blurTicks = ByteBufCodecs.VAR_INT.decode(buf);
            d.exhausted = ByteBufCodecs.BOOL.decode(buf);
            d.flags = ByteBufCodecs.VAR_INT.decode(buf);
            return d;
        }

        @Override
        public void encode(ByteBuf buf, SurvivalData d) {
            ByteBufCodecs.FLOAT.encode(buf, d.stamina);
            ByteBufCodecs.FLOAT.encode(buf, d.fatigue);
            ByteBufCodecs.FLOAT.encode(buf, d.hunger);
            ByteBufCodecs.FLOAT.encode(buf, d.thirst);
            ByteBufCodecs.FLOAT.encode(buf, d.radiation);
            ByteBufCodecs.VAR_INT.encode(buf, d.bleeding);
            ByteBufCodecs.VAR_INT.encode(buf, d.blurTicks);
            ByteBufCodecs.BOOL.encode(buf, d.exhausted);
            ByteBufCodecs.VAR_INT.encode(buf, d.flags);
        }
    };

    private float stamina = MAX;
    private float fatigue;
    private float hunger = MAX;
    private float thirst = MAX;
    private float radiation;
    private int bleeding;
    /** Ticks since bleeding last started or worsened (for light bleeding that clots on its own). */
    private int bleedTicks;
    /** Ticks of drink-induced blurred vision left. */
    private int blurTicks;
    /** Ran out of stamina; can't sprint until it recovers to the configured level. */
    private boolean exhausted;
    /** FLAG_* bits, recomputed every server tick; not saved. */
    private int flags;

    // Server-only timers, not saved: damage cadence.
    int starveTimer;
    int thirstTimer;
    int bleedTimer;
    int radiationTimer;
    int syncCooldown;
    double lastX = Double.NaN;
    double lastZ = Double.NaN;
    boolean dirty = true;

    public SurvivalData() {
    }

    private SurvivalData(float stamina, float fatigue, float hunger, float thirst, float radiation, int bleeding,
                         int bleedTicks, int blurTicks, boolean exhausted) {
        this.stamina = clamp(stamina);
        this.fatigue = clamp(fatigue);
        this.hunger = clamp(hunger);
        this.thirst = clamp(thirst);
        this.radiation = clamp(radiation);
        this.bleeding = Math.clamp(bleeding, 0, MAX_BLEEDING);
        this.bleedTicks = Math.max(0, bleedTicks);
        this.blurTicks = Math.max(0, blurTicks);
        this.exhausted = exhausted;
    }

    private static float clamp(float v) {
        return Float.isNaN(v) ? 0f : Math.clamp(v, 0f, MAX);
    }

    public float stamina() {
        return stamina;
    }

    public float fatigue() {
        return fatigue;
    }

    public float hunger() {
        return hunger;
    }

    public float thirst() {
        return thirst;
    }

    public float radiation() {
        return radiation;
    }

    public int bleeding() {
        return bleeding;
    }

    public int bleedTicks() {
        return bleedTicks;
    }

    public int blurTicks() {
        return blurTicks;
    }

    public boolean exhausted() {
        return exhausted;
    }

    public void setStamina(float v) {
        float n = clamp(v);
        if (n != stamina) {
            stamina = n;
            dirty = true;
        }
    }

    public void setFatigue(float v) {
        float n = clamp(v);
        if (n != fatigue) {
            fatigue = n;
            dirty = true;
        }
    }

    public void setHunger(float v) {
        float n = clamp(v);
        if (n != hunger) {
            hunger = n;
            dirty = true;
        }
    }

    public void setThirst(float v) {
        float n = clamp(v);
        if (n != thirst) {
            thirst = n;
            dirty = true;
        }
    }

    public void setRadiation(float v) {
        float n = clamp(v);
        if (n != radiation) {
            radiation = n;
            dirty = true;
        }
    }

    public void setBleeding(int level) {
        int n = Math.clamp(level, 0, MAX_BLEEDING);
        if (n != bleeding) {
            bleeding = n;
            dirty = true;
        }
        bleedTicks = 0;
    }

    void tickBleedAge() {
        bleedTicks++;
    }

    public void setBlurTicks(int ticks) {
        int n = Math.max(0, ticks);
        // Only sync when blur starts or ends; the client counts down on its own.
        if ((n > 0) != (blurTicks > 0) || n > blurTicks) {
            dirty = true;
        }
        blurTicks = n;
    }

    public int flags() {
        return flags;
    }

    public boolean has(int flag) {
        return (flags & flag) != 0;
    }

    public void setFlags(int f) {
        if (f != flags) {
            flags = f;
            dirty = true;
        }
    }

    public void setExhausted(boolean v) {
        if (v != exhausted) {
            exhausted = v;
            dirty = true;
        }
    }

    /** Client side: counts drink blur down between syncs. */
    public void clientTick() {
        if (blurTicks > 0) {
            blurTicks--;
        }
    }

    public void copyFrom(SurvivalData o) {
        stamina = o.stamina;
        fatigue = o.fatigue;
        hunger = o.hunger;
        thirst = o.thirst;
        radiation = o.radiation;
        bleeding = o.bleeding;
        bleedTicks = o.bleedTicks;
        blurTicks = o.blurTicks;
        exhausted = o.exhausted;
        flags = o.flags;
        dirty = true;
    }
}
