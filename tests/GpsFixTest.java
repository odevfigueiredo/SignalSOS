package br.com.signalsos.offline;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class GpsFixTest {
    private static final long CAPTURED_AT = TimeUnit.HOURS.toNanos(1);

    private static final long CAPTURED_AT_MILLIS = 1_700_000_000_000L;

    public static void main(String[] args) {
        checkFreshness();
        checkCoordinateValidation();
        checkDisplayAndShareText();
        System.out.println("SignalSOS GPS: validade, coordenadas e formatação verificadas.");
    }

    private static void checkFreshness() {
        GpsFix fix = GpsFix.fromReading(-23.55, -46.63, 8f, CAPTURED_AT, CAPTURED_AT_MILLIS);
        long expiry = CAPTURED_AT + TimeUnit.MILLISECONDS.toNanos(GpsFix.MAX_AGE_MS);
        check(!fix.isUsable(CAPTURED_AT - 1), "future reading is invalid");
        check(fix.isUsable(CAPTURED_AT), "new reading is usable");
        check(fix.isUsable(expiry - 1), "reading remains usable just before expiration");
        check(!fix.isUsable(expiry), "reading expires at the cutoff");
        check(fix.shareText(expiry, false) == null, "expired readings cannot be exported");
        check(!fix.wasCapturedSince(CAPTURED_AT + 1), "old reading cannot finish a new lookup");
        check(fix.wasCapturedSince(CAPTURED_AT), "reading at start can finish a lookup");
    }

    private static void checkCoordinateValidation() {
        check(GpsFix.fromReading(Double.NaN, 0, null, CAPTURED_AT, CAPTURED_AT_MILLIS) == null, "invalid latitude");
        check(GpsFix.fromReading(0, Double.POSITIVE_INFINITY, null, CAPTURED_AT, CAPTURED_AT_MILLIS) == null, "invalid longitude");
        check(GpsFix.fromReading(90.01, 0, null, CAPTURED_AT, CAPTURED_AT_MILLIS) == null, "latitude outside Earth");
        check(GpsFix.fromReading(0, -180.01, null, CAPTURED_AT, CAPTURED_AT_MILLIS) == null, "longitude outside Earth");
        check(GpsFix.fromReading(0, 0, 3f, CAPTURED_AT, CAPTURED_AT_MILLIS) != null, "Null Island is a valid point");
        check(GpsFix.fromReading(-90, 180, null, CAPTURED_AT, CAPTURED_AT_MILLIS) != null, "boundary coordinates are valid");
        check(GpsFix.fromReading(0, 0, null, 0, CAPTURED_AT_MILLIS) == null, "missing monotonic timestamp");
    }

    private static void checkDisplayAndShareText() {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        try {
            GpsFix fix = GpsFix.fromReading(-23.550520, -46.633308, 8.1f, CAPTURED_AT, CAPTURED_AT_MILLIS);
            long later = CAPTURED_AT + TimeUnit.MINUTES.toNanos(3);
            String display = fix.displayText(later, true);
            check(display.contains("Última posição GPS"), "cache must be labeled");
            check(display.contains("3 min"), "age must be visible");
            check(display.contains("±9 m"), "accuracy must be rounded up");
            String share = fix.shareText(later, true);
            check(share.contains("-23.550520, -46.633308"), "share decimal separator is fixed");
            check(share.contains("?q=-23.550520,-46.633308"), "map link uses the same coordinates");
            check(share.contains("14/11/2023 22:13:20 UTC"), "capture time is included with its time zone");
            check(share.contains("3 min") && share.contains("Origem:"), "share includes cached reading age and origin");
            GpsFix unknownAccuracy = GpsFix.fromReading(0, 0, Float.NaN, CAPTURED_AT, CAPTURED_AT_MILLIS);
            check(unknownAccuracy.displayText(CAPTURED_AT, false).contains("Precisão estimada: indisponível"),
                    "unknown accuracy must be disclosed");
        } finally {
            Locale.setDefault(original);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
