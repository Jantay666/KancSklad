package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import org.json.JSONObject;

import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Экран "Карточка поставки": поставщик, магазин, даты, статус, позиции и сумма; переход к приёмке. */
public class SupplyActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private int supplyId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        supplyId = getIntent().getIntExtra(EXTRA_ID, 0);
        setHeader("Поставка № " + supplyId, true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (requireLogin()) {
            api.getObject("/api/supplies/" + supplyId, cb(this::show));
        }
    }

    private void show(JSONObject s) {
        LinearLayout content = content();
        content.removeAllViews();
        String status = s.optString("status");

        LinearLayout card = Ui.card(this);
        Ui.keyValue(card, "Поставщик", s.optString("supplier"));
        Ui.keyValue(card, "Магазин", s.optString("store"));
        Ui.keyValue(card, "Плановая дата", Format.date(s.optString("planned_date")));
        Ui.keyValue(card, "Дата поставки", Format.date(s.optString("delivery_date")));
        Ui.keyBadge(card, "Статус", status, Ui.supplyStatus(status));
        content.addView(card);

        List<JSONObject> items = Json.list(s.optJSONArray("items"));
        content.addView(Ui.section(this, "Позиции поставки (" + items.size() + ")"));
        double total = 0;
        for (JSONObject p : items) {
            double plan = p.optDouble("planned_qty", 0);
            double price = p.optDouble("purchase_price", 0);
            total += plan * price;
            String fact = p.isNull("actual_qty") ? "" :
                    " · принято " + Format.number(p.optDouble("actual_qty"));
            Ui.addRow(content, new Row(p.optString("name"),
                    "заказано " + Format.number(plan) + " · закупка " + Format.money(price) + fact,
                    Format.money(plan * price)), null);
        }
        LinearLayout sum = Ui.card(this);
        Ui.keyValue(sum, "Сумма поставки", Format.money(total)).setTypeface(null, android.graphics.Typeface.BOLD);
        content.addView(sum);

        LinearLayout bar = findViewById(R.id.bottom_bar);
        bar.removeAllViews();
        boolean waiting = "Ожидается".equals(status) || "В пути".equals(status);
        if (session.canReceiveSupply() && waiting) {
            Button receive = Ui.button(this, "Приёмка поставки", true);
            receive.setOnClickListener(v -> {
                Intent i = new Intent(this, ReceiveSupplyActivity.class);
                i.putExtra(EXTRA_ID, supplyId);
                startActivity(i);
            });
            bottomBar().addView(receive);
        }
    }
}
