package ru.kancsklad.app.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Ui;

/**
 * Экран "Приёмка поставки": ввод фактического количества по позициям.
 * При недостаче показывается предупреждение: поставка получит статус "Частично принята".
 */
public class ReceiveSupplyActivity extends BaseActivity {

    private int supplyId;
    private final List<JSONObject> items = new ArrayList<>();
    private final List<EditText> inputs = new ArrayList<>();
    private final List<TextView> shortageBadges = new ArrayList<>();
    private TextView warning;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        supplyId = getIntent().getIntExtra(SupplyActivity.EXTRA_ID, 0);
        setHeader("Приёмка поставки № " + supplyId, true);
        if (requireLogin()) {
            api.getObject("/api/supplies/" + supplyId, cb(this::show));
        }
    }

    private void show(JSONObject s) {
        LinearLayout content = content();
        LinearLayout card = Ui.card(this);
        Ui.keyValue(card, "Поставщик", s.optString("supplier"));
        Ui.keyValue(card, "Плановая дата", Format.date(s.optString("planned_date")));
        String status = s.optString("status");
        Ui.keyBadge(card, "Статус", status, Ui.supplyStatus(status));
        content.addView(card);

        items.addAll(Json.list(s.optJSONArray("items")));
        content.addView(Ui.section(this, "Позиции поставки (" + items.size() + ")"));
        for (JSONObject p : items) {
            content.addView(positionCard(p));
        }
        warning = Ui.note(this, getString(R.string.supply_shortage), true);
        warning.setVisibility(View.GONE);
        content.addView(warning);
        updateShortage();

        LinearLayout bar = bottomBar();
        Button accept = Ui.button(this, getString(R.string.accept_supply), true);
        accept.setOnClickListener(v -> accept());
        Button cancel = Ui.button(this, getString(R.string.cancel), false);
        cancel.setOnClickListener(v -> finish());
        bar.addView(accept);
        bar.addView(cancel);
    }

    private View positionCard(JSONObject p) {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        TextView name = new TextView(this);
        name.setText(p.optString("name"));
        name.setTextColor(getColor(R.color.text));
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(name);

        LinearLayout line = new LinearLayout(this);
        TextView info = new TextView(this);
        info.setText("Заказано " + Format.number(p.optDouble("planned_qty")) + " шт. · закупка "
                + Format.money(p.optDouble("purchase_price")));
        info.setTextColor(getColor(R.color.text_secondary));
        info.setTextSize(12);
        line.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView badge = Ui.badge(this, "", Ui.Kind.WARN);
        badge.setVisibility(View.GONE);
        line.addView(badge);
        shortageBadges.add(badge);
        card.addView(line);

        TextView label = new TextView(this, null, 0, R.style.Label);
        label.setText("Принято фактически, шт.");
        label.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
        card.addView(label);
        EditText input = Ui.field(this, NUMBER);
        input.setText(Format.plain(p.optDouble("planned_qty")));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateShortage();
            }
        });
        card.addView(input, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 48)));
        inputs.add(input);
        return card;
    }

    /** Бейдж "Недостача N" у позиции и общее предупреждение. */
    private void updateShortage() {
        boolean any = false;
        for (int i = 0; i < items.size(); i++) {
            Double fact = parseNumber(inputs.get(i).getText().toString());
            double plan = items.get(i).optDouble("planned_qty");
            TextView badge = shortageBadges.get(i);
            if (fact != null && fact < plan) {
                Ui.badge(badge, "Недостача " + Format.number(plan - fact), Ui.Kind.WARN);
                any = true;
            } else {
                badge.setVisibility(View.GONE);
            }
        }
        if (warning != null) {
            warning.setVisibility(any ? View.VISIBLE : View.GONE);
        }
    }

    private void accept() {
        JSONArray list = new JSONArray();
        for (int i = 0; i < items.size(); i++) {
            Double fact = parseNumber(inputs.get(i).getText().toString());
            if (fact == null || fact < 0) {
                toast("Проверьте количество: " + items.get(i).optString("name"));
                return;
            }
            list.put(Json.of("positionId", items.get(i).optInt("supply_item_id"), "actual", fact));
        }
        confirm("Принять поставку?", "Партии товара будут добавлены на склад. Отменить приёмку нельзя.", "Принять",
                () -> api.post("/api/supplies/" + supplyId + "/receive", Json.of("items", list), cb(r -> {
                    toast("Поставка: " + r.optString("status"));
                    finish();
                })));
    }
}
