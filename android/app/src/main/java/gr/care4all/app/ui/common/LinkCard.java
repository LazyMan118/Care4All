package gr.care4all.app.ui.common;

import androidx.annotation.DrawableRes;

import gr.care4all.app.databinding.ItemLinkCardBinding;

/** Γεμίζει την κάρτα item_link_card.xml, που υπάρχει στην αρχική και στην αναζήτηση. */
public final class LinkCard {

    private LinkCard() {
    }

    public static void show(ItemLinkCardBinding binding, @DrawableRes int icon, String title,
                            String subtitle, Runnable onClick) {
        binding.linkIcon.setImageResource(icon);
        binding.linkTitle.setText(title);
        binding.linkSubtitle.setText(subtitle);
        binding.getRoot().setOnClickListener(view -> onClick.run());
    }
}
