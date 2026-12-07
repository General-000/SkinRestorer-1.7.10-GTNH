package com.suiranoil.skinrestorer.util;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import com.suiranoil.skinrestorer.config.SkinConfig;

public class HttpHelper {

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) SkinRestorer/1.7.10-GTNH";

    public static String encodePathSegment(String value) {
        if (value == null) return "";
        try {
            return URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return value.trim();
        }
    }

    public static String getJson(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(SkinConfig.requestTimeoutMs);
        conn.setReadTimeout(SkinConfig.requestTimeoutMs);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setRequestProperty("Accept", "application/json, text/plain, */*");
        conn.setInstanceFollowRedirects(true);

        int responseCode = conn.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_NO_CONTENT || responseCode == HttpURLConnection.HTTP_NOT_FOUND) {
            conn.disconnect();
            return null;
        }

        if (responseCode < 200 || responseCode >= 300) {
            conn.disconnect();
            return null;
        }

        try (InputStream in = conn.getInputStream();
            Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            StringBuilder sb = new StringBuilder();
            char[] buffer = new char[1024];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, read);
            }
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    public static byte[] downloadBytes(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(SkinConfig.requestTimeoutMs);
        conn.setReadTimeout(SkinConfig.requestTimeoutMs);
        conn.setRequestProperty("User-Agent", USER_AGENT);
        conn.setInstanceFollowRedirects(true);

        int responseCode = conn.getResponseCode();
        if (responseCode < 200 || responseCode >= 300) {
            conn.disconnect();
            return null;
        }

        try (InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } finally {
            conn.disconnect();
        }
    }

    public static boolean checkUrlExists(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("HEAD");
            conn.setConnectTimeout(SkinConfig.requestTimeoutMs);
            conn.setReadTimeout(SkinConfig.requestTimeoutMs);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setInstanceFollowRedirects(true);

            int code = conn.getResponseCode();
            conn.disconnect();
            if (code >= 200 && code < 400) {
                return true;
            }
            // Some image hosts disallow HEAD (405/403); retry with ranged GET
            if (code == HttpURLConnection.HTTP_BAD_METHOD || code == HttpURLConnection.HTTP_FORBIDDEN) {
                HttpURLConnection getConn = (HttpURLConnection) url.openConnection();
                getConn.setRequestMethod("GET");
                getConn.setConnectTimeout(SkinConfig.requestTimeoutMs);
                getConn.setReadTimeout(SkinConfig.requestTimeoutMs);
                getConn.setRequestProperty("User-Agent", USER_AGENT);
                getConn.setRequestProperty("Range", "bytes=0-0");
                getConn.setInstanceFollowRedirects(true);
                int getCode = getConn.getResponseCode();
                getConn.disconnect();
                return getCode >= 200 && getCode < 400;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
