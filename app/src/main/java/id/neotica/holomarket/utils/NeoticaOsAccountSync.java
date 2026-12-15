package id.neotica.holomarket.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

public final class NeoticaOsAccountSync {

    private static final String SESSION_URI = "content://id.neotica.setup.account/session";
    private static final String COLUMN_SIGNED_IN = "signed_in";
    private static final String COLUMN_USERNAME = "username";
    private static final String COLUMN_TOKEN = "token";
    private static final String COLUMN_REFRESH_TOKEN = "refresh_token";
    private static final String COLUMN_EXPIRATION_TIME = "expiration_time";

    private NeoticaOsAccountSync() {
    }

    public static boolean bootstrapIfNeeded(Context context) {
        if (context == null) {
            return false;
        }
        try {
            ContentResolver contentResolver = context.getContentResolver();
            if (contentResolver == null) {
                return false;
            }
            AuthManager authManager = new AuthManager(context);
            return bootstrapIfNeeded(contentResolver, authManager);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static boolean bootstrapIfNeeded(ContentResolver contentResolver, AuthManager authManager) {
        if (contentResolver == null) {
            return false;
        }
        return bootstrapIfNeeded(new ResolverSessionQuery(contentResolver), authManager);
    }

    static boolean bootstrapIfNeeded(SessionQuery sessionQuery, AuthManager authManager) {
        if (sessionQuery == null || authManager == null) {
            return false;
        }
        try {
            if (authManager.isLoggedIn() || authManager.isOsSsoOptedOut()) {
                return false;
            }
        } catch (Throwable ignored) {
            return false;
        }

        Cursor cursor = null;
        try {
            cursor = sessionQuery.query();
            if (cursor == null || !cursor.moveToFirst()) {
                return false;
            }

            int signedInIndex = cursor.getColumnIndex(COLUMN_SIGNED_IN);
            int tokenIndex = cursor.getColumnIndex(COLUMN_TOKEN);
            if (signedInIndex < 0 || tokenIndex < 0) {
                return false;
            }
            if (cursor.getInt(signedInIndex) != 1) {
                return false;
            }
            String token = cursor.getString(tokenIndex);
            if (token == null || token.length() == 0) {
                return false;
            }

            int refreshIndex = cursor.getColumnIndex(COLUMN_REFRESH_TOKEN);
            int expirationIndex = cursor.getColumnIndex(COLUMN_EXPIRATION_TIME);
            int usernameIndex = cursor.getColumnIndex(COLUMN_USERNAME);
            String refreshToken = refreshIndex >= 0 ? cursor.getString(refreshIndex) : null;
            long expirationTime = expirationIndex >= 0 ? cursor.getLong(expirationIndex) : 0L;
            String username = usernameIndex >= 0 ? cursor.getString(usernameIndex) : null;

            authManager.saveToken(token);
            if (refreshToken != null) {
                authManager.saveRefreshToken(refreshToken);
            }
            authManager.saveExpirationTime(expirationTime);
            if (username != null) {
                String trimmedUsername = username.trim();
                if (trimmedUsername.length() > 0) {
                    authManager.saveUsername(trimmedUsername);
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    interface SessionQuery {
        Cursor query();
    }

    private static final class ResolverSessionQuery implements SessionQuery {
        private final ContentResolver contentResolver;

        ResolverSessionQuery(ContentResolver contentResolver) {
            this.contentResolver = contentResolver;
        }

        @Override
        public Cursor query() {
            return contentResolver.query(Uri.parse(SESSION_URI), null, null, null, null);
        }
    }
}
