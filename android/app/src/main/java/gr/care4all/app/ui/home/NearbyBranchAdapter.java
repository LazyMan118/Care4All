package gr.care4all.app.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.function.Consumer;

import gr.care4all.app.R;
import gr.care4all.app.data.model.Branch;
import gr.care4all.app.databinding.ItemNearbyBranchBinding;
import gr.care4all.app.search.SearchOrigin;
import gr.care4all.app.ui.common.BranchHeader;
import gr.care4all.app.ui.common.CategoryInfo;
import gr.care4all.app.ui.common.Formatters;
import gr.care4all.app.ui.common.Photos;

/** Η οριζόντια λίστα «Κοντά σου» της αρχικής οθόνης. */
public class NearbyBranchAdapter
        extends RecyclerView.Adapter<NearbyBranchAdapter.NearbyBranchViewHolder> {

    private final List<Branch> branches;
    private final SearchOrigin origin;
    private final Consumer<Branch> onBranchClick;

    public NearbyBranchAdapter(List<Branch> branches, SearchOrigin origin,
                               Consumer<Branch> onBranchClick) {
        this.branches = branches;
        this.origin = origin;
        this.onBranchClick = onBranchClick;
    }

    @Override
    public int getItemCount() {
        return branches.size();
    }

    @NonNull
    @Override
    public NearbyBranchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new NearbyBranchViewHolder(ItemNearbyBranchBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull NearbyBranchViewHolder holder, int position) {
        Branch branch = branches.get(position);
        int distance = origin.distanceInMetersTo(branch.getLocation());
        ItemNearbyBranchBinding binding = holder.binding;
        Photos.showLarge(binding.photo, branch.getCoverPhoto());
        binding.nameText.setText(branch.getName());
        BranchHeader.showRating(binding.ratingText, branch.getRating());
        binding.distanceText.setText(Formatters.distance(distance));
        binding.typeText.setText(CategoryInfo.of(branch.getCategory()).branchType);
        binding.getRoot().setOnClickListener(view -> onBranchClick.accept(branch));
    }

    static class NearbyBranchViewHolder extends RecyclerView.ViewHolder {

        final ItemNearbyBranchBinding binding;

        NearbyBranchViewHolder(ItemNearbyBranchBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
