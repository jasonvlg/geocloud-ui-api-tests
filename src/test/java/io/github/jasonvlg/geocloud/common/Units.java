package io.github.jasonvlg.geocloud.common;

import java.util.Locale;

/**
 * The unit systems the shared-asset page accepts in its {@code measurementUnit} query parameter
 * (the constant names are the exact parameter values), and how the UI displays a distance in each.
 */
public enum Units {

    METRIC(1, " m", 4),
    // Exact international foot: 1 ft = 0.3048 m by definition.
    IMPERIAL_INTERNATIONAL_FEET(1 / 0.3048, "'", 4);

    private final double unitsPerMetre;
    private final String suffix;
    private final int decimals;

    Units(double unitsPerMetre, String suffix, int decimals) {
        this.unitsPerMetre = unitsPerMetre;
        this.suffix = suffix;
        this.decimals = decimals;
    }

    /** A distance as the UI shows it in this unit system, e.g. {@code 8.7098 m} or {@code 28.5756'}. */
    public String displayed(double metres) {
        return String.format(Locale.ROOT, "%." + decimals + "f%s", metres * unitsPerMetre, suffix);
    }
}
