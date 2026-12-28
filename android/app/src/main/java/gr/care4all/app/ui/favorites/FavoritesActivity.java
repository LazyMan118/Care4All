package gr.care4all.app.ui.favorites;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ActivityFavoritesBinding;
import gr.care4all.app.ui.account.SignInActivity;
import gr.care4all.app.ui.branch.BranchActivity;
import gr.care4all.app.ui.common.BottomNavigation;
import gr.care4all.app.ui.common.BranchAdapter;
import gr.care4all.app.ui.common.DefaultSearch;
import gr.care4all.app.ui.common.ScreenInsets;
import gr.care4all.app.ui.common.SyncBanner;
import gr.care4all.app.ui.services.ServiceSelectionActivity;

/** C13: τα καταστήματα που αποθήκευσε ο χρήστης με την καρδιά. */
public class FavoritesActivity extends AppCompatActivity {

    private ActivityFavoritesBinding binding;
    private FavoritesViewModel viewModel;
    private BranchAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityFavoritesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(binding.getRoot(), null);

        viewModel = new ViewModelProvider(this).get(FavoritesViewModel.class);

        adapter = new BranchAdapter(new BranchAdapter.OnBranchClickListener() {
            @Override
            public void onBranchClick(Branch branch) {
                openBranch(branch);
            }

            @Override
            public void onFavoriteClick(Branch branch, boolean favorite) {
                // Εδώ όλα τα καταστήματα είναι αγαπημένα, άρα το πάτημα πάντα αφαιρεί.
                viewModel.remove(branch);
            }
        });
        binding.favoritesList.setLayoutManager(new LinearLayoutManager(this));
        binding.favoritesList.setAdapter(adapter);

        binding.toolbar.setNavigationOnClickListener(
                view -> getOnBackPressedDispatcher().onBackPressed());
        binding.searchButton.setOnClickListener(view -> openServices());
        BottomNavigation.setUp(this, binding.bottomNavigation, R.id.nav_favorites,
                () -> binding.scrollView.smoothScrollTo(0, 0));

        viewModel.getUserId().observe(this, userId -> showFavorites());
        viewModel.getFavoriteBranches().observe(this, branches -> showFavorites());
        viewModel.getFavoriteIds().observe(this, adapter::setFavoriteIds);
        viewModel.getRemoved().observe(this, this::offerUndo);
        SyncBanner.setUp(this, binding.syncBanner.getRoot());
    }

    private void showFavorites() {
        List<Branch> branches = viewModel.getFavoriteBranches().getValue();
        if (branches == null) {
            return;
        }
        boolean empty = branches.isEmpty();
        adapter.submitList(branches);
        binding.scrollView.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.emptyState.getRoot().setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.countText.setText(getResources().getQuantityString(
                R.plurals.favorites_count, branches.size(), branches.size()));

        if (viewModel.isGuest()) {
            showEmptyState(R.string.favorites_guest, R.string.favorite_guest,
                    R.string.action_sign_in);
            binding.emptyState.emptyButton.setOnClickListener(
                    view -> startActivity(SignInActivity.createIntent(this)));
        } else {
            showEmptyState(R.string.favorites_empty, R.string.favorites_empty_message,
                    R.string.action_search_services);
            binding.emptyState.emptyButton.setOnClickListener(view -> openServices());
        }
    }

    private void showEmptyState(@StringRes int title, @StringRes int message,
                                @StringRes int button) {
        binding.emptyState.emptyIcon.setImageResource(R.drawable.ic_heart);
        binding.emptyState.emptyTitle.setText(title);
        binding.emptyState.emptyMessage.setText(message);
        binding.emptyState.emptyButton.setText(button);
    }

    /** Η αφαίρεση έγινε. Για λίγα δευτερόλεπτα ο χρήστης μπορεί να την αναιρέσει. */
    private void offerUndo(Branch branch) {
        if (branch == null) {
            return;
        }
        viewModel.clearRemoved();
        String message = getString(R.string.favorite_removed, branch.getName());
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.bottomNavigation)
                .setAction(R.string.action_undo, view -> viewModel.addBack(branch))
                .show();
    }

    private void openBranch(Branch branch) {
        startActivity(BranchActivity.createIntent(
                this, branch.getId(), DefaultSearch.forBranch(branch)));
    }

    private void openServices() {
        startActivity(new Intent(this, ServiceSelectionActivity.class));
    }
}
