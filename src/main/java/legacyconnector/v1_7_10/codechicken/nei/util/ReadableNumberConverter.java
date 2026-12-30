package legacyconnector.v1_7_10.codechicken.nei.util;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Large amounts in a few characters: 12345 is "12k", 1234567 is "1.2M" in the wide form. */
public enum ReadableNumberConverter {
    INSTANCE;

    private static final String UNITS = "kMGTPE";

    public String toSlimReadableForm(long number) {
        return shorten(number, 3);
    }

    public String toWideReadableForm(long number) {
        return shorten(number, 4);
    }

    private static String shorten(long number, int width) {
        String plain = Long.toString(number);
        if (plain.length() <= width) return plain;
        long whole = number, before = number;
        int unit = -1;
        for (int length = plain.length(); length > width; length = Long.toString(whole).length() + 1) {
            before = whole;
            whole /= 1000;
            unit++;
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator('.');
        symbols.setGroupingSeparator(',');
        DecimalFormat format = new DecimalFormat(".#;0.#", symbols);
        format.setRoundingMode(RoundingMode.DOWN);
        String exact = format.format(before / 1000.0) + UNITS.charAt(unit);
        return exact.length() <= width ? exact : Long.toString(whole) + UNITS.charAt(unit);
    }
}
