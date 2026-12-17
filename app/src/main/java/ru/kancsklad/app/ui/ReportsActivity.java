package ru.kancsklad.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Экран «Отчёты»: выбор периода и плитки отчётов. */
public class ReportsActivity extends BaseActivity {

    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private LocalDate from = LocalDate.now().withDayOfMonth(1);
    private LocalDate to = LocalDate.now();
    private Button fromButton;
    private Button toButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setHeader(getString(R.string.nav_reports), false);
        if (!requireLogin()) {
            return;
        }
        setupBottomNav(R.id.nav_reports);
        LinearLayout content = content();

        content.addView(Ui.section(this, "Период"));
        LinearLayout period = new LinearLayout(this);
        fromButton = Ui.button(this, "", false);
        toButton = Ui.button(this, "", false);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
        lp1.rightMargin = Ui.dp(this, 6);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, Ui.dp(this, 48), 1);
        lp2.leftMargin = Ui.dp(this, 6);
        period.addView(fromButton, lp1);
        period.addView(toButton, lp2);
        content.addView(period);
        fromButton.setOnClickListener(v -> pick(true));
        toButton.setOnClickListener(v -> pick(false));
        showPeriod();

        content.addView(Ui.section(this, "Отчёты"));
        report(content, ReportActivity.STOCK_VALUE, "Стоимость товара на складе", "по закупочным ценам, по магазинам");
        report(content, ReportActivity.LOW_STOCK, "Товары ниже минимального запаса", "по магазинам");
        report(content, ReportActivity.SALES, "Продажи за период", "проданные товары за выбранный период");
        report(content, ReportActivity.TOP_CUSTOMERS, "Топ-10 покупателей", "по сумме покупок за период");
        report(content, ReportActivity.EXPECTED, "Ожидаемые поступления", "поставки на 3 дня и отсутствующие товары");
        report(content, ReportActivity.DEBTORS, "Должники", "чеки с неполной оплатой");
        Ui.addRow(content, new Row("История цен", "выбор товара", "›"), v -> {
            Intent i = new Intent(this, ProductsActivity.class);
            i.putExtra(ProductsActivity.EXTRA_PICK_PRICES, true);
            startActivity(i);
        });
    }

    private void report(LinearLayout content, String type, String title, String hint) {
        Ui.addRow(content, new Row(title, hint, "›"), v -> {
            Intent i = new Intent(this, ReportActivity.class);
            i.putExtra(ReportActivity.EXTRA_TYPE, type);
            i.putExtra(ReportActivity.EXTRA_TITLE, title);
            i.putExtra(ReportActivity.EXTRA_FROM, from.toString());
            i.putExtra(ReportActivity.EXTRA_TO, to.toString());
            startActivity(i);
        });
    }

    private void pick(boolean isFrom) {
        LocalDate d = isFrom ? from : to;
        new DatePickerDialog(this, (view, year, month, day) -> {
            LocalDate chosen = LocalDate.of(year, month + 1, day);
            if (isFrom) {
                from = chosen;
            } else {
                to = chosen;
            }
            if (from.isAfter(to)) {
                toast("Начало периода позже конца – даты поменяны местами");
                LocalDate t = from;
                from = to;
                to = t;
            }
            showPeriod();
        }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
    }

    private void showPeriod() {
        fromButton.setText("с " + from.format(SHOW));
        toButton.setText("по " + to.format(SHOW));
    }
}
