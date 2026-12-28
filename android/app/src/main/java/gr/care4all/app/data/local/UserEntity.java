package gr.care4all.app.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Set;

import gr.care4all.app.data.model.User;

/**
 * Αντίγραφο των στοιχείων του χρήστη από τον πίνακα USERS, ώστε το προφίλ να φαίνεται και χωρίς
 * σύνδεση. Το password_hash του διαγράμματος δεν αντιγράφεται ποτέ στο κινητό.
 */
@Entity(tableName = "cached_users")
public class UserEntity {

    @PrimaryKey
    @ColumnInfo(name = "user_id")
    public int userId;

    @NonNull
    @ColumnInfo(name = "first_name")
    public String firstName = "";

    @NonNull
    @ColumnInfo(name = "last_name")
    public String lastName = "";

    @NonNull
    public String email = "";

    public String phone;

    /** Αν δέχεται προσωπικές προσφορές. */
    @ColumnInfo(name = "marketing_opt_in")
    public boolean marketingOptIn;

    /** Οι επιχειρήσεις του, από τον πίνακα BUSINESS_OWNERS. */
    @NonNull
    @ColumnInfo(name = "business_ids")
    public Set<Integer> businessIds = Collections.emptySet();

    @ColumnInfo(name = "synced_at")
    public LocalDateTime syncedAt;

    public static UserEntity from(User user, LocalDateTime now) {
        UserEntity entity = new UserEntity();
        entity.userId = user.getId();
        entity.firstName = user.getFirstName();
        entity.lastName = user.getLastName();
        entity.email = user.getEmail();
        entity.phone = user.getPhone();
        entity.marketingOptIn = user.hasAcceptedOffers();
        entity.businessIds = user.getBusinessIds();
        entity.syncedAt = now;
        return entity;
    }

    public User toUser() {
        return new User(userId, firstName, lastName, email, phone, marketingOptIn, businessIds);
    }
}
