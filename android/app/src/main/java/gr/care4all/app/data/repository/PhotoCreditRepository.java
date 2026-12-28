package gr.care4all.app.data.repository;

import android.content.res.AssetManager;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import gr.care4all.app.data.model.PhotoCredit;

/** Οι δημιουργοί των φωτογραφιών, από το αρχείο assets/photos/credits.json. */
public class PhotoCreditRepository {

    /** Τα αρχεία που ταξιδεύουν μέσα στο APK. */
    private final AssetManager assets;
    private final Executor diskExecutor;
    private final MutableLiveData<List<PhotoCredit>> credits = new MutableLiveData<>();
    private boolean requested;

    public PhotoCreditRepository(AssetManager assets, Executor diskExecutor) {
        this.assets = assets;
        this.diskExecutor = diskExecutor;
    }

    /** Το αρχείο διαβάζεται την πρώτη φορά που θα το χρειαστεί κάποια οθόνη. */
    public LiveData<List<PhotoCredit>> getCredits() {
        if (!requested) {
            requested = true;
            diskExecutor.execute(() -> credits.postValue(readFile()));
        }
        return credits;
    }

    private List<PhotoCredit> readFile() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                assets.open("photos/credits.json"), StandardCharsets.UTF_8))) {
            JSONArray array = new JSONArray(reader.lines().collect(Collectors.joining("\n")));
            List<PhotoCredit> list = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                list.add(new PhotoCredit(array.getJSONObject(i)));
            }
            return list;
        } catch (IOException | JSONException e) {
            // Το αρχείο είναι μέσα στην εφαρμογή. Αν δεν διαβάζεται, το λάθος είναι δικό μας.
            throw new IllegalStateException("Δεν διαβάζεται το credits.json", e);
        }
    }
}
