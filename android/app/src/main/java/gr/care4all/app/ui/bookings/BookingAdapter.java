package gr.care4all.app.ui.bookings;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingGroup;
import gr.care4all.app.booking.BookingLists;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ItemBookingBinding;
import gr.care4all.app.review.ReviewRules;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.Photos;

/** Οι κάρτες της λίστας «Οι κρατήσεις μου». Πάτημα στην κάρτα ανοίγει πάντα τα στοιχεία. */
class BookingAdapter extends ListAdapter<Booking, BookingAdapter.BookingViewHolder> {

    interface BookingActions {
        void openDetails(Booking booking);

        void openDirections(Booking booking);

        void review(Booking booking);

        void repeat(Booking booking);
    }

    private final BookingActions actions;
    private List<Service> catalog = Collections.emptyList();
    private LocalDateTime now;

    BookingAdapter(BookingActions actions) {
        super(DIFFERENCES);
        this.actions = actions;
    }

    /** @param newCatalog null όσο δεν έχουν φορτωθεί ακόμη οι υπηρεσίες */
    void show(List<Booking> bookings, @Nullable List<Service> newCatalog, LocalDateTime newNow) {
        catalog = newCatalog == null ? Collections.emptyList() : newCatalog;
        now = newNow;
        submitList(bookings);
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new BookingViewHolder(ItemBookingBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        Booking booking = getItem(position);
        ItemBookingBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();

        BookingTexts.showStatus(binding.statusText, booking, now);
        binding.codeText.setText(BookingTexts.code(context, booking));
        binding.dateText.setText(Formatters.longDate(booking.getStart().toLocalDate()));
        binding.timeText.setText(context.getString(R.string.text_with_dot,
                Formatters.timeRange(booking.getStart().toLocalTime(),
                        booking.getEnd().toLocalTime()),
                Formatters.minutes(context, booking.getDurationMinutes())));
        Photos.showSmall(binding.branchSummary.summaryPhoto, booking.branch.photo);
        binding.branchSummary.summaryName.setText(booking.branch.name);
        binding.branchSummary.summaryDetail.setText(
                Formatters.serviceNames(catalog, booking));
        binding.priceText.setText(Formatters.money(booking.record.finalTotalCents));

        boolean upcoming = BookingLists.groupOf(booking.getStatus(), booking.getEnd(), now)
                == BookingGroup.UPCOMING;
        boolean canReview = ReviewRules.findVisitError(
                true, booking.getStatus(), booking.review != null) == null;
        binding.directionsButton.setVisibility(upcoming ? View.VISIBLE : View.GONE);
        binding.reviewButton.setVisibility(canReview ? View.VISIBLE : View.GONE);
        binding.repeatButton.setVisibility(upcoming ? View.GONE : View.VISIBLE);
        binding.detailsButton.setVisibility(canReview ? View.GONE : View.VISIBLE);

        binding.getRoot().setOnClickListener(view -> actions.openDetails(booking));
        binding.directionsButton.setOnClickListener(view -> actions.openDirections(booking));
        binding.reviewButton.setOnClickListener(view -> actions.review(booking));
        binding.repeatButton.setOnClickListener(view -> actions.repeat(booking));
        binding.detailsButton.setOnClickListener(view -> actions.openDetails(booking));
    }

    static class BookingViewHolder extends RecyclerView.ViewHolder {

        final ItemBookingBinding binding;

        BookingViewHolder(ItemBookingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<Booking> DIFFERENCES =
            new DiffUtil.ItemCallback<Booking>() {
                @Override
                public boolean areItemsTheSame(@NonNull Booking oldItem, @NonNull Booking newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                /** Η κάρτα εξαρτάται και από την ώρα που είναι τώρα, άρα ξαναγράφεται πάντα. */
                @Override
                public boolean areContentsTheSame(@NonNull Booking oldItem,
                                                  @NonNull Booking newItem) {
                    return false;
                }
            };
}
