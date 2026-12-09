package com.example.tarot;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class UiPreferencesTest {

    @Test
    public void fontSizeIsClampedToConfiguredBounds() {
        assertEquals(UiPreferences.MIN_FONT_SIZE, UiPreferences.clampFontSize(1));
        assertEquals(UiPreferences.MIN_FONT_SIZE, UiPreferences.clampFontSize(12));
        assertEquals(14, UiPreferences.clampFontSize(14));
        assertEquals(UiPreferences.MAX_FONT_SIZE, UiPreferences.clampFontSize(16));
        assertEquals(UiPreferences.MAX_FONT_SIZE, UiPreferences.clampFontSize(99));
    }

    @Test
    public void cardDeckSelectionFallsBackToClassicForUnknownValues() {
        assertEquals(UiPreferences.CARD_DECK_CLASSIC,
                UiPreferences.clampCardDeck(UiPreferences.CARD_DECK_CLASSIC));
        assertEquals(UiPreferences.CARD_DECK_SECOND,
                UiPreferences.clampCardDeck(UiPreferences.CARD_DECK_SECOND));
        assertEquals(UiPreferences.CARD_DECK_CLASSIC, UiPreferences.clampCardDeck(2));
    }
}
