package com.phonebox.clock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Checks the latest GitHub release for kitgit74/phonebox and returns
 * the APK download URL (or release page URL as fallback).
 */
public class UpdateChecker {

    private static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/kitgit74/phonebox/releases/latest";
    public static final String RELEASES_PAGE =
            "https://github.com/kitgit74/phonebox/releases";

    public static class ReleaseInfo {
        public final String tagName;
        public final String version;
        public final String downloadUrl;
        public final String notes;

        public ReleaseInfo(String tagName, String version, String downloadUrl, String notes) {
            this.tagName = tagName;
            this.version = version;
            this.downloadUrl = downloadUrl;
            this.notes = notes;
        }
    }

    public static ReleaseInfo fetchLatest() throws Exception {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(LATEST_RELEASE_API);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "PhoneboxClock");
            int status = conn.getResponseCode();
            if (status == 404) {
                return null;
            }
            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status);
            }
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            JSONObject json = new JSONObject(sb.toString());
            String tag = json.optString("tag_name", "").trim();
            String version = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
            String htmlUrl = json.optString("html_url", RELEASES_PAGE);
            String notes = json.optString("body", "").trim();

            String apkUrl = htmlUrl;
            JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    String name = asset.optString("name", "").toLowerCase();
                    if (name.endsWith(".apk")) {
                        String dl = asset.optString("browser_download_url", "");
                        if (!dl.isEmpty()) {
                            apkUrl = dl;
                            break;
                        }
                    }
                }
            }
            return new ReleaseInfo(tag, version, apkUrl, notes);
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /** Returns true if remoteVer (e.g. "1.2") is newer than currentVer (e.g. "1.1"). */
    public static boolean isNewer(String remoteVer, String currentVer) {
        if (remoteVer == null || remoteVer.isEmpty()) return false;
        if (currentVer == null || currentVer.isEmpty()) return true;
        String[] rParts = remoteVer.split("\\.");
        String[] cParts = currentVer.split("\\.");
        int len = Math.max(rParts.length, cParts.length);
        for (int i = 0; i < len; i++) {
            int r = i < rParts.length ? parseIntSafe(rParts[i]) : 0;
            int c = i < cParts.length ? parseIntSafe(cParts[i]) : 0;
            if (r > c) return true;
            if (r < c) return false;
        }
        return false;
    }

    private static int parseIntSafe(String s) {
        String digits = s.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
