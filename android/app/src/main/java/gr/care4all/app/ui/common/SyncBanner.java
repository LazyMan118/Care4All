package gr.care4all.app.ui.common;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.lifecycle.LifecycleOwner;

import gr.care4all.app.R;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.data.repository.SyncStatus;

/** Λέει στον χρήστη πότε βλέπει αποθηκευμένα στοιχεία και από πότε είναι (view_sync_banner). */
public final class SyncBanner {

    private SyncBanner() {
    }

    /** Παρακολουθεί τη σύνδεση όσο ζει η οθόνη. Στην έκδοση demo δεν εμφανίζεται ποτέ. */
    public static void setUp(LifecycleOwner owner, TextView banner) {
        RepositoryProvider.getSyncStatus().observe(owner, status -> {
            boolean upToDate = status.state == SyncStatus.State.UP_TO_DATE;
            banner.setVisibility(upToDate ? View.GONE : View.VISIBLE);
            banner.setText(upToDate ? "" : describe(banner.getContext(), status));
        });
    }

    private static String describe(Context context, SyncStatus status) {
        boolean connecting = status.state == SyncStatus.State.CONNECTING;
        if (status.lastUpdate == null) {
            return context.getString(
                    connecting ? R.string.sync_connecting_first : R.string.sync_offline_first);
        }
        return context.getString(connecting ? R.string.sync_connecting : R.string.sync_offline,
                context.getString(R.string.date_at_time,
                        Formatters.date(status.lastUpdate.toLocalDate()),
                        Formatters.time(status.lastUpdate.toLocalTime())));
    }
}
