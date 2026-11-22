package br.com.signalsos.offline;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.Consumer;

final class SignalDashboard {
    static final int BG = 0xFF0C111B;
    private static final int SURFACE = 0xFF151E2B;
    private static final int SURFACE_HIGH = 0xFF202C3D;
    private static final int STROKE = 0xFF2C394C;
    private static final int TEXT = 0xFFF4F6FA;
    private static final int MUTED = 0xFFB6C1D0;
    private static final int DIM = 0xFF98A8BC;
    private static final int ACCENT = 0xFFFFB783;
    private static final int ACCENT_INK = 0xFF2A170D;
    private static final int ACCENT_SURFACE = 0xFF392B25;
    private static final int GOOD = 0xFFA7E4C3;
    private static final int DOCK = 0xFF101823;

    private final Activity activity;
    private final boolean compact;
    private final LinearLayout shell;
    private final ScrollView[] pages = new ScrollView[3];
    private final Button[] tabs = new Button[3];
    private final Button[] modes = new Button[3];
    private final LinearLayout navigation;
    private final LinearLayout stopDock;
    private final LinearLayout progressCard;
    private final TextView status;
    private final TextView cycle;
    private final ProgressBar progress;
    private final Button stopButton;
    private int selectedPage = -1;
    private int shownCycle;

    SignalDashboard(Activity activity, View gpsPage, Consumer<MainActivity.Mode> start,
                    Runnable stop, Consumer<String> dial) {
        this.activity = activity;
        Configuration config = activity.getResources().getConfiguration();
        compact = config.screenWidthDp < 370 || config.fontScale > 1.25f;
        shell = column();
        shell.addView(header(), new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        FrameLayout main = new FrameLayout(activity);
        shell.addView(main, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f));

        LinearLayout signalPage = column();
        status = text(activity.getString(R.string.signal_ready), 13, GOOD, true);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(signalPage, hero(), 0, 22);

        progressCard = column();
        progressCard.setPadding(dp(16), dp(13), dp(16), dp(13));
        progressCard.setBackground(shape(SURFACE_HIGH, 16, STROKE));
        cycle = text("", 14, ACCENT, true);
        add(progressCard, cycle, 0, 5);
        progress = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progress.setProgressTintList(ColorStateList.valueOf(ACCENT));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(STROKE));
        progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        progress.setMax(100);
        add(progressCard, progress, 0, 0);
        progressCard.setVisibility(View.GONE);
        add(signalPage, progressCard, 0, 19);

        add(signalPage, heading(activity.getString(R.string.signal_choices), 21), 0, 10);
        add(signalPage, note(R.string.light_warning, R.drawable.ic_warning), 0, 9);
        modes[0] = actionRow(R.string.signal_flash, R.string.signal_flash_detail,
                R.drawable.ic_flashlight, () -> start.accept(MainActivity.Mode.FLASH));
        modes[1] = actionRow(R.string.signal_screen, R.string.signal_screen_detail,
                R.drawable.ic_display, () -> start.accept(MainActivity.Mode.SCREEN));
        modes[2] = actionRow(R.string.signal_audio, R.string.signal_audio_detail,
                R.drawable.ic_audio, () -> start.accept(MainActivity.Mode.AUDIO));
        for (Button mode : modes) {
            add(signalPage, mode, 0, 8);
        }

        pages[0] = scroll(signalPage);
        pages[1] = scroll(gpsPage);
        pages[2] = scroll(contacts(dial));
        for (ScrollView page : pages) {
            page.setVisibility(View.GONE);
            main.addView(page, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        }

        navigation = new LinearLayout(activity);
        navigation.setPadding(dp(12), dp(7), dp(12), dp(7));
        int[] labels = {R.string.tab_sos, R.string.tab_gps, R.string.tab_contacts};
        int[] icons = {R.drawable.ic_signal, R.drawable.ic_pin, R.drawable.ic_phone};
        for (int i = 0; i < tabs.length; i++) {
            final int page = i;
            Button tab = button(activity.getString(labels[i]), () -> showPage(page), 13, 56, 3, 5);
            float weight = compact ? (i == 2 ? 1.42f : .79f) : 1f;
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, MATCH_PARENT, weight);
            cell.setMargins(dp(3), 0, dp(3), 0);
            tabs[i] = tab;
            navigation.addView(tab, cell);
        }

        View divider = new View(activity);
        divider.setBackgroundColor(STROKE);
        shell.addView(divider, new LinearLayout.LayoutParams(MATCH_PARENT, dp(1)));
        shell.addView(navigation, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        navigation.setBackgroundColor(DOCK);

        stopDock = column();
        stopDock.setBackgroundColor(DOCK);
        stopDock.setPadding(dp(20), dp(9), dp(20), dp(12));
        stopButton = stopButton(stop);
        add(stopDock, stopButton, 0, 0);
        stopDock.setVisibility(View.GONE);
        shell.addView(stopDock, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        showPage(0);
    }

    View view() {
        return shell;
    }

    int currentPage() {
        return selectedPage;
    }

    void showPage(int page) {
        if (page < 0 || page >= pages.length || page == selectedPage) {
            return;
        }
        if (selectedPage >= 0) {
            pages[selectedPage].setVisibility(View.GONE);
        }
        selectedPage = page;
        pages[page].setVisibility(View.VISIBLE);
        int[] icons = {R.drawable.ic_signal, R.drawable.ic_pin, R.drawable.ic_phone};
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = i == page;
            int color = selected ? ACCENT : MUTED;
            Button tab = tabs[i];
            tab.setSelected(selected);
            tab.setTextColor(color);
            tab.setCompoundDrawables(null, icon(icons[i], color, 22), null, null);
            tab.setCompoundDrawablePadding(dp(3));
            tab.setBackground(ripple(shape(selected ? ACCENT_SURFACE : DOCK, 15, 0)));
        }
    }

    void goToSignalStatus() {
        pages[0].smoothScrollTo(0, 0);
    }

    void setStatus(int message) {
        status.setText(message);
        status.setTextColor(message == R.string.signal_ready || message == R.string.signal_completed
                ? GOOD : ACCENT);
    }

    void setRunning(boolean running, boolean needsStop) {
        navigation.setVisibility(needsStop ? View.GONE : View.VISIBLE);
        stopDock.setVisibility(needsStop ? View.VISIBLE : View.GONE);
        progressCard.setVisibility(running ? View.VISIBLE : View.GONE);
        for (Button mode : modes) {
            mode.setEnabled(!needsStop);
            mode.setAlpha(needsStop ? .65f : 1f);
        }
    }

    void updateProgress(int number, int percent) {
        if (shownCycle != number) {
            cycle.setText(activity.getString(R.string.signal_progress, number, Morse.SOS_REPETITIONS));
            shownCycle = number;
        }
        progress.setProgress(percent);
    }

    LinearLayout screenControls(Runnable stop) {
        LinearLayout controls = column();
        controls.setBackgroundColor(DOCK);
        controls.setPadding(dp(20), dp(13), dp(20), dp(13));
        TextView label = text(activity.getString(R.string.signal_running_screen), 15, TEXT, true);
        label.setGravity(Gravity.CENTER);
        add(controls, label, 0, 7);
        add(controls, stopButton(stop), 0, 0);
        return controls;
    }

    private View header() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(8), dp(20), dp(13));

        TextView brand = text(activity.getString(R.string.app_name), 20, TEXT, true);
        brand.setCompoundDrawables(plaque(R.drawable.ic_signal, true, 38), null, null, null);
        brand.setCompoundDrawablePadding(dp(10));
        brand.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(brand, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));

        TextView offline = text(activity.getString(R.string.works_offline), 12, GOOD, true);
        offline.setGravity(Gravity.CENTER);
        offline.setPadding(dp(9), dp(6), dp(9), dp(6));
        offline.setBackground(shape(0xFF192B2B, 14, 0xFF304745));
        LinearLayout.LayoutParams align = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        if (compact) {
            LinearLayout stack = column();
            row.setPadding(dp(20), dp(8), dp(20), 0);
            add(stack, row, 0, 4);
            align.setMarginStart(dp(20));
            align.setMarginEnd(dp(20));
            align.bottomMargin = dp(13);
            stack.addView(offline, align);
            return stack;
        }
        align.setMarginStart(dp(8));
        row.addView(offline, align);
        return row;
    }

    private View hero() {
        FrameLayout card = new HeroCard();
        LinearLayout copy = column();
        copy.setPadding(dp(19), dp(19), dp(19), dp(16));
        copy.setMinimumHeight(dp(208));
        TextView title = heading(activity.getString(R.string.signal_title), 35);
        title.setLetterSpacing(-.035f);
        add(copy, title, 0, 7);
        TextView summary = text(activity.getString(R.string.signal_summary), 14, TEXT, false);
        add(copy, summary, 0, 5);
        TextView morse = text(activity.getString(R.string.signal_morse), 17, ACCENT, true);
        morse.setTypeface(Typeface.MONOSPACE);
        morse.setContentDescription(activity.getString(R.string.signal_morse_description));
        add(copy, morse, 0, 8);
        add(copy, status, 0, 0);
        card.addView(copy, new FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        return card;
    }

    private final class HeroCard extends FrameLayout {
        private final Bitmap beacon = ((BitmapDrawable) activity.getDrawable(R.drawable.signal_beacon))
                .getBitmap();
        private final RectF imageBounds = new RectF();
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final GradientDrawable shade = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[] {0xF0101722, 0xB0101722, compact ? 0x80101722 : 0x10101722});

        HeroCard() {
            super(activity);
            setBackground(shape(SURFACE, 24, 0));
            setClipToOutline(true);
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            float scale = Math.max((float) width / beacon.getWidth(),
                    (float) height / beacon.getHeight());
            float scaledWidth = scale * beacon.getWidth();
            float scaledHeight = scale * beacon.getHeight();
            float left = (width - scaledWidth) / 2f;
            float top = (height - scaledHeight) / 2f;
            imageBounds.set(left, top, left + scaledWidth, top + scaledHeight);
            shade.setBounds(0, 0, width, height);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            canvas.drawBitmap(beacon, null, imageBounds, paint);
            shade.draw(canvas);
            super.dispatchDraw(canvas);
        }
    }

    private View contacts(Consumer<String> dial) {
        LinearLayout page = column();
        LinearLayout lead = column();
        lead.setPadding(dp(18), dp(17), dp(18), dp(19));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {0xFF302723, SURFACE, SURFACE});
        background.setCornerRadius(dp(24));
        background.setStroke(dp(1), STROKE);
        lead.setBackground(background);
        TextView region = text(activity.getString(R.string.contacts_region), 12, ACCENT, true);
        region.setLetterSpacing(.14f);
        add(lead, region, 0, 6);
        TextView title = heading(activity.getString(R.string.contacts_title), 32);
        title.setLetterSpacing(-.03f);
        add(lead, title, 0, 8);
        add(lead, text(activity.getString(R.string.contacts_intro), 15, MUTED, false), 0, 0);
        add(page, lead, 0, 18);

        add(page, actionRow(R.string.contact_police, R.string.contact_police_detail,
                R.drawable.ic_phone, () -> dial.accept("190")), 0, 8);
        add(page, actionRow(R.string.contact_samu, R.string.contact_samu_detail,
                R.drawable.ic_phone, () -> dial.accept("192")), 0, 8);
        add(page, actionRow(R.string.contact_fire, R.string.contact_fire_detail,
                R.drawable.ic_phone, () -> dial.accept("193")), 0, 8);
        add(page, actionRow(R.string.contact_civil, R.string.contact_civil_detail,
                R.drawable.ic_phone, () -> dial.accept("199")), 0, 8);
        add(page, note(R.string.contacts_manual, R.drawable.ic_phone), 6, 0);
        return page;
    }

    private View note(int content, int symbol) {
        TextView view = text(activity.getString(content), 13, MUTED, false);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(dp(12), dp(10), dp(12), dp(10));
        view.setCompoundDrawables(icon(symbol, ACCENT, 19), null, null, null);
        view.setCompoundDrawablePadding(dp(9));
        view.setBackground(shape(SURFACE, 14, STROKE));
        return view;
    }

    private ScrollView scroll(View page) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(20), 0, dp(20), dp(15));
        scroll.setVerticalScrollBarEnabled(false);
        FrameLayout center = new FrameLayout(activity);
        int maxWidth = dp(572);
        LinearLayout inner = new LinearLayout(activity) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int width = Math.min(View.MeasureSpec.getSize(widthMeasureSpec), maxWidth);
                super.onMeasure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                        heightMeasureSpec);
            }
        };
        inner.setOrientation(LinearLayout.VERTICAL);
        add(inner, page, 0, 0);
        center.addView(inner, new FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        scroll.addView(center, new ScrollView.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        return scroll;
    }

    private Button actionRow(int titleId, int detailId, int symbol, Runnable action) {
        String title = activity.getString(titleId);
        String detail = activity.getString(detailId);
        SpannableString caption = new SpannableString(title + "\n" + detail);
        int split = title.length() + 1;
        caption.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        caption.setSpan(new ForegroundColorSpan(MUTED), split, caption.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        caption.setSpan(new RelativeSizeSpan(.81f), split, caption.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        Button row = button(caption, action, 16, 64, 12, 8);
        row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        row.setCompoundDrawables(plaque(symbol, true, 42), null, icon(R.drawable.ic_chevron, DIM, 18), null);
        row.setCompoundDrawablePadding(dp(11));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] { -android.R.attr.state_enabled }, shape(DOCK, 17, STROKE));
        states.addState(new int[0], shape(SURFACE, 17, STROKE));
        row.setBackground(ripple(states));
        return row;
    }

    private Button stopButton(Runnable action) {
        Button control = button(activity.getString(R.string.signal_stop), action, 16, 54, 16, 8);
        control.setTextColor(ACCENT_INK);
        control.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        control.setBackground(ripple(shape(ACCENT, 17, 0)));
        control.setCompoundDrawables(icon(R.drawable.ic_stop, ACCENT_INK, 22), null, null, null);
        control.setCompoundDrawablePadding(dp(10));
        return control;
    }

    private Button button(CharSequence label, Runnable action, int size, int minHeight,
                          int horizontal, int vertical) {
        Button button = new Button(activity);
        button.setText(label);
        button.setTextSize(size);
        button.setAllCaps(false);
        button.setTextColor(TEXT);
        button.setLetterSpacing(0f);
        button.setMinimumHeight(dp(minHeight));
        button.setMinHeight(dp(minHeight));
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(horizontal), dp(vertical), dp(horizontal), dp(vertical));
        button.setStateListAnimator(null);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private TextView heading(String content, int size) {
        TextView view = text(content, size, TEXT, true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            view.setAccessibilityHeading(true);
        }
        return view;
    }

    private TextView text(String content, int size, int color, boolean emphasis) {
        TextView view = new TextView(activity);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", emphasis ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBaselineAligned(false);
        return layout;
    }

    private void add(LinearLayout parent, View child, int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        parent.addView(child, params);
    }

    private Drawable plaque(int symbol, boolean warm, int size) {
        LayerDrawable layer = new LayerDrawable(new Drawable[] {
                shape(warm ? ACCENT_SURFACE : SURFACE_HIGH, 12, 0),
                icon(symbol, warm ? ACCENT : MUTED, 22)
        });
        int inset = dp((size - 22) / 2f);
        layer.setLayerInset(1, inset, inset, inset, inset);
        layer.setBounds(0, 0, dp(size), dp(size));
        return layer;
    }

    private Drawable icon(int resource, int color, int size) {
        Drawable drawable = activity.getDrawable(resource).mutate();
        drawable.setTint(color);
        drawable.setBounds(0, 0, dp(size), dp(size));
        return drawable;
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(radius));
        if (stroke != 0) {
            result.setStroke(dp(1), stroke);
        }
        return result;
    }

    private RippleDrawable ripple(Drawable background) {
        return new RippleDrawable(ColorStateList.valueOf(0x2EFFFFFF), background, null);
    }

    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
