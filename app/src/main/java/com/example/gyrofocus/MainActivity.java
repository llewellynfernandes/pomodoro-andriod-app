package com.example.gyrofocus;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.Window;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String PREFS = "gyro_focus_prefs";
    private static final String KEY_COMPLETED = "completed_sessions";
    private static final String KEY_DURATION_MINUTES = "duration_minutes";
    private static final long SECOND = 1000L;
    private static final long MINUTE = 60L * SECOND;
    private static final int MIN_DURATION = 1;
    private static final int MAX_DURATION = 120;
    private static final int DEFAULT_DURATION = 25;
    private static final int BACKGROUND_START = Color.rgb(17, 19, 24);
    private static final int BACKGROUND_END = Color.rgb(28, 32, 40);
    private static final int FOREGROUND = Color.rgb(242, 238, 232);
    private static final int MUTED = Color.argb(178, 242, 238, 232);
    private static final int ACCENT = Color.rgb(215, 180, 106);

    private CountDownTimer countDownTimer;
    private SharedPreferences preferences;
    private FrameLayout root;
    private FrameLayout pickerOverlay;
    private LinearLayout pickerSheet;
    private TextView clockText;
    private TextView sessionText;
    private TextView timerText;
    private TextView statusText;
    private TextView durationPreview;
    private SeekBar durationSlider;
    private Button startPauseButton;
    private Button resetButton;
    private Typeface tenorite;
    private Typeface tenoriteBold;
    private int selectedMinutes = DEFAULT_DURATION;
    private int completedSessions = 0;
    private long timerRemainingMs = DEFAULT_DURATION * MINUTE;
    private boolean timerRunning = false;
    private boolean timerPaused = false;
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            clockText.setText(clockFormat.format(new Date()));
            clockText.postDelayed(this, SECOND);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        tenorite = Typeface.create("tenorite", Typeface.NORMAL);
        tenoriteBold = Typeface.create("tenorite", Typeface.BOLD);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        selectedMinutes = preferences.getInt(KEY_DURATION_MINUTES, DEFAULT_DURATION);
        completedSessions = preferences.getInt(KEY_COMPLETED, 0);
        timerRemainingMs = selectedMinutes * MINUTE;

        buildUi();
        applyTheme();
        updateSessionText();
        updateTimerText(timerRemainingMs);
        statusText.setText("Ready");
    }

    @Override
    protected void onResume() {
        super.onResume();
        clockText.post(clockTicker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        clockText.removeCallbacks(clockTicker);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setPadding(dp(22), dp(56), dp(22), dp(28));
        setContentView(root);

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(screen, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        clockText = new TextView(this);
        clockText.setGravity(Gravity.CENTER);
        clockText.setTextSize(38);
        clockText.setTypeface(tenoriteBold);
        clockText.setIncludeFontPadding(false);
        screen.addView(clockText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        sessionText = new TextView(this);
        sessionText.setGravity(Gravity.CENTER);
        sessionText.setTextSize(14);
        sessionText.setTypeface(tenorite);
        LinearLayout.LayoutParams sessionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        sessionParams.setMargins(0, dp(10), 0, 0);
        screen.addView(sessionText, sessionParams);

        LinearLayout centerStack = new LinearLayout(this);
        centerStack.setOrientation(LinearLayout.VERTICAL);
        centerStack.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams centerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
        );
        centerParams.setMargins(0, dp(18), 0, dp(18));
        screen.addView(centerStack, centerParams);

        timerText = new TextView(this);
        timerText.setGravity(Gravity.CENTER);
        timerText.setTextSize(58);
        timerText.setTypeface(tenoriteBold);
        timerText.setIncludeFontPadding(false);
        timerText.setSingleLine(true);
        timerText.setOnClickListener(view -> openPickerOverlay());
        centerStack.addView(timerText, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        statusText = new TextView(this);
        statusText.setGravity(Gravity.CENTER);
        statusText.setTextSize(15);
        statusText.setTypeface(tenorite);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        statusParams.setMargins(0, dp(12), 0, dp(20));
        centerStack.addView(statusText, statusParams);

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        controlsParams.setMargins(0, dp(8), 0, 0);
        centerStack.addView(controls, controlsParams);

        startPauseButton = createControlButton("Start");
        resetButton = createControlButton("Reset");
        startPauseButton.setOnClickListener(view -> toggleStartPause());
        resetButton.setOnClickListener(view -> resetCurrentTimer());
        controls.addView(startPauseButton, controlButtonParams());
        controls.addView(resetButton, controlButtonParams());

        buildPickerOverlay();
    }

    private void buildPickerOverlay() {
        pickerOverlay = new FrameLayout(this);
        pickerOverlay.setVisibility(View.GONE);
        pickerOverlay.setBackgroundColor(Color.argb(210, 7, 8, 11));
        pickerOverlay.setOnClickListener(view -> closePickerOverlay(false));
        root.addView(pickerOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        pickerSheet = new LinearLayout(this);
        pickerSheet.setOrientation(LinearLayout.VERTICAL);
        pickerSheet.setGravity(Gravity.CENTER);
        pickerSheet.setPadding(dp(24), dp(22), dp(24), dp(24));
        pickerSheet.setOnClickListener(view -> {
            // Consume taps inside the sheet so the dimmed backdrop can close on outside taps.
        });
        GradientDrawable sheetBackground = new GradientDrawable();
        sheetBackground.setCornerRadii(new float[]{
                dp(24), dp(24), dp(24), dp(24),
                0f, 0f, 0f, 0f
        });
        sheetBackground.setColor(Color.rgb(24, 27, 34));
        sheetBackground.setStroke(dp(1), Color.argb(76, Color.red(FOREGROUND), Color.green(FOREGROUND), Color.blue(FOREGROUND)));
        pickerSheet.setBackground(sheetBackground);
        pickerOverlay.addView(pickerSheet, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
        ));

        TextView title = new TextView(this);
        title.setText("Set Timer");
        title.setGravity(Gravity.CENTER);
        title.setTextSize(20);
        title.setTypeface(tenoriteBold);
        title.setTextColor(FOREGROUND);
        pickerSheet.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        durationPreview = new TextView(this);
        durationPreview.setGravity(Gravity.CENTER);
        durationPreview.setTextSize(44);
        durationPreview.setTypeface(tenoriteBold);
        durationPreview.setTextColor(FOREGROUND);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        previewParams.setMargins(0, dp(14), 0, dp(10));
        pickerSheet.addView(durationPreview, previewParams);

        durationSlider = new SeekBar(this);
        durationSlider.setMax(MAX_DURATION - MIN_DURATION);
        durationSlider.setProgress(selectedMinutes - MIN_DURATION);
        durationSlider.setProgressTintList(ColorStateList.valueOf(ACCENT));
        durationSlider.setThumbTintList(ColorStateList.valueOf(ACCENT));
        durationSlider.setProgressBackgroundTintList(ColorStateList.valueOf(Color.argb(48, Color.red(FOREGROUND), Color.green(FOREGROUND), Color.blue(FOREGROUND))));
        durationSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateDurationPreview(progress + MIN_DURATION);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                // No-op.
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                // No-op.
            }
        });
        LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
        );
        sliderParams.setMargins(0, 0, 0, dp(16));
        pickerSheet.addView(durationSlider, sliderParams);

        LinearLayout presets = new LinearLayout(this);
        presets.setGravity(Gravity.CENTER);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams presetRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        presetRowParams.setMargins(0, 0, 0, dp(18));
        pickerSheet.addView(presets, presetRowParams);

        int[] presetValues = new int[]{15, 25, 30, 50, 60};
        for (int value : presetValues) {
            Button presetButton = createPresetButton(value);
            presets.addView(presetButton, presetButtonParams());
        }

        Button setButton = createControlButton("Set");
        styleControlButton(setButton);
        setButton.setOnClickListener(view -> closePickerOverlay(true));
        pickerSheet.addView(setButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
        ));
    }

    private void openPickerOverlay() {
        if (timerRunning && !timerPaused) {
            statusText.setText("Pause or reset to change time");
            return;
        }

        durationSlider.setProgress(selectedMinutes - MIN_DURATION);
        updateDurationPreview(selectedMinutes);
        pickerOverlay.setVisibility(View.VISIBLE);
        pickerOverlay.setAlpha(0f);
        pickerSheet.setTranslationY(dp(260));
        pickerOverlay.animate().alpha(1f).setDuration(160).start();
        pickerSheet.animate().translationY(0f).setDuration(220).start();
    }

    private void closePickerOverlay(boolean applySelection) {
        if (applySelection) {
            selectedMinutes = durationSlider.getProgress() + MIN_DURATION;
            preferences.edit().putInt(KEY_DURATION_MINUTES, selectedMinutes).apply();
            stopTimer();
            timerPaused = false;
            timerRemainingMs = selectedMinutes * MINUTE;
            updateTimerText(timerRemainingMs);
            startPauseButton.setText("Start");
            statusText.setText("Ready");
        }
        pickerSheet.animate().translationY(pickerSheet.getHeight()).setDuration(180).start();
        pickerOverlay.animate()
                .alpha(0f)
                .setDuration(180)
                .withEndAction(() -> pickerOverlay.setVisibility(View.GONE))
                .start();
    }

    private void updateDurationPreview(int minutes) {
        durationPreview.setText(String.format(Locale.getDefault(), "%d min", minutes));
    }

    private void toggleStartPause() {
        if (!timerRunning) {
            if (timerRemainingMs <= 0L) {
                timerRemainingMs = selectedMinutes * MINUTE;
                updateTimerText(timerRemainingMs);
            }
            startPauseButton.setText("Pause");
            statusText.setText("Focus session");
            startTimer(timerRemainingMs);
            return;
        }

        if (timerPaused) {
            startPauseButton.setText("Pause");
            statusText.setText("Focus session");
            startTimer(timerRemainingMs);
            return;
        }

        stopTimer();
        timerRunning = true;
        timerPaused = true;
        startPauseButton.setText("Resume");
        statusText.setText("Paused");
    }

    private void startTimer(long durationMs) {
        timerRemainingMs = durationMs;
        timerRunning = true;
        timerPaused = false;
        updateTimerText(timerRemainingMs);
        countDownTimer = new CountDownTimer(durationMs, 250L) {
            @Override
            public void onTick(long millisUntilFinished) {
                timerRemainingMs = millisUntilFinished;
                updateTimerText(timerRemainingMs);
            }

            @Override
            public void onFinish() {
                timerRemainingMs = 0L;
                timerRunning = false;
                timerPaused = false;
                updateTimerText(0L);
                completedSessions += 1;
                preferences.edit().putInt(KEY_COMPLETED, completedSessions).apply();
                statusText.setText("Session complete");
                startPauseButton.setText("Start");
                updateSessionText();
                vibrateDone();
            }
        }.start();
    }

    private void resetCurrentTimer() {
        stopTimer();
        timerPaused = false;
        timerRemainingMs = selectedMinutes * MINUTE;
        updateTimerText(timerRemainingMs);
        startPauseButton.setText("Start");
        statusText.setText("Ready");
    }

    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        timerRunning = false;
    }

    private void updateTimerText(long remainingMs) {
        long totalSeconds = Math.max(0L, (remainingMs + 999L) / SECOND);
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        timerText.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
    }

    private void updateSessionText() {
        String label = completedSessions == 1 ? "session" : "sessions";
        sessionText.setText(String.format(Locale.getDefault(), "%d completed %s", completedSessions, label));
    }

    private Button createControlButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(tenoriteBold);
        button.setMinHeight(dp(46));
        button.setGravity(Gravity.CENTER);
        return button;
    }

    private Button createPresetButton(int minutes) {
        Button button = createControlButton(String.valueOf(minutes));
        button.setTextSize(13);
        button.setOnClickListener(view -> durationSlider.setProgress(minutes - MIN_DURATION));
        stylePresetButton(button);
        return button;
    }

    private LinearLayout.LayoutParams controlButtonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(126), dp(48));
        params.setMargins(dp(8), 0, dp(8), 0);
        return params;
    }

    private LinearLayout.LayoutParams presetButtonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(40), 1f);
        params.setMargins(dp(4), 0, dp(4), 0);
        return params;
    }

    private void applyTheme() {
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BACKGROUND_START, BACKGROUND_END}
        );
        getWindow().setStatusBarColor(BACKGROUND_START);
        getWindow().setNavigationBarColor(BACKGROUND_END);
        getWindow().getDecorView().setBackground(background);

        clockText.setTextColor(FOREGROUND);
        sessionText.setTextColor(MUTED);
        timerText.setTextColor(FOREGROUND);
        statusText.setTextColor(MUTED);
        styleControlButton(startPauseButton);
        styleControlButton(resetButton);
    }

    private void styleControlButton(Button button) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(24));
        shape.setColor(Color.argb(26, Color.red(FOREGROUND), Color.green(FOREGROUND), Color.blue(FOREGROUND)));
        shape.setStroke(dp(1), Color.argb(72, Color.red(FOREGROUND), Color.green(FOREGROUND), Color.blue(FOREGROUND)));
        button.setTextColor(FOREGROUND);
        button.setBackground(shape);
    }

    private void stylePresetButton(Button button) {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(20));
        shape.setColor(Color.argb(18, Color.red(FOREGROUND), Color.green(FOREGROUND), Color.blue(FOREGROUND)));
        shape.setStroke(dp(1), Color.argb(52, Color.red(FOREGROUND), Color.green(FOREGROUND), Color.blue(FOREGROUND)));
        button.setTextColor(FOREGROUND);
        button.setBackground(shape);
    }

    @SuppressWarnings("deprecation")
    private void vibrateDone() {
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 180, 90, 260}, -1));
        } else {
            vibrator.vibrate(new long[]{0, 180, 90, 260}, -1);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
