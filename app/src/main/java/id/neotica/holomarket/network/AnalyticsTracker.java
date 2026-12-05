package id.neotica.holomarket.network;

import android.content.Context;
import android.os.AsyncTask;
import android.util.Log;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

import id.neotica.holomarket.BuildConfig;
import id.neotica.holomarket.utils.AuthManager;

public class AnalyticsTracker {

    private static final String TAG = "AnalyticsTracker";
    static final String EVENTS_URL = BuildConfig.NEOMETRICS_BASE_URL + "/analytics/events";
    static final String SOURCE_SERVICE = "holomarket";

    public static void track(Context context, String eventType, String eventName) {
        track(context, eventType, eventName, null);
    }

    public static void track(Context context, String eventType, String eventName,
                             Map<String, String> properties) {
        Log.d(TAG, "track(" + eventType + ", " + eventName + ")");

        final AuthManager auth = new AuthManager(context);
        if (!auth.isLoggedIn()) {
            Log.w(TAG, "skip — user not logged in");
            return;
        }

        final String token = auth.getToken();
        if (token == null) {
            Log.w(TAG, "skip — token is null");
            return;
        }

        final String body = buildBody(eventType, eventName, properties);

        Log.d(TAG, "POST " + EVENTS_URL);

        new AsyncTask<Void, Void, Void>() {
            @Override
            protected Void doInBackground(Void... voids) {
                try {
                    URL url = new URL(EVENTS_URL);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);

                    OutputStream os = conn.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.flush();
                    os.close();

                    int code = conn.getResponseCode();
                    Log.d(TAG, "response " + code);
                    conn.disconnect();
                } catch (Throwable t) {
                    Log.e(TAG, "request failed", t);
                }
                return null;
            }
        }.execute();
    }

    static String buildBody(String eventType, String eventName, Map<String, String> properties) {
        try {
            JSONObject body = new JSONObject();
            body.put("event_type", eventType);
            body.put("event_name", eventName);
            body.put("source_service", SOURCE_SERVICE);

            if (properties != null && properties.size() > 0) {
                JSONObject props = new JSONObject();
                for (Map.Entry<String, String> entry : properties.entrySet()) {
                    props.put(entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
                }
                body.put("properties", props);
            }
            return body.toString();
        } catch (Exception e) {
            return "{}";
        }
    }
}