package gr.care4all.app.ui.branch;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.IntConsumer;

import gr.care4all.app.R;
import gr.care4all.app.databinding.ItemBranchServiceBinding;
import gr.care4all.app.ui.common.Formatters;

/** Οι υπηρεσίες ενός καταστήματος με τιμή, διάρκεια και επιλογή. */
class BranchServiceAdapter
        extends ListAdapter<BranchServiceRow, BranchServiceAdapter.ServiceViewHolder> {

    private final IntConsumer onServiceClick;

    /** @param onServiceClick παίρνει τον κωδικό της υπηρεσίας που πατήθηκε */
    BranchServiceAdapter(IntConsumer onServiceClick) {
        super(DIFFERENCES);
        this.onServiceClick = onServiceClick;
    }

    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new ServiceViewHolder(ItemBranchServiceBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        BranchServiceRow row = getItem(position);
        ItemBranchServiceBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        binding.serviceName.setText(row.service.getName());
        binding.serviceDuration.setText(
                Formatters.minutes(context, row.offer.getDurationMinutes()));
        binding.servicePrice.setText(Formatters.money(row.offer.getPriceCents()));
        binding.serviceCheckBox.setChecked(row.selected);
        // Ο TalkBack διαβάζει ολόκληρη τη γραμμή, άρα το «επιλεγμένο» γράφεται πάνω της.
        ViewCompat.setStateDescription(binding.getRoot(), context.getString(
                row.selected ? R.string.state_selected : R.string.state_not_selected));
        binding.serviceDivider.setVisibility(
                position == getItemCount() - 1 ? View.GONE : View.VISIBLE);
        binding.getRoot().setOnClickListener(
                view -> onServiceClick.accept(row.service.getId()));
    }

    static class ServiceViewHolder extends RecyclerView.ViewHolder {

        final ItemBranchServiceBinding binding;

        ServiceViewHolder(ItemBranchServiceBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<BranchServiceRow> DIFFERENCES =
            new DiffUtil.ItemCallback<BranchServiceRow>() {
                @Override
                public boolean areItemsTheSame(@NonNull BranchServiceRow oldItem,
                                               @NonNull BranchServiceRow newItem) {
                    return oldItem.service.getId() == newItem.service.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull BranchServiceRow oldItem,
                                                  @NonNull BranchServiceRow newItem) {
                    return oldItem.selected == newItem.selected
                            && oldItem.offer.getPriceCents() == newItem.offer.getPriceCents()
                            && oldItem.offer.getDurationMinutes()
                                    == newItem.offer.getDurationMinutes();
                }
            };
}
