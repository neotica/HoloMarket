package id.neotica.holomarket.utils;

import android.database.Cursor;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class NeoticaOsAccountSyncTest {

    @Mock NeoticaOsAccountSync.SessionQuery sessionQuery;
    @Mock Cursor cursor;
    @Mock AuthManager authManager;

    @Before
    public void setUp() {
        when(authManager.isLoggedIn()).thenReturn(false);
        when(authManager.isOsSsoOptedOut()).thenReturn(false);
    }

    private void stubSession(int signedIn, String username, String token, String refreshToken,
                             long expirationTime) {
        when(sessionQuery.query()).thenReturn(cursor);
        when(cursor.moveToFirst()).thenReturn(true);
        when(cursor.getColumnIndex("signed_in")).thenReturn(0);
        when(cursor.getColumnIndex("username")).thenReturn(1);
        when(cursor.getColumnIndex("token")).thenReturn(2);
        when(cursor.getColumnIndex("refresh_token")).thenReturn(3);
        when(cursor.getColumnIndex("expiration_time")).thenReturn(4);
        when(cursor.getInt(0)).thenReturn(signedIn);
        when(cursor.getString(1)).thenReturn(username);
        when(cursor.getString(2)).thenReturn(token);
        when(cursor.getString(3)).thenReturn(refreshToken);
        when(cursor.getLong(4)).thenReturn(expirationTime);
    }

    @Test
    public void bootstrapIfNeeded_importsValidSession() {
        stubSession(1, " alice ", "jwt.token", "refresh.token", 123456L);

        assertTrue(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager).saveToken("jwt.token");
        verify(authManager).saveRefreshToken("refresh.token");
        verify(authManager).saveExpirationTime(123456L);
        verify(authManager).saveUsername("alice");
        verify(cursor).close();
    }

    @Test
    public void bootstrapIfNeeded_skipsQueryWhenAlreadyLoggedIn() {
        when(authManager.isLoggedIn()).thenReturn(true);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(sessionQuery, never()).query();
    }

    @Test
    public void bootstrapIfNeeded_skipsQueryWhenOptedOut() {
        when(authManager.isOsSsoOptedOut()).thenReturn(true);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(sessionQuery, never()).query();
    }

    @Test
    public void bootstrapIfNeeded_returnsFalseWhenCursorIsNull() {
        when(sessionQuery.query()).thenReturn(null);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager, never()).saveToken(anyString());
    }

    @Test
    public void bootstrapIfNeeded_returnsFalseOnSecurityException() {
        when(sessionQuery.query()).thenThrow(new SecurityException("denied"));

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager, never()).saveToken(anyString());
    }

    @Test
    public void bootstrapIfNeeded_ignoresSignedOutRow() {
        stubSession(0, "alice", "jwt.token", "refresh.token", 123456L);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager, never()).saveToken(anyString());
        verify(cursor).close();
    }

    @Test
    public void bootstrapIfNeeded_ignoresEmptyToken() {
        stubSession(1, "alice", "", "refresh.token", 123456L);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager, never()).saveToken(anyString());
        verify(cursor).close();
    }

    @Test
    public void bootstrapIfNeeded_returnsFalseWhenCursorHasNoRows() {
        when(sessionQuery.query()).thenReturn(cursor);
        when(cursor.moveToFirst()).thenReturn(false);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager, never()).saveToken(anyString());
        verify(cursor).close();
    }

    @Test
    public void bootstrapIfNeeded_returnsFalseWhenRequiredColumnMissing() {
        when(sessionQuery.query()).thenReturn(cursor);
        when(cursor.moveToFirst()).thenReturn(true);
        when(cursor.getColumnIndex("signed_in")).thenReturn(-1);
        when(cursor.getColumnIndex("token")).thenReturn(2);

        assertFalse(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager, never()).saveToken(anyString());
        verify(cursor).close();
    }

    @Test
    public void bootstrapIfNeeded_handlesMissingOptionalColumns() {
        when(sessionQuery.query()).thenReturn(cursor);
        when(cursor.moveToFirst()).thenReturn(true);
        when(cursor.getColumnIndex("signed_in")).thenReturn(0);
        when(cursor.getColumnIndex("token")).thenReturn(1);
        when(cursor.getColumnIndex("refresh_token")).thenReturn(-1);
        when(cursor.getColumnIndex("expiration_time")).thenReturn(-1);
        when(cursor.getColumnIndex("username")).thenReturn(-1);
        when(cursor.getInt(0)).thenReturn(1);
        when(cursor.getString(1)).thenReturn("jwt.token");

        assertTrue(NeoticaOsAccountSync.bootstrapIfNeeded(sessionQuery, authManager));

        verify(authManager).saveToken("jwt.token");
        verify(authManager, never()).saveRefreshToken(anyString());
        verify(authManager).saveExpirationTime(0L);
        verify(authManager, never()).saveUsername(anyString());
        verify(cursor).close();
    }
}
