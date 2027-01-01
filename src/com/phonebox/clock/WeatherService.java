package com.phonebox.clock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

/**
 * Fetches weather and city coordinates from Open-Meteo (free, no API key).
 * Tries HTTPS first and falls back to HTTP for very old Android 4.x devices
 * whose root CA certificates may be expired.
 */
public class WeatherService {

    public static class CityResult {
        public final String name;
        public final double lat;
        public final double lon;

        public CityResult(String name, double lat, double lon) {
            this.name = name;
            this.lat = lat;
            this.lon = lon;
        }
    }

    public static WeatherData fetchWeather(double lat, double lon) throws Exception {
        String path = String.format(Locale.US,
                "api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,weather_code,wind_speed_10m,is_day"
                        + "&daily=temperature_2m_max,temperature_2m_min"
                        + "&wind_speed_unit=ms&forecast_days=1&timezone=auto",
                lat, lon);

        String body = httpGetWithFallback(path);
        JSONObject json = new JSONObject(body);
        JSONObject current = json.getJSONObject("current");
        double temp = current.getDouble("temperature_2m");
        int code = current.getInt("weather_code");
        double windMs = current.optDouble("wind_speed_10m", 0.0);
        boolean isDay = current.optInt("is_day", 1) == 1;

        double min = temp;
        double max = temp;
        JSONObject daily = json.optJSONObject("daily");
        if (daily != null) {
            JSONArray mins = daily.optJSONArray("temperature_2m_min");
            JSONArray maxs = daily.optJSONArray("temperature_2m_max");
            if (mins != null && mins.length() > 0) min = mins.getDouble(0);
            if (maxs != null && maxs.length() > 0) max = maxs.getDouble(0);
        }

        return new WeatherData(temp, min, max, windMs, code, isDay, System.currentTimeMillis());
    }

    public static CityResult findCity(String query) throws Exception {
        String encoded = URLEncoder.encode(query.trim(), "UTF-8");
        String path = "geocoding-api.open-meteo.com/v1/search?name=" + encoded
                + "&count=1&language=uk&format=json";
        String body = httpGetWithFallback(path);
        JSONObject json = new JSONObject(body);
        JSONArray results = json.optJSONArray("results");
        if (results == null || results.length() == 0) {
            return null;
        }
        JSONObject first = results.getJSONObject(0);
        String name = first.optString("name", query.trim());
        double lat = first.getDouble("latitude");
        double lon = first.getDouble("longitude");
        return new CityResult(name, lat, lon);
    }

    private static String httpGetWithFallback(String hostAndPath) throws Exception {
        try {
            return httpGet("https://" + hostAndPath);
        } catch (Exception httpsErr) {
            // Fallback to plain HTTP for old Android TLS stacks
            return httpGet("http://" + hostAndPath);
        }
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "PhoneboxClock/1.0");
            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status);
            }
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
