package ru.kancsklad.app.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.function.Consumer;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.api.ApiException;
import ru.kancsklad.app.api.Session;
import ru.kancsklad.app.util.Ui;

/**
 * Общий родитель экранов: шапка, нижняя навигация, индикатор загрузки,
 * обработка ошибок сервера и типовые диалоги.
 */
public abstract class BaseActivity extends Activity {

    protected Session session;
    protected ApiClient api;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = Session.get(this);
        api = new ApiClient(this);
    }

    /** Если сотрудник не вошёл (или токен сброшен), открывает экран входа. */
    protected boolean requireLogin() {
        if (!session.isLoggedIn()) {
            openLogin();
            return false;
        }
        return true;
    }

    protected void openLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    protected void setHeader(String title, boolean back) {
        TextView t = findViewById(R.id.header_title);
        t.setText(title);
        View b = findViewById(R.id.header_back);
        if (back) {
            b.setOnClickListener(v -> finish());
        } else {
            b.setVisibility(View.GONE);
            t.setPaddingRelative(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        }
    }

    /** Нижняя навигация: Главная, Товары, Отчёты (если доступны роли), Профиль. */
    protected void setupBottomNav(int selectedId) {
        findViewById(R.id.bottom_nav).setVisibility(View.VISIBLE);
        findViewById(R.id.nav_reports).setVisibility(session.canSeeReports() ? View.VISIBLE : View.GONE);
        int[] ids = {R.id.nav_home, R.id.nav_products, R.id.nav_reports, R.id.nav_profile};
        Class<?>[] screens = {MainActivity.class, ProductsActivity.class, ReportsActivity.class, ProfileActivity.class};
        for (int k = 0; k < ids.length; k++) {
            TextView item = findViewById(ids[k]);
            boolean active = ids[k] == selectedId;
            item.setTextColor(getColor(active ? R.color.blue : R.color.text_secondary));
            item.setTypeface(null, active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            Class<?> target = screens[k];
            item.setOnClickListener(v -> {
                if (active) {
                    return;
                }
                Intent i = new Intent(this, target);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
                overridePendingTransition(0, 0);
                if (!(this instanceof MainActivity)) {
                    finish();
                }
            });
        }
    }

    protected LinearLayout content() {
        return findViewById(R.id.content);
    }

    /** Нижняя панель для основных кнопок экрана. */
    protected LinearLayout bottomBar() {
        LinearLayout bar = findViewById(R.id.bottom_bar);
        bar.setVisibility(View.VISIBLE);
        return bar;
    }

    protected void showProgress(boolean show) {
        View p = findViewById(R.id.progress);
        if (p != null) {
            p.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    protected boolean alive() {
        return !isFinishing() && !isDestroyed();
    }

    /** Обработчик ответа: скрывает индикатор загрузки, при ошибке показывает сообщение. */
    protected <T> ApiClient.Callback<T> cb(Consumer<T> onSuccess) {
        showProgress(true);
        return new ApiClient.Callback<T>() {
            @Override
            public void onSuccess(T result) {
                if (!alive()) {
                    return;
                }
                showProgress(false);
                onSuccess.accept(result);
            }

            @Override
            public void onError(ApiException error) {
                if (!alive()) {
                    return;
                }
                showProgress(false);
                showError(error);
            }
        };
    }

    /**
     * 401 – токен истёк или учётная запись заблокирована: переход на экран входа.
     * Остальные ошибки (нет связи, 400 – сообщение процедуры, 403 – нет прав) показываются в диалоге.
     */
    protected void showError(ApiException e) {
        if (e.code == 401) {
            session.logout();
            Toast.makeText(this, e.getMessage() + ". Войдите заново", Toast.LENGTH_LONG).show();
            openLogin();
            return;
        }
        String title = e.code == 0 ? "Нет связи" : e.code == 403 ? "Нет прав" : "Ошибка";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(e.getMessage())
                .setPositiveButton("OK", null)
                .show();
    }

    protected void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    protected void confirm(String title, String message, String yes, Runnable onYes) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(yes, (d, w) -> onYes.run())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Диалог с одним полем ввода. */
    protected void askText(String title, String hint, String initial, int inputType, Consumer<String> onOk) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setInputType(inputType);
        input.setSingleLine(true);
        if (initial != null) {
            input.setText(initial);
            input.setSelection(initial.length());
        }
        FrameLayout box = new FrameLayout(this);
        int p = Ui.dp(this, 20);
        box.setPadding(p, Ui.dp(this, 8), p, 0);
        box.addView(input);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("OK", (d, w) -> onOk.accept(input.getText().toString().trim()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    protected static final int NUMBER = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;

    /** Число из поля ввода; запятая допускается как разделитель. null – если введено не число. */
    protected static Double parseNumber(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.').replaceAll("[\\s\u00a0\u202f]", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
