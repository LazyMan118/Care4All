package gr.care4all.app.ui.bookings;

import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.ReviewPhotoStore;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.data.repository.RepositoryProvider;
import gr.care4all.app.review.ReviewDraft;
import gr.care4all.app.review.ReviewError;
import gr.care4all.app.ui.common.BookingExtras;

/** Η φόρμα της C15. Βαθμολογία και φωτογραφίες αντέχουν σε περιστροφή και σε κλείσιμο από το Android. */
public class ReviewViewModel extends ViewModel {

    private static final String STATE_RATING = "rating";
    private static final String STATE_PHOTOS = "photos";
    private static final String STATE_CAMERA_FILE = "cameraFile";

    private final ReviewPhotoStore photoStore = RepositoryProvider.getReviewPhotoStore();
    private final SavedStateHandle savedState;
    private final int bookingId;
    private final LiveData<Booking> booking;
    private final MutableLiveData<Integer> rating;
    private final MutableLiveData<ArrayList<String>> photoNames;
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private final MutableLiveData<ReviewError> error = new MutableLiveData<>();
    private boolean submitting;
    private boolean maybeSaved;

    public ReviewViewModel(SavedStateHandle savedState) {
        this.savedState = savedState;
        bookingId = savedState.get(BookingExtras.BOOKING_ID);
        booking = OwnBooking.observe(bookingId);
        rating = savedState.getLiveData(STATE_RATING, 0);
        photoNames = savedState.getLiveData(STATE_PHOTOS, new ArrayList<>());
    }

    LiveData<Booking> getBooking() {
        return booking;
    }

    LiveData<List<Service>> getServices() {
        return RepositoryProvider.getBranchRepository().getServices();
    }

    /** Από 1 έως 5 ή 0 όσο δεν έχει πατηθεί αστέρι. */
    LiveData<Integer> getRating() {
        return rating;
    }

    void setRating(int stars) {
        rating.setValue(stars);
    }

    LiveData<ArrayList<String>> getPhotoNames() {
        return photoNames;
    }

    /** Όσο αντιγράφεται μια φωτογραφία ή αποθηκεύεται η αξιολόγηση. */
    LiveData<Boolean> isBusy() {
        return busy;
    }

    /** Το string id ενός μηνύματος προς τον χρήστη ή null όσο δεν υπάρχει νέο. */
    LiveData<Integer> getMessage() {
        return message;
    }

    void clearMessage() {
        message.setValue(null);
    }

    // ----- Φωτογραφίες -----

    /** Το αρχείο όπου θα γράψει η κάμερα. Το θυμόμαστε, γιατί η απάντησή της δεν το αναφέρει. */
    Uri createCameraFile() {
        Uri file = photoStore.createCameraFile();
        savedState.set(STATE_CAMERA_FILE, file);
        return file;
    }

    /** Η κάμερα έκλεισε. Αν ακυρώθηκε η λήψη, η φόρμα μένει όπως ήταν. */
    void onCameraClosed(boolean pictureTaken) {
        Uri file = savedState.remove(STATE_CAMERA_FILE);
        if (pictureTaken) {
            addPhoto(file);
        }
        photoStore.deleteCameraFile(file);
    }

    void addPhoto(Uri source) {
        busy.setValue(true);
        photoStore.addDraft(source, name -> {
            busy.setValue(false);
            if (name == null) {
                message.setValue(R.string.review_photo_unreadable);
                return;
            }
            ArrayList<String> names = new ArrayList<>(photoNames.getValue());
            names.add(name);
            photoNames.setValue(names);
        });
    }

    void removePhoto(String name) {
        ArrayList<String> names = new ArrayList<>(photoNames.getValue());
        names.remove(name);
        photoNames.setValue(names);
        photoStore.deleteDraft(name);
    }

    // ----- Υποβολή -----

    /** Γιατί δεν αποθηκεύτηκε η αξιολόγηση ή null όσο δεν υπάρχει νέα απάντηση. */
    LiveData<ReviewError> getError() {
        return error;
    }

    void clearError() {
        error.setValue(null);
    }

    /** Αν στάλθηκε και δεν απορρίφθηκε. Όταν χαθεί η απάντηση, μπορεί να έχει αποθηκευτεί. */
    boolean isMaybeSaved() {
        return maybeSaved;
    }

    void submit(String comment) {
        if (submitting) {
            // Δεύτερο πάτημα πριν απαντήσει η βάση.
            return;
        }
        submitting = true;
        maybeSaved = true;
        busy.setValue(true);
        ReviewDraft draft = new ReviewDraft(
                bookingId, rating.getValue(), comment, photoNames.getValue());
        RepositoryProvider.getReviewRepository().submit(draft, reason -> {
            // Μετά από επιτυχία η Room στέλνει την κράτηση με την αξιολόγησή της και η οθόνη κλείνει.
            if (reason != null) {
                submitting = false;
                maybeSaved = reason == ReviewError.NO_CONNECTION;
                busy.setValue(false);
                error.setValue(reason);
            }
        });
    }

    /** Καλείται όταν ο χρήστης φύγει οριστικά. Όσες φωτογραφίες υποβλήθηκαν δεν είναι πια πρόχειρες. */
    @Override
    protected void onCleared() {
        for (String name : photoNames.getValue()) {
            photoStore.deleteDraft(name);
        }
    }
}
