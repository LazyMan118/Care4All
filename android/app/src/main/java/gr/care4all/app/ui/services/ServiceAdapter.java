package gr.care4all.app.ui.services;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ItemServiceBinding;
import gr.care4all.app.ui.common.ServiceIcons;

/** Συνδέει τη λίστα των υπηρεσιών με τις γραμμές item_service.xml του RecyclerView. */
public class ServiceAdapter extends ListAdapter<ServiceListItem, ServiceAdapter.ServiceViewHolder> {

    /** Ο adapter δεν αποφασίζει τίποτα. Ειδοποιεί την Activity ποια υπηρεσία πατήθηκε. */
    public interface OnServiceClickListener {
        void onServiceClick(int serviceId);
    }

    private final OnServiceClickListener listener;

    public ServiceAdapter(OnServiceClickListener listener) {
        super(DIFFERENCES);
        this.listener = listener;
    }

    /** Δημιουργεί μια νέα, άδεια γραμμή. */
    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new ServiceViewHolder(ItemServiceBinding.inflate(inflater, parent, false));
    }

    /** Γεμίζει μια γραμμή με τα δεδομένα της θέσης position. */
    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        ServiceListItem item = getItem(position);
        Service service = item.getService();
        ItemServiceBinding binding = holder.binding;
        binding.serviceIcon.setImageResource(ServiceIcons.forService(service));
        binding.serviceName.setText(service.getName());
        binding.serviceDescription.setText(service.getDescription());
        binding.serviceCheckBox.setChecked(item.isSelected());
        // Ο TalkBack διαβάζει ολόκληρη τη γραμμή, άρα το «επιλεγμένο» γράφεται πάνω της.
        ViewCompat.setStateDescription(binding.getRoot(), binding.getRoot().getContext().getString(
                item.isSelected() ? R.string.state_selected : R.string.state_not_selected));
        binding.serviceDivider.setVisibility(
                position == getItemCount() - 1 ? View.GONE : View.VISIBLE);
        // Πατιέται ολόκληρη η γραμμή, όχι μόνο το μικρό τετράγωνο.
        binding.getRoot().setOnClickListener(view -> listener.onServiceClick(service.getId()));
    }

    static class ServiceViewHolder extends RecyclerView.ViewHolder {

        final ItemServiceBinding binding;

        ServiceViewHolder(ItemServiceBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    /** Λέει στο RecyclerView ποιες γραμμές άλλαξαν, ώστε να ξανασχεδιάσει μόνο αυτές. */
    private static final DiffUtil.ItemCallback<ServiceListItem> DIFFERENCES =
            new DiffUtil.ItemCallback<ServiceListItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull ServiceListItem oldItem,
                                               @NonNull ServiceListItem newItem) {
                    return oldItem.getService().getId() == newItem.getService().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull ServiceListItem oldItem,
                                                  @NonNull ServiceListItem newItem) {
                    return oldItem.isSelected() == newItem.isSelected();
                }
            };
}
