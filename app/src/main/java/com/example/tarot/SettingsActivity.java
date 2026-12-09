package com.example.tarot;

import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButton;

public class SettingsActivity extends BaseActivity {

    private TextView tvFontSize;
    private MaterialButton btnFontDecrease;
    private MaterialButton btnFontIncrease;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        setupEdgeToEdgePadding(findViewById(R.id.main));
        setupTopHeaderBar();

        RadioGroup radioGroupColorMode = findViewById(R.id.radio_group_color_mode);
        radioGroupColorMode.check(UiPreferences.isNightMode(this)
                ? R.id.radio_night_mode : R.id.radio_day_mode);
        radioGroupColorMode.setOnCheckedChangeListener((group, checkedId) -> {
            boolean nightMode = checkedId == R.id.radio_night_mode;
            if (nightMode != UiPreferences.isNightMode(this)) {
                UiPreferences.setNightMode(this, nightMode);
                AppCompatDelegate.setDefaultNightMode(nightMode
                        ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        RadioGroup radioGroupCardDeck = findViewById(R.id.radio_group_card_deck);
        radioGroupCardDeck.check(UiPreferences.getCardDeck(this) == UiPreferences.CARD_DECK_SECOND
                ? R.id.radio_deck_second : R.id.radio_deck_classic);
        radioGroupCardDeck.setOnCheckedChangeListener((group, checkedId) ->
                UiPreferences.setCardDeck(this, checkedId == R.id.radio_deck_second
                        ? UiPreferences.CARD_DECK_SECOND : UiPreferences.CARD_DECK_CLASSIC));

        MaterialButton btnPreviewDeck = findViewById(R.id.btn_preview_deck);
        btnPreviewDeck.setOnClickListener(v -> {
            Intent intent = new Intent(this, DeckBrowseActivity.class);
            intent.putExtra(DeckBrowseActivity.EXTRA_PREVIEW_MODE, true);
            startActivity(intent);
        });

        tvFontSize = findViewById(R.id.tv_font_size);
        btnFontDecrease = findViewById(R.id.btn_font_decrease);
        btnFontIncrease = findViewById(R.id.btn_font_increase);

        btnFontDecrease.setOnClickListener(v -> changeFontSize(-1));
        btnFontIncrease.setOnClickListener(v -> changeFontSize(1));
        updateFontSizeControls();
    }

    private void changeFontSize(int change) {
        int previousSize = UiPreferences.getFontSize(this);
        int updatedSize = UiPreferences.changeFontSize(this, change);
        if (updatedSize != previousSize) {
            recreate();
        }
    }

    private void updateFontSizeControls() {
        int fontSize = UiPreferences.getFontSize(this);
        tvFontSize.setText(getString(R.string.font_size_value, fontSize));
        btnFontDecrease.setEnabled(fontSize > UiPreferences.MIN_FONT_SIZE);
        btnFontIncrease.setEnabled(fontSize < UiPreferences.MAX_FONT_SIZE);
    }
}
