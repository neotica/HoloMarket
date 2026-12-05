package id.neotica.holomarket.network;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.util.HashMap;
import java.util.Map;

import id.neotica.holomarket.BuildConfig;

import static org.junit.Assert.*;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class AnalyticsTrackerTest {

    @Mock Context mockContext;
    @Mock SharedPreferences mockPrefs;

    @Before
    public void setUp() {
        when(mockContext.getSharedPreferences(anyString(), anyInt()))
                .thenReturn(mockPrefs);
        when(mockPrefs.getString(anyString(), anyString())).thenReturn(null);
    }

    @Test
    public void track_skipsWhenNotLoggedIn() {
        AnalyticsTracker.track(mockContext, "feature_use", "test_event");
    }

    @Test
    public void track_skipsWhenTokenIsNull() {
        AnalyticsTracker.track(mockContext, "download", "test_download");
    }

    @Test
    public void eventsUrl_usesNeometricsBaseUrl() {
        String expected = BuildConfig.NEOMETRICS_BASE_URL + "/analytics/events";
        assertEquals(expected, AnalyticsTracker.EVENTS_URL);
    }

    @Test
    public void buildBody_includesSourceServiceAndNoProperties() throws Exception {
        JSONObject body = new JSONObject(
                AnalyticsTracker.buildBody("feature_use", "search_performed", null));

        assertEquals("feature_use", body.getString("event_type"));
        assertEquals("search_performed", body.getString("event_name"));
        assertEquals("holomarket", body.getString("source_service"));
        assertFalse(body.has("properties"));
    }

    @Test
    public void buildBody_includesStringProperties() throws Exception {
        Map<String, String> properties = new HashMap<String, String>();
        properties.put("package_name", "com.example.app");

        JSONObject body = new JSONObject(
                AnalyticsTracker.buildBody("download", "app_downloaded", properties));

        assertEquals("com.example.app",
                body.getJSONObject("properties").getString("package_name"));
    }

    @Test
    public void buildBody_nullPropertyValueBecomesEmptyString() throws Exception {
        Map<String, String> properties = new HashMap<String, String>();
        properties.put("package_name", null);

        JSONObject body = new JSONObject(
                AnalyticsTracker.buildBody("download", "app_downloaded", properties));

        assertEquals("", body.getJSONObject("properties").getString("package_name"));
    }
}