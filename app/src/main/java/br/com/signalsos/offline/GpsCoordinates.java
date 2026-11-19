package br.com.signalsos.offline;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.TextView;

import java.util.concurrent.TimeUnit;

final class GpsCoordinates {
    static final int PERMISSION_REQUEST = 11;
    private static final long SEARCH_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(2);
    private static final long MINUTE_MS = TimeUnit.MINUTES.toMillis(1);
    private static final String SENSITIVE_CLIPBOARD_KEY = "android.content.extra.IS_SENSITIVE";

    private final Activity activity;
    private final LocationManager manager;
    private final TextView status;
    private final Button shareButton;
    private final Button copyButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::onTimeout;
    private final Runnable refresh = this::updateView;

    private LocationListener listener;
    private long startedAtNanos;
    private GpsFix fix;
    private boolean cached;
    private boolean resumed;
    private boolean requestOnResume;
    private String message = "Localização não consultada.";

    GpsCoordinates(Activity activity, TextView status, Button shareButton, Button copyButton) {
        this.activity = activity;
        this.manager = activity.getSystemService(LocationManager.class);
        this.status = status;
        this.shareButton = shareButton;
        this.copyButton = copyButton;
        updateView();
    }

    void request() {
        stopUpdates();
        fix = null;
        if (hasPrecisePermission()) {
            startUpdates();
            return;
        }
        setMessage("Autorize a localização precisa para consultar o GPS.");
        activity.requestPermissions(new String[]{
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
        }, PERMISSION_REQUEST);
    }

    void onPermissionResult() {
        if (!hasPrecisePermission()) {
            requestOnResume = false;
            boolean approximate = activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            setMessage(approximate
                    ? "Acesso aproximado concedido. Ative a localização precisa nas permissões do SignalSOS para consultar o GPS."
                    : "Permissão de localização negada. Autorize a localização precisa para consultar o GPS.");
        } else if (resumed) {
            startUpdates();
        } else {
            requestOnResume = true;
        }
    }

    void onResume() {
        resumed = true;
        if (requestOnResume) {
            requestOnResume = false;
            startUpdates();
        } else {
            updateView();
        }
    }

    void onPause() {
        resumed = false;
        if (listener != null) {
            setMessage("Consulta interrompida. Toque em Obter coordenadas para tentar novamente.");
        }
        stopUpdates();
        handler.removeCallbacks(refresh);
    }

    void share() {
        String text = currentShareText();
        if (text == null) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        try {
            activity.startActivity(Intent.createChooser(intent, "Compartilhar coordenadas"));
        } catch (ActivityNotFoundException unavailable) {
            setMessage("Nenhum aplicativo disponível para compartilhar as coordenadas.");
        }
    }

    void copy() {
        String text = currentShareText();
        if (text == null) {
            return;
        }
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        if (clipboard == null) {
            setMessage("Área de transferência indisponível.");
            return;
        }
        ClipData clip = ClipData.newPlainText("Coordenadas GPS", text);
        PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(SENSITIVE_CLIPBOARD_KEY, true);
        clip.getDescription().setExtras(extras);
        clipboard.setPrimaryClip(clip);
        setMessage("Coordenadas copiadas.");
    }

    private boolean hasPrecisePermission() {
        return activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startUpdates() {
        stopUpdates();
        fix = null;
        if (!hasPrecisePermission()) {
            setMessage("Autorize a localização precisa para consultar o GPS.");
            return;
        }
        try {
            if (manager == null || !manager.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
                setMessage("Este aparelho não possui GPS disponível.");
                return;
            }
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                setMessage("GPS desativado. Ative a localização nas configurações do aparelho.");
                return;
            }
            startedAtNanos = SystemClock.elapsedRealtimeNanos();
            GpsFix previous = fromLocation(manager.getLastKnownLocation(LocationManager.GPS_PROVIDER));
            if (previous != null && previous.isUsable(SystemClock.elapsedRealtimeNanos())) {
                fix = previous;
                cached = true;
            }
            setMessage("Buscando satélites GPS… Tente em um local a céu aberto.");
            listener = new LocationListener() {
                @Override public void onLocationChanged(Location reading) {
                    if (listener != this) {
                        return;
                    }
                    GpsFix received = fromLocation(reading);
                    if (received != null && received.wasCapturedSince(startedAtNanos)
                            && received.isUsable(SystemClock.elapsedRealtimeNanos())) {
                        fix = received;
                        cached = false;
                        stopUpdates();
                        setMessage("");
                    }
                }

                @Override public void onProviderDisabled(String provider) {
                    if (listener == this) {
                        stopUpdates();
                        setMessage("GPS desativado. Ative a localização e tente novamente.");
                    }
                }

                @Override public void onProviderEnabled(String provider) {}

                @SuppressWarnings("deprecation")
                @Override public void onStatusChanged(String provider, int statusCode, Bundle extras) {}
            };
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener,
                    Looper.getMainLooper());
            handler.postDelayed(timeout, SEARCH_TIMEOUT_MS);
        } catch (IllegalArgumentException | SecurityException unavailable) {
            stopUpdates();
            fix = null;
            setMessage("GPS indisponível. Verifique as configurações de localização.");
        }
    }

    private void onTimeout() {
        stopUpdates();
        setMessage("Nenhum novo sinal GPS em 2 min. Tente novamente a céu aberto.");
    }

    private void stopUpdates() {
        handler.removeCallbacks(timeout);
        LocationListener current = listener;
        listener = null;
        if (current != null) {
            try {
                manager.removeUpdates(current);
            } catch (SecurityException ignored) {
                // Location permission can be revoked during a request.
            }
        }
    }

    private GpsFix fromLocation(Location reading) {
        return reading == null ? null : GpsFix.fromReading(reading.getLatitude(), reading.getLongitude(),
                reading.hasAccuracy() ? reading.getAccuracy() : null,
                reading.getElapsedRealtimeNanos(), reading.getTime());
    }

    private void setMessage(String newMessage) {
        message = newMessage;
        updateView();
    }

    private void updateView() {
        handler.removeCallbacks(refresh);
        long now = SystemClock.elapsedRealtimeNanos();
        if (fix != null && !hasPrecisePermission()) {
            fix = null;
            message = "Autorize a localização precisa para consultar o GPS.";
        } else if (fix != null && !fix.isUsable(now)) {
            fix = null;
            if (listener == null) {
                message = "As coordenadas expiraram. Consulte o GPS novamente.";
            }
        }
        shareButton.setEnabled(fix != null);
        copyButton.setEnabled(fix != null);
        if (fix == null) {
            status.setText(message);
            return;
        }
        String details = fix.displayText(now, cached);
        status.setText(message.isEmpty() ? details : message + "\n\n" + details);
        if (resumed) {
            long age = fix.ageMillis(now);
            long untilNextUpdate = MINUTE_MS - age % MINUTE_MS;
            handler.postDelayed(refresh, Math.min(untilNextUpdate, GpsFix.MAX_AGE_MS - age));
        }
    }

    private String currentShareText() {
        long now = SystemClock.elapsedRealtimeNanos();
        if (fix == null || !hasPrecisePermission() || !fix.isUsable(now)) {
            updateView();
            return null;
        }
        return fix.shareText(now, cached);
    }
}
