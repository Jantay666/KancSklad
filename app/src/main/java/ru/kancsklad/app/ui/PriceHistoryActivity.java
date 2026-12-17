package ru.kancsklad.app.ui;

import android.os.Bundle;
import android.widget.LinearLayout;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Экран "История цен": график изменения цены и список изменений (старая и новая цена). */
public class PriceHistoryActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setHeader(getString(R.string.price_history), true);
        if (!requireLogin()) {
            return;
        }
        int id = getIntent().getIntExtra(ProductActivity.EXTRA_ID, 0);
        api.getArray("/api/products/" + id + "/prices", cb(array -> show(Json.list(array))));
    }

    private void show(List<JSONObject> items) {
        LinearLayout content = content();
        content.addView(Ui.section(this, getIntent().getStringExtra(ProductActivity.EXTRA_NAME)));
        if (items.isEmpty()) {
            content.addView(Ui.note(this, "Цена товара не менялась", false));
            return;
        }

        // точки графика: начальная цена и цена после каждого изменения
        List<Double> prices = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        JSONObject first = items.get(0);
        if (!first.isNull("old_price")) {
            prices.add(first.optDouble("old_price"));
            labels.add("");
        }
        for (JSONObject o : items) {
            prices.add(o.optDouble("new_price"));
            labels.add(Format.date(o.optString("changed_at")));
        }
        LinearLayout chartCard = Ui.card(this);
        PriceChartView chart = new PriceChartView(this, null);
        chart.setData(prices, labels);
        chartCard.addView(chart, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 180)));
        content.addView(chartCard);

        content.addView(Ui.section(this, "Изменения (" + items.size() + ")"));
        for (int i = items.size() - 1; i >= 0; i--) {
            JSONObject o = items.get(i);
            String old = o.isNull("old_price") ? "—" : Format.money(o.optDouble("old_price"));
            Ui.addRow(content, new Row(old + " → " + Format.money(o.optDouble("new_price")),
                    Format.dateTime(o.optString("changed_at")), null), null);
        }
    }
}
