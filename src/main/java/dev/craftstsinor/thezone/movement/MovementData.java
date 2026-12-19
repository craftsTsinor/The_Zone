package dev.craftstsinor.thezone.movement;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A player's movement state: carried weight, max carry weight, load flags and lean direction.
 * Worked out by the server every few ticks (nothing is saved) and synced to the player and to everyone who
 * can see them (others need the lean to draw it).
 */
public final class MovementData {
    /** Load above the comfortable level: slower, thirstier, louder. */
    public static final int FLAG_HEAVY = 1;
    /** Above max carry weight: much slower, no sprinting, low jump. */
    public static final int FLAG_OVERLOADED = 2;
    /** The server runs Zone movement for this player (enabled, survival or adventure mode). */
    public static final int FLAG_ACTIVE = 4;

    public static final StreamCodec<ByteBuf, MovementData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public MovementData decode(ByteBuf buf) {
            MovementData d = new MovementData();
            d.carried = ByteBufCodecs.FLOAT.decode(buf);
            d.maxCarry = ByteBufCodecs.FLOAT.decode(buf);
            d.flags = ByteBufCodecs.VAR_INT.decode(buf);
            d.lean = ByteBufCodecs.VAR_INT.decode(buf);
            return d;
        }

        @Override
        public void encode(ByteBuf buf, MovementData d) {
            ByteBufCodecs.FLOAT.encode(buf, d.carried);
            ByteBufCodecs.FLOAT.encode(buf, d.maxCarry);
            ByteBufCodecs.VAR_INT.encode(buf, d.flags);
            ByteBufCodecs.VAR_INT.encode(buf, d.lean);
        }
    };

    private float carried;
    private float maxCarry = 30f;
    private int flags;
    /** -1 lean left, 0 upright, 1 lean right (the server-approved target). */
    private int lean;

    // Server only.
    /** Requested lean from the last client packet. */
    int requestedLean;
    /** -1..1, moves toward the approved lean over the configured ticks. */
    float leanProgress;
    /** Sideways eye offset (blocks, + = right) after walls are taken into account. */
    float leanOffset;
    long leanWindowStart = Long.MIN_VALUE / 2;
    int leanPackets;
    int syncCooldown;
    boolean dirty = true;

    public float carried() {
        return carried;
    }

    public float maxCarry() {
        return maxCarry;
    }

    public int flags() {
        return flags;
    }

    public boolean has(int flag) {
        return (flags & flag) != 0;
    }

    public int lean() {
        return lean;
    }

    /** Load as a fraction of max carry weight (1 = exactly at the limit). */
    public float load() {
        return maxCarry <= 0 ? 0f : carried / maxCarry;
    }

    void setWeights(float carried, float maxCarry) {
        // Round to 10 g so tiny changes (none possible today, but keep packets quiet) don't resync.
        float c = Math.round(carried * 100f) / 100f;
        float m = Math.round(maxCarry * 100f) / 100f;
        if (c != this.carried || m != this.maxCarry) {
            this.carried = c;
            this.maxCarry = m;
            dirty = true;
        }
    }

    void setFlags(int flags) {
        if (flags != this.flags) {
            this.flags = flags;
            dirty = true;
        }
    }

    void setLean(int lean) {
        if (lean != this.lean) {
            this.lean = lean;
            dirty = true;
        }
    }
}
