package gr.care4all.app.ui.common;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.Consumer;

import gr.care4all.app.R;

/**
 * Το παράθυρο ημερολογίου, από σήμερα και μετά. Το μοιράζονται οι οθόνες C05 και C09.
 * Το MaterialDatePicker μετρά σε χιλιοστά του δευτερολέπτου UTC, ενώ η εφαρμογή σε LocalDate.
 */
public final class FutureDatePicker {

    private static final String TAG = "date_picker";

    private FutureDatePicker() {
    }

    public static void show(FragmentManager manager, LocalDate today, LocalDate selected,
                            Consumer<LocalDate> onDatePicked) {
        if (manager.findFragmentByTag(TAG) != null) {
            return;
        }
        CalendarConstraints fromToday = new CalendarConstraints.Builder()
                .setStart(toUtcMillis(today))
                .setValidator(DateValidatorPointForward.from(toUtcMillis(today)))
                .build();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.filters_pick_date)
                .setSelection(toUtcMillis(selected))
                .setCalendarConstraints(fromToday)
                .build();
        listen(picker, onDatePicked);
        picker.show(manager, TAG);
    }

    /**
     * Μετά από περιστροφή το Android ξανανοίγει μόνο του το ημερολόγιο, αλλά χωρίς τον listener,
     * γιατί ανήκε στην παλιά Activity. Καλείται στην onCreate για να συνδεθεί ξανά.
     */
    @SuppressWarnings("unchecked")
    public static void reconnect(FragmentManager manager, Consumer<LocalDate> onDatePicked) {
        Fragment picker = manager.findFragmentByTag(TAG);
        if (picker != null) {
            listen((MaterialDatePicker<Long>) picker, onDatePicked);
        }
    }

    private static void listen(MaterialDatePicker<Long> picker, Consumer<LocalDate> onDatePicked) {
        picker.addOnPositiveButtonClickListener(millis -> onDatePicked.accept(
                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()));
    }

    private static long toUtcMillis(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }
}
