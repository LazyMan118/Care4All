package gr.care4all.app.data.remote;

import android.os.Build;

/** Πού βρίσκει το κινητό τον υπολογιστή όπου τρέχουν ο server και οι emulators του Firebase. */
public final class DevelopmentHost {

    public static final int AUTH_PORT = 9099;
    public static final int FIRESTORE_PORT = 8080;
    public static final int SERVER_PORT = 8085;

    private DevelopmentHost() {
    }

    /**
     * Για τον Android Emulator ο υπολογιστής έχει την ειδική διεύθυνση 10.0.2.2. Ένα πραγματικό
     * κινητό με καλώδιο USB τον βρίσκει στη δική του 127.0.0.1, αφού εκτελεστεί το «adb reverse».
     */
    public static String find() {
        boolean androidEmulator =
                Build.HARDWARE.equals("ranchu") || Build.HARDWARE.equals("goldfish");
        return androidEmulator ? "10.0.2.2" : "127.0.0.1";
    }
}
