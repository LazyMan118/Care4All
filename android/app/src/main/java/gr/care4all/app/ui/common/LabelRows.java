package gr.care4all.app.ui.common;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import gr.care4all.app.R;
import gr.care4all.app.databinding.ViewLabelValueBinding;

/** Γραμμές «τι: πόσο» μέσα σε μια κάρτα, π.χ. «Ανδρικό κούρεμα 15 €». */
public final class LabelRows {

    private LabelRows() {
    }

    /**
     * Προσθέτει μία γραμμή στο τέλος του container.
     *
     * @param detail μικρό κείμενο κάτω από την ετικέτα ή null αν δεν χρειάζεται
     */
    public static ViewLabelValueBinding add(ViewGroup container, String label, String detail,
                                            String value) {
        // Το true στο τέλος σημαίνει ότι η γραμμή μπαίνει αμέσως μέσα στο container.
        ViewLabelValueBinding row = ViewLabelValueBinding.inflate(
                LayoutInflater.from(container.getContext()), container, true);
        show(row, label, detail, value);
        return row;
    }

    public static void show(ViewLabelValueBinding row, String label, String detail, String value) {
        row.labelText.setText(label);
        row.detailText.setText(detail);
        row.detailText.setVisibility(detail == null ? View.GONE : View.VISIBLE);
        row.valueText.setText(value);
    }

    /** Για το σύνολο, το υπόλοιπο ή τον κωδικό, που πρέπει να βρίσκει πρώτο το μάτι. */
    public static void emphasize(ViewLabelValueBinding row) {
        Context context = row.getRoot().getContext();
        row.labelText.setTypeface(row.valueText.getTypeface());
        row.valueText.setTextColor(context.getColor(R.color.primary));
        row.valueText.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                context.getResources().getDimension(R.dimen.text_section));
    }
}
