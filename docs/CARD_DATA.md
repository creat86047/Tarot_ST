# Card catalog notes

The bundled catalog is `app/src/main/assets/tarot_cards.json`. It uses schema version 1 and a Rider–Waite–Smith-inspired 78-card structure (22 Major Arcana and 56 Minor Arcana, with 14 cards in each Minor Arcana suit).

## Meaning provenance

The Traditional Chinese keywords and descriptions in this catalog are project-authored summaries. They are not presented as a verbatim translation of Arthur Edward Waite or another canonical text, and the catalog does not claim one universally authoritative interpretation. The catalog describes a symbolic reading system; it is not evidence that cards predict real-world events.

When changing meanings, keep the source distinction explicit:

- card structure and naming convention;
- source material consulted, if any;
- project-authored summary or translation;
- licensing / attribution requirements for any copied text or artwork.

Do not silently combine meanings from different traditions. If a future version adopts a specific source or system, document that choice and review the full deck for consistency.

## Catalog validation

`TarotDeck.parseCatalog` validates the schema version, required fields, unique IDs and names, the 22/56 Major/Minor split, and 14 cards for each Minor Arcana suit. Unit tests load the same bundled JSON asset used by the app, so the test fixture cannot drift from the shipped catalog.
