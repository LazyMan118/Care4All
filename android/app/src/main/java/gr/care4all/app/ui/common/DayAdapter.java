package gr.care4all.app.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;

import gr.care4all.app.databinding.ItemDayBinding;

/** Μία σειρά από συνεχόμενες ημέρες: έξι στην οθόνη C05 και μία εβδομάδα στη B02. */
public class DayAdapter extends RecyclerView.Adapter<DayAdapter.DayViewHolder> {

    public interface OnDayClickListener {
        void onDayClick(LocalDate date);
    }

    private final int visibleDays;
    private final OnDayClickListener listener;
    private LocalDate firstDay;
    private LocalDate selectedDay;

    public DayAdapter(int visibleDays, LocalDate firstDay, LocalDate selectedDay,
                      OnDayClickListener listener) {
        this.visibleDays = visibleDays;
        this.firstDay = firstDay;
        this.selectedDay = selectedDay;
        this.listener = listener;
    }

    public void show(LocalDate newFirstDay, LocalDate newSelectedDay) {
        firstDay = newFirstDay;
        selectedDay = newSelectedDay;
        // Οι θέσεις είναι πάντα οι ίδιες και αλλάζει μόνο το περιεχόμενό τους.
        notifyItemRangeChanged(0, visibleDays);
    }

    @Override
    public int getItemCount() {
        return visibleDays;
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new DayViewHolder(ItemDayBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        LocalDate date = firstDay.plusDays(position);
        ItemDayBinding binding = holder.binding;
        binding.weekday.setText(Formatters.weekdayShort(date));
        binding.dayNumber.setText(String.valueOf(date.getDayOfMonth()));
        // Τα χρώματα αλλάζουν από τα αρχεία res/color, ανάλογα με το state_selected.
        binding.getRoot().setSelected(date.equals(selectedDay));
        binding.getRoot().setContentDescription(Formatters.date(date));
        binding.getRoot().setOnClickListener(view -> listener.onDayClick(date));
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {

        final ItemDayBinding binding;

        DayViewHolder(ItemDayBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
