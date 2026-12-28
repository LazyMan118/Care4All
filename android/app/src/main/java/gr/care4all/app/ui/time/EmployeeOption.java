package gr.care4all.app.ui.time;

/** Μία κάρτα επαγγελματία. Το id είναι null για το «Χωρίς προτίμηση». */
class EmployeeOption {

    final Integer id;
    final String name;
    final boolean selected;

    EmployeeOption(Integer id, String name, boolean selected) {
        this.id = id;
        this.name = name;
        this.selected = selected;
    }
}
