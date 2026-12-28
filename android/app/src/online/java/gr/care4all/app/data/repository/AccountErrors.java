package gr.care4all.app.data.repository;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import gr.care4all.app.account.AccountError;
import gr.care4all.app.data.remote.ServerException;

/** Μεταφράζει τα σφάλματα του Firebase και του server σε λόγους που εξηγεί η οθόνη. */
final class AccountErrors {

    private AccountErrors() {
    }

    static AccountError from(Exception exception) {
        // Η Tasks.await τυλίγει το πραγματικό σφάλμα σε ExecutionException.
        Throwable cause = exception instanceof ExecutionException
                ? exception.getCause() : exception;
        if (cause instanceof ServerException) {
            return fromStatus(((ServerException) cause).getStatus());
        }
        if (cause instanceof IOException || cause instanceof TimeoutException
                || cause instanceof FirebaseNetworkException) {
            return AccountError.NO_CONNECTION;
        }
        if (cause instanceof FirebaseTooManyRequestsException) {
            return AccountError.TOO_MANY_ATTEMPTS;
        }
        if (cause instanceof FirebaseAuthException) {
            return fromAuth((FirebaseAuthException) cause);
        }
        return AccountError.UNKNOWN;
    }

    private static AccountError fromStatus(int status) {
        switch (status) {
            case HttpURLConnection.HTTP_BAD_REQUEST:
                return AccountError.INVALID_DATA;
            case HttpURLConnection.HTTP_UNAUTHORIZED:
                return AccountError.SESSION_EXPIRED;
            case HttpURLConnection.HTTP_NOT_FOUND:
                return AccountError.INCOMPLETE_SIGN_UP;
            default:
                return AccountError.UNKNOWN;
        }
    }

    private static AccountError fromAuth(FirebaseAuthException exception) {
        switch (exception.getErrorCode()) {
            case "ERROR_EMAIL_ALREADY_IN_USE":
                return AccountError.EMAIL_IN_USE;
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_USER_NOT_FOUND":
            case "ERROR_INVALID_CREDENTIAL":
                return AccountError.WRONG_CREDENTIALS;
            case "ERROR_INVALID_EMAIL":
            case "ERROR_WEAK_PASSWORD":
                return AccountError.INVALID_DATA;
            case "ERROR_USER_DISABLED":
                return AccountError.ACCOUNT_DISABLED;
            case "ERROR_USER_TOKEN_EXPIRED":
            case "ERROR_INVALID_USER_TOKEN":
            case "ERROR_REQUIRES_RECENT_LOGIN":
                return AccountError.SESSION_EXPIRED;
            default:
                return AccountError.UNKNOWN;
        }
    }
}
