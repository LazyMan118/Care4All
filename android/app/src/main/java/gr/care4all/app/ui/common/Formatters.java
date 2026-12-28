package gr.care4all.app.ui.common;

import android.content.Context;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.search.SearchCriteria;

/** Μετατρέπει τις τιμές του προγράμματος σε κείμενο για τον χρήστη. */
public final class Formatters {

    private static final Locale GREEK = Locale.forLanguageTag("el-GR");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", GREEK);
    private static final DateTimeFormatter WEEKDAY_SHORT = DateTimeFormatter.ofPattern("EEE", GREEK);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE d MMM", GREEK);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", GREEK);
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", GREEK);
    private static final DateTimeFormatter DATE_WITH_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", GREEK);
    /** LLLL: ονομαστική, «Δεκέμβριος». Το MMMM θα έδινε γενική, «Δεκεμβρίου». */
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL yyyy", GREEK);

    private Formatters() {
    }

    /**
     * 2100 -> «21 €» και 2150 -> «21,50 €».
     * Το ειδικό κενό ανάμεσά τους δεν αφήνει το «€» να περάσει μόνο του στην επόμενη γραμμή.
     */
    public static String money(int cents) {
        if (cents % 100 == 0) {
            return cents / 100 + "\u00A0€";
        }
        return String.format(GREEK, "%d,%02d\u00A0€", cents / 100, cents % 100);
    }

    /** «15,50 € – 24 €» ή μόνο «40 €» όταν οι δύο τιμές είναι ίδιες. */
    public static String moneyRange(int lowestCents, int highestCents) {
        return lowestCents == highestCents ? money(lowestCents)
                : money(lowestCents) + " – " + money(highestCents);
    }

    /** 3000 -> «3 km» και 395 -> «0,4 km», με το ίδιο ειδικό κενό. */
    public static String distance(int meters) {
        if (meters % 1000 == 0) {
            return meters / 1000 + "\u00A0km";
        }
        return String.format(GREEK, "%.1f\u00A0km", meters / 1000.0);
    }

    /** 4.8125 -> «4,8» */
    public static String rating(BranchRating rating) {
        return String.format(GREEK, "%.1f", rating.getAverage());
    }

    /** «4,8 (96)» για τις κάρτες των λιστών. */
    public static String ratingWithCount(Context context, BranchRating rating) {
        return context.getString(R.string.result_rating, rating(rating), rating.getCount());
    }

    public static String time(LocalTime time) {
        return TIME.format(time);
    }

    /** «17:30 – 18:05» */
    public static String timeRange(LocalTime start, LocalTime end) {
        return time(start) + " – " + time(end);
    }

    /** «1 λεπτό» ή «35 λεπτά». Το Android διαλέγει τον ενικό ή τον πληθυντικό. */
    public static String minutes(Context context, int minutes) {
        return context.getResources().getQuantityString(R.plurals.minutes, minutes, minutes);
    }

    public static String weekdayShort(LocalDate date) {
        return WEEKDAY_SHORT.format(date);
    }

    public static String date(LocalDate date) {
        return DATE.format(date);
    }

    /** «Πέμπτη 31 Δεκ» ή, για περισσότερες ημέρες, «1 Ιαν – 6 Ιαν». */
    public static String dates(LocalDate first, LocalDate last) {
        return first.equals(last) ? date(first)
                : SHORT_DATE.format(first) + " – " + SHORT_DATE.format(last);
    }

    /** «Τρίτη 29 Δεκεμβρίου» */
    public static String longDate(LocalDate date) {
        return LONG_DATE.format(date);
    }

    /** «1 Δεκ 2026», για επισκέψεις που έχουν περάσει. */
    public static String dateWithYear(LocalDate date) {
        return DATE_WITH_YEAR.format(date);
    }

    /** «Τρίτη 29 Δεκ · 17:30 – 18:05» */
    public static String dateAndTimes(LocalDate date, LocalTime start, LocalTime end) {
        return date(date) + " · " + timeRange(start, end);
    }

    public static String dateAndTimes(LocalDateTime start, LocalDateTime end) {
        return dateAndTimes(start.toLocalDate(), start.toLocalTime(), end.toLocalTime());
    }

    /** «Τρίτη 29 Δεκ · 17:00 – 19:00» ή, χωρίς προτίμηση ώρας, «Τρίτη 29 Δεκ · όλη η ημέρα». */
    public static String when(Context context, SearchCriteria criteria) {
        return context.getString(R.string.text_with_dot, date(criteria.getDate()),
                criteria.isWholeDay() ? context.getString(R.string.whole_day)
                        : timeRange(criteria.getStartTime(), criteria.getEndTime()));
    }

    public static String month(LocalDate date) {
        return MONTH.format(date);
    }

    /** «Κούρεμα και γένια» ή «Κούρεμα, γένια και λούσιμο». */
    public static String serviceNames(List<Service> catalog, Set<Integer> selectedIds) {
        List<String> names = new ArrayList<>();
        for (Service service : catalog) {
            if (selectedIds.contains(service.getId())) {
                names.add(service.getShortName());
            }
        }
        return joinNames(names);
    }

    /**
     * Το ίδιο για μια κράτηση. Όποια υπηρεσία δεν υπάρχει πια στον κατάλογο εμφανίζεται με το όνομα
     * που είχε όταν έκλεισε το ραντεβού.
     */
    public static String serviceNames(List<Service> catalog, Booking booking) {
        List<String> names = new ArrayList<>();
        for (BookingItemEntity item : booking.getItemsInOrder()) {
            String shortName = serviceNames(catalog, Collections.singleton(item.serviceId));
            names.add(shortName.isEmpty() ? item.serviceName : shortName);
        }
        return joinNames(names);
    }

    private static String joinNames(List<String> names) {
        if (names.isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder(names.get(0));
        for (int i = 1; i < names.size(); i++) {
            text.append(i == names.size() - 1 ? " και " : ", ")
                    .append(names.get(i).toLowerCase(GREEK));
        }
        return text.toString();
    }

    /** Το πλήρες όνομα μίας υπηρεσίας του καταλόγου. */
    public static String serviceName(List<Service> catalog, int serviceId) {
        for (Service service : catalog) {
            if (service.getId() == serviceId) {
                return service.getName();
            }
        }
        return "";
    }

    /** Τα αρχικά για τον κύκλο δίπλα στο όνομα: «Νίκος Κ.» -> «ΝΚ». */
    public static String initials(String name) {
        StringBuilder initials = new StringBuilder();
        for (String word : name.trim().split("\\s+")) {
            if (initials.length() < 2 && !word.isEmpty()) {
                initials.append(word.charAt(0));
            }
        }
        // Τα κεφαλαία γράφονται χωρίς τόνο: «Άρης Μάρκου» -> «ΑΜ».
        return Normalizer.normalize(initials, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase(GREEK);
    }
}
