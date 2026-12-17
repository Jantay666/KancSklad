package ru.kancsklad.app.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.api.ApiException;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/**
 * Экран "Новый чек": выбор покупателя, поиск товара, позиции с изменением количества, итог.
 * Кнопка "К оплате" создаёт чек (POST /api/checks), добавляет позиции (POST /api/checks/{id}/items)
 * и открывает экран оплаты.
 */
public class NewCheckActivity extends BaseActivity {

    /** Позиция чека до отправки на сервер. */
    private static final class CartItem {
        int productId;
        String name;
        double price;
        double rest;
        double qty;
    }

    private final Map<Integer, CartItem> cart = new LinkedHashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Integer customerId;
    private String customerName = "Без покупателя";

    private TextView customerView;
    private EditText search;
    private LinearLayout results;
    private TextView cartTitle;
    private LinearLayout cartBox;
    private TextView warning;
    private TextView total;
    private Button pay;
    private int searchNo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setHeader("Новый чек", true);
        if (!requireLogin()) {
            return;
        }
        build();
        refreshCart();
    }

    private void build() {
        LinearLayout content = content();

        // покупатель
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView label = new TextView(this, null, 0, R.style.Label);
        label.setText("Покупатель");
        customerView = new TextView(this);
        customerView.setTextColor(getColor(R.color.text));
        customerView.setTypeface(null, android.graphics.Typeface.BOLD);
        texts.addView(label);
        texts.addView(customerView);
        line.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView change = new TextView(this);
        change.setText("Изменить");
        change.setTextColor(getColor(R.color.blue));
        change.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), 0, Ui.dp(this, 8));
        change.setOnClickListener(v -> chooseCustomer());
        line.addView(change);
        card.addView(line);
        content.addView(card);
        customerView.setText(customerName);

        // поиск товара
        search = Ui.field(this, InputType.TYPE_CLASS_TEXT);
        search.setHint(R.string.search_check_product);
        ((LinearLayout.LayoutParams) search.getLayoutParams()).bottomMargin = Ui.dp(this, 8);
        content.addView(search);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        content.addView(results);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacksAndMessages(null);
                handler.postDelayed(NewCheckActivity.this::searchProducts, 400);
            }
        });

        cartTitle = Ui.section(this, "");
        content.addView(cartTitle);
        cartBox = new LinearLayout(this);
        cartBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(cartBox);
        warning = Ui.note(this, "", true);
        content.addView(warning);

        // итог и кнопка
        LinearLayout bar = bottomBar();
        LinearLayout totalLine = new LinearLayout(this);
        totalLine.setGravity(Gravity.CENTER_VERTICAL);
        totalLine.setPadding(0, 0, 0, Ui.dp(this, 8));
        TextView t = new TextView(this);
        t.setText("Итого");
        t.setTextColor(getColor(R.color.text_secondary));
        totalLine.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        total = new TextView(this);
        total.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        total.setTextColor(getColor(R.color.text));
        total.setTypeface(null, android.graphics.Typeface.BOLD);
        totalLine.addView(total);
        bar.addView(totalLine);
        pay = Ui.button(this, getString(R.string.to_payment), true);
        pay.setOnClickListener(v -> checkout());
        bar.addView(pay);
    }

    private void chooseCustomer() {
        api.getArray("/api/customers", cb(array -> {
            List<JSONObject> list = Json.list(array);
            String[] names = new String[list.size() + 1];
            names[0] = "Без покупателя";
            for (int i = 0; i < list.size(); i++) {
                JSONObject c = list.get(i);
                names[i + 1] = c.optString("full_name") + (c.isNull("card") ? "" : " · карта " + c.optString("card"));
            }
            new AlertDialog.Builder(this)
                    .setTitle("Покупатель")
                    .setItems(names, (d, which) -> {
                        if (which == 0) {
                            customerId = null;
                            customerName = "Без покупателя";
                        } else {
                            customerId = list.get(which - 1).optInt("id");
                            customerName = list.get(which - 1).optString("full_name");
                        }
                        customerView.setText(customerName);
                    })
                    .show();
        }));
    }

    private void searchProducts() {
        String q = search.getText().toString().trim();
        int my = ++searchNo;
        if (q.isEmpty()) {
            results.removeAllViews();
            return;
        }
        api.getArray("/api/products?search=" + ApiClient.encode(q), cb(array -> {
            if (my != searchNo) {
                return;
            }
            results.removeAllViews();
            List<JSONObject> list = Json.list(array);
            if (list.isEmpty()) {
                results.addView(Ui.note(this, "Товар не найден", false));
            }
            for (int i = 0; i < Math.min(8, list.size()); i++) {
                JSONObject p = list.get(i);
                double rest = p.optDouble("stock", 0);
                Row row = new Row(p.optString("name"), "остаток " + Format.number(rest),
                        Format.money(p.optDouble("sale_price", 0)));
                Ui.addRow(results, row, v -> addToCart(p));
            }
        }));
    }

    private void addToCart(JSONObject p) {
        int id = p.optInt("product_id");
        CartItem item = cart.get(id);
        if (item == null) {
            item = new CartItem();
            item.productId = id;
            item.name = p.optString("name");
            item.price = p.optDouble("sale_price", 0);
            item.rest = p.optDouble("stock", 0);
            cart.put(id, item);
        }
        item.qty += 1;
        search.setText("");
        results.removeAllViews();
        refreshCart();
    }

    private void refreshCart() {
        cartBox.removeAllViews();
        cartTitle.setText("Позиции чека (" + cart.size() + ")");
        double sum = 0;
        StringBuilder shortage = new StringBuilder();
        for (CartItem item : new ArrayList<>(cart.values())) {
            sum += item.price * item.qty;
            cartBox.addView(cartRow(item));
            if (item.qty > item.rest) {
                if (shortage.length() > 0) {
                    shortage.append('\n');
                }
                shortage.append(item.name).append(": недостаточно товара на складе, не хватает ")
                        .append(Format.number(item.qty - item.rest)).append(" ед.");
            }
        }
        if (cart.isEmpty()) {
            cartBox.addView(Ui.note(this, "Найдите товар и нажмите на него, чтобы добавить в чек", false));
        }
        warning.setText(shortage);
        warning.setVisibility(shortage.length() > 0 ? View.VISIBLE : View.GONE);
        total.setText(Format.money(sum));
        pay.setEnabled(!cart.isEmpty() && shortage.length() == 0);
    }

    private View cartRow(CartItem item) {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout top = new LinearLayout(this);
        TextView name = new TextView(this);
        name.setText(item.name);
        name.setTextColor(getColor(R.color.text));
        name.setTypeface(null, android.graphics.Typeface.BOLD);
        top.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView lineSum = new TextView(this);
        lineSum.setText(Format.money(item.price * item.qty));
        lineSum.setTextColor(getColor(R.color.text));
        top.addView(lineSum);
        card.addView(top);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView price = new TextView(this);
        price.setText(Format.money(item.price) + " за ед.");
        price.setTextColor(getColor(R.color.text_secondary));
        price.setTextSize(12);
        bottom.addView(price, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        // счётчик количества: − N +
        LinearLayout stepper = new LinearLayout(this);
        stepper.setBackgroundResource(R.drawable.bg_field);
        stepper.setGravity(Gravity.CENTER_VERTICAL);
        TextView minus = stepButton("−");
        TextView qty = new TextView(this);
        qty.setText(Format.number(item.qty));
        qty.setTextColor(getColor(R.color.text));
        qty.setGravity(Gravity.CENTER);
        qty.setMinWidth(Ui.dp(this, 40));
        TextView plus = stepButton("+");
        stepper.addView(minus);
        stepper.addView(qty);
        stepper.addView(plus);
        bottom.addView(stepper);
        card.addView(bottom);

        minus.setOnClickListener(v -> {
            item.qty -= 1;
            if (item.qty <= 0) {
                cart.remove(item.productId);
            }
            refreshCart();
        });
        plus.setOnClickListener(v -> {
            item.qty += 1;
            refreshCart();
        });
        qty.setOnClickListener(v -> askText("Количество", "Количество", Format.plain(item.qty), NUMBER, text -> {
            Double q = parseNumber(text);
            if (q == null || q < 0) {
                toast("Введите количество числом");
                return;
            }
            if (q == 0) {
                cart.remove(item.productId);
            } else {
                item.qty = q;
            }
            refreshCart();
        }));
        return card;
    }

    private TextView stepButton(String text) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        b.setTextColor(getColor(R.color.blue));
        b.setGravity(Gravity.CENTER);
        b.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 36)));
        return b;
    }

    /** Создаёт чек и по очереди добавляет позиции. */
    private void checkout() {
        pay.setEnabled(false);
        JSONObject body = customerId == null ? new JSONObject() : Json.of("customerId", customerId);
        api.post("/api/checks", body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                if (alive()) {
                    addItems(result.optInt("checkId"), new ArrayList<>(cart.values()), 0);
                }
            }

            @Override
            public void onError(ApiException e) {
                if (alive()) {
                    pay.setEnabled(true);
                    showError(e);
                }
            }
        });
    }

    private void addItems(int checkId, List<CartItem> items, int index) {
        if (index == items.size()) {
            openPayment(checkId);
            return;
        }
        CartItem item = items.get(index);
        showProgress(true);
        api.post("/api/checks/" + checkId + "/items", Json.of("productId", item.productId, "quantity", item.qty),
                new ApiClient.Callback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject result) {
                        if (alive()) {
                            addItems(checkId, items, index + 1);
                        }
                    }

                    @Override
                    public void onError(ApiException e) {
                        if (!alive()) {
                            return;
                        }
                        showProgress(false);
                        if (e.code == 401) {
                            showError(e);
                            return;
                        }
                        // чек уже создан: сообщаем, какая позиция не добавлена, и открываем оплату
                        new AlertDialog.Builder(NewCheckActivity.this)
                                .setTitle("Позиция не добавлена")
                                .setMessage("Чек № " + checkId + ": товар \"" + item.name + "\" не добавлен.\n" + e.getMessage())
                                .setPositiveButton("OK", (d, w) -> openPayment(checkId))
                                .setCancelable(false)
                                .show();
                    }
                });
    }

    private void openPayment(int checkId) {
        Intent i = new Intent(this, PaymentActivity.class);
        i.putExtra(PaymentActivity.EXTRA_ID, checkId);
        startActivity(i);
        finish();
    }
}
