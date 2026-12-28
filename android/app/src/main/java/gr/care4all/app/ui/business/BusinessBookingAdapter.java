package gr.care4all.app.ui.business;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ItemBusinessBookingBinding;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LargeText;

/** Τα ραντεβού μίας ημέρας στη B02. */
class BusinessBookingAdapter
        extends RecyclerView.Adapter<BusinessBookingAdapter.BookingViewHolder> {

    private final List<Booking> bookings;
    private final List<Service> catalog;
    private final LocalDateTime now;
    private final Consumer<Booking> onClick;

    BusinessBookingAdapter(List<Booking> bookings, List<Service> catalog, LocalDateTime now,
                           Consumer<Booking> onClick) {
        this.bookings = bookings;
        this.catalog = catalog == null ? Collections.emptyList() : catalog;
        this.now = now;
        this.onClick = onClick;
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ItemBusinessBookingBinding binding =
                ItemBusinessBookingBinding.inflate(inflater, parent, false);
        // Το βέλος είναι διακοσμητικό. Με πολύ μεγάλα γράμματα τον χώρο του τον θέλει το κείμενο.
        binding.arrow.setVisibility(
                LargeText.isOn(parent.getContext()) ? View.GONE : View.VISIBLE);
        return new BookingViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        Booking booking = bookings.get(position);
        ItemBusinessBookingBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        binding.topLine.setVisibility(position == 0 ? View.GONE : View.VISIBLE);
        binding.timeText.setText(Formatters.time(booking.getStart().toLocalTime()));
        binding.customerName.setText(booking.record.customerName);
        binding.servicesText.setText(context.getString(R.string.text_with_dot,
                Formatters.serviceNames(catalog, booking),
                booking.getEmployeeNames()));
        BookingTexts.showStatus(binding.statusText, booking, now);
        binding.getRoot().setOnClickListener(view -> onClick.accept(booking));
    }

    static class BookingViewHolder extends RecyclerView.ViewHolder {

        final ItemBusinessBookingBinding binding;

        BookingViewHolder(ItemBusinessBookingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
