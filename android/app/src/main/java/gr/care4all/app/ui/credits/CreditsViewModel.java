package gr.care4all.app.ui.credits;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import gr.care4all.app.data.model.PhotoCredit;
import gr.care4all.app.data.repository.RepositoryProvider;

public class CreditsViewModel extends ViewModel {

    LiveData<List<PhotoCredit>> getCredits() {
        return RepositoryProvider.getPhotoCreditRepository().getCredits();
    }
}
