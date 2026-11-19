package br.com.signalsos.offline;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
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
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private static final int CAMERA_REQUEST = 10;
    private static final int RED = 0xFFB82538;
    private static final int BG = 0xFF090D14;
    private static final int PANEL = 0xFF1B222E;
    private static final int MUTED = 0xFFCAD3DF;
    private static final int SOS_CYCLES = 3;
    private static final List<Morse.Pulse> SOS_PULSES = Morse.sos(240, SOS_CYCLES);

    private enum Mode {
        FLASH("lanterna"),
        SCREEN("tela"),
        AUDIO("som");

        final String label;

        Mode(String label) {
            this.label = label;
        }
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable step = this::playNextPulse;
    private CameraManager camera;
    private String flashId;
    private boolean torchOn;
    private ToneGenerator tone;
    private GpsCoordinates gps;
    private ScrollView mainScroll;
    private FrameLayout screenSignal;
    private Button screenStopButton;
    private Button stopButton;
    private TextView status;
    private Mode activeMode;
    private int pulseIndex;
    private float previousBrightness;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        camera = getSystemService(CameraManager.class);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        buildScreen();
    }

    private int dp(float amount) {
        return (int) (getResources().getDisplayMetrics().density * amount + .5f);
    }

    private GradientDrawable rounded(int color) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(14));
        return background;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        if (bold) {
            label.setTypeface(null, Typeface.BOLD);
        }
        return label;
    }

    private TextView heading(String value) {
        TextView label = text(value, 16, Color.WHITE, true);
        if (Build.VERSION.SDK_INT >= 28) {
            label.setAccessibilityHeading(true);
        }
        return label;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout panel(LinearLayout root, String title) {
        LinearLayout layout = vertical();
        layout.setPadding(dp(16), dp(14), dp(16), dp(14));
        layout.setBackground(rounded(PANEL));
        add(root, layout, 12);
        add(layout, heading(title), 10);
        return layout;
    }

    private void add(LinearLayout target, View child, int bottomMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.bottomMargin = dp(bottomMargin);
        target.addView(child, params);
    }

    private Button button(String name, Runnable onClick) {
        Button button = new Button(this);
        button.setText(name);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setMinHeight(dp(52));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[] { -android.R.attr.state_enabled }, rounded(0xFF404A5A));
        background.addState(new int[0], rounded(RED));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), background, null));
        button.setOnClickListener(view -> onClick.run());
        return button;
    }

    private void buildScreen() {
        FrameLayout container = new FrameLayout(this);
        container.setBackgroundColor(BG);
        if (Build.VERSION.SDK_INT >= 35) {
            container.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets safe = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                return insets;
            });
        }

        LinearLayout root = vertical();
        root.setPadding(dp(18), dp(18), dp(18), dp(24));
        mainScroll = new ScrollView(this);
        mainScroll.setFillViewport(true);
        mainScroll.addView(root);
        container.addView(mainScroll, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));

        TextView title = text("SignalSOS", 40, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        add(root, title, 4);
        TextView description = text("Sinalização de emergência sem internet", 15, MUTED, false);
        description.setGravity(Gravity.CENTER);
        add(root, description, 20);

        LinearLayout signal = panel(root, "Sinalizar SOS");
        add(signal, text("Cada acionamento emite 3 ciclos. Evite direcionar a luz "
                + "a pessoas fotossensíveis.", 14, MUTED, false), 10);
        add(signal, button("Lanterna SOS", () -> startSignal(Mode.FLASH)), 8);
        add(signal, button("Tela luminosa SOS", () -> startSignal(Mode.SCREEN)), 8);
        add(signal, button("Som SOS", () -> startSignal(Mode.AUDIO)), 8);
        stopButton = button("Parar sinal", this::stopSignal);
        stopButton.setEnabled(false);
        add(signal, stopButton, 10);
        status = text("Pronto. Sinal Morse: ···−−−···", 14, MUTED, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(signal, status, 0);

        LinearLayout location = panel(root, "Minhas coordenadas GPS");
        TextView coordinates = text("Localização ainda não consultada.", 14, MUTED, false);
        coordinates.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(location, coordinates, 10);
        add(location, button("Obter coordenadas", () -> gps.request()), 8);
        Button copy = button("Copiar coordenadas", () -> gps.copy());
        Button share = button("Compartilhar localização", () -> gps.share());
        add(location, copy, 8);
        add(location, share, 0);
        gps = new GpsCoordinates(this, coordinates, share, copy);

        LinearLayout emergency = panel(root, "Discador de emergência · Brasil");
        add(emergency, button("190 · Polícia Militar", () -> dial("190")), 8);
        add(emergency, button("192 · SAMU", () -> dial("192")), 8);
        add(emergency, button("193 · Bombeiros", () -> dial("193")), 8);
        add(emergency, button("199 · Defesa Civil", () -> dial("199")), 0);
        add(root, text("O SOS é emitido no próprio aparelho. Abra o discador para ligar "
                + "ou escolha como enviar as coordenadas.", 13, MUTED, false), 0);

        screenSignal = new FrameLayout(this);
        screenSignal.setVisibility(View.GONE);
        LinearLayout screenControls = vertical();
        screenControls.setBackgroundColor(BG);
        screenControls.setPadding(dp(16), dp(10), dp(16), dp(12));
        TextView screenLabel = text("Transmitindo SOS pela tela", 14, Color.WHITE, true);
        screenLabel.setGravity(Gravity.CENTER);
        add(screenControls, screenLabel, 8);
        screenStopButton = button("Parar sinal", this::stopSignal);
        add(screenControls, screenStopButton, 0);
        screenSignal.addView(screenControls,
                new FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM));
        container.addView(screenSignal, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        setContentView(container);
    }

    private void dial(String number) {
        try {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(this, "Discador indisponível. Use outro telefone para ligar "
                    + number + ".", Toast.LENGTH_LONG).show();
        }
    }

    private boolean prepareFlash() {
        if (camera == null
                || !getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            status.setText("Lanterna indisponível. Use a tela ou o som.");
            return false;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            status.setText("Autorize o acesso à câmera para usar a lanterna.");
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
            status.setText("A lanterna está inacessível. Tente novamente ou use outro sinal.");
            return false;
        }
        if (flashId == null) {
            status.setText("Lanterna indisponível. Use a tela ou o som.");
            return false;
        }
        return true;
    }

    private boolean prepareAudio() {
        AudioManager audio = getSystemService(AudioManager.class);
        if (audio != null && (audio.isStreamMute(AudioManager.STREAM_MUSIC)
                || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0)) {
            status.setText("Aumente o volume de mídia e toque em Som SOS de novo.");
            return false;
        }
        try {
            if (tone == null) {
                tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
            }
            return true;
        } catch (RuntimeException unavailable) {
            status.setText("Som indisponível. Use a lanterna ou a tela.");
            return false;
        }
    }

    private void startSignal(Mode mode) {
        if (!finishSignal(null)
                || (mode == Mode.FLASH && !prepareFlash())
                || (mode == Mode.AUDIO && !prepareAudio())) {
            return;
        }

        activeMode = mode;
        pulseIndex = 0;
        stopButton.setEnabled(true);
        status.setText("Transmitindo SOS por " + mode.label + ".");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (mode == Mode.SCREEN) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            previousBrightness = attributes.screenBrightness;
            attributes.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL;
            getWindow().setAttributes(attributes);
            screenSignal.setBackgroundColor(Color.BLACK);
            mainScroll.setVisibility(View.INVISIBLE);
            screenSignal.setVisibility(View.VISIBLE);
            screenStopButton.requestFocus();
        }
        playNextPulse();
    }

    private void playNextPulse() {
        if (activeMode == null) {
            return;
        }
        if (pulseIndex == SOS_PULSES.size()) {
            finishSignal("3 ciclos concluídos.");
            return;
        }

        Morse.Pulse pulse = SOS_PULSES.get(pulseIndex++);
        try {
            switch (activeMode) {
                case FLASH:
                    camera.setTorchMode(flashId, pulse.on);
                    torchOn = pulse.on;
                    break;
                case SCREEN:
                    screenSignal.setBackgroundColor(pulse.on ? Color.WHITE : Color.BLACK);
                    break;
                case AUDIO:
                    if (!pulse.on) {
                        tone.stopTone();
                    } else if (!tone.startTone(ToneGenerator.TONE_DTMF_1, pulse.durationMs)) {
                        finishSignal("Som interrompido. Use a lanterna ou a tela.");
                        return;
                    }
                    break;
            }
        } catch (CameraAccessException | RuntimeException unavailable) {
            finishSignal("Sinal interrompido. Tente novamente ou use outro modo.");
            return;
        }
        handler.postDelayed(step, pulse.durationMs);
    }

    private void stopSignal() {
        finishSignal("Sinalização interrompida.");
    }

    private boolean finishSignal(String message) {
        Mode previousMode = activeMode;
        activeMode = null;
        handler.removeCallbacks(step);
        if (previousMode == Mode.AUDIO) {
            tone.stopTone();
        } else if (previousMode == Mode.SCREEN) {
            screenSignal.setVisibility(View.GONE);
            mainScroll.setVisibility(View.VISIBLE);
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.screenBrightness = previousBrightness;
            getWindow().setAttributes(attributes);
        }
        if (previousMode != null) {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        if (torchOn) {
            try {
                camera.setTorchMode(flashId, false);
                torchOn = false;
            } catch (CameraAccessException | RuntimeException unavailable) {
                message = "Lanterna sem confirmação de desligamento. Toque em Parar sinal.";
            }
        }
        stopButton.setEnabled(torchOn);
        if (message != null) {
            status.setText(message);
        }
        return !torchOn;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(requestCode, permissions, grants);
        if (requestCode == CAMERA_REQUEST) {
            if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                status.setText("Câmera autorizada. Toque em Lanterna SOS para iniciar.");
            } else {
                status.setText("Câmera sem permissão. Use a tela ou o som.");
            }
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
        finishSignal(null);
        if (tone != null) {
            tone.release();
        }
        super.onDestroy();
    }
}
