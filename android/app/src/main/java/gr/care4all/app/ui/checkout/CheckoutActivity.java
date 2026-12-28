package gr.care4all.app.ui.checkout;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.data.model.Service;
import gr.care4all.app.databinding.ActivityCheckoutBinding;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.BookingTexts;
import gr.care4all.app.ui.common.FailureDialog;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.LabelRows;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.TwoLineText;

/** C10: τελικός έλεγχος, τρόπος πληρωμής (προσομοίωση) και επιβεβαίωση της κράτησης. */
public class CheckoutActivity extends AppCompatActivity {

    private ActivityCheckoutBinding binding;
    private CheckoutViewModel viewModel;

    /** Ενεργό όσο περιμένουμε: αν έφευγε τώρα, ο πελάτης δεν θα μάθαινε αν έγινε η κράτηση. */
    private final OnBackPressedCallback waitForAnswer = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            // Η απάντηση ή η αποτυχία έρχεται το πολύ σε λίγα δευτερόλεπτα.
        }
    };

    /** Η σύνοψη μένει ανοιχτή κάτω από τη C02, άρα δεν χάνεται καμία επιλογή. */
    private final ActivityResultLauncher<Intent> signInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    viewModel.checkAgain();
                }
            });

    public static Intent createIntent(Context context, VisitPlan plan) {
        return new Intent(context, CheckoutActivity.class).putExtra(BookingExtras.PLAN, plan);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCheckoutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bottomBar);

        viewModel = new ViewModelProvider(this).get(CheckoutViewModel.class);

        getOnBackPressedDispatcher().addCallback(this, waitForAnswer);
        showPlan();
        setUpListeners();
        observeViewModel();
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        // Η ώρα αλλάζει στην προηγούμενη οθόνη, όπου έχουν μείνει όλες οι επιλογές.
        binding.changeTimeButton.setOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.paymentGroup.setOnCheckedChangeListener((group, checkedId) ->
                viewModel.setPayInFull(checkedId == R.id.payFullRadio));
        binding.confirmButton.setOnClickListener(view -> confirm());
    }

    private void observeViewModel() {
        viewModel.getBranch().observe(this, branch -> showPayment());
        viewModel.isPayInFull().observe(this, payInFull -> showPayment());
        viewModel.getServices().observe(this, this::showServices);
        viewModel.getUser().observe(this, user -> binding.customerText.setText(user == null
                ? getString(R.string.checkout_guest)
                : getString(R.string.checkout_customer, user.getName())));
        viewModel.isSubmitting().observe(this, this::showSubmitting);
        viewModel.getResult().observe(this, this::showResult);
        viewModel.isStillFree().observe(this, this::showStillFree);
    }

    // ----- Εμφάνιση -----

    private void showPlan() {
        VisitPlan plan = viewModel.getPlan();
        binding.whenText.setText(Formatters.dateAndTimes(
                plan.getDate(), plan.getStart(), plan.getEnd()));
        LabelRows.show(binding.totalRow, getString(R.string.checkout_total),
                Formatters.minutes(this, plan.getDurationMinutes()),
                Formatters.money(plan.getTotalPriceCents()));
        LabelRows.emphasize(binding.totalRow);
        binding.termsText.setText(BookingTexts.terms(this, plan.getTotalPriceCents()));
        binding.freeUntilText.setText(BookingTexts.freeUntil(
                this, plan.getDate().atTime(plan.getStart()), viewModel.getNow()));
    }

    private void showServices(List<Service> catalog) {
        binding.serviceRows.removeAllViews();
        for (PlannedService planned : viewModel.getPlan().getServices()) {
            LabelRows.add(binding.serviceRows,
                    Formatters.serviceName(catalog, planned.getServiceId()),
                    getString(R.string.text_with_dot,
                            Formatters.timeRange(planned.getStart(), planned.getEnd()),
                            planned.getEmployeeName()),
                    Formatters.money(planned.getPriceCents()));
        }
    }

    private void showPayment() {
        Branch branch = viewModel.getBranch().getValue();
        if (branch == null) {
            return;
        }
        Photos.showSmall(binding.branchSummary.summaryPhoto, branch.getCoverPhoto());
        binding.branchSummary.summaryName.setText(branch.getName());
        binding.branchSummary.summaryDetail.setText(branch.getAddress());

        int total = viewModel.getPlan().getTotalPriceCents();
        int deposit = viewModel.getDepositCents(branch);
        // Αν το κατάστημα ζητά όλο το ποσό, δεν υπάρχει επιλογή προκαταβολής.
        boolean fullRequired = deposit == total;
        boolean payInFull = fullRequired || viewModel.isPayInFull().getValue();
        binding.payDepositRadio.setText(TwoLineText.style(this, getString(
                R.string.checkout_deposit,
                Formatters.money(deposit), Formatters.money(total - deposit))));
        binding.payDepositRadio.setVisibility(fullRequired ? View.GONE : View.VISIBLE);
        binding.payFullRadio.setText(TwoLineText.style(this, getString(
                fullRequired ? R.string.checkout_full_required : R.string.checkout_full,
                Formatters.money(total))));
        binding.paymentGroup.check(payInFull ? R.id.payFullRadio : R.id.payDepositRadio);
        binding.confirmButton.setText(getString(R.string.checkout_pay,
                Formatters.money(payInFull ? total : deposit)));
    }

    // ----- Υποβολή -----

    /** Το αίτημα έχει φύγει, άρα καμία επιλογή δεν αλλάζει μέχρι την απάντηση. */
    private void showSubmitting(boolean submitting) {
        binding.progress.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
        binding.confirmButton.setEnabled(!submitting);
        binding.payDepositRadio.setEnabled(!submitting);
        binding.payFullRadio.setEnabled(!submitting);
        binding.changeTimeButton.setEnabled(!submitting);
        waitForAnswer.setEnabled(submitting);
    }

    /** Ο επισκέπτης βλέπει τα πάντα, αλλά η κράτηση πρέπει να ανήκει σε κάποιον. */
    private void confirm() {
        if (viewModel.isGuest()) {
            signInLauncher.launch(SignInActivity.createIntent(this));
        } else {
            viewModel.submit(binding.termsText.getText().toString());
        }
    }

    private void showStillFree(Boolean stillFree) {
        if (stillFree != null) {
            viewModel.clearStillFree();
            Snackbar.make(binding.getRoot(), R.string.checkout_signed_in, Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.bottomBar)
                    .show();
        }
    }

    private void showResult(BookingResult result) {
        if (result == null) {
            return;
        }
        if (result.isSuccess()) {
            BookingConfirmationActivity.open(this, result.getBooking().id, false);
            return;
        }
        switch (result.getError()) {
            case NO_CONNECTION:
                // Μένουμε εδώ. Το επόμενο πάτημα στέλνει ξανά το ίδιο αίτημα, άρα δεν γίνεται ποτέ
                // δεύτερη κράτηση, ακόμη κι αν η πρώτη είχε φτάσει στον server.
                showFailure(result, viewModel::clearResult);
                break;
            case SESSION_EXPIRED:
                // Η οθόνη δείχνει ήδη επισκέπτη και το κουμπί ζητά σύνδεση.
                viewModel.clearResult();
                break;
            default:
                // Επιστρέφουμε στις ώρες. Εκεί η λίστα έχει ήδη ανανεωθεί με τις επιλογές του.
                showFailure(result, this::finish);
        }
    }

    private void showFailure(BookingResult result, Runnable afterwards) {
        FailureDialog.show(this, result.getError(),
                R.string.checkout_failed, R.string.checkout_not_confirmed, afterwards);
    }
}
