package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Μία αξιολόγηση μαζί με τις φωτογραφίες της. Όπως η Booking, συντίθεται από τη Room. */
public class Review {

    @NonNull
    @Embedded
    public ReviewEntity record = new ReviewEntity();

    @Relation(parentColumn = "review_id", entityColumn = "review_id")
    public List<ReviewImageEntity> images = new ArrayList<>();

    /** Τα αρχεία των φωτογραφιών με τη σειρά που προστέθηκαν. */
    public List<String> getPhotoNames() {
        List<ReviewImageEntity> sorted = new ArrayList<>(images);
        sorted.sort(Comparator.comparingInt(image -> image.imageId));
        List<String> names = new ArrayList<>();
        for (ReviewImageEntity image : sorted) {
            names.add(image.fileName);
        }
        return names;
    }
}
