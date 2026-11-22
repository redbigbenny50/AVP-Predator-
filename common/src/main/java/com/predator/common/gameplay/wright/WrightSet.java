package com.predator.common.gameplay.wright;

/**
 * The catalog's sets, in SETS-column order. Each label fits the 71px set button in the vanilla font.
 */
public enum WrightSet {

    HONOUR("HONOUR"),
    RELICS("RELICS"),
    TEMPLE("TEMPLE"),
    WORKSHOP("WORKSHOP"),
    HOMES("HOMES"),
    SHELVES("SHELVES"),
    CLUTTER("CLUTTER"),
    VILLAGE("VILLAGE"),
    LIGHTS("LIGHTS"),
    ORNATE("ORNATE"),
    SHAMAN("SHAMAN"),
    BUTCHER("BUTCHER"),
    GATHERER("GATHERER"),
    TRACKER("TRACKER");

    private final String label;

    WrightSet(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
