package gr.care4all.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.data.local.BranchEntity;
import gr.care4all.app.data.local.CatalogDao;
import gr.care4all.app.data.local.ServiceEntity;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;

/** Ο κατάλογος από το αντίγραφο της Room. Το ενημερώνει το {@link FirestoreSync}. */
class OnlineBranchRepository implements BranchRepository {

    private final LiveData<List<Service>> services;
    private final LiveData<List<Branch>> branches;

    OnlineBranchRepository(CatalogDao dao) {
        services = Transformations.map(dao.observeServices(), entities -> {
            List<Service> list = new ArrayList<>();
            for (ServiceEntity entity : entities) {
                list.add(entity.details);
            }
            return list;
        });
        branches = Transformations.map(dao.observePublishedBranches(), entities -> {
            List<Branch> list = new ArrayList<>();
            for (BranchEntity entity : entities) {
                // Λείπει αν η εφαρμογή μόλις αναβαθμίστηκε και δεν έχει συγχρονιστεί ακόμη.
                if (entity.details != null) {
                    list.add(entity.details);
                }
            }
            return list;
        });
    }

    @Override
    public LiveData<List<Service>> getServices() {
        return services;
    }

    @Override
    public LiveData<List<Branch>> getBranches() {
        return branches;
    }

    @Override
    public LiveData<Branch> getBranch(int branchId) {
        return Transformations.map(branches, list -> {
            for (Branch branch : list) {
                if (branch.getId() == branchId) {
                    return branch;
                }
            }
            return null;
        });
    }
}
