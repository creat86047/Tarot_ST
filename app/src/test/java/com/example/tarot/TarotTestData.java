package com.example.tarot;

import com.example.tarot.data.TarotDeck;
import com.example.tarot.model.TarotCard;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

final class TarotTestData {

    private TarotTestData() {
    }

    static List<TarotCard> loadDeck() {
        try (InputStream input = TarotTestData.class.getClassLoader()
                .getResourceAsStream(TarotDeck.ASSET_NAME)) {
            if (input == null) {
                throw new IllegalStateException("Bundled tarot card asset is missing from test resources");
            }
            return TarotDeck.parseCatalog(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | org.json.JSONException e) {
            throw new IllegalStateException("Unable to parse tarot card asset", e);
        }
    }
}
