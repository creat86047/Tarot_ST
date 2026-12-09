package com.example.tarot;

import android.content.Context;
import android.content.SharedPreferences;

public final class UiPreferences {

    public static final int MIN_FONT_SIZE = 12;
    public static final int MAX_FONT_SIZE = 16;
    public static final int DEFAULT_FONT_SIZE = 14;
<<<<<<< HEAD
    public static final int CARD_DECK_CLASSIC = 0;
    public static final int CARD_DECK_SECOND = 1;
=======
>>>>>>> d4855327be65bb1b32ba8a34220d68dbed74c825

    private static final String PREFERENCES_NAME = "TarotPrefs";
    private static final String KEY_NIGHT_MODE = "ui_night_mode";
    private static final String KEY_FONT_SIZE = "ui_font_size";
<<<<<<< HEAD
    private static final String KEY_CARD_DECK = "ui_card_deck";
=======
>>>>>>> d4855327be65bb1b32ba8a34220d68dbed74c825

    private UiPreferences() {
    }

    public static boolean isNightMode(Context context) {
        return preferences(context).getBoolean(KEY_NIGHT_MODE, true);
    }

    public static void setNightMode(Context context, boolean nightMode) {
        preferences(context).edit().putBoolean(KEY_NIGHT_MODE, nightMode).apply();
    }

<<<<<<< HEAD
    public static int getCardDeck(Context context) {
        return clampCardDeck(preferences(context).getInt(KEY_CARD_DECK, CARD_DECK_CLASSIC));
    }

    public static void setCardDeck(Context context, int cardDeck) {
        preferences(context).edit().putInt(KEY_CARD_DECK, clampCardDeck(cardDeck)).apply();
    }

=======
>>>>>>> d4855327be65bb1b32ba8a34220d68dbed74c825
    public static int getFontSize(Context context) {
        return clampFontSize(preferences(context).getInt(KEY_FONT_SIZE, DEFAULT_FONT_SIZE));
    }

    public static int changeFontSize(Context context, int change) {
        int fontSize = clampFontSize(getFontSize(context) + change);
        preferences(context).edit().putInt(KEY_FONT_SIZE, fontSize).apply();
        return fontSize;
    }

    static int clampFontSize(int fontSize) {
        return Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, fontSize));
    }

<<<<<<< HEAD
    static int clampCardDeck(int cardDeck) {
        return cardDeck == CARD_DECK_SECOND ? CARD_DECK_SECOND : CARD_DECK_CLASSIC;
    }

=======
>>>>>>> d4855327be65bb1b32ba8a34220d68dbed74c825
    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }
}
