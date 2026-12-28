package gr.care4all.app.ui.business;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.User;
import gr.care4all.app.data.repository.RepositoryProvider;

/** Δίνει στις οθόνες μόνο τα καταστήματα των επιχειρήσεων του συνδεδεμένου χρήστη. */
final class OwnBranches {

    private OwnBranches() {
    }

    /** Για όποιον δεν έχει επιχείρηση η λίστα είναι κενή. */
    static LiveData<List<Branch>> observe() {
        return Transformations.switchMap(
                RepositoryProvider.getSessionRepository().getUser(),
                user -> Transformations.map(
                        RepositoryProvider.getBranchRepository().getBranches(),
                        branches -> keepOwn(branches, user)));
    }

    private static List<Branch> keepOwn(List<Branch> branches, User user) {
        List<Branch> own = new ArrayList<>();
        for (Branch branch : branches) {
            if (user != null && user.ownsBusiness(branch.getBusinessId())) {
                own.add(branch);
            }
        }
        return own;
    }

    static List<Integer> idsOf(List<Branch> branches) {
        List<Integer> ids = new ArrayList<>();
        for (Branch branch : branches) {
            ids.add(branch.getId());
        }
        return ids;
    }
}
