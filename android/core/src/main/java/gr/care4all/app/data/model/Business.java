package gr.care4all.app.data.model;

/** Μία επιχείρηση (πίνακας BUSINESSES). Μπορεί να έχει ένα ή περισσότερα καταστήματα. */
public class Business {

    private final int id;
    private final String name;
    private final ApprovalStatus approval;

    public Business(int id, String name, ApprovalStatus approval) {
        this.id = id;
        this.name = name;
        this.approval = approval;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ApprovalStatus getApproval() {
        return approval;
    }
}
