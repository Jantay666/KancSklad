package ru.kancsklad.app.ui;

import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.api.ApiException;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Ui;

/** Экран "Профиль": роль и магазин, адрес сервера, смена пароля, выход. */
public class ProfileActivity extends BaseActivity {

    private TextView server;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setHeader(getString(R.string.nav_profile), false);
        if (!requireLogin()) {
            return;
        }
        setupBottomNav(R.id.nav_profile);
        JSONObject u = session.getUser();
        LinearLayout content = content();

        LinearLayout card = Ui.card(this);
        TextView name = Ui.section(this, u.optString("last_name") + " " + u.optString("first_name") + " "
                + (u.isNull("middle_name") ? "" : u.optString("middle_name")));
        card.addView(name);
        Ui.keyBadge(card, "Роль", session.role(), Ui.Kind.INFO);
        Ui.keyValue(card, "Логин", u.optString("login"));
        Ui.keyValue(card, "Магазин", u.isNull("store") ? "Вся сеть" : u.optString("store"));
        content.addView(card);

        content.addView(Ui.section(this, "Настройки"));
        LinearLayout settings = Ui.card(this);
        server = Ui.keyValue(settings, getString(R.string.server), session.getServerUrl());
        content.addView(settings);

        Button changeServer = Ui.button(this, "Изменить адрес сервера", false);
        changeServer.setOnClickListener(v -> askText("Адрес сервера", "http://192.168.1.10:8080", session.getServerUrl(),
                InputType.TYPE_TEXT_VARIATION_URI, url -> {
                    if (!url.isEmpty()) {
                        session.setServerUrl(url);
                        server.setText(session.getServerUrl());
                    }
                }));
        content.addView(changeServer);

        Button password = Ui.button(this, getString(R.string.change_password), false);
        password.setOnClickListener(v -> askText(getString(R.string.change_password), "Новый пароль (не короче 8 символов)",
                null, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                p -> api.post("/api/me/password", Json.of("newPassword", p), cb(r -> toast("Пароль изменён")))));
        content.addView(password);

        Button logout = Ui.button(this, getString(R.string.logout), true);
        logout.setOnClickListener(v -> logout());
        content.addView(logout);
    }

    /** Токен аннулируется на сервере; если сервер недоступен, сеанс всё равно завершается на телефоне. */
    private void logout() {
        api.post("/api/logout", null, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                finishLogout();
            }

            @Override
            public void onError(ApiException error) {
                finishLogout();
            }
        });
    }

    private void finishLogout() {
        session.logout();
        if (alive()) {
            openLogin();
        }
    }
}
