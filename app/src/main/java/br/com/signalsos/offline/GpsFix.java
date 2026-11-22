package br.com.signalsos.offline;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

final class GpsFix {
    static final long MAX_AGE_MS = TimeUnit.MINUTES.toMillis(30);
    private static final DateTimeFormatter UTC_TIME = DateTimeFormatter
            .ofPattern("dd/MM/uuuu HH:mm:ss 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final double latitude;
    private final double longitude;
    private final Float accuracyMeters;
    private final long capturedAtNanos;
    private final long capturedAtMillis;

    private GpsFix(double latitude, double longitude, Float accuracyMeters,
                   long capturedAtNanos, long capturedAtMillis) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.accuracyMeters = accuracyMeters;
        this.capturedAtNanos = capturedAtNanos;
        this.capturedAtMillis = capturedAtMillis;
    }

    static GpsFix fromReading(double latitude, double longitude, Float accuracyMeters,
                              long capturedAtNanos, long capturedAtMillis) {
        if (!Double.isFinite(latitude) || Math.abs(latitude) > 90
                || !Double.isFinite(longitude) || Math.abs(longitude) > 180
                || capturedAtNanos <= 0) {
            return null;
        }
        if (accuracyMeters != null && (!Float.isFinite(accuracyMeters) || accuracyMeters <= 0)) {
            accuracyMeters = null;
        }
        return new GpsFix(latitude, longitude, accuracyMeters, capturedAtNanos, capturedAtMillis);
    }

    boolean wasCapturedSince(long startedAtNanos) {
        return capturedAtNanos >= startedAtNanos;
    }

    long ageMillis(long nowNanos) {
        return nowNanos >= capturedAtNanos
                ? TimeUnit.NANOSECONDS.toMillis(nowNanos - capturedAtNanos)
                : -1;
    }

    boolean isUsable(long nowNanos) {
        long age = ageMillis(nowNanos);
        return age >= 0 && age < MAX_AGE_MS;
    }

    String latitudeText() {
        return coordinateText(latitude);
    }

    String longitudeText() {
        return coordinateText(longitude);
    }

    long ageMinutes(long nowNanos) {
        return TimeUnit.MILLISECONDS.toMinutes(ageMillis(nowNanos));
    }

    Long accuracyMeters() {
        return accuracyMeters == null ? null : (long) Math.ceil(accuracyMeters);
    }

    String displayText(long nowNanos, boolean cached) {
        String source = cached ? "Última posição GPS do aparelho" : "Posição GPS desta consulta";
        return String.format(Locale.US, "%s\nLatitude: %s\nLongitude: %s\n%s\n%s",
                source, latitudeText(), longitudeText(), ageText(nowNanos), accuracyText());
    }

    String shareText(long nowNanos, boolean cached) {
        if (!isUsable(nowNanos)) {
            return null;
        }
        String source = cached ? "\nOrigem: última posição GPS do aparelho" : "";
        String capturedAt = capturedAtMillis > 0
                ? "\nCaptura: " + UTC_TIME.format(Instant.ofEpochMilli(capturedAtMillis)) : "";
        return String.format(Locale.US,
                "Coordenadas GPS: %.6f, %.6f\n%s\n%s%s%s\nhttps://maps.google.com/?q=%.6f,%.6f",
                latitude, longitude, ageText(nowNanos), accuracyText(), capturedAt, source,
                latitude, longitude);
    }

    private static String coordinateText(double degrees) {
        return String.format(Locale.US, "%.6f", degrees);
    }

    private String ageText(long nowNanos) {
        long minutes = ageMinutes(nowNanos);
        return minutes == 0 ? "Idade da posição: menos de 1 min" : "Idade da posição: " + minutes + " min";
    }

    private String accuracyText() {
        Long meters = accuracyMeters();
        if (meters == null) {
            return "Precisão estimada: indisponível";
        }
        return String.format(Locale.US, "Precisão estimada: ±%d m", meters);
    }
}
