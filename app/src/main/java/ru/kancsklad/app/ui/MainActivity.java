package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.api.ApiException;
import ru.kancsklad.app.api.Session;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Ui;

/** Экран "Главное меню": приветствие и роль, магазин, показатели склада и плитки разделов, доступных роли. */
public class MainActivity extends BaseActivity {

    private TextView storeInfo;
    private TextView stockValue;
    private TextView lowStock;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireLogin()) {
            return;
        }
        setContentView(R.layout.activity_scroll);
        setHeader(getString(R.string.app_name), false);
        setupBottomNav(R.id.nav_home);
        build();
        loadStore();
        if (session.canSeeReports()) {
            loadStock();
        }
    }

    private void build() {
        LinearLayout content = content();
        JSONObject user = session.getUser();

        LinearLayout hello = Ui.card(this);
        TextView name = new TextView(this);
        name.setText("Здравствуйте, " + user.optString("first_name") + "!");
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        name.setTextColor(getColor(R.color.text));
        name.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        hello.addView(name);
        Ui.keyBadge(hello, "Роль", session.role(), Ui.Kind.INFO);
        String store = user.isNull("store") ? "Вся сеть" : user.optString("store");
        Ui.keyValue(hello, "Магазин", store);
        storeInfo = Ui.keyValue(hello, "Адрес и часы работы", "—");
        content.addView(hello);

        if (session.canSeeReports()) {
            LinearLayout stats = Ui.card(this);
            stockValue = Ui.keyValue(stats, "Товар на складе (по закупке)", "…");
            lowStock = Ui.keyValue(stats, "Позиций ниже минимального запаса", "…");
            content.addView(stats);
        }

        content.addView(Ui.section(this, "Разделы"));
        List<String[]> tiles = new ArrayList<>();
        List<Class<?>> screens = new ArrayList<>();
        List<String> modes = new ArrayList<>();
        addTile(tiles, screens, modes, true, "Товары", "каталог и остатки", ProductsActivity.class, null);
        addTile(tiles, screens, modes, session.canSeeSupplies(), "Поставки", "приёмка товара", SuppliesActivity.class, null);
        addTile(tiles, screens, modes, session.canSeeChecks(), "Продажи", "чеки и оплаты", ChecksActivity.class, null);
        addTile(tiles, screens, modes, session.canSeeEmployees(), "Сотрудники", "должности и магазины",
                SearchListActivity.class, SearchListActivity.EMPLOYEES);
        addTile(tiles, screens, modes, session.canSeeSuppliers(), "Поставщики", "организации и контакты",
                SearchListActivity.class, SearchListActivity.SUPPLIERS);
        addTile(tiles, screens, modes, session.canSeeReports(), "Отчёты", "склад, продажи, должники", ReportsActivity.class, null);
        addTile(tiles, screens, modes, session.canManageDictionaries(), "Справочники", "и учётные записи",
                DictionariesActivity.class, null);

        // плитки по две в ряд
        for (int i = 0; i < tiles.size(); i += 2) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int k = i; k < i + 2; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 88), 1);
                lp.rightMargin = k == i ? Ui.dp(this, 6) : 0;
                lp.leftMargin = k == i ? 0 : Ui.dp(this, 6);
                lp.bottomMargin = Ui.dp(this, 12);
                if (k < tiles.size()) {
                    line.addView(tile(tiles.get(k), screens.get(k), modes.get(k)), lp);
                } else {
                    line.addView(new TextView(this), lp);
                }
            }
            content.addView(line);
        }
    }

    private static void addTile(List<String[]> tiles, List<Class<?>> screens, List<String> modes, boolean allowed,
                                String title, String hint, Class<?> screen, String mode) {
        if (allowed) {
            tiles.add(new String[]{title, hint});
            screens.add(screen);
            modes.add(mode);
        }
    }

    private LinearLayout tile(String[] text, Class<?> screen, String mode) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setBackgroundResource(R.drawable.bg_card);
        t.setElevation(Ui.dp(this, 1));
        t.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 8), 0);
        TextView title = new TextView(this);
        title.setText(text[0]);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTextColor(getColor(R.color.blue));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        TextView hint = new TextView(this);
        hint.setText(text[1]);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setTextColor(getColor(R.color.text_secondary));
        t.addView(title);
        t.addView(hint);
        t.setOnClickListener(v -> {
            Intent i = new Intent(this, screen);
            if (mode != null) {
                i.putExtra(SearchListActivity.EXTRA_MODE, mode);
            }
            startActivity(i);
        });
        return t;
    }

    /** Адрес и часы работы магазина сотрудника – из справочника магазинов. */
    private void loadStore() {
        JSONObject user = session.getUser();
        if (user.isNull("store_id")) {
            storeInfo.setText("—");
            return;
        }
        int storeId = user.optInt("store_id");
        api.getArray("/api/dictionaries/stores", quiet(array -> {
            for (JSONObject s : Json.list(array)) {
                if (s.optInt("id") == storeId) {
                    storeInfo.setText(s.optString("description"));
                }
            }
        }, storeInfo));
    }

    private void loadStock() {
        api.getArray("/api/reports/stock-value", quiet(array -> {
            double sum = 0;
            for (JSONObject s : Json.list(array)) {
                sum += s.optDouble("total", 0);
            }
            stockValue.setText(Format.money(sum));
        }, stockValue));
        api.getArray("/api/reports/low-stock", quiet(array -> lowStock.setText(String.valueOf(array.length())), lowStock));
    }

    /** Показатели главного экрана необязательны: при ошибке остаётся прочерк, диалог не показывается (кроме 401). */
    private <T> ApiClient.Callback<T> quiet(java.util.function.Consumer<T> ok, TextView target) {
        return new ApiClient.Callback<T>() {
            @Override
            public void onSuccess(T result) {
                if (alive()) {
                    ok.accept(result);
                }
            }

            @Override
            public void onError(ApiException e) {
                if (!alive()) {
                    return;
                }
                target.setText("—");
                if (e.code == 401) {
                    showError(e);
                }
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Session.get(this).isLoggedIn()) {
            openLogin();
        }
    }
}
