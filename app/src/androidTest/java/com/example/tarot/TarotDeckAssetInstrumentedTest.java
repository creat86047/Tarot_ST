package com.example.tarot;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.tarot.data.TarotDeck;
import com.example.tarot.model.TarotCard;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class TarotDeckAssetInstrumentedTest {

    @Test
    public void packagedAssetLoadsCompleteCatalog() {
        List<TarotCard> cards = TarotDeck.getAllCards(
                InstrumentationRegistry.getInstrumentation().getTargetContext());
        Set<Integer> ids = new HashSet<>();
        for (TarotCard card : cards) {
            ids.add(card.getId());
        }

        assertEquals(78, cards.size());
        assertEquals(78, ids.size());
    }
}
