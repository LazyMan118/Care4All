package gr.care4all.server;

import com.google.cloud.firestore.QueryDocumentSnapshot;

import org.json.JSONObject;

import java.util.List;

import gr.care4all.app.catalog.CatalogJson;
import gr.care4all.app.catalog.PublishRules;
import gr.care4all.app.data.model.ApprovalStatus;
import gr.care4all.app.data.model.Branch;

/** Η έγκριση των επιχειρήσεων από τον διαχειριστή. */
final class Approvals {

    private final CentralDatabase database;
    private final Accounts accounts;

    Approvals(CentralDatabase database, Accounts accounts) {
        this.database = database;
        this.accounts = accounts;
    }

    /** Εγκρίνει ή απορρίπτει μια επιχείρηση, άρα και όλα τα καταστήματά της. */
    JSONObject change(Caller caller, JSONObject body) throws Exception {
        int businessId = body.getInt(CatalogJson.BUSINESS_ID);
        ApprovalStatus status = ApprovalStatus.valueOf(
                body.getString(CatalogJson.APPROVAL_STATUS));
        return database.inTransaction(transaction -> {
            accounts.requireAdmin(transaction, caller);
            if (!CentralDatabase.read(transaction, database.business(businessId)).exists()) {
                throw ApiException.notFound();
            }
            List<QueryDocumentSnapshot> branches = CentralDatabase.await(
                    transaction.get(database.branchesOf(businessId))).getDocuments();
            transaction.update(database.business(businessId),
                    CatalogJson.APPROVAL_STATUS, status.name());
            for (QueryDocumentSnapshot document : branches) {
                Branch branch = CatalogJson.readBranch(new JSONObject(document.getData()));
                transaction.update(document.getReference(), CatalogJson.IS_PUBLISHED,
                        PublishRules.canBePublished(status, branch));
            }
            return new JSONObject().put(CatalogJson.APPROVAL_STATUS, status.name());
        });
    }
}
