package ru.kancsklad.app.api;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Сеанс пользователя: адрес сервера, токен и данные вошедшего сотрудника.
 * Хранится в SharedPreferences, пароль не сохраняется.
 * Методы can...() показывают, какие разделы доступны роли (таблица 29 отчёта).
 */
public final class Session {

    public static final String DEFAULT_SERVER = "http://10.0.2.2:8080";

    public static final String ADMIN = "Администратор";
    public static final String STORE_MANAGER = "Управляющий магазином";
    public static final String PURCHASER = "Менеджер по закупкам";
    public static final String SELLER = "Продавец";
    public static final String ACCOUNTANT = "Бухгалтер";

    private static Session instance;

    private final SharedPreferences prefs;
    private JSONObject user;

    private Session(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("kancsklad", Context.MODE_PRIVATE);
        try {
            String json = prefs.getString("user", null);
            user = json == null ? null : new JSONObject(json);
        } catch (JSONException e) {
            user = null;
        }
    }

    public static synchronized Session get(Context context) {
        if (instance == null) {
            instance = new Session(context);
        }
        return instance;
    }

    public String getServerUrl() {
        return prefs.getString("server", DEFAULT_SERVER);
    }

    /** Убирает пробелы и завершающий "/", добавляет https://, если схема не указана. */
    public void setServerUrl(String url) {
        String u = url.trim();
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "https://" + u;
        }
        prefs.edit().putString("server", u).apply();
    }

    public String getToken() {
        return prefs.getString("token", null);
    }

    public boolean isLoggedIn() {
        return getToken() != null && user != null;
    }

    public void login(String token, JSONObject user) {
        this.user = user;
        prefs.edit().putString("token", token).putString("user", user.toString()).apply();
    }

    public void logout() {
        user = null;
        prefs.edit().remove("token").remove("user").apply();
    }

    public JSONObject getUser() {
        return user == null ? new JSONObject() : user;
    }

    public String role() {
        return getUser().optString("role", "");
    }

    public boolean is(String role) {
        return role.equals(role());
    }

    public boolean canEditPrice() {
        return is(ADMIN) || is(STORE_MANAGER);
    }

    public boolean canSeeSupplies() {
        return !is(SELLER);
    }

    public boolean canReceiveSupply() {
        return is(ADMIN) || is(PURCHASER);
    }

    public boolean canSell() {
        return is(ADMIN) || is(SELLER);
    }

    public boolean canSeeChecks() {
        return !is(PURCHASER);
    }

    public boolean canSeeEmployees() {
        return is(ADMIN) || is(STORE_MANAGER) || is(ACCOUNTANT);
    }

    public boolean canSeeSuppliers() {
        return !is(SELLER);
    }

    public boolean canSeeReports() {
        return is(ADMIN) || is(STORE_MANAGER) || is(ACCOUNTANT);
    }

    public boolean canManageDictionaries() {
        return is(ADMIN);
    }
}
