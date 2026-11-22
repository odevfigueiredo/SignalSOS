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

import java.util.concurrent.TimeUnit;

final class GpsCoordinates {
    static final int PERMISSION_REQUEST = 11;
    private static final long SEARCH_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(2);
    private static final long MINUTE_MS = TimeUnit.MINUTES.toMillis(1);
    private static final String SENSITIVE_CLIPBOARD_KEY = "android.content.extra.IS_SENSITIVE";

    enum Status {
        IDLE(R.string.gps_idle, R.string.gps_idle_hint),
        PERMISSION(R.string.gps_permission, R.string.gps_permission_hint),
        APPROXIMATE(R.string.gps_approximate, R.string.gps_approximate_hint),
        DENIED(R.string.gps_denied, R.string.gps_permission_hint),
        SEARCHING(R.string.gps_searching, R.string.gps_searching_hint),
        STOPPED(R.string.gps_stopped, R.string.gps_retry_hint),
        NO_PROVIDER(R.string.gps_no_provider, 0),
        DISABLED(R.string.gps_disabled, R.string.gps_disabled_hint),
        ERROR(R.string.gps_error, R.string.gps_retry_hint),
        TIMEOUT(R.string.gps_timeout, R.string.gps_searching_hint),
        EXPIRED(R.string.gps_expired, R.string.gps_retry_hint),
        READY(R.string.gps_ready, 0),
        COPIED(R.string.gps_copied, 0),
        CLIPBOARD_ERROR(R.string.gps_clipboard_error, 0),
        SHARE_ERROR(R.string.gps_share_error, 0);

        final int title;
        final int hint;

        Status(int title, int hint) {
            this.title = title;
            this.hint = hint;
        }
    }

    interface Observer {
        void render(Status status, GpsFix fix, long nowNanos, boolean cached, boolean searching);
    }

    private final Activity activity;
    private final LocationManager manager;
    private final Observer observer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::onTimeout;
    private final Runnable refresh = this::updateView;

    private LocationListener listener;
    private long startedAtNanos;
    private GpsFix fix;
    private boolean cached;
    private boolean resumed;
    private boolean requestOnResume;
    private Status status = Status.IDLE;

    GpsCoordinates(Activity activity, Observer observer) {
        this.activity = activity;
        this.manager = activity.getSystemService(LocationManager.class);
        this.observer = observer;
        updateView();
    }

    void request() {
        stopUpdates();
        fix = null;
        if (hasPrecisePermission()) {
            startUpdates();
            return;
        }
        setStatus(Status.PERMISSION);
        activity.requestPermissions(new String[]{
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
        }, PERMISSION_REQUEST);
    }

    void cancel() {
        if (listener != null) {
            stopUpdates();
            setStatus(Status.STOPPED);
        }
    }

    void onPermissionResult() {
        if (!hasPrecisePermission()) {
            requestOnResume = false;
            boolean approximate = activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            setStatus(approximate ? Status.APPROXIMATE : Status.DENIED);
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
            if ((status == Status.APPROXIMATE || status == Status.DENIED) && hasPrecisePermission()) {
                status = Status.IDLE;
            }
            updateView();
        }
    }

    void onPause() {
        resumed = false;
        cancel();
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
            activity.startActivity(Intent.createChooser(intent, activity.getText(R.string.gps_share)));
        } catch (ActivityNotFoundException unavailable) {
            setStatus(Status.SHARE_ERROR);
        }
    }

    void copy() {
        String text = currentShareText();
        if (text == null) {
            return;
        }
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        if (clipboard == null) {
            setStatus(Status.CLIPBOARD_ERROR);
            return;
        }
        ClipData clip = ClipData.newPlainText(activity.getText(R.string.gps_card_title), text);
        PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(SENSITIVE_CLIPBOARD_KEY, true);
        clip.getDescription().setExtras(extras);
        clipboard.setPrimaryClip(clip);
        setStatus(Status.COPIED);
    }

    private boolean hasPrecisePermission() {
        return activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void startUpdates() {
        stopUpdates();
        fix = null;
        if (!hasPrecisePermission()) {
            setStatus(Status.PERMISSION);
            return;
        }
        try {
            if (manager == null || !manager.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
                setStatus(Status.NO_PROVIDER);
                return;
            }
            if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                setStatus(Status.DISABLED);
                return;
            }
            startedAtNanos = SystemClock.elapsedRealtimeNanos();
            GpsFix previous = fromLocation(manager.getLastKnownLocation(LocationManager.GPS_PROVIDER));
            if (previous != null && previous.isUsable(SystemClock.elapsedRealtimeNanos())) {
                fix = previous;
                cached = true;
            }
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
                        setStatus(Status.READY);
                    }
                }

                @Override public void onProviderDisabled(String provider) {
                    if (listener == this) {
                        stopUpdates();
                        setStatus(Status.DISABLED);
                    }
                }

                @Override public void onProviderEnabled(String provider) {}

                @SuppressWarnings("deprecation")
                @Override public void onStatusChanged(String provider, int statusCode, Bundle extras) {}
            };
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener,
                    Looper.getMainLooper());
            handler.postDelayed(timeout, SEARCH_TIMEOUT_MS);
            setStatus(Status.SEARCHING);
        } catch (IllegalArgumentException | SecurityException unavailable) {
            stopUpdates();
            fix = null;
            setStatus(Status.ERROR);
        }
    }

    private void onTimeout() {
        stopUpdates();
        setStatus(Status.TIMEOUT);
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

    private void setStatus(Status newStatus) {
        status = newStatus;
        updateView();
    }

    private void updateView() {
        handler.removeCallbacks(refresh);
        long now = SystemClock.elapsedRealtimeNanos();
        if (fix != null && !hasPrecisePermission()) {
            fix = null;
            status = Status.PERMISSION;
        } else if (fix != null && !fix.isUsable(now)) {
            fix = null;
            if (listener == null) {
                status = Status.EXPIRED;
            }
        }
        observer.render(status, fix, now, cached, listener != null);
        if (resumed && fix != null) {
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
