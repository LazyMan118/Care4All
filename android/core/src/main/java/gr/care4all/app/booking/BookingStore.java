package gr.care4all.app.booking;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.VisitPlan;

/**
 * Όσα χρειάζεται το {@link BookingDesk} από μια βάση, χωρίς να ξέρει ποια είναι.
 *
 * Στην έκδοση demo το υλοποιεί η Room και στον server η Firestore. Και στις δύο όλες οι κλήσεις
 * μιας ενέργειας γίνονται μέσα στην ίδια συναλλαγή.
 */
public interface BookingStore {

    /** Η κράτηση που δημιούργησε ήδη αυτό το αίτημα ή null. */
    BookingRecord findByRequest(String requestId);

    /** Το κατάστημα με τις τωρινές τιμές και ώρες του ή null αν δεν δέχεται κρατήσεις. */
    Branch findBranch(int branchId);

    String findServiceName(int serviceId);

    /** Οι δεσμευμένες ώρες όσων επαγγελματιών έχει το πρόγραμμα, την ημέρα του προγράμματος. */
    List<BusyTime> findBusyTimes(VisitPlan plan);

    /** Αποθηκεύει μια νέα κράτηση και συμπληρώνει το id της. */
    void insert(BookingRecord booking);

    /** @param oldTimes τα διαστήματα που κρατούσε η κράτηση πριν αλλάξει */
    void update(BookingRecord booking, List<BusyTime> oldTimes);
}
