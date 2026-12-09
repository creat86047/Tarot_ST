package com.example.tarot;

import android.os.Bundle;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tarot.data.TarotDeck;
import com.example.tarot.model.TarotCard;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class DeckBrowseActivity extends BaseActivity {

    public static final String EXTRA_PREVIEW_MODE = "extra_preview_mode";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deck_browse);

        setupEdgeToEdgePadding(findViewById(R.id.main));
        setupTopHeaderBar();

        RecyclerView rvDeckCards = findViewById(R.id.rv_deck_cards);
        MaterialButton btnBackHome = findViewById(R.id.btn_back_home);
        TextView tvDeckTitle = findViewById(R.id.tv_deck_title);
        TextView tvDeckSubtitle = findViewById(R.id.tv_deck_subtitle);
        boolean previewMode = getIntent().getBooleanExtra(EXTRA_PREVIEW_MODE, false);

        if (previewMode) {
            tvDeckTitle.setText(R.string.title_deck_preview);
            int deckName = UiPreferences.getCardDeck(this) == UiPreferences.CARD_DECK_SECOND
                    ? R.string.deck_second : R.string.deck_classic;
            tvDeckSubtitle.setText(getString(R.string.subtitle_deck_preview, getString(deckName)));
            btnBackHome.setText(R.string.back_to_settings);
        }

        List<TarotCard> allCards = TarotDeck.getAllCards();

        // Create position meanings for library display
        List<String> libraryTitles = new java.util.ArrayList<>(allCards.size());
        for (int i = 0; i < allCards.size(); i++) {
            TarotCard card = allCards.get(i);
            libraryTitles.add(card.getArcana() + " • " + card.getSuit());
        }

        DrawnCardAdapter adapter = new DrawnCardAdapter(libraryTitles, allCards);
        rvDeckCards.setLayoutManager(new LinearLayoutManager(this));
        rvDeckCards.setAdapter(adapter);

        btnBackHome.setOnClickListener(v -> finish());
    }
}
