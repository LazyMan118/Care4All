package gr.care4all.app.data.remote;

import java.io.IOException;

/** Ο server απάντησε, αλλά όχι με αποτελέσματα. Διαφέρει από την έλλειψη σύνδεσης. */
public class ServiceException extends IOException {

    public ServiceException(String message) {
        super(message);
    }
}
