package gr.care4all.app.booking;

import gr.care4all.app.data.model.User;
import gr.care4all.app.search.VisitPlan;

/** Όσα στέλνει η σύνοψη (C10) για να γίνει η κράτηση. */
public class BookingRequest {

    private final String requestId;
    private final User customer;
    private final VisitPlan plan;
    private final boolean payInFull;
    private final String terms;

    /**
     * @param requestId μοναδικό αναγνωριστικό του αιτήματος. Αν το ίδιο αίτημα φτάσει δύο φορές
     *                  (διπλό πάτημα), η δεύτερη επιστρέφει την ήδη αποθηκευμένη κράτηση.
     * @param terms     το κείμενο των όρων ακριβώς όπως το είδε ο πελάτης
     */
    public BookingRequest(String requestId, User customer, VisitPlan plan, boolean payInFull,
                          String terms) {
        this.requestId = requestId;
        this.customer = customer;
        this.plan = plan;
        this.payInFull = payInFull;
        this.terms = terms;
    }

    public String getRequestId() {
        return requestId;
    }

    public User getCustomer() {
        return customer;
    }

    public VisitPlan getPlan() {
        return plan;
    }

    public boolean isPayInFull() {
        return payInFull;
    }

    public String getTerms() {
        return terms;
    }
}
