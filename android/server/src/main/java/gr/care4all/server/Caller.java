package gr.care4all.server;

/**
 * Αυτός που έστειλε το αίτημα, όπως τον βεβαίωσε το Firebase Authentication. Δεν διαβάζουμε ποτέ
 * από το ίδιο το αίτημα ποιος είναι.
 */
final class Caller {

    final String uid;
    final String email;

    Caller(String uid, String email) {
        this.uid = uid;
        this.email = email;
    }
}
