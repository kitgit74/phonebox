package com.phonebox.clock;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String PREF_NAME = "phonebox_clock_prefs";

    private static final String KEY_CITY = "city";
    private static final String KEY_LAT = "lat";
    private static final String KEY_LON = "lon";
    private static final String KEY_SHOW_SECONDS = "show_seconds";
    private static final String KEY_BRIGHTNESS = "brightness";
    private static final String KEY_COLOR_INDEX = "color_index";

    // Cached weather
    private static final String KEY_LAST_TEMP = "last_temp";
    private static final String KEY_LAST_MIN = "last_min";
    private static final String KEY_LAST_MAX = "last_max";
    private static final String KEY_LAST_WIND = "last_wind";
    private static final String KEY_LAST_CODE = "last_code";
    private static final String KEY_LAST_IS_DAY = "last_is_day";
    private static final String KEY_LAST_TIME = "last_time";

    // Theme colors: White, Amber, Mint Green, Sky Blue
    public static final int[] CLOCK_COLORS = new int[] {
            0xFFFFFFFF,
            0xFFFFB74D,
            0xFF81C784,
            0xFF64B5F6
    };

    public static final String[] COLOR_NAMES = new String[] {
            "Білий",
            "Бурштиновий",
            "Зелений",
            "Блакитний"
    };

    private final SharedPreferences sp;

    public Prefs(Context context) {
        this.sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getCity() {
        return sp.getString(KEY_CITY, "Calcroci di Camponogara");
    }

    public double getLat() {
        return Double.longBitsToDouble(sp.getLong(KEY_LAT, Double.doubleToRawLongBits(45.3851)));
    }

    public double getLon() {
        return Double.longBitsToDouble(sp.getLong(KEY_LON, Double.doubleToRawLongBits(12.0975)));
    }

    public void setLocation(String city, double lat, double lon) {
        sp.edit()
                .putString(KEY_CITY, city)
                .putLong(KEY_LAT, Double.doubleToRawLongBits(lat))
                .putLong(KEY_LON, Double.doubleToRawLongBits(lon))
                .apply();
    }

    public boolean isShowSeconds() {
        return sp.getBoolean(KEY_SHOW_SECONDS, false);
    }

    public void setShowSeconds(boolean show) {
        sp.edit().putBoolean(KEY_SHOW_SECONDS, show).apply();
    }

    /** Returns 10..100 (percent). -1 means system default. */
    public int getBrightness() {
        return sp.getInt(KEY_BRIGHTNESS, 70);
    }

    public void setBrightness(int percent) {
        sp.edit().putInt(KEY_BRIGHTNESS, percent).apply();
    }

    public int getColorIndex() {
        int idx = sp.getInt(KEY_COLOR_INDEX, 0);
        if (idx < 0 || idx >= CLOCK_COLORS.length) return 0;
        return idx;
    }

    public void setColorIndex(int index) {
        sp.edit().putInt(KEY_COLOR_INDEX, index).apply();
    }

    public int getClockColor() {
        return CLOCK_COLORS[getColorIndex()];
    }

    public void saveWeather(WeatherData data) {
        sp.edit()
                .putFloat(KEY_LAST_TEMP, (float) data.temperature)
                .putFloat(KEY_LAST_MIN, (float) data.tempMin)
                .putFloat(KEY_LAST_MAX, (float) data.tempMax)
                .putFloat(KEY_LAST_WIND, (float) data.windSpeedMs)
                .putInt(KEY_LAST_CODE, data.weatherCode)
                .putBoolean(KEY_LAST_IS_DAY, data.isDay)
                .putLong(KEY_LAST_TIME, data.updatedAtMillis)
                .apply();
    }

    public WeatherData loadCachedWeather() {
        long time = sp.getLong(KEY_LAST_TIME, 0L);
        if (time <= 0L) return null;
        return new WeatherData(
                sp.getFloat(KEY_LAST_TEMP, 0f),
                sp.getFloat(KEY_LAST_MIN, 0f),
                sp.getFloat(KEY_LAST_MAX, 0f),
                sp.getFloat(KEY_LAST_WIND, 0f),
                sp.getInt(KEY_LAST_CODE, 0),
                sp.getBoolean(KEY_LAST_IS_DAY, true),
                time
        );
    }
}
