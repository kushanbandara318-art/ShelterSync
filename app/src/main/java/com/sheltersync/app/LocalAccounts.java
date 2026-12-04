package com.sheltersync.app;

// Source acknowledgement: Local account store assisted by ChatGPT (OpenAI).

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class LocalAccounts extends SQLiteOpenHelper {
    private static final SecureRandom RANDOM = new SecureRandom();

    LocalAccounts(Context context) {
        super(context.getApplicationContext(), "shelter_sync_accounts.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE accounts (email TEXT PRIMARY KEY NOT NULL, "
                + "name TEXT NOT NULL, salt TEXT NOT NULL, password_hash TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    boolean register(String name, String email, String password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        ContentValues account = new ContentValues();
        account.put("email", email);
        account.put("name", name);
        account.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP));
        account.put("password_hash", Base64.encodeToString(hash(password, salt), Base64.NO_WRAP));
        return getWritableDatabase().insertWithOnConflict(
                "accounts", null, account, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    boolean authenticate(String email, String password) throws GeneralSecurityException {
        try (Cursor row = getReadableDatabase().query("accounts",
                new String[]{"salt", "password_hash"}, "email = ?", new String[]{email},
                null, null, null)) {
            if (!row.moveToFirst()) return false;
            byte[] salt = Base64.decode(row.getString(0), Base64.NO_WRAP);
            byte[] expected = Base64.decode(row.getString(1), Base64.NO_WRAP);
            return MessageDigest.isEqual(expected, hash(password, salt));
        }
    }

    private static byte[] hash(String password, byte[] salt) throws GeneralSecurityException {

        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 260_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
