package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;

import java.util.List;

import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;

/**
 * Τι δεδομένα χρειάζεται η εφαρμογή, χωρίς να λέει από πού έρχονται.
 *
 * Τα ViewModels γνωρίζουν μόνο αυτό το interface. Στην έκδοση demo το υλοποιεί μια κλάση με έτοιμα
 * δεδομένα στη μνήμη και στην online μια κλάση που διαβάζει το αντίγραφο της Room. Το LiveData
 * ταιριάζει και στις δύο: η οθόνη ενημερώνεται όταν φτάσουν τα δεδομένα.
 */
public interface BranchRepository {

    LiveData<List<Service>> getServices();

    LiveData<List<Branch>> getBranches();

    LiveData<Branch> getBranch(int branchId);
}
