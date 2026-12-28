package gr.care4all.app.testing;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

/**
 * Κάθε test είναι σαν νέα εγκατάσταση, άρα χρειάζεται και δική του σύνδεση με το Firebase. Με άλλο
 * κλειδί κάθε φορά το Firebase δεν την μπερδεύει με εκείνη του προηγούμενου test.
 */
public class OnlineTestApplication extends TestApplication {

    private static int count;

    @Override
    public void onCreate() {
        count++;
        FirebaseApp.initializeApp(this, new FirebaseOptions.Builder()
                .setProjectId("demo-care4all")
                .setApplicationId("1:1:android:1")
                .setApiKey("test-" + count)
                .build());
        super.onCreate();
    }
}
