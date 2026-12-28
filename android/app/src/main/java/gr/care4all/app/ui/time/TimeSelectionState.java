package gr.care4all.app.ui.time;

import java.time.LocalTime;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;

/** Όσα δείχνει η C09 μια δεδομένη στιγμή. */
class TimeSelectionState {

    final Branch branch;
    final List<Service> catalog;
    final SearchCriteria criteria;
    final boolean wholeDay;
    final List<EmployeeOption> employees;
    final List<TimeOption> times;
    /** Η ώρα που θέλει ο πελάτης, ακόμη κι αν δεν είναι πια ελεύθερη. */
    final LocalTime wantedStart;
    /** Το επιλεγμένο πρόγραμμα ή null αν η ώρα που θέλει δεν υπάρχει στη λίστα. */
    final VisitPlan selectedPlan;
    /** Στην αλλαγή ώρας ισχύουν τα ποσά της αρχικής κράτησης και όχι ο σημερινός τιμοκατάλογος. */
    final int totalPriceCents;
    final int durationMinutes;

    TimeSelectionState(Branch branch, List<Service> catalog, SearchCriteria criteria,
                       boolean wholeDay, List<EmployeeOption> employees, List<TimeOption> times,
                       LocalTime wantedStart, VisitPlan selectedPlan, int totalPriceCents,
                       int durationMinutes) {
        this.branch = branch;
        this.catalog = catalog;
        this.criteria = criteria;
        this.wholeDay = wholeDay;
        this.employees = employees;
        this.times = times;
        this.wantedStart = wantedStart;
        this.selectedPlan = selectedPlan;
        this.totalPriceCents = totalPriceCents;
        this.durationMinutes = durationMinutes;
    }
}
