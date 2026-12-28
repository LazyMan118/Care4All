package gr.care4all.app.ui.business;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ActivityBusinessCalendarBinding;
import gr.care4all.app.ui.common.DayAdapter;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SyncBanner;

/**
 * B02: τα ραντεβού ενός καταστήματος για μία ημέρα.
 *
 * Ανοίγει από το πλαϊνό μενού μόνο για επιχειρηματίες και δείχνει μόνο τα δικά τους καταστήματα.
 */
public class BusinessCalendarActivity extends AppCompatActivity {

    private static final int DAYS_OF_WEEK = 7;

    private ActivityBusinessCalendarBinding binding;
    private BusinessCalendarViewModel viewModel;
    private DayAdapter dayAdapter;
    private List<String> branchNames;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityBusinessCalendarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), binding.scrollView);

        viewModel = new ViewModelProvider(this).get(BusinessCalendarViewModel.class);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.previousWeekButton.setOnClickListener(view -> viewModel.showPreviousWeek());
        binding.nextWeekButton.setOnClickListener(view -> viewModel.showNextWeek());
        binding.todayButton.setOnClickListener(view -> viewModel.showToday());
        binding.daysList.setLayoutManager(new GridLayoutManager(this, DAYS_OF_WEEK));
        binding.daysList.setItemAnimator(null);
        binding.bookingsList.setLayoutManager(new LinearLayoutManager(this));

        viewModel.getOwnBranches().observe(this, branches -> {
            if (branches.isEmpty()) {
                finish();
            }
        });
        viewModel.getState().observe(this, state -> show());
        viewModel.getServices().observe(this, services -> show());
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
    }

    /** Όσο η οθόνη ήταν κρυμμένη μπορεί να πέρασε η ώρα κάποιου ραντεβού. */
    @Override
    protected void onStart() {
        super.onStart();
        show();
    }

    private void show() {
        BusinessCalendarState state = viewModel.getState().getValue();
        if (state == null) {
            return;
        }
        showBranches(state);
        showDays(state);
        LocalDate today = viewModel.getNow().toLocalDate();
        binding.monthText.setText(Formatters.month(state.date));
        binding.dateText.setText(Formatters.longDate(state.date));
        binding.todayButton.setVisibility(
                state.date.equals(today) ? View.INVISIBLE : View.VISIBLE);
        binding.bookingsList.setAdapter(new BusinessBookingAdapter(state.bookings,
                viewModel.getServices().getValue(), viewModel.getNow(),
                booking -> startActivity(
                        BusinessBookingActivity.createIntent(this, booking.getId()))));
        binding.emptyText.setVisibility(state.bookings.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showDays(BusinessCalendarState state) {
        if (dayAdapter == null) {
            dayAdapter = new DayAdapter(
                    DAYS_OF_WEEK, state.getMonday(), state.date, viewModel::setDate);
            binding.daysList.setAdapter(dayAdapter);
        } else {
            dayAdapter.show(state.getMonday(), state.date);
        }
    }

    private void showBranches(BusinessCalendarState state) {
        List<String> names = new ArrayList<>();
        for (Branch branch : state.branches) {
            names.add(branch.getName());
        }
        if (!names.equals(branchNames)) {
            branchNames = names;
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, R.layout.item_spinner_branch, names);
            adapter.setDropDownViewResource(R.layout.item_spinner_option);
            binding.branchSpinner.setAdapter(adapter);
            binding.branchSpinner.setOnItemSelectedListener(new BranchSelection());
        }
        binding.branchSpinner.setSelection(state.getBranchPosition());
    }

    private class BranchSelection implements AdapterView.OnItemSelectedListener {

        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            BusinessCalendarState state = viewModel.getState().getValue();
            int branchId = state.branches.get(position).getId();
            // Ο Spinner ειδοποιεί και όταν η επιλογή άλλαξε από τον κώδικα.
            if (branchId != state.branchId) {
                viewModel.setBranch(branchId);
            }
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }
}
