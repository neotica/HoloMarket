package id.neotica.holomarket.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.runners.MockitoJUnitRunner;
import org.mockito.stubbing.Answer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class PendingApkStoreTest {

    @Mock Context mockContext;
    @Mock SharedPreferences mockPrefs;
    @Mock SharedPreferences.Editor mockEditor;

    private final Map<String, String> values = new HashMap<String, String>();

    @Before
    public void setUp() {
        when(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockPrefs);
        when(mockPrefs.edit()).thenReturn(mockEditor);
        when(mockPrefs.getString(anyString(), anyString())).thenAnswer(new Answer<String>() {
            @Override
            public String answer(InvocationOnMock invocation) {
                String key = (String) invocation.getArguments()[0];
                String def = (String) invocation.getArguments()[1];
                String value = values.get(key);
                return value != null ? value : def;
            }
        });
        when(mockEditor.putString(anyString(), anyString())).thenAnswer(new Answer<SharedPreferences.Editor>() {
            @Override
            public SharedPreferences.Editor answer(InvocationOnMock invocation) {
                values.put((String) invocation.getArguments()[0], (String) invocation.getArguments()[1]);
                return mockEditor;
            }
        });
        when(mockEditor.remove(anyString())).thenAnswer(new Answer<SharedPreferences.Editor>() {
            @Override
            public SharedPreferences.Editor answer(InvocationOnMock invocation) {
                values.remove((String) invocation.getArguments()[0]);
                return mockEditor;
            }
        });
        when(mockEditor.commit()).thenReturn(true);
    }

    @Test
    public void add_thenGetAll_roundTripsEntry() {
        PendingApkStore.add(mockContext, "com.example.app", 7, "/tmp/NeoStore/app.apk");

        List<PendingApkStore.Entry> entries = PendingApkStore.getAll(mockContext);

        assertEquals(1, entries.size());
        assertEquals("com.example.app", entries.get(0).packageName);
        assertEquals(7, entries.get(0).versionCode);
        assertEquals("app.apk", entries.get(0).fileName);
        assertEquals("/tmp/NeoStore/app.apk", entries.get(0).filePath);
        assertTrue(entries.get(0).timestamp > 0);
    }

    @Test
    public void add_sameFile_replacesExistingEntry() {
        PendingApkStore.add(mockContext, "com.example.app", 7, "/tmp/NeoStore/app.apk");
        PendingApkStore.add(mockContext, "com.example.app", 8, "/tmp/NeoStore/app.apk");

        List<PendingApkStore.Entry> entries = PendingApkStore.getAll(mockContext);

        assertEquals(1, entries.size());
        assertEquals(8, entries.get(0).versionCode);
    }

    @Test
    public void remove_deletesMatchingEntry() {
        PendingApkStore.add(mockContext, "com.example.app", 7, "/tmp/NeoStore/app.apk");
        PendingApkStore.Entry entry = PendingApkStore.getAll(mockContext).get(0);

        PendingApkStore.remove(mockContext, entry);

        assertTrue(PendingApkStore.getAll(mockContext).isEmpty());
    }

    @Test
    public void removeByFilePath_deletesMatchingEntry() {
        PendingApkStore.add(mockContext, "com.example.app", 7, "/tmp/NeoStore/app.apk");

        PendingApkStore.removeByFilePath(mockContext, "/tmp/NeoStore/app.apk");

        assertTrue(PendingApkStore.getAll(mockContext).isEmpty());
    }

    @Test
    public void findByPackage_returnsMatchingEntry() {
        PendingApkStore.add(mockContext, "com.example.app", 7, "/tmp/NeoStore/app.apk");

        PendingApkStore.Entry entry = PendingApkStore.findByPackage(mockContext, "com.example.app");

        assertEquals("app.apk", entry.fileName);
        assertEquals(7, entry.versionCode);
    }

    @Test
    public void clear_removesAllEntries() {
        PendingApkStore.add(mockContext, "com.example.app", 7, "/tmp/NeoStore/app.apk");

        PendingApkStore.clear(mockContext);

        assertTrue(PendingApkStore.getAll(mockContext).isEmpty());
    }

    @Test
    public void ttl_isTwentyFourHours() {
        assertEquals(24L * 60L * 60L * 1000L, PendingApkStore.TTL_MS);
    }
}
