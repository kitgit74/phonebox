package com.phonebox.clock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final long WEATHER_REFRESH_MS = 30L * 60L * 1000L; // 30 min
    private static final long BURN_IN_SHIFT_MS = 60L * 1000L; // 1 min

    private static final String[] DAYS_UK = new String[] {
            "неділя", "понеділок", "вівторок", "середа", "четвер", "п'ятниця", "субота"
    };

    private static final String[] MONTHS_UK = new String[] {
            "січня", "лютого", "березня", "квітня", "травня", "червня",
            "липня", "серпня", "вересня", "жовтня", "листопада", "грудня"
    };

    private static final String[][] PRESET_CITIES = new String[][] {
            { "Calcroci di Camponogara", "45.3851", "12.0975" },
            { "Київ", "50.4501", "30.5234" },
            { "Львів", "49.8397", "24.0297" },
            { "Одеса", "46.4825", "30.7233" },
            { "Venezia", "45.4408", "12.3155" },
            { "Padova", "45.4064", "11.8768" },
            { "Харків", "49.9935", "36.2304" },
            { "Івано-Франківськ", "48.9226", "24.7111" }
    };

    private Prefs prefs;
    private Handler handler;

    private View rootContainer;
    private View contentContainer;
    private TextView timeText;
    private TextView secondsText;
    private TextView dateText;
    private View weatherCorner;
    private WeatherIconView weatherIcon;
    private TextView tempText;
    private TextView batteryText;
    private TextView settingsBtn;

    private int shiftStep = 0;
    private boolean isFetchingWeather = false;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            long now = System.currentTimeMillis();
            long delay = 1000L - (now % 1000L);
            handler.postDelayed(this, delay);
        }
    };

    private final Runnable weatherTick = new Runnable() {
        @Override
        public void run() {
            refreshWeather(false);
            handler.postDelayed(this, WEATHER_REFRESH_MS);
        }
    };

    private final Runnable burnInTick = new Runnable() {
        @Override
        public void run() {
            shiftStep = (shiftStep + 1) % 4;
            float offset = 4f * getResources().getDisplayMetrics().density;
            float dx = (shiftStep == 1 || shiftStep == 2) ? offset : -offset;
            float dy = (shiftStep == 2 || shiftStep == 3) ? offset : -offset;
            contentContainer.setTranslationX(dx);
            contentContainer.setTranslationY(dy);
            handler.postDelayed(this, BURN_IN_SHIFT_MS);
        }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            if (level >= 0 && scale > 0) {
                int pct = Math.round(level * 100f / scale);
                batteryText.setText((charging ? "⚡ " : "") + pct + "%");
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        prefs = new Prefs(this);
        handler = new Handler(Looper.getMainLooper());

        rootContainer = findViewById(R.id.rootContainer);
        contentContainer = findViewById(R.id.contentContainer);
        timeText = (TextView) findViewById(R.id.timeText);
        secondsText = (TextView) findViewById(R.id.secondsText);
        dateText = (TextView) findViewById(R.id.dateText);
        weatherCorner = findViewById(R.id.weatherCorner);
        weatherIcon = (WeatherIconView) findViewById(R.id.weatherIcon);
        tempText = (TextView) findViewById(R.id.tempText);
        batteryText = (TextView) findViewById(R.id.batteryText);
        settingsBtn = (TextView) findViewById(R.id.settingsBtn);

        adjustFontSizes();
        applyPreferences();

        WeatherData cached = prefs.loadCachedWeather();
        if (cached != null) {
            renderWeather(cached);
        }

        weatherCorner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshWeather(true);
            }
        });

        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettingsDialog();
            }
        });

        rootContainer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideSystemUI();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();
        applyBrightness(prefs.getBrightness());
        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(weatherTick);
        handler.removeCallbacks(burnInTick);

        updateClock();
        handler.post(clockTick);
        handler.postDelayed(burnInTick, BURN_IN_SHIFT_MS);

        WeatherData cached = prefs.loadCachedWeather();
        boolean needsRefresh = cached == null
                || (System.currentTimeMillis() - cached.updatedAtMillis) > WEATHER_REFRESH_MS;
        if (needsRefresh) {
            refreshWeather(false);
        }
        handler.postDelayed(weatherTick, WEATHER_REFRESH_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(weatherTick);
        handler.removeCallbacks(burnInTick);
        try {
            unregisterReceiver(batteryReceiver);
        } catch (Exception ignored) {}
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUI();
        }
    }

    private void hideSystemUI() {
        View decor = getWindow().getDecorView();
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_FULLSCREEN;
        if (Build.VERSION.SDK_INT >= 19) {
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LOW_PROFILE;
        }
        decor.setSystemUiVisibility(flags);
    }

    private void adjustFontSizes() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float widthDp = dm.widthPixels / dm.density;
        float heightDp = dm.heightPixels / dm.density;

        // Initial sizing based on display metrics
        float timeSp = Math.min(widthDp * 0.24f, heightDp * 0.44f);
        timeSp = Math.max(64f, Math.min(190f, timeSp));
        timeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, timeSp);
        secondsText.setTextSize(TypedValue.COMPLEX_UNIT_SP, timeSp * 0.28f);

        float dateSp = Math.max(13f, Math.min(26f, heightDp * 0.056f));
        dateText.setTextSize(TypedValue.COMPLEX_UNIT_SP, dateSp);

        float tempSp = Math.max(18f, Math.min(28f, heightDp * 0.064f));
        tempText.setTextSize(TypedValue.COMPLEX_UNIT_SP, tempSp);

        // Re-fit dynamically to the exact rendered screen dimensions
        contentContainer.post(new Runnable() {
            @Override
            public void run() {
                fitToContainer();
            }
        });
    }

    private void fitToContainer() {
        int cw = contentContainer.getWidth();
        int ch = contentContainer.getHeight();
        if (cw <= 0 || ch <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;

        // 1) Auto-scale weather corner to ~46% of actual screen height
        int iconPx = Math.max(Math.round(90f * density), Math.min(Math.round(200f * density), Math.round(ch * 0.46f)));
        int badgePx = Math.max(Math.round(44f * density), Math.round(iconPx * 0.38f));
        android.view.ViewGroup.LayoutParams cornerLp = weatherCorner.getLayoutParams();
        cornerLp.width = iconPx + Math.round(badgePx * 0.48f);
        cornerLp.height = iconPx;
        weatherCorner.setLayoutParams(cornerLp);

        android.view.ViewGroup.LayoutParams iconLp = weatherIcon.getLayoutParams();
        iconLp.width = iconPx;
        iconLp.height = iconPx;
        weatherIcon.setLayoutParams(iconLp);

        android.widget.FrameLayout.LayoutParams tempLp =
                (android.widget.FrameLayout.LayoutParams) tempText.getLayoutParams();
        tempLp.width = badgePx;
        tempLp.height = badgePx;
        tempLp.bottomMargin = Math.round(iconPx * 0.09f);
        tempLp.leftMargin = Math.round(badgePx * 0.14f);
        tempText.setLayoutParams(tempLp);
        tempText.setTextSize(TypedValue.COMPLEX_UNIT_PX, badgePx * 0.38f);

        // 2) Fit clock so time + date always stay cleanly inside screen height and width
        float maxTimeWidth = cw * 0.80f;
        float maxTimePx = Math.min(ch * 0.46f, maxTimeWidth / 2.65f);
        float timePx = Math.max(48f * density, Math.min(200f * scaledDensity, maxTimePx));
        timeText.setTextSize(TypedValue.COMPLEX_UNIT_PX, timePx);
        secondsText.setTextSize(TypedValue.COMPLEX_UNIT_PX, timePx * 0.28f);

        // 3) Measure actual Ukrainian date text and shrink if needed so it never clips
        float maxDateWidth = cw * 0.82f;
        float datePx = Math.max(13f * scaledDensity, Math.min(28f * scaledDensity, ch * 0.068f));
        String sample = "понеділок, 28 листопада";
        String current = dateText.getText() != null ? dateText.getText().toString() : sample;
        String longest = current.length() > sample.length() ? current : sample;
        dateText.setTextSize(TypedValue.COMPLEX_UNIT_PX, datePx);
        float measured = dateText.getPaint().measureText(longest);
        if (measured > maxDateWidth && measured > 0f) {
            datePx = Math.max(12f * scaledDensity, datePx * (maxDateWidth / measured));
            dateText.setTextSize(TypedValue.COMPLEX_UNIT_PX, datePx);
        }
    }

    private void applyPreferences() {
        int color = prefs.getClockColor();
        timeText.setTextColor(color);
        secondsText.setTextColor(withAlpha(color, 0x88));
        dateText.setTextColor(withAlpha(color, 0x88));
        tempText.setTextColor(withAlpha(color, 0xCC));
        secondsText.setVisibility(prefs.isShowSeconds() ? View.VISIBLE : View.GONE);
        applyBrightness(prefs.getBrightness());
    }

    private void applyBrightness(int percent) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        float b = Math.max(0.05f, Math.min(1.0f, percent / 100f));
        lp.screenBrightness = b;
        getWindow().setAttributes(lp);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private void updateClock() {
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);
        int second = cal.get(Calendar.SECOND);

        timeText.setText(String.format(Locale.US, "%02d:%02d", hour, minute));
        secondsText.setText(String.format(Locale.US, "%02d", second));

        int dow = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH);
        if (dow >= 0 && dow < DAYS_UK.length && month >= 0 && month < MONTHS_UK.length) {
            dateText.setText(DAYS_UK[dow] + ", " + day + " " + MONTHS_UK[month]);
        }
    }

    private void refreshWeather(final boolean showFeedback) {
        if (isFetchingWeather) return;
        isFetchingWeather = true;

        final double lat = prefs.getLat();
        final double lon = prefs.getLon();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final WeatherData data = WeatherService.fetchWeather(lat, lon);
                    prefs.saveWeather(data);
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            isFetchingWeather = false;
                            renderWeather(data);
                            if (showFeedback) {
                                Toast.makeText(MainActivity.this,
                                        prefs.getCity() + ": " + Math.round(data.temperature) + "° "
                                                + WeatherData.describeCode(data.weatherCode, data.isDay),
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (final Exception e) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            isFetchingWeather = false;
                            if (showFeedback) {
                                Toast.makeText(MainActivity.this, "Не вдалося оновити погоду", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void renderWeather(WeatherData data) {
        long tempRounded = Math.round(data.temperature);
        String sign = tempRounded > 0 ? "+" : "";
        tempText.setText(sign + tempRounded + "°");
        weatherIcon.setWeather(data.weatherCode, data.isDay);
    }

    private void showSettingsDialog() {
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        ScrollView scroll = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad, pad / 2, pad, pad / 2);
        scroll.addView(layout);

        // City input
        TextView cityLabel = makeLabel("Місто для погоди:");
        layout.addView(cityLabel);

        final EditText cityInput = new EditText(this);
        cityInput.setText(prefs.getCity());
        cityInput.setSingleLine(true);
        cityInput.setHint("Введіть назву міста");
        layout.addView(cityInput);

        // Quick pick Ukrainian cities (2 rows of 4)
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < PRESET_CITIES.length; i++) {
            final String name = PRESET_CITIES[i][0];
            Button b = new Button(this);
            b.setText(name.equals("Calcroci di Camponogara") ? "Calcroci"
                    : name.equals("Івано-Франківськ") ? "Ів.-Фр." : name);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cityInput.setText(name);
                }
            });
            if (i < 4) row1.addView(b);
            else row2.addView(b);
        }
        layout.addView(row1);
        layout.addView(row2);

        // Brightness slider
        final TextView brightLabel = makeLabel("Яскравість екрана: " + prefs.getBrightness() + "%");
        layout.addView(brightLabel);
        final SeekBar brightSeek = new SeekBar(this);
        brightSeek.setMax(95); // maps to 5..100
        brightSeek.setProgress(Math.max(0, prefs.getBrightness() - 5));
        brightSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = progress + 5;
                brightLabel.setText("Яскравість екрана: " + val + "%");
                applyBrightness(val);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        layout.addView(brightSeek);

        // Seconds toggle
        final CheckBox secondsCheck = new CheckBox(this);
        secondsCheck.setText("Показувати секунди");
        secondsCheck.setTextColor(Color.WHITE);
        secondsCheck.setChecked(prefs.isShowSeconds());
        layout.addView(secondsCheck);

        // Color selector
        layout.addView(makeLabel("Колір годинника:"));
        final int[] selectedColor = new int[] { prefs.getColorIndex() };
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button[] colorButtons = new Button[Prefs.CLOCK_COLORS.length];
        for (int i = 0; i < Prefs.CLOCK_COLORS.length; i++) {
            final int idx = i;
            Button cb = new Button(this);
            cb.setText(Prefs.COLOR_NAMES[i]);
            cb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            cb.setTextColor(Prefs.CLOCK_COLORS[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            cb.setLayoutParams(lp);
            cb.setAlpha(idx == selectedColor[0] ? 1.0f : 0.45f);
            cb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectedColor[0] = idx;
                    for (int j = 0; j < colorButtons.length; j++) {
                        colorButtons[j].setAlpha(j == idx ? 1.0f : 0.45f);
                    }
                }
            });
            colorButtons[i] = cb;
            colorRow.addView(cb);
        }
        layout.addView(colorRow);

        // GitHub update button
        final String currentVersion = getCurrentVersionName();
        layout.addView(makeLabel("Оновлення (версія " + currentVersion + "):"));
        Button updateBtn = new Button(this);
        updateBtn.setText("Перевірити оновлення з GitHub");
        updateBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        updateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkForUpdates(currentVersion);
            }
        });
        layout.addView(updateBtn);

        new AlertDialog.Builder(this, AlertDialog.THEME_HOLO_DARK)
                .setTitle(R.string.settings_title)
                .setView(scroll)
                .setPositiveButton("Зберегти", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        prefs.setBrightness(brightSeek.getProgress() + 5);
                        prefs.setShowSeconds(secondsCheck.isChecked());
                        prefs.setColorIndex(selectedColor[0]);
                        applyPreferences();

                        String entered = cityInput.getText().toString().trim();
                        if (!entered.isEmpty() && !entered.equalsIgnoreCase(prefs.getCity())) {
                            resolveAndSaveCity(entered);
                        }
                        hideSystemUI();
                    }
                })
                .setNegativeButton("Скасувати", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        applyBrightness(prefs.getBrightness());
                        hideSystemUI();
                    }
                })
                .show();
    }

    private String getCurrentVersionName() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName != null ? info.versionName : "1.0";
        } catch (Exception e) {
            return "1.0";
        }
    }

    private void checkForUpdates(final String currentVersion) {
        Toast.makeText(this, "Перевірка оновлень на GitHub…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final UpdateChecker.ReleaseInfo info = UpdateChecker.fetchLatest();
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (info == null) {
                                Toast.makeText(MainActivity.this,
                                        "Релізів на GitHub ще немає", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            if (UpdateChecker.isNewer(info.version, currentVersion)) {
                                String msg = "Знайдено нову версію: " + info.tagName
                                        + "\nПоточна: " + currentVersion;
                                if (!info.notes.isEmpty()) {
                                    msg += "\n\n" + info.notes;
                                }
                                new AlertDialog.Builder(MainActivity.this, AlertDialog.THEME_HOLO_DARK)
                                        .setTitle("Доступне оновлення")
                                        .setMessage(msg)
                                        .setPositiveButton("Завантажити APK", new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface dialog, int which) {
                                                openUrl(info.downloadUrl);
                                            }
                                        })
                                        .setNegativeButton("Пізніше", null)
                                        .show();
                            } else {
                                Toast.makeText(MainActivity.this,
                                        "У вас остання версія (" + currentVersion + ")",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (Exception e) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    "Не вдалося перевірити оновлення", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Не вдалося відкрити посилання", Toast.LENGTH_SHORT).show();
        }
    }

    private TextView makeLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFFCCCCCC);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        int top = (int) (10 * getResources().getDisplayMetrics().density);
        tv.setPadding(0, top, 0, top / 3);
        return tv;
    }

    private void resolveAndSaveCity(final String cityName) {
        // Check presets first (works even offline!)
        for (String[] preset : PRESET_CITIES) {
            if (preset[0].equalsIgnoreCase(cityName)) {
                prefs.setLocation(preset[0],
                        Double.parseDouble(preset[1]),
                        Double.parseDouble(preset[2]));
                refreshWeather(true);
                return;
            }
        }

        Toast.makeText(this, "Пошук міста: " + cityName + "…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final WeatherService.CityResult found = WeatherService.findCity(cityName);
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (found != null) {
                                prefs.setLocation(found.name, found.lat, found.lon);
                                refreshWeather(true);
                            } else {
                                Toast.makeText(MainActivity.this,
                                        "Місто не знайдено", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (Exception e) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this,
                                    "Помилка пошуку міста", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }
}
