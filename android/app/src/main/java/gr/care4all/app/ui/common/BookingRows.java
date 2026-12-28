package gr.care4all.app.ui.common;

import android.content.Context;
import android.view.ViewGroup;

import androidx.annotation.StringRes;

import gr.care4all.app.R;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.data.local.BookingItemEntity;
import gr.care4all.app.databinding.ViewLabelValueBinding;

/**
 * Οι υπηρεσίες και τα ποσά μιας κράτησης, σε γραμμές. Ο πελάτης (C26) και το κατάστημα (B03)
 * βλέπουν ακριβώς τα ίδια.
 */
public final class BookingRows {

    private BookingRows() {
    }

    public static void showServices(ViewGroup container, Booking booking) {
        container.removeAllViews();
        for (BookingItemEntity item : booking.getItemsInOrder()) {
            String times = Formatters.timeRange(
                    item.startsAt.toLocalTime(), item.endsAt.toLocalTime());
            LabelRows.add(container, item.serviceName,
                    container.getContext().getString(
                            R.string.text_with_dot, times, item.employeeName),
                    Formatters.money(item.agreedPriceCents));
        }
    }

    public static void showAmounts(ViewGroup container, Booking booking) {
        container.removeAllViews();
        add(container, R.string.checkout_total, booking.record.finalTotalCents);
        add(container, R.string.details_paid, booking.record.paidCents);
        switch (booking.getStatus()) {
            case CANCELLED:
            case NO_SHOW:
                add(container, R.string.details_kept,
                        booking.record.paidCents - booking.record.refundedCents);
                LabelRows.emphasize(add(container, R.string.details_refunded,
                        booking.record.refundedCents));
                break;
            case COMPLETED:
                LabelRows.emphasize(add(container, R.string.details_paid_at_branch,
                        booking.getRemainingCents()));
                break;
            default:
                LabelRows.emphasize(add(container, R.string.details_remaining,
                        booking.getRemainingCents()));
        }
    }

    private static ViewLabelValueBinding add(ViewGroup container, @StringRes int label, int cents) {
        Context context = container.getContext();
        return LabelRows.add(container, context.getString(label), null, Formatters.money(cents));
    }
}
