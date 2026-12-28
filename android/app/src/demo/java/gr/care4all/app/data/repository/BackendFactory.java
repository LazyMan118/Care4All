package gr.care4all.app.data.repository;

import android.content.Context;

/** Έκδοση demo: λειτουργεί μόνη της, χωρίς λογαριασμό, κλειδιά ή σύνδεση. */
final class BackendFactory {

    private BackendFactory() {
    }

    /** @param context το χρειάζεται μόνο η online, για το Firebase */
    static Backend create(Context context, Device device, SettingsRepository settings) {
        return new DemoBackend(device, settings);
    }
}
