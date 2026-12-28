package gr.care4all.app.ui.time;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Objects;
import java.util.function.Consumer;

import gr.care4all.app.R;
import gr.care4all.app.databinding.ItemEmployeeBinding;
import gr.care4all.app.ui.common.Formatters;

/** Οι κάρτες επιλογής επαγγελματία. */
class EmployeeAdapter extends ListAdapter<EmployeeOption, EmployeeAdapter.EmployeeViewHolder> {

    private final Consumer<Integer> onEmployeeClick;

    /** @param onEmployeeClick παίρνει τον κωδικό του επαγγελματία ή null για «Χωρίς προτίμηση» */
    EmployeeAdapter(Consumer<Integer> onEmployeeClick) {
        super(DIFFERENCES);
        this.onEmployeeClick = onEmployeeClick;
    }

    @NonNull
    @Override
    public EmployeeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new EmployeeViewHolder(ItemEmployeeBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull EmployeeViewHolder holder, int position) {
        EmployeeOption option = getItem(position);
        ItemEmployeeBinding binding = holder.binding;
        boolean anyone = option.id == null;

        binding.anyoneIcon.setVisibility(anyone ? View.VISIBLE : View.GONE);
        binding.employeeDetail.setVisibility(anyone ? View.VISIBLE : View.GONE);
        binding.initialsText.setVisibility(anyone ? View.GONE : View.VISIBLE);
        if (anyone) {
            binding.employeeName.setText(R.string.time_any_employee);
        } else {
            binding.employeeName.setText(option.name);
            binding.initialsText.setText(Formatters.initials(option.name));
        }
        binding.employeeRadio.setChecked(option.selected);
        binding.getRoot().setSelected(option.selected);
        binding.getRoot().setOnClickListener(view -> onEmployeeClick.accept(option.id));
    }

    static class EmployeeViewHolder extends RecyclerView.ViewHolder {

        final ItemEmployeeBinding binding;

        EmployeeViewHolder(ItemEmployeeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static final DiffUtil.ItemCallback<EmployeeOption> DIFFERENCES =
            new DiffUtil.ItemCallback<EmployeeOption>() {
                @Override
                public boolean areItemsTheSame(@NonNull EmployeeOption oldItem,
                                               @NonNull EmployeeOption newItem) {
                    return Objects.equals(oldItem.id, newItem.id);
                }

                @Override
                public boolean areContentsTheSame(@NonNull EmployeeOption oldItem,
                                                  @NonNull EmployeeOption newItem) {
                    return oldItem.selected == newItem.selected
                            && Objects.equals(oldItem.name, newItem.name);
                }
            };
}
