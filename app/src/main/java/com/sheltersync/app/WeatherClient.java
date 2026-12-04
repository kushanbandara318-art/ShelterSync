package com.sheltersync.app;

// Source acknowledgement: Initial weather client assisted by ChatGPT (OpenAI). API reference: https://open-meteo.com/en/docs

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherClient {
    public interface Callback {
        void onSuccess(String temperature, String condition, String wind, String rain);
        void onError(String message);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static final String API_URL = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=6.9271&longitude=79.8612" +
            "&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code" +
            "&timezone=Asia%2FColombo";

    public void fetch(Callback callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(API_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                connection.setRequestProperty("Accept", "application/json");

                int status = connection.getResponseCode();
                InputStream stream = status >= 200 && status < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                if (stream == null) throw new IllegalStateException("Weather service returned no response.");

                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
                if (status < 200 || status >= 300) {
                    throw new IllegalStateException("Weather service is temporarily unavailable (" + status + ").");
                }

                JSONObject current = new JSONObject(response.toString()).getJSONObject("current");
                String temperature = Math.round(current.getDouble("temperature_2m")) + "°C";
                String wind = Math.round(current.getDouble("wind_speed_10m")) + " km/h wind";
                String rain = current.getDouble("precipitation") + " mm rain";
                String condition = describeWeatherCode(current.getInt("weather_code"));

                mainHandler.post(() -> callback.onSuccess(temperature, condition, wind, rain));
            } catch (Exception exception) {
                String message = exception.getMessage() == null
                        ? "Could not load the forecast." : exception.getMessage();
                mainHandler.post(() -> callback.onError(message));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private String describeWeatherCode(int code) {
        if (code == 0) return "Clear sky";
        if (code == 1 || code == 2) return "Mainly clear";
        if (code == 3) return "Overcast";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 57) return "Drizzle";
        if (code >= 61 && code <= 67) return "Rain";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Rain showers";
        if (code == 85 || code == 86) return "Snow showers";
        if (code >= 95) return "Thunderstorm";
        return "Conditions unavailable";
    }
}
