package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;

import org.json.JSONObject;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.util.ChipGroup;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/**
 * Экран "Список товаров": поиск по наименованию, фильтр по категории, остаток с бейджем "Есть", "Мало", "Нет".
 * С флагом EXTRA_PICK_PRICES открывается из "Отчётов" для выбора товара в отчёте "История цен".
 */
public class ProductsActivity extends BaseListActivity {

    public static final String EXTRA_PICK_PRICES = "pick_prices";

    private boolean pickForPrices;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickForPrices = getIntent().getBooleanExtra(EXTRA_PICK_PRICES, false);
        setHeader(pickForPrices ? "История цен: выберите товар" : getString(R.string.nav_products), pickForPrices);
        if (!pickForPrices) {
            setupBottomNav(R.id.nav_products);
        }
        enableSearch(getString(R.string.search_product));
        ChipGroup group = enableChips();
        group.add("Все", null);
        group.select(0, false);
        loadCategories(group);
    }

    private void loadCategories(ChipGroup group) {
        if (!session.isLoggedIn()) {
            return;
        }
        api.getArray("/api/products/categories", cb(array -> {
            for (JSONObject c : Json.list(array)) {
                group.add(c.optString("category_name"), String.valueOf(c.optInt("category_id")));
            }
        }));
    }

    @Override
    protected String path() {
        StringBuilder p = new StringBuilder("/api/products?");
        if (!query().isEmpty()) {
            p.append("search=").append(ApiClient.encode(query())).append('&');
        }
        if (chips != null && chips.selectedValue() != null) {
            p.append("categoryId=").append(chips.selectedValue());
        }
        return p.toString();
    }

    @Override
    protected Row toRow(JSONObject o) {
        double rest = o.optDouble("stock", 0);
        double min = o.optDouble("min_stock", 0);
        Row row = new Row(o.optString("name"),
                o.optString("sku") + " · " + o.optString("category") + " · остаток " + Format.number(rest),
                Format.money(o.optDouble("sale_price", 0)));
        return row.badge(stockLabel(rest, min), stockKind(rest, min));
    }

    static String stockLabel(double rest, double min) {
        return rest <= 0 ? "Нет" : rest < min ? "Мало" : "Есть";
    }

    static Ui.Kind stockKind(double rest, double min) {
        return rest <= 0 ? Ui.Kind.ERR : rest < min ? Ui.Kind.WARN : Ui.Kind.OK;
    }

    @Override
    protected void onRowClick(Row row) {
        int id = row.data.optInt("product_id");
        String name = row.data.optString("name");
        Intent i;
        if (pickForPrices) {
            i = new Intent(this, PriceHistoryActivity.class);
        } else {
            i = new Intent(this, ProductActivity.class);
            i.putExtra(ProductActivity.EXTRA_REST, row.data.optDouble("stock", 0));
        }
        i.putExtra(ProductActivity.EXTRA_ID, id);
        i.putExtra(ProductActivity.EXTRA_NAME, name);
        startActivity(i);
    }
}
