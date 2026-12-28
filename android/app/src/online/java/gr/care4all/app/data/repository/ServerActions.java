package gr.care4all.app.data.repository;

import java.net.HttpURLConnection;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.data.remote.ServerClient;
import gr.care4all.app.data.remote.ServerException;

/** Ζητά αλλαγές από τον server στο παρασκήνιο, μία μία, και φέρνει την απάντηση στην οθόνη. */
final class ServerActions {

    /** Το αίτημα και ό,τι πρέπει να γραφτεί στη Room πριν το μάθει η οθόνη. */
    interface Action<T> {
        T run(ServerClient server) throws Exception;
    }

    private final ServerClient server;
    private final Executor networkExecutor;
    private final Executor mainExecutor;
    private final Runnable onSessionExpired;

    ServerActions(ServerClient server, Executor networkExecutor, Executor mainExecutor,
                  Runnable onSessionExpired) {
        this.server = server;
        this.networkExecutor = networkExecutor;
        this.mainExecutor = mainExecutor;
        this.onSessionExpired = onSessionExpired;
    }

    /** Το onSuccess ή το onFailure καλείται στο κύριο νήμα. */
    <T> void run(Action<T> action, Consumer<T> onSuccess, Consumer<Exception> onFailure) {
        networkExecutor.execute(() -> {
            try {
                T result = action.run(server);
                mainExecutor.execute(() -> onSuccess.accept(result));
            } catch (Exception e) {
                mainExecutor.execute(() -> {
                    if (AccountErrors.from(e) == AccountError.SESSION_EXPIRED) {
                        onSessionExpired.run();
                    }
                    onFailure.accept(e);
                });
            }
        });
    }

    /**
     * Ο λόγος της αποτυχίας, ως τιμή του BookingError ή του ReviewError. Όταν την αλλαγή την
     * εμποδίζει ένας κανόνας, ο server απαντά 409 και στέλνει το όνομα του λόγου. Τα δύο enum έχουν
     * επίσης τα κοινά NO_CONNECTION, SESSION_EXPIRED και REFUSED.
     */
    static <E extends Enum<E>> E reasonOf(Exception exception, Class<E> reasons) {
        if (exception instanceof ServerException && ((ServerException) exception).getStatus()
                == HttpURLConnection.HTTP_CONFLICT) {
            for (E reason : reasons.getEnumConstants()) {
                if (reason.name().equals(exception.getMessage())) {
                    return reason;
                }
            }
        }
        switch (AccountErrors.from(exception)) {
            case NO_CONNECTION:
                return Enum.valueOf(reasons, "NO_CONNECTION");
            case SESSION_EXPIRED:
                return Enum.valueOf(reasons, "SESSION_EXPIRED");
            default:
                return Enum.valueOf(reasons, "REFUSED");
        }
    }
}
