package gr.care4all.app.testing;

import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;

/** Σύνδεση με τους έτοιμους χρήστες της επίδειξης. */
public final class TestUsers {

    private TestUsers() {
    }

    /** Όπως το πάτημα μιας κάρτας στη C02. Περιμένει να διαβαστούν τα στοιχεία από τη Room. */
    public static void signIn(User user) {
        Observed<User> current = new Observed<>(
                RepositoryProvider.getSessionRepository().getUser());
        RepositoryProvider.getAccountRepository().signInAsDemo(user);
        current.await(signedIn -> signedIn.getId() == user.getId());
    }
}
