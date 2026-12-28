package gr.care4all.app.ui.search;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.Consumer;

import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ItemLinkCardBinding;
import gr.care4all.app.ui.common.LinkCard;
import gr.care4all.app.ui.common.ServiceIcons;

/** Οι υπηρεσίες που βρήκε η αναζήτηση. Κάθε κάρτα οδηγεί στην επιλογή υπηρεσιών (C04). */
class FoundServiceAdapter extends ListAdapter<Service, FoundServiceAdapter.ServiceViewHolder> {

    private final Consumer<Service> onClick;

    FoundServiceAdapter(Consumer<Service> onClick) {
        super(DIFFERENCES);
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new ServiceViewHolder(ItemLinkCardBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        Service service = getItem(position);
        LinkCard.show(holder.binding, ServiceIcons.forService(service), service.getName(),
                service.getDescription(), () -> onClick.accept(service));
    }

    static class ServiceViewHolder extends RecyclerView.ViewHolder {

        final ItemLinkCardBinding binding;

        ServiceViewHolder(ItemLinkCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<Service> DIFFERENCES =
            new DiffUtil.ItemCallback<Service>() {
                @Override
                public boolean areItemsTheSame(@NonNull Service oldItem,
                                               @NonNull Service newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Service oldItem,
                                                  @NonNull Service newItem) {
                    return oldItem.getName().equals(newItem.getName())
                            && oldItem.getDescription().equals(newItem.getDescription());
                }
            };
}
