package gr.care4all.app.ui.common;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.TextView;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.BranchRating;
import gr.care4all.app.databinding.ViewBranchHeaderBinding;

/**
 * Γεμίζει το view_branch_header, το πάνω μέρος κάθε κάρτας καταστήματος. Το χρησιμοποιούν ο
 * κατάλογος, η αναζήτηση, τα αγαπημένα, τα αποτελέσματα και ο χάρτης.
 */
public final class BranchHeader {

    private BranchHeader() {
    }

    /** Μετά από αναζήτηση ο πελάτης ξέρει τι ζήτησε, άρα αρκεί πού είναι: «Άνω Πόλη · 0,8 km». */
    public static void showWithArea(ViewBranchHeaderBinding binding, Branch branch,
                                    int distanceMeters) {
        show(binding, branch, branch.getArea(), distanceMeters);
        binding.addressText.setVisibility(View.GONE);
    }

    /** Όπου δεν ζητήθηκαν υπηρεσίες, η κάρτα γράφει και τι είναι: «Κουρείο · 0,8 km». */
    public static void showWithAddress(ViewBranchHeaderBinding binding, Branch branch,
                                       int distanceMeters) {
        Context context = binding.getRoot().getContext();
        show(binding, branch, context.getString(CategoryInfo.of(branch.getCategory()).branchType),
                distanceMeters);
        // Οι περισσότερες διευθύνσεις γράφουν ήδη την περιοχή. Στις υπόλοιπες μπαίνει μπροστά.
        binding.addressText.setText(branch.getAddress().contains(branch.getArea())
                ? branch.getAddress() : context.getString(
                        R.string.text_with_dot, branch.getArea(), branch.getAddress()));
        binding.addressText.setVisibility(View.VISIBLE);
    }

    private static void show(ViewBranchHeaderBinding binding, Branch branch, String place,
                             int distanceMeters) {
        Photos.showSmall(binding.photo, branch.getCoverPhoto());
        binding.nameText.setText(branch.getName());
        showRating(binding.ratingText, branch.getRating());
        binding.placeText.setText(binding.getRoot().getContext().getString(
                R.string.text_with_dot, place, Formatters.distance(distanceMeters)));
    }

    /** «4,8 (96)». Πρώτα φαίνεται ο μέσος όρος, γι' αυτό το πλήθος γράφεται με γκρι. */
    public static void showRating(TextView view, BranchRating rating) {
        Context context = view.getContext();
        if (rating.getCount() == 0) {
            view.setText(R.string.rating_none);
            view.setContentDescription(null);
            return;
        }
        String text = Formatters.ratingWithCount(context, rating);
        SpannableString styled = new SpannableString(text);
        styled.setSpan(new ForegroundColorSpan(context.getColor(R.color.text_secondary)),
                text.indexOf('('), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(styled);
        // Το TalkBack θα διάβαζε δύο σκέτους αριθμούς.
        view.setContentDescription(context.getResources().getQuantityString(
                R.plurals.rating_description, rating.getCount(),
                Formatters.rating(rating), rating.getCount()));
    }
}
