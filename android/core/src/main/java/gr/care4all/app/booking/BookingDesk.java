package gr.care4all.app.booking;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import gr.care4all.app.data.model.BookingStatus;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.search.Availability;
import gr.care4all.app.search.BusyTime;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.search.VisitPlanner;

/**
 * Κλείνει, αλλάζει και ακυρώνει κρατήσεις. Κάθε ενέργεια πρώτα ελέγχει τους κανόνες και μόνο αν
 * ισχύουν όλοι γράφει στη βάση. Αν κάτι απορριφθεί, δεν έχει αλλάξει τίποτα.
 *
 * Είναι ο μοναδικός κώδικας που κάνει κρατήσεις. Στην έκδοση demo εκτελείται στο κινητό πάνω στη
 * Room και στην online στον server πάνω στη Firestore. Η βάση δίνεται ως {@link BookingStore}, άρα
 * οι δύο εκδόσεις δεν μπορούν να έχουν διαφορετικούς κανόνες.
 */
public final class BookingDesk {

    private final VisitPlanner planner = new VisitPlanner();
    private final BookingStore store;
    private final LocalDateTime now;

    /** Δημιουργείται για μία μόνο ενέργεια, μέσα στη συναλλαγή της. */
    public BookingDesk(BookingStore store, LocalDateTime now) {
        this.store = store;
        this.now = now;
    }

    /** Γιατί δεν γίνεται πια αυτό το πρόγραμμα ή null αν γίνεται. Δεν κλείνει τίποτα. */
    public BookingError check(VisitPlan plan) {
        return findPlanError(plan, Collections.emptyList());
    }

    public BookingResult confirm(BookingRequest request) {
        BookingRecord alreadySaved = store.findByRequest(request.getRequestId());
        if (alreadySaved != null) {
            // Το ίδιο αίτημα ήρθε ξανά, π.χ. επειδή χάθηκε η πρώτη απάντηση.
            return BookingResult.success(alreadySaved);
        }
        VisitPlan plan = request.getPlan();
        BookingError error = check(plan);
        if (error != null) {
            return BookingResult.failure(error);
        }

        Branch branch = store.findBranch(plan.getBranchId());
        BookingRecord booking = new BookingRecord();
        booking.requestId = request.getRequestId();
        booking.customerId = request.getCustomer().getId();
        booking.customerName = request.getCustomer().getName();
        booking.branchId = branch.getId();
        booking.businessId = branch.getBusinessId();
        booking.totalCents = plan.getTotalPriceCents();
        booking.paidCents = request.isPayInFull() ? booking.totalCents
                : BookingRules.depositCents(branch.getPaymentPolicy(), booking.totalCents);
        booking.lateFeeCents = BookingRules.lateFeeCents(booking.totalCents);
        booking.terms = request.getTerms();
        booking.createdAt = now;
        for (PlannedService planned : plan.getServices()) {
            booking.lines.add(createLine(plan, planned, branch,
                    store.findServiceName(planned.getServiceId()), planned.getPriceCents()));
        }
        store.insert(booking);
        return BookingResult.success(booking);
    }

    /** Η αποτυχημένη αλλαγή αφήνει στη θέση τους και την αρχική ώρα και το δικαίωμα αλλαγής. */
    public BookingResult changeTime(BookingRecord booking, VisitPlan newPlan, Actor actor) {
        List<BusyTime> oldTimes = booking.getBusyTimes();
        if (newPlan.getBusyTimes().equals(oldTimes)) {
            // Έχει ήδη αυτή την ώρα: το αίτημα είναι επανάληψη και δεν μετρά ως δεύτερη αλλαγή.
            return BookingResult.success(booking);
        }
        BookingError error = BookingRules.findChangeError(
                actor, booking.status, booking.getStart(), booking.changedAt != null, now);
        if (error == null) {
            error = findPlanError(newPlan, oldTimes);
        }
        if (error != null) {
            return BookingResult.failure(error);
        }

        booking.lines = moveLines(booking, newPlan);
        if (actor == Actor.CUSTOMER) {
            booking.changedAt = now;
        }
        store.update(booking, oldTimes);
        return BookingResult.success(booking);
    }

    public BookingResult cancel(BookingRecord booking, Actor actor) {
        BookingError error = BookingRules.findCancelError(
                actor, booking.status, booking.getStart(), now);
        if (error != null) {
            // Εδώ καταλήγει και η δεύτερη ακύρωση, άρα δεν γίνεται δεύτερη επιστροφή.
            return BookingResult.failure(error);
        }
        List<BusyTime> oldTimes = booking.getBusyTimes();
        booking.status = BookingStatus.CANCELLED;
        booking.cancelledAt = now;
        booking.cancelledBy = actor;
        booking.refundedCents = BookingRules.refundCents(booking.paidCents, booking.lateFeeCents,
                BookingRules.isCancellationFree(actor, booking.getStart(), now));
        store.update(booking, oldTimes);
        return BookingResult.success(booking);
    }

    /** Δήλωση του καταστήματος: άφιξη, ολοκλήρωση ή μη προσέλευση. */
    public BookingResult changeStatus(BookingRecord booking, BookingStatus newStatus) {
        BookingError error = BookingRules.findStatusError(
                booking.status, newStatus, booking.getStart(), now);
        if (error != null) {
            return BookingResult.failure(error);
        }
        List<BusyTime> oldTimes = booking.getBusyTimes();
        booking.status = newStatus;
        if (newStatus == BookingStatus.NO_SHOW) {
            // Όπως στην εκπρόθεσμη ακύρωση: κρατιέται το 10% και επιστρέφονται τα υπόλοιπα.
            booking.refundedCents = BookingRules.refundCents(
                    booking.paidCents, booking.lateFeeCents, false);
        }
        store.update(booking, oldTimes);
        return BookingResult.success(booking);
    }

    // ----- Βοηθητικές μέθοδοι -----

    /**
     * Ο ίδιος έλεγχος με την αναζήτηση, τη στιγμή της αποθήκευσης.
     *
     * @param ownTimes όσα κρατά ήδη η ίδια κράτηση, ώστε να μην εμποδίζει τον εαυτό της
     */
    private BookingError findPlanError(VisitPlan plan, List<BusyTime> ownTimes) {
        if (!plan.getDate().atTime(plan.getStart()).isAfter(now)) {
            return BookingError.START_PASSED;
        }
        Branch branch = store.findBranch(plan.getBranchId());
        Availability availability =
                new Availability(now, store.findBusyTimes(plan)).without(ownTimes);
        return branch != null && planner.isStillPossible(plan, branch, availability)
                ? null : BookingError.SLOT_NOT_AVAILABLE;
    }

    /**
     * Οι ίδιες υπηρεσίες στις νέες ώρες. Ισχύουν οι τιμές που συμφωνήθηκαν αρχικά και όχι οι
     * σημερινές.
     */
    private List<BookingLine> moveLines(BookingRecord booking, VisitPlan newPlan) {
        if (newPlan.getBranchId() != booking.branchId) {
            throw differentVisit();
        }
        Map<Integer, BookingLine> originals = new HashMap<>();
        for (BookingLine line : booking.lines) {
            originals.put(line.serviceId, line);
        }
        Branch branch = store.findBranch(booking.branchId);
        List<BookingLine> moved = new ArrayList<>();
        for (PlannedService planned : newPlan.getServices()) {
            BookingLine original = originals.remove(planned.getServiceId());
            if (original == null) {
                throw differentVisit();
            }
            moved.add(createLine(newPlan, planned, branch,
                    original.serviceName, original.agreedPriceCents));
        }
        if (!originals.isEmpty()) {
            throw differentVisit();
        }
        return moved;
    }

    private static IllegalArgumentException differentVisit() {
        return new IllegalArgumentException(
                "Η αλλαγή ώρας δεν αλλάζει το κατάστημα ή τις υπηρεσίες");
    }

    private static BookingLine createLine(VisitPlan plan, PlannedService planned, Branch branch,
                                          String serviceName, int priceCents) {
        return new BookingLine(planned.getServiceId(), serviceName, planned.getEmployeeId(),
                branch.findEmployee(planned.getEmployeeId()).getName(),
                plan.getDate().atTime(planned.getStart()),
                plan.getDate().atTime(planned.getEnd()), priceCents);
    }
}
