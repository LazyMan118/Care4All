package gr.care4all.app.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.R;
import gr.care4all.app.data.model.ServiceCategory;
import gr.care4all.app.databinding.ItemCategoryBinding;
import gr.care4all.app.ui.common.CategoryInfo;
import gr.care4all.app.ui.common.LargeText;

/** Η οριζόντια σειρά με τις κατηγορίες της αρχικής οθόνης. */
class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    private final List<ServiceCategory> categories;
    private final Consumer<ServiceCategory> onCategoryClick;

    CategoryAdapter(List<ServiceCategory> categories, Consumer<ServiceCategory> onCategoryClick) {
        this.categories = categories;
        this.onCategoryClick = onCategoryClick;
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    /**
     * Όλες οι κάρτες έχουν το ίδιο πλάτος. Αν χωρούν, γεμίζουν ακριβώς τη σειρά. Αν όχι, η τελευταία
     * φαίνεται κομμένη, ώστε να καταλαβαίνει ο χρήστης ότι υπάρχουν κι άλλες.
     */
    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(inflater, parent, false);
        int columns = parent.getResources().getInteger(R.integer.category_columns);
        if (LargeText.isOn(parent.getContext())) {
            columns--;
        }
        float visible = categories.size() <= columns ? categories.size() : columns + 0.4f;
        ViewGroup.MarginLayoutParams size =
                (ViewGroup.MarginLayoutParams) binding.getRoot().getLayoutParams();
        size.width = (int) (parent.getMeasuredWidth() / visible)
                - size.getMarginStart() - size.getMarginEnd();
        return new CategoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        ServiceCategory category = categories.get(position);
        CategoryInfo info = CategoryInfo.of(category);
        holder.binding.categoryIcon.setImageResource(info.icon);
        holder.binding.categoryName.setText(info.name);
        holder.binding.getRoot().setOnClickListener(view -> onCategoryClick.accept(category));
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {

        final ItemCategoryBinding binding;

        CategoryViewHolder(ItemCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
