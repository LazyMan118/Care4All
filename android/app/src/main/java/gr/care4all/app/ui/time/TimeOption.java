package gr.care4all.app.ui.time;

import gr.care4all.app.search.VisitPlan;

/** Μία ώρα έναρξης του πλέγματος, μαζί με το πρόγραμμα που αντιστοιχεί σε αυτήν. */
class TimeOption {

    final VisitPlan plan;
    final boolean selected;

    TimeOption(VisitPlan plan, boolean selected) {
        this.plan = plan;
        this.selected = selected;
    }
}
