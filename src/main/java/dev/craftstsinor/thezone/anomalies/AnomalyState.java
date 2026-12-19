package dev.craftstsinor.thezone.anomalies;

/** Life cycle of one anomaly: quiet, charging after something set it off, then spent for a while. */
public enum AnomalyState {
    IDLE,
    WINDUP,
    COOLDOWN;

    static AnomalyState byOrdinal(int i) {
        AnomalyState[] v = values();
        return i >= 0 && i < v.length ? v[i] : IDLE;
    }
}
