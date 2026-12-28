package gr.care4all.app.data.model;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Όλες οι ώρες της εφαρμογής είναι τοπική ώρα Ελλάδας, όπου κι αν βρίσκεται το κινητό. */
public final class GreekTime {

    public static final ZoneId ZONE = ZoneId.of("Europe/Athens");

    private GreekTime() {
    }

    /** Χιλιοστά του δευτερολέπτου από την 1/1/1970 UTC, η μορφή που αποθηκεύεται στη βάση. */
    public static long toMillis(LocalDateTime time) {
        return time.atZone(ZONE).toInstant().toEpochMilli();
    }

    public static LocalDateTime fromMillis(long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZONE);
    }
}
