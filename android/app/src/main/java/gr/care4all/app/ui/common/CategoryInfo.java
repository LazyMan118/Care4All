package gr.care4all.app.ui.common;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import java.util.EnumMap;
import java.util.Map;

import gr.care4all.app.R;
import gr.care4all.app.data.model.ServiceCategory;

/**
 * Πώς φαίνεται κάθε κατηγορία. Το ίδιο εικονίδιο και το ίδιο όνομα υπάρχουν παντού: στην αρχική,
 * στις υπηρεσίες, στον κατάλογο και στον χάρτη.
 */
public final class CategoryInfo {

    private static final Map<ServiceCategory, CategoryInfo> ALL =
            new EnumMap<>(ServiceCategory.class);

    static {
        ALL.put(ServiceCategory.BARBER, new CategoryInfo(R.drawable.ic_scissors,
                R.string.category_barber, R.string.services_barber, R.string.category_barber));
        ALL.put(ServiceCategory.HAIR, new CategoryInfo(R.drawable.ic_comb,
                R.string.category_hair, R.string.services_hair, R.string.branch_type_hair));
        ALL.put(ServiceCategory.NAILS, new CategoryInfo(R.drawable.ic_nail_polish,
                R.string.category_nails, R.string.services_nails, R.string.branch_type_nails));
        ALL.put(ServiceCategory.FACE, new CategoryInfo(R.drawable.ic_lotus,
                R.string.category_face, R.string.services_face, R.string.category_face));
        ALL.put(ServiceCategory.BROWS, new CategoryInfo(R.drawable.ic_brow_care,
                R.string.category_brows, R.string.services_brows, R.string.services_brows));
        ALL.put(ServiceCategory.HAIR_REMOVAL, new CategoryInfo(R.drawable.ic_feather,
                R.string.category_hair_removal, R.string.services_hair_removal,
                R.string.category_hair_removal));
        ALL.put(ServiceCategory.MAKEUP, new CategoryInfo(R.drawable.ic_lipstick,
                R.string.category_makeup, R.string.services_makeup, R.string.category_makeup));
        ALL.put(ServiceCategory.MASSAGE, new CategoryInfo(R.drawable.ic_massage,
                R.string.category_massage, R.string.services_massage, R.string.services_massage));
        ALL.put(ServiceCategory.TATTOO, new CategoryInfo(R.drawable.ic_pen_tool,
                R.string.category_tattoo, R.string.services_tattoo, R.string.services_tattoo));
    }

    @DrawableRes
    public final int icon;
    /** Στις κάρτες της αρχικής και στα κουμπιά των κατηγοριών, π.χ. «Κουρείο». */
    @StringRes
    public final int name;
    /** Πάνω από τις υπηρεσίες της στη C04. */
    @StringRes
    public final int heading;
    /** Τι είδους κατάστημα είναι, π.χ. «Κομμωτήριο» για την κατηγορία HAIR. */
    @StringRes
    public final int branchType;

    private CategoryInfo(@DrawableRes int icon, @StringRes int name, @StringRes int heading,
                         @StringRes int branchType) {
        this.icon = icon;
        this.name = name;
        this.heading = heading;
        this.branchType = branchType;
    }

    public static CategoryInfo of(ServiceCategory category) {
        return ALL.get(category);
    }
}
