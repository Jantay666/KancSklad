package ru.kancsklad.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import org.json.JSONObject;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.PdfExporter;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Результат отчёта: итоговая карточка, строки отчёта и экспорт в PDF. */
public class ReportActivity extends BaseListActivity {

    public static final String EXTRA_TYPE = "type";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_FROM = "from";
    public static final String EXTRA_TO = "to";

    public static final String STOCK_VALUE = "stock-value";
    public static final String LOW_STOCK = "low-stock";
    public static final String SALES = "sales";
    public static final String TOP_CUSTOMERS = "top-customers";
    public static final String EXPECTED = "expected";
    public static final String DEBTORS = "debtors";

    private String type;
    private String from;
    private String to;
    private String summaryText = "";
    private LinearLayout summary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        type = getIntent().getStringExtra(EXTRA_TYPE);
        from = getIntent().getStringExtra(EXTRA_FROM);
        to = getIntent().getStringExtra(EXTRA_TO);
        setHeader(getIntent().getStringExtra(EXTRA_TITLE), true);

        summary = Ui.card(this);
        summary.setVisibility(android.view.View.GONE);
        ((LinearLayout) findViewById(R.id.top_box)).addView(summary);

        Button export = Ui.button(this, getString(R.string.export_pdf), false);
        export.setOnClickListener(v -> exportPdf());
        bottomBar().addView(export);
    }

    private boolean withPeriod() {
        return SALES.equals(type) || TOP_CUSTOMERS.equals(type);
    }

    @Override
    protected String path() {
        return "/api/reports/" + type + (withPeriod() ? "?from=" + from + "&to=" + to : "");
    }

    @Override
    protected Row toRow(JSONObject o) {
        switch (type) {
            case STOCK_VALUE:
                return new Row(o.optString("store"), null, Format.money(o.optDouble("total", 0)));
            case LOW_STOCK: {
                double rest = o.optDouble("stock", 0);
                return new Row(o.optString("name"),
                        o.optString("store") + " · остаток " + Format.number(rest)
                                + " при минимуме " + Format.number(o.optDouble("min_stock", 0)), null)
                        .badge(rest <= 0 ? "Нет" : "Мало", rest <= 0 ? Ui.Kind.ERR : Ui.Kind.WARN);
            }
            case SALES: {
                double qty = o.optDouble("quantity", 0);
                double price = o.optDouble("sale_price", 0);
                return new Row(o.optString("name"),
                        Format.dateTime(o.optString("sale_date")) + " · " + Format.number(qty) + " × " + Format.money(price),
                        Format.money(qty * price));
            }
            case TOP_CUSTOMERS:
                return new Row(o.optString("customer"), null, Format.money(o.optDouble("total_spent", 0)));
            case EXPECTED: {
                Row row = new Row(o.optString("name"),
                        o.optString("store") + " · " + Format.number(o.optDouble("quantity", 0)) + " шт. · план "
                                + Format.date(o.optString("planned_date")), null);
                return o.optBoolean("out_of_stock") ? row.badge("Нет на складе", Ui.Kind.ERR) : row;
            }
            case DEBTORS:
            default:
                return new Row("Чек № " + o.optInt("receipt_id") + " · " + o.optString("customer"),
                        "Сумма " + Format.money(o.optDouble("receipt_total", 0)) + " · оплачено "
                                + Format.money(o.optDouble("paid", 0)) + " · " + Format.date(o.optString("sale_date")),
                        Format.money(o.optDouble("debt", 0)))
                        .valueColor(getColor(R.color.red));
        }
    }

    @Override
    protected void onLoaded(List<JSONObject> items) {
        summary.removeAllViews();
        summaryText = "";
        if (withPeriod()) {
            summaryText = "Период: " + show(from) + " – " + show(to);
            Ui.keyValue(summary, "Период", show(from) + " – " + show(to));
        }
        if (SALES.equals(type)) {
            double sum = 0;
            for (JSONObject o : items) {
                sum += o.optDouble("quantity", 0) * o.optDouble("sale_price", 0);
            }
            Ui.keyValue(summary, "Выручка за период", Format.money(sum));
            summaryText += " · выручка " + Format.money(sum);
        }
        if (STOCK_VALUE.equals(type)) {
            double sum = 0;
            for (JSONObject o : items) {
                sum += o.optDouble("total", 0);
            }
            Ui.keyValue(summary, "Всего по сети", Format.money(sum));
            summaryText = "Всего по сети: " + Format.money(sum);
        }
        if (DEBTORS.equals(type)) {
            double debt = 0;
            for (JSONObject o : items) {
                debt += o.optDouble("debt", 0);
            }
            Ui.keyValue(summary, "Неоплаченных чеков", String.valueOf(items.size()));
            android.widget.TextView total = Ui.keyValue(summary, "Общий долг", Format.money(debt));
            total.setTextColor(getColor(R.color.red));
            total.setTypeface(null, android.graphics.Typeface.BOLD);
            summaryText = "Неоплаченных чеков: " + items.size() + " · общий долг " + Format.money(debt);
        }
        summary.setVisibility(summary.getChildCount() > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    @Override
    protected void onRowClick(Row row) {
        if (DEBTORS.equals(type) && session.canSeeChecks()) {
            Intent i = new Intent(this, PaymentActivity.class);
            i.putExtra(PaymentActivity.EXTRA_ID, row.data.optInt("receipt_id"));
            startActivity(i);
        }
    }

    private static String show(String iso) {
        return LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
    }

    private void exportPdf() {
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String name = "kancsklad-" + type + "-" + LocalDate.now() + "-" + System.currentTimeMillis() % 100000 + ".pdf";
        String subtitle = "Сформирован " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                + (summaryText.isEmpty() ? "" : " · " + summaryText);
        try {
            String saved = PdfExporter.export(this, name, title, subtitle, adapter.getRows());
            toast("PDF сохранён: " + name);
            if (saved.startsWith("content://")) {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(Uri.parse(saved), "application/pdf");
                view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivity(view);
                } catch (ActivityNotFoundException ignored) {
                    // нет программы для просмотра PDF – файл остаётся в "Загрузках"
                }
            }
        } catch (IOException e) {
            toast("Не удалось сохранить PDF: " + e.getMessage());
        }
    }
}
