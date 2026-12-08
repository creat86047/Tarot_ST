package com.example.tarot.data;

import android.content.Context;

import com.example.tarot.model.TarotCard;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Loads the versioned card catalog separately from the draw/shuffle logic. */
public final class TarotDeck {

    public static final int CARD_COUNT = 78;
    public static final String ASSET_NAME = "tarot_cards.json";
    private static final int SCHEMA_VERSION = 1;
    private static final String[] MINOR_SUITS = {"權杖", "聖盃", "寶劍", "錢幣"};

    private static List<TarotCard> cachedDefinitions;

    private TarotDeck() {
    }

    /** Returns fresh card instances so callers cannot mutate the cached catalog. */
    public static synchronized List<TarotCard> getAllCards(Context context) {
        if (cachedDefinitions == null) {
            try (InputStream input = context.getAssets().open(ASSET_NAME)) {
                cachedDefinitions = parseCatalog(readUtf8(input));
            } catch (IOException | JSONException e) {
                throw new IllegalStateException("Unable to load tarot card catalog", e);
            }
        }
        return copyCards(cachedDefinitions);
    }

    /** Parses the same JSON format used by the bundled asset; public for data validation tests. */
    public static List<TarotCard> parseCatalog(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.getInt("schemaVersion") != SCHEMA_VERSION) {
            throw new JSONException("Unsupported tarot catalog schema version");
        }
        requiredString(root, "deckSystem");
        requiredString(root, "meaningProvenance");

        JSONArray sourceCards = root.getJSONArray("cards");
        if (sourceCards.length() != CARD_COUNT) {
            throw new JSONException("Tarot catalog must contain exactly " + CARD_COUNT + " cards");
        }

        ArrayList<TarotCard> cards = new ArrayList<>(CARD_COUNT);
        Set<Integer> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        int majorCount = 0;
        int minorCount = 0;
        int[] suitCounts = new int[MINOR_SUITS.length];

        for (int i = 0; i < sourceCards.length(); i++) {
            JSONObject item = sourceCards.getJSONObject(i);
            int id = item.getInt("id");
            String name = requiredString(item, "name");
            String englishName = requiredString(item, "englishName");
            String arcana = requiredString(item, "arcana");
            String suit = requiredString(item, "suit");
            String uprightKeywords = requiredString(item, "uprightKeywords");
            String reversedKeywords = requiredString(item, "reversedKeywords");
            String description = requiredString(item, "description");
            String reversedDescription = requiredString(item, "reversedDescription");

            if (id < 0 || id >= CARD_COUNT || !ids.add(id) || !names.add(name)) {
                throw new JSONException("Duplicate or out-of-range tarot card id/name: " + id);
            }
            if ("大阿爾克那".equals(arcana)) {
                majorCount++;
                if (!"主牌".equals(suit)) {
                    throw new JSONException("Major Arcana must use the 主牌 suit");
                }
            } else if ("小阿爾克那".equals(arcana)) {
                minorCount++;
                int suitIndex = indexOf(MINOR_SUITS, suit);
                if (suitIndex < 0) {
                    throw new JSONException("Unknown Minor Arcana suit: " + suit);
                }
                suitCounts[suitIndex]++;
            } else {
                throw new JSONException("Unknown arcana category: " + arcana);
            }

            cards.add(new TarotCard(id, name, englishName, arcana, suit,
                    uprightKeywords, reversedKeywords, description, reversedDescription));
        }

        if (ids.size() != CARD_COUNT || majorCount != 22 || minorCount != 56) {
            throw new JSONException("Tarot catalog must contain 22 Major and 56 Minor Arcana cards");
        }
        for (int i = 0; i < suitCounts.length; i++) {
            if (suitCounts[i] != 14) {
                throw new JSONException("Each Minor Arcana suit must contain 14 cards: " + MINOR_SUITS[i]);
            }
        }
        return Collections.unmodifiableList(cards);
    }

    /** Shuffles independent card copies and randomly assigns each card an orientation. */
    public static List<TarotCard> createShuffledDeck(List<TarotCard> definitions) {
        if (definitions == null || definitions.size() != CARD_COUNT) {
            throw new IllegalArgumentException("A complete 78-card catalog is required");
        }

        Random random = new Random();
        List<TarotCard> deck = new ArrayList<>(CARD_COUNT);
        for (TarotCard definition : definitions) {
            TarotCard copy = definition.copy();
            copy.setReversed(random.nextBoolean());
            deck.add(copy);
        }
        Collections.shuffle(deck, random);
        return deck;
    }

    private static List<TarotCard> copyCards(List<TarotCard> cards) {
        ArrayList<TarotCard> copies = new ArrayList<>(cards.size());
        for (TarotCard card : cards) {
            copies.add(card.copy());
        }
        return copies;
    }

    private static String requiredString(JSONObject item, String key) throws JSONException {
        String value = item.getString(key);
        if (value.trim().isEmpty()) {
            throw new JSONException("Tarot card field must not be empty: " + key);
        }
        return value;
    }

    private static int indexOf(String[] values, String target) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(target)) {
                return i;
            }
        }
        return -1;
    }

    private static String readUtf8(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        return output.toString(StandardCharsets.UTF_8.name());
    }
}
