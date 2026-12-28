package gr.care4all.app.data.repository;

import java.time.LocalDateTime;

/** Πόσο πρόσφατα είναι όσα δείχνουν οι οθόνες σε σχέση με την κεντρική βάση. */
public final class SyncStatus {

    public enum State {
        /** Ό,τι φαίνεται είναι ίδιο με την κεντρική βάση. Ισχύει πάντα στην έκδοση demo. */
        UP_TO_DATE,
        /** Μόλις άνοιξε η εφαρμογή και δεν έχει απαντήσει ακόμη ο server. */
        CONNECTING,
        OFFLINE
    }

    public final State state;
    /** Μέχρι πότε ήταν σίγουρα ενημερωμένα ή null αν ο κατάλογος δεν έχει κατέβει ποτέ. */
    public final LocalDateTime lastUpdate;

    SyncStatus(State state, LocalDateTime lastUpdate) {
        this.state = state;
        this.lastUpdate = lastUpdate;
    }
}
