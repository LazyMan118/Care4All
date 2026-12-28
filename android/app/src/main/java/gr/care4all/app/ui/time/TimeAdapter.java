package gr.care4all.app.ui.time;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalTime;
import java.util.function.Consumer;

import gr.care4all.app.databinding.ItemTimeBinding;
import gr.care4all.app.ui.common.Formatters;

/** Το πλέγμα με τις ελεύθερες ώρες έναρξης. */
class TimeAdapter extends ListAdapter<TimeOption, TimeAdapter.TimeViewHolder> {

    private final Consumer<LocalTime> onTimeClick;

    TimeAdapter(Consumer<LocalTime> onTimeClick) {
        super(DIFFERENCES);
        this.onTimeClick = onTimeClick;
    }

    @NonNull
    @Override
    public TimeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new TimeViewHolder(ItemTimeBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull TimeViewHolder holder, int position) {
        TimeOption option = getItem(position);
        LocalTime start = option.plan.getStart();
        holder.binding.timeText.setText(Formatters.time(start));
        holder.binding.getRoot().setSelected(option.selected);
        holder.binding.getRoot().setOnClickListener(view -> onTimeClick.accept(start));
    }

    static class TimeViewHolder extends RecyclerView.ViewHolder {

        final ItemTimeBinding binding;

        TimeViewHolder(ItemTimeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<TimeOption> DIFFERENCES =
            new DiffUtil.ItemCallback<TimeOption>() {
                @Override
                public boolean areItemsTheSame(@NonNull TimeOption oldItem,
                                               @NonNull TimeOption newItem) {
                    return oldItem.plan.getStart().equals(newItem.plan.getStart());
                }

                @Override
                public boolean areContentsTheSame(@NonNull TimeOption oldItem,
                                                  @NonNull TimeOption newItem) {
                    return oldItem.selected == newItem.selected;
                }
            };
}
