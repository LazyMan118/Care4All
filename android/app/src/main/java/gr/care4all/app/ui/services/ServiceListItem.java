package gr.care4all.app.ui.services;

import gr.care4all.app.data.model.Service;

/** Μία γραμμή της λίστας: η υπηρεσία και αν είναι επιλεγμένη. */
public class ServiceListItem {

    private final Service service;
    private final boolean selected;

    public ServiceListItem(Service service, boolean selected) {
        this.service = service;
        this.selected = selected;
    }

    public Service getService() {
        return service;
    }

    public boolean isSelected() {
        return selected;
    }
}
