package br.com.signalsos.offline;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private static final int CAMERA_REQUEST = 10;
    private static final long LIGHT_RESTART_DELAY_MS = 1_000;
    private static final String SELECTED_PAGE = "selected_page";
    private static final String LIGHT_RESTART = "light_restart";
    private static final List<Morse.Pulse> SOS_PULSES =
            Morse.sos(Morse.SOS_UNIT_MS, Morse.SOS_REPETITIONS);
    private static final int PULSES_PER_CYCLE = (SOS_PULSES.size() + 1) / Morse.SOS_REPETITIONS;
    private static final int DURATION_MS = SOS_PULSES.stream().mapToInt(pulse -> pulse.durationMs).sum();

    enum Mode {
        FLASH(R.string.signal_running_flash),
        SCREEN(R.string.signal_running_screen),
        AUDIO(R.string.signal_running_audio);

        final int status;

        Mode(int status) {
            this.status = status;
        }
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable step = this::playNextPulse;
    private CameraManager camera;
    private String flashId;
    private boolean torchOn;
    private ToneGenerator tone;
    private GpsScreen gps;
    private SignalDashboard dashboard;
    private LinearLayout screenSignal;
    private View screenLight;
    private Mode activeMode;
    private int pulseIndex;
    private int elapsedSignalMs;
    private long nextLightStart;
    private float previousBrightness;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        camera = getSystemService(CameraManager.class);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(SignalDashboard.BG);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            container.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }

        gps = new GpsScreen(this);
        dashboard = new SignalDashboard(this, gps.view(), this::startSignal,
                this::stopSignal, this::dial);
        container.addView(dashboard.view(), new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        if (state != null) {
            dashboard.showPage(state.getInt(SELECTED_PAGE));
            nextLightStart = state.getLong(LIGHT_RESTART);
        }

        screenSignal = new LinearLayout(this);
        screenSignal.setOrientation(LinearLayout.VERTICAL);
        screenSignal.setVisibility(View.GONE);
        screenLight = new View(this);
        screenLight.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        screenSignal.addView(screenLight, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));
        screenSignal.addView(dashboard.screenControls(this::stopSignal),
                new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        container.addView(screenSignal, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        setContentView(container);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putInt(SELECTED_PAGE, dashboard.currentPage());
        long restart = activeMode == Mode.FLASH || activeMode == Mode.SCREEN || torchOn
                ? SystemClock.elapsedRealtime() + LIGHT_RESTART_DELAY_MS : nextLightStart;
        state.putLong(LIGHT_RESTART, restart);
        super.onSaveInstanceState(state);
    }

    private void showStatus(int message) {
        dashboard.setStatus(message);
        dashboard.goToSignalStatus();
    }

    private void dial(String number) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(this, getString(R.string.contacts_dial_unavailable, number),
                    Toast.LENGTH_LONG).show();
        }
    }

    private boolean prepareFlash() {
        if (camera == null
                || !getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            showStatus(R.string.flash_unavailable);
            return false;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            showStatus(R.string.flash_request);
            requestPermissions(new String[] { Manifest.permission.CAMERA }, CAMERA_REQUEST);
            return false;
        }

        try {
            flashId = null;
            for (String id : camera.getCameraIdList()) {
                CameraCharacteristics info = camera.getCameraCharacteristics(id);
                if (Boolean.TRUE.equals(info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    flashId = id;
                    if (Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK)
                            .equals(info.get(CameraCharacteristics.LENS_FACING))) {
                        break;
                    }
                }
            }
        } catch (CameraAccessException | IllegalArgumentException | SecurityException unavailable) {
            showStatus(R.string.flash_access_error);
            return false;
        }
        if (flashId == null) {
            showStatus(R.string.flash_unavailable);
            return false;
        }
        return true;
    }

    private boolean prepareAudio() {
        AudioManager audio = getSystemService(AudioManager.class);
        if (audio != null && (audio.isStreamMute(AudioManager.STREAM_MUSIC)
                || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0)) {
            showStatus(R.string.audio_muted);
            return false;
        }
        try {
            if (tone == null) {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            }
            return true;
        } catch (RuntimeException unavailable) {
            showStatus(R.string.audio_unavailable);
            return false;
        }
    }

    private void startSignal(Mode mode) {
        if (activeMode != null || torchOn) {
            return;
        }
        if (mode != Mode.AUDIO && SystemClock.elapsedRealtime() < nextLightStart) {
            showStatus(R.string.signal_light_wait);
            return;
        }
        if ((mode == Mode.FLASH && !prepareFlash()) || (mode == Mode.AUDIO && !prepareAudio())) {
            return;
        }

        activeMode = mode;
        pulseIndex = 0;
        elapsedSignalMs = 0;
        dashboard.setRunning(true, true);
        showStatus(mode.status);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (mode == Mode.SCREEN) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            previousBrightness = attributes.screenBrightness;
            attributes.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL;
            getWindow().setAttributes(attributes);
            screenLight.setBackgroundColor(Color.BLACK);
            dashboard.view().setVisibility(View.INVISIBLE);
            screenSignal.setVisibility(View.VISIBLE);
        }
        playNextPulse();
    }

    private void playNextPulse() {
        if (activeMode == null) {
            return;
        }
        if (pulseIndex == SOS_PULSES.size()) {
            finishSignal(R.string.signal_completed);
            return;
        }

        dashboard.updateProgress(pulseIndex / PULSES_PER_CYCLE + 1,
                elapsedSignalMs * 100 / DURATION_MS);
        Morse.Pulse pulse = SOS_PULSES.get(pulseIndex++);
        elapsedSignalMs += pulse.durationMs;
        try {
            switch (activeMode) {
                case FLASH:
                    camera.setTorchMode(flashId, pulse.on);
                    torchOn = pulse.on;
                    break;
                case SCREEN:
                    screenLight.setBackgroundColor(pulse.on ? Color.WHITE : Color.BLACK);
                    break;
                case AUDIO:
                    if (!pulse.on) {
                        tone.stopTone();
                    } else if (!tone.startTone(ToneGenerator.TONE_DTMF_1, pulse.durationMs)) {
                        finishSignal(R.string.audio_failed);
                        return;
                    }
                    break;
            }
        } catch (CameraAccessException | RuntimeException unavailable) {
            finishSignal(R.string.signal_error);
            return;
        }
        handler.postDelayed(step, pulse.durationMs);
    }

    private void stopSignal() {
        finishSignal(R.string.signal_stopped);
    }

    private void finishSignal(int message) {
        Mode previousMode = activeMode;
        activeMode = null;
        handler.removeCallbacks(step);
        if (previousMode == Mode.AUDIO) {
            tone.stopTone();
        } else if (previousMode == Mode.SCREEN) {
            screenSignal.setVisibility(View.GONE);
            dashboard.view().setVisibility(View.VISIBLE);
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.screenBrightness = previousBrightness;
            getWindow().setAttributes(attributes);
        }
        if (previousMode != null) {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if (previousMode == Mode.FLASH || previousMode == Mode.SCREEN || torchOn) {
            nextLightStart = SystemClock.elapsedRealtime() + LIGHT_RESTART_DELAY_MS;
        }

        if (torchOn) {
            try {
                camera.setTorchMode(flashId, false);
                torchOn = false;
            } catch (CameraAccessException | RuntimeException unavailable) {
                message = R.string.flash_stop_error;
            }
        }
        dashboard.setRunning(false, torchOn);
        if (message != 0) {
            showStatus(message);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(requestCode, permissions, grants);
        if (requestCode == CAMERA_REQUEST) {
            int message = checkSelfPermission(Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED ? R.string.flash_granted : R.string.flash_denied;
            showStatus(message);
        } else if (requestCode == GpsCoordinates.PERMISSION_REQUEST) {
            gps.onPermissionResult();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        gps.onResume();
    }

    @Override
    protected void onPause() {
        if (activeMode != null || torchOn) {
            stopSignal();
        }
        gps.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        finishSignal(0);
        if (tone != null) {
            tone.release();
        }
        super.onDestroy();
    }
}
