package gr.care4all.app.data.model;

import java.time.LocalDateTime;

/** Μία αξιολόγηση όπως φαίνεται σε όλους, στη σελίδα του καταστήματος. */
public class BranchReview {

    private final String author;
    private final int rating;
    private final String comment;
    private final LocalDateTime createdAt;

    /** @param author μόνο το μικρό όνομα και το αρχικό του επωνύμου */
    public BranchReview(String author, int rating, String comment, LocalDateTime createdAt) {
        this.author = author;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public String getAuthor() {
        return author;
    }

    /** Από 1 έως 5 αστέρια. */
    public int getRating() {
        return rating;
    }

    /** Κενό αν ο πελάτης έδωσε μόνο βαθμολογία. */
    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
