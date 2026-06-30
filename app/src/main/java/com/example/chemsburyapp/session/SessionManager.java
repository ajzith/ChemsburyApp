package com.example.chemsburyapp.session;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "ChemsburySession";

    private static final String KEY_ID = "id";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_TOKEN = "token";

    private final SharedPreferences preferences;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {

        preferences = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );

        editor = preferences.edit();

    }

    public void saveUser(
            int id,
            String name,
            String email,
            String role,
            String token
    ) {

        editor.putInt(KEY_ID, id);
        editor.putString(KEY_NAME, name);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_ROLE, role);
        editor.putString(KEY_TOKEN, token);

        editor.apply();

    }

    public int getUserId() {
        return preferences.getInt(KEY_ID, -1);
    }

    public String getName() {
        return preferences.getString(KEY_NAME, "");
    }

    public String getEmail() {
        return preferences.getString(KEY_EMAIL, "");
    }

    public String getRole() {
        return preferences.getString(KEY_ROLE, "");
    }
    public String getToken() {
        return preferences.getString(KEY_TOKEN, "");
    }


    public boolean isLoggedIn() {

        return getUserId() != -1;

    }

    public void logout() {

        editor.clear();
        editor.apply();

    }

}