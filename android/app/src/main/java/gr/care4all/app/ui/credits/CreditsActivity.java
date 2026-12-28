package gr.care4all.app.ui.credits;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import gr.care4all.app.databinding.ActivityCreditsBinding;
import gr.care4all.app.ui.common.ScreenInsets;

/**
 * Οι δημιουργοί και οι άδειες των φωτογραφιών. Οι περισσότερες έχουν άδεια Creative Commons, που
 * επιτρέπει τη χρήση τους μόνο αν υπάρχει αυτή η αναφορά.
 */
public class CreditsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        ActivityCreditsBinding binding = ActivityCreditsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.creditList.setLayoutManager(new LinearLayoutManager(this));
        new ViewModelProvider(this).get(CreditsViewModel.class).getCredits().observe(this,
                credits -> binding.creditList.setAdapter(new CreditAdapter(credits)));
    }
}
