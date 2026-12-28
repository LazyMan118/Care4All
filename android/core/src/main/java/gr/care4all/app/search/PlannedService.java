package gr.care4all.app.search;

import java.io.Serializable;
import java.time.LocalTime;

/** Μία υπηρεσία μέσα στο πρόγραμμα της επίσκεψης: ποιος την κάνει, πότε και πόσο κοστίζει. */
public class PlannedService implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int serviceId;
    private final int employeeId;
    private final String employeeName;
    private final LocalTime start;
    private final LocalTime end;
    private final int priceCents;

    public PlannedService(int serviceId, int employeeId, String employeeName,
                          LocalTime start, LocalTime end, int priceCents) {
        this.serviceId = serviceId;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.start = start;
        this.end = end;
        this.priceCents = priceCents;
    }

    public int getServiceId() {
        return serviceId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    public int getPriceCents() {
        return priceCents;
    }
}
