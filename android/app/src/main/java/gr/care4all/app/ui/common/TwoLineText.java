package gr.care4all.app.ui.common;

import android.content.Context;
import android.content.res.Resources;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.TypefaceSpan;

import gr.care4all.app.R;

/** Για κουμπιά που δέχονται ένα μόνο κείμενο αλλά δείχνουν δύο γραμμές, όπως τα RadioButton. */
public final class TwoLineText {

    private TwoLineText() {
    }

    /** Η πρώτη γραμμή γράφεται σαν τίτλος και ό,τι ακολουθεί με μικρότερα, γκρι γράμματα. */
    public static CharSequence style(Context context, String text) {
        SpannableString styled = new SpannableString(text);
        int titleEnd = text.indexOf('\n');
        if (titleEnd < 0) {
            return styled;
        }
        Resources resources = context.getResources();
        // Παλιότερα Android δεν δέχονται δικά μας γράμματα σε μέρος του κειμένου. Εκεί η πρώτη
        // γραμμή ξεχωρίζει μόνο από το μέγεθος και το χρώμα.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            styled.setSpan(new TypefaceSpan(resources.getFont(R.font.fira_sans_medium)),
                    0, titleEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        styled.setSpan(new AbsoluteSizeSpan(
                        resources.getDimensionPixelSize(R.dimen.text_caption)),
                titleEnd, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new ForegroundColorSpan(context.getColor(R.color.text_secondary)),
                titleEnd, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return styled;
    }
}
