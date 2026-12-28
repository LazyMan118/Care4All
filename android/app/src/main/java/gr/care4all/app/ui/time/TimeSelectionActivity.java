package gr.care4all.app.ui.time;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import gr.care4all.app.R;
import gr.care4all.app.booking.BookingResult;
import gr.care4all.app.data.local.Booking;
import gr.care4all.app.databinding.ActivityTimeSelectionBinding;
import gr.care4all.app.databinding.ViewPlanRowBinding;
import gr.care4all.app.search.PlannedService;
import gr.care4all.app.search.SearchCriteria;
import gr.care4all.app.search.VisitPlan;
import gr.care4all.app.ui.bookings.BookingConfirmationActivity;
import gr.care4all.app.ui.checkout.CheckoutActivity;
import gr.care4all.app.ui.common.BookingExtras;
import gr.care4all.app.ui.common.FailureDialog;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.FutureDatePicker;
import gr.care4all.app.ui.common.LargeText;
import gr.care4all.app.ui.common.Photos;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SearchExtras;
import gr.care4all.app.ui.common.SyncBanner;

/** C09: επιλογή επαγγελματία, ημέρας και ώρας. Χρησιμοποιείται και για την αλλαγή ώρας. */
public class TimeSelectionActivity extends AppCompatActivity {

    private ActivityTimeSelectionBinding binding;
    private TimeSelectionViewModel viewModel;
    private EmployeeAdapter employeeAdapter;
    private TimeAdapter timeAdapter;

    /** Για νέα κράτηση. */
    public static Intent createIntent(Context context, int branchId, SearchCriteria criteria) {
        return new Intent(context, TimeSelectionActivity.class)
                .putExtra(BookingExtras.BRANCH_ID, branchId)
                .putExtra(SearchExtras.CRITERIA, criteria);
    }

    /** Για αλλαγή ώρας: οι ίδιες υπηρεσίες στο ίδιο κατάστημα, ξεκινώντας από την ίδια ημέρα. */
    public static Intent createChangeIntent(Context context, Booking booking) {
        SearchCriteria criteria = SearchCriteria.createDefault(booking.getStart().toLocalDate())
                .withDate(booking.getStart().toLocalDate())
                .withServiceIds(booking.getServiceIds());
        return createIntent(context, booking.record.branchId, criteria)
                .putExtra(BookingExtras.BOOKING_ID, booking.getId());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityTimeSelectionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.bookingBar.getRoot());

        viewModel = new ViewModelProvider(this).get(TimeSelectionViewModel.class);

        setUpLists();
        setUpListeners();
        viewModel.isBranchMissing().observe(this, this::closeIfMissing);
        viewModel.getState().observe(this, this::show);
        viewModel.getChangeResult().observe(this, this::showChangeResult);
        viewModel.isSubmitting().observe(this, submitting -> {
            binding.progress.setVisibility(submitting ? View.VISIBLE : View.INVISIBLE);
            showNextButton();
        });
        if (viewModel.isTimeChange()) {
            binding.toolbar.setTitle(R.string.time_title_change);
        }
        // Το «Όλη η ημέρα» έχει νόημα μόνο όταν υπάρχει και πιο μικρό διάστημα για σύγκριση.
        binding.rangeChips.setVisibility(viewModel.hasSearchedRange() ? View.VISIBLE : View.GONE);
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
    }

    private void setUpLists() {
        employeeAdapter = new EmployeeAdapter(viewModel::setEmployee);
        boolean largeText = LargeText.isOn(this);
        int employeeColumns = largeText ? 1 : getResources().getInteger(R.integer.employee_columns);
        GridLayoutManager employeeGrid = new GridLayoutManager(this, employeeColumns);
        // Η πρώτη κάρτα, «Χωρίς προτίμηση», πιάνει ολόκληρη γραμμή.
        employeeGrid.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return position == 0 ? employeeColumns : 1;
            }
        });
        binding.employeesList.setLayoutManager(employeeGrid);
        binding.employeesList.setAdapter(employeeAdapter);
        binding.employeesList.setItemAnimator(null);

        timeAdapter = new TimeAdapter(viewModel::selectTime);
        int timeColumns = getResources().getInteger(R.integer.time_columns);
        binding.timesList.setLayoutManager(new GridLayoutManager(
                this, largeText ? timeColumns - 1 : timeColumns));
        binding.timesList.setAdapter(timeAdapter);
        binding.timesList.setItemAnimator(null);
    }

    private void setUpListeners() {
        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.changeDateButton.setOnClickListener(view -> FutureDatePicker.show(
                getSupportFragmentManager(), viewModel.getToday(),
                viewModel.getState().getValue().criteria.getDate(), viewModel::setDate));
        FutureDatePicker.reconnect(getSupportFragmentManager(), viewModel::setDate);
        binding.searchedRangeChip.setOnClickListener(view -> viewModel.setWholeDay(false));
        binding.wholeDayChip.setOnClickListener(view -> viewModel.setWholeDay(true));
        binding.bookingBar.nextButton.setText(viewModel.isTimeChange()
                ? R.string.change_confirm : R.string.action_continue);
        binding.bookingBar.nextButton.setOnClickListener(view -> {
            if (viewModel.isTimeChange()) {
                askToConfirmChange();
            } else {
                startActivity(CheckoutActivity.createIntent(
                        this, viewModel.getState().getValue().selectedPlan));
            }
        });
    }

    /** Σε νέα κράτηση το εξηγεί η οθόνη του καταστήματος, που βρίσκεται ακριβώς από κάτω. */
    private void closeIfMissing(boolean missing) {
        if (missing) {
            if (viewModel.isTimeChange()) {
                Toast.makeText(this, R.string.branch_missing, Toast.LENGTH_LONG).show();
            }
            finish();
        }
    }

    // ----- Εμφάνιση -----

    private void show(TimeSelectionState state) {
        SearchCriteria criteria = state.criteria;
        String duration = Formatters.minutes(this, state.durationMinutes);
        Photos.showSmall(binding.branchSummary.summaryPhoto, state.branch.getCoverPhoto());
        binding.branchSummary.summaryName.setText(state.branch.getName());
        binding.branchSummary.summaryDetail.setText(getString(R.string.text_with_dot,
                Formatters.serviceNames(state.catalog, criteria.getServiceIds()), duration));

        employeeAdapter.submitList(state.employees);
        binding.dateText.setText(Formatters.longDate(criteria.getDate()));
        binding.searchedRangeChip.setText(
                Formatters.timeRange(criteria.getStartTime(), criteria.getEndTime()));
        binding.rangeChips.check(
                state.wholeDay ? R.id.wholeDayChip : R.id.searchedRangeChip);
        timeAdapter.submitList(state.times);
        binding.timesHelpText.setText(getString(R.string.time_available_for, duration));
        binding.timesHelpText.setVisibility(state.times.isEmpty() ? View.GONE : View.VISIBLE);

        showMessage(state);
        showPlan(state);
        // Όταν επιστρέψει στο κατάστημα, εκεί φαίνεται η ημερομηνία που διάλεξε εδώ.
        setResult(RESULT_OK, SearchExtras.resultWith(criteria));
    }

    private void showMessage(TimeSelectionState state) {
        if (state.times.isEmpty()) {
            binding.messageText.setText(state.wholeDay
                    ? R.string.time_none_free_day : R.string.time_none_free);
        } else if (state.selectedPlan == null) {
            binding.messageText.setText(getString(
                    R.string.time_choice_lost, Formatters.time(state.wantedStart)));
        }
        binding.messageText.setVisibility(
                state.selectedPlan == null ? View.VISIBLE : View.GONE);
    }

    private void showPlan(TimeSelectionState state) {
        VisitPlan plan = state.selectedPlan;
        binding.bookingBar.totalText.setText(Formatters.money(state.totalPriceCents));
        binding.bookingBar.totalDetailText.setText(plan == null
                ? "" : Formatters.timeRange(plan.getStart(), plan.getEnd()));
        showNextButton();
        binding.planCard.setVisibility(plan == null ? View.GONE : View.VISIBLE);

        binding.planRows.removeAllViews();
        if (plan != null) {
            for (PlannedService planned : plan.getServices()) {
                addPlanRow(Formatters.time(planned.getStart()), getString(R.string.text_with_dot,
                        Formatters.serviceName(state.catalog, planned.getServiceId()),
                        planned.getEmployeeName()));
            }
            addPlanRow(Formatters.time(plan.getEnd()), getString(R.string.time_visit_end));
        }
    }

    private void showNextButton() {
        TimeSelectionState state = viewModel.getState().getValue();
        binding.bookingBar.nextButton.setEnabled(state != null && state.selectedPlan != null
                && !viewModel.isSubmitting().getValue());
    }

    private void addPlanRow(String time, String text) {
        ViewPlanRowBinding row = ViewPlanRowBinding.inflate(
                LayoutInflater.from(this), binding.planRows, true);
        row.planTime.setText(time);
        row.planText.setText(text);
    }

    // ----- Αλλαγή ώρας -----

    private void askToConfirmChange() {
        Booking booking = viewModel.getChangedBooking().getValue();
        VisitPlan plan = viewModel.getState().getValue().selectedPlan;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.change_question)
                .setMessage(getString(R.string.change_explanation,
                        Formatters.dateAndTimes(booking.getStart(), booking.getEnd()),
                        Formatters.dateAndTimes(plan.getDate(), plan.getStart(), plan.getEnd())))
                .setPositiveButton(R.string.change_confirm,
                        (dialog, which) -> viewModel.confirmChange())
                .setNegativeButton(R.string.change_keep, null)
                .show();
    }

    private void showChangeResult(BookingResult result) {
        if (result == null) {
            return;
        }
        viewModel.clearChangeResult();
        if (result.isSuccess()) {
            BookingConfirmationActivity.open(this, result.getBooking().id, true);
        } else {
            FailureDialog.show(this, result.getError(),
                    R.string.change_failed, R.string.change_not_confirmed);
        }
    }
}
