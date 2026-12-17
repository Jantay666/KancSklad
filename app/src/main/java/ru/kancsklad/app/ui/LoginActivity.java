package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONObject;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.api.ApiException;
import ru.kancsklad.app.util.Json;

/** Экран "Авторизация": вход логином и паролем учётной записи PostgreSQL, настройка адреса сервера. */
public class LoginActivity extends BaseActivity {

    private EditText login;
    private EditText password;
    private TextView error;
    private Button enter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (session.isLoggedIn()) {
            openMain();
            return;
        }
        setContentView(R.layout.activity_login);
        login = findViewById(R.id.login);
        password = findViewById(R.id.password);
        error = findViewById(R.id.error);
        enter = findViewById(R.id.enter);

        enter.setOnClickListener(v -> doLogin());
        password.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                doLogin();
                return true;
            }
            return false;
        });
        findViewById(R.id.server).setOnClickListener(v -> editServer());
        showServer();
    }

    private void showServer() {
        TextView server = findViewById(R.id.server);
        server.setText(getString(R.string.server) + ": " + session.getServerUrl() + " (изменить)");
    }

    /** IP-адрес компьютера с сервером может меняться, поэтому его можно ввести на экране входа. */
    private void editServer() {
        askText("Адрес сервера", "http://192.168.1.10:8080", session.getServerUrl(), InputType.TYPE_TEXT_VARIATION_URI,
                url -> {
                    if (url.isEmpty()) {
                        return;
                    }
                    session.setServerUrl(url);
                    showServer();
                    checkServer();
                });
    }

    private void checkServer() {
        api.getObject("/api/health", new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                toast("Сервер доступен");
            }

            @Override
            public void onError(ApiException e) {
                if (alive()) {
                    showError(e);
                }
            }
        });
    }

    private void doLogin() {
        String l = login.getText().toString().trim().toLowerCase();
        String p = password.getText().toString();
        if (l.isEmpty() || p.isEmpty()) {
            showLoginError("Введите логин и пароль");
            return;
        }
        error.setVisibility(View.GONE);
        enter.setEnabled(false);
        showProgress(true);
        api.post("/api/login", Json.of("login", l, "password", p), new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                if (!alive()) {
                    return;
                }
                session.login(result.optString("token"), result.optJSONObject("user"));
                openMain();
            }

            @Override
            public void onError(ApiException e) {
                if (!alive()) {
                    return;
                }
                showProgress(false);
                enter.setEnabled(true);
                showLoginError(e.getMessage());
            }
        });
    }

    private void showLoginError(String text) {
        error.setText(text);
        error.setVisibility(View.VISIBLE);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
