package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;

import org.json.JSONObject;

import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.util.ChipGroup;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Экран "Список поставок" с фильтром по статусу. */
public class SuppliesActivity extends BaseListActivity {

    static final String[] STATUSES = {"Ожидается", "В пути", "Принята", "Частично принята", "Отменена"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHeader("Поставки", true);
        ChipGroup group = enableChips();
        group.add("Все", null);
        for (String s : STATUSES) {
            group.add(s, s);
        }
        group.select(0, false);
    }

    @Override
    protected String path() {
        String status = chips.selectedValue();
        return "/api/supplies" + (status == null ? "" : "?status=" + ApiClient.encode(status));
    }

    @Override
    protected Row toRow(JSONObject o) {
        String status = o.optString("status");
        return new Row("Поставка № " + o.optInt("supply_id"),
                o.optString("supplier") + " · " + o.optString("store") + "\nпозиций: " + o.optInt("item_count")
                        + " · план " + Format.date(o.optString("planned_date")),
                Format.money(o.optDouble("total", 0)))
                .badge(status, Ui.supplyStatus(status));
    }

    @Override
    protected void onRowClick(Row row) {
        Intent i = new Intent(this, SupplyActivity.class);
        i.putExtra(SupplyActivity.EXTRA_ID, row.data.optInt("supply_id"));
        startActivity(i);
    }
}
