package dev.craftstsinor.thezone.pda;

/** Lets common code ask the client to open the PDA without loading client classes on a server. */
public final class PdaClientBridge {
    private static Runnable opener = () -> { };

    private PdaClientBridge() {
    }

    public static void setOpener(Runnable r) {
        opener = r;
    }

    static void open() {
        opener.run();
    }
}
