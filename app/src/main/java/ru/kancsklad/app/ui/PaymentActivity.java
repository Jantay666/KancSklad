package ru.kancsklad.app.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.ChipGroup;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/**
 * Экран "Оплата чека": сумма чека, оплачено и к оплате, позиции, проведённые оплаты.
 * Для открытого чека продавец выбирает способ оплаты и вводит сумму (POST /api/checks/{id}/payments).
 */
public class PaymentActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";

    private int checkId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        checkId = getIntent().getIntExtra(EXTRA_ID, 0);
        setHeader("Оплата · чек № " + checkId, true);
        load();
    }

    private void load() {
        if (requireLogin()) {
            api.getObject("/api/checks/" + checkId, cb(this::show));
        }
    }

    private void show(JSONObject c) {
        LinearLayout content = content();
        content.removeAllViews();
        LinearLayout bar = findViewById(R.id.bottom_bar);
        bar.removeAllViews();

        String status = c.optString("receipt_status");
        double debt = c.optDouble("debt", 0);
        LinearLayout card = Ui.card(this);
        Ui.keyBadge(card, "Статус чека", status, Ui.checkStatus(status));
        Ui.keyValue(card, "Дата", Format.dateTime(c.optString("sale_date")));
        Ui.keyValue(card, "Сумма чека", Format.money(c.optDouble("receipt_total", 0)));
        Ui.keyValue(card, "Оплачено", Format.money(c.optDouble("paid", 0)));
        TextView toPay = Ui.keyValue(card, "К оплате", Format.money(debt));
        toPay.setTextColor(getColor(debt > 0 ? R.color.red : R.color.green));
        toPay.setTypeface(null, android.graphics.Typeface.BOLD);
        content.addView(card);

        List<JSONObject> items = Json.list(c.optJSONArray("items"));
        content.addView(Ui.section(this, "Позиции чека (" + items.size() + ")"));
        for (JSONObject p : items) {
            Ui.addRow(content, new Row(p.optString("name"),
                    Format.number(p.optDouble("quantity")) + " × " + Format.money(p.optDouble("sale_price")),
                    Format.money(p.optDouble("total"))), null);
        }

        boolean canPay = session.canSell() && "Открыт".equals(status) && debt > 0;
        EditText amount = null;
        ChipGroup methods = null;
        if (canPay) {
            content.addView(label("Способ оплаты"));
            HorizontalScrollView scroll = new HorizontalScrollView(this);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout chipBox = new LinearLayout(this);
            scroll.addView(chipBox);
            content.addView(scroll);
            methods = new ChipGroup(chipBox);
            for (String m : new String[]{"Наличные", "Карта", "СБП", "Бонусы"}) {
                methods.add(m, m);
            }
            methods.select(0, false);

            TextView sumLabel = label("Сумма оплаты, ₽");
            sumLabel.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 4));
            content.addView(sumLabel);
            amount = Ui.field(this, NUMBER);
            amount.setText(Format.plain(debt));
            content.addView(amount);
            TextView hint = label("Не больше суммы к оплате");
            hint.setPadding(0, Ui.dp(this, 4), 0, 0);
            content.addView(hint);
        }

        List<JSONObject> payments = Json.list(c.optJSONArray("payments"));
        content.addView(Ui.section(this, "Оплаты по чеку (" + payments.size() + ")"));
        for (JSONObject p : payments) {
            String st = p.optString("payment_status");
            Ui.Kind kind = "Проведена".equals(st) ? Ui.Kind.OK : "Отклонена".equals(st) ? Ui.Kind.ERR : Ui.Kind.INFO;
            Ui.addRow(content, new Row(p.optString("payment_method") + " · " + Format.money(p.optDouble("amount")),
                    Format.dateTime(p.optString("payment_date")), null).badge(st, kind), null);
        }
        content.addView(Ui.note(this, getString(R.string.payment_hint), false));

        if (canPay) {
            EditText amountField = amount;
            ChipGroup methodGroup = methods;
            Button accept = Ui.button(this, getString(R.string.accept_payment), true);
            accept.setOnClickListener(v -> pay(amountField, methodGroup.selectedValue()));
            bottomBar().addView(accept);
        } else {
            bar.setVisibility(android.view.View.GONE);
        }
    }

    private TextView label(String text) {
        TextView t = new TextView(this, null, 0, R.style.Label);
        t.setText(text);
        t.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        return t;
    }

    private void pay(EditText amountField, String method) {
        Double amount = parseNumber(amountField.getText().toString());
        if (amount == null || amount <= 0) {
            toast("Введите сумму оплаты");
            return;
        }
        api.post("/api/checks/" + checkId + "/payments", Json.of("amount", amount, "method", method), cb(r -> {
            toast("Закрыт".equals(r.optString("receipt_status")) ? "Оплата принята, чек закрыт"
                    : "Оплата принята, осталось " + Format.money(r.optDouble("debt", 0)));
            load();
        }));
    }
}
