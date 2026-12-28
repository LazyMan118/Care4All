package gr.care4all.app.ui.credits;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import gr.care4all.app.R;
import gr.care4all.app.data.model.PhotoCredit;
import gr.care4all.app.databinding.ItemPhotoCreditBinding;
import gr.care4all.app.ui.common.OtherApps;
import gr.care4all.app.ui.common.Photos;

/** Μία γραμμή για κάθε φωτογραφία. Ανοίγει την πρωτότυπη ή τους όρους της άδειας. */
class CreditAdapter extends RecyclerView.Adapter<CreditAdapter.CreditViewHolder> {

    private final List<PhotoCredit> credits;

    CreditAdapter(List<PhotoCredit> credits) {
        this.credits = credits;
    }

    @Override
    public int getItemCount() {
        return credits.size();
    }

    @NonNull
    @Override
    public CreditViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new CreditViewHolder(ItemPhotoCreditBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull CreditViewHolder holder, int position) {
        PhotoCredit credit = credits.get(position);
        ItemPhotoCreditBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        Photos.showSmall(binding.photo, credit.photo);
        binding.authorText.setText(credit.author);
        binding.titleText.setText(context.getString(R.string.credits_photo_title, credit.title));
        binding.licenseButton.setText(credit.license);
        binding.licenseButton.setOnClickListener(
                view -> OtherApps.openPage(view, credit.licenseUrl));
        binding.getRoot().setOnClickListener(
                view -> OtherApps.openPage(view, credit.sourceUrl));
    }

    static class CreditViewHolder extends RecyclerView.ViewHolder {

        final ItemPhotoCreditBinding binding;

        CreditViewHolder(ItemPhotoCreditBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
