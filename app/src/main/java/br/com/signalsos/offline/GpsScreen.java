package br.com.signalsos.offline;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

final class GpsScreen {
    private static final int MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP_CONTENT = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int BG = 0xFF0C111B;
    private static final int SURFACE = 0xFF151E2B;
    private static final int SURFACE_HIGH = 0xFF202C3D;
    private static final int STROKE = 0xFF2C394C;
    private static final int TEXT = 0xFFF4F6FA;
    private static final int MUTED = 0xFFB6C1D0;
    private static final int DIM = 0xFF98A8BC;
    private static final int ACCENT = 0xFFFFB783;
    private static final int INK = 0xFF2A170D;
    private static final int GOOD = 0xFFA7E4C3;

    private final Activity activity;
    private final LinearLayout root;
    private final GpsCoordinates gps;
    private final boolean columns;
    private final TextView statusTitle;
    private final TextView statusHint;
    private final ProgressBar progress;
    private final TextView latitude;
    private final TextView longitude;
    private final LinearLayout metadata;
    private final TextView source;
    private final TextView accuracy;
    private final TextView age;
    private final Button obtain;
    private final Button copy;
    private final Button share;
    private final Button settings;
    private boolean searching;
    private GpsCoordinates.Status lastStatus;

    GpsScreen(Activity activity) {
        this.activity = activity;
        Configuration configuration = activity.getResources().getConfiguration();
        columns = configuration.screenWidthDp >= 380 && configuration.fontScale <= 1.2f;
        root = column();

        add(root, heading(R.string.gps_title, 36), 0);
        add(root, text(R.string.gps_subtitle, 15, MUTED), 6);

        LinearLayout card = column();
        pad(card, 16, 16);
        card.setBackground(outline(SURFACE, 24, STROKE));
        add(root, card, 20);

        LinearLayout cardHeader = new LinearLayout(activity);
        cardHeader.setGravity(Gravity.CENTER_VERTICAL);
        LocationMark mark = new LocationMark();
        cardHeader.addView(mark, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout headerText = column();
        LinearLayout.LayoutParams titleLayout = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
        titleLayout.setMarginStart(dp(12));
        cardHeader.addView(headerText, titleLayout);
        add(headerText, heading(R.string.gps_card_title, 19), 0);
        statusTitle = text(R.string.gps_idle, 14, MUTED);
        statusTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        statusTitle.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(headerText, statusTitle, 2);

        progress = new ProgressBar(activity);
        progress.setIndeterminateTintList(ColorStateList.valueOf(ACCENT));
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams progressLayout = new LinearLayout.LayoutParams(dp(24), dp(24));
        progressLayout.setMarginStart(dp(8));
        cardHeader.addView(progress, progressLayout);
        add(card, cardHeader, 0);

        statusHint = text(R.string.gps_idle_hint, 14, MUTED);
        add(card, statusHint, 12);

        LinearLayout axes = column();
        latitude = text(0, 19, TEXT);
        longitude = text(0, 19, TEXT);
        pair(axes, coordinateCell(R.string.gps_latitude, latitude),
                coordinateCell(R.string.gps_longitude, longitude), 8);
        add(card, axes, 14);

        metadata = column();
        LinearLayout metadataPair = column();
        accuracy = text(0, 14, TEXT);
        age = text(0, 14, TEXT);
        pair(metadataPair, metric(R.string.gps_precision, accuracy), metric(R.string.gps_age, age), 12);
        add(metadata, metadataPair, 0);
        source = text(0, 13, MUTED);
        add(metadata, source, 10);
        add(card, metadata, 14);

        obtain = button(R.string.gps_obtain, true, this::obtainOrCancel);
        add(root, obtain, 14);
        settings = button(R.string.gps_permission_settings, false, this::openSettings);
        add(root, settings, 8);

        LinearLayout export = column();
        copy = button(R.string.gps_copy, false, this::copyCoordinates);
        share = button(R.string.gps_share, false, this::shareCoordinates);
        pair(export, copy, share, 8);
        add(root, export, 8);
        add(root, text(R.string.gps_privacy, 13, DIM), 10);

        gps = new GpsCoordinates(activity, this::render);
    }

    View view() {
        return root;
    }

    void onResume() {
        gps.onResume();
    }

    void onPause() {
        gps.onPause();
    }

    void onPermissionResult() {
        gps.onPermissionResult();
    }

    private void render(GpsCoordinates.Status status, GpsFix fix, long nowNanos,
                        boolean cached, boolean searching) {
        this.searching = searching;
        lastStatus = status;
        boolean hasFix = fix != null;
        int title = status == GpsCoordinates.Status.READY && cached
                ? R.string.gps_cached_title : status.title;
        replaceText(statusTitle, activity.getText(title));
        statusTitle.setTextColor(searching ? ACCENT : hasFix && !cached ? GOOD : MUTED);
        statusHint.setVisibility(status.hint != 0 ? View.VISIBLE : View.GONE);
        if (status.hint != 0) {
            replaceText(statusHint, activity.getText(status.hint));
        }
        progress.setVisibility(searching ? View.VISIBLE : View.GONE);

        copy.setEnabled(hasFix);
        share.setEnabled(hasFix);
        replaceText(obtain, activity.getText(searching ? R.string.gps_cancel : R.string.gps_obtain));
        boolean permissionProblem = status == GpsCoordinates.Status.APPROXIMATE
                || status == GpsCoordinates.Status.DENIED;
        boolean locationOff = status == GpsCoordinates.Status.DISABLED;
        settings.setVisibility(permissionProblem || locationOff ? View.VISIBLE : View.GONE);
        replaceText(settings, activity.getText(locationOff
                ? R.string.gps_device_settings : R.string.gps_permission_settings));

        metadata.setVisibility(hasFix ? View.VISIBLE : View.GONE);
        if (!hasFix) {
            CharSequence placeholder = activity.getText(R.string.gps_placeholder);
            replaceText(latitude, placeholder);
            replaceText(longitude, placeholder);
            return;
        }
        replaceText(latitude, fix.latitudeText());
        replaceText(longitude, fix.longitudeText());
        Long meters = fix.accuracyMeters();
        replaceText(accuracy, meters == null ? activity.getText(R.string.gps_accuracy_unknown)
                : activity.getString(R.string.gps_accuracy_meters, meters));
        long minutes = fix.ageMinutes(nowNanos);
        replaceText(age, minutes == 0 ? activity.getText(R.string.gps_age_current)
                : activity.getString(R.string.gps_age_minutes, minutes));
        replaceText(source, activity.getText(cached ? R.string.gps_source_cached : R.string.gps_source_fresh));
    }

    private void obtainOrCancel() {
        if (searching) {
            gps.cancel();
        } else {
            gps.request();
        }
    }

    private void copyCoordinates() {
        gps.copy();
    }

    private void shareCoordinates() {
        gps.share();
    }

    private void openSettings() {
        Intent intent = lastStatus == GpsCoordinates.Status.DISABLED
                ? new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", activity.getPackageName(), null));
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(activity, R.string.gps_settings_error, Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout coordinateCell(int label, TextView value) {
        LinearLayout cell = metric(label, value);
        value.setTypeface(Typeface.MONOSPACE);
        value.setTextDirection(View.TEXT_DIRECTION_LTR);
        pad(cell, 12, 10);
        cell.setBackground(outline(BG, 14, STROKE));
        return cell;
    }

    private LinearLayout metric(int label, TextView value) {
        LinearLayout column = column();
        if (Build.VERSION.SDK_INT >= 28) {
            column.setScreenReaderFocusable(true);
        }
        add(column, text(label, 13, DIM), 0);
        add(column, value, 3);
        return column;
    }

    private void pair(LinearLayout container, View left, View right, int gap) {
        if (columns) {
            container.setOrientation(LinearLayout.HORIZONTAL);
            container.addView(left, new LinearLayout.LayoutParams(0, MATCH_PARENT, 1));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, MATCH_PARENT, 1);
            params.setMarginStart(dp(gap));
            container.addView(right, params);
        } else {
            add(container, left, 0);
            add(container, right, gap);
        }
    }

    private Button button(int label, boolean primary, Runnable click) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(52));
        button.setTextSize(15);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pad(button, 12, 9);

        int[] disabled = {-android.R.attr.state_enabled};
        int[] normal = {};
        button.setTextColor(new ColorStateList(new int[][] {disabled, normal},
                new int[] {DIM, primary ? INK : TEXT}));
        StateListDrawable states = new StateListDrawable();
        states.addState(disabled, outline(SURFACE, 14, STROKE));
        states.addState(normal, outline(primary ? ACCENT : SURFACE_HIGH, 14, primary ? 0 : STROKE));
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(primary ? 0x332A170D : 0x33FFFFFF), states, null));
        button.setOnClickListener(view -> click.run());
        return button;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private TextView heading(int value, int size) {
        TextView heading = text(value, size, TEXT);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        if (Build.VERSION.SDK_INT >= 28) {
            heading.setAccessibilityHeading(true);
        }
        return heading;
    }

    private TextView text(int value, int size, int color) {
        TextView text = new TextView(activity);
        if (value != 0) {
            text.setText(value);
        }
        text.setTextSize(size);
        text.setTextColor(color);
        return text;
    }

    private static void replaceText(TextView view, CharSequence text) {
        if (!TextUtils.equals(view.getText(), text)) {
            view.setText(text);
        }
    }

    private void add(LinearLayout target, View child, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(margin);
        target.addView(child, params);
    }

    private void pad(View view, int horizontal, int vertical) {
        view.setPaddingRelative(dp(horizontal), dp(vertical), dp(horizontal), dp(vertical));
    }

    private GradientDrawable outline(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) {
            drawable.setStroke(dp(1), stroke);
        }
        return drawable;
    }

    private int dp(float amount) {
        return Math.round(activity.getResources().getDisplayMetrics().density * amount);
    }

    private final class LocationMark extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        LocationMark() {
            super(activity);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            setBackground(outline(0xFF30271F, 13, 0));
            paint.setColor(ACCENT);
            paint.setStrokeWidth(dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float x = getWidth() / 2f;
            float y = getHeight() / 2f;
            int near = dp(8);
            int far = dp(11);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(x, y, near, paint);
            canvas.drawLine(x - far, y, x - near, y, paint);
            canvas.drawLine(x + near, y, x + far, y, paint);
            canvas.drawLine(x, y - far, x, y - near, paint);
            canvas.drawLine(x, y + near, x, y + far, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(x, y, dp(2), paint);
        }
    }
}
