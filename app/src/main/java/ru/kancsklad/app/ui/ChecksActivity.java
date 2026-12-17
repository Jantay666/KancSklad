package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import org.json.JSONObject;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.util.ChipGroup;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Экран "Список продаж": чеки с фильтром по статусу, кнопка "Новый чек" для продавца. */
public class ChecksActivity extends BaseListActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHeader("Продажи", true);
        ChipGroup group = enableChips();
        group.add("Все", null);
        for (String s : new String[]{"Открыт", "Закрыт", "Возврат", "Аннулирован"}) {
            group.add(s, s);
        }
        group.select(0, false);
        if (session.canSell()) {
            Button add = Ui.button(this, getString(R.string.new_check), true);
            add.setOnClickListener(v -> startActivity(new Intent(this, NewCheckActivity.class)));
            bottomBar().addView(add);
        }
    }

    @Override
    protected String path() {
        String status = chips.selectedValue();
        return "/api/checks" + (status == null ? "" : "?status=" + ApiClient.encode(status));
    }

    @Override
    protected Row toRow(JSONObject o) {
        String status = o.optString("receipt_status");
        double sum = o.optDouble("receipt_total", 0);
        double paid = o.optDouble("paid", 0);
        String sub = o.optString("customer") + " · " + Format.dateTime(o.optString("sale_date"));
        if (paid < sum) {
            sub += "\nоплачено " + Format.money(paid);
        }
        return new Row("Чек № " + o.optInt("receipt_id"), sub, Format.money(sum)).badge(status, Ui.checkStatus(status));
    }

    @Override
    protected void onRowClick(Row row) {
        Intent i = new Intent(this, PaymentActivity.class);
        i.putExtra(PaymentActivity.EXTRA_ID, row.data.optInt("receipt_id"));
        startActivity(i);
    }
}
